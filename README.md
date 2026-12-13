# Babric Vignette

A small client-side mod for **Minecraft Beta 1.7.3** on **Babric/Fabric Loader**.

It adds one compact vignette slider to the Video Settings screen:

- `Vignette: 0%` — disables the vanilla vignette;
- `Vignette: 100%` — preserves the vanilla vignette exactly;
- values in between linearly scale the vanilla vignette intensity.

The mod keeps Minecraft's original vignette rendering and texture. It only scales the RGB value used by the vanilla vignette blend pass.

## Requirements

- JDK 21 for running Gradle 8.6; the produced mod bytecode targets Java 8;
- Internet access on the first build so Gradle can resolve Babric Loom, Minecraft, Barn mappings and Fabric Loader;
- Minecraft Beta 1.7.3 instance using Babric/Fabric Loader `0.15.6-babric.2` or newer compatible Babric build.

No Fabric API is required.

## Build

Linux/macOS:

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew clean build
```

Gradle 8.6 does not run on Java 25; use JDK 21 for the build process.

Windows:

```bat
gradlew.bat clean build
```

The remapped distributable mod JAR is copied to:

```text
dist/babric-vignette-1.0.5.jar
```

Gradle's normal intermediate outputs remain under `build/` and are not part of the source distribution.

## Install

1. Install Babric/Fabric Loader for Minecraft Beta 1.7.3.
2. Copy `dist/babric-vignette-1.0.5.jar` into the instance's `mods/` directory.
3. Start the game and open **Options → Video Settings**.
4. Use the `Vignette: N%` slider after the existing video options.

The control continues Video Settings' normal two-column option grid. Its position is calculated after the existing video-option widgets are created, so UniTweaks' additional video settings are counted as well. It uses the same dark background state and the same 8x20 slider thumb regions from `/gui/gui.png` as Minecraft Beta 1.7.3's built-in sliders; no custom UI textures are included.

The selected value is stored in Fabric Loader's config directory as:

```text
config/vignette.properties
```

## Runtime dependencies

- Minecraft Beta 1.7.3;
- Babric/Fabric Loader.

The build uses the pinned Barn mappings and Babric Loom versions from `gradle.properties` / `build.gradle`.
