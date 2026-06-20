package com.indianservers.busdriver.domain.model

data class RouteProfile(
    val routeId: String? = null,
    val routeName: String? = null,
    val stops: String? = null,
    val approximateTime: String? = null
) {
    val hasRouteDetails: Boolean
        get() = !routeId.isNullOrBlank() ||
            !routeName.isNullOrBlank() ||
            !stops.isNullOrBlank() ||
            !approximateTime.isNullOrBlank()
}
