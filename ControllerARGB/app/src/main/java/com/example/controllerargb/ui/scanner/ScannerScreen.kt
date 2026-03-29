package com.example.controllerargb.ui.scanner

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEManager
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.draw.clip

// ====== Ekran zawierający skaner urządzeń BLE ======
@Composable
fun ScannerScreen(navController: NavController, bluetoothLEManager: BluetoothLEManager) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TopBar(
                onClickScan = {bluetoothLEManager.startBleScan()},
                modifier = Modifier.fillMaxWidth()
            )
            Body(
                navController,
                bluetoothLEManager.foundDevices,
            )
        }
    }
}
// ====== Element górnego paska tego ekranu, zawiera ono przycisk do skanowania urządzeń ======
@Composable
fun TopBar(onClickScan: () -> Unit,modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.onPrimary)
            .padding(0.dp, 6.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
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
            ElevatedButton(
                modifier = Modifier.padding(end = 16.dp),
                onClick = { onClickScan() }, // Wywołanie funkcji do skanowania po kliknięciu
            ){
                Text(text = "Skanuj")
            }
        }
    }
}
// ====== Element ekranu zawierający listę znalezionych urządzeń z nazwą oraz adresem MAC ======
@SuppressLint("MissingPermission")
@Composable
fun Body(navController: NavController,foundDevices: SnapshotStateList<BluetoothDevice>){
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(color = MaterialTheme.colorScheme.primaryContainer),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        // Lista przewijalna z urządzeniami
        LazyColumn(
            modifier = Modifier
                .background(color = MaterialTheme.colorScheme.primaryContainer)
        ) {
            // Iteracja po liście z urządzeniami i wyświetlanie ich
            items(items = foundDevices) { device ->
                Column(
                    modifier = Modifier
                        .padding(
                            horizontal = 8.dp,
                            vertical = 4.dp,
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(color = MaterialTheme.colorScheme.onPrimaryContainer)
                        .padding(
                            vertical = 8.dp,
                            horizontal = 16.dp,
                            )
                        .clickable(onClick = {
                            // Przejdź do ekranu sterowania po kliknięciu na urządzenie i przekaż adres MAC wybranego urządzenia
                            navController.navigate("loading/${device.address}")
                            Log.i("BLE_debug", "${device.address}")
                        })
                ){
                    // Wypisuje nazwę urządzenia jeśli jest znana w przeciwnym razie wypisuje Unknown Device i adres MAC urządzenia
                    Text(
                        text = device.name ?: "Unknown Device (${device.address})",
                        color = MaterialTheme.colorScheme.primary
                    )
                    // Wypisuje adres MAC urządzenia
                    Text(
                        text = device.address,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}