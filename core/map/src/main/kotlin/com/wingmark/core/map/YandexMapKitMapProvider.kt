package com.wingmark.core.map

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.MapObjectTapListener
import com.yandex.mapkit.map.PlacemarkMapObject
import com.yandex.mapkit.mapview.MapView
import java.lang.ref.WeakReference

/**
 * Online Yandex MapKit tiles + placemarks. Does not cache offline tiles (step 4.3).
 * Yandex copyright logo must stay visible — avoid overlays in the bottom-left corner.
 */
class YandexMapKitMapProvider : MapProvider {
    override val implementation: MapImplementation = MapImplementation.YandexMapKit

    override fun canShowInteractiveMap(isNetworkAvailable: Boolean): Boolean =
        isNetworkAvailable && MapKitBootstrap.isConfigured

    @Composable
    override fun MapView(
        state: MapViewState,
        modifier: Modifier,
        onPinClick: (MapPin) -> Unit,
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val onPinClickState by rememberUpdatedState(onPinClick)
        val mapView = remember { MapView(context) }
        var appliedState by remember { mutableStateOf<MapViewState?>(null) }

        DisposableEffect(lifecycleOwner, mapView) {
            val observer =
                LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            MapKitFactoryHolder.onStart(mapView)
                        }
                        Lifecycle.Event.ON_STOP -> {
                            MapKitFactoryHolder.onStop(mapView)
                        }
                        else -> Unit
                    }
                }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                MapKitFactoryHolder.onStop(mapView)
            }
        }

        Column(modifier = modifier) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { mapView },
                    update = { view ->
                        if (appliedState != state) {
                            applyMapState(view, state, onPinClickState)
                            appliedState = state
                        }
                    },
                )
            }
            state.camera?.let { camera ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            val uri =
                                Uri.parse(
                                    externalMapsUri(
                                        latitude = camera.latitude,
                                        longitude = camera.longitude,
                                    ),
                                )
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                    ) {
                        Text("Открыть в Картах")
                    }
                }
            }
        }
    }

    override fun externalMapsUri(
        latitude: Double,
        longitude: Double,
        zoom: Int,
    ): String = YandexMapsLinks.uri(latitude, longitude, zoom)

    private object MapKitFactoryHolder {
        fun onStart(mapView: MapView) {
            com.yandex.mapkit.MapKitFactory.getInstance().onStart()
            mapView.onStart()
        }

        fun onStop(mapView: MapView) {
            mapView.onStop()
            com.yandex.mapkit.MapKitFactory.getInstance().onStop()
        }
    }
}

private fun applyMapState(
    mapView: MapView,
    state: MapViewState,
    onPinClick: (MapPin) -> Unit,
) {
    val map = mapView.mapWindow.map
    state.camera?.let { camera ->
        map.move(
            CameraPosition(
                Point(camera.latitude, camera.longitude),
                camera.zoom,
                0f,
                0f,
            ),
        )
    }

    map.mapObjects.clear()
    state.pins.forEach { pin ->
        val placemark: PlacemarkMapObject =
            map.mapObjects.addPlacemark(
                Point(pin.latitude, pin.longitude),
            )
        pin.title?.let { placemark.setText(it) }
        placemark.userData = pin
        placemark.addTapListener(
            WeakReference(
                MapObjectTapListener { mapObject, _ ->
                    val clicked = mapObject.userData as? MapPin ?: return@MapObjectTapListener true
                    onPinClick(clicked)
                    true
                },
            ),
        )
    }
}
