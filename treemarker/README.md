# Tree Marker (Fabric, Minecraft 1.21.4, nur Client)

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
Benötigt JDK 21 und Gradle (oder einen Gradle-Wrapper):
```
gradle wrapper --gradle-version 8.12
./gradlew build
```
Die Jar liegt dann in `build/libs/` → in den `mods`-Ordner mit Fabric Loader + Fabric API (1.21.4).
