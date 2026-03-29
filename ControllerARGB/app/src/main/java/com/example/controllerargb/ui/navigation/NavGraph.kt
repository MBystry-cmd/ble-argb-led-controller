package com.example.controllerargb.ui.navigation

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEManager
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEClient
import com.example.controllerargb.ui.scanner.ScannerScreen
import com.example.controllerargb.ui.ledcontrol.ControllerScreen
import com.example.controllerargb.ui.settings.SettingsScreen
import com.example.controllerargb.ui.loadingscreen.LoadingScreen

// Funkcja deklarująca strukturę nawigacji w aplikacji
// startDestination określa startowy widok
@SuppressLint("MissingPermission")
@Composable
fun NavGraph(startDestination: String = "scanner", bluetoothLEManager: BluetoothLEManager, bluetoothLEClient: BluetoothLEClient) {

    // Kontroler nawigacji Compose - zarządza aktualnym ekranem i przejściami
    val navController = rememberNavController()

    // Deklaracja hosta nawigacji
    NavHost(navController = navController, startDestination = startDestination) {

        // Przejście do ekranu z scannerem
        composable("scanner") { ScannerScreen(navController, bluetoothLEManager) }

        // Przejście do ekranu ładowania
        composable("loading/{deviceAddress}") {
            val deviceAddress = it.arguments?.getString("deviceAddress") ?: ""
            LoadingScreen(navController, bluetoothLEClient, deviceAddress)
        }

        // Przejście do ekranu sterowania LED-ami
        composable("controller/{deviceAddress}") {
            val deviceAddress = it.arguments?.getString("deviceAddress") ?: ""
            ControllerScreen(navController, bluetoothLEClient, deviceAddress)
        }

        // Przejście do ekranu ustawień
        composable("settings/{deviceAddress}") {
            SettingsScreen(navController, bluetoothLEClient, deviceAddress = it.arguments?.getString("deviceAddress") ?: "")
        }
    }
}