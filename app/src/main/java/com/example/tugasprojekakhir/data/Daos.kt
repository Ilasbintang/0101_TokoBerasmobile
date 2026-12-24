package com.tokoberas.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert suspend fun insert(u: User): Long
    @Update suspend fun update(u: User)
    @Query("SELECT * FROM users ORDER BY id") fun observeAll(): Flow<List<User>>
    @Query("SELECT * FROM users WHERE active = 1 ORDER BY id") suspend fun activeUsers(): List<User>
    @Query("SELECT * FROM users WHERE id = :id") suspend fun get(id: Long): User?
    @Query("SELECT COUNT(*) FROM users") suspend fun count(): Int
}

@Dao
interface StoreDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(p: StoreProfile)
    @Query("SELECT * FROM store_profile WHERE id = 1") fun observe(): Flow<StoreProfile?>
    @Query("SELECT * FROM store_profile WHERE id = 1") suspend fun get(): StoreProfile?
}

@Dao
interface MasterDao {
    @Query("SELECT * FROM rice_types ORDER BY name") fun observeTypes(): Flow<List<RiceType>>
    @Query("SELECT * FROM rice_qualities ORDER BY name") fun observeQualities(): Flow<List<RiceQuality>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertType(t: RiceType): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertQuality(q: RiceQuality): Long
}

@Dao
interface ItemDao {
    @Insert suspend fun insert(i: RiceItem): Long
    @Update suspend fun update(i: RiceItem)
    @Delete suspend fun delete(i: RiceItem)
    @Query("SELECT * FROM rice_items ORDER BY name COLLATE NOCASE") fun observeAll(): Flow<List<RiceItem>>
    @Query("SELECT * FROM rice_items ORDER BY name COLLATE NOCASE") suspend fun all(): List<RiceItem>
    @Query("SELECT * FROM rice_items WHERE id = :id") suspend fun get(id: Long): RiceItem?
    @Query("SELECT * FROM rice_items WHERE id IN (:ids)") suspend fun getMany(ids: List<Long>): List<RiceItem>
    @Query("SELECT COUNT(*) FROM transaction_items WHERE itemId = :id") suspend fun usageCount(id: Long): Int
    @Query("SELECT COUNT(*) FROM rice_items WHERE name = :name COLLATE NOCASE AND type = :type AND quality = :quality AND id != :excludeId")
    suspend fun duplicateCount(name: String, type: String, quality: String, excludeId: Long): Int
    @Query("SELECT COUNT(*) FROM rice_items WHERE code = :code COLLATE NOCASE AND id != :excludeId")
    suspend fun codeCount(code: String, excludeId: Long): Int
    @Query("SELECT COALESCE(MAX(id), 0) FROM rice_items") suspend fun maxId(): Long
}

@Dao
interface MovementDao {
    @Insert suspend fun insert(m: StockMovement): Long

    @Query(
        "SELECT * FROM stock_movements WHERE time BETWEEN :from AND :to " +
            "AND (:itemId IS NULL OR itemId = :itemId) AND (:kind IS NULL OR kind = :kind) " +
            "ORDER BY time DESC, id DESC LIMIT 1000"
    )
    fun observe(from: Long, to: Long, itemId: Long?, kind: String?): Flow<List<StockMovement>>

    @Query("SELECT * FROM stock_movements WHERE time >= :from") suspend fun since(from: Long): List<StockMovement>
}

@Dao
interface TransactionDao {
    @Insert suspend fun insert(t: SalesTransaction): Long
    @Insert suspend fun insertItem(i: TransactionItem): Long
    @Update suspend fun update(t: SalesTransaction)

    @Query("SELECT * FROM sales_transactions WHERE id = :id") suspend fun get(id: Long): SalesTransaction?
    @Query("SELECT * FROM transaction_items WHERE transactionId = :id ORDER BY id") suspend fun itemsOf(id: Long): List<TransactionItem>

    @Query(
        "SELECT * FROM sales_transactions WHERE time BETWEEN :from AND :to " +
            "AND (:userId IS NULL OR userId = :userId) ORDER BY time DESC, id DESC"
    )
    fun observeBetween(from: Long, to: Long, userId: Long?): Flow<List<SalesTransaction>>

    @Query("SELECT * FROM sales_transactions WHERE time BETWEEN :from AND :to") suspend fun between(from: Long, to: Long): List<SalesTransaction>

    @Query(
        "SELECT ti.* FROM transaction_items ti JOIN sales_transactions t ON t.id = ti.transactionId " +
            "WHERE t.time BETWEEN :from AND :to AND t.status = 'SELESAI'"
    )
    suspend fun soldItemsBetween(from: Long, to: Long): List<TransactionItem>

    @Query("SELECT COUNT(*) FROM sales_transactions WHERE time BETWEEN :from AND :to") suspend fun countBetween(from: Long, to: Long): Int
}

@Dao
interface AuditDao {
    @Insert suspend fun insert(a: AuditLog)
}
