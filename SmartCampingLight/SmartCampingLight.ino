#include <SoftwareSerial.h>
#include <Adafruit_NeoPixel.h>
#include <TinyGPS++.h>

char COMMAND[50];

int SOS_OUT_PIN = 8;

int LED_NUMS = 50;
int LED_OUT_PIN = 9;
Adafruit_NeoPixel LEDS(LED_NUMS, LED_OUT_PIN);

int GPS_RXD_PIN = 11;
int GPS_TXD_PIN = 10;
SoftwareSerial GPS_SERIAL(GPS_TXD_PIN, GPS_RXD_PIN);
TinyGPSPlus GPS;

void setup() {
  Serial.begin(9600);

  pinMode(SOS_OUT_PIN, OUTPUT);
}

void loop() {
  int pointer = 0;
  while(Serial.available() > 0){
    char income = (char) Serial.read();
    switch(income){
      case '@':
        memset(COMMAND, '\0', sizeof COMMAND);
        break;
      case ':':
        Serial.print("COMMAND: ");
        Serial.println(COMMAND);
        break;
      default:
        COMMAND[pointer++] = income;
        delay(100);
        break;
    }
  }

  if(strcmp(COMMAND, "LED.ON") == 0){ monitorLED("G"); }
  else if(strcmp(COMMAND, "LED.OFF") == 0){ monitorLED("NULL"); }
  else if(strcmp(COMMAND, "SOS.ON") == 0){ monitorSOS("ON"); }
  else if(strcmp(COMMAND, "SOS.OFF") == 0){ monitorSOS("NULL"); }
  else if(strcmp(COMMAND, "GPS.ON") == 0){ monitorGPS("ON"); }
  else if(strcmp(COMMAND, "GPS.OFF") == 0){ monitorGPS("NULL"); }
  else if(strcmp(COMMAND, "MIX.ON") == 0){ clearSerialListeners(); monitorSOS("ON"); while(!monitorGPS("ON")); }
  else if(strcmp(COMMAND, "MIX.OFF") == 0){ clearSerialListeners(); monitorSOS("NULL"); monitorGPS("NULL"); }
  else { clearSerialListeners(); };
}

void clearSerialListeners(){
  monitorLED("NULL");
  monitorSOS("NULL");
  monitorGPS("NULL");
}

void monitorLED(String status) {
  int Red = 0;
  int Green = 0;
  int Blue = 0;

  LEDS.begin();
  LEDS.clear();
  if(status != "NULL"){
    String color = status;
    if(color == "R"){ Red = 255; };
    if(color == "G"){ Green = 255; };
    if(color == "B"){ Blue = 255; };

    for(int i=0; i<LED_NUMS; i++){ //設定「每一個」燈的顏色
      LEDS.setPixelColor(i, LEDS.Color(Red, Green, Blue)); //設定顏色
      LEDS.setBrightness(255);
    }
  }
  LEDS.show(); //顯示
}

void monitorSOS(String status) {
  if(status != "NULL"){
    // Three Short
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(200); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(200); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(200); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)

    // Three Long 
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(380); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(380); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(380); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)

    // Three Short, With One Shorter In Middle
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(200); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(190); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)
    tone(SOS_OUT_PIN, 9999);
    monitorLED("R");
    delay(200); //millisecond(s)
    noTone(SOS_OUT_PIN);
    LEDS.clear(); LEDS.show();
    delay(170); //millisecond(s)

    delay(1000);
  }
}

bool monitorGPS(String status) {
  GPS_SERIAL.begin(9600);
  if(status != "NULL"){
    GPS_SERIAL.listen();
    while(GPS_SERIAL.available() > 0){
      int data = GPS_SERIAL.read();
      bool check = GPS.encode(data);
      delay(2);
      if(check){
        Serial.print("{ ");
        Serial.print("\"action\": \"device_data\", ");
        Serial.print("\"data\": [{ ");
        Serial.print("\"lattitude\": \"");
        Serial.print(GPS.location.lat());
        Serial.print("\", ");
        Serial.print("\"logtitude\": \"");
        Serial.print(GPS.location.lng());
        Serial.print("\" }]");
        Serial.print(" }");
        return true;
      }
    }
  }
  GPS_SERIAL.end();
  return false;
}
