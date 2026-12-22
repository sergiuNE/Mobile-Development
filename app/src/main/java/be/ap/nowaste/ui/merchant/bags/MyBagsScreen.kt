package be.ap.nowaste.ui.merchant.bags

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import be.ap.nowaste.R
import be.ap.nowaste.ui.BagPhoto
import be.ap.nowaste.ui.MessageWithAction
import be.ap.nowaste.ui.OfflineNote
import be.ap.nowaste.ui.StatusPill
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.Dispatchers

/** "My bags" (H5): own bags with their reservations in realtime, pickup code check (H6), edit and offline (H7). */
@Composable
fun MyBagsScreen(
    onNewBag: () -> Unit,
    onEditBag: (String) -> Unit,
    onSetUpStore: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MyBagsViewModel = viewModel(),
) {
    // Main.immediate: text field updates arrive in the same frame, so fast typing loses no characters
    val state by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    // Back from "My store": the store may exist now
    LaunchedEffect(Unit) {
        if (!state.hasStore) viewModel.load()
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(resources.getString(it))
            viewModel.clearMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            state.loadError != null -> MessageWithAction(state.loadError!!, onAction = viewModel::load)
            !state.hasStore -> MessageWithAction(R.string.bags_no_store, onAction = onSetUpStore, action = R.string.bags_go_to_store)
            else -> BagsList(state, viewModel, onEditBag)
        }

        if (!state.isLoading && state.loadError == null && state.hasStore) {
            ExtendedFloatingActionButton(
                onClick = onNewBag,
                // Named on the icon: this button hides its text from TalkBack
                icon = { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.bags_new)) },
                text = { Text(stringResource(R.string.bags_new)) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            )
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }

    if (state.isCodeDialogOpen) PickupCodeDialog(state, viewModel)
}

@Composable
private fun BagsList(state: MyBagsUiState, viewModel: MyBagsViewModel, onEditBag: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        // Room at the bottom, so the button never covers the last bag
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
    ) {
        if (state.isOffline) item { OfflineNote() }
        item { WeekStatsCard(state, Modifier.widthIn(max = 600.dp).fillMaxWidth()) }
        item {
            OutlinedButton(onClick = viewModel::openCodeDialog, modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.bags_check_code), modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (state.bags.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.bags_empty),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 32.dp),
                )
            }
        }
        items(state.bags, key = { it.id }) { bag ->
            MerchantBagCard(
                bag = bag,
                isUpdating = bag.id in state.updatingBagIds,
                onActiveChange = { viewModel.setActive(bag.id, it) },
                onEdit = { onEditBag(bag.id) },
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            )
        }
    }
}

/** Extra: bags sold and collected this week and the revenue, read from the reservations. */
@Composable
private fun WeekStatsCard(state: MyBagsUiState, modifier: Modifier) {
    ElevatedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.bags_stats_title), style = MaterialTheme.typography.titleSmall)
            Row {
                StatValue(state.weekStats.sold.toString(), R.string.bags_stats_sold, Modifier.weight(1f))
                StatValue(state.weekStats.collected.toString(), R.string.bags_stats_collected, Modifier.weight(1f))
                StatValue(state.weekRevenue, R.string.bags_stats_revenue, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatValue(value: String, @StringRes label: Int, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MerchantBagCard(
    bag: MerchantBagItem,
    isUpdating: Boolean,
    onActiveChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    ElevatedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BagPhoto(bag.photo, Modifier.size(80.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(bag.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(bag.price, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            bag.originalValue,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = TextDecoration.LineThrough,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(R.string.discover_pickup_window, bag.pickupStart, bag.pickupEnd),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    // H5: how many are left and how many customers reserved
                    Text(
                        pluralStringResource(R.plurals.bags_left_and_reserved, bag.reserved, bag.quantityLeft, bag.quantityTotal, bag.reserved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BagStatus(bag)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val online = stringResource(R.string.bags_online)
                Text(online, style = MaterialTheme.typography.labelLarge)
                if (isUpdating) {
                    CircularProgressIndicator(modifier = Modifier.padding(start = 12.dp).size(20.dp), strokeWidth = 2.dp)
                } else {
                    Switch(
                        checked = bag.active,
                        onCheckedChange = onActiveChange,
                        // For TalkBack: without it the switch has no name
                        modifier = Modifier.padding(start = 8.dp).semantics { contentDescription = online },
                    )
                }
                Box(modifier = Modifier.weight(1f))
                TextButton(onClick = onEdit) { Text(stringResource(R.string.bags_edit)) }
            }
        }
    }
}

/** Why customers do not see this bag, if they do not. */
@Composable
private fun BagStatus(bag: MerchantBagItem) {
    val status = when {
        !bag.active -> R.string.bags_status_offline
        bag.isPickupOver -> R.string.bags_status_ended
        bag.quantityLeft == 0 -> R.string.bags_status_sold_out
        else -> return
    }
    StatusPill(stringResource(status), Modifier.padding(top = 2.dp))
}

/** H6: the customer shows the pickup code, the merchant checks it and marks the reservation as collected. */
@Composable
private fun PickupCodeDialog(state: MyBagsUiState, viewModel: MyBagsViewModel) {
    val found = state.foundReservation
    val context = LocalContext.current
    // Google Code Scanner shows its own camera screen, so the app needs no camera permission
    val scanner = remember(context) {
        GmsBarcodeScanning.getClient(
            context,
            GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
        )
    }
    AlertDialog(
        onDismissRequest = viewModel::closeCodeDialog,
        title = { Text(stringResource(R.string.bags_check_code)) },
        text = {
            // Scrolls: in landscape with the keyboard open it does not fit
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.bags_code_hint), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { viewModel.scanCode(scanner) }, enabled = !state.isMarkingCollected, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.bags_scan_qr))
                }
                OutlinedTextField(
                    value = state.code,
                    onValueChange = viewModel::onCodeChange,
                    label = { Text(stringResource(R.string.bags_code_label)) },
                    isError = state.codeError != null,
                    supportingText = state.codeError?.let { { Text(stringResource(it)) } },
                    singleLine = true,
                    enabled = !state.isMarkingCollected,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (found != null) {
                    Text(
                        pluralStringResource(R.plurals.bags_code_found, found.quantity, found.bagTitle, found.quantity),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            when {
                state.isMarkingCollected -> CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                found != null -> Button(onClick = viewModel::markCollected) { Text(stringResource(R.string.bags_mark_collected)) }
                else -> Button(onClick = viewModel::checkCode, enabled = state.code.isNotBlank()) {
                    Text(stringResource(R.string.bags_code_check))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::closeCodeDialog, enabled = !state.isMarkingCollected) { Text(stringResource(R.string.cancel)) }
        },
    )
}
