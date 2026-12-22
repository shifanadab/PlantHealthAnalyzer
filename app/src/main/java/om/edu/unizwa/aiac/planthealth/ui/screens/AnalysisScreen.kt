package om.edu.unizwa.aiac.planthealth.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import om.edu.unizwa.aiac.planthealth.data.PlantDatabase
import om.edu.unizwa.aiac.planthealth.data.PlantRecord
import om.edu.unizwa.aiac.planthealth.utils.LocationHelper

data class AnalysisResult(
    val totalLeafAreaCm2: Double,
    val damagePercentage: Double,
    val healthyPercentage: Double,
    val latitude: Double,
    val longitude: Double,
    val isSaved: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    imageByteArray: ByteArray,
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Persist draft input across process death (Rule 4.6)
    val draftPrefs = remember(context) {
        context.getSharedPreferences("analysis_draft_prefs", Context.MODE_PRIVATE)
    }
    var referenceSizeInput by rememberSaveable {
        mutableStateOf(draftPrefs.getString("reference_size_draft", "1.0") ?: "1.0")
    }

    var isAnalyzing by remember { mutableStateOf(false) }
    var analysisResult by remember { mutableStateOf<AnalysisResult?>(null) }
    var statusMessage by remember { mutableStateOf("") }

    val bitmap = remember(imageByteArray) {
        try {
            BitmapFactory.decodeByteArray(imageByteArray, 0, imageByteArray.size)
        } catch (e: Exception) {
            null
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Permissions updated
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Plant Health Analysis") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Captured Image Card
            if (bitmap != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Captured Leaf Image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // Reference Object Input Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Reference Object Calibration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Enter the known surface area of your reference object (e.g. coin or square marker in cm²):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = referenceSizeInput,
                        onValueChange = { newValue ->
                            referenceSizeInput = newValue
                            draftPrefs.edit().putString("reference_size_draft", newValue).apply()
                            analysisResult = null
                        },
                        label = { Text("Reference Size (cm²)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Analyze & Save Button
            Button(
                onClick = {
                    val refSize = referenceSizeInput.toDoubleOrNull()
                    if (refSize == null || refSize <= 0.0) {
                        Toast.makeText(context, "Please enter a valid positive reference size", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (!LocationHelper.hasLocationPermission(context)) {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }

                    isAnalyzing = true
                    statusMessage = "Running Python analysis..."

                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            // 1. Initialize Chaquopy Python
                            if (!Python.isStarted()) {
                                Python.start(AndroidPlatform(context))
                            }
                            val py = Python.getInstance()
                            val module = py.getModule("plant_analysis")

                            // 2. Call Python plant_analysis script
                            val pyResult = module.callAttr(
                                "analyze_plant_image",
                                imageByteArray,
                                refSize
                            )

                            val leafArea = pyResult.callAttr("get", "total_leaf_area_cm2")?.toDouble() ?: 0.0
                            val damagePct = pyResult.callAttr("get", "damage_percentage")?.toDouble() ?: 0.0
                            val healthyPct = pyResult.callAttr("get", "healthy_percentage")?.toDouble() ?: 0.0

                            statusMessage = "Fetching GPS coordinates..."

                            // 3. Get GPS Location
                            val location = LocationHelper.getCurrentLocation(context)
                            val latitude = location?.latitude ?: 0.0
                            val longitude = location?.longitude ?: 0.0

                            statusMessage = "Saving record to database..."

                            // 4. Save to Room Database
                            val record = PlantRecord(
                                leafArea = leafArea,
                                damagePercentage = damagePct,
                                latitude = latitude,
                                longitude = longitude
                            )
                            PlantDatabase.getDatabase(context).plantDao().insertRecord(record)

                            withContext(Dispatchers.Main) {
                                isAnalyzing = false
                                analysisResult = AnalysisResult(
                                    totalLeafAreaCm2 = leafArea,
                                    damagePercentage = damagePct,
                                    healthyPercentage = healthyPct,
                                    latitude = latitude,
                                    longitude = longitude,
                                    isSaved = true
                                )
                                Toast.makeText(context, "Record analyzed and saved!", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                isAnalyzing = false
                                statusMessage = ""
                                Toast.makeText(context, "Analysis Error: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                enabled = !isAnalyzing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isAnalyzing) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(statusMessage)
                } else {
                    Icon(imageVector = Icons.Default.Analytics, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyze Leaf & Save Record", fontSize = 16.sp)
                }
            }

            // Results Card
            analysisResult?.let { result ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Analysis Results",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (result.isSaved) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Saved",
                                        tint = Color(0xFF2E7D32)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Saved",
                                        color = Color(0xFF2E7D32),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Total Leaf Area
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Total Leaf Area:", fontWeight = FontWeight.Medium)
                            Text("${result.totalLeafAreaCm2} cm²", fontWeight = FontWeight.Bold)
                        }

                        // Healthy Area %
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Healthy Area:", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                                Text("${result.healthyPercentage}%", fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (result.healthyPercentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                color = Color(0xFF2E7D32),
                                trackColor = Color(0xFFC8E6C9),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }

                        // Damaged Area %
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Damaged Area:", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                                Text("${result.damagePercentage}%", fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { (result.damagePercentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                color = Color(0xFFC62828),
                                trackColor = Color(0xFFFFCDD2),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }

                        // Location Info
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Location",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "GPS: Lat ${String.format(Locale.US, "%.4f", result.latitude)}, Long ${String.format(Locale.US, "%.4f", result.longitude)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Navigation Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Re-take Photo")
                }

                Button(
                    onClick = onNavigateToHistory,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.History, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View History")
                }
            }
        }
    }
}