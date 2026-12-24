package com.tokoberas.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tokoberas.app.data.RiceItem

/** STK-07: notifikasi stok menipis. Izin notifikasi bersifat opsional. */
class Notifier(private val ctx: Context) {
    private val channelId = "low_stock"

    init {
        val ch = NotificationChannel(channelId, "Stok menipis", NotificationManager.IMPORTANCE_DEFAULT)
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    @SuppressLint("MissingPermission")
    fun lowStock(items: List<RiceItem>) {
        if (items.isEmpty()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        items.forEach {
            val text = if (it.stock <= 0.0) "${it.name} (${it.quality}) habis" else "${it.name} (${it.quality}) tersisa ${Fmt.kg(it.stock)}"
            val n = NotificationCompat.Builder(ctx, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Stok menipis")
                .setContentText(text)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(ctx).notify(it.id.toInt(), n)
        }
    }
}
