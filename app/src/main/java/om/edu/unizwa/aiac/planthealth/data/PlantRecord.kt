package om.edu.unizwa.aiac.planthealth.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plant_records")
data class PlantRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val leafArea: Double,
    val damagePercentage: Double,
    val latitude: Double,
    val longitude: Double
)
