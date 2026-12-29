package com.github.avbox.osc.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import com.github.avbox.osc.R
import com.github.avbox.osc.boot.AppBootstrap
import com.github.avbox.osc.ui.base.BaseActivity
import com.github.avbox.osc.ui.components.AVBoxAlertDialog
import com.github.avbox.osc.ui.components.LocalSheetDismiss
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.osc.ui.components.SheetHostScaffold
import com.github.avbox.osc.ui.page.AdvancedSettingsActions
import com.github.avbox.osc.ui.page.AdvancedSettingsScreen
import com.github.avbox.osc.ui.page.AdvancedSettingsUi
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.settings.AppThemeHost
import com.github.avbox.osc.util.AdvancedBackup
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.github.avbox.osc.util.restartApp
import com.github.avbox.shared.ui.resources.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.jetbrains.compose.resources.stringResource

class AdvancedSettingsActivity : BaseActivity() {

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, AdvancedSettingsActivity::class.java))
        }
    }

    private var userAgent by mutableStateOf("")
    private var showRestartDialog by mutableStateOf(false)

    private val createBackupLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@registerForActivityResult
            val ok = runCatching {
                contentResolver.openOutputStream(uri)?.use { it.write(AdvancedBackup.export(this).toByteArray()) }
            }.isSuccess
            PlatformToast.show(
                getString(if (ok) R.string.advanced_toast_exported else R.string.advanced_toast_export_failed),
            )
        }

    private val pickBackupLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            val text = runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            val ok = !text.isNullOrEmpty() && AdvancedBackup.import(this, text)
            if (ok) {
                showRestartDialog = true
            } else {
                PlatformToast.show(getString(R.string.advanced_toast_import_invalid))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppBootstrap.start()
    }

    override fun init() {
        enableTransparentEdgeToEdge()
        userAgent = readUserAgent()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
        findViewById<ComposeView>(R.id.compose_view).setContent {
            AppThemeHost {
                SheetHostScaffold {
                    AdvancedSettingsScreen(
                        ui = AdvancedSettingsUi(currentUserAgent = userAgent),
                        actions = AdvancedSettingsActions(
                            onSaveUserAgent = { ua -> saveUserAgent(ua) },
                            onBackup = { createBackupLauncher.launch(defaultBackupFileName()) },
                            onRestore = {
                                pickBackupLauncher.launch(
                                    arrayOf("application/json", "application/octet-stream", "*/*"),
                                )
                            },
                        ),
                        onNavigateBack = { finish() },
                    )
                    if (showRestartDialog) {
                        AVBoxAlertDialog(
                            onDismissRequest = { showRestartDialog = false },
                            title = { Text(stringResource(Res.string.advanced_restore_restart_title)) },
                            text = { Text(stringResource(Res.string.advanced_restore_restart_text)) },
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
                                        showRestartDialog = false
                                        restartApp(applicationContext)
                                    }
                                }) {
                                    Text(stringResource(Res.string.advanced_restart_now))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    private fun readUserAgent(): String =
        KV.get<String>(KVKeys.CUSTOM_USER_AGENT).orEmpty()

    private fun saveUserAgent(ua: String) {
        val ok = runCatching {
            if (ua.isEmpty()) {
                KV.delete(KVKeys.CUSTOM_USER_AGENT)
            } else {
                KV.put(KVKeys.CUSTOM_USER_AGENT, ua)
            }
        }.isSuccess
        userAgent = ua
        PlatformToast.show(
            getString(if (ok) R.string.advanced_toast_saved else R.string.advanced_toast_save_failed),
        )
    }

    private fun defaultBackupFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "avbox_backup_$stamp.json"
    }
}
