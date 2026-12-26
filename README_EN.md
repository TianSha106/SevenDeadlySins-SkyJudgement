[简体中文](README.md) | English

# Seven Deadly Sins: Sky Judgement

[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green.svg)](https://www.minecraft.net/)
[![Forge](https://img.shields.io/badge/Forge-47.4.10%2B-orange.svg)](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html)
[![CurseForge](https://img.shields.io/badge/CurseForge-Download-F16436.svg)](https://www.curseforge.com/minecraft/mc-mods/sevensins-skyjudgement)

<img src="src/main/resources/logo.png" width="150" align="right" alt="logo" />

A weapon mod themed around the Seven Deadly Sins and built on top of Epic Fight. It adds four indestructible artifacts — the **Arrogant Sickle**, the **Fury Broken Sword**, the **Lazyness Spear** and the **Lust Bowl** — along with a "Limit Break" system. Each artifact comes with its own held-item effects, powerful passives and screen-clearing ultimates, made for players who enjoy flashy combat and mowing down hordes.

> This mod is designed to be used together with **Epic Fight** and **Weapons of Miracles**. Combos, stances and animations rely on the Epic Fight system, and the "stamina" mentioned in the guide only matters once you enter combat mode while holding an artifact.

## Download

- **CurseForge**: https://www.curseforge.com/minecraft/mc-mods/sevensins-skyjudgement
- **Source code**: this repository

## Requirements

| Component | Version |
| --- | --- |
| Minecraft | 1.20.1 |
| Forge | 47.4.10 or newer |
| Epic Fight | Required |
| Weapons of Miracles | Required |

## Artifacts

| Item | Base damage | Reach | Highlights |
| --- | --- | --- | --- |
| Arrogant Sickle | 12 | ~6 blocks | Indestructible, red-black particle aura; creatures of a type you have killed become permanently marked and can be executed in one hit |
| Fury Broken Sword | 14 | ~5 blocks | Indestructible, yellow-green particle aura; kill count shown in the top right, kill count can be spent for bonus damage or the ultimate |
| Lazyness Spear | 15 | ~7 blocks | Indestructible, yellow-black particle aura; the spear can float beside you and attack automatically, and it lets you fly |
| Lust Bowl | 10 | bow | Pink-white particle aura; arrows leave a pink trail and stun targets, and long charges can destroy terrain |

All four artifacts have animated gradient names and tooltips, and while held they surround you with a matching ring of particles.

## Quick Start

- Every item is currently available **only in creative mode**, from the dedicated "**Seven Deadly Sins · Sky Judgement**" tab. The mod **adds no crafting recipes**.
- Active skills are triggered with **sneak + right click** while holding the matching artifact.
- Most ultimates require a **full Epic Fight stamina bar**; pressing the key with less stamina does nothing.
- Right click with the **Limit Break Trigger** to open the 3×3 Limit Break screen and use Limit Break Orbs to upgrade or sacrifice an artifact.

For full mechanics, every artifact's moveset, the Limit Break flow and safety notes, see the **[Gameplay Guide](GUIDE_EN.md)**.

## Building from Source

```bash
./gradlew build
```

The output jar is placed in `build/libs/`. JDK 17 is required for development.

## License

This project is released under the [MIT License](LICENSE).

## Credits

- [Epic Fight](https://www.curseforge.com/minecraft/mc-mods/epic-fight-mod) — combat animations and stamina system
- [Weapons of Miracles](https://www.curseforge.com/minecraft/mc-mods/weapons-of-miracles) — weapon capability support
- [NeoForged MDK](https://github.com/NeoForged/MDK) — project template

---

[Chinese version](README.md) · [Gameplay Guide](GUIDE_EN.md)
