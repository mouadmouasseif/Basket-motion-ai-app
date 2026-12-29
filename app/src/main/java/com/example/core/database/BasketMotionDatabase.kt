package com.example.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface BasketMotionDao {
    @Query("SELECT * FROM local_training_sessions WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeSessions(userId: String): Flow<List<LocalTrainingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: LocalTrainingSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSessions(sessions: List<LocalTrainingSessionEntity>)

    @Query("SELECT * FROM local_training_sessions WHERE userId = :userId AND syncedToCloud = 0")
    suspend fun getPendingSyncSessions(userId: String): List<LocalTrainingSessionEntity>

    @Query("SELECT COUNT(*) FROM local_training_sessions WHERE userId = :userId AND syncedToCloud = 0")
    fun observePendingSyncCount(userId: String): Flow<Int>

    @Query("UPDATE local_training_sessions SET syncedToCloud = 1 WHERE id = :sessionId")
    suspend fun markSessionSynced(sessionId: String)

    @Query("DELETE FROM local_training_sessions WHERE userId = :userId")
    suspend fun clearUserSessions(userId: String)

    @Query("SELECT * FROM local_exercise_progress WHERE userId = :userId")
    fun observeExerciseProgress(userId: String): Flow<List<LocalExerciseProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseProgress(progress: LocalExerciseProgressEntity)

    @Query("DELETE FROM local_exercise_progress WHERE userId = :userId")
    suspend fun clearUserExerciseProgress(userId: String)
}

@Database(
    entities = [LocalTrainingSessionEntity::class, LocalExerciseProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BasketMotionDatabase : RoomDatabase() {
    abstract fun basketMotionDao(): BasketMotionDao

    companion object {
        @Volatile
        private var INSTANCE: BasketMotionDatabase? = null

        fun getInstance(context: Context): BasketMotionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BasketMotionDatabase::class.java,
                    "basketmotion_cache.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
