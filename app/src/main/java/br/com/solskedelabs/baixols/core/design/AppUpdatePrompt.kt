package br.com.solskedelabs.baixols.core.design

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import br.com.solskedelabs.baixols.core.network.*
import kotlinx.coroutines.launch

@Composable
fun AppUpdatePrompt(manual: Boolean = false) {
    val context = LocalContext.current
    val english = LocalBaiXolsStrings.current.navHome == "Home"
    var available by remember { mutableStateOf<ReleaseUpdateManifest?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val check: suspend () -> Unit = {
        checking = true
        try {
            when (val result = AppUpdateChecker.check()) {
                is UpdateCheckResult.Available -> available = result.manifest
                UpdateCheckResult.UpToDate -> if (manual) message = if (english) "You are up to date." else "Você já está na versão mais recente."
                is UpdateCheckResult.Invalid -> if (manual) message = result.reason
                UpdateCheckResult.Disabled -> Unit
            }
        } finally { checking = false }
    }
    if (manual) {
        TextButton(enabled = !checking, onClick = { scope.launch { check() } }) {
            Text(if (checking) { if (english) "Checking…" else "Consultando…" }
                else { if (english) "Check for updates" else "Verificar atualizações" })
        }
    } else {
        LaunchedEffect(Unit) { check() }
    }
    available?.let { update ->
        AlertDialog(
            onDismissRequest = { available = null },
            title = { Text(if (english) "Update available: ${update.versionName}" else "Nova versão: ${update.versionName}") },
            text = { Text(update.changelog.take(1500) + if (english) "\nDownload opens in your browser. Open the downloaded APK to update."
                else "\nO download abre no navegador. Abra o APK baixado para atualizar.") },
            confirmButton = {
                TextButton(onClick = {
                    available = null
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.apkUrl))) }
                        .onFailure { message = if (english) "No browser available." else "Nenhum navegador disponível." }
                }) { Text(if (english) "Download update" else "Baixar atualização") }
            },
            dismissButton = { TextButton(onClick = { available = null }) { Text(if (english) "Later" else "Depois") } },
        )
    }
    message?.let { info ->
        AlertDialog(onDismissRequest = { message = null }, title = { Text(if (english) "Updates" else "Atualizações") },
            text = { Text(info) }, confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } })
    }
}
