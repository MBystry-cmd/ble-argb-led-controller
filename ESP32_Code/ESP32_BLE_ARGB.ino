#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>
#include <FastLED.h>

// ======================== Główna Konfiguracja ========================
#define LED_PIN     14               // Pin danych podłączony do taśmy LED
#define LED_TYPE    WS2813           // Rodzaj diod LED na pasku
#define COLOR_ORDER GRB              // Kolejność kolorów

#define MAX_LEDS    1000            // Maksymalna liczba obsługiwanych diod
CRGB leds[MAX_LEDS];                // Bufor kolorów dla wszystkich diod
uint16_t NUM_LEDS = 10;             // Aktualnie używana liczba diod

#define LED_BUILTIN 2               // Wbudowana dioda LED (sygnalizacja połączenia BLE)

// ======================== BLE UUID ========================
#define SERVICE_UUID "1dd1f06c-279e-46c5-9eee-92cacdcf60a3"
BLECharacteristic LedsControlCharacteristic("dde49234-e285-46a6-a8e3-399035e502d3", BLECharacteristic::PROPERTY_WRITE);
BLECharacteristic LedsLengthCharacteristic("a8c70ec6-9891-46c1-b22f-40898a458836", BLECharacteristic::PROPERTY_READ);

// ======================== Obsługa animacji ========================
enum AnimationType {
  NONE,
  RAINBOW,
  PULSE,
  GRADIENT
};
volatile AnimationType currentAnimation = NONE; // Aktualnie ustawiona animiacja


CRGB GradientColor1 = CRGB(0, 0, 0);  // Pierwszy kolor do animacji gradientowej
CRGB GradientColor2 = CRGB(0, 0, 0);  // Drugi kolor do animacji gradientowej
float blendAmount = 0.0;             // Aktualne przesunięcie między kolorami
float blendStep = 0.01;              // Krok przesunięcia


// ======================== Animacje (Uruchomione na drugim rdzeniu) ==========================================
void animationTask(void *pvParameters) {
  unsigned long previousMillis = 0;
  const long interval = 16; // Odświeżanie animacji co 16 ms (~60 fps)
  uint8_t brightness = 100;

  while(true){
    switch(currentAnimation){
      case RAINBOW:
        static uint8_t startIndex = 0;
        if (millis() - previousMillis > interval) {
          previousMillis = millis();

          startIndex++;
          uint8_t hueStep = max(1, 256 / NUM_LEDS);
          fill_rainbow(leds, NUM_LEDS, startIndex, hueStep); // Automatyczny krok gradientu: im więcej LED-ów, tym mniejszy krok
          FastLED.show();
        }
        break;
      case PULSE:
        static int delta = 1;
        if (millis() - previousMillis > interval) {
          previousMillis = millis();

          if (brightness <= 1 || brightness >= 255) delta = -delta;
          brightness += delta;
          FastLED.setBrightness(brightness); //Zmiana jasności całego paska LED-ów
          FastLED.show();
        }
        break;
      
      case GRADIENT:
        if (millis() - previousMillis > interval) {
          previousMillis = millis();

          CRGB blendedColor = blend(GradientColor1, GradientColor2, blendAmount * 255); // Obliczanie koloru pośredniego
          fill_solid(leds, NUM_LEDS, blendedColor);
          FastLED.show();
          blendAmount += blendStep;
          
          //Zamiana kolorów miejscami po pełnym przejściu
          if (blendAmount >= 1.0) {
            blendAmount = 0.0;
            CRGB temp = GradientColor1;
            GradientColor1 = GradientColor2;
            GradientColor2 = temp;
          }
        }
        break;

      case NONE:
      default:
        break;
    }
  }
}



// ======================== Zmiana liczby aktywnych LED-ów ========================
void resizeLeds(uint16_t newLength) {
  //Sprawdzenie czy nowa długość nie przekracza maksymalnej obsłuiwanej liczby LED-ów
  if (newLength > MAX_LEDS) newLength = MAX_LEDS;
  NUM_LEDS = newLength;

  FastLED.clear(true); //Wyczyszczenie stanu wszystkich LED-ów na pasku i zgaszenie ich
  fill_solid(leds, NUM_LEDS, CRGB(0, 0, 255)); // Ustawienie koloru wszystkich diod na niebieski
  FastLED.show();

  Serial.print("Zmieniono długość LED na: ");
  Serial.println(String(NUM_LEDS));
  LedsLengthCharacteristic.setValue(String(NUM_LEDS));
}


// ======================== Callback BLE ========================
class LEDCallback : public BLECharacteristicCallbacks {
  // Funkcja wywoływana automatycznie przy odebraniu danych od klieta BLE
  void onWrite(BLECharacteristic *pCharacteristic) override {
    String value = pCharacteristic->getValue(); // Odczytanie wartości z charakterystyki
    Serial.println("Odebrano: " + value);
    
    String opcode = value.substring(0, 2); // Odczytanie pierwszych dwóch znaków, które oznaczają kod operacji do wykonania

    currentAnimation = NONE; // Reset aktualnej animacji
    FastLED.setBrightness(100); // Powrót do domyślnej wartości jasności

    if (opcode == "01") {
      // Oczekiwany format danych: "01RRGGBBSSSSEEEE"
      // RR GG BB - kolory w formacie HEX
      // SSSS - indeks początkowy w formacie HEX
      // EEEE - indeks końcowy w formacie HEX
      
      // Parsowanie kolorów RGB z zapisu szesnastkowego HEX do dziesiętnego
      uint8_t red   = (uint16_t) strtol(value.substring(2, 4).c_str(), NULL, 16);
      uint8_t green = (uint16_t) strtol(value.substring(4, 6).c_str(), NULL, 16);
      uint8_t blue  = (uint16_t) strtol(value.substring(6, 8).c_str(), NULL, 16);
      
      // Parsowanie zakresu indeksów z zapisu szesnastkowego HEX do dziesiętnego
      uint16_t StartIndex = (uint16_t) strtol(value.substring(8, 12).c_str(), NULL, 16);
      uint16_t EndIndex   = (uint16_t) strtol(value.substring(12, 16).c_str(), NULL, 16);

      // Walidacja indeksów
      if (StartIndex < 1 || EndIndex > NUM_LEDS || StartIndex > EndIndex) {
        Serial.println("Błędny zakres LED");
        return;
      }

      // Ustawienie danego koloru na wybranym zakresie diod na pasku LED
      for (int i = StartIndex - 1; i <= EndIndex - 1; i++) {
        leds[i] = CRGB(red, green, blue);
      }
      
      FastLED.show();
      Serial.println("Kolory ustawione");
    }
    else if (opcode == "02") {
      // Oczekiwany format danych: "02LLLL"
      // LLLL - nowa długość w formacie HEX
      
      // Parsowanie długości z zapisu szesnastkowego HEX do dziesiętnego
      uint16_t newLength = (uint16_t) strtol(value.substring(2, 6).c_str(), NULL, 16);
      resizeLeds(newLength); // Wywołanie funkcji zmieniającej liczbę aktywnych LED-ów
    }
    // Wywołanie animacji tęczy
    else if (opcode == "03"){
      currentAnimation = RAINBOW;
    }
    // Wywołanie animacji pulsowania podanym kolorem
    else if (opcode == "04"){
      // Oczekiwany format danych: "04RRGGBB"
      // RR GG BB - kolory w formacie HEX
      uint8_t red   = (uint16_t) strtol(value.substring(2, 4).c_str(), NULL, 16);
      uint8_t green = (uint16_t) strtol(value.substring(4, 6).c_str(), NULL, 16);
      uint8_t blue  = (uint16_t) strtol(value.substring(6, 8).c_str(), NULL, 16);
      
      fill_solid(leds, NUM_LEDS, CRGB(red,green,blue)); // Ustawienie koloru
      currentAnimation = PULSE; // Ustawienie aktywnej animacji
    }
    // Wywołanie animacji przejścia gradientowego między dwoma kolorami
    else if (opcode == "05"){
      // Oczekiwany format danych: "05RRGGBBRRGGBB"

      uint8_t red1   = (uint16_t) strtol(value.substring(2, 4).c_str(), NULL, 16);
      uint8_t green1 = (uint16_t) strtol(value.substring(4, 6).c_str(), NULL, 16);
      uint8_t blue1  = (uint16_t) strtol(value.substring(6, 8).c_str(), NULL, 16);

      uint8_t red2   = (uint16_t) strtol(value.substring(8, 10).c_str(), NULL, 16);
      uint8_t green2 = (uint16_t) strtol(value.substring(10, 12).c_str(), NULL, 16);
      uint8_t blue2  = (uint16_t) strtol(value.substring(12, 14).c_str(), NULL, 16);
      // Zapisanie kolorów do zmiennych globalnych
      GradientColor1 = CRGB(red1, green1, blue1);
      GradientColor2 = CRGB(red2, green2, blue2);

      currentAnimation = GRADIENT; // Ustawienie aktywnej animacji
    }
  }
};

// ======================== Callback Serwera BLE ========================
class MyServerCallbacks : public BLEServerCallbacks {
  void onConnect(BLEServer* pServer) override {
    Serial.println("Klient połączony");
    digitalWrite(LED_BUILTIN, HIGH);
  }

  void onDisconnect(BLEServer* pServer) override {
    Serial.println("Klient rozłączony");
    digitalWrite(LED_BUILTIN, LOW);
    BLEDevice::startAdvertising();
    Serial.println("Advertising wznowiony");
  }
};

// ======================== Inicjalizacja systemu ========================
void setup() {
  Serial.begin(115200);
  pinMode(LED_BUILTIN, OUTPUT);
  digitalWrite(LED_BUILTIN, LOW);

// ======================== Inicjalizacja BLE ========================
  BLEDevice::init("ESP32_LED"); // Inicjalizacja urządzenia BLE i nadanie nazwy
  BLEServer *pServer = BLEDevice::createServer(); // Utworzenie serwera BLE
  pServer->setCallbacks(new MyServerCallbacks()); // Ustawienie Callback'u na moją funkcję do reakcji na połączenie i rozłączenie

  BLEService *pService = pServer->createService(SERVICE_UUID); // Utworzenie serwisu usługi BLE o podanym UUID

  // Dodanie charakterystyki sterującej LED-ami oraz dodanie do niej Callback'u
  pService->addCharacteristic(&LedsControlCharacteristic);
  LedsControlCharacteristic.setCallbacks(new LEDCallback());
  
  // Dodanie charakterystyki z informacją o liczbie aktywnych LED-ów
  pService->addCharacteristic(&LedsLengthCharacteristic);
  LedsLengthCharacteristic.setValue(String(NUM_LEDS));

  pService->start(); // Uruchomienie usługi BLE

  // Rozpoczęcie rozgłaszania urządzenia BLE
  BLEAdvertising *pAdvertising = BLEDevice::getAdvertising();
  pAdvertising->start();
  Serial.println("BLE uruchomione");

// ======================== Inicjalizacja paska LED-ów ========================
  FastLED.addLeds<LED_TYPE, LED_PIN, COLOR_ORDER>(leds, MAX_LEDS)
         .setCorrection(TypicalLEDStrip);
  FastLED.setBrightness(100);
  fill_solid(leds, NUM_LEDS, CRGB(255, 0, 0));
  FastLED.show();
  Serial.println("FastLED gotowe");

  // Utworzenie osobnego zadania dla animacji LED-ów, przypisanego do drugiego rdzenia ESP32
  xTaskCreatePinnedToCore(
    animationTask,       // Nazwa funkcji wykonywanej jako zadanie
    "AnimationTask",     // Nazwa zadania
    2048,                // Rozmiar stosu
    NULL,                
    1,                   // Priorytet zadania (1 = normalny)
    NULL,                
    1                    // Rdzeń 1
  );
}
void loop() {}
