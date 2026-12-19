# Sky Prison build requirements

The development tree still uses the 1.0.0 version string. The November 27 release and the December 18 development builds have different contents. Keep them separate.

## Toolchain

| Project | Game and loader | Plugin | Gradle distribution |
| --- | --- | --- | --- |
| Root | Minecraft Java 26.2, NeoForge 26.2.0.82 | ModDevGradle 2.0.146 | 9.2.1 |
| `forge/` | Minecraft Java 26.2, Forge 65.1.0 | ForgeGradle 7.0.17 | 9.5.0 |

Both builds target JDK 25. ForgeGradle also uses a JDK 8 bootstrap toolchain. JUnit Jupiter 5.10.2 and JUnit Platform Launcher 1.10.2 are test dependencies. Use Python 3.10 or later for preparation and packaging. The December review used Python 3.12.14. Pillow 13.0.0 was used separately to reproduce the older GUI and equipment artwork.

The root wrapper JAR matches Gradle's 8.14 family. It starts the configured 9.2.1 distribution. The Forge wrapper matches the 9.5.0 release. Both distribution URLs have SHA-256 pins. Check JAR and distribution digests independently against [Gradle's published checksums](https://gradle.org/release-checksums/). The existing historical notices in `licenses/` should be checked against those exact wrapper releases before public distribution.

## Build order

Use the [PowerShell instructions](../README.md#build-from-source). A first setup needs internet access. Some Minecraft artifact generators can request manifests even with Gradle offline. Run the two builds sequentially when sharing a Gradle user home.

1. Run the root wrapper for NeoForge. Use the full GameTest task without a filter.
2. Run any Forge cleanup first. Then run `python scripts/prepare_forge07.py` from the root. This rewrites the Forge build configuration, resources and shared adapters. It expects the checked-in Forge wrapper files.
3. Run the Forge wrapper with `-p forge` and supply the path to the JDK 8 installation. Forge registers the shared progression GameTests. NeoForge also runs the historical world suites.
4. Inspect `build/libs/`, `forge/build/libs/` and the JUnit XML reports in each project's `build/test-results/test/`. Raw reports can contain machine names and should remain private.
5. Use a fresh development checkout for local packaging. The packager refuses a populated destination. It checks the 22 active schematics, their hashes, loader metadata, JSON, classes and ZIP integrity. Packaging does not settle redistribution rights.

WorldEdit is not required to play. Required maps and source links are listed in [asset origins](ASSET_ORIGINS.md). See [third-party notices](../THIRD_PARTY_NOTICES.md) and [credits](../CREDITS.md).
