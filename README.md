<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:090D16,45:0284C7,100:10B981&height=210&section=header&text=NodeMCU%204-Channel%20Relay%20Hub&fontSize=38&fontColor=ffffff&fontAlignY=38&desc=Dual-Transport%20IoT%20Controller%20%E2%80%A2%20Local%20Wi-Fi%20HTTP%20%2B%20EMQX%20Cloud%20MQTT%20TLS&descAlignY=58&descSize=15" width="100%" alt="NodeMCU 4-Channel Relay Hub Banner" />

<p>
  <img src="https://img.shields.io/badge/ESP8266-NodeMCU%20V3-0284C7?style=for-the-badge&logo=espressif&logoColor=white" alt="ESP8266" />
  <img src="https://img.shields.io/badge/Arduino-C%2B%2B-00979D?style=for-the-badge&logo=arduino&logoColor=white" alt="Arduino" />
  <img src="https://img.shields.io/badge/Android-Kotlin%20%2B%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Material%203-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/EMQX%20Cloud-MQTT%20TLS%208883-10B981?style=for-the-badge&logo=eclipse-mosquitto&logoColor=white" alt="EMQX MQTT TLS" />
  <img src="https://img.shields.io/badge/API-26%2B%20(Target%2034)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 26+" />
</p>

<p>
  <a href="#-dual-transport-architecture">Architecture</a> •
  <a href="#-hardware--wiring-diagram">Wiring</a> •
  <a href="#-http--mqtt-protocol">Protocol</a> •
  <a href="#-android-app-features">Android App</a> •
  <a href="#-quick-setup">Quick Setup</a>
</p>

</div>

---

## ⚡ Overview

**NodeMCU 4-Channel Relay Hub** is a complete, production-ready smart relay ecosystem combining **ESP8266 (NodeMCU V3)** firmware and a **Material 3 Jetpack Compose** Android application.

It automatically uses ultra-fast **Local Wi-Fi HTTP** when you are on your home network and seamlessly falls back to **EMQX Cloud MQTT over TLS (Port 8883)** when you are away—keeping relay states, widgets, Quick Settings tiles, and notifications synchronized in real time.

---

## 🔄 Dual-Transport Architecture

```mermaid
flowchart TD
    A["📱 Android App (Auto Mode)"] --> B{"Wi-Fi Connected?"}
    B -- Yes --> C["Probe http://192.168.1.199\n(Default 1200ms Timeout)"]
    C -- "HTTP 200 OK" --> D["⚡ Active: Local Wi-Fi\nDirect REST API (Port 80)"]
    C -- "Timeout / IOException" --> E["☁️ Active: Internet MQTT\nEMQX Cloud TLS (Port 8883)"]
    B -- "No (Mobile Data / Away)" --> E
    D <--> F["🔌 NodeMCU V3 (ESP-12E)\n4-Channel Relay Controller"]
    E <--> F
    F --> G["📡 Publishes Retained State\n& LWT Availability"]
```

---

## 🔌 Hardware & Wiring Diagram

### Pin Mapping (Active-LOW Logic)

> **Boot Safety:** `initRelaysSafely()` pre-loads `HIGH` (`RELAY_OFF`) before setting `pinMode(..., OUTPUT)` at the very start of `setup()`, preventing accidental relay clicks on power-up or reset.

| Relay Channel | NodeMCU Pin | ESP8266 GPIO | Active State | Logic |
| :---: | :---: | :---: | :---: | :--- |
| **Relay 1** | `D1` | `GPIO5` | `LOW` = ON / `HIGH` = OFF | Active-LOW |
| **Relay 2** | `D2` | `GPIO4` | `LOW` = ON / `HIGH` = OFF | Active-LOW |
| **Relay 3** | `D5` | `GPIO14` | `LOW` = ON / `HIGH` = OFF | Active-LOW |
| **Relay 4** | `D6` | `GPIO12` | `LOW` = ON / `HIGH` = OFF | Active-LOW |

### Connection Diagram

```mermaid
flowchart LR
    subgraph MCU["NodeMCU V3 (ESP-12E)"]
        D1["D1 (GPIO5)"]
        D2["D2 (GPIO4)"]
        D5["D5 (GPIO14)"]
        D6["D6 (GPIO12)"]
        VIN["VIN / VU (5V)"]
        GND["GND"]
    end

    subgraph RELAY["4-Channel Relay Module (Active-LOW)"]
        IN1["IN1"]
        IN2["IN2"]
        IN3["IN3"]
        IN4["IN4"]
        VCC["VCC (5V)"]
        RGND["GND"]
    end

    D1 --> IN1
    D2 --> IN2
    D5 --> IN3
    D6 --> IN4
    VIN --> VCC
    GND --> RGND
```

> **Power Tip:** Use a stable **5V USB / buck power supply** capable of at least **1A** when energizing all 4 relay coils simultaneously.

---

## 📡 HTTP & MQTT Protocol

### Local Wi-Fi HTTP REST API (Port `80`)

Requests include `X-API-Key` (or `Authorization: Bearer <key>` / `?key=<key>`).

| Method & Endpoint | Description | Sample Response |
| :--- | :--- | :--- |
| `GET /status` | Fetch current IP & 4-channel state | `{"ip":"192.168.1.199","relays":[false,false,false,false]}` |
| `GET /relay?ch=1..4&state=0\|1` | Toggle single channel & sync MQTT | `{"ip":"192.168.1.199","relays":[true,false,false,false]}` |
| `GET /all?state=0\|1` | Turn all 4 relays ON or OFF & sync MQTT | `{"ip":"192.168.1.199","relays":[true,true,true,true]}` |

### EMQX Cloud MQTT over TLS (Port `8883`)

| Topic | Direction | Retained | Payload |
| :--- | :---: | :---: | :--- |
| `<DEVICE_ID>/cmd` | App → ESP8266 | No | `{"ch":1,"state":1}` · `{"all":0}` · `{"action":"status"}` |
| `<DEVICE_ID>/state` | ESP8266 → App | Yes | `{"ip":"192.168.1.199","relays":[true,false,false,false]}` |
| `<DEVICE_ID>/availability` | ESP8266 → App | Yes (LWT) | `"online"` on connect · `"offline"` via Last Will |

---

## 📱 Android App Features

- **🔄 Live Auto-Switching**: Uses `ConnectivityManager.NetworkCallback` to detect Wi-Fi ↔ Mobile Data transitions and switch automatically between **Local Wi-Fi** and **Internet MQTT**.
- **💓 Live Heartbeat & RTT**: Polls every 4 seconds and measures true end-to-end round-trip latency (`ms`) across both HTTP and EMQX Cloud MQTT.
- **✨ Smooth Spring Switches**: Optimistic UI updates with spring-animated toggle switches and haptic feedback.
- **🎬 Custom Scenes**: Built-in presets (*Night Light*, *Work Desk*, *Sleep*, *Full Power*) plus **Save Scene** to store your own 4-channel combinations.
- **⏱️ Auto-Off Timers & 1.5s Pulse**: Per-channel countdown timers (`1m`, `5m`, `15m`, `30m`, `1h`) with live `MM:SS` badges and momentary pulse mode.
- **🔒 Channel Safety Locks**: Lock critical channels (e.g., Router/Fridge) so accidental taps, scenes, or *All OFF* cannot turn them off.
- **📅 Daily Schedules**: `AlarmManager`-backed daily schedules for individual channels or all relays.
- **🎨 Custom Icons & Labels**: Rename channels and assign icons (*Power, Light, Fan, AC, Router, TV, Pump, Socket*).
- **📜 Live Activity Log**: Timestamped history of commands, latencies, and transport switches.
- **🧩 System Integrations**: Interactive **Notification Controls**, **4-Channel & 1x1 Home Screen Widgets**, and **Quick Settings Tiles** (`Relay 1`–`Relay 4`).

---

## 🛠️ Quick Setup

### 1. Secrets Configuration (Git-Ignored)

All credentials are kept out of source code in separate git-ignored files:

```bash
# ESP8266 Firmware secrets
cp nodemcu_4ch_relay/secrets.example.h nodemcu_4ch_relay/secrets.h

# Android App secrets
cp android_app/secrets.example.properties android_app/secrets.properties
```

Edit both files with your Wi-Fi SSID/password, `API_KEY`, EMQX Cloud host, port (`8883`), username, password, and `DEVICE_ID`.

### 2. Flash the NodeMCU V3

1. Open [nodemcu_4ch_relay.ino](nodemcu_4ch_relay/nodemcu_4ch_relay.ino) in **Arduino IDE**.
2. Select **Board:** `NodeMCU 1.0 (ESP-12E Module)`.
3. Install libraries via **Tools → Manage Libraries...**:
   - `PubSubClient` (by Nick O'Leary)
   - `ArduinoJson` (by Benoit Blanchon)
4. Click **Upload** (Serial Monitor at `115200` baud).

### 3. Build & Install the Android App

```bash
cd android_app
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 📂 Project Structure

```text
nodemcu_4ch_relay/
├── nodemcu_4ch_relay/
│   ├── nodemcu_4ch_relay.ino       # ESP8266 dual-transport firmware (HTTP + MQTT TLS)
│   ├── secrets.example.h           # Firmware credentials template
│   └── secrets.h                   # Local firmware secrets (git-ignored)
├── android_app/
│   ├── secrets.example.properties  # Android credentials template
│   ├── secrets.properties          # Local Android secrets (git-ignored)
│   └── app/src/main/java/com/example/relaycontroller/
│       ├── MainActivity.kt         # Material 3 Compose UI & RelayViewModel
│       ├── RelayRepository.kt      # Dual-transport engine, MQTT TLS, scenes, schedules
│       ├── RelayScheduleReceiver.kt# Daily AlarmManager schedule executor
│       ├── RelayActionReceiver.kt  # Notification & widget action handler
│       ├── RelayNotificationHelper.kt
│       ├── RelayAppWidgetProvider.kt
│       ├── SingleRelayWidgetProvider.kt
│       └── RelayQuickTileService.kt
├── .gitignore
└── README.md
```

<div align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:090D16,45:0284C7,100:10B981&height=90&section=footer" width="100%" alt="Footer" />
</div>
