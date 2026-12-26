package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.SensitivityProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface SensiDao {
    @Query("SELECT * FROM sensitivity_profiles ORDER BY createdAt DESC")
    fun getAllProfiles(): Flow<List<SensitivityProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: SensitivityProfile): Long

    @Query("DELETE FROM sensitivity_profiles WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Database(entities = [SensitivityProfile::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sensiDao(): SensiDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "trick_sensi_db"
                ).build().also { INSTANCE = it }
            }
    }
}

class SensiRepository(private val dao: SensiDao) {
    val savedProfiles: Flow<List<SensitivityProfile>> = dao.getAllProfiles()

    suspend fun saveProfile(profile: SensitivityProfile): Long =
        dao.insertProfile(profile.copy(id = 0, createdAt = System.currentTimeMillis()))

    suspend fun deleteProfile(id: Int) = dao.deleteById(id)
}
