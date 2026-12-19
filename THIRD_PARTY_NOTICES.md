# Third-party notices

## License scope

The [MIT license](LICENSE) applies to the maintainer's original software and associated software documentation. The loader metadata describes the software license. Original artwork, including the 81 runtime textures, original model geometry and the two bundled builds, is licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) within the scope described in [credits](CREDITS.md). These terms do not change historical CurseForge distributions or grant rights over third-party materials.

## Maps distributed in historical builds

- [pakalewffi](https://www.planetminecraft.com/member/pakalewffi/) created the Basic Mine builds A through R. The author requires written permission for re-uploading builds and permission to distribute modified builds. The linked [Mine A terms](https://www.planetminecraft.com/project/prison-mine---basicminea/) apply to that upload. Individual project links are in the asset register.
- [BAC BUILDS](https://www.planetminecraft.com/member/bac_builds/) created the [medieval lobby](https://www.planetminecraft.com/project/free-lobby-spawn-medieval-theme/) identified by the maintainer. The listing reserves copyright. No permission for bundling this edited lobby has been recorded.
- [chumakmak](https://www.planetminecraft.com/member/chumakmak/) created [Void Runic Arena](https://www.planetminecraft.com/project/void-runic-arena/), used for boss encounters. Redistribution permission is unconfirmed.
- The previous lobby is retained locally for reference and excluded from new artifacts. See [asset origins](docs/ASSET_ORIGINS.md) for the remaining builds and [credits](CREDITS.md) for the project author.

Do not redistribute the current map bundle until all required permissions or replacements are documented. A permission to use a build on a server does not cover shipping editable copies in a mod.

## Platform and toolchain

| Component | Use and terms |
| --- | --- |
| Minecraft Java 26.2 | Players provide the game. See the [EULA](https://www.minecraft.net/en-us/eula) and [Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines). Models reference game textures. Dimension data, test presets and display transforms also incorporate values from game files. Minecraft resources and upstream material remain subject to the applicable platform terms. |
| NeoForge 26.2.0.82 and ModDevGradle 2.0.146 | External loader and build plugin. See [NeoForge licensing](https://github.com/neoforged/NeoForge/blob/26.3.x/README-LICENSE.md) and [ModDevGradle](https://github.com/neoforged/ModDevGradle) for upstream LGPL terms. |
| Forge 65.1.0 and ForgeGradle 7.0.17 | External loader and build plugin. See [MinecraftForge](https://github.com/MinecraftForge/MinecraftForge/blob/26.3/LICENSE.txt) and [ForgeGradle](https://github.com/MinecraftForge/ForgeGradle) for upstream LGPL terms. |
| Gradle | Wrapper files ship with the development sources. Retain [Apache 2.0](licenses/GRADLE-LICENSE.txt) and the [notice](licenses/GRADLE-NOTICE.txt). See [official checksums](https://gradle.org/release-checksums/) and [build details](docs/DEPENDENCIES.md). |
| JUnit Jupiter 5.10.2 and Platform Launcher 1.10.2 | Test dependencies under [EPL 2.0](https://github.com/junit-team/junit-framework/blob/r5.10.2/LICENSE.md). |
| JDK, Python and Pillow | External development tools. Pillow is only used to regenerate optional art. |

The mod JARs do not include the game distribution, the loader runtimes, development tools or JUnit. The links describe upstream projects. Check the exact release terms before bundling their binaries.

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**
