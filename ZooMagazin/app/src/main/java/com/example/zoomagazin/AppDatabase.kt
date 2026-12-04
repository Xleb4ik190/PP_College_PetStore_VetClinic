package com.example.zoomagazin

import android.content.Context
import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase

// ================= СУЩНОСТИ (ТАБЛИЦЫ) =================

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val firstName: String,
    val lastName: String,
    val patronymic: String? = null,
    val phone: String,
    val address: String? = null
) {
    val fullName: String
        get() = "$lastName $firstName ${patronymic ?: ""}".trim()
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val price: Int
)

@Entity(tableName = "warehouse")
data class WarehouseEntity(
    @PrimaryKey val productId: Int,
    var quantity: Int
)

@Entity(tableName = "pets")
data class PetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val species: String,
    val breed: String?,
    val ownerId: Int
)

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val totalPrice: Int,
    val status: String,
    val date: Long = System.currentTimeMillis(),
    val itemsDescription: String = "" // <-- ДОБАВЛЕНО: Состав заказа
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val petName: String,
    val service: String,
    val date: String,
    val status: String
)

data class OrderWithUser(
    val id: Int,
    val userId: Int,
    val totalPrice: Int,
    val status: String,
    val date: Long,
    val userName: String,
    val itemsDescription: String // <-- ДОБАВЛЕНО
)

// ================= DAO (ЗАПРОСЫ) =================

@Dao
interface ShopDao {
    // --- ПОЛЬЗОВАТЕЛИ ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity): Long
    @Update
    suspend fun updateUser(user: UserEntity)
    @Delete
    suspend fun deleteUser(user: UserEntity)
    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUserById(userId: Int): UserEntity?
    @Query("SELECT * FROM users")
    suspend fun getAllUsers(): List<UserEntity>
    @Query("SELECT * FROM users ORDER BY lastName ASC, firstName ASC")
    suspend fun getAllUsersSorted(): List<UserEntity>
    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUsersCount(): Int

    // --- ТОВАРЫ ---
    @Query("SELECT * FROM products")
    suspend fun getAllProducts(): List<ProductEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long
    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    // --- СКЛАД ---
    @Query("SELECT * FROM warehouse")
    suspend fun getAllWarehouseItems(): List<WarehouseEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWarehouseItem(item: WarehouseEntity)
    @Query("SELECT quantity FROM warehouse WHERE productId = :productId")
    suspend fun getQuantity(productId: Int): Int?
    @Query("UPDATE warehouse SET quantity = :newQuantity WHERE productId = :productId")
    suspend fun updateQuantity(productId: Int, newQuantity: Int)
    @Query("DELETE FROM warehouse WHERE productId = :productId")
    suspend fun deleteWarehouseItem(productId: Int)

    // --- ПИТОМЦЫ ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPet(pet: PetEntity): Long
    @Update
    suspend fun updatePet(pet: PetEntity)
    @Delete
    suspend fun deletePet(pet: PetEntity)
    @Query("SELECT * FROM pets ORDER BY name ASC")
    suspend fun getAllPetsList(): List<PetEntity>
    @Query("SELECT * FROM pets WHERE id = :id")
    suspend fun getPetById(id: Int): PetEntity?
    @Query("SELECT COUNT(*) FROM pets")
    suspend fun getPetsCount(): Int

    // --- ЗАКАЗЫ ---
    @Insert
    suspend fun insertOrder(order: OrderEntity): Long
    @Query("""
        SELECT orders.id, orders.userId, orders.totalPrice, orders.status, orders.date, orders.itemsDescription, users.lastName || ' ' || users.firstName AS userName 
        FROM orders 
        INNER JOIN users ON orders.userId = users.id 
        ORDER BY orders.date DESC
    """)
    suspend fun getAllOrdersWithUserNames(): List<OrderWithUser>
    @Query("UPDATE orders SET status = :newStatus WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: Int, newStatus: String)

    // --- ЗАПИСИ НА ПРИЁМ ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long
    @Update
    suspend fun updateAppointment(appointment: AppointmentEntity)
    @Delete
    suspend fun deleteAppointment(appointment: AppointmentEntity)
    @Query("SELECT * FROM appointments ORDER BY date ASC")
    suspend fun getAllAppointments(): List<AppointmentEntity>
    @Query("SELECT * FROM appointments WHERE id = :id")
    suspend fun getAppointmentById(id: Int): AppointmentEntity?
    @Delete
    suspend fun deleteOrder(order: OrderEntity)
}

// ================= БАЗА ДАННЫХ =================

@Database(
    entities = [
        UserEntity::class,
        ProductEntity::class,
        WarehouseEntity::class,
        PetEntity::class,
        OrderEntity::class,
        AppointmentEntity::class
    ],
    version = 6, // <-- УВЕЛИЧЕНО ДО 6
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shopDao(): ShopDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "zoomagazin_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}