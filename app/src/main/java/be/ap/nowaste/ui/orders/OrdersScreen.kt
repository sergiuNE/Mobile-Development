package be.ap.nowaste.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.ap.nowaste.R
import be.ap.nowaste.data.reservation.ReservationStatus
import be.ap.nowaste.ui.EmptyState
import be.ap.nowaste.ui.PickupQrCode
import be.ap.nowaste.ui.StatusPill
import be.ap.nowaste.ui.FormMessage

/** K10: active and past reservations, read from Room only. K11: cancel until the pickup window starts. */
@Composable
fun OrdersScreen(viewModel: OrdersViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when {
        state.isLoading || (state.isEmpty && !state.isSynced) -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.isEmpty -> Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FormMessage(state.syncNotice, isError = true)
            EmptyState(Icons.AutoMirrored.Filled.List, R.string.orders_empty_title, R.string.orders_empty_hint)
        }
        else -> OrderList(state, viewModel, modifier)
    }

    // K11: kept in the ViewModel, so the dialog is still open after a rotation
    val confirmId = state.confirmCancelId
    if (confirmId != null) {
        AlertDialog(
            onDismissRequest = viewModel::onDismissCancel,
            title = { Text(stringResource(R.string.orders_cancel_title)) },
            text = { Text(stringResource(R.string.orders_cancel_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmCancel) {
                    Text(stringResource(R.string.orders_cancel_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissCancel) { Text(stringResource(R.string.orders_cancel_keep)) }
            },
        )
    }
}

@Composable
private fun OrderList(state: OrdersUiState, viewModel: OrdersViewModel, modifier: Modifier) {
    val listState = rememberLazyListState()
    // The message is at the top, the order that could not be cancelled may be far down
    LaunchedEffect(state.errorMessage) {
        if (state.errorMessage != null) listState.animateScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Only when there is a message: an empty item would still add a gap at the top
        state.syncNotice?.let { item { FormMessage(it, isError = true) } }
        state.errorMessage?.let { item { FormMessage(it, isError = true) } }
        state.moneySaved?.let { saved -> item { MoneySavedCard(saved) } }
        if (state.active.isNotEmpty()) {
            item { Text(stringResource(R.string.orders_active), style = MaterialTheme.typography.titleMedium) }
            items(state.active, key = { it.id }) { OrderCard(it, state.cancellingId, viewModel::onCancelClick, Modifier.animateItem()) }
        }
        if (state.past.isNotEmpty()) {
            item { Text(stringResource(R.string.orders_past), style = MaterialTheme.typography.titleMedium) }
            items(state.past, key = { it.id }) { OrderCard(it, state.cancellingId, viewModel::onCancelClick, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun MoneySavedCard(moneySaved: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Text(
            stringResource(R.string.orders_money_saved, moneySaved),
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun OrderCard(order: OrderItem, cancellingId: String?, onCancelClick: (String) -> Unit, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    order.storeName,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                OrderStatus(order.status)
            }
            Text(order.bagTitle, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.orders_pickup_window, order.pickupDate, order.pickupStart, order.pickupEnd))
            Text(
                pluralStringResource(R.plurals.orders_quantity, order.quantity, order.quantity),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (order.isActive) {
                HorizontalDivider()
                // FlowRow: with a large font the QR code moves below the code
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(stringResource(R.string.reserved_code_label), style = MaterialTheme.typography.labelMedium)
                        Text(
                            order.pickupCode,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            letterSpacing = 2.sp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    PickupQrCode(order.pickupCode, Modifier.size(132.dp))
                }
            }
            if (order.canCancel) {
                Button(
                    onClick = { onCancelClick(order.id) },
                    enabled = cancellingId == null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (cancellingId == order.id) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.orders_cancel_button))
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderStatus(status: ReservationStatus) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        ReservationStatus.RESERVED -> colors.primaryContainer to colors.onPrimaryContainer
        ReservationStatus.COLLECTED -> colors.secondaryContainer to colors.onSecondaryContainer
        ReservationStatus.CANCELLED -> colors.errorContainer to colors.onErrorContainer
    }
    StatusPill(stringResource(status.label()), containerColor = container, contentColor = content)
}

private fun ReservationStatus.label(): Int = when (this) {
    ReservationStatus.RESERVED -> R.string.orders_status_reserved
    ReservationStatus.COLLECTED -> R.string.orders_status_collected
    ReservationStatus.CANCELLED -> R.string.orders_status_cancelled
}

