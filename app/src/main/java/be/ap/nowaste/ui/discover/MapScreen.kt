package be.ap.nowaste.ui.discover

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import be.ap.nowaste.R
import be.ap.nowaste.ui.OfflineNote
import be.ap.nowaste.ui.map.StoreOnMap
import be.ap.nowaste.ui.map.StoresMap
import be.ap.nowaste.ui.map.rememberMapPosition

/** Map tab (K4): your location and a marker per store with available bags, with the same filters as the list. */
@Composable
fun MapScreen(viewModel: DiscoverViewModel, onBagClick: (String) -> Unit, modifier: Modifier = Modifier) {
    LocationGate(viewModel, modifier) { state ->
        val mapPosition = rememberMapPosition()
        val filters = @Composable {
            BagFilterChips(state, viewModel)
            if (state.isOffline) OfflineNote()
            MapStatus(state, onRetry = viewModel::retryBags)
        }
        val map = @Composable { mapModifier: Modifier ->
            Box(modifier = mapModifier) {
                StoresMap(
                    savedPosition = mapPosition,
                    ownLocation = state.location!!,
                    stores = state.stores,
                    onStoreClick = viewModel::onStoreSelected,
                    onMapClick = viewModel::onMapClick,
                    modifier = Modifier.fillMaxSize(),
                )
                state.selectedStore?.let { store ->
                    SelectedStoreCard(
                        store = store,
                        onView = viewModel::onViewStore,
                        // Room below it for the OpenStreetMap copyright
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 28.dp),
                    )
                }
            }
        }

        // In landscape the filters on top of the map covered half of it, also your own location: put them next to it
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            Row(modifier = modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(0.45f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp)) { filters() }
                map(Modifier.weight(0.55f).fillMaxHeight().clipToBounds())
            }
        } else {
            Box(modifier = modifier.fillMaxSize()) {
                map(Modifier.fillMaxSize())
                // Chips need a background, otherwise they are hard to read on top of the map
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) { filters() }
                }
            }
        }

        state.viewedStore?.let { store ->
            StoreBagsSheet(
                storeName = store.name,
                bags = state.bags.filter { it.storeId == store.id },
                onBagClick = { bagId ->
                    // Closed first, so the sheet is not open again when the customer comes back
                    viewModel.onCloseStore()
                    onBagClick(bagId)
                },
                onDismiss = viewModel::onCloseStore,
            )
        }
    }
}

/** Loading, error or "no bags" message above the map: the map itself stays usable. */
@Composable
private fun MapStatus(state: DiscoverUiState, onRetry: () -> Unit) {
    when {
        state.isLoadingBags -> Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Text(stringResource(R.string.map_loading_bags), style = MaterialTheme.typography.bodySmall)
        }
        state.bagsError != null -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(state.bagsError),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }
        state.stores.isEmpty() -> Text(
            stringResource(state.noBagsMessage()),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SelectedStoreCard(store: StoreOnMap, onView: () -> Unit, modifier: Modifier) {
    ElevatedCard(modifier = modifier) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(store.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    pluralStringResource(R.plurals.map_bags_available, store.bagCount, store.bagCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = onView) { Text(stringResource(R.string.map_view_store)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StoreBagsSheet(
    storeName: String,
    bags: List<BagListItem>,
    onBagClick: (String) -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean = false,
    @StringRes emptyMessage: Int = R.string.store_bags_empty,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Text(
            storeName,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        when {
            isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            bags.isEmpty() -> Text(
                stringResource(emptyMessage),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
            else -> LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(16.dp),
            ) {
                items(bags, key = { it.id }) { bag -> BagCard(bag, onClick = { onBagClick(bag.id) }) }
            }
        }
    }
}
