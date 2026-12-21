package com.doomendsells.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val brand: String,
    val category: String,
    val price: Long,
    val imageUrl: String,
    val description: String = "Curated luxury selection"
)

@Entity(tableName = "cart_items", primaryKeys = ["productId"])
data class CartItemEntity(val productId: Int, val quantity: Int)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val total: Long,
    val syncStatus: String = "PENDING"
)

@Dao
interface StoreDao {
    @Query("SELECT * FROM products ORDER BY id")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM cart_items")
    fun observeCart(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items")
    suspend fun observeCartSnapshot(): List<CartItemEntity>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun productCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(items: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    suspend fun removeCartItem(productId: Int)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProduct(id: Int): ProductEntity?

    @Insert
    suspend fun insertOrder(order: OrderEntity): Long

    @Query("SELECT * FROM orders WHERE syncStatus = 'PENDING' ORDER BY createdAt")
    suspend fun pendingOrders(): List<OrderEntity>

    @Query("UPDATE orders SET syncStatus = 'SYNCED' WHERE id = :id")
    suspend fun markOrderSynced(id: Long)
}

@Database(
    entities = [ProductEntity::class, CartItemEntity::class, OrderEntity::class],
    version = 1,
    exportSchema = true
)
abstract class StoreDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao

    companion object {
        @Volatile private var INSTANCE: StoreDatabase? = null

        fun get(context: Context): StoreDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StoreDatabase::class.java,
                    "doom_end_sells.db"
                ).build().also { INSTANCE = it }
            }
    }
}

val starterProducts = listOf(
    ProductEntity(1, "Chronos Automatic", "ATELIER NOIR", "Watches", 28_500_000, "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=900"),
    ProductEntity(2, "Noir Signature Bag", "MAISON ÉLÉGANCE", "Fashion", 18_900_000, "https://images.unsplash.com/photo-1584917865442-de89df76afd3?w=900"),
    ProductEntity(3, "Aether Headphones", "AETHER LAB", "Tech", 7_650_000, "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=900"),
    ProductEntity(4, "Sculpture Sneakers", "FORME STUDIO", "Fashion", 4_200_000, "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=900"),
    ProductEntity(5, "Obsidian Camera", "OPTIK / 01", "Tech", 32_400_000, "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=900"),
    ProductEntity(6, "Minimalist Chair", "OBJECT HOUSE", "Lifestyle", 12_600_000, "https://images.unsplash.com/photo-1503602642458-232111445657?w=900"),
    ProductEntity(7, "Lunar Timepiece", "ATELIER NOIR", "Watches", 41_200_000, "https://images.unsplash.com/photo-1524805444758-089113d48a6d?w=900"),
    ProductEntity(8, "Silk Evening Wear", "MAISON ÉLÉGANCE", "Fashion", 9_500_000, "https://images.unsplash.com/photo-1539109136881-3be0616acf4b?w=900")
)
