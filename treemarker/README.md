# Tree Marker (Fabric, Minecraft 26.3, nur Client)

Markiere einen Quader – alle Bäume darin werden **rot umrandet** (Gelb = dein Bereich).

## Bedienung
| Taste | Funktion |
|---|---|
| `R` | Block im Fadenkreuz als Ecke setzen (abwechselnd Ecke 1 / Ecke 2) |
| `C` | Auswahl löschen |
| `V` | Markierung an/aus |

Alternativ: `/treemark pos1`, `/treemark pos2`, `/treemark clear`, `/treemark toggle`.
Tasten lassen sich unter Optionen → Steuerung → "Tree Marker" ändern.

Ein "Baum" = zusammenhängende Holzstämme mit mindestens einem anliegenden Blatt-Block
(Holzstapel ohne Blätter werden ignoriert). Max. Bereich: 400 000 Blöcke.

## Bauen
Benötigt JDK 25 und Gradle (oder einen Gradle-Wrapper):
```
gradle wrapper --gradle-version 9.8.2
./gradlew build
```
Fertige Jar: `dist/treemarker-1.0.0-mc26.3.jar` (Java 25 nötig).

## Einstellungen
Mit [Mod Menu](https://modrinth.com/mod/modmenu) installiert: Mods → Tree Marker → Konfiguration.
Dort: Markierung an/aus, gelbe Auswahl-Linie (Standard: aus), Bereich über volle Höhe (Standard: an),
Blätter mitmarkieren (Standard: aus), Farbe und Linienstärke. Gespeichert in `config/treemarker.json`.
Ohne Mod Menu läuft die Mod normal, nur ohne Einstellungsmenü.
Max. Bereich: 40 000 Blöcke Grundfläche (z. B. 200×200).
