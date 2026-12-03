package br.com.solskedelabs.baixols.feature.settings

import android.content.Intent
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import br.com.solskedelabs.baixols.core.security.InstagramSessionManager
import br.com.solskedelabs.baixols.core.design.LocalBaiXolsStrings

@Composable
fun InstagramSessionControls(session: InstagramSessionManager) {
    val connected by session.isConnected.collectAsState()
    val context = LocalContext.current
    val english = LocalBaiXolsStrings.current.settingsAppearance == "Appearance"
    Text(if (english) "Optional session saved only on this device. Instagram may limit your account."
        else "Sessão opcional salva neste aparelho. O Instagram pode limitar sua conta.")
    Text(if (connected) { if (english) "Session saved" else "Sessão salva" }
        else { if (english) "Disconnected" else "Desconectado" })
    TextButton(onClick = { context.startActivity(Intent(context, InstagramLoginActivity::class.java).putExtra("english", english)) }) {
        Text(if (english) "Connect Instagram on this device" else "Conectar Instagram neste aparelho")
    }
    if (connected) TextButton(onClick = { session.clearSession() }) {
        Text(if (english) "Sign out and delete session" else "Sair e apagar sessão")
    }
}
