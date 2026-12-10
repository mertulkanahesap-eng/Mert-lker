package com.example.data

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

@Entity(tableName = "custom_exercises")
data class CustomExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscle: String,
    val subMuscle: String,
    val equipment: String,
    val desc: String
)

@Entity(tableName = "favorite_exercises")
data class FavoriteEntity(
    @PrimaryKey val exerciseId: String
)

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val dateMillis: Long,
    val durationSec: Long,
    val notes: String,
    val exercisesJson: String
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val exercisesJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "measurements")
data class MeasurementEntity(
    @PrimaryKey val id: String,
    val dateMillis: Long,
    val weightKg: Double?,
    val waistCm: Double?,
    val chestCm: Double?,
    val armCm: Double?,
    val thighCm: Double?,
    val bodyFatPct: Double?
)

@Dao
interface FitTrackDao {
    @Query("SELECT * FROM custom_exercises")
    fun observeCustomExercises(): Flow<List<CustomExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomExercise(item: CustomExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomExercises(items: List<CustomExerciseEntity>)

    @Query("DELETE FROM custom_exercises")
    suspend fun clearCustomExercises()

    @Query("SELECT exerciseId FROM favorite_exercises")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorites(items: List<FavoriteEntity>)

    @Query("DELETE FROM favorite_exercises WHERE exerciseId = :id")
    suspend fun deleteFavorite(id: String)

    @Query("DELETE FROM favorite_exercises")
    suspend fun clearFavorites()

    @Query("SELECT * FROM workouts ORDER BY dateMillis DESC")
    fun observeWorkouts(): Flow<List<WorkoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(item: WorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkouts(items: List<WorkoutEntity>)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: String)

    @Query("DELETE FROM workouts")
    suspend fun clearWorkouts()

    @Query("SELECT * FROM templates ORDER BY createdAt DESC")
    fun observeTemplates(): Flow<List<TemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(item: TemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(items: List<TemplateEntity>)

    @Query("DELETE FROM templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)

    @Query("DELETE FROM templates")
    suspend fun clearTemplates()

    @Query("SELECT * FROM measurements ORDER BY dateMillis ASC")
    fun observeMeasurements(): Flow<List<MeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(item: MeasurementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurements(items: List<MeasurementEntity>)

    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun deleteMeasurement(id: String)

    @Query("DELETE FROM measurements")
    suspend fun clearMeasurements()
}

@Database(
    entities = [
        CustomExerciseEntity::class,
        FavoriteEntity::class,
        WorkoutEntity::class,
        TemplateEntity::class,
        MeasurementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FitTrackDatabase : RoomDatabase() {
    abstract fun fitTrackDao(): FitTrackDao

    companion object {
        @Volatile
        private var INSTANCE: FitTrackDatabase? = null

        fun getInstance(context: Context): FitTrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitTrackDatabase::class.java,
                    "fittrack_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
