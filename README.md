简体中文 | [English](README_EN.md)

# 七宗罪·天刑（Seven Deadly Sins: Sky Judgement）

[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green.svg)](https://www.minecraft.net/)
[![Forge](https://img.shields.io/badge/Forge-47.4.10%2B-orange.svg)](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html)
[![CurseForge](https://img.shields.io/badge/CurseForge-Download-F16436.svg)](https://www.curseforge.com/minecraft/mc-mods/sevensins-skyjudgement)

<img src="src/main/resources/logo.png" width="150" align="right" alt="logo" />

这是一个以「七宗罪」为主题、围绕史诗战斗（Epic Fight）打造的武器模组。它加入了四件永不损坏的神器——**傲慢之镰**、**暴怒断剑**、**懒惰之枪**、**色欲之弓**——以及一套「破限」系统。每件神器都有独特的手持特效、强力被动和毁天灭地的大招，适合喜欢华丽战斗与割草爽感的玩家。

> 本模组需要配合 **史诗战斗（Epic Fight）** 与 **Weapons of Miracles** 一起使用。武器的连招、站姿与动画都依赖史诗战斗系统；手持神器进入战斗模式后，指南里提到的「体力」才有意义。

## 下载

- **CurseForge**：https://www.curseforge.com/minecraft/mc-mods/sevensins-skyjudgement
- **源码**：本仓库

## 环境要求

| 项目 | 版本 |
| --- | --- |
| Minecraft | 1.20.1 |
| Forge | 47.4.10 及以上 |
| Epic Fight（史诗战斗） | 必需 |
| Weapons of Miracles | 必需 |

## 神器一览

| 物品 | 基础伤害 | 攻击距离 | 特点 |
| --- | --- | --- | --- |
| 傲慢之镰 | 12 | 约 6 格 | 永不损坏，红黑环绕粉尘，击杀某类生物后该类生物会被常驻标记并可一击处决 |
| 暴怒断剑 | 14 | 约 5 格 | 永不损坏，黄绿环绕粉尘，右上角显示杀敌数，可用杀敌数换取增伤或释放大招 |
| 懒惰之枪 | 15 | 约 7 格 | 永不损坏，黄黑环绕粉尘，可让长枪离手悬浮、自动往返攻击，并能带玩家飞行 |
| 色欲之弓 | 10 | 弓类 | 粉白环绕粉尘，射出的箭带粉色拖尾并让目标眩晕，长时间蓄力后可破坏地形 |

四件神器的名字和描述都是会流动的渐变彩字，手里拿着时会看到对应颜色的粒子在身边环绕。

## 快速上手

- 所有物品目前只能在**创造模式**的专属物品栏「**七宗罪·天刑**」中取得，本模组**没有提供任何合成配方**。
- 主动技能统一使用「**蹲下 + 右键**」触发，请在手持对应神器时操作。
- 大部分大招要求史诗战斗的**体力条全满**，体力不满时按键不会有反应。
- 手持**破限器**右键可打开 3×3 的「破限」界面，用破限宝珠强化或献祭神器。

完整的机制说明、每件神器的详细招式、破限流程与注意事项，请阅读 **[游玩指南](GUIDE.md)**。

## 从源码构建

```bash
./gradlew build
```

构建产物位于 `build/libs/`。开发环境需要 JDK 17。

## 协议

本项目使用 [MIT License](LICENSE) 开源。

## 致谢

- [Epic Fight](https://www.curseforge.com/minecraft/mc-mods/epic-fight-mod) —— 战斗动作与体力系统
- [Weapons of Miracles](https://www.curseforge.com/minecraft/mc-mods/weapons-of-miracles) —— 武器能力支持
- [NeoForged MDK](https://github.com/NeoForged/MDK) —— 项目模板

---

[English version](README_EN.md) · [游玩指南](GUIDE.md)
