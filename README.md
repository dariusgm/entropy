# Entropy

Ein Fabric-Mod für Minecraft Java (26.3) · A Fabric mod for Minecraft Java (26.3)

> **Warnung / Warning:** Der Mod **löscht Blöcke**. Vorher ein Weltbackup anlegen.
> The mod **deletes blocks**. Back up your world first.

## Was der Mod macht

**Deutsch.** Rund um jeden Spieler lösen sich Blöcke in einem Würfel zufällig auf (Standard: Radius 32, also 64³). Jede Sekunde werden N Blöcke entfernt (gleichmäßig über die 20 Ticks verteilt). N steigt exponentiell von 20 auf 500 nach 20 Minuten und bleibt dann dort. Sichtbare Blöcke (an Luft oder Flüssigkeit grenzend) kommen zuerst dran, unter der Erde werden notfalls auch eingeschlossene Blöcke entfernt. Im Umkreis von 5 Blöcken um den Spieler wird nichts entfernt. Blöcke, die im Überleben nicht zerstörbar sind (Bedrock, Barrier, Command- und Structure-Blöcke, Jigsaw, Structure Void, Reinforced Deepslate), Portale, das Drachenei, Beacons und Ender-Kisten sind immer geschützt, auch wenn Block-Entities gelöscht werden dürfen. Mehrteilige Blöcke wie Türen, Betten und hohes Gras werden nie angefasst. Blöcke mit Flüssigkeit (Wasser, Lava, wasserhaltige Pflanzen und Treppen) sowie Obsidian zählen beim Abbau als entfernt, bleiben aber stehen, damit nicht sofort etwas nachfließt. End-Kristalle und Item-Rahmen sind Entities und werden nie angefasst. Sammelt man bestimmte Items ein, springt die Zeit vorwärts und/oder die Rate wird kurzzeitig erhöht. Der Mod ist standardmäßig inaktiv und wird mit `/entropy start` aktiviert.

**English.** Blocks in a cube around each player slowly dissolve into air (default radius 32, i.e. 64³). Every second N blocks are removed (spread evenly over the 20 ticks). N grows exponentially from 20 to 500 over 20 minutes and then stays there. Visible blocks (next to air or fluid) are preferred; underground, buried blocks are removed as a fallback. Nothing within 5 blocks of the player is removed. Blocks that cannot be broken in survival (bedrock, barriers, command and structure blocks, jigsaw, structure void, reinforced deepslate), portals, the dragon egg, beacons and ender chests are always protected, even when block entities may be deleted. Multi-block parts such as doors, beds and tall grass are never touched. Blocks that hold a fluid (water, lava, waterlogged plants and stairs) and obsidian count as removed but stay in place, so nothing flows back in right after. End crystals and item frames are entities and are never touched. Collecting certain items jumps the clock forward and/or temporarily boosts the rate. The mod is inactive until `/entropy start`.

Der Mod läuft ausschließlich serverseitig und funktioniert auf dem Dedicated Server und im Einzelspieler. / The mod is server-side only and works on dedicated servers and in singleplayer.

## Installation

1. Fabric Loader installieren (Version 0.20.1 oder neuer). / Install Fabric Loader (0.20.1 or newer).
2. Fabric API in den `mods/`-Ordner legen (passend zu Minecraft 26.3). / Put Fabric API for Minecraft 26.3 into `mods/`.
3. Die `entropy-<version>.jar` aus den Releases in `mods/` legen. / Put `entropy-<version>.jar` from the releases into `mods/`.

## Befehle / Commands

Alle Befehle erfordern Berechtigungsstufe 2 (Gamemaster). Änderungen wirken sofort, werden aber erst mit `/entropy save` in die Config geschrieben.
All commands need permission level 2 (game master). Changes take effect immediately and are written to the config only by `/entropy save`.

| Befehl / Command | Wirkung / Effect |
|---|---|
| `/entropy start` / `stop` | Aktiviert bzw. deaktiviert den Mod / Enable or disable the mod |
| `/entropy reset` | Setzt Zeit, Boosts und Item-Höchstwerte aller Spieler zurück / Resets time, boosts and item peaks for all players |
| `/entropy status` | Zeigt Config und (für Spieler) elapsed, N, Boost / Shows config and, for players, elapsed, N, boost |
| `/entropy radius <n>` | Radius des Würfels (1–128) / Cube radius (1–128) |
| `/entropy start-n <n>` | Start-N in Blöcken/s / Start N in blocks/s |
| `/entropy cap <n>` | Maximales N in Blöcken/s / Maximum N in blocks/s |
| `/entropy visible prefer\|only\|any` | Sichtbarkeit: sichtbar zuerst (Standard), nur sichtbar, beliebig / visible first (default), visible only, any |
| `/entropy distance <n>` | Mindestabstand zum Spieler in Blöcken (0–64) / minimum distance to the player in blocks (0–64) |
| `/entropy duration <min>` | Zeit bis zum Cap in Minuten / Minutes until the cap is reached |
| `/entropy boost <item> <faktor>` | Boost-Faktor eines Items setzen / Sets the boost factor for an item |
| `/entropy debug on\|off` | Debug-Logging ein/aus / Debug logging on/off |
| `/entropy save` | Aktuelle Einstellungen in `config/entropy.json` schreiben / Writes current settings to `config/entropy.json` |

## Config

Datei / file: `config/entropy.json` (wird beim ersten Start mit Standardwerten angelegt / created with defaults on first start).

| Feld / Field | Standard / Default | Bedeutung / Meaning |
|---|---|---|
| `radius` | 32 | Würfelradius in Blöcken / cube radius in blocks |
| `startN` | 20 | N zu Beginn, Blöcke pro Sekunde / N at the start, blocks per second |
| `cap` | 500 | N nach `durationMinutes`, danach konstant (≤ 10000) / N after `durationMinutes`, constant afterwards |
| `durationMinutes` | 20 | Zeit bis zum Cap / time until the cap |
| `visibility` | `prefer` | `prefer`: sichtbare Blöcke zuerst, sonst eingeschlossene (funktioniert unter der Erde) / visible first, buried as fallback (works underground); `only`: nur sichtbare / visible only; `any`: beliebig / any |
| `minDistance` | 5 | Blöcke näher als dies am Spieler werden nie entfernt / blocks closer than this to the player are never removed |
| `maxBlocksPerTick` | 60 | Hartes Limit pro Spieler und Tick / hard limit per player and tick |
| `boostDecaySeconds` | 30 | Abklingzeit eines Boosts / decay time of a boost |
| `boostDecayMode` | `linear` | `linear` oder `exponential` / `linear` or `exponential` |
| `items` | Bruchstein, Roheisen, Eisenerz, Diamant / cobblestone, raw iron, iron ore, diamond | Pro Item `timeJumpSeconds` und `boostFactor` / per item `timeJumpSeconds` and `boostFactor` |
| `protectedBlocks` | Bedrock, Drachenei, Spawner, Portale und Portalrahmen, Command Blocks, Barrier, Structure Blocks / bedrock, dragon egg, spawners, portals and frames, command blocks, barrier, structure blocks | Diese Blöcke werden nie entfernt. Bedrock, Portale und das Drachenei sind zusätzlich fest im Code geschützt, auch wenn sie in einer alten Config fehlen. Wasser, Lava und Obsidian werden fest im Code als „verbraucht, nicht entfernt“ behandelt. / Never removed. Bedrock, portals and the dragon egg are also protected in code, even if an old config lacks them. Water, lava and obsidian are fixed in code as consumed without being removed. |
| `deleteBlockEntities` | false | Kisten, Öfen usw. bleiben standardmäßig erhalten / chests, furnaces etc. are kept by default |
| `includeCreative` | false | Auch Spieler im Kreativmodus betreffen / also affect creative players |
| `debug` | false | Debug-Logging / debug logging |

Ungültige Werte werden durch Standardwerte ersetzt und im Log gemeldet. Eine Config im alten Format (`start`, `poisson`) wird beim Laden erkannt: Die Raten-Einstellungen werden dann auf die neuen Standardwerte gesetzt.
Invalid values are replaced with defaults and reported in the log. A config in the old format (`start`, `poisson`) is detected on load and its rate settings are reset to the new defaults.

**Verlauf mit den Standardwerten / Curve with the defaults:** N(t) = 20 · e^(t/τ) mit τ ≈ 373 s: 20/s (0 min), ~45/s (5 min), 100/s (10 min), ~224/s (15 min), 500/s (20 min).
Items verschieben die Uhr (`timeJumpSeconds`) oder erhöhen N kurzzeitig (`boostFactor`). / Items move the clock (`timeJumpSeconds`) or raise N briefly (`boostFactor`).

Spieler im Zuschauermodus sind immer ausgenommen. Der Mod setzt beim Tod, beim Respawn und beim Serverstart den Zustand zurück.
Spectators are always excluded. The state resets on death, respawn and server start.

## Schnellinstallation (Linux) / Quick install (Linux)

Das Skript `install-linux.sh` holt die `.jar` aus dem letzten erfolgreichen Build auf GitHub, entpackt sie und kopiert sie nach `~/.minecraft/mods`. Alte `entropy-*.jar`-Dateien werden dabei ersetzt. Voraussetzung: [GitHub CLI](https://cli.github.com/) mit `gh auth login` (für den Download von Build-Artefakten ist ein Login nötig). Minecraft vorher schließen.
The script `install-linux.sh` fetches the jar from the latest successful build on GitHub, unpacks it and copies it to `~/.minecraft/mods`. Old `entropy-*.jar` files are replaced. Requires the [GitHub CLI](https://cli.github.com/) with `gh auth login` (downloading build artifacts needs a login). Close Minecraft first.

```
./install-linux.sh                          # nach ~/.minecraft/mods / into ~/.minecraft/mods
./install-linux.sh /pfad/zu/mods            # anderer Ordner / another folder
```

Die Fabric API muss separat im selben Ordner liegen (nur eine Datei). / The Fabric API must be in the same folder separately (only one file).

## Bauen / Build

Voraussetzung: JDK 25.
Requirement: JDK 25.

```
./gradlew build
```

Das Ergebnis liegt in `build/libs/`. / The result is in `build/libs/`.

Tests: `./gradlew test` (JUnit, ohne Spiel / without the game).

## Entwicklung starten / Development runs

```
./gradlew runServer                      # Dedicated Server, headless (-Dfabric.noGui=true)
./gradlew runClient                      # Client mit integriertem Server / client with integrated server
./gradlew runClient -Pentropy.logLevel=debug
./gradlew runServer -Pentropy.debugPort=5005   # JDWP-Agent, an die IDE auf localhost:5005 anhängen
```

Die Run-Konfigurationen setzen `-Xmx2G` und `-Dfabric.log.level` (Standard `info`). Der JDWP-Agent ist nur aktiv, wenn `entropy.debugPort` gesetzt ist.
The run configurations set `-Xmx2G` and `-Dfabric.log.level` (default `info`). The JDWP agent is only added when `entropy.debugPort` is set.

Die Eigenschaften `fabric.log.level` und `fabric.noGui` sind im Quellcode von fabric-loader belegt. Weitere Properties wie `fabric.debug.logClassLoadErrors` oder `fabric.debug.logTransformErrors` existieren dort ebenfalls, wurden hier aber nicht getestet.
`fabric.log.level` and `fabric.noGui` are confirmed in the fabric-loader source. Other properties such as `fabric.debug.logClassLoadErrors` or `fabric.debug.logTransformErrors` also exist there but were not tested here.

## Lokal testen / Local testing

Voraussetzung: Docker mit Compose.
Requirement: Docker with Compose.

```
./gradlew build
cp docker/.env.example docker/.env        # RCON_PASSWORD setzen / set RCON_PASSWORD
docker compose -f docker/compose.yml up -d
docker exec -i entropy-mc rcon-cli        # Konsole / console
docker exec entropy-mc rcon-cli entropy status
./scripts/smoke-test.sh                   # Start, Befehle, Log-Prüfung, Stopp / start, commands, log check, stop
```

Das Compose-Setup nutzt das Image `itzg/minecraft-server:stable-java25` mit `TYPE: FABRIC`, Minecraft 26.3, Offline-Modus, RCON und Fabric API von Modrinth. Die Jar wird nach `/data/mods/` eingebunden.
The Compose setup uses `itzg/minecraft-server:stable-java25` with `TYPE: FABRIC`, Minecraft 26.3, offline mode, RCON and Fabric API from Modrinth. The jar is mounted into `/data/mods/`.

Der Smoke-Test prüft Laden, Befehle und das Log, aber keinen Blockabbau: dafür braucht es einen verbundenen Spieler.
The smoke test checks loading, commands and the log, but not block removal, which needs a connected player.

## Fehlerberichte / Bug reports

Bitte diese Dateien mitschicken / Please include these files:

- `logs/latest.log` (Server) bzw. `.minecraft/logs/latest.log` (Client) / server or client log
- `crash-reports/` falls ein Absturz passiert ist / if the game crashed
- `config/entropy.json`
- Minecraft-, Fabric-Loader- und Mod-Version / versions of Minecraft, Fabric Loader and the mod

## Offene Punkte / Open items

- Exponent `alpha` für die Verteilung (`p ∝ n^alpha`) ist **nicht umgesetzt** (TODO).
- Die Ratenkurve, die Boost-Logik und der Item-Tracker sind durch Unit-Tests abgedeckt. Ein Lauf mit verbundenem Spieler ist noch nicht durchgeführt.
- `alpha` is **not implemented** (TODO). Curve, boosts and item tracker are unit-tested; a run with a connected player is still pending.

## Lizenz / License

MIT, siehe / see [LICENSE](LICENSE).
