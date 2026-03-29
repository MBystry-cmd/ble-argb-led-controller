# Sterowanie paskiem LED przez BLE / BLE ARGB LED Controller

# Opis

Projekt przedstawia system do sterowania adresowalnym paskiem LED przy użyciu aplikacji mobilnej oraz mikrokontrolera ESP32.

Aplikacja umożliwia sterowanie kolorem, zakresem oraz animacjami LED-ów w czasie rzeczywistym poprzez połączenie Bluetooth Low Energy (BLE).

System składa się z dwóch części:

* aplikacji mobilnej (Kotlin + Jetpack Compose)
* oprogramowania dla ESP32 (Arduino IDE)

---

## Funkcjonalności

* Skanowanie urządzeń BLE
* Łączenie z mikrokontrolerem ESP32
* Sterowanie kolorem LED-ów (RGB)
* Sterowanie kolorem tylko wybranych diod
* Dynamiczna zmiana liczby LED (bez zmiany firmware)
* Wbudowane tryby animacji:

  * Rainbow – zmieniające się kolory w czasie
  * Pulse – płynne rozjaśnianie i przyciemnianie
  * Gradient – przejście pomiędzy dwoma kolorami

---

## Technologie

### Aplikacja mobilna

* Android Studio
* Kotlin
* Jetpack Compose
* Bluetooth Low Energy (BLE)

### ESP32

* ESP32
* Arduino IDE
* Sterowanie paskiem LED przy użyciu biblioteki FastLED

---

## Jak to działa

### Komunikacja BLE

Aplikacja działa jako klient BLE, który łączy się z ESP32 pełniącym rolę serwera (GATT).

Komunikacja opiera się na przesyłaniu danych sterujących, takich jak:

* kolor RGB
* zakres diod
* liczba aktywnych LED
* tryb animacji

Dane są wysyłane w czasie rzeczywistym i natychmiast interpretowane przez ESP32.

---

### Sterowanie LED

ESP32 odbiera dane z aplikacji i na ich podstawie:

* ustawia kolor wybranych diod
* aktualizuje długość aktywnego paska
* uruchamia wybraną animację

Zmiana liczby diod odbywa się bez konieczności modyfikacji kodu po stronie mikrokontrolera.

---

### Protokół komunikacyjny BLE

Komunikacja pomiędzy aplikacją a ESP32 oparta jest o prosty, tekstowy protokół oparty na ramkach HEX. Protokół został przeze mnie zaprojektowany z naciskiem na proste parsowanie po stronie mikrokontrolera oraz łatwość debugowania.

Każda wiadomość rozpoczyna się od **opcode**, który określa typ komendy.

### Format wiadomości

| Opcode | Opis | Format |
|--------|------|--------|
| 01 | Ustaw kolor i zakres LED | `01RRGGBBSSSSEEEE` |
| 02 | Ustaw liczbę LED | `02LLLL` |
| 03 | Rainbow animation | `03` |
| 04 | Pulse animation | `04RRGGBB` |
| 05 | Gradient animation | `05RRGGBBRRGGBB` |

### Opis pól

* `RR GG BB` – kolor w formacie HEX (RGB)
* `SSSS` – indeks początkowy LED (HEX)
* `EEEE` – indeks końcowy LED (HEX)
* `LLLL` – liczba aktywnych diod LED (HEX)

---

### Animacje

Dostępne są trzy tryby animacji:

* **Rainbow**
  Diody zmieniają kolor w sposób ciągły, tworząc efekt tęczy

* **Pulse**
  Wybrany kolor płynnie zmienia jasność (rozjaśnianie i przyciemnianie)

* **Gradient**
  Kolor diod przechodzi płynnie pomiędzy dwoma zadanymi wartościami

---

## Wymagania

### Android

* Android Studio
* urządzenie z obsługą BLE

### ESP32

* płytka ESP32
* Arduino IDE
* pasek ARGB LED (WS2813)

---

## Demo

### Zrzuty ekranu

*Ekran Startowy*
![Ekran Startowy](assets/screen1.jpg)

*Wyszukane urządzenia*
![Wyszukane urządzenia](assets/screen2.jpg)

*Ekran łączenia z urządzeniem*
![Ekran łączenia z urządzeniem](assets/screen3.jpg)

*Opcje do sterowania*
![Opcje do sterowania](assets/screen4.jpg)

*Ustawienia*
![Ustawienia](assets/screen5.jpg)

---

### Wideo

Nagranie przedstawia działanie aplikacji oraz efekt na pasku LED. 
W trakcie demo następuje przełączenie z aplikacji na kamerę w celu pokazania fizycznego efektu działania.

[[Link do Demo]](https://drive.google.com/file/d/1Ch_nuIEWJK7k59i3IusVSy1T4aGLjM7-/view?usp=drive_link)
