package be.ap.nowaste.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import be.ap.nowaste.R
import be.ap.nowaste.data.location.Coordinates
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

/** A store with available bags, shown as one marker (K4). */
data class StoreOnMap(
    val id: String,
    val name: String,
    val location: Coordinates,
    val bagCount: Int,
)

private const val STORES_ZOOM = 14.0

/** Where the user was looking, kept over a rotation or a visit to a bag. [centeredOn]: the own location the map last moved to. */
class MapPosition(var center: GeoPoint? = null, var zoom: Double = STORES_ZOOM, var centeredOn: Coordinates? = null) {
    companion object {
        val Saver = listSaver<MapPosition, Double?>(
            save = { listOf(it.center?.latitude, it.center?.longitude, it.zoom, it.centeredOn?.latitude, it.centeredOn?.longitude) },
            restore = { (lat, lon, zoom, ownLat, ownLon) ->
                MapPosition(
                    center = if (lat != null && lon != null) GeoPoint(lat, lon) else null,
                    zoom = zoom ?: STORES_ZOOM,
                    centeredOn = if (ownLat != null && ownLon != null) Coordinates(ownLat, ownLon) else null,
                )
            },
        )
    }
}

/** Call this above a layout that differs per orientation: a saved value is only found again in the same place. */
@Composable
fun rememberMapPosition(): MapPosition = rememberSaveable(saver = MapPosition.Saver) { MapPosition() }

/**
 * OSMDroid map with your own location and a marker per store. Tapping a marker calls [onStoreClick],
 * tapping the map elsewhere calls [onMapClick]. The map moves to [ownLocation] whenever that changes.
 */
@Composable
fun StoresMap(
    savedPosition: MapPosition,
    ownLocation: Coordinates,
    stores: List<StoreOnMap>,
    onStoreClick: (String) -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentOnStoreClick by rememberUpdatedState(onStoreClick)
    val currentOnMapClick by rememberUpdatedState(onMapClick)
    val mapView = rememberMapViewWithLifecycle()
    val ownMarker = remember(mapView) {
        Marker(mapView).apply {
            icon = ContextCompat.getDrawable(context, R.drawable.ic_own_location)
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            infoWindow = null
            setOnMarkerClickListener { _, _ -> true }
        }
    }
    // Own store pin instead of the default OSMDroid marker (feedback lector)
    val storeIcon = remember(context) { ContextCompat.getDrawable(context, R.drawable.ic_store_marker) }
    // Not Compose state: only the map itself needs these, changing them must not recompose
    val storeMarkers = remember(mapView) { mutableListOf<Marker>() }

    AndroidView(
        factory = {
            mapView.apply {
                overlays.add(0, MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                        currentOnMapClick()
                        return true
                    }

                    override fun longPressHelper(point: GeoPoint): Boolean = false
                }))
                controller.setZoom(savedPosition.zoom)
                savedPosition.center?.let { controller.setCenter(it) }
                // After restoring, otherwise setZoom above already overwrites the saved position
                addMapListener(object : MapListener {
                    override fun onScroll(event: ScrollEvent): Boolean = savePosition()
                    override fun onZoom(event: ZoomEvent): Boolean = savePosition()

                    private fun savePosition(): Boolean {
                        savedPosition.center = GeoPoint(mapCenter)
                        savedPosition.zoom = zoomLevelDouble
                        return false
                    }
                })
            }
        },
        modifier = modifier,
        update = { map ->
            ownMarker.position = GeoPoint(ownLocation.latitude, ownLocation.longitude)
            if (ownMarker !in map.overlays) map.overlays.add(ownMarker)

            // Realtime (K5): rebuild the store markers from the newest list
            map.overlays.removeAll(storeMarkers)
            storeMarkers.clear()
            stores.forEach { store ->
                val marker = Marker(map).apply {
                    icon = storeIcon
                    position = GeoPoint(store.location.latitude, store.location.longitude)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    infoWindow = null
                    setOnMarkerClickListener { _, _ ->
                        currentOnStoreClick(store.id)
                        true
                    }
                }
                storeMarkers.add(marker)
                map.overlays.add(marker)
            }

            // Only when the location changes: otherwise every new list would undo the user's panning
            if (savedPosition.centeredOn != ownLocation) {
                map.controller.setCenter(ownMarker.position)
                savedPosition.centeredOn = ownLocation
            }
            map.invalidate()
        },
    )
}
