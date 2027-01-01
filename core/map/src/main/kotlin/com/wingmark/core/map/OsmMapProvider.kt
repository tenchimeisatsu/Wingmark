package com.wingmark.core.map

import android.graphics.Color
import android.view.View
import android.view.ViewOutlineProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/** Интерактивная карта OpenStreetMap без ключа API; для свежих тайлов нужна сеть. */
class OsmMapProvider : MapProvider {
    override val implementation: MapImplementation = MapImplementation.OpenStreetMap

    override fun canShowInteractiveMap(isNetworkAvailable: Boolean): Boolean = isNetworkAvailable

    @Composable
    override fun MapView(
        state: MapViewState,
        modifier: Modifier,
        onPinClick: (MapPin) -> Unit,
        onMapClick: ((latitude: Double, longitude: Double) -> Unit)?,
        showExternalMapsLink: Boolean,
        onCameraIdle: ((latitude: Double, longitude: Double) -> Unit)?,
    ) {
        val lifecycleOwner = LocalLifecycleOwner.current
        var mapView by remember { mutableStateOf<MapView?>(null) }
        var appliedCameraKey by remember { mutableStateOf<String?>(null) }
        var mapFailed by remember { mutableStateOf(false) }
        val cameraIdle = remember { CameraIdleHolder() }
        cameraIdle.callback = onCameraIdle

        DisposableEffect(lifecycleOwner, mapView) {
            val view = mapView
            val observer =
                LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> view?.onResume()
                        Lifecycle.Event.ON_PAUSE -> view?.onPause()
                        else -> Unit
                    }
                }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                view?.onPause()
            }
        }

        Column(modifier = modifier.fillMaxSize().clipToBounds()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                if (mapFailed) {
                    Text(
                        text = "Карта сейчас недоступна. Закройте экран и откройте снова.",
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    )
                } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize().clipToBounds(),
                    factory = { ctx ->
                        runCatching {
                            MapView(ctx).apply {
                                // osmdroid рисует тайлы на Canvas без обрезки; в Compose карта иначе вылезает на соседние карточки и подписи.
                                outlineProvider = ViewOutlineProvider.BOUNDS
                                clipToOutline = true
                                clipToPadding = true
                                setTileSource(TileSourceFactory.MAPNIK)
                                setMultiTouchControls(true)
                                isTilesScaledToDpi = true
                                minZoomLevel = 3.0
                                maxZoomLevel = 19.0
                                setDestroyMode(false)
                                controller.setZoom(MapCamera.DEFAULT_ZOOM.toDouble())
                                tag = cameraIdle
                                addMapListener(
                                    object : MapListener {
                                        override fun onScroll(event: ScrollEvent?): Boolean {
                                            reportMapCenter(this@apply)
                                            return false
                                        }

                                        override fun onZoom(event: ZoomEvent?): Boolean {
                                            reportMapCenter(this@apply)
                                            return false
                                        }
                                    },
                                )
                                onResume()
                                mapView = this
                            }
                        }.getOrElse {
                            mapFailed = true
                            View(ctx)
                        }
                    },
                    update = { view ->
                        val map = view as? MapView ?: return@AndroidView
                        map.clipToOutline = true
                        map.post {
                            if (!map.isAttachedToWindow) return@post
                            map.tag = cameraIdle
                            runCatching {
                                appliedCameraKey =
                                    applyMapState(
                                        map,
                                        state,
                                        onPinClick,
                                        onMapClick,
                                        appliedCameraKey,
                                    )
                                reportMapCenter(map)
                            }
                        }
                    },
                    onRelease = { view ->
                        val map = view as? MapView ?: return@AndroidView
                        runCatching { map.onPause() }
                        runCatching { map.onDetach() }
                    },
                )
                }
                Text(
                    text = "© OpenStreetMap contributors",
                    color = androidx.compose.ui.graphics.Color.DarkGray,
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                )
            }
        }

    }

    override fun externalMapsUri(
        latitude: Double,
        longitude: Double,
        zoom: Int,
    ): String = OpenStreetMapLinks.uri(latitude, longitude, zoom)
}

private fun applyMapState(
    mapView: MapView,
    state: MapViewState,
    onPinClick: (MapPin) -> Unit,
    onMapClick: ((latitude: Double, longitude: Double) -> Unit)?,
    appliedCameraKey: String?,
): String? {
    val cameraKey = state.camera?.let { "${it.latitude},${it.longitude},${it.zoom},${state.cameraEpoch}" }
    if (cameraKey != null && appliedCameraKey != cameraKey) {
        val camera = state.camera
        mapView.controller.setZoom(camera.zoom.toDouble())
        mapView.controller.setCenter(GeoPoint(camera.latitude, camera.longitude))
    }
    if (mapView.handler == null) return appliedCameraKey
    mapView.overlays.removeAll { it is Marker || it is org.osmdroid.views.overlay.MapEventsOverlay }
    if (onMapClick != null) {
        val events =
            org.osmdroid.views.overlay.MapEventsOverlay(
                object : org.osmdroid.events.MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                        onMapClick(p.latitude, p.longitude)
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint): Boolean = false
                },
            )
        mapView.overlays.add(events)
    }
    mapView.overlays.removeAll { it is Marker }
    state.pins.forEach { pin ->
        val marker =
            Marker(mapView).apply {
                position = GeoPoint(pin.latitude, pin.longitude)
                title = pin.title ?: "Встреча"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    onPinClick(pin)
                    true
                }
            }
        marker.icon?.setTint(Color.parseColor("#0A8F63"))
        mapView.overlays.add(marker)
    }
    mapView.invalidate()
    return cameraKey ?: appliedCameraKey
}

private class CameraIdleHolder {
    var callback: ((latitude: Double, longitude: Double) -> Unit)? = null
}

private fun reportMapCenter(mapView: MapView) {
    val holder = mapView.tag as? CameraIdleHolder ?: return
    val callback = holder.callback ?: return
    val center = mapView.mapCenter ?: return
    callback(center.latitude, center.longitude)
}
