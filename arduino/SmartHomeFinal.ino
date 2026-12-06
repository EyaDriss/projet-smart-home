/*
  Maison intelligente - ESP32 + Firebase Realtime Database
  Toit (servo 180°) + capteur de pluie + DHT11 + LED + ventilateur (servo 360°)

  Bibliothèques à installer (Gestionnaire de bibliothèques) :
    - ESP32Servo
    - DHT sensor library (Adafruit) + Adafruit Unified Sensor
    - Firebase Arduino Client Library for ESP8266 and ESP32 (auteur : Mobizt)   // AJOUT FIREBASE

  Moniteur Série (115200 bauds), pour tester sans téléphone :
    f = fermer le toit (manuel)     o = ouvrir le toit (manuel)
    a = mode automatique (capteur)  m = mode manuel (capteur ignoré)
    h = activer/désactiver la règle humidité
    u / d = augmenter / baisser le seuil de pluie de 100
    1 = LED on    0 = LED off
    v = ventilateur ON   w = ventilateur OFF
    + / - = régler l'arrêt du ventilateur, i = inverser le sens

  Firebase :
    /maison/etat       -> écrit par l'ESP32 (l'application lit)
    /maison/commandes  -> écrit par l'application (l'ESP32 lit et applique)
*/

#include <ESP32Servo.h>
#include "DHT.h"
#include <WiFi.h>                       
#include <Firebase_ESP_Client.h>       
#include "addons/TokenHelper.h"         
#include "addons/RTDBHelper.h"          // AJOUT FIREBASE
// ====================== AJOUT FIREBASE  ======================
#define WIFI_SSID       "Asma"          // Wi-Fi 2,4 GHz uniquement
#define WIFI_PASSWORD   "assouma123"
#define API_KEY         "AIzaSyAowXyNtdIWjseXs4xzBBHQ7bO6IT9h18I"  
#define DATABASE_URL    "maison-intelligente-38439-default-rtdb.europe-west1.firebasedatabase.app"
// ========================================================================

#define PIN_PLUIE       34   // sortie analogique AO du capteur de pluie
#define PIN_SERVO_TOIT  18
#define PIN_DHT         23   // DATA du DHT11
#define DHTTYPE         DHT11
#define PIN_LED         22
#define PIN_SERVO_VENT  19

// ---------- Réglages ----------
// Le seuil doit être ENTRE la valeur à sec et la valeur mouillée (voir Moniteur Série)
int SEUIL_PLUIE = 2500;
const int ANGLE_OUVERT = 0;  // barre sortie
const int ANGLE_FERME  = 90;   // barre rentrée
const unsigned long DELAI_REOUVERTURE = 10000; // ms de "sec" avant de rouvrir

const bool LED_AU_DEMARRAGE = false;   // false = LED éteinte au démarrage

// Réglages humidité (prévision simple)
bool utiliserHumidite = false;   // false = on mesure seulement ; true = l'humidité peut fermer le toit
float SEUIL_HUMIDITE = 80.0;     // % : si humidité >= seuil -> fermer le toit

Servo servoToit;
Servo servoVent;
DHT dht(PIN_DHT, DHTTYPE);

bool toitFerme = false;      // état du toit
bool modeAuto = true;        // true = le capteur décide
unsigned long dernierMouille = 0;
unsigned long dernierAffichage = 0;

// Dernières valeurs du DHT11
float temperature = 0;
float humidite = 0;
bool dhtValide = false;
unsigned long dernierDHT = 0;

// État de la LED
bool ledAllumee = false;

// Ventilateur (servo 360°)
int vitesseStop = 90;        // valeur d'arrêt (varie un peu selon le servo : 88 à 92)
int vitesseOn   = 180;       // 180 = un sens, 0 = l'autre sens
bool ventilateurOn = false;  // état actuel

int valeurPluie = 0;         // AJOUT FIREBASE : dernière valeur du capteur de pluie (avant : locale à loop)

// ====================== AJOUT FIREBASE : variables ======================
FirebaseData fbdo;
FirebaseAuth auth;
FirebaseConfig config;

bool firebaseDemarre = false;          
bool commandesInitialisees = false;    // /maison/commandes alignées sur l'état réel
unsigned long dernierEssaiFirebase = 0;
unsigned long dernierEnvoi = 0;
unsigned long dernierLectureCmd = 0;
const unsigned long INTERVALLE_ETAT = 5000;   // envoi de l'état au moins toutes les 5 s
const unsigned long INTERVALLE_CMD  = 1500;   // lecture des commandes toutes les 1,5 s

// Dernières commandes vues 
bool  derLed = false, derVent = false, derToit = false, derAuto = true, derHum = false;
int   derSeuilPluie = 0;
float derSeuilHum = 0;

// Dernier état envoyé (pour envoyer tout de suite quand quelque chose change)
bool envToit = false, envLed = false, envVent = false, envAuto = true, envHum = false, envPluie = false;
// ========================================================================

void setToit(bool ferme) {
  if (ferme == toitFerme) return;
  toitFerme = ferme;
  servoToit.write(ferme ? ANGLE_FERME : ANGLE_OUVERT);
  Serial.println(ferme ? "Toit FERME" : "Toit OUVERT");
}

void setModeAuto(bool on) {
  modeAuto = on;
  Serial.println(on ? "Mode AUTO" : "Mode MANUEL");
}

void setLed(bool on) {
  ledAllumee = on;
  digitalWrite(PIN_LED, on ? HIGH : LOW);
  Serial.println(on ? "LED allumee" : "LED eteinte");
}

void setVentilateur(bool on) {
  ventilateurOn = on;
  servoVent.write(on ? vitesseOn : vitesseStop);
  Serial.println(on ? "Ventilateur ON" : "Ventilateur OFF");
}

// Moyenne de 10 lectures pour éviter les valeurs parasites
int lirePluie() {
  long somme = 0;
  for (int i = 0; i < 10; i++) {
    somme += analogRead(PIN_PLUIE);
    delay(2);
  }
  return somme / 10;
}

void gererPluieAuto(int valeur) {
  bool mouille = valeur < SEUIL_PLUIE;

  if (mouille) {
    dernierMouille = millis();
    setToit(true);
  } else if (toitFerme && millis() - dernierMouille > DELAI_REOUVERTURE) {
    setToit(false);
  }
}

// Lecture du DHT11 (1 lecture toutes les 2 secondes maximum)
void lireDHT() {
  if (millis() - dernierDHT < 2000) return;
  dernierDHT = millis();

  float h = dht.readHumidity();
  float t = dht.readTemperature();
  if (isnan(h) || isnan(t)) {
    dhtValide = false;
    Serial.println("Erreur lecture DHT11");
    return;
  }
  humidite = h;
  temperature = t;
  dhtValide = true;
  Serial.printf("Temperature: %.1f C | Humidite: %.0f %%\n", temperature, humidite);
}

// Si l'humidité dépasse le seuil, on ferme le toit (désactivé par défaut)
void gererHumiditeAuto() {
  if (!utiliserHumidite || !dhtValide) return;
  if (humidite >= SEUIL_HUMIDITE) {
    dernierMouille = millis();   // empêche la réouverture tant que c'est humide
    setToit(true);
  }
}



// Connexion Wi-Fi (attend 15 s maximum, sinon on continue en mode local)
void connecterWifi() {
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  Serial.print("Connexion Wi-Fi");
  unsigned long t0 = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - t0 < 15000) {
    delay(300);
    Serial.print(".");
  }
  if (WiFi.status() == WL_CONNECTED) {
    Serial.print("\nWi-Fi OK, IP : ");
    Serial.println(WiFi.localIP());
  } else {
    Serial.println("\nWi-Fi indisponible : mode local (capteurs seulement)");
  }
}

// Démarrage de Firebase avec connexion anonyme
void initFirebase() {
  dernierEssaiFirebase = millis();

  config.api_key = API_KEY;
  config.database_url = DATABASE_URL;
  config.token_status_callback = tokenStatusCallback;

  if (Firebase.signUp(&config, &auth, "", "")) {
    Serial.println("Firebase : connexion anonyme OK");
    Firebase.begin(&config, &auth);
    Firebase.reconnectWiFi(true);
    firebaseDemarre = true;
  } else {
    Serial.printf("Firebase : echec connexion (%s)\n", config.signer.signupError.message.c_str());
  }
}

void realignerCommandes() {  
  FirebaseJson json;
  json.set("led", ledAllumee);
  json.set("ventilateur", ventilateurOn);
  json.set("toit", toitFerme);
  json.set("modeAuto", modeAuto);
  json.set("utiliserHumidite", utiliserHumidite);
  if (Firebase.RTDB.updateNode(&fbdo, "/maison/commandes", &json)) {
    derLed = ledAllumee; derVent = ventilateurOn; derToit = toitFerme;
    derAuto = modeAuto; derHum = utiliserHumidite;
  }
}

// Envoie l'état réel de la maquette (l'application lit /maison/etat)
void envoyerEtat() {
  bool changement = etatChange();
  FirebaseJson json;
  if (dhtValide) {
    json.set("temperature", temperature);
    json.set("humidite", humidite);
  }
  json.set("pluieValeur", valeurPluie);
  json.set("pluieDetectee", valeurPluie < SEUIL_PLUIE);
  json.set("toitFerme", toitFerme);
  json.set("led", ledAllumee);
  json.set("ventilateur", ventilateurOn);
  json.set("modeAuto", modeAuto);
  json.set("utiliserHumidite", utiliserHumidite);
  json.set("seuilPluie", SEUIL_PLUIE);
  json.set("seuilHumidite", SEUIL_HUMIDITE);
  json.set("dernierSignal/.sv", "timestamp");   // heure du serveur : sert à savoir si l'ESP32 est en ligne

  if (!Firebase.RTDB.updateNode(&fbdo, "/maison/etat", &json)) {
    Serial.printf("Erreur envoi etat : %s\n", fbdo.errorReason().c_str());
  }

  envToit = toitFerme; envLed = ledAllumee; envVent = ventilateurOn;
  envAuto = modeAuto; envHum = utiliserHumidite; envPluie = (valeurPluie < SEUIL_PLUIE);
  if (changement) realignerCommandes();
}

bool etatChange() {
  return toitFerme != envToit || ledAllumee != envLed || ventilateurOn != envVent ||
         modeAuto != envAuto || utiliserHumidite != envHum ||
         (valeurPluie < SEUIL_PLUIE) != envPluie;
}

// Au premier démarrage : /maison/commandes prend l'état réel, pour ne rien déclencher par erreur
void initialiserCommandes() {
  FirebaseJson json;
  json.set("led", ledAllumee);
  json.set("ventilateur", ventilateurOn);
  json.set("toit", toitFerme);
  json.set("modeAuto", modeAuto);
  json.set("utiliserHumidite", utiliserHumidite);
  json.set("seuilPluie", SEUIL_PLUIE);
  json.set("seuilHumidite", SEUIL_HUMIDITE);

  if (Firebase.RTDB.setJSON(&fbdo, "/maison/commandes", &json)) {
    derLed = ledAllumee; derVent = ventilateurOn; derToit = toitFerme;
    derAuto = modeAuto; derHum = utiliserHumidite;
    derSeuilPluie = SEUIL_PLUIE; derSeuilHum = SEUIL_HUMIDITE;
    commandesInitialisees = true;
    Serial.println("Firebase : commandes initialisees");
  } else {
    Serial.printf("Erreur init commandes : %s\n", fbdo.errorReason().c_str());
  }
}

// Petites fonctions : renvoient true seulement si la valeur a CHANGE depuis la dernière lecture
bool changementBool(FirebaseJson &json, const char* cle, bool &dernier) {
  FirebaseJsonData d;
  if (!json.get(d, cle) || !d.success) return false;
  bool v = d.to<bool>();
  if (v == dernier) return false;
  dernier = v;
  return true;
}

bool changementInt(FirebaseJson &json, const char* cle, int &dernier) {
  FirebaseJsonData d;
  if (!json.get(d, cle) || !d.success) return false;
  int v = d.to<int>();
  if (v == dernier) return false;
  dernier = v;
  return true;
}

bool changementFloat(FirebaseJson &json, const char* cle, float &dernier) {
  FirebaseJsonData d;
  if (!json.get(d, cle) || !d.success) return false;
  float v = d.to<float>();
  if (fabs(v - dernier) < 0.01) return false;
  dernier = v;
  return true;
}

// Lit /maison/commandes et applique ce qui a changé avec les fonctions existantes
void lireCommandes() {
  if (!Firebase.RTDB.getJSON(&fbdo, "/maison/commandes")) {
    Serial.printf("Erreur lecture commandes : %s\n", fbdo.errorReason().c_str());
    return;
  }
  FirebaseJson &json = fbdo.jsonObject();

  if (changementBool(json, "led", derLed)) setLed(derLed);
  if (changementBool(json, "ventilateur", derVent)) setVentilateur(derVent);
  if (changementBool(json, "toit", derToit)) {
    setModeAuto(false);          // commande manuelle du toit : on passe en manuel, sinon le capteur l'annule
    setToit(derToit);
  }
  if (changementBool(json, "modeAuto", derAuto)) setModeAuto(derAuto);
  if (changementBool(json, "utiliserHumidite", derHum)) {
    utiliserHumidite = derHum;
    Serial.println(utiliserHumidite ? "Regle humidite ACTIVE" : "Regle humidite DESACTIVEE");
  }
  if (changementInt(json, "seuilPluie", derSeuilPluie)) {
    SEUIL_PLUIE = derSeuilPluie;
    Serial.printf("Seuil pluie = %d\n", SEUIL_PLUIE);
  }
  if (changementFloat(json, "seuilHumidite", derSeuilHum)) {
    SEUIL_HUMIDITE = derSeuilHum;
    Serial.printf("Seuil humidite = %.0f\n", SEUIL_HUMIDITE);
  }
}

// Appelée à chaque tour de loop() : ne fait rien si le Wi-Fi ou Firebase ne sont pas prêts
void synchroFirebase() {
  if (WiFi.status() != WL_CONNECTED) return;

  if (!firebaseDemarre) {
    if (dernierEssaiFirebase == 0 || millis() - dernierEssaiFirebase > 15000) initFirebase();
    return;
  }
  if (!Firebase.ready()) return;

  if (!commandesInitialisees) {
    initialiserCommandes();
    return;
  }

  unsigned long maintenant = millis();

  // Envoi de l'état : toutes les 5 s, ou tout de suite si quelque chose change (1 s minimum entre deux envois)
  if (maintenant - dernierEnvoi >= 1000 &&
      (etatChange() || maintenant - dernierEnvoi >= INTERVALLE_ETAT)) {
    envoyerEtat();
    dernierEnvoi = millis();
  }

  // Lecture des commandes de l'application
  if (maintenant - dernierLectureCmd >= INTERVALLE_CMD) {
    dernierLectureCmd = maintenant;
    lireCommandes();
  }
}
// ========================================================================

void lireCommandeSerie() {
  if (!Serial.available()) return;
  char c = Serial.read();
  switch (c) {
    case 'f': setToit(true); break;
    case 'o': setToit(false); break;
    case 'a': setModeAuto(true); break;
    case 'm': setModeAuto(false); break;
    case 'h': utiliserHumidite = !utiliserHumidite;
              Serial.println(utiliserHumidite ? "Regle humidite ACTIVE" : "Regle humidite DESACTIVEE");
              break;

    // Régler le seuil de pluie sans retéléverser
    case 'u': SEUIL_PLUIE += 100;
              Serial.printf("Seuil pluie = %d\n", SEUIL_PLUIE);
              break;
    case 'd': SEUIL_PLUIE -= 100;
              if (SEUIL_PLUIE < 0) SEUIL_PLUIE = 0;
              Serial.printf("Seuil pluie = %d\n", SEUIL_PLUIE);
              break;

    // LED
    case '1': setLed(true); break;
    case '0': setLed(false); break;

    // Ventilateur
    case 'v': setVentilateur(true); break;
    case 'w': setVentilateur(false); break;
    case 'i':
      vitesseOn = (vitesseOn == 180) ? 0 : 180;
      Serial.printf("Sens inverse (vitesseOn = %d)\n", vitesseOn);
      if (ventilateurOn) setVentilateur(true);
      break;
    case '+':
    case '-':
      vitesseStop += (c == '+') ? 1 : -1;
      Serial.printf("vitesseStop = %d\n", vitesseStop);
      if (!ventilateurOn) servoVent.write(vitesseStop);
      break;
  }
}

void setup() {
  Serial.begin(115200);
  analogReadResolution(12);         // valeurs de 0 à 4095
  analogSetAttenuation(ADC_11db);   // plage complète 0 à 3,3 V
  // Recommandé par ESP32Servo quand on utilise plusieurs servos
  ESP32PWM::allocateTimer(0);
  ESP32PWM::allocateTimer(1);

  pinMode(PIN_PLUIE, INPUT);
  dht.begin();

  pinMode(PIN_LED, OUTPUT);
  setLed(LED_AU_DEMARRAGE);

  servoToit.setPeriodHertz(50);
  servoToit.attach(PIN_SERVO_TOIT);
  servoToit.write(ANGLE_OUVERT);

  servoVent.attach(PIN_SERVO_VENT, 500, 2400);
  setVentilateur(false);

  connecterWifi();              
  if (WiFi.status() == WL_CONNECTED) initFirebase();   

  Serial.println("Toit pret (mode AUTO). f/o = manuel, a/m = auto/manuel, h = regle humidite, u/d = seuil pluie");
  Serial.println("1/0 = LED, v/w = ventilateur, +/- = arret ventilateur, i = inverser sens");
}

void loop() {
  lireCommandeSerie();
  lireDHT();

  int valeur = lirePluie();
  valeurPluie = valeur;          
  if (modeAuto) {
    gererHumiditeAuto();         // avant la pluie, pour garder le toit fermé si humide
    gererPluieAuto(valeur);
  }

  synchroFirebase();            

  // Affiche la valeur du capteur toutes les secondes (utile pour calibrer le seuil)
  if (millis() - dernierAffichage > 1000) {
    dernierAffichage = millis();
        Serial.printf("Capteur pluie: %d (seuil %d) -> %s | mode %s | WiFi %s | Firebase %s\n",
                  valeur, SEUIL_PLUIE,
                  valeur < SEUIL_PLUIE ? "MOUILLE" : "SEC",
                  modeAuto ? "AUTO" : "MANUEL",
                  WiFi.status() == WL_CONNECTED ? "OK" : "NON",
                  (firebaseDemarre && Firebase.ready()) ? "OK" : "NON");
  }
}
