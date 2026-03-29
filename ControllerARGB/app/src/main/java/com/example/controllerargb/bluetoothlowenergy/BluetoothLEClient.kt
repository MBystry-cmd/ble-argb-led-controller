package com.example.controllerargb.bluetoothlowenergy

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresPermission
import java.util.UUID
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Klasa BluetoothLEClient służy do obsługi połączenia BLE i komunikacji z urządzeniem
class BluetoothLEClient(
    private val context: Context,
    private val bluetoothAdapter: BluetoothAdapter
) {
    // Obiekt GATT reprezentujący połączenie z urządzeniem
    private var bluetoothGatt: BluetoothGatt? = null
    // Charakterystyka do zapisu danych do urządzenia
    private var writeCharacteristicToLedsControl: BluetoothGattCharacteristic? = null
    // Charakterystyka do odczytu aktywnej długości paska LED
    private var readCharacteristicWithLedsLength: BluetoothGattCharacteristic? = null
    // Wartość odczytana z urządzenia z liczbą aktywnych diod LED na pasku
    var ledLenghtFromCharacteristic by mutableStateOf<String?>(null)

    companion object {
        private const val TAG = "BleGattClient" // Tag do debugowania

        // UUID usługi i charakterystyk, muszą być takie same jak na ESP32
        val SERVICE_UUID: UUID = UUID.fromString("1dd1f06c-279e-46c5-9eee-92cacdcf60a3")
        val CHARACTERISTIC_WRITE_UUID: UUID = UUID.fromString("dde49234-e285-46a6-a8e3-399035e502d3")
        val CHARACTERISTIC_READ_UUID: UUID = UUID.fromString("a8c70ec6-9891-46c1-b22f-40898a458836")
    }

    // Funkcja do połączenia z urządzeniem BLE
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun connect(macAddress: String) {
        val device = bluetoothAdapter.getRemoteDevice(macAddress)
        bluetoothGatt = device.connectGatt(context, false, gattCallback)
    }

    // Funkcja do rozłączenia połączenia z urządzeniem BLE
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun disconnect() {
        bluetoothGatt?.disconnect()
    }

    // Funkcja do zamknięcia połączenia z urządzeniem BLE i zwolnieniem zasobów
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun close() {
        bluetoothGatt?.close()
        bluetoothGatt = null
    }

    // Funkcja do wysyłania koloru i zakresu LED
    // Funkcja zakodowuje do formatu "01RRGGBBSSSSEEEE"
    // RR GG BB - kolory w formacie HEX
    // SSSS - indeks początkowy w formacie HEX
    // EEEE - indeks końcowy w formacie HEX
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun colorToSend(opCode: Int, hexColor: String, rangeStart: Int, rangeEnd: Int){
        val opCode = String.format("%02X", opCode and 0xFF)

        val trimmed = hexColor.drop(2) // usunięcie znaku "#" przed kolorem
        val red = trimmed.substring(0, 2)
        val green = trimmed.substring(2, 4)
        val blue = trimmed.substring(4, 6)
        val rangeStart = String.format("%04X", rangeStart and 0xFFFF)
        val rangeEnd = String.format("%04X", rangeEnd and 0xFFFF)
        // Łączenie wszystkich wartości w jeden ciąg znaków zgodnie z formatem
        val stringData = opCode + red + green + blue + rangeStart + rangeEnd
        // Konwersja ciągu znaków na tablicę bajtów UTF-8
        val data = stringData.toByteArray(Charsets.UTF_8)
        // Przekazanie danych do funkcji, która wysyła je do urządzenia
        writeToCharaCharacteristic(data)
    }

    // Funkcja do wysyłania nowej liczby aktywnych diod LED na pasku
    // Funkcja zakodowuje do formatu "02LLLL"
    // LLLL - nowa długość w formacie HEX
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun lengthToSend(opCode: Int, ledLenght: Int){
        val opCode = String.format("%02X", opCode and 0xFF)
        val ledLenght = String.format("%04X", ledLenght and 0xFFFF)

        // Łączenie wszystkich wartości w jeden ciąg znaków zgodnie z formatem
        val stringData = opCode + ledLenght
        // Konwersja ciągu znaków na tablicę bajtów UTF-8
        val data = stringData.toByteArray(Charsets.UTF_8)
        // Przekazanie danych do funkcji, która wysyła je do urządzenia
        writeToCharaCharacteristic(data)
    }

    // Funkcja wysyłająca informacje o wykonaniu animacji Rainbow
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun rainbowAnimToSend(opCode: Int){
        val opCode = String.format("%02X", opCode and 0xFF)
        // Konwersja opCode na tablicę bajtów UTF-8
        val data = opCode.toByteArray(Charsets.UTF_8)
        // Przekazanie danych do funkcji, która wysyła je do urządzenia
        writeToCharaCharacteristic(data)
    }

    // Funkcja wysyła dane do wykonania animacji Pulse
    // Funkcja zakodowuje do formatu "04RRGGBB"
    // RR GG BB - kolory w formacie HEX
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun pulseAnimToSend(opCode: Int, hexColor: String){
        val opCode = String.format("%02X", opCode and 0xFF)
        val trimmed = hexColor.drop(2)
        val red = trimmed.substring(0, 2)
        val green = trimmed.substring(2, 4)
        val blue = trimmed.substring(4, 6)

        // Łączenie wszystkich wartości w jeden ciąg znaków zgodnie z formatem
        val stringData = opCode + red + green + blue
        // Konwersja ciągu znaków na tablicę bajtów UTF-8
        val data = stringData.toByteArray(Charsets.UTF_8)
        // Przekazanie danych do funkcji, która wysyła je do urządzenia
        writeToCharaCharacteristic(data)
    }

    // Funkcja wysyła dane do wykonania animacji Gradient
    // Funkcja zakodowuje do formatu "05RRGGBBRRGGBB"
    // RR GG BB - kolory w formacie HEX
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun gradientAnimToSend(opCode: Int, gradientColor1: String, gradientColor2: String){
        val opCode = String.format("%02X", opCode and 0xFF)
        // Pierwszy kolor
        val trimmed = gradientColor1.drop(2)
        val red = trimmed.substring(0, 2)
        val green = trimmed.substring(2, 4)
        val blue = trimmed.substring(4, 6)
        // Drugi kolor
        val trimmed2 = gradientColor2.drop(2)
        val red2 = trimmed2.substring(0, 2)
        val green2 = trimmed2.substring(2, 4)
        val blue2 = trimmed2.substring(4, 6)

        // Łączenie wszystkich wartości w jeden ciąg znaków zgodnie z formatem
        val stringData = opCode + red + green + blue + red2 + green2 + blue2
        // Konwersja ciągu znaków na tablicę bajtów UTF-8
        val data = stringData.toByteArray(Charsets.UTF_8)
        // Przekazanie danych do funkcji, która wysyła je do urządzenia
        writeToCharaCharacteristic(data)
    }

    // Funkcja do wysyłania danych do charakterystyki. Dodatkowo zapewnia obsługę dla nowego i starego API
    @Suppress("DEPRECATION")
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private fun writeToCharaCharacteristic(data: ByteArray): Boolean{
        val gatt = bluetoothGatt ?: return false
        val characteristic = writeCharacteristicToLedsControl ?: return false

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Nowy sposób od API 33
            val status = gatt.writeCharacteristic(characteristic, data, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
            status == BluetoothStatusCodes.SUCCESS
        } else {
            // Stary sposób dla API < 33
            characteristic.value = data
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            gatt.writeCharacteristic(characteristic)
        }
    }

    // Funkcja do odczytu danych z charakterystyki
    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun readCharacteristic(): Boolean {
        val gatt = bluetoothGatt
        val characteristic = readCharacteristicWithLedsLength

        if (gatt == null || characteristic == null) {
            Log.e("BLE", "GATT lub characteristic to null")
            return false
        }
        // Sprawdzenie, czy charakterystyka ma właściwość READ
        if (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_READ == 0) {
            Log.e("BLE", "Characteristic nie ma właściwości READ")
            return false
        }
        // Czy odczyt danych z urządzenia został wykonany poprawnie
        val success = gatt.readCharacteristic(characteristic)
        Log.d("BLE", "readCharacteristic() success: $success")
        return success
    }

    // Callback BluetoothGatt do obsługi komunikacji z urządzeniem
    // Reaguje na różne zdarzenia BluetoothGatt
    private val gattCallback = object : BluetoothGattCallback() {
        // Reakcja na zmianę stanu połączenia (Główne zastosowanie to debugowania oraz odkrywanie usług)
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Connected to GATT server")
                    gatt.discoverServices() // Jeśli połączenie zostało ustanowione, odkrywa usługi urządzenia
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Disconnected from GATT server")
                }
            }
        }

        // Reakcja na odkrycie usług urządzenia wraz z sprawdzeniem czy usługi istnieją
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val service = gatt.getService(SERVICE_UUID)
                if (service != null) {
                    writeCharacteristicToLedsControl = service.getCharacteristic(CHARACTERISTIC_WRITE_UUID)
                    if (writeCharacteristicToLedsControl == null) {
                        Log.w(TAG, "Write characteristic not found")
                    } else {
                        Log.d(TAG, "Write characteristic ready")
                    }
                    readCharacteristicWithLedsLength = service.getCharacteristic(CHARACTERISTIC_READ_UUID)
                    if (readCharacteristicWithLedsLength == null) {
                        Log.w(TAG, "Read characteristic not found")
                    } else {
                        Log.d(TAG, "Read characteristic ready")
                    }
                    readCharacteristic() //Wczytanie długości z urządzenia po znalezieniu usługi

                } else {
                    Log.w(TAG, "Service not found: $SERVICE_UUID")
                }
            } else {
                Log.w(TAG, "Service discovery failed with status: $status")
            }
        }

        // Callback do logów po zapisie do charakterystyki
        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            Log.d(TAG, "Characteristic write status: $status")
        }

        // Callback do odczytu z charakterystyki dla nowych wersji Androida > 14 API 34
        @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                ledLenghtFromCharacteristic = value.toString(Charsets.UTF_8)
                Log.d("BLE", "Odczytano z nowej wersji: $ledLenghtFromCharacteristic")
            }
        }

        // Callback do odczytu z charakterystyki dla starszych wersji Androida < 14
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                @Suppress("DEPRECATION")
                val value = characteristic.value
                ledLenghtFromCharacteristic = value.toString(Charsets.UTF_8)
                Log.d("BLE", "Odczytano ze starej wersji: $ledLenghtFromCharacteristic")
            }
        }
    }
}