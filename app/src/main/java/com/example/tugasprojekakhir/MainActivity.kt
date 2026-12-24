package com.example.tugasprojekakhir

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.tokoberas.app.ui.AppRoot
import com.tokoberas.app.ui.LocalContainer
import com.tokoberas.app.ui.theme.TokoBerasTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as TokoBerasApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val user by container.session.user.collectAsState()
            // SEC-06: cegah tangkapan layar saat layar PIN tampil
            LaunchedEffect(user == null) {
                if (user == null) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            // STK-07: izin notifikasi (opsional)
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            CompositionLocalProvider(LocalContainer provides container) {
                TokoBerasTheme { AppRoot(container) }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        container.prefs.backgroundAt = System.currentTimeMillis()
    }

    /** REQ-AUT-02: kunci ulang bila aplikasi di latar belakang lebih dari 5 menit. */
    override fun onStart() {
        super.onStart()
        val bg = container.prefs.backgroundAt
        if (bg > 0 && System.currentTimeMillis() - bg > 5 * 60_000L) container.session.logout()
    }
}

/** Memulai ulang aplikasi (dipakai setelah pemulihan data). */
fun restartApp(ctx: Context) {
    val intent = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)!!
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    ctx.startActivity(intent)
    Runtime.getRuntime().exit(0)
}
