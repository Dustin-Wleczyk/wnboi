# WNBOI for NeoForge 26.3

This is an unofficial Minecraft 26.3 port. Credit for the original project belongs to SamsTheNerd and the original contributors. HexGloop uses its radial menu. To support the original project or propose an upstream change, visit its repository and follow the owners’ contribution guidelines. Please do not open pull requests against this port. [Original project](https://github.com/SamsTheNerd/wnboi) · [Source revision used by the port](https://github.com/SamsTheNerd/wnboi/tree/ac85e4663979e70de37e157274304e9429294aff)

## Build the gameplay JAR

Use JDK 25. From the directory containing this README and the port’s `settings.gradle`, run the Gradle wrapper. The first build downloads tools and dependencies.

```sh
./gradlew :neoforge:jar
```

On Windows use `gradlew.bat :neoforge:jar`. The installable artifact is `neoforge/build/libs/wnboi-neoforge-0.0.4+26.3.1.jar`.

## Test in Minecraft

The port requires Minecraft 26.3 and supports NeoForge 26.3.0.98 through 26.3.0.102, inclusive. The source build targets NeoForge 26.3.0.98. Put the gameplay JAR in a fresh profile’s `mods/` directory alongside its runtime dependencies. Use the same mod set on the dedicated server and connecting client when testing multiplayer.

## Notices

The port includes the project license in its gameplay JAR. [LGPLv3](LICENSES/LGPL-3.0.txt) and [GPLv3 companion text](LICENSES/GPL-3.0.txt)
