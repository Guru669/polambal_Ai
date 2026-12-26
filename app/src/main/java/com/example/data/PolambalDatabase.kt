package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val username: String,
    val passwordHash: String,
    val displayName: String,
    val bio: String = "",
    val createdTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "username", defaultValue = "guest") val username: String = "guest",
    val characterId: String,
    val isUser: Boolean,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "shredded_frustrations")
data class ShreddedFrustrationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "username", defaultValue = "guest") val username: String = "guest",
    val frustrationText: String,
    val characterWitnessId: String,
    val characterComment: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface PolambalDao {
    // User management
    @Query("SELECT * FROM users WHERE username = :username")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY username ASC")
    fun getAllUsersFlow(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE username = :username")
    suspend fun deleteUser(username: String)

    // Chat queries partitioned by user
    @Query("SELECT * FROM chat_messages WHERE username = :username AND characterId = :characterId ORDER BY timestamp ASC")
    fun getChatHistoryFlow(username: String, characterId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE username = :username AND characterId = :characterId")
    suspend fun clearChatHistory(username: String, characterId: String)

    // Shredder queries partitioned by user
    @Query("SELECT * FROM shredded_frustrations WHERE username = :username ORDER BY timestamp DESC")
    fun getAllShreddedFrustrationsFlow(username: String): Flow<List<ShreddedFrustrationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShreddedFrustration(frustration: ShreddedFrustrationEntity)

    @Query("DELETE FROM shredded_frustrations WHERE id = :id")
    suspend fun deleteShreddedFrustrationById(id: Int)

    @Query("DELETE FROM shredded_frustrations WHERE username = :username")
    suspend fun clearAllShredded(username: String)
}

@Database(
    entities = [UserEntity::class, ChatMessageEntity::class, ShreddedFrustrationEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PolambalDatabase : RoomDatabase() {
    abstract fun polambalDao(): PolambalDao
}
