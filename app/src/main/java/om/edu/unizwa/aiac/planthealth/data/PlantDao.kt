package om.edu.unizwa.aiac.planthealth.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlantDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: PlantRecord): Long

    @Query("SELECT * FROM plant_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<PlantRecord>>

    @Query("SELECT * FROM plant_records ORDER BY timestamp DESC")
    suspend fun getAllRecordsList(): List<PlantRecord>

    @Delete
    suspend fun deleteRecord(record: PlantRecord)

    @Query("DELETE FROM plant_records WHERE id = :id")
    suspend fun deleteRecordById(id: Long)
}
