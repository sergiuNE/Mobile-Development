package be.ap.nowaste.ui.profile

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import be.ap.nowaste.R
import be.ap.nowaste.data.auth.UserRole
import be.ap.nowaste.data.settings.ThemeMode
import be.ap.nowaste.ui.FormTextField
import be.ap.nowaste.ui.FormMessage
import be.ap.nowaste.ui.LoadingButton
import be.ap.nowaste.ui.discover.DistanceSlider
import kotlinx.coroutines.Dispatchers

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(onBack: () -> Unit, onLogout: () -> Unit, viewModel: ProfileViewModel = viewModel()) {
    // Main.immediate: text field updates arrive in the same frame, so fast typing loses no characters
    val state by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.padding(padding).consumeWindowInsets(padding)
        when {
            state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            state.loadError != null -> Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(state.loadError!!), textAlign = TextAlign.Center)
                Button(onClick = viewModel::loadProfile) { Text(stringResource(R.string.retry)) }
                LogoutButton(onLogout)
            }
            else -> ProfileContent(state, viewModel, onLogout, modifier)
        }
    }
}

@Composable
private fun ProfileContent(state: ProfileUiState, viewModel: ProfileViewModel, onLogout: () -> Unit, modifier: Modifier) {
    Box(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel(R.string.profile_account)
            InfoRow(R.string.auth_email, state.email)
            state.role?.let { InfoRow(R.string.profile_role, stringResource(it.labelRes())) }
            FormTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = R.string.auth_name,
                error = state.nameError,
                enabled = !state.isSavingName,
                imeAction = ImeAction.Done,
                onDone = viewModel::saveName,
            )
            if (state.isNameChanged || state.isSavingName) {
                LoadingButton(R.string.profile_save_name, state.isSavingName, viewModel::saveName)
            }

            HorizontalDivider()
            SectionLabel(R.string.profile_password)
            Text(
                stringResource(R.string.profile_password_hint, state.email),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = viewModel::sendPasswordReset,
                enabled = !state.isSendingReset,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.isSendingReset) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(stringResource(R.string.profile_send_reset))
                }
            }
            FormMessage(state.errorMessage, isError = true)
            FormMessage(state.infoMessage, isError = false)

            HorizontalDivider()
            SectionLabel(R.string.profile_preferences)
            Text(stringResource(R.string.profile_theme), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.themeMode == mode,
                        onClick = { viewModel.onThemeChange(mode) },
                        label = { Text(stringResource(mode.labelRes())) },
                    )
                }
            }
            // The distance filter only exists for customers
            if (state.role == UserRole.CUSTOMER) {
                Text(stringResource(R.string.profile_default_distance), style = MaterialTheme.typography.labelLarge)
                DistanceSlider(state.defaultDistanceKm, viewModel::onDefaultDistanceChange)
            }

            HorizontalDivider()
            LogoutButton(onLogout, Modifier.fillMaxWidth())
        }
    }
}

/** Red, like every destructive action (see UI/UI.md). */
@Composable
private fun LogoutButton(onLogout: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onLogout,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = modifier,
    ) {
        Text(stringResource(R.string.logout))
    }
}

@Composable
private fun SectionLabel(@StringRes text: Int) {
    Text(stringResource(text), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun InfoRow(@StringRes label: Int, value: String) {
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@StringRes
private fun UserRole.labelRes(): Int = when (this) {
    UserRole.CUSTOMER -> R.string.role_customer
    UserRole.MERCHANT -> R.string.role_merchant
}

@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}
