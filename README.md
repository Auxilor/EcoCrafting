<div align="center">

# EcoCrafting

**An in-game recipe book, and custom recipes for every workstation.**

[![Version](https://img.shields.io/github/v/tag/Auxilor/EcoCrafting?sort=semver&style=for-the-badge&label=version&color=2ea44f)](https://ecohub.wiki/resources/ecocrafting)
[![Build](https://img.shields.io/github/actions/workflow/status/Auxilor/EcoCrafting/build.yml?branch=master&style=for-the-badge&label=build)](https://github.com/Auxilor/EcoCrafting/actions/workflows/build.yml)
[![Servers](https://img.shields.io/bstats/servers/32767?style=for-the-badge&color=informational)](https://bstats.org/plugin/bukkit/EcoCrafting/32767)
[![Players](https://img.shields.io/bstats/players/32767?style=for-the-badge&color=informational)](https://bstats.org/plugin/bukkit/EcoCrafting/32767)
[![Discord](https://img.shields.io/discord/452518336627081236?style=for-the-badge&label=discord&color=5865F2)](https://discord.gg/ZcwpSsE)

![Minecraft 1.21+](https://img.shields.io/badge/Minecraft-1.21+-62B47A?style=flat-square)
![Spigot, Paper and Folia](https://img.shields.io/badge/Spigot%20%7C%20Paper%20%7C%20Folia-supported-F7CF0D?style=flat-square)
[![License](https://img.shields.io/badge/license-GPLv3-lightgrey?style=flat-square)](LICENSE.md)

[Buy](#buy) · [Documentation](https://ecohub.wiki/wiki/ecocrafting) · [Features](#features) · [Build](#build) · [Discord](https://ecohub.wiki/discord) · [Donate](https://ecohub.wiki/donate)

</div>

---

## Features

- **Recipe browser.** Look through recipes by category, or look up any item.
- **Every workstation.** Crafting table, furnaces, campfire, smithing table, stonecutter, brewing stand, grindstone, anvil and villager trades.
- **Quick craft.** Craft from the recipe GUI when you have the materials.
- **Locks and conditions.** Hide recipes until players unlock them, and limit who can craft what.
- **In-game recipe creator.** Make recipes without editing files (paid version).
- **EcoShop integration.** Buy missing materials and craft in one click (paid version).

## Buy

| | |
| --- | --- |
| **EcoCrafting** | [EcoHub](https://ecohub.wiki/resources/ecocrafting), [SpigotMC](https://www.spigotmc.org/resources/137205/), [BuiltByBit](https://builtbybit.com/resources/117020/), [VoxelShop](https://polymart.org/resource/10033) or [McModels](https://mcmodels.net/products/16920/ecocrafting/) |
| **Free version** | [EcoHub](https://ecohub.wiki/resources/ecocrafting-free), [SpigotMC](https://www.spigotmc.org/resources/137218/) or [McModels](https://mcmodels.net/products/16920/ecocrafting/) |
| **Requires** | [eco](https://ecohub.wiki/resources/eco) 2027.01 or newer |
| **Minecraft** | 1.21 or newer |
| **Server** | Paper (recommended), Spigot or Folia |

Put EcoCrafting and eco in `plugins/` and restart.

> [!IMPORTANT]
> **Coming from a version before 2027.01?** Back up your server and database, then update eco and all of your eco plugins
> together. Old and new versions do not work with each other. The [eco README](https://github.com/Auxilor/eco#download) has the
> details.

## Documentation

The [wiki](https://ecohub.wiki/wiki/ecocrafting) covers everything. Good places to start:

- [How to Make a Recipe](ecohub/ecocrafting/how-to-make-a-recipe.md)
- [How to Make a Category](ecohub/ecocrafting/how-to-make-a-category.md)
- [Commands and Permissions](ecohub/ecocrafting/commands-and-permissions.md)
- [Plugin Config](ecohub/ecocrafting/plugin-config.md)

## Build

You need Java 25 or newer to run Gradle.

```bash
git clone https://github.com/Auxilor/EcoCrafting
cd EcoCrafting
./gradlew build
```

Add `-Pfree` to build the free version.

### API

`build.gradle.kts`

```kotlin
repositories {
    maven("https://ecohub.wiki/maven/api/")
}

dependencies {
    compileOnly("wiki.ecohub:EcoCrafting:2027.01")
}
```

Questions are welcome in the [Discord](https://ecohub.wiki/discord).

## License

EcoCrafting is licensed under the [GNU GPLv3](LICENSE.md).

---

<div align="center">

### Our hosting partner

<a href="https://bearded.wtf/eco"><img src="https://ecohub.wiki/api/public/media/beardedhost-wide" alt="BeardedHost"></a>

</div>
