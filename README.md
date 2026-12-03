# Scrapyard Shift

> A fast-paced 2D top-down industrial waste-processing, facility-management, and RA 9003 segregation game built with **Object-Oriented Java** and **LibGDX (LWJGL3)**.

Developed by **benndevs** (Paul Benedict C. Divinagracia) for **CIS 2103 – Object Oriented Programming**, University of San Carlos.

---

## Table of Contents
1. [Overview & Theme](#overview--theme)
2. [Key Features](#key-features)
3. [Controls](#controls)
4. [How to Play](#how-to-play)
5. [Waste Segregation & 4x Processing Guide](#waste-segregation--4x-processing-guide)
6. [Processing Machines & Repair Minigames](#processing-machines--repair-minigames)
7. [20-Facility Progression & 5-Minute Speed Stages](#20-facility-progression--5-minute-speed-stages)
8. [Upgrade Shop & Tiered CleanerBot AI](#upgrade-shop--tiered-cleanerbot-ai)
9. [Custom Audio Modding (`.ogg` Overrides)](#custom-audio-modding-ogg-overrides)
10. [Object-Oriented Architecture](#object-oriented-architecture)
11. [Getting Started & Running](#getting-started--running)

---

## Overview & Theme

In **Scrapyard Shift**, you play as a customizable Materials Recovery Facility (MRF) floor operator managing 20 increasingly intense recycling plants. Raw municipal, electronic, and hazardous waste drops from overhead intake pipes onto four-way conveyor belts moving toward an active incinerator.

Inspired by **Republic Act 9003** (the Ecological Solid Waste Management Act of 2000), the game turns real-world contamination and preprocessing rules into core Object-Oriented mechanics: every waste item is a stateful object whose valid destination bin, score yield, and forklift haul value change dynamically when processed on the factory floor.

---

## Key Features

- **20 Progressive Recycling Facilities:** Unique floor, belt, and bay layouts spanning a **2,850px scrolling bird's-eye World Map** with unlockable road animations.
- **5-Minute Escalating Shifts:** Every facility runs on a 5:00 countdown timer divided into 4 speed stages that accelerate both conveyor belts and background music pitch.
- **360° Mobility & Power-Throw Physics:** Walk, pneumatic-dash, and charge-throw items into processing machines using either **Mouse Cursor Aiming** or **Keyboard WASD Aiming**.
- **3 Processing Machines + Repair Minigames:** Wash, dismantle, or neutralize waste—and repair broken machines via unique interactive minigames.
- **Autonomous Sleeping Forklift Driver:** Wake the napping NPC driver once a bin is full; the forklift uses Grid-BFS pathfinding to haul full bins off-screen, return empty bins, and park.
- **Tiered CleanerBot AI:** Unlockable autonomous robot helper with obstacle-avoiding BFS navigation, a balanced `0.5s` grab/place cooldown, and tiered ability unlocks across Levels 1–10.
- **Smart 4x Processed Haul Economy:** Dirty or raw items personally processed by you or the CleanerBot yield **4x haul units** and **4x credits**, while misrouted items occupy bin space but yield **0 haul**.
- **5 Local Save Slots & Operator Customization:** Persistent `.properties` save profiles storing unlocked facilities, balance, upgrades, and custom Hardhat, Hazmat Suit, Skin, and Visor cosmetics.
- **Procedural Assets + Drop-In `.ogg` Audio:** All sprites and audio are procedurally generated out of the box, with automatic drop-in override support for custom `.ogg`, `.wav`, or `.mp3` files.

---

## Controls

| Action | Keys / Input |
| :--- | :--- |
| **Move** | `W` `A` `S` `D` or `Arrow Keys` |
| **Pneumatic Dash** | `Shift` |
| **Grab / Place / Interact** | `Space`, `E`, or `Left-Click` |
| **Power-Throw (into Machines)** | Hold & release `Space`, `E`, or `Left-Click` |
| **Wake Forklift Driver** | `Space` / `E` / `Left-Click` near the parked forklift (when a bin is full) |
| **Pause Shift** | `ESC` (freezes 3-2-1-GO countdown and 5:00 timer) |
| **Restart Current Facility** | `R` |
| **Open Upgrade Shop** | `B` |
| **Open Customize Screen** | `C` |
| **Open Save Slots** | `L` |
| **Open Options** | `O` (toggle Mouse/Keyboard aiming, adjust BGM/SFX volume) |
| **Borderless Fullscreen** | `F11` (works from any screen) |

---

## How to Play

1. **Deploy from the World Map:** Select any unlocked facility node on the scrolling World Map and confirm deployment.
2. **Grab Waste Before It Burns:** Pull items off the conveyor belt before they reach the incinerator (missed items deduct Facility Compliance).
3. **Preprocess Contaminated/Raw Items:** Hand-load or charge-throw dirty, intact, or leaking items into the matching floor machine.
4. **Sort into the 4 Terminal Bays:** Walk up to the correct color-coded bin and drop the item in. *(Note: Items cannot be thrown directly into bins—you must walk up to deliver them.)*
5. **Haul Full Bins:** Once any bin reaches full capacity, wake up the sleeping forklift driver to haul it off-screen toward your shift quota.
6. **Beat the 5:00 Clock:** Reach the facility's haul quota before the timer expires or Facility Compliance hits `0%` to bank your escrowed shift credits and unlock the next facility.

---

## Waste Segregation & 4x Processing Guide

### The Four Terminal Bays

| Terminal Bay | Color | Accepted Materials & States |
| :--- | :--- | :--- |
| **Biodegradable** *(Compost Vat)* | Green | Banana Peel, Spoiled Mango |
| **Recyclable** *(Hydraulic Baler)* | Blue | Soda Can, Clean Plastic Bottle, Clean Cardboard Box, Dismantled Phone Frame |
| **Residual** *(Landfill Chute)* | Gray | Chip Wrapper (Sachet), Dirty Plastic Bottle *(unwashed)*, Greasy Pizza Box *(unwashed)* |
| **Hazardous** *(Containment Vault)* | Red | Intact Broken Phone *(undismantled)*, Live/Sealed Lithium Battery, Used Syringe, Leaking/Sealed Chemical Jug |

### Haul & Scoring Rules
- **Smart 4x Processed Yield:** Dirty or raw items personally processed in a machine by you or the CleanerBot (`isPersonallyProcessed() == true`) count as **4 haul units** (and 4x haul credits) when transported. Pre-cleaned items spawned directly onto the belt count as **1 haul unit**.
- **Wrong-Bin Capacity Rule:** Dropping an item into the wrong bin still consumes **1 physical capacity slot** (`fillLevel++`) and penalizes Facility Compliance, but yields **0 haul units** when the forklift transports the bin.

---

## Processing Machines & Repair Minigames

Loading an incompatible item into a machine plays a red warning cycle, ejects the item, and damages the machine's HP. Damaged machines run slower (down to 25% speed). At `0% HP`, the machine enters a `BROKEN!` state until you interact empty-handed and clear its repair minigame (also playable mid-process for an overdrive boost):

| Machine | Processes | Repair Minigame |
| :--- | :--- | :--- |
| **Industrial Washer** | Dirty Plastic Bottle → Clean Bottle<br>Greasy Pizza Box → Clean Box | **Seal Leaking Valves:** Click all 4 randomized pressure valve nodes to reseal the drum. |
| **E-Waste Dismantler** | Intact Broken Phone → Dismantled Phone Frame | **Calibrate Laser Saw:** Time 3 precision clicks while the oscillating marker passes through the green center zone. |
| **Hazard Neutralizer** | Live Lithium Battery → Sealed Battery<br>Leaking Chemical Jug → Sealed Jug | **Vent Overheated Coils:** Actively cool 3 rising plasma heat rods below 25% simultaneously. |

---

## 20-Facility Progression & 5-Minute Speed Stages

Every shift lasts **5:00** (18,000 ticks at 60 FPS) and escalates through 4 automatic speed stages:

| Stage | Time Remaining | Belt Speed | BGM Pitch |
| :--- | :--- | :--- | :--- |
| **Stage 1** | `5:00 – 3:45` | `1.00x` | `1.00x` |
| **Stage 2** | `3:45 – 2:30` | `1.30x` | `1.08x` |
| **Stage 3** | `2:30 – 1:15` | `1.65x` | `1.16x` |
| **Stage 4** | `1:15 – 0:00` | `2.10x` | `1.25x` |

### All 20 Facilities & Haul Quotas
Quotas scale exponentially via `round(16 × 1.16^(level - 1))` (rounded to even integers):

| # | Facility | Quota | # | Facility | Quota |
| :-: | :--- | :-: | :-: | :--- | :-: |
| 1 | Community MRF | 16 | 11 | Heavy Smelting Foundry | 72 |
| 2 | Industrial Factory Hub | 20 | 12 | Hydro Reclamation Basin | 82 |
| 3 | Storm Surge MRF | 22 | 13 | Offshore Reef Terminal | 96 |
| 4 | Harbor Pier Terminal | 26 | 14 | Lighthouse Point MRF | 110 |
| 5 | Hazmat Reactor Core | 30 | 15 | Thermal Power Plant | 128 |
| 6 | Eco-Sorting Station | 34 | 16 | Automated Steelworks | 148 |
| 7 | Coastal Logistics Depot | 40 | 17 | Timber & Scrap Mill | 172 |
| 8 | Tech Park E-Waste Hub | 46 | 18 | Copper Ore Refinery | 200 |
| 9 | Central Sorting Yard | 54 | 19 | Highland Bio-Dome | 232 |
| 10 | Drydock Shipyard MRF | 62 | 20 | Mega-Nexus Core | 268 |

---

## Upgrade Shop & Tiered CleanerBot AI

Shift credits are held in escrow (`pendingCredits`) and banked upon clearing a facility. Upgrades cap at **Lv.10** and activate on the next shift:

| Upgrade | Cost Scaling | Effect |
| :--- | :--- | :--- |
| **Pneumatic Speed Boots** | Starts at `$450` (`×1.55/lv`) | `+12%` operator walk and dash speed per level. |
| **Turbo Station Overclock** | Starts at `$550` (`×1.58/lv`) | `+8%` machine processing speed per level (max `+80%` at Lv.10). |
| **Expanded Bin Hoppers** | Starts at `$650` (`×1.62/lv`) | `+2` bin capacity across all four terminal bays per level. |
| **Assistant CleanerBot** | `$10,000` unlock (`+$8,000/lv`) | Autonomous BFS robot starting slow (`0.73 px/tick`) with a `0.5s` grab/place cooldown (navigation never pauses). |

### CleanerBot Tiered Unlocks
- **Lv.1 – Lv.3:** Grabs and sorts ready-to-sort trash items only.
- **Lv.4 – Lv.6:** Unlocks operating processing machines (loads raw/dirty items and retrieves finished 4x items).
- **Lv.7 – Lv.10:** Unlocks waking up the sleeping forklift driver when bins are full.

---

## Custom Audio Modding (`.ogg` Overrides)

`GdxAssets` automatically checks `src/assets/audio/` on startup. Drop in any of the **24 supported filenames** below (`.ogg` recommended for seamless loops; `.wav` and `.mp3` are also supported) to override the built-in procedural synth:

| Category | Filename | Trigger / Usage |
| :--- | :--- | :--- |
| **Music** | `bgm_menu.ogg` | Main Menu & World Map (loops) |
| **Music** | `bgm_customize.ogg` | Customize Operator screen (loops) |
| **Music** | `bgm_stage_1.ogg` – `bgm_stage_4.ogg` | Cycled across Facilities 1–20 (loops + pitch-shifts with timer) |
| **Core SFX** | `sfx_grab.ogg` | Picking up items, World Map movement, minigame hits |
| **Core SFX** | `sfx_throw.ogg` | Throwing trash items |
| **Core SFX** | `sfx_click.ogg` | UI/HUD button clicks & 3-2-1 countdown ticks |
| **Core SFX** | `sfx_success.ogg` | Shop purchases, saving/loading, minigame clears |
| **Core SFX** | `sfx_error.ogg` | Locked nodes, failed purchases, minigame misses |
| **Core SFX** | `sfx_door_slam.ogg` | Metal blast door screen transitions |
| **Core SFX** | `sfx_victory.ogg` | Facility cleared celebration |
| **Core SFX** | `sfx_gameover.ogg` | Game Over debrief screen |
| **Machine Loops** | `sfx_washer.ogg`, `sfx_dismantler.ogg`, `sfx_neutralizer.ogg` | Looping audio while each machine is actively processing |
| **Machine Events** | `sfx_machine_done.ogg` | Correct item finished processing |
| **Machine Events** | `sfx_machine_wrong.ogg` | Wrong item damaged the machine |
| **Machine Events** | `sfx_machine_break.ogg` | Machine reached `0% HP` and broke |
| **Facility Events** | `sfx_forklift_start.ogg` | Sleeping forklift driver woken up for a full bin |
| **Facility Events** | `sfx_incinerator_burn.ogg` | Missed item burned in the incinerator |
| **Sorting Events** | `sfx_bin_correct.ogg` | Item sorted into the correct terminal bay |
| **Sorting Events** | `sfx_bin_wrong.ogg` | Item dropped into the wrong terminal bay |

---

## Object-Oriented Architecture

The project strictly separates simulation logic from rendering so the `model` and `game` packages contain **zero LibGDX imports**:

```text
src/
├── model/
│   ├── contract/    # Movable, Renderable, Processable interfaces
│   ├── item/        # WasteItem (abstract), WasteFactory, BinType, 10 concrete waste subclasses
│   ├── station/     # StorageBay, WorkStation, StationType
│   ├── meter/       # Meter (abstract), ComplianceMeter, StreakMeter
│   ├── player/      # Player, OperatorCosmetics, Direction
│   ├── level/       # FacilityLevel (abstract), BarangayLevel..ReactorLevel, DynamicFacilityLevel
│   ├── bot/         # CleanerBot (Grid-BFS AI + CollisionSensor callback)
│   ├── shop/        # UpgradeShop
│   ├── save/        # SaveManager (5 local .properties slots)
│   └── exception/   # BinFullException (checked exception)
├── game/
│   └── GameController.java   # Central simulation loop, physics, forklift state machine
└── ui/
    ├── gdx/         # GdxLauncher, ScrapyardGdxGame, GdxAssets, PixelArtGenerator
    ├── fx/          # FloatingText
    └── screen/      # Legacy Java Swing / Java 2D prototype (FactoryPanel, ScrapyardApp)
```

### OOP Pillars & Design Patterns
- **Encapsulation:** Strictly `private` fields across all domain classes (`ComplianceMeter` clamping, `Player` escrowed credits, `StorageBay` capacity/haul accounting).
- **Inheritance:** `WasteItem` (10 concrete subclasses), `Meter` (`ComplianceMeter`, `StreakMeter`), and `FacilityLevel` (6 concrete subclasses).
- **Polymorphism:** Zero `instanceof` chains in `GameController` or `CleanerBot`; all waste routing, station reactions, and level spawns dispatch polymorphically.
- **Abstraction:** 3 domain interfaces, 3 abstract base classes, and a custom checked `BinFullException`.
- **Design Patterns:** **Factory** (`WasteFactory`), **Template Method** (`FacilityLevel`), **State Machine** (`ScreenState` & `ForkliftState`), and **Functional Callback / Strategy** (`CleanerBot.CollisionSensor`).

---

## Getting Started & Running

### Prerequisites
- **Java JDK 17+**
- **LibGDX 1.12.1** (`gdx`, `gdx-backend-lwjgl3`, LWJGL 3.3.3 desktop natives) configured in your IDE or build tool.

### Run the Game
1. Clone the repository and open it in **IntelliJ IDEA** (or your preferred Java IDE).
2. Ensure the LibGDX desktop dependencies are attached to the project classpath.
3. Run **`ui.gdx.GdxLauncher`** (`GdxLauncher.main()`).
   - On first launch, `PixelArtGenerator` automatically generates all sprite sheets into `src/assets/` and `GdxAssets` creates `src/assets/audio/`.

---

## Credits

- **Developer:** Paul Benedict C. Divinagracia (**benndevs**)
- **Course:** CIS 2103 – Object Oriented Programming, University of San Carlos