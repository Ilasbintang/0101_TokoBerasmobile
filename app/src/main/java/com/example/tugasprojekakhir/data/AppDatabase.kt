package com.tokoberas.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        User::class, StoreProfile::class, RiceType::class, RiceQuality::class, RiceItem::class,
        StockMovement::class, SalesTransaction::class, TransactionItem::class, AuditLog::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun storeDao(): StoreDao
    abstract fun masterDao(): MasterDao
    abstract fun itemDao(): ItemDao
    abstract fun movementDao(): MovementDao
    abstract fun transactionDao(): TransactionDao
    abstract fun auditDao(): AuditDao

    companion object {
        const val NAME = "toko_beras.db"
        const val VERSION = 1

        // OTH-01: tidak memakai migrasi destruktif. Setiap perubahan skema wajib menyertakan Migration.
        fun build(ctx: Context): AppDatabase =
            Room.databaseBuilder(ctx, AppDatabase::class.java, NAME)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Data master awal (INV-02)
                        listOf("Ramos", "Mentik", "Pandan Wangi", "Rojolele", "IR64")
                            .forEach { db.execSQL("INSERT INTO rice_types(name) VALUES ('$it')") }
                        listOf("Premium", "Medium", "Standar")
                            .forEach { db.execSQL("INSERT INTO rice_qualities(name) VALUES ('$it')") }
                    }
                })
                .build()
    }
}
