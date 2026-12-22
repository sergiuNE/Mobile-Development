package be.ap.nowaste.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import be.ap.nowaste.R
import be.ap.nowaste.ui.EmptyState
import be.ap.nowaste.ui.discover.DiscoverViewModel
import be.ap.nowaste.ui.discover.LocationStep
import be.ap.nowaste.ui.discover.StoreBagsSheet

/** K12: the favorite stores of this device, read from Room only. */
@Composable
fun FavoritesScreen(
    discoverViewModel: DiscoverViewModel,
    onBagClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoritesViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val discoverState by discoverViewModel.uiState.collectAsStateWithLifecycle()

    state.openedStoreName?.let { storeName ->
        StoreBagsSheet(
            storeName = storeName,
            bags = discoverState.allBags.filter { it.storeId == state.openedStoreId },
            onBagClick = { bagId ->
                // Closed first, so the sheet is not open again when the customer comes back
                viewModel.onCloseStore()
                onBagClick(bagId)
            },
            onDismiss = viewModel::onCloseStore,
            isLoading = discoverState.isLoadingBags && (discoverState.location != null || discoverState.step == LocationStep.LOCATING),
            emptyMessage = when {
                discoverState.location == null -> R.string.favorites_store_no_location
                else -> discoverState.bagsError ?: R.string.store_bags_empty
            },
        )
    }

    when {
        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.favorites.isEmpty() -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(Icons.Filled.FavoriteBorder, R.string.favorites_empty_title, R.string.favorites_empty_hint)
        }
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.favorites, key = { it.storeId }) { favorite ->
                ElevatedCard(
                    onClick = { viewModel.onOpenStore(favorite.storeId) },
                    modifier = Modifier.fillMaxWidth().animateItem(),
                ) {
                    Row(modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(favorite.name, style = MaterialTheme.typography.titleMedium)
                            if (favorite.address.isNotBlank()) {
                                Text(favorite.address, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { viewModel.onRemove(favorite.storeId) }) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = stringResource(R.string.favorite_remove),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
