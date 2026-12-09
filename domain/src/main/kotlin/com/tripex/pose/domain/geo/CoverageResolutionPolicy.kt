package com.tripex.pose.domain.geo

/**
 * Picks the H3 resolution used to measure how much of an area has been discovered.
 *
 * What the player reads as "34% of the areas" is a share of **neighbourhoods**, not of square
 * kilometres: one resolution-5 cell (~250 km², about 16 km across) is one "area". Before E8 the
 * resolution followed the size of the country (7 for Portugal, 5 for Canada), so the same trip
 * moved the bar by wildly different amounts from one country to the next, and a drive through
 * Poland barely showed. Now:
 *
 * - **countries** are measured at [RESOLUTION_AREA] (5);
 * - **regions** and countries with fewer than [MIN_COUNTRY_CELLS] cells at that size (Slovenia
 *   is the borderline, Luxembourg is under it) at [RESOLUTION_FINE] (6);
 * - **continents** at [RESOLUTION_CONTINENT] (4), as before.
 *
 * On top of that the denominator is kept under [MAX_DENOMINATOR_CELLS] by stepping coarser —
 * Russia at resolution 5 would be ~68 000 cells and would hang a weak phone.
 *
 * The numerator must use the **same** resolution — compare `parentOf(cell, resolution)` against
 * the set produced here, never a mix of levels.
 */
object CoverageResolutionPolicy {

    enum class Kind { Continent, Country, Region }

    /** Soft ceiling on the number of cells a single area may be measured with. */
    const val MAX_DENOMINATOR_CELLS: Int = 50_000

    /** One "area" in the player's words — about 250 km². */
    const val RESOLUTION_AREA: Int = 5

    /** Regions and small countries — about 36 km². */
    const val RESOLUTION_FINE: Int = 6

    const val RESOLUTION_CONTINENT: Int = 4

    /** A country with fewer cells than this at [RESOLUTION_AREA] is measured finer. */
    const val MIN_COUNTRY_CELLS: Int = 40

    private const val COARSEST_RESOLUTION: Int = 3

    /** Mean hexagon area in km² per resolution (H3 documentation), index = resolution. */
    private val CELL_AREA_KM2 = doubleArrayOf(
        4_357_449.4, 609_788.4, 86_801.8, 12_393.4, 1_770.3, 252.9, 36.1, 5.16, 0.737, 0.105,
    )

    /**
     * Finest resolution worth stepping down to when a polygon turns out to be too small to
     * contain a single cell centre.
     *
     * Capped at the trail resolution because the numerator has to be expressed at the same
     * level, and discovered ground is only stored lifted to resolutions 9 and 7. Refining past
     * that asked H3 for a parent *finer* than the cell ("res (8) must be between 0 and 7") and
     * crashed the app. Resolution 9 cells are ~0.1 km², smaller than any country or region.
     */
    const val FINEST_RESOLUTION: Int = H3Config.TRAIL_RESOLUTION

    /**
     * Next finer resolution, or `null` at the floor (V3.3.8).
     *
     * A polyfill only keeps cells whose **centre** falls inside the polygon, so a country smaller
     * than one cell — Monaco at resolution 6 — yields an empty denominator and the coverage row
     * used to read "no data about this area". The geometry was never the problem; the ruler was
     * too coarse. Refining is safe precisely because it only happens when the area proved tiny.
     */
    fun refined(resolution: Int): Int? =
        if (resolution >= FINEST_RESOLUTION) null else resolution + 1

    /**
     * @param areaKm2 approximate area of the land, e.g. from
     *   [com.tripex.pose.domain.geo.projection.GeometryOps.areaKm2].
     */
    fun resolutionFor(kind: Kind, areaKm2: Double): Int {
        var resolution = when (kind) {
            Kind.Continent -> RESOLUTION_CONTINENT
            Kind.Region -> RESOLUTION_FINE
            Kind.Country ->
                if (areaKm2 < MIN_COUNTRY_CELLS * cellAreaKm2(RESOLUTION_AREA)) RESOLUTION_FINE else RESOLUTION_AREA
        }
        while (resolution > COARSEST_RESOLUTION && areaKm2 / cellAreaKm2(resolution) > MAX_DENOMINATOR_CELLS) {
            resolution--
        }
        return resolution
    }

    fun cellAreaKm2(resolution: Int): Double = CELL_AREA_KM2[resolution.coerceIn(0, CELL_AREA_KM2.lastIndex)]
}
