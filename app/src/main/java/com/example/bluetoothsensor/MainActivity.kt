package com.example.bluetoothsensor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.bluetoothsensor.ui.history.HistoryScreen
import com.example.bluetoothsensor.ui.history.MeasurementDetailScreen
import com.example.bluetoothsensor.ui.home.HomeScreen
import com.example.bluetoothsensor.ui.measurement.MeasurementScreen
import com.example.bluetoothsensor.ui.theme.BluetoothSensorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BluetoothSensorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            HomeScreen(
                                onStartMeasurement = { source, deviceAddress ->
                                    if (deviceAddress.isEmpty()) {
                                        navController.navigate("measurement/$source")
                                    } else {
                                        navController.navigate("measurement/$source?deviceAddress=$deviceAddress")
                                    }
                                },
                                onOpenHistory = { navController.navigate("history") },
                            )
                        }
                        composable(
                            route = "measurement/{source}?deviceAddress={deviceAddress}",
                            arguments = listOf(
                                navArgument("source") { type = NavType.StringType },
                                navArgument("deviceAddress") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                },
                            ),
                        ) {
                            MeasurementScreen(
                                onFinished = { measurementId ->
                                    navController.navigate("detail/$measurementId") {
                                        popUpTo("home")
                                    }
                                },
                                onNavigateUp = { navController.popBackStack() },
                            )
                        }
                        composable("history") {
                            HistoryScreen(
                                onOpenMeasurement = { id -> navController.navigate("detail/$id") },
                                onNavigateUp = { navController.popBackStack() },
                            )
                        }
                        composable(
                            route = "detail/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.LongType }),
                        ) {
                            MeasurementDetailScreen(
                                onNavigateUp = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
