# Maison intelligente (ESP32 + Firebase)

Maquette de maison intelligente : un toit se ferme automatiquement quand le capteur de pluie (ou l'humidité du DHT11) détecte un risque de pluie. La LED, le ventilateur et le toit sont aussi commandés depuis une application mobile via Firebase.

---

## 1. Installation

### Matériel
- ESP32 DevKit V1
- Capteur de pluie (sortie analogique AO)
- Servomoteur SG90 (toit)
- Servomoteur SG90 360° (ventilateur)
- Capteur DHT11
- LED (branchée sans résistance)
- Breadboard et fils Dupont

### Logiciel
1. Installer l'**Arduino IDE** et ajouter la carte **ESP32** (Gestionnaire de cartes → *esp32 by Espressif*).
2. Installer les bibliothèques (Gestionnaire de bibliothèques) :
   - `ESP32Servo`
   - `DHT sensor library` (Adafruit) + `Adafruit Unified Sensor`
   - `Firebase Arduino Client Library for ESP8266 and ESP32` (Mobizt)
3. Créer un projet **Firebase** : activer *Realtime Database* et *Authentication* (méthodes **Anonyme** et **Email/mot de passe**).
4. Application mobile : ouvrir le projet dans **Android Studio**, ajouter le fichier `google-services.json` dans `app/`, puis lancer l'application sur le téléphone.

---

## 2. Schéma de câblage

| Composant | Broche du composant | Broche ESP32 |
|---|---|---|
| Capteur de pluie | AO | GPIO 34 |
| Capteur de pluie | VCC / GND | 3V3 / GND |
| Servo toit (SG90) | Signal | GPIO 18 |
| Servo toit (SG90) | VCC / GND | 5V (VIN) / GND |
| Servo ventilateur (SG90 360°) | Signal | GPIO 19 |
| Servo ventilateur (SG90 360°) | VCC / GND | 5V (VIN) / GND |
| DHT11 | DATA | GPIO 23 |
| DHT11 | VCC / GND | 3V3 / GND |
| LED | Anode (+) | GPIO 22 |
| LED | Cathode (-) | GND |

Tous les GND sont reliés ensemble.

![Schéma de câblage](docs/cablage.png)

---

## 3. Utilisation

### Fonctionnement automatique
- **Pluie détectée** (valeur du capteur < seuil, 2500 par défaut) : le toit se ferme.
- **Fin de la pluie** : le toit se rouvre après 10 secondes.
- **Règle humidité** : si activée et humidité ≥ 80 %, le toit se ferme avant la pluie.

### Application mobile
- **Accueil** : température, humidité, pluie, état du toit, de la LED et du ventilateur.
- **Commandes** : allumer/éteindre la LED, le ventilateur, ouvrir/fermer le toit, choisir le mode automatique ou manuel.
- **Réglages** : seuil de pluie, seuil d'humidité, activer la règle humidité.

### Moniteur Série (115200 bauds)

| Touche | Action |
|---|---|
| `f` / `o` | Fermer / ouvrir le toit |
| `a` / `m` | Mode automatique / manuel |
| `h` | Activer / désactiver la règle humidité |
| `u` / `d` | Seuil de pluie +100 / -100 |
| `1` / `0` | LED allumée / éteinte |
| `v` / `w` | Ventilateur ON / OFF |
