# Scrapyard Shift

> A 2D top-down industrial waste-sorting and facility-management arcade game built in Object-Oriented Java with **LibGDX (LWJGL3)**.

**Build:** `v1.1.0` | **Author:** Paul Benedict C. Divinagracia (`benndevs`)  
**Course:** CIS 2103 - Object-Oriented Programming | University of San Carlos (DCISM)

---

## Download & Play (Windows)

No Java installation is required for the standalone Windows release.

1. Download `ScrapyardShift-v1.1.0-Win64.zip` from the **Releases** section on the right sidebar.
2. **Extract the entire `.zip` folder** before launching (do not run it from inside the zip preview).
3. Double-click `Scrapyard Shift.exe`.
4. If Windows SmartScreen pops up ("Windows protected your PC"), click **More info** and then **Run anyway**.

---

## Overview

Step onto the floor of 20 Materials Recovery Facilities (MRFs) spanning 5 island biomes, then push your limits in Endless Overtime. Raw municipal, electronic, and hazardous scrap drops from overhead intake pipes onto four-way conveyor belts headed straight for an incinerator. Grab waste before it burns, process contaminated or composite items through specialized machinery, repair broken stations through interactive minigames, drop sorted trash directly into the four RA 9003 collection bins, and wake the sleeping forklift driver to haul full bins toward your shift quota.

Built around a strictly isolated pure-Java domain model (`model.*` and `game.*`) with zero rendering dependencies, evolved from a Java Swing prototype (`ui.screen`) into a hardware-accelerated LibGDX desktop release (`ui.gdx`).

---

## Key Features

- **Singleplayer & 2-Player Local Co-Op:** Play solo with keyboard/mouse or a gamepad, or team up locally with remappable keyboard bindings and PS5 DualSense / USB/Bluetooth controllers (`Options -> Controls` includes an interactive Visual Keyboard remapper and player-to-pad assignment).
- **20 Facilities Across 5 Island Biomes:** Navigate a 2,850px scrolling World Map (Coastal, Industrial, Harbor, Mountain, and Mega-Core) with drag/right-stick camera panning, road-paving unlock animations, a Fast-Forward walking boost across multi-node trips, billowing cloud transitions, and a Facility Interior Preview screen with direct Shop access.
- **Endless Overtime Mode:** Clear all 20 facilities to unlock the Master Crown, a `$25,000` campaign bonus, and Endless Overtime. Survive nonstop 90-second waves with scaling haul quotas, 30-second break periods (`+15%` HP recovery), randomized floor layouts and wave modifiers, floor clutter rot, and machine wear.
- **7 Tactical Power Ups & 3-Slot Loadout:** Pack up to 3 Power Ups (with click-to-refund swapping) in Andrew's Workshop before any shift, and earn free streak and break-time drops during Endless Overtime. Active buffs and unused items carry across waves and stack duration:
  - **Hot Coffee:** Keeps the forklift driver awake for automatic bin hauling.
  - **Supercharger:** Doubles CleanerBot speed and cuts grab delay.
  - **Chrono Can:** Slows time, conveyors, and music while you move at full speed.
  - **Cryo Extinguisher:** Freezes the incinerator shut.
  - **Golden Wrench:** Instantly repairs a damaged machine or triples all machine speeds.
  - **Medkit:** Restores `+20%` Compliance HP on use.
  - **Golden Stamp:** Marks a bin so its next haul counts double.
- **Per-Island Machine Progression & Balanced RNG:** Locked stations are omitted from early floors with zero dead collision blocks while `WasteFactory.createItemForLevel()` scales processable scrap spawn odds (`0% -> 28% -> 40% -> 51%`):
  - **Island 1 (Facilities 1-4):** Ready-to-sort municipal and hazardous waste across all 4 bins.
  - **Island 2, Facility 1 (Level 5):** Unlocks the **E-Waste Dismantler**.
  - **Island 3, Facility 1 (Level 9):** Unlocks the **Hydro-Washer**.
  - **Island 4, Facility 1 (Level 13):** Unlocks the **Hazard Neutralizer**.
- **Interactive Zoom-In Tutorials:** Guided camera zoom-ins from Andrew cover the 4 bin types, forklift hauling, each newly unlocked machine, the first `x1 -> x2` speed ramp, Andrew's Workshop + Power Up Loadout, and a complete Endless Overtime briefing.
- **5-Minute Escalating Shifts & Beat-Synced FX:** Conveyor speed and stage music tempo scale across 4 Speed Stages (`1.00x` to `2.10x` belt, `1.00x` to `1.25x` BGM) paired with a live OpenAL audio-reactive border pulse (`AudioBeatAnalyzer`).
- **Precision Throwing & Machine Repair Minigames:** Quick-tap for a flat toss or hold past `0.22s` for a curved 2.5D throw arc with always-on-top aim dots and target lock-on brackets. Personally processed scrap yields **4x haul units and credits**. Loading incompatible items damages station HP until repaired via machine-specific minigames (*Seal Leaking Valves*, *Calibrate Laser Saw*, *Vent Overheated Coils*).
- **Autonomous Pathfinding Forklift & Tiered CleanerBot:**
  - **Forklift:** 4-frame wheel-animated hauling vehicle with Grid-BFS obstacle avoidance and a full audio cycle (ignition crank, diesel hum, hydraulic bin lift/drop, engine shutoff, and idle snore).
  - **CleanerBot (Lv.1-10):** Unlocks in tiers (Lv.1-3 ready sorting, Lv.4-6 machines, Lv.7-10 forklift wake) with a collapsible in-game Control HUD to cycle priorities and toggle tasks live.
- **12-Trait Modular Paper-Doll Customization:** 3-row (`32x96` / `32x120`) pixel-art parts covering Body Type, Skin Tone, 8 Hairstyles, Hair Color, Eye Color, 7 Face Features, Hats (including the unlockable Master Crown), Hat Color, 6 Suits, Suit Color, 5 Eyewear styles, Pants Color, Randomize, 4-way preview rotation, and a Custom Hex Color Picker (`Ctrl+A/C/X/V`).
- **Arcade Presentation & Post-Shift Debrief:** Includes a boot photosensitive disclaimer, animated splash intro, hydraulic blast door transitions with explosive `3-2-1-GO!` countdowns, bouncing Victory & Endless Coin Cascades that magnetize into the HUD balance, and a scrollable Facility Shutdown incident log.
- **5 Save Slots + External `.scysave` Export/Import:** Manage 5 local slots or export/import portable save files (`Documents/ScrapyardShift/Saves/*.scysave`) with optional linked-file sync on overwrite.
- **Custom Asset & Audio Override Pipeline:** Procedural pixel-art and PCM audio generators automatically load custom drop-in `.png` sprites under `assets/` (or `src/assets/`) and `.ogg`/`.wav`/`.mp3` tracks under `assets/audio/`.

---

## Sorting & Processing Reference (RA 9003)

| Bin / Machine | Accepted Items | Result / Rule |
| :--- | :--- | :--- |
| **Biodegradable (Green)** | Banana Peel, Spoiled Mango | Walk-up drop-off (`1x` haul) |
| **Recyclable (Blue)** | Soda Can, Clean Plastic Bottle, Clean Cardboard Box, Dismantled Phone Frame | Walk-up drop-off (`1x` raw / `4x` processed) |
| **Residual (Gray)** | Chip Wrapper (Sachet), unwashed Dirty Bottle / Greasy Box | Walk-up drop-off |
| **Hazardous (Red)** | Used Syringe, Sealed Battery, Sealed Chemical Jug, raw Intact Phone / Live Battery / Leaking Chem | Walk-up drop-off (`4x` once neutralized) |
| **E-Waste Dismantler** *(Lv.5+)* | Intact Broken Phone | Strips into Recyclable Phone Frame (`4x`) |
| **Hydro-Washer** *(Lv.9+)* | Dirty Plastic Bottle, Greasy Pizza Box | Scrubs into Clean Recyclable (`4x`) |
| **Hazard Neutralizer** *(Lv.13+)* | Live Lithium Battery, Leaking Chemical Jug | Stabilizes & seals for Hazardous bin (`4x`) |

> **Sorting Rules:** Items cannot be thrown into terminal bins. Walk up to drop off directly. Wrong-bin drops still occupy bin capacity and cost Compliance HP while awarding `0` haul units.

---

## Upgrade Shop (Max Lv.10) & Power Up Loadout

Accessible from the World Map, Facility Preview, and post-shift screens. Permanent upgrades activate once the current shift concludes, and up to 3 packed Power Ups are tossed onto the floor by Andrew as soon as your next shift begins.

| Upgrade | Effect per Level |
| :--- | :--- |
| **Pneumatic Speed Boots** | `+12%` operator walk and dash speed |
| **Turbo Station Overclock** | `+8%` machine processing speed & `+25` Max HP durability (up to `350` Max HP at Lv.10) |
| **Expanded Bin Hoppers** | `+2` max capacity for all 4 sorting bins |
| **Assistant CleanerBot** | Tiered AI automation (`Lv.1-3` ready bins, `Lv.4-6` machines, `Lv.7-10` forklift wake) + live task HUD |

---

## Controls

| Action | Keyboard / Mouse (P1 Default) | Gamepad (PS5 DualSense / Standard) |
| :--- | :--- | :--- |
| **Move** | `W A S D` / Arrow Keys | Left Analog Stick |
| **Aim** | Mouse Cursor (auto-off in Co-Op / Pad) | Right Analog Stick |
| **Grab / Place / Use Power Up** | Tap `Space` / `E` / `Left-Click` | Tap `X` / `Square` / `R1`-`R3` |
| **Charged Arc Throw / Throw Power Up** | Hold `Space` / `E` / `Left-Click` (`>0.22s`) | Hold `X` / `Square` / `R1`-`R3` |
| **Dash** | `Shift` | `Triangle` / `O` / `L1`-`L3` |
| **World Map Pan / Fast-Forward** | Mouse Drag / Click `FASTFORWARD` | Right Analog Stick / `X` while walking |
| **Pause / Back** | `ESC` | `Options` (Pause) / `O` (Back / ESC) |
| **Controller UI Navigation** | N/A | `Touchpad` toggle, `D-Pad` move, `X` confirm |
| **Restart / Touch HUD / Fullscreen** | `R` / `M` / `F11` | `F11` (Borderless Fullscreen) |

All P1 and P2 keyboard bindings and controller assignments are customizable under **Options -> Controls**.

---

## Project Architecture

~~~text
src/
├── assets/          # Custom pixel-art PNGs (paper-doll parts, power ups, 4-frame forklift,
│                    # 5-biome map, FX strips, UI) & drop-in .ogg audio overrides
├── model/
│   ├── bot/         # CleanerBot tiered AI & Grid-BFS navigation
│   ├── contract/    # Movable, Renderable, Processable interfaces
│   ├── exception/   # BinFullException checked exception
│   ├── item/        # Abstract WasteItem, WasteFactory, PowerUpItem, PowerUpType, 10 waste subclasses
│   ├── level/       # FacilityLevel template + 5 bespoke levels + DynamicFacilityLevel (8 presets)
│   ├── meter/       # Abstract Meter, ComplianceMeter, StreakMeter
│   ├── player/      # Player physics/aiming, Direction, OperatorCosmetics
│   ├── save/        # SaveManager (5 slots + .scysave export/import & linked sync)
│   ├── shop/        # UpgradeShop (Lv.10 scaling curves & 3-slot Power Up Loadout)
│   └── station/     # WorkStation (durability/processing) & StorageBay (haul tracking)
├── game/
│   └── GameController.java   # Central simulation loop, Endless waves, power ups, forklift BFS
└── ui/
    ├── fx/          # FloatingText popups
    ├── gdx/         # GdxLauncher, ScrapyardGdxGame, GdxAssets, PixelArtGenerator,
    │                # PlayerSpriteGenerator, ControlConfig, AudioBeatAnalyzer
    └── screen/      # Legacy Java Swing prototype (FactoryPanel, ScrapyardApp)
~~~

### OOP Highlights

- **Encapsulation:** Strictly private domain state across `Player`, `StorageBay`, `WorkStation`, `Meter`, `UpgradeShop`, and `WasteItem`.
- **Inheritance & Polymorphism:** `GameController` and `CleanerBot` operate purely through `WasteItem` and `FacilityLevel` abstractions with zero `instanceof` chains.
- **Design Patterns:** Factory (`WasteFactory.createItemForLevel`), Template Method (`FacilityLevel`), State Machine (`ScreenState` with 18 states and `ForkliftState` with 5 hauling states), and Strategy/Callback (`CleanerBot.CollisionSensor` lambda).

---

## Running & Building

### Requirements

- **Java JDK 17+** (developed and tested on OpenJDK 26)
- **LibGDX 1.12.1** (`gdx`, `gdx-backend-lwjgl3`, `gdx-platform-natives-desktop`, `gdx-controllers`)

### Run from Source (IntelliJ IDEA)

1. Clone the project and open it in IntelliJ IDEA.
2. Verify LibGDX, LWJGL3 desktop natives, and `gdx-controllers` are configured in Project Structure.
3. Run `ui.gdx.GdxLauncher.main()`.

### Package as a Standalone Windows `.exe`

1. Build the JAR artifact in IntelliJ (`Main Class: ui.gdx.GdxLauncher`) into `out/artifacts/ScrapyardShift_jar/ScrapyardShift.jar`.
2. Run this in PowerShell from the project root to generate the portable app-image and `.zip`:

~~~powershell
Remove-Item -Recurse -Force release -ErrorAction SilentlyContinue
$jpArgs = @(
    "--type", "app-image",
    "--name", "Scrapyard Shift",
    "--app-version", "1.1.0",
    "--input", "out\artifacts\ScrapyardShift_jar",
    "--main-jar", "ScrapyardShift.jar",
    "--main-class", "ui.gdx.GdxLauncher",
    "--icon", "app_icon.ico",
    "--dest", "release"
)
& jpackage @jpArgs
Copy-Item -Recurse -Force "src\assets" "release\Scrapyard Shift\assets"
Compress-Archive -Path "release\Scrapyard Shift" -DestinationPath "release\ScrapyardShift-v1.1.0-Win64.zip" -Force
~~~

3. Extract `release\ScrapyardShift-v1.1.0-Win64.zip` and launch `Scrapyard Shift.exe`.

---

## License & Credits

Created independently by **Paul Benedict C. Divinagracia (`benndevs`)** for **CIS 2103 - Object-Oriented Programming** at the **University of San Carlos** (2026).