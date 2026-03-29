package com.example.controllerargb.bluetoothlowenergy

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Context.BLUETOOTH_SERVICE
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.mutableStateListOf
import androidx.core.app.ActivityCompat
import kotlin.collections.none

// Klasa BluetoothLEManager służy do zarządzania BLE m.in. inicjalizacja adaptera Bluetooth, skanowanie i przechowywanie znalezionych urządzeń
class BluetoothLEManager(private val context: Context){
    // Adapter Bluetooth główny punkt dostępu do funkcji Bluetooth
    var bluetoothAdapter: BluetoothAdapter
    // Obiekt skanera BLE do wykrywania urządzeń BLE
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    // Handler do opóźnionego zatrzymania skanowania i czas trwania skanowania w milisekundach
    private val handler = Handler(Looper.getMainLooper())
    private val scanPeriod: Long = 10000

    // Lista znalezionych urządzeń BLE, która reaguje na zmiany i aktualizuje funkcje Compose
    val foundDevices = mutableStateListOf<BluetoothDevice>()

    // Konstruktor klasy BluetoothLEManager inicjalizuje adapter Bluetooth i skaner BLE
    init{
        val bluetoothManager = context.getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        bluetoothLeScanner = bluetoothAdapter.bluetoothLeScanner
    }

    // Funkcja do rozpoczęcia skanowania BLE
    fun startBleScan() {
        foundDevices.clear() // Czyszczenie listy znalezionych urządzeń

        // Sprawdzenie uprawnień do skanowania Bluetooth i uruchomienie skanowania
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ActivityCompat.checkSelfPermission(
                    context, Manifest.permission.BLUETOOTH_SCAN
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.e("BLE", "Brak uprawnień do skanowania Bluetooth")
                return
            }
        }
        // Automatyczne zatrzymanie skanowania po określonym czasie
        handler.postDelayed({
            bluetoothLeScanner?.stopScan(leScanCallback)
            Log.i("BLE", "Skanowanie zatrzymane")
        }, scanPeriod)

        // Filtrowanie urządzeń BLE po nazwie "ESP32_LED"
        val filters = listOf(
            ScanFilter.Builder()
                .setDeviceName("ESP32_LED")
                .build()
        )

        // Ustawienia skanowania BLE z trybem niskiej latencji, czyli szybie skanowanie, ale z większym zużyciem energii
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        // Rozpoczęcie skanowania BLE z podanymi filtrami i ustawieniami
        bluetoothLeScanner?.startScan(filters, scanSettings, leScanCallback)
        Log.i("BLE", "Skanowanie rozpoczęte")
    }

    // Callback skanowania BLE, który aktualizuje listę znalezionych urządzeń
    private val leScanCallback = object : ScanCallback() {

        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            super.onScanResult(callbackType, result)
            val device = result.device
            // Dodanie urządzenia do listy, jeśli jeszcze nie istnieje
            if (foundDevices.none { it.address == device.address }) {
                foundDevices.add(device)
            }
            Log.i("BLE", "Znaleziono urządzenie: ${device.name} - ${device.address}")
        }
        // Obsługa błędów skanowania
        override fun onScanFailed(errorCode: Int) {
            super.onScanFailed(errorCode)
            Log.e("BLE", "Błąd skanowania: $errorCode")
        }
    }
}