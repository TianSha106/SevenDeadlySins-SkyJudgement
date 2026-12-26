[简体中文](GUIDE.md) | English

# Seven Deadly Sins: Sky Judgement — Gameplay Guide

[Back to README](README_EN.md) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/sevensins-skyjudgement)

## About

A weapon mod themed around the Seven Deadly Sins and built on top of Epic Fight. It adds four indestructible artifacts — the Arrogant Sickle, the Fury Broken Sword, the Lazyness Spear and the Lust Bowl — along with a "Limit Break" system. Each artifact has its own held-item effects, powerful passives and devastating ultimates, made for players who enjoy flashy combat and cutting down hordes.

> This mod is designed to be used together with **Epic Fight** and **Weapons of Miracles**. Combos, stances and animations rely on the Epic Fight system, and the "stamina" mentioned below only matters once you enter combat mode while holding an artifact.

---

## Items

### The four artifacts

| Item | Base damage | Reach | Highlights |
| --- | --- | --- | --- |
| Arrogant Sickle | 12 | ~6 blocks | Indestructible, red-black particle aura; killing a creature permanently marks that creature type, and marked types can be executed in one hit |
| Fury Broken Sword | 14 | ~5 blocks | Indestructible, yellow-green particle aura; kill count shown in the top right, kill count can be spent on bonus damage or the ultimate |
| Lazyness Spear | 15 | ~7 blocks | Indestructible, yellow-black particle aura; the spear can leave your hand and attack on its own, and it lets you fly |
| Lust Bowl | 10 | bow | Pink-white particle aura; arrows leave a pink trail and stun targets, and long charges can destroy terrain |

The names and descriptions of all four artifacts are animated gradient text, and holding one surrounds you with a matching ring of particles.

### Utility items

- **Limit Break Trigger**: right click to open the "Limit Break" screen; it is also the icon of this mod's creative tab.
- **Limit Break Orb**: used only in the outer slots of the Limit Break screen; it is the consumable for Limit Break.

### Status effects

- **Rage**: while active, all damage you deal is tripled (works with any weapon). Fire icon.
- **Stun**: the victim's movement speed is set to zero and it cannot walk, constantly emitting purple particles. Purple icon.

---

## Crafting

The mod currently **adds no crafting recipes**. Every item (Limit Break Trigger, Limit Break Orb and the four artifacts) can only be obtained in **creative mode** from the dedicated "**Seven Deadly Sins · Sky Judgement**" tab. The tab is ordered as: Limit Break Trigger, Limit Break Orb, Arrogant Sickle, Fury Broken Sword, Lazyness Spear, Lust Bowl.

---

## Gameplay

### General rules

- Most ultimates require a **full Epic Fight stamina bar**; pressing the key with less stamina does nothing (your kill count is not wasted).
- Active skills are always triggered with **sneak + right click** while holding the matching artifact.
- During an ultimate cutscene you are usually **invulnerable** and unable to move; everything returns to normal when the cutscene ends.

### Arrogant Sickle

**Basic attacks**: all light-combo hits deal 12 damage, with different sounds and particles for swings, light hits, heavy hits and ground slams.

**Passive · Judgement Mark**:
- Killing a creature with the sickle permanently records that creature type (this survives death and respawn).
- While holding the sickle, recorded types show a glowing red outline.
- Hitting a recorded type no longer deals damage — it **executes** the target instantly (health set to zero).

**Active · Execution Ritual** (full stamina, sneak + right click):
- Your stamina is emptied and you crouch in place to charge; the camera smoothly turns toward the nearest creature. You are invulnerable and cannot move throughout.
- After about 2 seconds, up to 24 nearby creatures within 50 blocks are pulled in front of you and frozen.
- You then blink in front of the targets and slash continuously for about 4 seconds, damaging nearby creatures.
- You return to the casting spot, the sickle floats above the executed creatures, black-red spikes rise from the ground and the whole world is rendered in a red-black two-tone.
- When the spikes burst, every gathered creature is executed, the sickle returns to your inventory and you are released in place.
- The whole cutscene lasts about 12 seconds.

### Fury Broken Sword

**Basic attacks**: 14 base damage.

**Kill count**: killing a **hostile mob** with the sword adds 1 kill; while holding the sword the current kill count is shown in the top right.

**Sneak + right click** (effect depends on kill count):
- Kill count **≥ 10 with full stamina**: triggers the ultimate "**Flame of Fury**".
  - Your stamina and kill count are emptied and you become invulnerable; all creatures within 100 blocks are pulled in front of you and frozen.
  - The sword is thrown and embedded at the target; after about 2.5 seconds flames erupt from the ground, and about 1 second later it explodes.
  - Every gathered creature is executed, a TNT-level explosion (power about 10) occurs at the target, and the screen flashes black for half a second.
  - About 4 seconds later the sword returns to your inventory and invulnerability ends.
- Kill count **≥ 3 but below 10** (or 10 kills with incomplete stamina): all kills are consumed and you gain the "**Rage**" effect.
  - Duration = kill count × 4 seconds.
  - All damage you deal during this time is tripled.
- Fewer than 3 kills: nothing happens.

### Lazyness Spear

**Basic attacks**: 15 base damage — the highest base damage in the mod.

**Summon / recall** (sneak + right click):
- First use: the spear leaves your hand and floats behind you, tip pointing up, and you **gain flight**.
- Use it again (whether the spear is hovering or in flight): it is recalled to your hand immediately and flight returns to normal.

**Throw attack** (tap left click while the spear is hovering):
- The spear flies about 48 blocks along your line of sight, deals 5 damage on hit, then returns behind you.
- The first creature hit on the way is "locked on": after returning, the spear automatically flies out at it again, repeating until the target dies.
- To cancel the lock, **tap left click once more**; the spear returns behind you and keeps hovering.

**Active · Overlimit** (spear hovering, right click **without sneaking**, full stamina):
- Hold right click to aim: a yellow crosshair and the "Overlimit · Aiming" hint appear in the center of the screen.
- Release right click to start charging: the spear scales up to 3× and glows yellow, then launches along the aimed direction after about 1 second.
- During flight it **destroys blocks along the path** (indestructible blocks such as bedrock are unaffected) and executes creatures in its way.
- The outward trip lasts up to about 5 seconds, or ends automatically at the bedrock layer or after 256 blocks; the return trip also executes creatures along the way.
- Afterwards the spear returns behind you at normal held size.
- Note: there is **no blocking** while in flight mode.

### Lust Bowl

**Normal shots**: similar to the vanilla bow and requires arrows (creative mode or Infinity skips this). 10 base damage.
- Arrows leave a pink trail.
- On hitting a creature, the target is **stunned for 2 seconds** (cannot move, emits purple particles).

**Charged shots**:
- After 3 seconds of charging, "Energy Charge: Xs" is displayed above the hotbar; charging has **no cap**, so you can keep drawing.
- A charged arrow released on let-go:
  - has a larger trail and **pierces** multiple creatures along its path;
  - destroys blocks centered on its trajectory with **radius = charge seconds** (destructible terrain gets carved out — avoid firing near your own base);
  - executes creatures within the trajectory;
  - on landing, stuns creatures within 10 blocks outside the destroyed area for **charge seconds × 5 seconds**.

### Limit Break system

1. Right click while holding the **Limit Break Trigger** to open the 3×3 Limit Break screen.
2. The **center slot** accepts only one of the four artifacts; the **8 outer slots** accept only Limit Break Orbs.
3. Click the "**Limit Break**" button at the bottom to confirm.
   - If the outer slots hold **8 or more orbs in total**: 8 orbs are consumed and the **artifact is kept**.
   - If there are fewer than 8 orbs: the **artifact in the center is consumed instead** (the weapon is destroyed — be careful).
4. When you close the screen, any remaining items are returned to your inventory; if the inventory is full they drop at your feet.
5. If the center slot holds the **Arrogant Sickle**, a dedicated cutscene plays on Limit Break.

**Arrogant Sickle Limit Break cutscene** (about 15 seconds):
- The sky turns red and you slowly rise to about 16 blocks up while the camera orbits around you.
- A giant Arrogant Sickle appears behind you and a red beam expands outward, reaching the outermost creatures exactly at the 10-second mark.
- The blade then turns toward the ground and cleaves down, executing every creature caught by the beam (the strongest clear in the whole mod).
- Finally you slowly descend and the cutscene ends. You are invulnerable, weightless and unable to move during it.

---

## Notes and warnings

- **Obtaining items**: creative mode only, from the "Seven Deadly Sins · Sky Judgement" tab; there is no survival path.
- **Terrain damage**: long-charged Lust Bowl shots and the Lazyness Spear's "Overlimit" destroy blocks, sometimes over a huge area. Avoid using them near bases, villages or important builds; extremely long bow charges can cause lag in dense areas.
- **Friendly fire and clearing**: the ultimates affect **all non-player creatures** in range (including neutral or passive mobs pulled in). Make sure no villagers, pets or mounts you want to keep are nearby.
- **Stamina gate**: Execution Ritual, Flame of Fury and Overlimit all require full Epic Fight stamina; with less stamina they fail outright. Limit Break itself has no stamina requirement.
- **Weapon safety**: all four artifacts are indestructible, but a Limit Break with fewer than 8 orbs consumes the artifact in the center — count your orbs first.
- **Flight warning**: the Lazyness Spear only grants flight while the spear is out of your hand; recalling it removes flight instantly, so be careful when recalling mid-air.
- **Testing advice**: some cutscenes and ultimates are extremely powerful. Try them in creative mode or a dedicated test world first, and only use them in a real save once you know the triggers and ranges.

---

[Chinese version](GUIDE.md) · [Back to README](README_EN.md) · [CurseForge](https://www.curseforge.com/minecraft/mc-mods/sevensins-skyjudgement)
