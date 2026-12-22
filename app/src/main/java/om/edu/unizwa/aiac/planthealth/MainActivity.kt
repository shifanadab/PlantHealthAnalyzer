package om.edu.unizwa.aiac.planthealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import om.edu.unizwa.aiac.planthealth.ui.screens.AnalysisScreen
import om.edu.unizwa.aiac.planthealth.ui.screens.CameraScreen
import om.edu.unizwa.aiac.planthealth.ui.screens.HistoryScreen
import om.edu.unizwa.aiac.planthealth.ui.theme.PlantHealthAnalyzerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PlantHealthAnalyzerTheme {
                PlantHealthAppNav()
            }
        }
    }
}

@Composable
fun PlantHealthAppNav() {
    val navController = rememberNavController()
    var capturedImageByteArray by remember { mutableStateOf<ByteArray?>(null) }

    NavHost(
        navController = navController,
        startDestination = "camera",
        modifier = Modifier.fillMaxSize()
    ) {
        composable("camera") {
            CameraScreen(
                onImageCaptured = { bytes ->
                    capturedImageByteArray = bytes
                    navController.navigate("analysis")
                },
                onNavigateToHistory = {
                    navController.navigate("history")
                }
            )
        }

        composable("analysis") {
            val imageBytes = capturedImageByteArray
            if (imageBytes != null) {
                AnalysisScreen(
                    imageByteArray = imageBytes,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onNavigateToHistory = {
                        navController.navigate("history") {
                            popUpTo("camera")
                        }
                    }
                )
            } else {
                navController.popBackStack()
            }
        }

        composable("history") {
            HistoryScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
