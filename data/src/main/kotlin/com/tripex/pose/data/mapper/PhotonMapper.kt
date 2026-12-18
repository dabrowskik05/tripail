package com.tripex.pose.data.mapper

import com.tripex.pose.data.network.PhotonFeatureDto
import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.geo.Place
import com.tripex.pose.domain.geo.PlaceKind

private const val EXTENT_SIZE = 4
private const val CENTER_SIZE = 2

/**
 * Photon feature → domain [Place].
 *
 * The kind drives the reveal radius (a village must not uncover as much as a capital) and the
 * automatic city unlock, so it is read from the OSM tag first and Photon's coarser layer second.
 */
internal fun PhotonFeatureDto.toPlace(): Place? {
    val props = properties ?: return null
    val center = geometry?.coordinates?.takeIf { it.size >= CENTER_SIZE } ?: return null
    val name = props.name?.takeIf { it.isNotBlank() } ?: return null
    // The county or the municipality itself ("powiat łowicki") is a result for the administration,
    // not a place to go; and the word has no business on a player's screen (P4).
    if (props.type.equals("county", ignoreCase = true) || name.isAdministrativeUnit()) return null
    return Place(
        displayName = name,
        // GeoJSON order is [lng, lat].
        latitude = center[1],
        longitude = center[0],
        boundingBox = props.extent?.takeIf { it.size >= EXTENT_SIZE }?.let {
            // Photon's extent is [minLon, maxLat, maxLon, minLat].
            GeoBounds(north = it[1], south = it[3], east = it[2], west = it[0])
        },
        kind = placeKind(),
        id = if (props.osmType != null && props.osmId != null) {
            "osm:${props.osmType}${props.osmId}"
        } else {
            "$name@${center[0]},${center[1]}"
        },
        // Parent areas tell homonyms apart ("Rzym, Polska" vs "Roma, Italia") with no extra request.
        context = listOfNotNull(props.county, props.state, props.country)
            .filterNot { it.isAdministrativeUnit() }
            .map { it.withoutAdministrativePrefix() }
            .filter { it.isNotBlank() && it != name }
            .distinct(),
        countryCode = props.countryCode?.takeIf { it.isNotBlank() }?.uppercase(),
    )
}

/**
 * OpenStreetMap writes the kind of area into the name: "powiat łowicki", "gmina Zduny".
 * Those are shown nowhere in Tripail — a player thinks in towns and regions, not in the tiers of a
 * ministry (§0.1: "powiat" and "gmina" never appear in the UI).
 */
private val ADMINISTRATIVE_UNIT = Regex("^(powiat|gmina|gmina miejska|gmina wiejska)\\s", RegexOption.IGNORE_CASE)

private fun String.isAdministrativeUnit(): Boolean = ADMINISTRATIVE_UNIT.containsMatchIn(trim())

/** "województwo mazowieckie" is called "mazowieckie" everywhere else in the app. */
private fun String.withoutAdministrativePrefix(): String =
    trim().replace(Regex("^województwo\\s", RegexOption.IGNORE_CASE), "")

private fun PhotonFeatureDto.placeKind(): PlaceKind {
    val key = properties?.osmKey?.lowercase()
    val value = properties?.osmValue?.lowercase()
    val layer = properties?.type?.lowercase()
    if (key == "place") {
        when (value) {
            "country" -> return PlaceKind.Country
            "state", "region", "province" -> return PlaceKind.Region
            "city" -> return PlaceKind.City
            "town" -> return PlaceKind.Town
            "municipality" -> return PlaceKind.Municipality
            "village", "hamlet", "isolated_dwelling" -> return PlaceKind.Village
        }
    }
    return when (layer) {
        "country" -> PlaceKind.Country
        "state" -> PlaceKind.Region
        // Photon files every settlement — city, town, village — under the `city` layer.
        "city" -> PlaceKind.City
        "county" -> PlaceKind.Municipality
        "district", "locality" -> PlaceKind.Village
        "street", "house" -> if (key == null || key == "highway" || key == "building" || key == "place") {
            PlaceKind.Address
        } else {
            PlaceKind.Poi
        }
        else -> if (key != null && key != "boundary") PlaceKind.Poi else PlaceKind.Unknown
    }
}
