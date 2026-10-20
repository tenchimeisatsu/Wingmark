package com.wingmark.core.map

/** Shared URI builder for «Открыть в Яндекс.Картах». */
object YandexMapsLinks {
    fun uri(
        latitude: Double,
        longitude: Double,
        zoom: Int = 16,
    ): String =
        "yandexmaps://maps.yandex.ru/?pt=$longitude,$latitude&z=$zoom&l=map"

    fun webUri(
        latitude: Double,
        longitude: Double,
        zoom: Int = 16,
    ): String =
        "https://yandex.ru/maps/?pt=$longitude,$latitude&z=$zoom&l=map"
}
