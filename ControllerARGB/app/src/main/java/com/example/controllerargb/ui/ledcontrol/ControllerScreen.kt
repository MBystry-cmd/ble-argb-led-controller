package com.example.controllerargb.ui.ledcontrol

import android.annotation.SuppressLint
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.controllerargb.bluetoothlowenergy.BluetoothLEClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
// https://github.com/skydoves/colorpicker-compose
import com.github.skydoves.colorpicker.compose.* // import zewnętrznej biblioteki do wyboru koloru

// ====== Ekran do sterowania paskiem diod LED ======
@SuppressLint("MissingPermission")
@Composable
fun ControllerScreen(navController: NavController, bluetoothLEClient: BluetoothLEClient ,deviceAddress: String) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding) // Dodajemy padding wewnętrzny na całej kolumnie
        ) {
            TopBar(
                navController,
                modifier = Modifier.fillMaxWidth(),
                deviceAddress
            )
            Body(
                bluetoothLEClient = bluetoothLEClient
            )
        }
    }
}
// ====== Element górnego paska tego ekranu, zawiera ono przejście do ekranu ustawień ======
@Composable
fun TopBar(navController: NavController, modifier: Modifier = Modifier, deviceAddress: String) {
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
            Icon(
                Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 16.dp)
                    // Przejdź do ekranu ustawień po kliknięciu ikonki ustawień
                    .clickable(onClick = { navController.navigate("settings/${deviceAddress}") })
            )
        }
    }
}

// ====== Element ciała tego ekranu, zawiera ono komponenty do sterowania paskiem diod LED ======
@SuppressLint("MissingPermission")
@Composable
fun Body(bluetoothLEClient: BluetoothLEClient ){
    // Kontroler do zewnętrznego colorpickera
    val controller = rememberColorPickerController()

    // Kolor tła, zmieniający się podczas wyboru koloru oraz zmienna przechowująca wartość koloru w HEX z colorpickera
    var backgroundColor by remember { mutableStateOf(Color.White) }
    var hexcolor by remember { mutableStateOf("#000000") }

    // Maksymalna aktywna długość taśmy LED odczytanej z urządzenia
    var maxRange by remember { mutableFloatStateOf(bluetoothLEClient.ledLenghtFromCharacteristic!!.toFloat()) }
    // Zakres taśmy LED, który ma ulec zmianie koloru
    var range by remember { mutableStateOf(1f..maxRange) }

    // Dwa kolory do ustawienia gradientu na przycisku od animacji oraz zmienne przechowujące ich wartości w HEX
    var gradientColor1 by remember { mutableStateOf(Color(0xFFFF0000)) }
    var gradientColor1Hex by remember { mutableStateOf("#000000") }
    var gradientColor2 by remember { mutableStateOf(Color(0xFFFF0000)) }
    var gradientColor2Hex by remember { mutableStateOf("#000000") }
    // Zmienna pomocnicza, która rozróznia pierwsze i drugie kliknięcie przycisku od animacji gradientu
    var gradientButtonIterartor by remember { mutableIntStateOf(0) }

    // Sekcja wyboru koloru z ColorPicker'a
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = backgroundColor),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        // Zewnętrzny ColorPicker w przestrzeni kolorów HSV
        HsvColorPicker(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(10.dp),
            controller = controller,
            initialColor = Color(0xFF0000FF),
            onColorChanged = { colorEnvelope: ColorEnvelope ->
                backgroundColor = colorEnvelope.color
                hexcolor = colorEnvelope.hexCode
                Log.d("ColorPicker", "Color: ${colorEnvelope.hexCode}")
            }
        )
        BrightnessSlider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .height(35.dp),
            controller = controller,
        )
    }
    // Sekcja sterowania paskiem LED
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.primary),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {

        val customColor = Color(0xFF4CAF50) // Kolor dla suwaka zakresów
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Text("Zakres: ${range.start.toInt()} - ${range.endInclusive.toInt()}")

            RangeSlider(
                value = range,
                onValueChange = { range = it },
                valueRange = 1f..maxRange,
                colors = SliderDefaults.colors(
                    activeTrackColor = customColor,
                    inactiveTrackColor = customColor.copy(alpha = 0.3f),
                    thumbColor = customColor
                )
            )
        }
        ElevatedButton(
            modifier = Modifier.padding(end = 16.dp),
            // Po kliknięciu przycisku telefon wysyła do urządzenia dane do zmiany koloru oraz zakresu
            onClick = { bluetoothLEClient.colorToSend(1, hexcolor, range.start.toInt(), range.endInclusive.toInt())},
        ){
            Text(text = "Ustaw")
        }
    }
    // Sekcja wyboru animacji
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp)
            .background(color = MaterialTheme.colorScheme.primary),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Przycisk Rainbow
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(16.dp))
                    // Tło przycisku w kolorach tęczy
                    .background(brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFF0000), // Start color
                            Color(0xFFFFFF00),
                            Color(0xFF00FF00),
                            Color(0xFF00FFFF),
                            Color(0xFFFF00FF),
                            Color(0xFF002AFF)  // End color
                        )
                    ))
                    .clickable {
                        bluetoothLEClient.rainbowAnimToSend(3) // Uruchomienie Animacji
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Rainbow",
                    color = Color.Black,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Przycisk Pulse
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.onPrimary)
                    .clickable {bluetoothLEClient.pulseAnimToSend(4, hexcolor)}, // Uruchomienie Animacji z podanym kolorem
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Pulse",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Przycisk Gradient
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(16.dp))
                    // Tło przycisku zależne od wybranych kolorów
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                gradientColor1,
                                gradientColor2
                            )
                        )
                    )
                    // Pierwsze kliknięcie ustawia pierwszy kolor
                    // Drugie ustawia drugi kolor i uruchamia animację z danymi tych dwóch kolorów
                    .clickable {
                        if(gradientButtonIterartor == 0){
                            gradientColor1 = backgroundColor
                            gradientColor1Hex = hexcolor
                            gradientButtonIterartor = 1
                        }
                        else if(gradientButtonIterartor == 1){
                            gradientColor2 = backgroundColor
                            gradientColor2Hex = hexcolor
                            gradientButtonIterartor = 0
                            bluetoothLEClient.gradientAnimToSend(5, gradientColor1Hex, gradientColor2Hex)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Gradient",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}