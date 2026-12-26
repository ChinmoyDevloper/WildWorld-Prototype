# WildWorld Prototype

WildWorld is an early Fabric mod experiment for Minecraft Java Edition, exploring
custom procedural terrain, biomes, settlements, and survival weather systems.
This repository is the initial open-source prototype (v0.1.0), not the finished
WildWorld project or a production-ready multiplayer release.

## What's in this snapshot

- Custom world preset, terrain generation, continents, drainage and biomes.
- Experimental trees, rock formations, settlements and structure logic.
- A 20,000 × 20,000 block Overworld border.
- Experimental cold, blizzard, storm, wind and aurora-related client or gameplay code.
- Java regression entry points for terrain and settlement planning.

These are development features, not a claim that every feature is complete or
tested. Later WildWorld releases are outside the scope of this snapshot.

## Requirements

- Minecraft Java Edition 26.4.1
- JDK 25
- Fabric Loader 0.20.1
- Fabric API 0.170.0+26.4.1

## Build and run

Run the following from the project root in Windows PowerShell:

```powershell
.\gradlew.bat clean build
.\gradlew.bat runClient
```

On Linux or macOS, use `./gradlew clean build` and `./gradlew runClient`.
The first build needs network access to resolve dependencies. Offline mode
requires a populated cache. The expected mod JAR is
`build/libs/wildworld-0.1.0.jar`; do not install the source JAR as a mod.
Use a separate test instance and create a new world with the WildWorld preset
(`wildworld:wildworld`). Example test seed: `4074372885718519489`.

## Testing

The Gradle test task includes the `verifyPlanTest` and `verifyTerrainTest`
regression entry points:

```powershell
.\gradlew.bat test
```

This public snapshot does not include local QA scripts, game saves, caches or
private test logs. Build, compatibility and dedicated server behavior should
be tested before deployment. Back up existing worlds; terrain changes affect
new chunks, and old/new terrain may meet abruptly. Do not downgrade worlds
that use new structure pieces.

## Manual checks

    /worldborder get
    /gamemode spectator
    /locate structure minecraft:stronghold
    /locate structure minecraft:trial_chambers
    /locate structure minecraft:mineshaft
    /locate structure minecraft:monument
    /locate structure wildworld:village
    /locate structure wildworld:water_village
    /locate biome wildworld:wetland_marsh
    /locate biome wildworld:autumn_forest
    /tp @s 6144 150 6144 180 20
    /tp @s 3584 150 6144 180 20
    /tp @s -8192 150 6144 180 20
    /tp @s -7192 145 -4712
    /tp @s -9560 135 -9624
    /tp @s -9496 135 -2200
    /time set 3000
    /time set 9000
    /time set 15000

Check the portal frame, then make a Nether portal and complete the End route in a disposable survival world. At villages observe workers returning home, open trades, supply food, check breeding and farming, and test raids separately. Review run/logs/latest.log after testing.

## Contributing

Please include the Minecraft, Fabric and Java versions, seed or reproduction
steps, and relevant logs (with personal information removed) in bug reports.
This is an early experimental project; contributions and feedback are welcome.

## License

The original WildWorld prototype code and assets in this snapshot are provided
under the MIT license. See [LICENSE](LICENSE) and
[third-party notices](THIRD_PARTY_NOTICES.md) for the Gradle Wrapper and
dependency notices.
