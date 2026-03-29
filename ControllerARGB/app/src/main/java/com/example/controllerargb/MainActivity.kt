package com.example.controllerargb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.controllerargb.ui.theme.ControllerARGBTheme
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import androidx.annotation.RequiresPermission
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEClient
import com.example.controllerargb.ui.navigation.NavGraph
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEManager

class MainActivity : ComponentActivity() {

    // Deklaracja klienta BLE, który będzie używany do komunikacji BLE
    private lateinit var bluetoothLEClient: BluetoothLEClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ===== Obsługa uprawnień wymaganych przez BLE =====
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ), 1)
            }
        } else {
            if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION
                ), 1)
            }
        }

        // Tworzenie bluetoothLEManager — wrapper do obsługi adaptera Bluetooth
        val bluetoothLEManager = BluetoothLEManager(applicationContext)

        // Przekazanie adaptera Bluetooth do klasy BluetoothLEClient, która obsługuje połączenia i transmisję danych
        bluetoothLEClient = BluetoothLEClient(applicationContext, bluetoothLEManager.bluetoothAdapter)

        enableEdgeToEdge()
        setContent {
            ControllerARGBTheme {
                NavGraph(bluetoothLEManager = bluetoothLEManager, bluetoothLEClient = bluetoothLEClient)
            }
        }
    }

    // ===== Czyszczenie zasobów BLE przy niszczeniu aktywności =====
    // Adnotacja oznacza, że metoda wymaga uprawnienia do połączenia z Bluetooth
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override fun onDestroy() {
        super.onDestroy()
        bluetoothLEClient.disconnect()
        bluetoothLEClient.close()
    }
}