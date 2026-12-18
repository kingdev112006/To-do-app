package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(
  tableName = "users",
  indices = [Index(value = ["email"], unique = true)],
)
data class UserEntity(
  @PrimaryKey val id: String,
  val fullName: String,
  val email: String,
  val passwordHash: String,
  val phone: String = "",
  val bio: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "tasks",
  indices = [Index(value = ["userId"])],
)
data class TaskEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val title: String,
  val description: String,
  val priority: String,
  val dueDate: String,
  val dueTime: String,
  val status: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface UserDao {
  @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
  suspend fun findByEmail(email: String): UserEntity?

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  suspend fun findById(id: String): UserEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(user: UserEntity)

  @Update
  suspend fun update(user: UserEntity)
}

@Dao
interface TaskDao {
  @Query("SELECT * FROM tasks WHERE userId = :userId ORDER BY dueDate ASC, dueTime ASC")
  fun observeTasksByOwner(userId: String): Flow<List<TaskEntity>>

  @Query("SELECT * FROM tasks WHERE userId = :userId")
  suspend fun getTasksByOwner(userId: String): List<TaskEntity>

  @Query("SELECT * FROM tasks WHERE id = :taskId AND userId = :userId LIMIT 1")
  suspend fun getOwnedTask(taskId: String, userId: String): TaskEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(task: TaskEntity)

  @Update
  suspend fun update(task: TaskEntity)

  @Query("DELETE FROM tasks WHERE id = :taskId AND userId = :userId")
  suspend fun deleteOwnedTask(taskId: String, userId: String): Int
}

@Database(
  entities = [UserEntity::class, TaskEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun userDao(): UserDao
  abstract fun taskDao(): TaskDao

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "personal_todo_sandbox.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
