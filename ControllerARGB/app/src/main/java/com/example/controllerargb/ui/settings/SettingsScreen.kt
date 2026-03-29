package com.example.controllerargb.ui.settings

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEClient
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.mutableFloatStateOf

// ====== Ekran zawierający ustawienia aktywnej długości paska LED ======
@SuppressLint("MissingPermission")
@Composable
fun SettingsScreen(navController: NavController, bluetoothLEClient: BluetoothLEClient , deviceAddress: String) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TopBar(
                navController,
                modifier = Modifier.fillMaxWidth(),
                deviceAddress
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color = MaterialTheme.colorScheme.primaryContainer),
            ) {
                // Wartość aktualnej długości taśmy pobranej z charakterystyki BLE, ale przechowywanej w klasie BluetoothLEClient
                var sliderValue by remember { mutableFloatStateOf(bluetoothLEClient.ledLenghtFromCharacteristic!!.toFloat()) }

                val customColor = Color(0xFF4CAF50) // Kolor dla suwaka zakresu

                Text("Zakres: ${sliderValue.toInt()}") // Informacja o aktualnej długości paska
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Ikona strzałki, która pozwala zmniejszać długość taśmy LED o 1 diode LED
                    IconButton(onClick = {
                        // Zabezpieczenie przed wyjściem poza zakres
                        if (sliderValue > 1f){
                            sliderValue -= 1f
                            // Wysyłanie nowej wartości do urządzenia oraz zmiana wartości w klasie BluetoothLEClient
                            bluetoothLEClient.lengthToSend(2, sliderValue.toInt())
                            bluetoothLEClient.ledLenghtFromCharacteristic = sliderValue.toInt().toString()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Zmniejsz",
                            tint = customColor
                        )
                    }
                    // Suwak do zmiany długości taśmy LED
                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            sliderValue = it
                        },
                        onValueChangeFinished = {
                            // Wysyłanie nowej wartości do urządzenia oraz zmiana wartości w klasie BluetoothLEClient po puszczeniu suwaka
                            bluetoothLEClient.lengthToSend(2, sliderValue.toInt())
                            bluetoothLEClient.ledLenghtFromCharacteristic = sliderValue.toInt().toString()
                        },
                        valueRange = 1f..1000f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            activeTrackColor = customColor,
                            inactiveTrackColor = customColor.copy(alpha = 0.3f),
                            thumbColor = customColor
                        )
                    )
                    // Ikona strzałki, która pozwala zwiększać długość taśmy LED o 1 diode LED
                    IconButton(onClick = {
                        // Zabezpieczenie przed wyjściem poza zakres
                        if (sliderValue < 1000f){
                            sliderValue += 1f
                            // Wysyłanie nowej wartości do urządzenia oraz zmiana wartości w klasie BluetoothLEClient
                            bluetoothLEClient.lengthToSend(2, sliderValue.toInt())
                            bluetoothLEClient.ledLenghtFromCharacteristic = sliderValue.toInt().toString()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Zwiększ",
                            tint = customColor
                        )
                    }
                }
            }

        }
    }
}

// ====== Element górnego paska tego ekranu, zawiera on powrót do kontrolera ======
@Composable
fun TopBar(navController: NavController, modifier: Modifier = Modifier, deviceAddress: String){
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.onPrimary)
            .padding(0.dp, 6.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.SpaceBetween
    ){
        Row(
            modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        )
        {
            Text(
                modifier = Modifier.padding(start = 16.dp),
                text = "ESP32 ARGB Controller",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                Icons.AutoMirrored.Default.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 16.dp)
                    // Po kliknięciu przycisku powrót navController powraca do ekranu kontrolera
                    .clickable(onClick = { navController.navigate("controller/$deviceAddress") })
            )
        }
    }
}