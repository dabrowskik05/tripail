package com.tripex.pose.ui.explore

import com.tripex.pose.domain.geo.GeoBounds
import com.tripex.pose.domain.geo.Place
import com.tripex.pose.domain.geo.PlaceKind
import com.tripex.pose.domain.settings.RecentPlacesRepository

/**
 * What a tap on the map leaves in the search field's "Recent" (P6). Cities already did; a country
 * or a region picked on the map did not, so the chips only ever showed half of where the player
 * had been looking.
 *
 * The place is built the way the geocoder would have built it — a country carries its code, so it
 * is found again even though its centre may lie at sea, and a region carries its box.
 */
internal suspend fun RecentPlacesRepository.rememberCountry(iso2: String, name: String, bounds: GeoBounds) {
    add(
        Place(
            displayName = name,
            latitude = (bounds.north + bounds.south) / 2.0,
            longitude = (bounds.east + bounds.west) / 2.0,
            boundingBox = bounds,
            kind = PlaceKind.Country,
            id = "country:$iso2",
            countryCode = iso2.uppercase(),
        ),
    )
}

internal suspend fun RecentPlacesRepository.rememberRegion(
    regionId: String,
    countryIso2: String?,
    name: String,
    bounds: GeoBounds,
) {
    add(
        Place(
            displayName = name,
            latitude = (bounds.north + bounds.south) / 2.0,
            longitude = (bounds.east + bounds.west) / 2.0,
            boundingBox = bounds,
            kind = PlaceKind.Region,
            id = "region:$regionId",
            countryCode = countryIso2?.uppercase(),
        ),
    )
}
