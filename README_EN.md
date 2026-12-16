# 🍑 Good Peach

**A tiny pink peach with a talent for magic—and a slightly questionable sense of humor.**

![Minecraft Java 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-5da130)
![NeoForge 21.1.x](https://img.shields.io/badge/NeoForge-21.1.x-e36b2c)
![Java 21](https://img.shields.io/badge/Java-21-2b6cb0)
![Version 1.0.0](https://img.shields.io/badge/version-1.0.0-ff69b4)

[简体中文](README.md) | **English**

<p align="center">
  <img src="docs/images/wizard-peach-preview.png" width="420" alt="A pink peach wearing a pointed wizard hat">
</p>

Good Peach is a lightweight content mod for **Minecraft Java Edition 1.21.1 / NeoForge**. You'll meet a round little pink fellow in a pointed wizard hat: it dances among cherry groves, does some very un-peach-like things, and will turn you into its devoted admirer at the slightest provocation.

It isn't here to overhaul the game. It just wants to drop a meowing wizard peach, a slightly mean wand, and a hidden island in the warm ocean into your world—then watch things get a little strange.

## Contents

- [What you'll find](#what-youll-find)
- [Installation](#installation)
- [FAQ](#faq)
- [License](#license)
- [Credits](#credits)

## What you'll find

### 🍑 Wizard Peach

Wizard Peaches are the stars of the mod—and, in the cutest possible way, its most dangerous creatures. They spawn naturally in cherry groves and on the Peach Colony, dance in circles with their friends, and randomly cast Bewitchment on nearby creatures, including you. While bewitched, your movement keys reverse, your view gets pulled around, and your hotbar decides to rearrange itself.

Don't panic. That isn't a bug. It's how they say hello.

Hold bone meal and they'll come over out of curiosity. Using bone meal on a wild peach has a **15%** chance to make it your companion; once tamed, it follows you. Right-click makes it sit or stand, while sneak-right-click earns you a few satisfied purrs and a heart. Tamed peaches take your side and deal with creatures that mean you harm.

If you'd rather not be driven backwards by a wild peach, put on a [Pea-inted Hat](#-pea-inted-hat)—it will soak up the Bewitchment for you.

<p align="center">
  <img src="docs/images/wizard-peach-in-game.png" width="760" alt="A Wizard Peach in a cherry grove">
</p>
<p align="center"><sub>A wizard peach idling in a cherry grove. It looks harmless—usually.</sub></p>

### 🪄 Peach Staff

The Peach Staff is a wand with opinions. Hold right-click on a creature within 6 blocks: about a second to raise the staff, two more seconds to pull the target into Bewilderment, and after roughly three seconds the Bewitchment takes hold. If the target leaves 10 blocks, breaks line of sight, or you let go early, the cast is cancelled.

Once it lands, the target temporarily forgets what it was supposed to be doing—what exactly it does next is yours to discover. Each successful cast costs 1 durability, out of 250.

Bosses and your peach friends are immune.

Occasionally, a monster won't just be bewitched—it will become utterly obsessed, lasting longer and becoming much harder to deal with.

### 🦴 Bone Whistle

Use a bone on obsidian to carve a Bone Whistle (use it directly on the block; it has no crafting-table recipe). When you blow it, Wizard Peaches within 15 blocks come running, form a triangle, square, or circle, and cast together.

At least 3 are needed for a chorus. Eight and twenty-five are the two big breakpoints: Bewitchment lasts 13.14 seconds, then 30, then 120; at twenty-five, its range also grows to 30 blocks.

After a successful cast, every participating peach needs a 5-minute rest, so don't expect an encore right away. The whistle itself has a 5-second cooldown.

Tamed peaches come to help too (unless they're sitting). If a tamed, cast-ready peach is present, the chorus will also look after whoever has been giving you a hard time.

### 🎩 Pea-inted Hat

The Pea-inted Hat (yes, it's a pea + pointed pun) protects you—and makes a surprisingly good bomb.

While worn, any Bewitchment aimed at you is absorbed into the hat instead. It has 2 armor points and 165 durability, and can be enchanted like a helmet. When you cast while wearing it, the Bewitchment lasts 15 seconds longer.

The time stored in the hat doesn't disappear:

- **Set it off**: drop a charged hat on the ground (Q by default). It bursts on landing and splits the stored time among every bewitchable creature within 5 blocks.
- **Pass it on**: hit a creature while wearing a charged hat, and the hat hands the stored time to the victim.
- **Change hands**: pick up a charged hat, and the stored time transfers to whoever picked it up. A wearer also adds 15 extra seconds when casting.

There is a 30% chance for each chest in a Peach Colony camp to contain one. It has no crafting recipe.

### 🌸 Peach Colony

The Peach Colony is a rare island hidden in warm oceans. Neighboring islands are at least about 690 blocks apart at their centers, so don't expect one in your backyard—bring a boat.

The island has cherry trees, a small lake, coral, and scattered ore veins; its plants and animals are a little different from the mainland—we'll leave those for you to discover. A camp sits on the main island, and an abandoned camp is tucked deeper into the cherry trees.

Camp chests contain Wizard Peaches, diamonds, bone meal, coal, string, and obsidian, with a 30% chance of a Pea-inted Hat. The abandoned camp offers cherry saplings, bone meal, charcoal, string, and crying obsidian.

With cheats or operator permissions, use these commands to head straight there:

```mcfunction
/locate biome goodpeach:peach_colony
/locate structure goodpeach:camp
/locate structure goodpeach:old_camp
```

> The Peach Colony only generates in chunks that haven't been explored yet. Older worlds need to find one in fresh warm ocean, or just start a new world.

### 🍽️ Other little things

- **Wizard Peach Spawn Egg**: get a Wizard Peach directly.
- **Wizard Peach (item)**: eating one gives you 5 seconds of Bewitchment—yes, you'll reverse too. It can also be crafted into a Peach Staff or pink dye, and composted.
- **Bone Whistle**: besides crafting, it can turn up in unexpected corners of the world.

### 🏆 Advancements

The advancement tab keeps track of your mischief; some secrets are left for you to discover.

| Advancement | How to unlock |
| --- | --- |
| Wizard Peach | Unlock any other Good Peach advancement |
| Caution: Reversing | Get bewitched for the first time |
| Traitor | Bewitch a monster with the Peach Staff |
| Chill Out! | Calm down a creature that's on the warpath with the Peach Staff |
| If the Hat Fits | Put on a Pea-inted Hat |
| You're Mine! | Tame a Wizard Peach with bone meal |
| Peach Parade | Cast a successful chorus with the Bone Whistle that bewitches at least one creature |
| Utopia | Discover the Peach Colony |

## Installation

### What you'll need

| | |
| --- | --- |
| Game | Minecraft Java Edition 1.21.1 |
| Loader | NeoForge 21.1.x (developed against 21.1.227) |
| Java | 21 |
| Other dependencies | None |
| Where to install | Both client and server |

### Building from source

This repository contains source code and docs only. It **does not ship a prebuilt JAR and does not publish Releases**. Build it yourself:

1. Install **JDK 21** and **NeoForge 21.1.x**; make sure `java -version` reports 21.
2. Clone the repository and build:

   ```bash
   git clone https://github.com/Plantegg233/GoodPeach.git
   cd GoodPeach
   ```

   On Windows:

   ```bat
   gradlew.bat build
   ```

   On macOS / Linux:

   ```bash
   ./gradlew build
   ```

3. Put `build/libs/goodpeach-1.0.0.jar` into the `mods/` folder of your game directory, then launch the NeoForge 1.21.1 profile.
4. For a server, do the same: install NeoForge 21.1.x, put the same JAR in the server's `mods/` folder, and install it on every client as well.

> The first build downloads NeoForge and Minecraft dependencies and may take a few minutes.

Looking for a file you can drag straight into `mods/`? Sorry—this repository is source only. Build it once, and you'll have everything.

## FAQ

**Why can't I find the Peach Colony in my old world?**

New biomes only generate in chunks that haven't been explored yet. Head to a warm ocean you've never visited, or start a new world.

**My movement keys are reversed and my hotbar is rearranging itself.**

You're bewitched. It wears off on its own; put on a Pea-inted Hat before the next cast, and the hat will absorb it.

**The Bone Whistle did nothing.**

Check three things: at least 3 peaches nearby that aren't cooling down, none of them told to sit, and close enough. Each participant in a successful cast also needs a 5-minute rest.

**Why is the advancement list empty?**

Good Peach advancements unlock through normal play; hidden ones don't reveal their conditions ahead of time. If the whole tab is empty, check that the mod and NeoForge versions match, and that you're in a new world or one loaded with the mod.

**Can I use it on a server?**

Yes. Both client and server need the same JAR; there are no extra dependencies. The project has no permissions or land-claim system of its own.

## License

This project is licensed under **All Rights Reserved**; please do not redistribute it or use it commercially without the author's permission. It is based on the NeoForge MDK template, parts of which are MIT-licensed; see [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt).

## Credits

- Author: **Plantegg**
- Template: [NeoForged MDK](https://github.com/NeoForged/MDK)
- Special thanks to every player who lets a peach drive them backwards and comes back with a screenshot.

If you run into a bug or have a fun idea, feel free to open an issue for the author.
