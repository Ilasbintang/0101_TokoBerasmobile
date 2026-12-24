package com.tokoberas.app

import android.app.Application
import android.content.Context
import com.tokoberas.app.data.AppDatabase
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.Session
import com.tokoberas.app.util.Notifier

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("toko_beras", Context.MODE_PRIVATE)

    var lastBackup: Long
        get() = sp.getLong("lastBackup", 0L)
        set(v) = sp.edit().putLong("lastBackup", v).apply()

    /** Draf keranjang "itemId:qty;itemId:qty" (POS-11). */
    var cartDraft: String
        get() = sp.getString("cartDraft", "") ?: ""
        set(v) = sp.edit().putString("cartDraft", v).apply()

    var backgroundAt: Long
        get() = sp.getLong("backgroundAt", 0L)
        set(v) = sp.edit().putLong("backgroundAt", v).apply()
}

class AppContainer(ctx: Context) {
    val prefs = Prefs(ctx)
    val session = Session()
    val db: AppDatabase = AppDatabase.build(ctx)
    val repo = Repository(ctx, db, session, prefs, Notifier(ctx))
}

class TokoBerasApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
