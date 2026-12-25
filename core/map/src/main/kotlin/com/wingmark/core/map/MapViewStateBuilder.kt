package com.wingmark.core.map

/** Собирает [MapViewState] из встреч с координатами для вкладки карты вида. */
object MapViewStateBuilder {
    private const val DEFAULT_LAT = 55.7522
    private const val DEFAULT_LNG = 37.6156
    private const val DEFAULT_ZOOM = 10f
    private const val SINGLE_PIN_ZOOM = 14f
    private const val MULTI_PIN_ZOOM = 11f

    fun fromGeotaggedSightings(
        pins: List<MapPin>,
    ): MapViewState {
        val camera =
            when {
                pins.isEmpty() ->
                    MapCamera(
                        latitude = DEFAULT_LAT,
                        longitude = DEFAULT_LNG,
                        zoom = DEFAULT_ZOOM,
                    )
                pins.size == 1 -> {
                    val pin = pins.single()
                    MapCamera(
                        latitude = pin.latitude,
                        longitude = pin.longitude,
                        zoom = SINGLE_PIN_ZOOM,
                    )
                }
                else -> {
                    MapCamera(
                        latitude = pins.map { it.latitude }.average(),
                        longitude = pins.map { it.longitude }.average(),
                        zoom = MULTI_PIN_ZOOM,
                    )
                }
            }
        return MapViewState(pins = pins, camera = camera)
    }
}
