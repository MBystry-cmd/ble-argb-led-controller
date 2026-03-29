package com.example.controllerargb.ui.loadingscreen

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEClient

// ====== Ekran ładowania i nawiązywania połączenia BLE ======
// Wyświetla wskaźnik ładowania i automatycznie rozpoczyna połączenie BLE po uruchomieniu ekranu
// deviceAddress - adres MAC urządzenia Bluetooth
@SuppressLint("MissingPermission")
@Composable
fun LoadingScreen(navController: NavController, bluetoothLEClient: BluetoothLEClient, deviceAddress: String){
    var isStarted by remember { mutableStateOf(false) } // Flaga pomocnicza, by rozpocząć połączenie tylko raz
    var ledLength = bluetoothLEClient.ledLenghtFromCharacteristic // Wartość długości paska LED (null do czasu połączenia)

    // ===== Uruchomienie połączenia BLE tylko raz przy pierwszym wejściu =====
    LaunchedEffect(isStarted) {
        if (!isStarted) {
            isStarted = true
            bluetoothLEClient.connect(deviceAddress) // Uruchomienie połączenia BLE z urządzeniem
        }
    }

    // ===== Przejście do ekranu sterowania, gdy odczytano długość taśmy LED =====
    LaunchedEffect(ledLength) {
        ledLength?.let {
            //Przejście do ekranu sterowania paska LED
            navController.navigate("controller/$deviceAddress") {
                // Usunięcie ekranu ładowania z nawigacji (Cofając nie wróci się do tego miejsca)
                popUpTo("loading/$deviceAddress") { inclusive = true }
            }
        }
    }

    // ===== UI ekranu ładowania =====
    // Zawiera kręcące się kółko i tekst informujący o pobieraniu danych
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
        Text("Łączenie z urządzeniem i pobieranie danych...")
    }
}