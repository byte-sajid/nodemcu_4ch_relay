#include <ESP8266WiFi.h>
#include <ESP8266WebServer.h>
#include <WiFiClientSecure.h>
#include <PubSubClient.h>
#include <ArduinoJson.h>
#include "secrets.h"

constexpr uint8_t NUM_RELAYS = 4;
constexpr uint8_t RELAY_PINS[NUM_RELAYS] = {D1, D2, D5, D6};

constexpr uint8_t RELAY_ON  = LOW;
constexpr uint8_t RELAY_OFF = HIGH;

bool relayStates[NUM_RELAYS] = {false, false, false, false};

ESP8266WebServer server(80);
WiFiClientSecure secureClient;
PubSubClient mqttClient(secureClient);

constexpr unsigned long WIFI_CONNECT_TIMEOUT_MS    = 15000;
constexpr unsigned long WIFI_RECONNECT_INTERVAL_MS = 10000;
constexpr unsigned long MQTT_RECONNECT_INTERVAL_MS = 5000;

unsigned long lastWifiReconnectAttemptMs = 0;
unsigned long lastMqttReconnectAttemptMs = 0;
bool wasWifiConnected = false;

String topicCmd;
String topicState;
String topicAvailability;

void initRelaysSafely() {
  for (uint8_t i = 0; i < NUM_RELAYS; i++) {

    digitalWrite(RELAY_PINS[i], RELAY_OFF);
    pinMode(RELAY_PINS[i], OUTPUT);
    digitalWrite(RELAY_PINS[i], RELAY_OFF);
    relayStates[i] = false;
  }
}

void setRelay(uint8_t index, bool turnOn) {
  if (index >= NUM_RELAYS) {
    return;
  }
  relayStates[index] = turnOn;
  digitalWrite(RELAY_PINS[index], turnOn ? RELAY_ON : RELAY_OFF);
}

void setAllRelays(bool turnOn) {
  for (uint8_t i = 0; i < NUM_RELAYS; i++) {
    setRelay(i, turnOn);
  }
}

bool parseStrictInt(const String& value, int& out) {
  if (value.length() == 0) {
    return false;
  }
  for (size_t i = 0; i < value.length(); i++) {
    if (!isDigit(value[i])) {
      return false;
    }
  }
  out = value.toInt();
  return true;
}

String buildStatusJson() {
  String ipStr = (WiFi.status() == WL_CONNECTED)
                   ? WiFi.localIP().toString()
                   : String("0.0.0.0");

#if ARDUINOJSON_VERSION_MAJOR >= 7
  JsonDocument doc;
  doc["ip"] = ipStr;
  JsonArray relays = doc["relays"].to<JsonArray>();
#else
  StaticJsonDocument<256> doc;
  doc["ip"] = ipStr;
  JsonArray relays = doc.createNestedArray("relays");
#endif

  for (uint8_t i = 0; i < NUM_RELAYS; i++) {
    relays.add(relayStates[i]);
  }

  String json;
  serializeJson(doc, json);
  return json;
}

void sendCorsHeaders() {
  server.sendHeader("Access-Control-Allow-Origin", "*");
  server.sendHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
  server.sendHeader("Access-Control-Allow-Headers", "Content-Type, X-API-Key, Authorization");
}

void sendJsonResponse(int httpCode, const String& jsonBody) {
  sendCorsHeaders();
  server.send(httpCode, "application/json", jsonBody);
}

void sendJsonError(int httpCode, const String& message) {
#if ARDUINOJSON_VERSION_MAJOR >= 7
  JsonDocument doc;
#else
  StaticJsonDocument<192> doc;
#endif
  doc["error"] = message;

  String json;
  serializeJson(doc, json);
  sendJsonResponse(httpCode, json);
}

bool constantTimeEquals(const String& provided, const char* expected) {
  const size_t expectedLen = strlen(expected);
  const size_t providedLen = provided.length();
  const size_t maxLen = (expectedLen > providedLen) ? expectedLen : providedLen;

  uint8_t diff = (expectedLen ^ providedLen) & 0xFF;
  for (size_t i = 0; i < maxLen; i++) {
    const uint8_t a = (i < providedLen) ? static_cast<uint8_t>(provided[i]) : 0;
    const uint8_t b = (i < expectedLen) ? static_cast<uint8_t>(expected[i]) : 0;
    diff |= (a ^ b);
  }
  return diff == 0;
}

bool requireApiKey() {
  if (strlen(API_KEY) == 0) {
    return true;
  }

  String providedKey;
  if (server.hasHeader("X-API-Key")) {
    providedKey = server.header("X-API-Key");
  } else if (server.hasHeader("Authorization")) {
    String auth = server.header("Authorization");
    if (auth.startsWith("Bearer ")) {
      providedKey = auth.substring(7);
    }
  } else if (server.hasArg("key")) {
    providedKey = server.arg("key");
  }

  providedKey.trim();
  if (!constantTimeEquals(providedKey, API_KEY)) {
    sendJsonError(401, "Unauthorized: invalid or missing API key");
    return false;
  }
  return true;
}

void publishMqttState() {
  if (!mqttClient.connected()) {
    return;
  }
  const String payload = buildStatusJson();
  if (!mqttClient.publish(topicState.c_str(), payload.c_str(), true)) {
    Serial.println(F("WARNING: Failed to publish retained MQTT state."));
  }
}

void mqttCallback(char* topic, byte* payload, unsigned int length) {
  if (strcmp(topic, topicCmd.c_str()) != 0) {
    return;
  }

#if ARDUINOJSON_VERSION_MAJOR >= 7
  JsonDocument doc;
#else
  StaticJsonDocument<256> doc;
#endif

  DeserializationError err = deserializeJson(doc, payload, length);
  if (err) {
    Serial.print(F("MQTT JSON parse error: "));
    Serial.println(err.c_str());
    return;
  }

  if (doc["action"].is<const char*>()) {
    if (strcmp(doc["action"], "status") == 0) {
      publishMqttState();
    }
    return;
  }

  if (!doc["all"].isNull()) {
    int state = -1;
    if (doc["all"].is<int>()) {
      state = doc["all"].as<int>();
    } else if (doc["all"].is<bool>()) {
      state = doc["all"].as<bool>() ? 1 : 0;
    }

    if (state == 0 || state == 1) {
      setAllRelays(state == 1);
      publishMqttState();
    } else {
      Serial.println(F("MQTT invalid 'all' value (expected 0 or 1)."));
    }
    return;
  }

  if (!doc["ch"].isNull() && !doc["state"].isNull() && doc["ch"].is<int>()) {
    int ch = doc["ch"].as<int>();
    int state = -1;
    if (doc["state"].is<int>()) {
      state = doc["state"].as<int>();
    } else if (doc["state"].is<bool>()) {
      state = doc["state"].as<bool>() ? 1 : 0;
    }

    if (ch >= 1 && ch <= NUM_RELAYS && (state == 0 || state == 1)) {
      setRelay(static_cast<uint8_t>(ch - 1), state == 1);
      publishMqttState();
    } else {
      Serial.println(F("MQTT invalid 'ch' (1..4) or 'state' (0|1)."));
    }
  }
}

void setupMqtt() {
  topicCmd          = String(DEVICE_ID) + "/cmd";
  topicState        = String(DEVICE_ID) + "/state";
  topicAvailability = String(DEVICE_ID) + "/availability";

  secureClient.setInsecure();

  mqttClient.setServer(MQTT_HOST, MQTT_PORT);
  mqttClient.setCallback(mqttCallback);
  mqttClient.setBufferSize(512);
  mqttClient.setKeepAlive(30);
  mqttClient.setSocketTimeout(5);
}

bool connectMqtt() {
  String clientId = String(DEVICE_ID) + "-" + String(ESP.getChipId(), HEX);

  Serial.print(F("Connecting to EMQX Cloud MQTT (TLS "));
  Serial.print(MQTT_HOST);
  Serial.print(':');
  Serial.print(MQTT_PORT);
  Serial.println(F(")..."));

  const bool connected = mqttClient.connect(
    clientId.c_str(),
    MQTT_USER,
    MQTT_PASS,
    topicAvailability.c_str(),
    1,
    true,
    "offline"
  );

  if (!connected) {
    Serial.print(F("MQTT connect failed, rc="));
    Serial.println(mqttClient.state());
    return false;
  }

  Serial.println(F("MQTT connected over TLS."));
  mqttClient.publish(topicAvailability.c_str(), "online", true);
  mqttClient.subscribe(topicCmd.c_str());
  publishMqttState();
  return true;
}

void maintainMqttConnection() {
  if (WiFi.status() != WL_CONNECTED) {
    return;
  }

  if (mqttClient.connected()) {
    mqttClient.loop();
    return;
  }

  const unsigned long now = millis();
  if (now - lastMqttReconnectAttemptMs >= MQTT_RECONNECT_INTERVAL_MS) {
    lastMqttReconnectAttemptMs = now;
    connectMqtt();
  }
}

void handleOptions() {
  sendCorsHeaders();
  server.send(204);
}

void handleStatus() {
  if (!requireApiKey()) {
    return;
  }
  sendJsonResponse(200, buildStatusJson());
}

void handleRelay() {
  if (!requireApiKey()) {
    return;
  }
  if (!server.hasArg("ch") || !server.hasArg("state")) {
    sendJsonError(400, "Missing required query parameters: ch and state");
    return;
  }

  int ch = -1;
  int state = -1;

  if (!parseStrictInt(server.arg("ch"), ch) || ch < 1 || ch > NUM_RELAYS) {
    sendJsonError(400, "Invalid 'ch' parameter. Must be an integer from 1 to 4.");
    return;
  }

  if (!parseStrictInt(server.arg("state"), state) || (state != 0 && state != 1)) {
    sendJsonError(400, "Invalid 'state' parameter. Must be 0 (OFF) or 1 (ON).");
    return;
  }

  setRelay(static_cast<uint8_t>(ch - 1), state == 1);
  publishMqttState();
  sendJsonResponse(200, buildStatusJson());
}

void handleAll() {
  if (!requireApiKey()) {
    return;
  }
  if (!server.hasArg("state")) {
    sendJsonError(400, "Missing required query parameter: state");
    return;
  }

  int state = -1;
  if (!parseStrictInt(server.arg("state"), state) || (state != 0 && state != 1)) {
    sendJsonError(400, "Invalid 'state' parameter. Must be 0 (OFF) or 1 (ON).");
    return;
  }

  setAllRelays(state == 1);
  publishMqttState();
  sendJsonResponse(200, buildStatusJson());
}

void handleNotFound() {
  if (server.method() == HTTP_OPTIONS) {
    handleOptions();
    return;
  }
  sendJsonError(404, "Endpoint not found. Use /status, /relay, or /all.");
}

void printNetworkInfo() {
  Serial.println(F("\n--- Wi-Fi Connected ---"));
  Serial.print(F("SSID       : "));
  Serial.println(WiFi.SSID());
  Serial.print(F("MAC Address: "));
  Serial.println(WiFi.macAddress());
  Serial.print(F("IP Address : "));
  Serial.println(WiFi.localIP());
  Serial.print(F("Gateway    : "));
  Serial.println(WiFi.gatewayIP());
  Serial.print(F("Subnet Mask: "));
  Serial.println(WiFi.subnetMask());
  Serial.println(F("-----------------------"));
}

void setupWiFi() {
  WiFi.persistent(false);
  WiFi.mode(WIFI_STA);
  WiFi.hostname(DEVICE_HOST);
  WiFi.setAutoReconnect(true);

  Serial.print(F("Device MAC Address: "));
  Serial.println(WiFi.macAddress());
  Serial.print(F("Connecting to Wi-Fi: "));
  Serial.println(WIFI_SSID);

  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);

  const unsigned long startMs = millis();
  while (WiFi.status() != WL_CONNECTED && (millis() - startMs) < WIFI_CONNECT_TIMEOUT_MS) {
    delay(250);
    Serial.print('.');
    yield();
  }

  if (WiFi.status() == WL_CONNECTED) {
    wasWifiConnected = true;
    printNetworkInfo();
  } else {
    wasWifiConnected = false;
    lastWifiReconnectAttemptMs = millis();
    Serial.println(F("\nInitial Wi-Fi connection timed out. Will keep retrying in background."));
  }
}

void maintainWiFiConnection() {
  const bool isConnected = (WiFi.status() == WL_CONNECTED);

  if (isConnected) {
    if (!wasWifiConnected) {
      wasWifiConnected = true;
      printNetworkInfo();

      lastMqttReconnectAttemptMs = millis() - MQTT_RECONNECT_INTERVAL_MS;
    }
    return;
  }

  if (wasWifiConnected) {
    wasWifiConnected = false;
    Serial.println(F("Wi-Fi connection lost. Attempting non-blocking reconnect..."));
  }

  const unsigned long now = millis();
  if (now - lastWifiReconnectAttemptMs >= WIFI_RECONNECT_INTERVAL_MS) {
    lastWifiReconnectAttemptMs = now;
    Serial.println(F("Reconnecting to Wi-Fi..."));
    WiFi.reconnect();
  }
}

void setup() {

  initRelaysSafely();

  Serial.begin(115200);
  delay(100);
  Serial.println();
  Serial.println(F("Booting NodeMCU 4-Channel Relay Controller (HTTP + EMQX TLS)..."));

  setupWiFi();
  setupMqtt();

  server.on("/status", HTTP_GET, handleStatus);
  server.on("/status", HTTP_OPTIONS, handleOptions);

  server.on("/relay", HTTP_GET, handleRelay);
  server.on("/relay", HTTP_OPTIONS, handleOptions);

  server.on("/all", HTTP_GET, handleAll);
  server.on("/all", HTTP_OPTIONS, handleOptions);

  server.onNotFound(handleNotFound);

  const char* headerKeys[] = {"X-API-Key", "Authorization"};
  server.collectHeaders(headerKeys, sizeof(headerKeys) / sizeof(headerKeys[0]));

  server.begin();
  Serial.println(F("HTTP REST API server started on port 80."));
}

void loop() {
  maintainWiFiConnection();
  server.handleClient();
  maintainMqttConnection();
}
