package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.AVBoxAlertDialog
import com.github.avbox.osc.ui.components.AppTopBarScaffold
import com.github.avbox.osc.ui.components.LocalSheetDismiss
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.osc.ui.components.SettingsCard
import com.github.avbox.osc.ui.components.SettingsCardPosition
import com.github.avbox.osc.ui.components.SettingsGroup
import com.github.avbox.osc.ui.components.SettingsRow
import com.github.avbox.osc.ui.components.TopBarActionBox
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

data class AdvancedSettingsUi(
    val currentUserAgent: String = "",
)

data class AdvancedSettingsActions(
    val onSaveUserAgent: (String) -> Unit = {},
    val onBackup: () -> Unit = {},
    val onRestore: () -> Unit = {},
)

@Composable
fun AdvancedSettingsScreen(
    ui: AdvancedSettingsUi,
    actions: AdvancedSettingsActions,
    onNavigateBack: () -> Unit,
) {
    val listState = rememberScrollState()
    var showUaDialog by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }

    AppTopBarScaffold(
        titleContent = {
            Text(
                text = stringResource(Res.string.settings_advanced),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        navigationIcon = {
            TopBarActionBox(Res.drawable.ic_arrow_left, stringResource(Res.string.common_back), onClick = onNavigateBack)
        },
    ) { topPad, _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(listState)
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
        ) {
            Spacer(Modifier.height(topPad + 8.dp))

            SettingsGroup(title = stringResource(Res.string.advanced_group_ua)) {
                SettingsCard(SettingsCardPosition.SINGLE) {
                    SettingsRow(
                        title = stringResource(Res.string.advanced_custom_user_agent),
                        subtitle = if (ui.currentUserAgent.isEmpty()) {
                            stringResource(Res.string.advanced_custom_user_agent_unset)
                        } else {
                            ui.currentUserAgent
                        },
                        leadingIconRes = Res.drawable.ic_pref_language,
                        onClick = { showUaDialog = true },
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            SettingsGroup(title = stringResource(Res.string.advanced_group_config)) {
                SettingsCard(SettingsCardPosition.FIRST) {
                    SettingsRow(
                        title = stringResource(Res.string.advanced_backup),
                        subtitle = stringResource(Res.string.advanced_backup_subtitle),
                        leadingIconRes = Res.drawable.ic_backup_export,
                        onClick = actions.onBackup,
                    )
                }
                SettingsCard(SettingsCardPosition.LAST) {
                    SettingsRow(
                        title = stringResource(Res.string.advanced_restore),
                        subtitle = stringResource(Res.string.advanced_restore_subtitle),
                        leadingIconRes = Res.drawable.ic_backup_import,
                        onClick = { showRestoreConfirm = true },
                    )
                }
            }

            Spacer(Modifier.height(64.dp))
        }
    }

    if (showUaDialog) {
        var input by remember(showUaDialog, ui.currentUserAgent) { mutableStateOf(ui.currentUserAgent) }
        AVBoxAlertDialog(
            onDismissRequest = { showUaDialog = false },
            title = { Text(stringResource(Res.string.advanced_ua_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(Res.string.advanced_ua_dialog_hint)) },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                )
            },
            dismissButton = {
                val dismiss = LocalSheetDismiss.current
                TextButton(onClick = { dismiss() }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            },
            confirmButton = {
                val dismissThen = LocalSheetDismissThen.current
                TextButton(onClick = {
                    dismissThen {
                        actions.onSaveUserAgent(input.trim())
                        showUaDialog = false
                    }
                }) {
                    Text(stringResource(Res.string.common_confirm))
                }
            },
        )
    }

    if (showRestoreConfirm) {
        AVBoxAlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text(stringResource(Res.string.advanced_restore_confirm_title)) },
            text = { Text(stringResource(Res.string.advanced_restore_confirm_text)) },
            dismissButton = {
                val dismiss = LocalSheetDismiss.current
                TextButton(onClick = { dismiss() }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            },
            confirmButton = {
                val dismissThen = LocalSheetDismissThen.current
                TextButton(onClick = {
                    dismissThen {
                        actions.onRestore()
                        showRestoreConfirm = false
                    }
                }) {
                    Text(stringResource(Res.string.common_confirm))
                }
            },
        )
    }
}
