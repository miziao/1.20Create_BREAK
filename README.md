# Create Break

Create Break is a Minecraft 1.21.1 NeoForge mod that links the break table with
vanilla and Create recipe automation.

## Target

- Minecraft: 1.21.1
- NeoForge: 21.1.x
- Java: 21
- Mod id: `create_break`

Optional integrations:

- Create
- JEI

Required integration:

- Polymorph

## Build

On Windows:

```powershell
.\gradlew.bat build
```

On Linux/macOS:

```bash
chmod +x ./gradlew
./gradlew build
```

The mod jar is written to `build/libs/`.

## CI

GitHub Actions builds the project on every push and pull request using JDK 21.
Build artifacts are uploaded from `build/libs/*.jar`.

Tags that start with `v` create a GitHub Release and upload the built jar.
