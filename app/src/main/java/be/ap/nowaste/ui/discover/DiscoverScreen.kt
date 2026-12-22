package be.ap.nowaste.ui.discover

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.ap.nowaste.R
import be.ap.nowaste.data.store.StoreCategory
import be.ap.nowaste.ui.DiscountBadge
import be.ap.nowaste.ui.EmptyState
import be.ap.nowaste.ui.auth.FormMessage
import be.ap.nowaste.ui.map.PinPickerMap
import be.ap.nowaste.ui.merchant.labelRes
import kotlinx.coroutines.Dispatchers
import kotlin.math.roundToInt

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

@Composable
fun DiscoverScreen(viewModel: DiscoverViewModel, onBagClick: (String) -> Unit, modifier: Modifier = Modifier) {
    LocationGate(viewModel, modifier) { state -> BagsNearby(state, viewModel, onBagClick, modifier) }
}

/**
 * Shows [content] once there is a location (K1): before that, it explains and asks for the permission,
 * looks up the location, or lets the user pick one on the map. Used by the Discover and Map tabs.
 */
@Composable
internal fun LocationGate(
    viewModel: DiscoverViewModel,
    modifier: Modifier,
    content: @Composable (DiscoverUiState) -> Unit,
) {
    // Main.immediate: text field updates arrive in the same frame, so fast typing in the search loses no characters
    val state by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    val activity = LocalActivity.current
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        // Approximate only (COARSE) is also fine for bags nearby
        val granted = result.values.any { it }
        // After a refusal Android stops showing the dialog and no longer wants a rationale: then only the settings help
        val permanentlyDenied = !granted && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
        viewModel.onPermissionResult(granted, permanentlyDenied)
    }
    val requestPermission = { permissionLauncher.launch(LOCATION_PERMISSIONS) }
    val openSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
        )
    }

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        onPauseOrDispose { }
    }

    when (state.step) {
        LocationStep.ASK_PERMISSION -> AskPermission(onAllow = requestPermission, onChooseOnMap = viewModel::onChooseOnMap, modifier)
        LocationStep.LOCATING -> Locating(modifier)
        LocationStep.PICK_ON_MAP -> PickOnMap(state, viewModel, onUseMyLocation = requestPermission, onOpenSettings = openSettings, modifier)
        LocationStep.READY -> content(state)
    }
}

@Composable
private fun AskPermission(onAllow: () -> Unit, onChooseOnMap: () -> Unit, modifier: Modifier) {
    CenteredColumn(modifier) {
        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.location_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(stringResource(R.string.location_explanation), textAlign = TextAlign.Center)
        Button(onClick = onAllow, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.location_use_mine)) }
        OutlinedButton(onClick = onChooseOnMap, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.location_choose_on_map))
        }
    }
}

@Composable
private fun Locating(modifier: Modifier) {
    CenteredColumn(modifier) {
        CircularProgressIndicator()
        Text(stringResource(R.string.location_finding), textAlign = TextAlign.Center)
    }
}

@Composable
private fun PickOnMap(
    state: DiscoverUiState,
    viewModel: DiscoverViewModel,
    onUseMyLocation: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier,
) {
    val info = @Composable {
        Text(stringResource(R.string.location_pick_title), style = MaterialTheme.typography.headlineSmall)
        state.locationMessage?.let {
            Text(stringResource(it), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (state.isPermanentlyDenied) {
            OutlinedButton(onClick = onOpenSettings) { Text(stringResource(R.string.location_open_settings)) }
        } else {
            TextButton(onClick = onUseMyLocation) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.location_use_mine), modifier = Modifier.padding(start = 8.dp))
            }
        }
        Text(
            stringResource(R.string.location_pick_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val buttons = @Composable {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (state.location != null) {
                OutlinedButton(onClick = viewModel::onCancelPick, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
            }
            Button(onClick = viewModel::onConfirmPin, enabled = state.pin != null, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.location_confirm))
            }
        }
    }
    val map = @Composable { mapModifier: Modifier ->
        PinPickerMap(pin = state.pin, onPinPlaced = viewModel::onPinPlaced, modifier = mapModifier.clip(RoundedCornerShape(12.dp)))
    }

    // In landscape the texts above the map left it only a thin strip: put them next to it instead
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        Row(modifier = modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                info()
                buttons()
            }
            map(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            info()
            map(Modifier.fillMaxWidth().weight(1f))
            buttons()
        }
    }
}

@Composable
private fun BagsNearby(state: DiscoverUiState, viewModel: DiscoverViewModel, onBagClick: (String) -> Unit, modifier: Modifier) {
    // One scrolling list: in landscape a fixed header with the filters left no room for the bags
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        state.city != null -> stringResource(R.string.discover_bags_near, state.city)
                        else -> stringResource(R.string.discover_bags_near_you)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                if (state.isLoadingCity) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                TextButton(onClick = viewModel::onChooseOnMap) { Text(stringResource(R.string.discover_change_location)) }
            }
        }
        if (state.isApproximate) {
            item {
                Text(
                    stringResource(R.string.discover_approximate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.cityError != null) {
            item {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    FormMessage(state.cityError, isError = true)
                    TextButton(onClick = viewModel::retryCity) { Text(stringResource(R.string.retry)) }
                }
            }
        }
        item { BagFilterChips(state, viewModel) }
        // Only on the list: the order means nothing on the map
        item { SortChips(state.sort, viewModel::onSortChange) }
        if (state.isOffline) item { OfflineNote() }
        bagItems(state, onRetry = viewModel::retryBags, onBagClick = onBagClick)
    }
}

/** Filters (K6): max distance with a slider (feedback lector) and category chips. Tapping a selected chip turns it off. */
@Composable
internal fun BagFilterChips(state: DiscoverUiState, viewModel: DiscoverViewModel, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        SearchField(state.query, viewModel::onQueryChange)
        DistanceSlider(state.maxDistanceKm, viewModel::onDistanceFilter)
        CategoryChips(state, viewModel)
    }
}

/** Extra: search on bag title and store name. */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        placeholder = { Text(stringResource(R.string.discover_search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) null else {
            {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.discover_search_clear))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun DistanceSlider(maxDistanceKm: Int?, onChange: (Int) -> Unit) {
    val km = maxDistanceKm ?: MAX_DISTANCE_KM
    val label = if (maxDistanceKm == null) {
        stringResource(R.string.discover_filter_any_distance)
    } else {
        stringResource(R.string.discover_filter_distance, maxDistanceKm)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.widthIn(min = 104.dp))
        Slider(
            value = km.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = MIN_DISTANCE_KM.toFloat()..MAX_DISTANCE_KM.toFloat(),
            // One step per km
            steps = MAX_DISTANCE_KM - MIN_DISTANCE_KM - 1,
            // 18 dots on the track are only noise: the label shows the distance
            colors = SliderDefaults.colors(activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent),
            // At "any distance" the thumb sits at the screen edge: without this, dragging it is the system back gesture
            modifier = Modifier.weight(1f).systemGestureExclusion().semantics { contentDescription = label },
        )
    }
}

@Composable
private fun CategoryChips(state: DiscoverUiState, viewModel: DiscoverViewModel) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StoreCategory.entries.forEach { category ->
            FilterChip(
                selected = state.category == category,
                onClick = { viewModel.onCategoryFilter(category) },
                label = { Text(stringResource(category.labelRes())) },
            )
        }
    }
}

/** Extra: sort the list on distance, price or pickup time. */
@Composable
private fun SortChips(sort: BagSort, onChange: (BagSort) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.discover_sort_label), style = MaterialTheme.typography.labelLarge)
        BagSort.entries.forEach { option ->
            FilterChip(
                selected = sort == option,
                onClick = { onChange(option) },
                label = { Text(stringResource(option.labelRes())) },
            )
        }
    }
}

@StringRes
private fun BagSort.labelRes(): Int = when (this) {
    BagSort.DISTANCE -> R.string.discover_sort_distance
    BagSort.PRICE -> R.string.discover_sort_price
    BagSort.PICKUP_TIME -> R.string.discover_sort_pickup_time
}

@Composable
internal fun OfflineNote(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.discover_offline),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = modifier,
    )
}

private fun LazyListScope.bagItems(state: DiscoverUiState, onRetry: () -> Unit, onBagClick: (String) -> Unit) {
    val messageModifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
    when {
        state.isLoadingBags -> item {
            Box(messageModifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        state.bagsError != null -> item {
            Column(
                modifier = messageModifier,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(state.bagsError), textAlign = TextAlign.Center)
                Button(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
        }
        state.bags.isEmpty() -> item {
            EmptyState(Icons.Filled.ShoppingCart, R.string.discover_no_bags_title, state.noBagsMessage())
        }
        else -> items(state.bags, key = { it.id }) { bag ->
            BagCard(bag, onClick = { onBagClick(bag.id) }, Modifier.animateItem())
        }
    }
}

@StringRes
internal fun DiscoverUiState.noBagsMessage(): Int = when {
    query.isNotBlank() -> R.string.discover_no_bags_search
    hasFilters -> R.string.discover_no_bags_filtered
    else -> R.string.discover_no_bags
}

@Composable
internal fun BagCard(bag: BagListItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ElevatedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                BagPhoto(bag.photo)
                DiscountBadge(bag.discountPercent, Modifier.align(Alignment.TopStart).padding(4.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    bag.storeName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(bag.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.discover_pickup_window, bag.pickupStart, bag.pickupEnd),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    pluralStringResource(R.plurals.discover_left_and_distance, bag.quantityLeft, bag.quantityLeft, bag.distanceInKm),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    bag.originalValue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough,
                )
                Text(bag.price, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun BagPhoto(photo: ImageBitmap?) {
    val photoModifier = Modifier.size(88.dp).clip(RoundedCornerShape(12.dp))
    if (photo != null) {
        Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = photoModifier)
    } else {
        Box(photoModifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CenteredColumn(modifier: Modifier, content: @Composable () -> Unit) {
    // Scrolls so the buttons stay reachable in landscape
    Box(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
    }
}
