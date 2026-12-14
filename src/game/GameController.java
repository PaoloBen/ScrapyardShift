package game;

import model.exception.BinFullException;
import model.item.BinType;
import model.item.PowerUpItem;
import model.item.PowerUpType;
import model.item.WasteItem;
import model.level.*;
import model.player.Player;
import model.station.*;
import ui.fx.FloatingText;

import java.awt.Color;
import java.util.*;

public class GameController {
    private final Player player;
    private final Player player2;
    private boolean coopMode = false;
    private boolean p1Customized = false;
    private boolean p2Customized = false;
    private final List<FacilityLevel> levels;
    private int currentLevelIndex;
    private int maxUnlockedLevel = 0;
    private int justUnlockedLevel = -1;
    private boolean activeRun = false;

    private final Map<BinType, StorageBay> bays;
    private final List<WorkStation> stations;
    private final List<WasteItem> beltItems;
    private final List<WasteItem> thrownItems = new ArrayList<>();
    public static class ItemBounceEvent {
        public final double x, y;
        public final String itemTag;
        public final float intensity;
        public final boolean hitSolid;

        public ItemBounceEvent(double x, double y, String itemTag, float intensity, boolean hitSolid) {
            this.x = x;
            this.y = y;
            this.itemTag = itemTag;
            this.intensity = intensity;
            this.hitSolid = hitSolid;
        }
    }
    private final List<ItemBounceEvent> bounceEvents = new ArrayList<>();
    private final List<FloatingText> popups;
    private final List<String> mistakeLog;
    private final model.bot.CleanerBot cleanerBot = new model.bot.CleanerBot(640, 270);
    private final model.shop.UpgradeShop shop = new model.shop.UpgradeShop();

    private String lastFeedback;
    private int spawnTimer;
    private int screenShake;
    private boolean inLockerRoom;
    private boolean gameOver;
    private boolean gameWon;

    // 5-Minute Shift Timer (300 seconds * 60 ticks/sec = 18,000 ticks)
    public static final int SHIFT_DURATION_TICKS = 300 * 60;
    public static final int ENDLESS_WAVE_TICKS = 90 * 60;
    public static final int ENDLESS_BREAK_TICKS = 30 * 60;
    public static final int ENDLESS_FLOOR_DECAY_TICKS = 9 * 60;
    private int shiftTimerTicks = SHIFT_DURATION_TICKS;

    public enum EndlessModifier {
        STANDARD("STANDARD SHIFT", "All stations active! Beat the wave quota."),
        HAZARD_SURGE("HAZARD SURGE", "Heavy battery & syringe surge on the belt!"),
        TURBO_BELT("TURBO BELT", "+35% Belt Speed & +50% Bonus Score!"),
        RUSH_HOUR("RUSH HOUR", "Rapid trash drops! Keep the belt clear!"),
        HEAVY_WEAR("HEAVY WEAR", "Machines take heavy wear per cycle!");

        public final String label;
        public final String description;
        EndlessModifier(String label, String description) {
            this.label = label;
            this.description = description;
        }
    }

    public static final int BELT_START_X = 80;
    public static final int BELT_END_X = 500;
    public static final int LANE_Y = 120;
    public static final double FLOOR_GRAB_RANGE = 74.0;
    public static final double BELT_GRAB_RANGE = 86.0;

    private enum ForkliftState { IDLE, TO_FULL_BIN, HAUL_OFFSCREEN, RETURN_EMPTY_BIN, RETURN_HOME }
    private ForkliftState forkliftState = ForkliftState.IDLE;
    private StorageBay activeHaulBay = null;
    private boolean carryingFullBin = false;
    private boolean forkliftFacingLeft = false;
    private double forkliftX = 535;
    private double forkliftY = 350;
    private int forkliftHomeX = 535;
    private int forkliftHomeY = 350;

    private int beltStartX = 80;
    private int beltStartY = 120;
    private int beltEndX = 500;
    private int beltEndY = 120;
    private int transportedTrash = 0;
    private int lastEarnedShiftCredits = 0;
    private double stationOverclockAccum = 0.0;
    private boolean shiftVictoryPending = false;
    private boolean campaignCompleted = false;
    private boolean justCompletedCampaign = false;
    private boolean endlessMode = false;
    private int endlessElapsedTicks = 0;
    private int endlessWave = 1;
    private int endlessWaveQuota = 16;
    private int endlessWaveHauled = 0;
    private int endlessBreakLeadTicks = 0;
    private int endlessBreakTicks = 0;
    private boolean endlessBreakJustStarted = false;
    private boolean endlessNextWaveReady = false;
    private int endlessLayoutVariant = 4;
    private EndlessModifier endlessModifier = EndlessModifier.STANDARD;
    private double beltSpeedScale = 1.0;
    private final Map<WasteItem, Integer> endlessFloorDecay = new IdentityHashMap<>();
    private int bestEndlessScore = 0;
    private int bestEndlessHaul = 0;
    private int bestEndlessWave = 0;
    private boolean newEndlessRecord = false;
    private boolean tutSortingDone = false;
    private boolean tutDismantlerDone = false;
    private boolean tutWasherDone = false;
    private boolean tutNeutralizerDone = false;
    private boolean tutSpeedUpDone = false;
    private boolean tutShopDone = false;
    private boolean tutShopPowerUpDone = false;
    private boolean tutEndlessDone = false;
    private final Deque<WasteItem> tutorialSpawnQueue = new ArrayDeque<>();

    // Power-Up System State (7 Power-Ups + Andrew's Breakroom Toss)
    private int coffeeBuffTicks = 0;
    private int timeSlowTicks = 0;
    private double timeSlowSubTick = 0.0;
    private float timeSlowOriginX = 450f, timeSlowOriginY = 260f;
    private boolean timeStopJustTriggered = false;
    private int wrenchOverclockTicks = 0;
    private int cryoIncineratorTicks = 0;
    private boolean cryoJustActivated = false;
    private boolean cryoJustEnded = false;
    private int cleanSortsTowardDrop = 0;
    private boolean powerUpSfxPending = false;
    private final Queue<PowerUpType> pendingPowerUpTosses = new ArrayDeque<>();

    public GameController(String playerName) {
        this.player = new Player(playerName);
        this.player2 = new Player("Operator 2");
        this.player2.setKeyboardAimMode(true);
        this.player.getCosmetics().applyDefaultP1();
        this.player2.getCosmetics().applyDefaultP2();
        this.levels = List.of(
                // Island 1: Coastal Eco-Isle
                new BarangayLevel().withTitle("Coastal Dock MRF"),                 // 1
                new IndustrialLevel().withTitle("Lighthouse Cove MRF"),            // 2
                new TyphoonLevel().withTitle("Windmill Ridge Hub"),                // 3
                new HarborLevel().withTitle("Emerald Bay Transfer"),               // 4
                // Island 2: Industrial District
                new ReactorLevel().withTitle("Brickyard Foundry"),                 // 5
                new DynamicFacilityLevel(6,  "Smokestack Refinery",    2.3, 5),    // 6
                new DynamicFacilityLevel(7,  "Rustbelt Salvage Yard",  2.5, 6),    // 7
                new DynamicFacilityLevel(8,  "Metro Factory Hub",      2.6, 7),    // 8
                // Island 3: Harbor Metropolis
                new DynamicFacilityLevel(9,  "Container Wharf MRF",    2.8, 0),    // 9
                new DynamicFacilityLevel(10, "Skyrise Port Depot",     2.9, 1),    // 10
                new DynamicFacilityLevel(11, "Drydock Crane Yard",     3.1, 2),    // 11
                new DynamicFacilityLevel(12, "Seaport Cargo Hub",      3.2, 3),    // 12
                // Island 4: Alpine Highlands
                new DynamicFacilityLevel(13, "Timberline Outpost",     3.4, 4),    // 13
                new DynamicFacilityLevel(14, "Cliffside Pine MRF",     3.5, 5),    // 14
                new DynamicFacilityLevel(15, "Frostpeak Station",      3.7, 6),    // 15
                new DynamicFacilityLevel(16, "Alpine Pass Transfer",   3.8, 7),    // 16
                // Island 5: Volcanic Citadel
                new DynamicFacilityLevel(17, "Scorched Gate MRF",      4.0, 1),    // 17
                new DynamicFacilityLevel(18, "Magma Vent Refinery",    4.2, 2),    // 18
                new DynamicFacilityLevel(19, "Citadel Plaza MRF",      4.4, 3),    // 19
                new DynamicFacilityLevel(20, "Mega-Nexus Core",        4.6, 4)     // 20
        );
        this.currentLevelIndex = 0;
        this.bays = new EnumMap<>(BinType.class);
        this.stations = new ArrayList<>();
        this.beltItems = new ArrayList<>();
        this.popups = new ArrayList<>();
        this.mistakeLog = new ArrayList<>();

        this.lastFeedback = "Grab trash from the belt [SPACE/Click], process at machines, & walk to bins to sort!";
        this.spawnTimer = 0;
        this.screenShake = 0;
        this.inLockerRoom = true;
        this.gameOver = false;
        this.gameWon = false;

        initFacility();
        model.save.SaveManager.load(this);
    }

    private void initFacility() {
        int bayY = 72;
        for (BinType type : BinType.values()) {
            bays.put(type, new StorageBay(type, 4, 765, bayY));
            bayY += 92;
        }
        applyStageLayout();
    }

    // Returns current Speed Stage (1 to 4 in Campaign; 1 during Endless Break; up to 5 in Endless Waves)
    public int getTimerSpeedStage() {
        if (endlessMode) {
            if (isEndlessBreakActive() || isEndlessBreakLeadActive()) return 1;
            float elapsedRatio = 1.0f - ((float) shiftTimerTicks / ENDLESS_WAVE_TICKS);
            int timeStage = (elapsedRatio < 0.35f) ? 1
                    : (elapsedRatio < 0.65f ? 2 : (elapsedRatio < 0.85f ? 3 : 4));
            int waveBoost = (endlessWave >= 4) ? 1 : 0;
            int modBoost = (endlessModifier == EndlessModifier.TURBO_BELT) ? 1 : 0;
            return Math.min(5, timeStage + waveBoost + modBoost);
        }
        float elapsedRatio = 1.0f - ((float) shiftTimerTicks / SHIFT_DURATION_TICKS);
        if (elapsedRatio < 0.25f) return 1; // 5:00 - 3:45 (Stage 1)
        if (elapsedRatio < 0.50f) return 2; // 3:45 - 2:30 (Stage 2)
        if (elapsedRatio < 0.75f) return 3; // 2:30 - 1:15 (Stage 3)
        return 4;                           // 1:15 - 0:00 (Stage 4 Overdrive!)
    }

    public double getStageSpeedMultiplier() {
        return switch (getTimerSpeedStage()) {
            case 1 -> 1.00;
            case 2 -> 1.30;
            case 3 -> 1.65;
            case 4 -> 2.10;
            default -> 2.45;
        };
    }

    public double getEffectiveBeltSpeed() {
        double modMult = (endlessMode && !isEndlessBreakActive() && endlessModifier == EndlessModifier.TURBO_BELT)
                ? 1.35 : 1.0;
        double chronoMult = isTimeSlowActive() ? 0.22 : 1.0;
        return getCurrentLevel().getBeltSpeed() * 0.42 * getStageSpeedMultiplier() * modMult * beltSpeedScale * chronoMult;
    }

    public String getFormattedTimeRemaining() {
        int ticks = (endlessMode && isEndlessBreakActive()) ? endlessBreakTicks : shiftTimerTicks;
        int totalSec = Math.max(0, (int) Math.ceil(ticks / 60.0));
        int mins = totalSec / 60;
        int secs = totalSec % 60;
        return String.format("%d:%02d", mins, secs);
    }

    public void updateTick(double moveDx, double moveDy) {
        updateTick(moveDx, moveDy, 0, 0);
    }

    public void updateTick(double p1Dx, double p1Dy, double p2Dx, double p2Dy) {
        popups.removeIf(FloatingText::update);
        if (screenShake > 0) screenShake--;

        if (inLockerRoom || gameOver || gameWon || shiftVictoryPending) return;

        boolean inBreakPhase = isEndlessBreakActive() || isEndlessBreakLeadActive() || endlessNextWaveReady;

        // Tick active Power-Up timers (paused during Endless Breaks so active buffs carry into the next wave!)
        if (coffeeBuffTicks > 0) {
            if (!inBreakPhase) coffeeBuffTicks--;
            if (forkliftState == ForkliftState.IDLE && hasAnyFullBin()) {
                tryDispatchForklift();
            }
        }
        if (!inBreakPhase && wrenchOverclockTicks > 0) wrenchOverclockTicks--;
        if (!inBreakPhase && cryoIncineratorTicks > 0) {
            cryoIncineratorTicks--;
            if (cryoIncineratorTicks == 0) {
                cryoJustEnded = true;
                screenShake = Math.max(screenShake, 7);
                popups.add(new FloatingText("INCINERATOR THAWED!", beltEndX - 30, beltEndY - 20, Color.ORANGE));
            }
        }
        if (inBreakPhase && cleanerBot.isOvercharged()) {
            cleanerBot.activateOverdrive(cleanerBot.getOverdriveTicks() + 1);
        }

        boolean timeSlowed = (timeSlowTicks > 0) && !inBreakPhase;
        boolean advanceWorldTick = true;
        if (timeSlowed) {
            timeSlowTicks--;
            timeSlowSubTick += 0.22;
            if (timeSlowSubTick >= 1.0) {
                timeSlowSubTick -= 1.0;
                advanceWorldTick = true;
            } else {
                advanceWorldTick = false;
            }
        } else {
            timeSlowSubTick = 0.0;
        }

        // Tick Shift Countdown (Campaign 5:00 or Endless 1:30 Wave / 0:30 Break with smooth conveyor stop)
        int prevStage = getTimerSpeedStage();
        if (endlessMode) {
            if (endlessBreakLeadTicks > 0) {
                beltSpeedScale = Math.max(0.0, beltSpeedScale - 0.011);
                endlessBreakLeadTicks--;
                if (endlessBreakLeadTicks <= 0) {
                    endlessBreakTicks = ENDLESS_BREAK_TICKS;
                    endlessBreakJustStarted = true;
                    player.getComplianceMeter().change(15);
                    int waveBonus = 250 * endlessWave;
                    player.addPendingCredits(waveBonus);
                    if (endlessWave > bestEndlessWave) {
                        bestEndlessWave = endlessWave;
                    }
                    queueBreakTimePowerUps(3);
                    lastFeedback = "WAVE " + endlessWave + " CLEARED! 30s Break: Tidy up & grab Andrew's 3 drops!";
                }
            } else if (endlessBreakTicks > 0) {
                beltSpeedScale = Math.max(0.0, beltSpeedScale - 0.011);
                if (endlessBreakTicks > 1) {
                    endlessBreakTicks--;
                } else if (forkliftState == ForkliftState.IDLE) {
                    endlessBreakTicks = 0;
                    endlessNextWaveReady = true;
                }
            } else if (endlessNextWaveReady) {
                beltSpeedScale = 0.0;
            } else {
                endlessElapsedTicks++;
                beltSpeedScale = Math.min(1.0, beltSpeedScale + 0.025);
                if (advanceWorldTick && shiftTimerTicks > 0) {
                    shiftTimerTicks--;
                }
                if (shiftTimerTicks <= 0) {
                    triggerEndlessGameOver("Wave " + endlessWave + " Time Expired (" + endlessWaveHauled + "/" + endlessWaveQuota + " hauled).");
                    return;
                }
            }
        } else {
            beltSpeedScale = 1.0;
            if (advanceWorldTick && shiftTimerTicks > 0) {
                shiftTimerTicks--;
            }
            if (shiftTimerTicks <= 0) {
                gameOver = true;
                player.clearPendingCredits();
                mistakeLog.add("Time Expired: Failed to transport " + getCurrentLevel().getTrashQuota() + " items within 5:00.");
                lastFeedback = "TIME EXPIRED (0:00)! Quota was not reached in time.";
                return;
            }
        }
        int newStage = getTimerSpeedStage();
        if (newStage > prevStage && !isEndlessBreakActive()) {
            popups.add(new FloatingText("SPEED STAGE " + newStage + "! BELT ACCELERATING!", 320, 95, Color.ORANGE));
            lastFeedback = endlessMode
                    ? "WAVE " + endlessWave + " SPEED STAGE " + newStage + "/5: Belt accelerating!"
                    : "TIMER STAGE " + newStage + "/4: Conveyor belt & music speed increased!";
        }

        player2.setSpeedMultiplier(player.getSpeedMultiplier());
        movePlayerWithCollisions(player, p1Dx, p1Dy);
        if (coopMode) {
            movePlayerWithCollisions(player2, p2Dx, p2Dy);
        }
        updateForkliftAnimation();

        Map<WasteItem, double[]> preBotPos = new IdentityHashMap<>();
        for (WasteItem wi : beltItems)   preBotPos.put(wi, new double[]{ wi.getRenderX(), wi.getVisualY() });
        for (WasteItem wi : thrownItems) preBotPos.put(wi, new double[]{ wi.getRenderX(), wi.getVisualY() });
        for (WorkStation ws : stations) {
            WasteItem si = ws.getStoredItem();
            if (si != null) preBotPos.put(si, new double[]{ si.getRenderX(), si.getVisualY() });
        }
        WasteItem prevBotHeld = cleanerBot.getHeldItem();
        if (prevBotHeld != null) {
            preBotPos.put(prevBotHeld, new double[]{ prevBotHeld.getRenderX(), prevBotHeld.getVisualY() });
        }
        WasteItem[] prevStationItems = new WasteItem[stations.size()];
        for (int i = 0; i < stations.size(); i++) {
            prevStationItems[i] = stations.get(i).getStoredItem();
        }

        boolean horizontalBelt = Math.abs(beltEndX - beltStartX) >= Math.abs(beltEndY - beltStartY);
        double botTimeScale = timeSlowed ? 0.22 : 1.0;
        WasteItem botDelivered = cleanerBot.updateAI(
                thrownItems, beltItems, stations, bays,
                horizontalBelt, (int) forkliftX, (int) forkliftY,
                (bx, by) -> isPointBlocked(bx, by, 12),
                botTimeScale, advanceWorldTick
        );
        if (botDelivered != null) {
            handleRoute(botDelivered, bays.get(botDelivered.getTargetBin()));
        }

        WasteItem curBotHeld = cleanerBot.getHeldItem();
        if (curBotHeld != null) {
            if (curBotHeld.isPhysicsActive()) {
                curBotHeld.stopProjectile();
            }
            if (curBotHeld != prevBotHeld) {
                curBotHeld.clearSpawnDrop();
                double[] oldPos = preBotPos.get(curBotHeld);
                if (oldPos != null) {
                    if (Math.hypot(oldPos[0] - curBotHeld.getX(), oldPos[1] - curBotHeld.getY()) > 1.5) {
                        curBotHeld.startEaseFrom(oldPos[0], oldPos[1]);
                    } else {
                        curBotHeld.armSmoothTransitionFrom(oldPos[0], oldPos[1]);
                    }
                } else {
                    curBotHeld.triggerEaseFromLastJump();
                }
            }
        }
        for (int i = 0; i < stations.size(); i++) {
            WasteItem curStItem = stations.get(i).getStoredItem();
            if (curStItem != null && curStItem != prevStationItems[i]) {
                double[] oldPos = preBotPos.get(curStItem);
                if (oldPos != null) {
                    if (Math.hypot(oldPos[0] - curStItem.getX(), oldPos[1] - curStItem.getY()) > 1.5) {
                        curStItem.startEaseFrom(oldPos[0], oldPos[1]);
                    } else {
                        curStItem.armSmoothTransitionFrom(oldPos[0], oldPos[1]);
                    }
                } else {
                    curStItem.triggerEaseFromLastJump();
                }
            }
        }
        if (cleanerBot.isForkliftTaskActive() && forkliftState == ForkliftState.IDLE
                && isNearForklift(cleanerBot.getX(), cleanerBot.getY(), 130) && hasAnyFullBin()) {
            tryDispatchForklift();
        }

        // Update Thrown / Rolling Floor Items (sub-stepped so fast throws never clip or skip empty/finished stations!)
        List<WasteItem> swappedOutItems = null;
        Iterator<WasteItem> thrownIt = thrownItems.iterator();
        while (thrownIt.hasNext()) {
            WasteItem item = thrownIt.next();
            item.tickPickupCooldown();
            if (item.isPhysicsActive()) {
                double impactSpd = item.getSpeed();
                int subSteps = Math.max(1, (int) Math.ceil(impactSpd / 5.0));
                boolean bouncedSolid = false;
                boolean loaded = false;

                for (int s = 0; s < subSteps; s++) {
                    double oldX = item.getX();
                    double oldY = item.getY();
                    double inVx = item.getVx();
                    double inVy = item.getVy();
                    double nextX = oldX + inVx / subSteps;
                    double nextY = oldY + inVy / subSteps;
                    boolean isPUp = item.isPowerUp();
                    if (isPUp && item.isPlayerThrown()) {
                        if (tryDeliverThrownPowerUp(item, nextX + 23, nextY + 23)) {
                            item.stopProjectile();
                            thrownIt.remove();
                            loaded = true;
                            break;
                        }
                    }

                    boolean canCatch = item.isPlayerThrown() && !isPUp;
                    boolean canSwap = canCatch && item.getRequiredStation() != null;

                    // 1. Generous swept catch check for empty or finished stations BEFORE obstacle bounce
                    if (canCatch) {
                        WorkStation catchWs = findCatchingStation(nextX + 23, nextY + 23, canSwap);
                        if (catchWs != null) {
                            if (catchWs.isEmpty()) {
                                if (tryLoadItemIntoStation(item, catchWs)) {
                                    item.stopProjectile();
                                    thrownIt.remove();
                                    loaded = true;
                                    break;
                                }
                            } else if (canSwap && catchWs.isReadyToSwap()) {
                                WasteItem ejected = ejectFinishedFromStation(catchWs, inVx, inVy);
                                if (tryLoadItemIntoStation(item, catchWs)) {
                                    item.stopProjectile();
                                    thrownIt.remove();
                                    if (ejected != null) {
                                        if (swappedOutItems == null) swappedOutItems = new ArrayList<>(2);
                                        swappedOutItems.add(ejected);
                                        bounceEvents.add(new ItemBounceEvent(
                                                catchWs.getX() + 42, catchWs.getY() + 36,
                                                ejected.getDisplayTag(), 0.55f, true));
                                        popups.add(new FloatingText("SWAPPED! (" + ejected.getDisplayTag() + ")",
                                                catchWs.getX() - 20, catchWs.getY() - 24, Color.GREEN));
                                        lastFeedback = "Swapped " + item.getDisplayTag() + " into "
                                                + catchWs.getType().getLabel() + " & popped out " + ejected.getDisplayTag() + "!";
                                    }
                                    loaded = true;
                                    break;
                                } else if (ejected != null) {
                                    catchWs.placeItem(ejected);
                                }
                            }
                        }
                    }

                    // 2. Step X axis & ricochet only when moving INTO a wall or solid obstacle
                    boolean wasBlockedX = isItemObstacleBlocked(oldX + 23, oldY + 23, 12, item.getZ(), canCatch, canSwap);
                    if ((nextX < 18 && item.getVx() < 0) || (nextX > 835 && item.getVx() > 0)) {
                        item.setPosition(Math.max(18, Math.min(835, nextX)), oldY);
                        item.bounceX(0.68);
                        bouncedSolid = true;
                    } else if (!wasBlockedX && isItemObstacleBlocked(nextX + 23, oldY + 23, 12, item.getZ(), canCatch, canSwap)) {
                        item.bounceX(0.64);
                        bouncedSolid = true;
                    } else {
                        item.setPosition(Math.max(18, Math.min(835, nextX)), oldY);
                    }

                    // 3. Step Y axis & ricochet only when moving INTO a wall or solid obstacle
                    double curX = item.getX();
                    boolean wasBlockedY = isItemObstacleBlocked(curX + 23, oldY + 23, 12, item.getZ(), canCatch, canSwap);
                    if ((nextY < 52 && item.getVy() < 0) || (nextY > 440 && item.getVy() > 0)) {
                        item.setPosition(curX, Math.max(52, Math.min(440, nextY)));
                        item.bounceY(0.68);
                        bouncedSolid = true;
                    } else if (!wasBlockedY && isItemObstacleBlocked(curX + 23, nextY + 23, 12, item.getZ(), canCatch, canSwap)) {
                        item.bounceY(0.64);
                        bouncedSolid = true;
                    } else {
                        item.setPosition(curX, Math.max(52, Math.min(440, nextY)));
                    }
                }
                if (loaded) continue;

                if (bouncedSolid && impactSpd > 1.2) {
                    float intensity = (float) Math.min(1.0, impactSpd / 11.0);
                    bounceEvents.add(new ItemBounceEvent(item.getX() + 23, item.getY() + 23, item.getDisplayTag(), intensity, true));
                }

                // 4. Step vertical arc, floor bounce, & rolling friction
                double floorImpact = item.stepVerticalPhysics();
                if (floorImpact > 1.45) {
                    float intensity = (float) Math.min(1.0, floorImpact / 7.5);
                    bounceEvents.add(new ItemBounceEvent(item.getX() + 23, item.getY() + 23, item.getDisplayTag(), intensity, false));
                }
            } else {
                double cx = item.getX() + 23;
                double cy = item.getY() + 23;
                if (isPointBlocked(cx, cy, 14)) {
                    boolean freed = false;
                    for (int r = 12; r <= 110 && !freed; r += 12) {
                        for (int a = 0; a < 8; a++) {
                            double ang = a * (Math.PI / 4.0);
                            double nx = Math.max(30, Math.min(840, cx + Math.cos(ang) * r));
                            double ny = Math.max(60, Math.min(450, cy + Math.sin(ang) * r));
                            if (!isPointBlocked(nx, ny, 14)) {
                                item.setPosition(nx - 23, ny - 23);
                                freed = true;
                                break;
                            }
                        }
                    }
                }
            }
        }
        if (swappedOutItems != null) {
            thrownItems.addAll(swappedOutItems);
        }

        // Endless Anti-Cheese: Floor clutter decays after 9s during active waves (power-ups never rot!)
        if (endlessMode && !isEndlessBreakActive() && !isEndlessBreakLeadActive() && !endlessNextWaveReady) {
            if (advanceWorldTick) {
                Iterator<WasteItem> decayIt = thrownItems.iterator();
                while (decayIt.hasNext()) {
                    WasteItem fi = decayIt.next();
                    if (fi.isPowerUp()) continue;
                    if (!fi.isAirborne()) {
                        int ticks = endlessFloorDecay.getOrDefault(fi, 0) + 1;
                        if (ticks >= ENDLESS_FLOOR_DECAY_TICKS) {
                            decayIt.remove();
                            endlessFloorDecay.remove(fi);
                            player.applyPenalty(5);
                            screenShake = 8;
                            popups.add(new FloatingText("-5% FLOOR ROT!", fi.getX(), fi.getY(), Color.RED));
                            lastFeedback = "FLOOR ROT (-5%): " + fi.getDisplayTag() + " sat on the floor too long!";
                            mistakeLog.add("Floor clutter rot: " + fi.getDisplayTag());
                        } else {
                            endlessFloorDecay.put(fi, ticks);
                        }
                    }
                }
            }
            endlessFloorDecay.keySet().retainAll(thrownItems);
        } else if (!endlessFloorDecay.isEmpty()) {
            endlessFloorDecay.clear();
        }

        // Tick WorkStations (Base 1.0x + Turbo Overclock + Golden Wrench 3x Overclock!)
        int stationTicks = (wrenchOverclockTicks > 0) ? 3 : 1;
        stationOverclockAccum += shop.getStationSpeedBonus() * 0.08;
        if (stationOverclockAccum >= 1.0) {
            stationTicks++;
            stationOverclockAccum -= 1.0;
        }
        for (int t = 0; t < stationTicks; t++) {
            for (WorkStation station : stations) {
                if (station.updateTick()) {
                    if (station.consumeWrongItemFinished()) {
                        WasteItem ejected = station.removeItem();
                        if (ejected != null) {
                            ejected.setPosition(station.getX() + 18, Math.min(435, station.getY() + 72));
                            ejected.launchFromMachine((Math.random() - 0.5) * 2.2, 2.8);
                            thrownItems.add(ejected);
                        }
                        player.applyPenalty(5);
                        screenShake = 12;
                        if (station.isBroken()) {
                            popups.add(new FloatingText(station.getType().name() + " BROKEN! [REPAIR]", station.getX() - 20, station.getY() - 15, Color.RED));
                            lastFeedback = station.getType().getLabel() + " BROKE (0% HP)! Walk up & press [SPACE/Click] to Repair!";
                        } else {
                            popups.add(new FloatingText("WRONG ITEM! -50% HP", station.getX() - 10, station.getY() - 15, Color.ORANGE));
                            lastFeedback = "Wrong item damaged " + station.getType().getLabel() + " (HP: " + station.getHealth() + "%)!";
                        }
                    } else {
                        if (station.getStoredItem() != null) {
                            station.getStoredItem().markPersonallyProcessed();
                        }
                        if (endlessMode) {
                            int wear = (endlessModifier == EndlessModifier.HEAVY_WEAR) ? 55 : 30;
                            station.damageMachine(wear);
                            if (station.isBroken()) {
                                popups.add(new FloatingText(station.getType().name() + " OVERHEATED! [REPAIR]", station.getX() - 25, station.getY() - 15, Color.RED));
                                lastFeedback = station.getType().getLabel() + " overheated from Endless wear! Repair it!";
                                continue;
                            }
                        }
                        popups.add(new FloatingText(station.getType().name() + " READY! (4x HAUL)", station.getX() - 10, station.getY() - 15, Color.GREEN));
                        lastFeedback = station.getType().getLabel() + " finished! Personally processed items yield 4x Haul value!";
                    }
                }
            }
        }

        // Spawn & Move Items along 4-Way Rotatable Conveyor Belt (Stops smoothly in sync during Endless Breaks!)
        FacilityLevel level = getCurrentLevel();
        double stageMult = getStageSpeedMultiplier();
        if (!isEndlessBreakActive() && !isEndlessBreakLeadActive() && !endlessNextWaveReady && advanceWorldTick) {
            spawnTimer++;
            int baseInterval = Math.max(70, 175 - (level.getLevelNumber() * 5));
            double rushFactor = (endlessMode && endlessModifier == EndlessModifier.RUSH_HOUR) ? 0.72 : 1.0;
            int spawnInterval = Math.max(34, (int) ((baseInterval * rushFactor) / stageMult));
            int beltCap = (endlessMode && endlessModifier == EndlessModifier.RUSH_HOUR) ? 8 : 6;
            if (spawnTimer >= spawnInterval && beltItems.size() < beltCap) {
                WasteItem nextItem;
                if (!tutorialSpawnQueue.isEmpty()) {
                    nextItem = tutorialSpawnQueue.poll();
                } else if (endlessMode && endlessModifier == EndlessModifier.HAZARD_SURGE && Math.random() < 0.45) {
                    nextItem = (Math.random() < 0.55)
                            ? new model.item.LithiumBattery(beltStartX, beltStartY, 1)
                            : new model.item.MedicalSyringe(beltStartX, beltStartY, 1);
                } else {
                    nextItem = level.spawnItem(beltStartX, beltStartY, 1);
                }
                beltItems.add(nextItem);
                spawnTimer = 0;
            }
        }

        double bdx = beltEndX - beltStartX;
        double bdy = beltEndY - beltStartY;
        double bLen = Math.max(1.0, Math.hypot(bdx, bdy));
        double effectiveBeltSpeed = getEffectiveBeltSpeed();
        double stepVx = (bdx / bLen) * effectiveBeltSpeed;
        double stepVy = (bdy / bLen) * effectiveBeltSpeed;

        Iterator<WasteItem> it = beltItems.iterator();
        while (it.hasNext()) {
            WasteItem item = it.next();
            if (cryoIncineratorTicks > 0 && Math.hypot((item.getX() + stepVx) - beltEndX, (item.getY() + stepVy) - beltEndY) <= 28) {
                continue; // Cryo shield holds belt scrap safely at the mouth!
            }
            item.moveVector(stepVx, stepVy);

            if (effectiveBeltSpeed > 0.02 && cryoIncineratorTicks <= 0
                    && Math.hypot(item.getX() - beltEndX, item.getY() - beltEndY) <= 18) {
                player.applyPenalty(5);
                screenShake = 8;
                popups.add(new FloatingText("-5% BURNED!", beltEndX, beltEndY, Color.RED));
                lastFeedback = "INCINERATOR (-5%): You missed " + item.getDisplayTag() + " on the belt!";
                mistakeLog.add("Missed on belt: " + item.getDisplayTag());
                it.remove();
            }
        }

        // Check Win / Loss / Endless Wave Clear conditions
        if (player.getComplianceMeter().isDepleted()) {
            if (endlessMode) {
                triggerEndlessGameOver("Compliance reached 0% on Wave " + endlessWave + ".");
            } else {
                gameOver = true;
                player.clearPendingCredits();
                lastFeedback = "FACILITY SHUTDOWN! Compliance reached 0%.";
            }
        } else if (endlessMode && !isEndlessBreakActive() && !isEndlessBreakLeadActive() && !endlessNextWaveReady
                && endlessWaveHauled >= endlessWaveQuota && forkliftState == ForkliftState.IDLE) {
            endlessBreakLeadTicks = 180;
            endlessFloorDecay.clear();
            popups.add(new FloatingText("WAVE " + endlessWave + " QUOTA MET!", 315, 115, Color.GREEN));
            lastFeedback = "WAVE " + endlessWave + " QUOTA MET! Break Time starting in 3... 2... 1...";
        } else if (!endlessMode && level.isQuotaMet(transportedTrash) && forkliftState == ForkliftState.IDLE && !shiftVictoryPending) {
            shiftVictoryPending = true;
            activeRun = true;
            if (currentLevelIndex == levels.size() - 1 && !campaignCompleted) {
                campaignCompleted = true;
                justCompletedCampaign = true;
                player.addPendingCredits(25000);
            }
            lastEarnedShiftCredits = player.bankPendingCredits();
            if (currentLevelIndex >= maxUnlockedLevel && currentLevelIndex < levels.size() - 1) {
                maxUnlockedLevel = currentLevelIndex + 1;
                justUnlockedLevel = maxUnlockedLevel;
            }
            model.save.SaveManager.save(this);
            beltItems.clear();
            thrownItems.clear();
            player.setHeldItem(null);
            player2.setHeldItem(null);
            lastFeedback = level.getTitle().toUpperCase() + " QUOTA MET! Earned +$" + lastEarnedShiftCredits + "!";
        }
    }

    private double[] getForkliftBayApproach(StorageBay bay) {
        if (bay.getX() >= 700) {
            return new double[]{ bay.getX() - 96, bay.getY() };
        } else {
            return new double[]{ bay.getX() - 18, bay.getY() - 78 };
        }
    }

    private void updateForkliftAnimation() {
        if (forkliftState == ForkliftState.IDLE) return;
        double fkSpeed = isTimeSlowActive() ? (5.4 * 0.22) : 5.4;

        switch (forkliftState) {
            case TO_FULL_BIN -> {
                if (activeHaulBay == null) {
                    forkliftState = ForkliftState.RETURN_HOME;
                    return;
                }
                double[] approach = getForkliftBayApproach(activeHaulBay);
                if (driveForkliftWithPathfinding(approach[0], approach[1], fkSpeed, true)) {
                    activeHaulBay.setBeingHauled(true);
                    carryingFullBin = true;
                    forkliftState = ForkliftState.HAUL_OFFSCREEN;
                    popups.add(new FloatingText("HAULING BIN...", activeHaulBay.getX() - 20, activeHaulBay.getY() - 10, Color.YELLOW));
                }
            }
            case HAUL_OFFSCREEN -> {
                double[] approach = getForkliftBayApproach(activeHaulBay);
                double targetX = 935;
                double targetY = approach[1];
                if (driveForkliftWithPathfinding(targetX, targetY, fkSpeed * 1.15, true)) {
                    boolean stamped = activeHaulBay.isDoubleHaulStamped();
                    int hauled = activeHaulBay.getValidHaulUnits() * (stamped ? 2 : 1);
                    int wrongIgnored = activeHaulBay.getWrongItemCount();
                    activeHaulBay.empty();
                    this.transportedTrash += hauled;
                    if (endlessMode) {
                        this.endlessWaveHauled += hauled;
                    }
                    if (stamped && hauled > 0) {
                        this.player.addScore(hauled * 25 * getCurrentLevel().getLevelNumber());
                    }
                    this.player.addPendingCredits(hauled * 15 * getCurrentLevel().getLevelNumber());
                    this.carryingFullBin = false;

                    int quota = getCurrentLevel().getTrashQuota();
                    String wrongNote = wrongIgnored > 0 ? " (" + wrongIgnored + " wrong ignored!)" : "";
                    String stampNote = stamped ? " [2x STAMP!]" : "";
                    String haulTag = endlessMode ? (endlessWaveHauled + "/" + endlessWaveQuota) : (transportedTrash + "/" + quota);
                    popups.add(new FloatingText("+" + hauled + " HAULED!" + stampNote + " (" + haulTag + ")", 610, Math.max(80, (int) forkliftY), stamped ? Color.YELLOW : (hauled > 0 ? Color.GREEN : Color.ORANGE)));
                    lastFeedback = "Forklift hauled +" + hauled + " valid units" + stampNote + wrongNote + "! Returning empty " + activeHaulBay.getType().name() + " bin...";
                    forkliftState = ForkliftState.RETURN_EMPTY_BIN;
                }
            }
            case RETURN_EMPTY_BIN -> {
                double[] approach = getForkliftBayApproach(activeHaulBay);
                if (driveForkliftWithPathfinding(approach[0], approach[1], fkSpeed, true)) {
                    activeHaulBay.setBeingHauled(false);
                    activeHaulBay = findNextFullBin();
                    if (activeHaulBay != null) {
                        forkliftState = ForkliftState.TO_FULL_BIN;
                    } else {
                        forkliftState = ForkliftState.RETURN_HOME;
                    }
                }
            }
            case RETURN_HOME -> {
                if (driveForkliftWithPathfinding(forkliftHomeX, forkliftHomeY, fkSpeed, true)) {
                    forkliftFacingLeft = false;
                    forkliftState = ForkliftState.IDLE;
                }
            }
        }
    }

    private boolean driveForkliftWithPathfinding(double tx, double ty, double speed, boolean avoidObstacles) {
        double directDist = Math.hypot(tx - this.forkliftX, ty - this.forkliftY);
        if (directDist <= speed + 4) {
            this.forkliftX = tx;
            this.forkliftY = ty;
            return true;
        }

        double waypointX = tx;
        double waypointY = ty;

        if (avoidObstacles && this.forkliftX < 820 && isForkliftLineBlocked(this.forkliftX, this.forkliftY, tx, ty)) {
            double[] bfsWp = computeForkliftBfsWaypoint(Math.min(820, tx), ty);
            if (bfsWp != null) {
                waypointX = bfsWp[0];
                waypointY = bfsWp[1];
            }
        }

        double dx = waypointX - this.forkliftX;
        double dy = waypointY - this.forkliftY;
        if (Math.abs(dx) > 1.2) {
            this.forkliftFacingLeft = (dx < 0);
        }

        double baseAng = Math.atan2(dy, dx);
        double[] angles = {
                0, 0.35, -0.35, 0.70, -0.70, 1.05, -1.05,
                1.40, -1.40, 1.75, -1.75, 2.15, -2.15
        };
        for (double off : angles) {
            double ang = baseAng + off;
            double nx = this.forkliftX + Math.cos(ang) * speed;
            double ny = Math.max(55, Math.min(435, this.forkliftY + Math.sin(ang) * speed));
            if (!avoidObstacles || !isForkliftBlocked(nx, ny)) {
                this.forkliftX = nx;
                this.forkliftY = ny;
                return false;
            }
        }
        return false;
    }

    private boolean isForkliftBlocked(double fx, double fy) {
        if (fx > 830) return false;

        double cx = fx + 46;
        double cy = fy + 36;
        double r = 24;

        boolean horizontal = Math.abs(beltEndX - beltStartX) >= Math.abs(beltEndY - beltStartY);
        if (horizontal) {
            double minX = Math.min(beltStartX, beltEndX) - 6;
            double maxX = Math.max(beltStartX, beltEndX) + 50;
            if (circleIntersectsRect(cx, cy, r, minX, beltStartY - 8, maxX - minX, 56)) return true;
        } else {
            double minY = Math.min(beltStartY, beltEndY) - 6;
            double maxY = Math.max(beltStartY, beltEndY) + 50;
            if (circleIntersectsRect(cx, cy, r, beltStartX - 8, minY, 56, maxY - minY)) return true;
        }

        if (circleIntersectsRect(cx, cy, r, beltEndX - 14, beltEndY - 10, 74, 66)) return true;

        for (WorkStation ws : stations) {
            if (circleIntersectsRect(cx, cy, r, ws.getX() + 6, ws.getY() + 8, 72, 54)) return true;
        }

        for (StorageBay bay : bays.values()) {
            if (!bay.isBeingHauled()) {
                if (bay == activeHaulBay && (forkliftState == ForkliftState.TO_FULL_BIN || forkliftState == ForkliftState.RETURN_EMPTY_BIN)) {
                    if (circleIntersectsRect(cx, cy, 12, bay.getX() + 14, bay.getY() + 16, 60, 44)) return true;
                } else {
                    if (circleIntersectsRect(cx, cy, r, bay.getX() + 4, bay.getY() + 8, 80, 58)) return true;
                }
            }
        }
        return false;
    }

    private boolean isForkliftLineBlocked(double x1, double y1, double x2, double y2) {
        double dist = Math.hypot(x2 - x1, y2 - y1);
        int steps = Math.max(2, (int) (dist / 16.0));
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            if (isForkliftBlocked(x1 + (x2 - x1) * t, y1 + (y2 - y1) * t)) return true;
        }
        return false;
    }

    private double[] computeForkliftBfsWaypoint(double targetX, double targetY) {
        int cols = 45, rows = 26, cell = 20;
        int sCol = Math.max(1, Math.min(cols - 2, (int) (this.forkliftX / cell)));
        int sRow = Math.max(2, Math.min(rows - 2, (int) (this.forkliftY / cell)));
        int gCol = Math.max(1, Math.min(cols - 2, (int) (targetX / cell)));
        int gRow = Math.max(2, Math.min(rows - 2, (int) (targetY / cell)));
        if (sCol == gCol && sRow == gRow) return null;

        boolean[][] vis = new boolean[rows][cols];
        int[][] pR = new int[rows][cols];
        int[][] pC = new int[rows][cols];
        Queue<int[]> q = new ArrayDeque<>();
        q.add(new int[]{ sRow, sCol });
        vis[sRow][sCol] = true;

        int[] dR = { -1, 1, 0, 0 };
        int[] dC = { 0, 0, -1, 1 };
        int bR = sRow, bC = sCol;
        double bDist = Double.MAX_VALUE;

        while (!q.isEmpty()) {
            int[] curr = q.poll();
            int r = curr[0], c = curr[1];
            if (r == gRow && c == gCol) { bR = r; bC = c; break; }
            double d = Math.hypot(c - gCol, r - gRow);
            if (!(r == sRow && c == sCol) && d < bDist) { bDist = d; bR = r; bC = c; }

            for (int i = 0; i < 4; i++) {
                int nr = r + dR[i], nc = c + dC[i];
                if (nr < 2 || nr >= rows - 1 || nc < 1 || nc >= cols - 1 || vis[nr][nc]) continue;
                if (isForkliftBlocked(nc * cell, nr * cell)) continue;
                vis[nr][nc] = true;
                pR[nr][nc] = r;
                pC[nr][nc] = c;
                q.add(new int[]{ nr, nc });
            }
        }

        int trR = bR, trC = bC, stepR = trR, stepC = trC;
        while (!(trR == sRow && trC == sCol)) {
            int pr = pR[trR][trC], pc = pC[trR][trC];
            if (pr == sRow && pc == sCol) break;
            stepR = trR; stepC = trC;
            trR = pr; trC = pc;
        }
        return new double[]{ stepC * cell, stepR * cell };
    }

    private StorageBay findNextFullBin() {
        StorageBay best = null;
        for (StorageBay bay : bays.values()) {
            if (bay.isReadyToHaul() && !bay.isBeingHauled()) {
                if (best == null || (bay.isFull() && !best.isFull())
                        || (bay.isFull() == best.isFull() && bay.getFillLevel() > best.getFillLevel())) {
                    best = bay;
                }
            }
        }
        return best;
    }

    private boolean tryLoadItemIntoStation(WasteItem item, WorkStation station) {
        if (station.isBroken()) {
            popups.add(new FloatingText("MACHINE BROKEN! [REPAIR]", station.getX() - 15, station.getY() - 12, Color.RED));
            lastFeedback = station.getType().getLabel() + " is BROKEN! Walk up empty-handed & press [SPACE/Click] to Repair!";
            return false;
        }
        StationType req = item.getRequiredStation();
        item.armSmoothTransition();
        if (req == station.getType()) {
            station.placeItem(item);
            popups.add(new FloatingText("LOADED " + station.getType().name(), station.getX(), station.getY() - 10, Color.CYAN));
            lastFeedback = "Placed " + item.getDisplayTag() + " in " + station.getType().getLabel() + "!";
            return true;
        } else {
            station.placeWrongItem(item);
            popups.add(new FloatingText("WRONG ITEM LOADING...", station.getX() - 15, station.getY() - 12, Color.ORANGE));
            lastFeedback = "WARNING: " + item.getDisplayTag() + " does not belong in " + station.getType().getLabel() + "!";
            return true;
        }
    }

    private void movePlayerWithCollisions(Player actor, double moveDx, double moveDy) {
        double oldX = actor.getX();
        double oldY = actor.getY();

        if (isPointBlocked(oldX, oldY, 15)) {
            nudgePlayerOutOfObstacles(actor);
            oldX = actor.getX();
            oldY = actor.getY();
        }

        actor.move(moveDx, moveDy, 30, 865, 68, 465);
        double targetX = actor.getX();
        double targetY = actor.getY();

        double finalX = oldX;
        double finalY = oldY;

        if (!isPointBlocked(targetX, oldY, 15)) {
            finalX = targetX;
        }
        if (!isPointBlocked(finalX, targetY, 15)) {
            finalY = targetY;
        }

        actor.setCoordinates(finalX, finalY);
    }

    private void nudgePlayerOutOfObstacles() {
        nudgePlayerOutOfObstacles(player);
        nudgePlayerOutOfObstacles(player2);
    }

    private void nudgePlayerOutOfObstacles(Player actor) {
        double px = actor.getX();
        double py = actor.getY();
        for (int r = 15; r <= 150; r += 15) {
            for (int a = 0; a < 8; a++) {
                double ang = a * (Math.PI / 4.0);
                double nx = Math.max(40, Math.min(735, px + Math.cos(ang) * r));
                double ny = Math.max(75, Math.min(435, py + Math.sin(ang) * r));
                if (!isPointBlocked(nx, ny, 16)) {
                    actor.setCoordinates(nx, ny);
                    return;
                }
            }
        }
    }

    public boolean isPointBlocked(double cx, double cy, double radius) {
        boolean horizontal = Math.abs(beltEndX - beltStartX) >= Math.abs(beltEndY - beltStartY);
        if (horizontal) {
            double minX = Math.min(beltStartX, beltEndX) - 6;
            double maxX = Math.max(beltStartX, beltEndX) + 50;
            double minY = beltStartY - 8;
            double maxY = beltStartY + 48;
            if (circleIntersectsRect(cx, cy, radius, minX, minY, maxX - minX, maxY - minY)) return true;
        } else {
            double minX = beltStartX - 8;
            double maxX = beltStartX + 48;
            double minY = Math.min(beltStartY, beltEndY) - 6;
            double maxY = Math.max(beltStartY, beltEndY) + 50;
            if (circleIntersectsRect(cx, cy, radius, minX, minY, maxX - minX, maxY - minY)) return true;
        }

        if (circleIntersectsRect(cx, cy, radius, beltEndX - 14, beltEndY - 10, 74, 66)) return true;

        for (WorkStation ws : stations) {
            if (circleIntersectsRect(cx, cy, radius, ws.getX() + 4, ws.getY() + 6, 76, 62)) return true;
        }

        if (forkliftState == ForkliftState.IDLE) {
            if (circleIntersectsRect(cx, cy, radius, forkliftX + 6, forkliftY + 8, 80, 58)) return true;
        }

        for (StorageBay bay : bays.values()) {
            if (!bay.isBeingHauled() && circleIntersectsRect(cx, cy, radius, bay.getX() + 4, bay.getY() + 8, 80, 60)) {
                return true;
            }
        }

        return false;
    }

    private boolean circleIntersectsRect(double cx, double cy, double r, double rx, double ry, double rw, double rh) {
        double closestX = Math.max(rx, Math.min(cx, rx + rw));
        double closestY = Math.max(ry, Math.min(cy, ry + rh));
        return Math.hypot(cx - closestX, cy - closestY) < r;
    }

    public boolean canPlaceHeldItemDirectly() {
        return canPlaceHeldItemDirectly(player);
    }

    public boolean canPlaceHeldItemDirectly(Player actor) {
        WasteItem held = actor.getHeldItem();
        if (held == null) return false;
        StorageBay nearBay = getNearbyBay(actor, 96);
        if (nearBay != null && !nearBay.isBeingHauled()) return true;
        WorkStation nearStation = getNearbyStation(actor, 92);
        if (nearStation == null || nearStation.isBroken()) return false;
        return nearStation.isEmpty() || (nearStation.isReadyToSwap() && held.getRequiredStation() != null);
    }

    public void throwHeldItem(float chargeRatio) {
        throwHeldItem(player, chargeRatio);
    }

    public void throwHeldItem(Player actor, float chargeRatio) {
        if (inLockerRoom || gameOver || gameWon || shiftVictoryPending) return;
        WasteItem held = actor.getHeldItem();
        if (held == null) return;

        double px = actor.getX();
        double py = actor.getY();
        actor.setHeldItem(null);
        held.setPosition(Math.max(20.0, Math.min(833.0, px - 23.0)), Math.max(54.0, Math.min(438.0, py - 23.0)));

        double speed = 8.5 + (Math.max(0f, Math.min(1f, chargeRatio)) * 11.0);
        held.launch(actor.getThrowDx() * speed, actor.getThrowDy() * speed);
        thrownItems.add(held);

        String tag = (chargeRatio >= 0.7f) ? "POWER THROW!" : "THROW!";
        popups.add(new FloatingText(tag, px - 25, py - 28, chargeRatio >= 0.7f ? Color.ORANGE : Color.WHITE));
        lastFeedback = "Threw " + held.getDisplayTag() + "! (Note: Bins require walk-up drop-off!)";
    }

    public void quickThrowHeldItem(Player actor) {
        if (inLockerRoom || gameOver || gameWon || shiftVictoryPending) return;
        WasteItem held = actor.getHeldItem();
        if (held == null) return;

        double px = actor.getX();
        double py = actor.getY();
        actor.setHeldItem(null);
        held.setPosition(Math.max(20.0, Math.min(833.0, px - 23.0)), Math.max(54.0, Math.min(438.0, py - 23.0)));

        held.launchFlat(actor.getThrowDx() * 6.8, actor.getThrowDy() * 6.8);
        thrownItems.add(held);

        popups.add(new FloatingText("TOSS!", px - 20, py - 28, Color.WHITE));
        lastFeedback = "Tossed " + held.getDisplayTag() + "! Hold Action for a long curved throw.";
    }

    public void interact() {
        interact(player);
    }

    public void interact(Player actor) {
        if (inLockerRoom || gameOver || gameWon || shiftVictoryPending) return;

        double px = actor.getX();
        double py = actor.getY();
        WasteItem held = actor.getHeldItem();

        if (held != null) {
            if (held.isPowerUp()) {
                if (tryActivateHeldPowerUp(actor, held)) {
                    return;
                }
                quickThrowHeldItem(actor);
                return;
            }

            StorageBay nearBay = getNearbyBay(actor, 96);
            if (nearBay != null && !nearBay.isBeingHauled()) {
                handleRoute(held, nearBay);
                actor.setHeldItem(null);
                return;
            }

            WorkStation nearStation = getNearbyStation(actor, 92);
            if (nearStation != null && nearStation.isEmpty()) {
                if (tryLoadItemIntoStation(held, nearStation)) {
                    actor.setHeldItem(null);
                }
                return;
            }
            if (nearStation != null && nearStation.isReadyToSwap() && held.getRequiredStation() != null) {
                WasteItem finished = nearStation.removeItem();
                if (tryLoadItemIntoStation(held, nearStation)) {
                    actor.setHeldItem(finished);
                    if (finished != null) {
                        popups.add(new FloatingText("SWAPPED: " + finished.getDisplayTag(),
                                px - 38, py - 28, Color.GREEN));
                        lastFeedback = "Swapped " + held.getDisplayTag() + " in & grabbed processed "
                                + finished.getDisplayTag() + "!";
                    }
                } else if (finished != null) {
                    nearStation.placeItem(finished);
                }
                return;
            }

            quickThrowHeldItem(actor);
            return;
        }

        WasteItem closestFloor = null;
        double bestFloorDist = FLOOR_GRAB_RANGE;
        for (WasteItem item : thrownItems) {
            if (!item.isAirborne() && item.canBePickedUp()) {
                double ix = item.getX() + 23;
                double iy = item.getY() + 23;
                double dist = Math.hypot(ix - px, iy - py);
                if (dist < bestFloorDist && actor.isFacingTarget(ix, iy, 0.45)) {
                    bestFloorDist = dist;
                    closestFloor = item;
                }
            }
        }
        if (closestFloor != null) {
            thrownItems.remove(closestFloor);
            closestFloor.armSmoothTransition();
            closestFloor.stopProjectile();
            closestFloor.clearPickupCooldown();
            actor.setHeldItem(closestFloor);
            popups.add(new FloatingText("Picked up: " + closestFloor.getDisplayTag(), px - 35, py - 28, Color.YELLOW));
            lastFeedback = "Picked up " + closestFloor.getDisplayTag() + " off the floor!";
            return;
        }

        if (isNearForklift(actor, 92) && hasAnyFullBin()) {
            tryDispatchForklift();
            return;
        }

        WorkStation nearStation = getNearbyStation(actor, 92);
        if (nearStation != null && nearStation.isFinished()) {
            WasteItem item = nearStation.removeItem();
            actor.setHeldItem(item);
            popups.add(new FloatingText("Picked up: " + item.getDisplayTag(), px - 35, py - 28, Color.YELLOW));
            lastFeedback = "Picked up processed " + item.getDisplayTag() + "! Walk to the matching Bin to drop off.";
            return;
        }

        WasteItem closestBelt = null;
        double bestBeltDist = BELT_GRAB_RANGE;
        for (WasteItem item : beltItems) {
            double ix = item.getX() + 23;
            double iy = item.getY() + 23;
            double dist = Math.hypot(ix - px, iy - py);
            if (dist < bestBeltDist && actor.isFacingTarget(ix, iy, 0.45)) {
                bestBeltDist = dist;
                closestBelt = item;
            }
        }
        if (closestBelt != null) {
            beltItems.remove(closestBelt);
            closestBelt.armSmoothTransition();
            closestBelt.clearSpawnDrop();
            actor.setHeldItem(closestBelt);
            popups.add(new FloatingText("Picked up: " + closestBelt.getDisplayTag(), px - 35, py - 28, Color.YELLOW));
            lastFeedback = "Picked up " + closestBelt.getDisplayTag() + "! Throw into Machines or walk to Bins!";
            return;
        }

        if (isNearForklift(actor, 92)) {
            tryDispatchForklift();
        }
    }

    public void actionKeyF() {
        interact();
    }

    public BinType getClosestBayType(double py) {
        if (py < 155) return BinType.BIODEGRADABLE;
        if (py < 250) return BinType.RECYCLABLE;
        if (py < 345) return BinType.RESIDUAL;
        return BinType.HAZARDOUS;
    }

    private void handleRoute(WasteItem item, StorageBay bay) {
        try {
            bay.accept(item);
            int mult = getCurrentLevel().getLevelNumber();

            if (item.getTargetBin() == bay.getType()) {
                double scoreMult = (endlessMode && endlessModifier == EndlessModifier.TURBO_BELT) ? 1.5 : 1.0;
                if (item.isPersonallyProcessed()) {
                    int pts = (int) Math.round((10 * mult) * 4 * scoreMult);
                    player.addScore(pts, 15);
                    popups.add(new FloatingText("+" + pts + " (4x HAUL VALUE!)", bay.getX() - 25, bay.getY() - 10, Color.GREEN));
                    lastFeedback = "PERSONALLY PROCESSED! Counts as 4x Haul Value in " + bay.getType().name() + "!";
                } else {
                    int pts = (int) Math.round((10 * mult) * scoreMult);
                    player.addScore(pts);
                    popups.add(new FloatingText("+" + pts + " SORTED (1x)", bay.getX() - 10, bay.getY() - 10, Color.CYAN));
                    lastFeedback = "Sorted " + item.getDisplayTag() + " into " + bay.getType().name() + " (1x Haul Value).";
                }
                if (endlessMode) {
                    cleanSortsTowardDrop++;
                    if (cleanSortsTowardDrop >= 10) {
                        cleanSortsTowardDrop = 0;
                        queueRandomAndrewPowerUp();
                    }
                }
            } else {
                player.applyPenalty(item.getPenalty());
                screenShake = 12;
                String err = item.getDisplayTag() + " -> " + bay.getType().name() + ": " + item.getExplanation();
                popups.add(new FloatingText("-" + item.getPenalty() + "% WRONG BIN! (0x HAUL)", bay.getX() - 25, bay.getY() - 10, Color.RED));
                lastFeedback = "WRONG BIN (-" + item.getPenalty() + "%): Takes up 1 bin slot, but yields 0 Haul when transported!";
                mistakeLog.add(err);
            }
        } catch (BinFullException e) {
            player.applyPenalty(5);
            screenShake = 10;
            popups.add(new FloatingText("BIN FULL! -5%", bay.getX() - 10, bay.getY() - 10, Color.ORANGE));
            lastFeedback = "OVERFLOW (-5%): Bin full! Wake up the Forklift driver to haul full bins!";
            mistakeLog.add(e.getMessage());
        }
    }

    public StorageBay getNearbyBay(Player actor, double maxDist) {
        StorageBay best = null;
        double bestDist = maxDist;
        for (StorageBay bay : bays.values()) {
            if (bay.isBeingHauled()) continue;
            double bx = bay.getX() + 44;
            double by = bay.getY() + 36;
            double dist = Math.hypot(bx - actor.getX(), by - actor.getY());
            if (dist < bestDist && actor.isFacingTarget(bx, by, 0.45)) {
                bestDist = dist;
                best = bay;
            }
        }
        return best;
    }

    public WorkStation getNearbyStation(Player actor, double maxDist) {
        WorkStation best = null;
        double bestDist = maxDist;
        for (WorkStation ws : stations) {
            double sx = ws.getX() + 42;
            double sy = ws.getY() + 36;
            double dist = Math.hypot(sx - actor.getX(), sy - actor.getY());
            if (dist < bestDist && actor.isFacingTarget(sx, sy, 0.45)) {
                bestDist = dist;
                best = ws;
            }
        }
        return best;
    }

    public boolean isNearForklift(Player actor, double maxDist) {
        return isNearForklift(actor.getX(), actor.getY(), maxDist)
                && actor.isFacingTarget(forkliftX + 46, forkliftY + 36, 0.45);
    }

    public StorageBay getNearbyBay(double x, double y, double maxDist) {
        StorageBay best = null;
        double bestDist = maxDist;
        for (StorageBay bay : bays.values()) {
            if (bay.isBeingHauled()) continue;
            double dist = Math.hypot((bay.getX() + 44) - x, (bay.getY() + 36) - y);
            if (dist < bestDist) {
                bestDist = dist;
                best = bay;
            }
        }
        return best;
    }

    public WorkStation getNearbyStation(double x, double y, double maxDist) {
        WorkStation best = null;
        double bestDist = maxDist;
        for (WorkStation ws : stations) {
            double dist = Math.hypot((ws.getX() + 42) - x, (ws.getY() + 36) - y);
            if (dist < bestDist) {
                bestDist = dist;
                best = ws;
            }
        }
        return best;
    }

    public boolean isNearForklift(double x, double y, double maxDist) {
        return Math.hypot((forkliftX + 46) - x, (forkliftY + 36) - y) <= maxDist;
    }

    public boolean hasAnyFullBin() {
        for (StorageBay bay : bays.values()) {
            if (bay.isReadyToHaul() && !bay.isBeingHauled()) return true;
        }
        return false;
    }

    public boolean tryDispatchForklift() {
        if (forkliftState != ForkliftState.IDLE) {
            lastFeedback = "Forklift is already hauling bins!";
            return false;
        }
        StorageBay nextReady = findNextFullBin();
        if (nextReady == null) {
            popups.add(new FloatingText("NEED 4+ IN A BIN!", (int) forkliftX, (int) forkliftY - 12, Color.ORANGE));
            lastFeedback = "Forklift Driver Sleeping: Put at least 4 items in a bin before waking him!";
            return false;
        }

        this.activeHaulBay = nextReady;
        this.forkliftState = ForkliftState.TO_FULL_BIN;
        popups.add(new FloatingText("DRIVER AWAKE! HAULING!", (int) forkliftX - 15, (int) forkliftY - 12, Color.CYAN));
        lastFeedback = "Forklift driver woke up! En route to haul " + nextReady.getType().name()
                + " bin (" + nextReady.getFillLevel() + "/" + nextReady.getCapacity() + ")!";
        return true;
    }

    public void selectLevel(int index) {
        int clamped = Math.max(0, Math.min(levels.size() - 1, Math.min(maxUnlockedLevel, index)));
        this.currentLevelIndex = clamped;
        this.endlessMode = false;
        this.endlessElapsedTicks = 0;
        this.endlessBreakLeadTicks = 0;
        this.endlessBreakTicks = 0;
        this.endlessBreakJustStarted = false;
        this.endlessNextWaveReady = false;
        this.beltSpeedScale = 1.0;
        this.endlessFloorDecay.clear();
        this.newEndlessRecord = false;
        this.activeRun = true;
        this.transportedTrash = 0;
        this.screenShake = 0;
        this.shiftTimerTicks = SHIFT_DURATION_TICKS;
        this.spawnTimer = 0;
        this.beltItems.clear();
        this.thrownItems.clear();
        this.popups.clear();
        this.mistakeLog.clear();
        this.stations.forEach(ws -> { ws.clear(); ws.repairFull(); });
        this.bays.values().forEach(StorageBay::empty);
        this.cleanerBot.reset();
        this.player.setHeldItem(null);
        this.player.clearPendingCredits();
        this.player.getComplianceMeter().reset(100);
        this.player.getStreakMeter().reset(0);
        this.shiftVictoryPending = false;
        this.gameOver = false;
        this.gameWon = false;
        this.shop.applyPendingUpgrades(player, cleanerBot, bays.values());
        resetPowerUpShiftState(true);
        applyStageLayout();
        prepareTutorialSpawnQueue();
        this.player.resetPosition(coopMode ? 365 : 400, 260);
        this.player2.setSpeedMultiplier(this.player.getSpeedMultiplier());
        this.player2.resetPosition(445, 260);
        nudgePlayerOutOfObstacles();
        model.save.SaveManager.save(this);
        this.lastFeedback = "Deployed to " + getCurrentLevel().getTitle() + "! Complete quota before 5:00 expires!";
    }

    private void triggerEndlessGameOver(String reason) {
        gameOver = true;
        endlessBreakLeadTicks = 0;
        endlessBreakTicks = 0;
        endlessBreakJustStarted = false;
        endlessNextWaveReady = false;
        endlessFloorDecay.clear();
        if (reason != null && !reason.isEmpty()) {
            mistakeLog.add(reason);
        }
        lastEarnedShiftCredits = player.bankPendingCredits();
        newEndlessRecord = false;
        if (player.getScore() > bestEndlessScore) {
            bestEndlessScore = player.getScore();
            newEndlessRecord = true;
        }
        if (transportedTrash > bestEndlessHaul) {
            bestEndlessHaul = transportedTrash;
        }
        int reachedWave = Math.max(1, endlessWave);
        if (reachedWave > bestEndlessWave) {
            bestEndlessWave = reachedWave;
        }
        model.save.SaveManager.save(this);
        lastFeedback = "ENDLESS OVER (Wave " + endlessWave + ")! Score: " + player.getScore() + " | Earned +$" + lastEarnedShiftCredits + "!";
    }

    public int exitEndlessAbruptly() {
        if (!endlessMode) return 0;
        int earned = player.bankPendingCredits();
        lastEarnedShiftCredits = earned;
        endlessMode = false;
        endlessBreakLeadTicks = 0;
        endlessBreakTicks = 0;
        endlessBreakJustStarted = false;
        endlessNextWaveReady = false;
        endlessFloorDecay.clear();
        beltItems.clear();
        thrownItems.clear();
        player.setHeldItem(null);
        player2.setHeldItem(null);
        resetPowerUpShiftState(false);
        if (earned > 0) {
            model.save.SaveManager.save(this);
        }
        return earned;
    }

    public void startEndlessOvertime() {
        this.currentLevelIndex = levels.size() - 1;
        this.endlessMode = true;
        this.endlessElapsedTicks = 0;
        this.endlessWave = 1;
        this.endlessWaveQuota = 16;
        this.endlessWaveHauled = 0;
        this.endlessBreakLeadTicks = 0;
        this.endlessBreakTicks = 0;
        this.endlessBreakJustStarted = false;
        this.endlessNextWaveReady = false;
        this.endlessLayoutVariant = 4;
        this.endlessModifier = EndlessModifier.STANDARD;
        this.beltSpeedScale = 1.0;
        this.endlessFloorDecay.clear();
        this.newEndlessRecord = false;
        this.activeRun = true;
        this.transportedTrash = 0;
        this.lastEarnedShiftCredits = 0;
        this.screenShake = 0;
        this.shiftTimerTicks = ENDLESS_WAVE_TICKS;
        this.spawnTimer = 0;
        this.beltItems.clear();
        this.thrownItems.clear();
        this.popups.clear();
        this.mistakeLog.clear();
        this.tutorialSpawnQueue.clear();
        this.stations.forEach(ws -> { ws.clear(); ws.repairFull(); });
        this.bays.values().forEach(StorageBay::empty);
        this.cleanerBot.reset();
        this.player.setHeldItem(null);
        this.player.resetScore();
        this.player.clearPendingCredits();
        this.player.getComplianceMeter().reset(100);
        this.player.getStreakMeter().reset(0);
        this.shiftVictoryPending = false;
        this.gameOver = false;
        this.gameWon = false;
        this.shop.applyPendingUpgrades(player, cleanerBot, bays.values());
        resetPowerUpShiftState(true);
        applyStageLayout();
        this.player.resetPosition(coopMode ? 365 : 400, 260);
        this.player2.setHeldItem(null);
        this.player2.setSpeedMultiplier(this.player.getSpeedMultiplier());
        this.player2.resetPosition(445, 260);
        nudgePlayerOutOfObstacles();
        this.lastFeedback = "ENDLESS WAVE 1! Haul " + endlessWaveQuota + " items in 1:30. Don't let floor trash rot!";
    }

    public void skipEndlessBreak() {
        if (endlessMode && endlessBreakTicks > 0) {
            if (forkliftState == ForkliftState.IDLE) {
                endlessBreakTicks = 0;
                endlessNextWaveReady = true;
            } else {
                endlessBreakTicks = 1;
            }
        }
    }

    public void advanceToNextEndlessWave() {
        if (!endlessMode) return;
        Map<StationType, Integer> savedStationHp = new EnumMap<>(StationType.class);
        for (WorkStation ws : stations) {
            savedStationHp.put(ws.getType(), ws.getHealth());
        }
        Set<BinType> savedStampedBays = EnumSet.noneOf(BinType.class);
        for (StorageBay bay : bays.values()) {
            if (bay.isDoubleHaulStamped()) savedStampedBays.add(bay.getType());
        }
        int savedBotOverdrive = cleanerBot.getOverdriveTicks();

        // Preserve all floor power-ups (and any power-ups held by P1/P2) into the next wave!
        List<PowerUpItem> savedFloorPowerUps = new ArrayList<>();
        for (WasteItem wi : thrownItems) {
            if (wi.isPowerUp() && wi instanceof PowerUpItem pui) {
                pui.stopProjectile();
                pui.clearPickupCooldown();
                pui.clearVisualEase();
                savedFloorPowerUps.add(pui);
            }
        }
        WasteItem p1HeldPUp = (player.getHeldItem() != null && player.getHeldItem().isPowerUp()) ? player.getHeldItem() : null;
        WasteItem p2HeldPUp = (player2.getHeldItem() != null && player2.getHeldItem().isPowerUp()) ? player2.getHeldItem() : null;

        endlessWave++;
        endlessWaveQuota = 16 + (endlessWave - 1) * 8;
        endlessWaveHauled = 0;
        endlessBreakLeadTicks = 0;
        endlessBreakTicks = 0;
        endlessBreakJustStarted = false;
        endlessNextWaveReady = false;
        shiftTimerTicks = ENDLESS_WAVE_TICKS;
        beltSpeedScale = 0.0;
        spawnTimer = 0;
        screenShake = 0;
        beltItems.clear();
        thrownItems.clear();
        endlessFloorDecay.clear();
        popups.clear();
        bays.values().forEach(StorageBay::empty);
        for (BinType bt : savedStampedBays) {
            StorageBay b = bays.get(bt);
            if (b != null) b.applyDoubleHaulStamp();
        }
        cleanerBot.reset();
        if (savedBotOverdrive > 0) {
            cleanerBot.activateOverdrive(savedBotOverdrive);
        }
        player.setHeldItem(null);
        player2.setHeldItem(null);

        Random rng = new Random();
        int nextLayout = endlessLayoutVariant;
        while (nextLayout == endlessLayoutVariant) {
            nextLayout = rng.nextInt(8);
        }
        endlessLayoutVariant = nextLayout;

        EndlessModifier[] mods = EndlessModifier.values();
        EndlessModifier nextMod = mods[1 + rng.nextInt(mods.length - 1)];
        if (nextMod == endlessModifier) {
            nextMod = mods[1 + ((nextMod.ordinal()) % (mods.length - 1))];
        }
        endlessModifier = nextMod;

        applyStageLayout();
        for (WorkStation ws : stations) {
            Integer prevHp = savedStationHp.get(ws.getType());
            if (prevHp != null && prevHp < ws.getMaxHealth()) {
                ws.damageMachine(ws.getMaxHealth() - prevHp);
            }
        }

        player.resetPosition(coopMode ? 365 : 400, 260);
        player2.resetPosition(445, 260);
        nudgePlayerOutOfObstacles();

        if (p1HeldPUp != null) {
            p1HeldPUp.stopProjectile();
            player.setHeldItem(p1HeldPUp);
            p1HeldPUp.clearVisualEase();
        }
        if (p2HeldPUp != null) {
            p2HeldPUp.stopProjectile();
            player2.setHeldItem(p2HeldPUp);
            p2HeldPUp.clearVisualEase();
        }

        // Respawn every floor power-up on safe, spaced open tiles in the new layout
        List<double[]> occupiedSpots = new ArrayList<>();
        for (PowerUpItem pui : savedFloorPowerUps) {
            double[] spot = findSafeRespawnSpot(occupiedSpots);
            occupiedSpots.add(spot);
            pui.setPosition(spot[0] - 23.0, spot[1] - 23.0);
            pui.clearVisualEase();
            thrownItems.add(pui);
        }

        lastFeedback = "WAVE " + endlessWave + " (" + endlessModifier.label + "): " + endlessModifier.description;
    }

    private double[] findSafeRespawnSpot(List<double[]> occupied) {
        double anchorX = player.getX();
        double anchorY = player.getY();
        double[] radii = { 58, 86, 114, 146, 180, 218, 260 };
        for (double r : radii) {
            for (int a = 0; a < 16; a++) {
                double ang = a * (Math.PI * 2.0 / 16.0);
                double cx = anchorX + Math.cos(ang) * r;
                double cy = anchorY + Math.sin(ang) * r;
                if (cx < 72 || cx > 780 || cy < 96 || cy > 426) continue;
                if (isPointBlocked(cx, cy, 20)) continue;
                if (Math.hypot(cx - player.getX(), cy - player.getY()) < 38) continue;
                if (coopMode && Math.hypot(cx - player2.getX(), cy - player2.getY()) < 38) continue;
                boolean overlapsOther = false;
                for (double[] other : occupied) {
                    if (Math.hypot(cx - other[0], cy - other[1]) < 44) {
                        overlapsOther = true;
                        break;
                    }
                }
                if (!overlapsOther) return new double[]{ cx, cy };
            }
        }
        for (double y = 110; y <= 410; y += 34) {
            for (double x = 90; x <= 750; x += 38) {
                if (!isPointBlocked(x, y, 20)) return new double[]{ x, y };
            }
        }
        return new double[]{ Math.max(80, Math.min(760, anchorX)), Math.max(100, Math.min(410, anchorY)) };
    }

    public void applyStageLayout() {
        FacilityLevel lvl = getCurrentLevel();
        FacilityLevel layoutSrc = endlessMode ? levels.get(8 + (Math.abs(endlessLayoutVariant) % 8)) : lvl;
        int[] st = layoutSrc.getStageLayout();
        int activeStationLv = shop.getStationLevel();
        stations.clear();
        if (lvl.isStationUnlocked(StationType.WASHER)) {
            WorkStation ws = new WorkStation(StationType.WASHER, st[0], st[1]);
            ws.setUpgradeLevel(activeStationLv);
            stations.add(ws);
        }
        if (lvl.isStationUnlocked(StationType.DISMANTLER)) {
            WorkStation ws = new WorkStation(StationType.DISMANTLER, st[2], st[3]);
            ws.setUpgradeLevel(activeStationLv);
            stations.add(ws);
        }
        if (lvl.isStationUnlocked(StationType.NEUTRALIZER)) {
            WorkStation ws = new WorkStation(StationType.NEUTRALIZER, st[4], st[5]);
            ws.setUpgradeLevel(activeStationLv);
            stations.add(ws);
        }
        this.forkliftHomeX = st[6];
        this.forkliftHomeY = st[7];
        this.forkliftX = forkliftHomeX;
        this.forkliftY = forkliftHomeY;
        this.forkliftState = ForkliftState.IDLE;
        this.activeHaulBay = null;
        this.carryingFullBin = false;
        this.forkliftFacingLeft = false;

        int[] belt = layoutSrc.getBeltLayout();
        this.beltStartX = belt[0];
        this.beltStartY = belt[1];
        this.beltEndX = belt[2];
        this.beltEndY = belt[3];

        int[] bayCoords = layoutSrc.getBayLayout();
        BinType[] types = BinType.values();
        for (int i = 0; i < types.length; i++) {
            StorageBay b = bays.get(types[i]);
            if (b != null) {
                b.setBeingHauled(false);
                b.setPosition(bayCoords[i * 2], bayCoords[i * 2 + 1]);
            }
        }
    }

    private void prepareTutorialSpawnQueue() {
        tutorialSpawnQueue.clear();
        int lvlNum = getCurrentLevel().getLevelNumber();
        if (lvlNum == 1 && !tutSortingDone) {
            tutorialSpawnQueue.add(new model.item.BananaPeel(beltStartX, beltStartY, 1));
            tutorialSpawnQueue.add(new model.item.AluminumCan(beltStartX, beltStartY, 1));
            tutorialSpawnQueue.add(new model.item.SachetWrapper(beltStartX, beltStartY, 1));
            tutorialSpawnQueue.add(new model.item.MedicalSyringe(beltStartX, beltStartY, 1));
            spawnTimer = 115;
        } else if (lvlNum == FacilityLevel.DISMANTLER_UNLOCK_LEVEL && !tutDismantlerDone) {
            tutorialSpawnQueue.add(new model.item.BrokenPhone(beltStartX, beltStartY, 1, false));
            spawnTimer = 115;
        } else if (lvlNum == FacilityLevel.WASHER_UNLOCK_LEVEL && !tutWasherDone) {
            tutorialSpawnQueue.add(new model.item.PlasticBottle(beltStartX, beltStartY, 1, false));
            spawnTimer = 115;
        } else if (lvlNum == FacilityLevel.NEUTRALIZER_UNLOCK_LEVEL && !tutNeutralizerDone) {
            tutorialSpawnQueue.add(new model.item.LithiumBattery(beltStartX, beltStartY, 1));
            spawnTimer = 115;
        }
    }

    public WasteItem enqueuePriorityTutorialItem(BinType binType) {
        WasteItem item = switch (binType) {
            case BIODEGRADABLE -> new model.item.SpoiledMango(beltStartX, beltStartY, 1);
            case RECYCLABLE    -> new model.item.PlasticBottle(beltStartX, beltStartY, 1, true);
            case RESIDUAL      -> new model.item.SachetWrapper(beltStartX, beltStartY, 1);
            case HAZARDOUS     -> new model.item.MedicalSyringe(beltStartX, beltStartY, 1);
        };
        tutorialSpawnQueue.addFirst(item);
        spawnTimer = 145;
        return item;
    }

    public void completeShiftPromotion() {
        shiftVictoryPending = false;
        shop.applyPendingUpgrades(player, cleanerBot, bays.values());
        stations.forEach(WorkStation::repairFull);

        if (currentLevelIndex < levels.size() - 1) {
            if (currentLevelIndex >= maxUnlockedLevel) {
                maxUnlockedLevel = currentLevelIndex + 1;
            }
            currentLevelIndex++;
            this.transportedTrash = 0;
            this.screenShake = 0;
            this.shiftTimerTicks = SHIFT_DURATION_TICKS;
            beltItems.clear();
            thrownItems.clear();
            stations.forEach(WorkStation::clear);
            bays.values().forEach(StorageBay::empty);
            player.setHeldItem(null);
            player2.setHeldItem(null);
            player2.setSpeedMultiplier(player.getSpeedMultiplier());
            cleanerBot.reset();
            applyStageLayout();
            prepareTutorialSpawnQueue();
            player.resetPosition(coopMode ? 365 : 400, 260);
            player2.resetPosition(445, 260);
            nudgePlayerOutOfObstacles();
            if (getCurrentLevel() instanceof TyphoonLevel typhoon) {
                typhoon.triggerSurgeEvent();
            }
            model.save.SaveManager.save(this);
            lastFeedback = "WELCOME TO " + getCurrentLevel().getTitle().toUpperCase() + "!";
        } else {
            campaignCompleted = true;
            gameWon = true;
            model.save.SaveManager.save(this);
            lastFeedback = "ALL 20 MRF FACILITIES CLEARED! Master Crown & Endless Overtime unlocked!";
        }
    }

    public void loadSavedProgress(int savedLevelIdx, int savedScore) {
        this.currentLevelIndex = Math.max(0, Math.min(levels.size() - 1, savedLevelIdx));
        this.maxUnlockedLevel = Math.max(this.maxUnlockedLevel, this.currentLevelIndex);
        this.screenShake = 0;
        this.shiftTimerTicks = SHIFT_DURATION_TICKS;
        this.player.resetScore();
        this.player.clearPendingCredits();
        if (savedScore > 0) this.player.addScore(savedScore);
        this.player.clearPendingCredits();
        this.player.getStreakMeter().reset(0);
        this.beltItems.clear();
        this.thrownItems.clear();
        this.stations.forEach(ws -> { ws.clear(); ws.repairFull(); });
        this.bays.values().forEach(StorageBay::empty);
        this.shiftVictoryPending = false;
        applyStageLayout();
        nudgePlayerOutOfObstacles();
    }

    public void resetToBrandNewSave() {
        this.currentLevelIndex = 0;
        this.maxUnlockedLevel = 0;
        this.justUnlockedLevel = -1;
        this.campaignCompleted = false;
        this.justCompletedCampaign = false;
        this.endlessMode = false;
        this.endlessElapsedTicks = 0;
        this.bestEndlessScore = 0;
        this.bestEndlessHaul = 0;
        this.bestEndlessWave = 0;
        this.endlessWave = 1;
        this.endlessBreakTicks = 0;
        this.endlessNextWaveReady = false;
        this.beltSpeedScale = 1.0;
        this.endlessFloorDecay.clear();
        this.newEndlessRecord = false;
        this.activeRun = false;
        this.player.resetUpgrades();
        this.player.resetScore();
        this.player.clearPendingCredits();
        this.player.getCosmetics().applyDefaultP1();
        this.player2.resetUpgrades();
        this.player2.getCosmetics().applyDefaultP2();
        this.p1Customized = false;
        this.p2Customized = false;
        this.tutSortingDone = false;
        this.tutDismantlerDone = false;
        this.tutWasherDone = false;
        this.tutNeutralizerDone = false;
        this.tutSpeedUpDone = false;
        this.tutShopDone = false;
        this.tutShopPowerUpDone = false;
        this.tutEndlessDone = false;
        this.tutorialSpawnQueue.clear();
        this.cleanerBot.setLevel(0);
        this.cleanerBot.setPriority(model.bot.CleanerBot.BotPriority.BALANCED);
        this.cleanerBot.setSortBinsEnabled(true);
        this.cleanerBot.setProcessMachinesEnabled(true);
        this.cleanerBot.setWakeForkliftEnabled(true);
        this.shop.resetAll(this.player, this.bays.values());
        resetGame();
        this.activeRun = false;
    }

    public void resetGame() {
        if (this.endlessMode) {
            startEndlessOvertime();
            return;
        }
        // Keeps currentLevelIndex as-is so restarting only resets the current facility!
        this.transportedTrash = 0;
        this.lastEarnedShiftCredits = 0;
        this.screenShake = 0;
        this.shiftTimerTicks = SHIFT_DURATION_TICKS;
        this.beltSpeedScale = 1.0;
        this.endlessElapsedTicks = 0;
        this.endlessBreakTicks = 0;
        this.endlessNextWaveReady = false;
        this.endlessFloorDecay.clear();
        this.newEndlessRecord = false;
        this.player.clearPendingCredits();
        this.shop.applyPendingUpgrades(player, cleanerBot, bays.values());
        resetPowerUpShiftState(false);
        applyStageLayout();
        prepareTutorialSpawnQueue();
        this.spawnTimer = 0;
        this.beltItems.clear();
        this.thrownItems.clear();
        this.popups.clear();
        this.mistakeLog.clear();
        this.stations.forEach(ws -> { ws.clear(); ws.repairFull(); });
        this.bays.values().forEach(StorageBay::empty);
        this.cleanerBot.reset();
        this.player.setHeldItem(null);
        this.player.resetScore();
        this.player.resetPosition(coopMode ? 365 : 400, 260);
        this.player2.setHeldItem(null);
        this.player2.setSpeedMultiplier(this.player.getSpeedMultiplier());
        this.player2.resetPosition(445, 260);
        nudgePlayerOutOfObstacles();
        this.player.getComplianceMeter().reset(100);
        this.player.getStreakMeter().reset(0);
        this.shiftVictoryPending = false;
        this.gameOver = false;
        this.gameWon = false;
        this.lastFeedback = "Facility restarted! Walk to Bins to sort or Hold [SPACE/Click] to throw into Machines!";
    }

    public model.bot.CleanerBot getCleanerBot() { return cleanerBot; }
    public model.shop.UpgradeShop getShop() { return shop; }
    public Player getPlayer() { return player; }
    public Player getPlayer2() { return player2; }
    public boolean isCoopMode() { return coopMode; }
    public void setCoopMode(boolean coopMode) { this.coopMode = coopMode; }
    public boolean isP1Customized() { return p1Customized; }
    public void setP1Customized(boolean p1Customized) { this.p1Customized = p1Customized; }
    public boolean isP2Customized() { return p2Customized; }
    public void setP2Customized(boolean p2Customized) { this.p2Customized = p2Customized; }
    public List<FacilityLevel> getLevels() { return levels; }
    public FacilityLevel getCurrentLevel() { return levels.get(currentLevelIndex); }
    public int getCurrentLevelIndex() { return currentLevelIndex; }
    public void setCurrentLevelIndex(int index) {
        this.currentLevelIndex = Math.max(0, Math.min(Math.min(levels.size() - 1, maxUnlockedLevel), index));
    }

    public int getMaxUnlockedLevel() { return maxUnlockedLevel; }
    public void setMaxUnlockedLevel(int max) { this.maxUnlockedLevel = Math.max(0, Math.min(levels.size() - 1, max)); }
    public int consumeJustUnlockedLevel() {
        int val = justUnlockedLevel;
        justUnlockedLevel = -1;
        return val;
    }
    public boolean hasActiveRun() { return activeRun; }
    public void setHasActiveRun(boolean active) { this.activeRun = active; }
    public Collection<StorageBay> getBays() { return bays.values(); }
    public List<WorkStation> getStations() { return stations; }
    public List<WasteItem> getBeltItems() { return beltItems; }
    public List<FloatingText> getPopups() { return popups; }
    public List<String> getMistakeLog() { return mistakeLog; }
    public String getLastFeedback() { return lastFeedback; }
    public int getScreenShake() { return screenShake; }
    public void clearScreenShake() { this.screenShake = 0; }
    public int getForkliftX() { return (int) forkliftX; }
    public int getForkliftY() { return (int) forkliftY; }
    public boolean isForkliftFacingLeft() { return forkliftFacingLeft; }
    public StorageBay getActiveHaulBay() { return activeHaulBay; }
    public boolean isCarryingFullBin() { return carryingFullBin; }
    public boolean isForkliftBusy() { return forkliftState != ForkliftState.IDLE; }
    public int getBeltStartX() { return beltStartX; }
    public int getBeltStartY() { return beltStartY; }
    public int getBeltEndX() { return beltEndX; }
    public int getBeltEndY() { return beltEndY; }
    public int getTransportedTrash() { return transportedTrash; }
    public void setTransportedTrash(int count) { this.transportedTrash = Math.max(0, count); }
    public int getLastEarnedShiftCredits() { return lastEarnedShiftCredits; }
    public boolean isShiftVictoryPending() { return shiftVictoryPending; }
    public void clearShiftVictoryPending() { this.shiftVictoryPending = false; }
    public boolean isInLockerRoom() { return inLockerRoom; }
    public void setInLockerRoom(boolean inLockerRoom) { this.inLockerRoom = inLockerRoom; }
    public boolean isGameOver() { return gameOver; }
    public boolean isGameWon() { return gameWon; }
    public boolean isCampaignCompleted() { return campaignCompleted; }
    public void setCampaignCompleted(boolean done) { this.campaignCompleted = done; }
    public boolean isJustCompletedCampaign() { return justCompletedCampaign; }
    public void clearJustCompletedCampaign() { this.justCompletedCampaign = false; }
    public boolean isEndlessMode() { return endlessMode; }
    public void setEndlessMode(boolean endless) { this.endlessMode = endless; }
    public int getBestEndlessScore() { return bestEndlessScore; }
    public void setBestEndlessScore(int s) { this.bestEndlessScore = Math.max(0, s); }
    public int getBestEndlessHaul() { return bestEndlessHaul; }
    public void setBestEndlessHaul(int h) { this.bestEndlessHaul = Math.max(0, h); }
    public int getBestEndlessWave() { return bestEndlessWave; }
    public void setBestEndlessWave(int w) { this.bestEndlessWave = Math.max(0, w); }
    public boolean isNewEndlessRecord() { return newEndlessRecord; }
    public int getEndlessWave() { return endlessWave; }
    public int getEndlessWaveQuota() { return endlessWaveQuota; }
    public int getEndlessWaveHauled() { return endlessWaveHauled; }
    public boolean isEndlessBreakLeadActive() { return endlessMode && endlessBreakLeadTicks > 0; }
    public int getEndlessBreakLeadTicks() { return endlessBreakLeadTicks; }
    public boolean isEndlessBreakActive() { return endlessMode && endlessBreakTicks > 0; }
    public int getEndlessBreakTicks() { return endlessBreakTicks; }
    public boolean isEndlessBreakEndLeadActive() { return endlessMode && endlessBreakTicks > 0 && endlessBreakTicks <= 180; }
    public boolean consumeEndlessBreakJustStarted() {
        if (!endlessBreakJustStarted) return false;
        endlessBreakJustStarted = false;
        return true;
    }
    public void syncBreakCountdownTicks(int ticks) {
        if (endlessMode) this.endlessBreakTicks = Math.max(0, ticks);
    }
    public void finishEndlessBreak() {
        this.endlessBreakTicks = 0;
        this.endlessBreakJustStarted = false;
        this.endlessNextWaveReady = false;
    }
    public boolean isEndlessNextWaveReady() { return endlessMode && endlessNextWaveReady; }
    public void clearEndlessNextWaveReady() { this.endlessNextWaveReady = false; }
    public EndlessModifier getEndlessModifier() { return endlessModifier; }
    public double getBeltSpeedScale() { return beltSpeedScale; }
    public float getFloorDecayRatio(WasteItem item) {
        Integer t = endlessFloorDecay.get(item);
        if (t == null) return 0f;
        return Math.max(0f, Math.min(1f, t / (float) ENDLESS_FLOOR_DECAY_TICKS));
    }
    public boolean isTutSortingDone() { return tutSortingDone; }
    public void setTutSortingDone(boolean done) { this.tutSortingDone = done; }
    public boolean isTutDismantlerDone() { return tutDismantlerDone; }
    public void setTutDismantlerDone(boolean done) { this.tutDismantlerDone = done; }
    public boolean isTutWasherDone() { return tutWasherDone; }
    public void setTutWasherDone(boolean done) { this.tutWasherDone = done; }
    public boolean isTutNeutralizerDone() { return tutNeutralizerDone; }
    public void setTutNeutralizerDone(boolean done) { this.tutNeutralizerDone = done; }
    public boolean isTutSpeedUpDone() { return tutSpeedUpDone; }
    public void setTutSpeedUpDone(boolean done) { this.tutSpeedUpDone = done; }
    public boolean isTutShopDone() { return tutShopDone; }
    public void setTutShopDone(boolean done) { this.tutShopDone = done; }
    public boolean isTutShopPowerUpDone() { return tutShopPowerUpDone; }
    public void setTutShopPowerUpDone(boolean done) { this.tutShopPowerUpDone = done; }
    public boolean isTutEndlessDone() { return tutEndlessDone; }
    public void setTutEndlessDone(boolean done) { this.tutEndlessDone = done; }
    private WasteItem ejectFinishedFromStation(WorkStation station, double inVx, double inVy) {
        WasteItem ejected = station.removeItem();
        if (ejected == null) return null;

        double inLen = Math.hypot(inVx, inVy);
        double dirX = (inLen > 0.1) ? (-inVx / inLen) : 0.0;
        double dirY = (inLen > 0.1) ? (-inVy / inLen) : 1.0;

        double stCx = station.getX() + 42.0;
        double stCy = station.getY() + 36.0;
        double spawnCx = Math.max(36.0, Math.min(835.0, stCx + dirX * 48.0));
        double spawnCy = Math.max(66.0, Math.min(435.0, stCy + dirY * 44.0));

        if (isPointBlocked(spawnCx, spawnCy, 14)) {
            double[][] dirs = { {0, 1}, {0, -1}, {1, 0}, {-1, 0} };
            for (double[] d : dirs) {
                double tx = Math.max(36.0, Math.min(835.0, stCx + d[0] * 52.0));
                double ty = Math.max(66.0, Math.min(435.0, stCy + d[1] * 48.0));
                if (!isPointBlocked(tx, ty, 14)) {
                    dirX = d[0];
                    dirY = d[1];
                    spawnCx = tx;
                    spawnCy = ty;
                    break;
                }
            }
        }

        ejected.setPosition(spawnCx - 23.0, spawnCy - 23.0);
        ejected.launchFromMachine(dirX * 3.4, dirY * 3.4);
        return ejected;
    }

    private WorkStation findCatchingStation(double cx, double cy, boolean allowFinishedSwap) {
        for (WorkStation ws : stations) {
            if (ws.isBroken()) continue;
            boolean canCatch = ws.isEmpty() || (allowFinishedSwap && ws.isReadyToSwap());
            if (canCatch && circleIntersectsRect(cx, cy, 16, ws.getX() + 2, ws.getY() + 2, 80, 68)) {
                return ws;
            }
        }
        return null;
    }

    private boolean isItemObstacleBlocked(double cx, double cy, double radius, double zHeight,
                                          boolean ignoreEmptyWorkingStations, boolean ignoreFinishedSwapStations) {
        // Any airborne throw sails cleanly over the conveyor belt; only floor rolls bump its rails
        if (zHeight < 3.0) {
            boolean horizontal = Math.abs(beltEndX - beltStartX) >= Math.abs(beltEndY - beltStartY);
            if (horizontal) {
                double minX = Math.min(beltStartX, beltEndX) - 6;
                double maxX = Math.max(beltStartX, beltEndX) + 50;
                if (circleIntersectsRect(cx, cy, radius, minX, beltStartY - 8, maxX - minX, 56)) return true;
            } else {
                double minY = Math.min(beltStartY, beltEndY) - 6;
                double maxY = Math.max(beltStartY, beltEndY) + 50;
                if (circleIntersectsRect(cx, cy, radius, beltStartX - 8, minY, 56, maxY - minY)) return true;
            }
        }
        if (circleIntersectsRect(cx, cy, radius, beltEndX - 14, beltEndY - 10, 74, 66)) return true;
        for (WorkStation ws : stations) {
            if (ignoreEmptyWorkingStations && !ws.isBroken()) {
                if (ws.isEmpty()) continue;
                if (ignoreFinishedSwapStations && ws.isReadyToSwap()) continue;
            }
            if (circleIntersectsRect(cx, cy, radius, ws.getX() + 4, ws.getY() + 6, 76, 62)) return true;
        }
        if (forkliftState == ForkliftState.IDLE) {
            if (circleIntersectsRect(cx, cy, radius, forkliftX + 6, forkliftY + 8, 80, 58)) return true;
        }
        for (StorageBay bay : bays.values()) {
            if (!bay.isBeingHauled() && circleIntersectsRect(cx, cy, radius, bay.getX() + 4, bay.getY() + 8, 80, 60)) {
                return true;
            }
        }
        return false;
    }

    public static class ThrowPoint {
        public final float x, y, z;
        public final boolean bounce;
        public ThrowPoint(float x, float y, float z, boolean bounce) {
            this.x = x; this.y = y; this.z = z; this.bounce = bounce;
        }
    }

    public static class ThrowPreview {
        public final List<ThrowPoint> points;
        public final WorkStation caughtStation;
        public final float[] powerUpTargetRect;
        public final float endX, endY;
        public ThrowPreview(List<ThrowPoint> points, WorkStation caughtStation, float endX, float endY) {
            this(points, caughtStation, null, endX, endY);
        }
        public ThrowPreview(List<ThrowPoint> points, WorkStation caughtStation, float[] powerUpTargetRect, float endX, float endY) {
            this.points = points;
            this.caughtStation = caughtStation;
            this.powerUpTargetRect = powerUpTargetRect;
            this.endX = endX;
            this.endY = endY;
        }
    }

    private float[] findPowerUpTargetBounds(PowerUpType type, double cx, double cy) {
        if (type == null) return null;
        return switch (type) {
            case GOLDEN_STAMP -> {
                for (StorageBay bay : bays.values()) {
                    if (!bay.isBeingHauled() && !bay.isDoubleHaulStamped()
                            && circleIntersectsRect(cx, cy, 18, bay.getX() + 2, bay.getY() + 2, 84, 68)) {
                        yield new float[]{ bay.getX() - 3f, bay.getY() - 3f, 94f, 78f };
                    }
                }
                yield null;
            }
            case SUPERCHARGER -> (cleanerBot.getLevel() > 0 && Math.hypot(cleanerBot.getX() - cx, cleanerBot.getY() - cy) <= 56)
                    ? new float[]{ (float) cleanerBot.getX() - 26f, (float) cleanerBot.getY() - 36f, 52f, 58f }
                    : null;
            case COFFEE -> isNearForklift(cx, cy, 74)
                    ? new float[]{ (float) forkliftX - 10f, (float) forkliftY - 12f, 122f, 88f }
                    : null;
            case GOLDEN_WRENCH -> {
                for (WorkStation ws : stations) {
                    if ((ws.isBroken() || ws.getHealth() < ws.getMaxHealth())
                            && circleIntersectsRect(cx, cy, 18, ws.getX() + 2, ws.getY() + 2, 80, 68)) {
                        yield new float[]{ (float) ws.getX() - 4f, (float) ws.getY() - 4f, 92f, 80f };
                    }
                }
                yield null;
            }
            default -> null;
        };
    }

    // Checks if a straight short tap-throw of a power-up will hit its matching Bin, CleanerBot, Forklift, or Broken Machine
    public float[] predictQuickThrowPowerUpTarget(Player actor) {
        WasteItem held = actor.getHeldItem();
        if (held == null || !held.isPowerUp()) return null;
        PowerUpType pType = held.getPowerUpType();
        if (pType == null) return null;
        double x = Math.max(20.0, Math.min(833.0, actor.getX() - 23.0));
        double y = Math.max(54.0, Math.min(438.0, actor.getY() - 23.0));
        double vx = actor.getThrowDx() * 6.8;
        double vy = actor.getThrowDy() * 6.8;
        double z = 5.0;
        double vz = 0.0;

        for (int tick = 1; tick <= 16; tick++) {
            double nextX = x + vx;
            double nextY = y + vy;
            float[] pRect = findPowerUpTargetBounds(pType, nextX + 23.0, nextY + 23.0);
            if (pRect != null) return pRect;
            if ((nextX < 18 && vx < 0) || (nextX > 835 && vx > 0)
                    || (nextY < 52 && vy < 0) || (nextY > 440 && vy > 0)) return null;
            if (!isItemObstacleBlocked(x + 23.0, y + 23.0, 12, z, false, false)
                    && isItemObstacleBlocked(nextX + 23.0, nextY + 23.0, 12, z, false, false)) return null;
            x = nextX;
            y = nextY;
            if (z > 0.0) {
                vz -= 0.50;
                z = Math.max(0.0, z + vz);
                vx *= 0.985;
                vy *= 0.985;
            } else {
                vx *= 0.91;
                vy *= 0.91;
                if (Math.hypot(vx, vy) <= 2.0) return null;
            }
        }
        return null;
    }

    // Checks if a straight short tap-throw will land cleanly inside an empty or swappable finished machine
    public WorkStation predictQuickThrowStation(Player actor) {
        WasteItem held = actor.getHeldItem();
        if (held != null && held.isPowerUp()) return null;
        boolean canSwap = held != null && held.getRequiredStation() != null;
        double x = Math.max(20.0, Math.min(833.0, actor.getX() - 23.0));
        double y = Math.max(54.0, Math.min(438.0, actor.getY() - 23.0));
        double vx = actor.getThrowDx() * 6.8;
        double vy = actor.getThrowDy() * 6.8;
        double z = 5.0;
        double vz = 0.0;

        for (int tick = 1; tick <= 16; tick++) {
            double nextX = x + vx;
            double nextY = y + vy;
            WorkStation ws = findCatchingStation(nextX + 23.0, nextY + 23.0, canSwap);
            if (ws != null) return ws;
            if ((nextX < 18 && vx < 0) || (nextX > 835 && vx > 0)
                    || (nextY < 52 && vy < 0) || (nextY > 440 && vy > 0)) return null;
            if (!isItemObstacleBlocked(x + 23.0, y + 23.0, 12, z, true, canSwap)
                    && isItemObstacleBlocked(nextX + 23.0, nextY + 23.0, 12, z, true, canSwap)) return null;
            x = nextX;
            y = nextY;
            if (z > 0.0) {
                vz -= 0.50;
                z = Math.max(0.0, z + vz);
                vx *= 0.985;
                vy *= 0.985;
            } else {
                vx *= 0.91;
                vy *= 0.91;
                if (Math.hypot(vx, vy) <= 2.0) return null;
            }
        }
        return null;
    }

    // Predicts ONLY the first curved flight arc (stops on machine catch/swap, wall/obstacle hit, or first floor touchdown)
    public ThrowPreview predictThrowTrajectory(Player actor, float chargeRatio) {
        WasteItem held = actor.getHeldItem();
        PowerUpType pType = (held != null && held.isPowerUp()) ? held.getPowerUpType() : null;
        boolean canSwap = (pType == null) && held != null && held.getRequiredStation() != null;
        List<ThrowPoint> pts = new ArrayList<>(20);
        double clamped = Math.max(0f, Math.min(1f, chargeRatio));
        double x = Math.max(20.0, Math.min(833.0, actor.getX() - 23.0));
        double y = Math.max(54.0, Math.min(438.0, actor.getY() - 23.0));
        double speed = 8.5 + (clamped * 11.0);
        double vx = actor.getThrowDx() * speed;
        double vy = actor.getThrowDy() * speed;
        double z = 12.0;
        double vz = 3.2 + (clamped * 3.0);

        for (int tick = 1; tick <= 40; tick++) {
            int subSteps = Math.max(1, (int) Math.ceil(Math.hypot(vx, vy) / 5.0));
            for (int s = 0; s < subSteps; s++) {
                double nextX = x + vx / subSteps;
                double nextY = y + vy / subSteps;

                if (pType != null) {
                    float[] pRect = findPowerUpTargetBounds(pType, nextX + 23.0, nextY + 23.0);
                    if (pRect != null) {
                        float tcx = pRect[0] + pRect[2] * 0.5f;
                        float tcy = pRect[1] + pRect[3] * 0.5f;
                        pts.add(new ThrowPoint(tcx, tcy, (float) z, false));
                        return new ThrowPreview(pts, null, pRect, tcx, tcy);
                    }
                } else {
                    WorkStation ws = findCatchingStation(nextX + 23.0, nextY + 23.0, canSwap);
                    if (ws != null) {
                        pts.add(new ThrowPoint((float) (ws.getX() + 42.0), (float) (ws.getY() + 36.0), (float) z, false));
                        return new ThrowPreview(pts, ws, (float) (ws.getX() + 42.0), (float) (ws.getY() + 36.0));
                    }
                }

                boolean hitWall = (nextX < 18 && vx < 0) || (nextX > 835 && vx > 0)
                        || (nextY < 52 && vy < 0) || (nextY > 440 && vy > 0);
                boolean hitObs = !isItemObstacleBlocked(x + 23.0, y + 23.0, 12, z, pType == null, canSwap)
                        && isItemObstacleBlocked(nextX + 23.0, nextY + 23.0, 12, z, pType == null, canSwap);
                if (hitWall || hitObs) {
                    pts.add(new ThrowPoint((float) (x + 23.0), (float) (y + 23.0), (float) z, false));
                    return new ThrowPreview(pts, null, (float) (x + 23.0), (float) (y + 23.0));
                }

                x = nextX;
                y = nextY;
            }

            vz -= 0.50;
            z += vz;
            vx *= 0.985;
            vy *= 0.985;

            if (z <= 0.0) {
                pts.add(new ThrowPoint((float) (x + 23.0), (float) (y + 23.0), 0f, false));
                break;
            }

            if (tick % 2 == 0) {
                pts.add(new ThrowPoint((float) (x + 23.0), (float) (y + 23.0), (float) z, false));
            }
        }
        return new ThrowPreview(pts, null, (float) (x + 23.0), (float) (y + 23.0));
    }

    public List<ItemBounceEvent> consumeBounceEvents() {
        if (bounceEvents.isEmpty()) return Collections.emptyList();
        List<ItemBounceEvent> out = new ArrayList<>(bounceEvents);
        bounceEvents.clear();
        return out;
    }

    private void resetPowerUpShiftState(boolean consumeShopLoadout) {
        coffeeBuffTicks = 0;
        timeSlowTicks = 0;
        timeSlowSubTick = 0.0;
        timeStopJustTriggered = false;
        wrenchOverclockTicks = 0;
        cryoIncineratorTicks = 0;
        cryoJustActivated = false;
        cryoJustEnded = false;
        cleanSortsTowardDrop = 0;
        powerUpSfxPending = false;
        pendingPowerUpTosses.clear();
        if (consumeShopLoadout) {
            List<PowerUpType> loadouts = shop.consumeQueuedLoadoutPowerUps();
            if (!loadouts.isEmpty()) {
                pendingPowerUpTosses.addAll(loadouts);
                model.save.SaveManager.save(this);
            }
        }
    }

    private List<PowerUpType> buildEligiblePowerUpPool() {
        List<PowerUpType> pool = new ArrayList<>();
        pool.add(PowerUpType.COFFEE);
        pool.add(PowerUpType.ENERGY_CAN);
        pool.add(PowerUpType.CRYO_EXTINGUISHER);
        pool.add(PowerUpType.GOLDEN_STAMP);
        if (!stations.isEmpty()) pool.add(PowerUpType.GOLDEN_WRENCH);
        if (cleanerBot.getLevel() > 0) pool.add(PowerUpType.SUPERCHARGER);
        if (player.getComplianceMeter().getValue() < 90) pool.add(PowerUpType.MEDKIT);
        return pool;
    }

    private void queueRandomAndrewPowerUp() {
        List<PowerUpType> pool = buildEligiblePowerUpPool();
        PowerUpType pick = pool.get((int) (Math.random() * pool.size()));
        if (pendingPowerUpTosses.size() < 6) {
            pendingPowerUpTosses.add(pick);
        }
    }

    private void queueBreakTimePowerUps(int count) {
        List<PowerUpType> pool = buildEligiblePowerUpPool();
        Collections.shuffle(pool);
        for (int i = 0; i < count && pendingPowerUpTosses.size() < 6; i++) {
            pendingPowerUpTosses.add(pool.get(i % pool.size()));
        }
    }

    public PowerUpType pollPendingPowerUpToss() {
        return pendingPowerUpTosses.poll();
    }

    public List<PowerUpType> pollAllPendingPowerUpTosses() {
        if (pendingPowerUpTosses.isEmpty()) return Collections.emptyList();
        List<PowerUpType> out = new ArrayList<>(pendingPowerUpTosses);
        pendingPowerUpTosses.clear();
        return out;
    }

    public void preservePowerUpForNextWave(PowerUpType type) {
        if (type == null) return;
        thrownItems.add(new PowerUpItem(type, player.getX() - 23.0, player.getY() - 23.0));
    }

    // Simulates the exact parabolic flight arc to verify zero bounces off the incinerator, machines, bins, or forklift
    public boolean isPowerUpThrowPathClear(double fromX, double fromY, double goalX, double goalY) {
        if (isPointBlocked(goalX, goalY, 18)) return false;
        double dx = goalX - fromX;
        double dy = goalY - fromY;
        double dist = Math.hypot(dx, dy);
        if (dist < 42.0 || dist > 270.0) return false;

        double spd = Math.max(7.5, Math.min(12.5, dist / 22.0));
        double vx = (dx / dist) * spd;
        double vy = (dy / dist) * spd;
        double x = fromX;
        double y = fromY;
        double chargeEst = Math.max(0.0, Math.min(1.0, (spd - 8.5) / 11.0));
        double z = 12.0;
        double vz = 3.2 + chargeEst * 3.0;

        for (int tick = 0; tick < 34; tick++) {
            int sub = Math.max(1, (int) Math.ceil(Math.hypot(vx, vy) / 5.0));
            for (int s = 0; s < sub; s++) {
                x += vx / sub;
                y += vy / sub;
                if (x < 34 || x > 840 || y < 68 || y > 450) return false;
                if (isItemObstacleBlocked(x, y, 16, z, false, false)) return false;
                if (Math.hypot(x - goalX, y - goalY) <= 22.0) return true;
            }
            vz -= 0.50;
            z += vz;
            vx *= 0.985;
            vy *= 0.985;
            if (z <= 0.0) {
                return !isPointBlocked(x, y, 18);
            }
        }
        return !isPointBlocked(x, y, 18);
    }

    // Finds { standX, standY, goalX, goalY } so Andrew pathfinds to a completely unobstructed throw angle
    public float[] findClearPowerUpThrowPlan(double startX, double startY) {
        double px = player.getX();
        double py = player.getY();

        List<double[]> goals = new ArrayList<>();
        if (!isPointBlocked(px, py, 18)) goals.add(new double[]{ px, py });
        for (double r : new double[]{ 42, 72, 108 }) {
            for (int a = 0; a < 12; a++) {
                double ang = a * (Math.PI * 2.0 / 12.0);
                double gx = px + Math.cos(ang) * r;
                double gy = py + Math.sin(ang) * r;
                if (gx < 85 || gx > 760 || gy < 95 || gy > 420) continue;
                if (!isPointBlocked(gx, gy, 18)) goals.add(new double[]{ gx, gy });
            }
        }
        if (goals.isEmpty()) {
            goals.add(new double[]{ Math.max(100, Math.min(720, px)), Math.max(100, Math.min(400, py)) });
        }

        double bestScore = Double.MAX_VALUE;
        float[] bestPlan = null;
        double[] standRadii = { 95, 130, 165, 200 };

        for (double[] g : goals) {
            double goalDistToPlayer = Math.hypot(g[0] - px, g[1] - py);
            for (double r : standRadii) {
                for (int a = 0; a < 16; a++) {
                    double ang = a * (Math.PI * 2.0 / 16.0);
                    double sx = g[0] + Math.cos(ang) * r;
                    double sy = g[1] + Math.sin(ang) * r;
                    if (sx < 52 || sx > 815 || sy < 88 || sy > 438) continue;
                    if (isPointBlocked(sx, sy, 22)) continue;
                    if (!isPowerUpThrowPathClear(sx, sy, g[0], g[1])) continue;

                    double walkDist = Math.hypot(sx - startX, sy - startY);
                    double score = walkDist + goalDistToPlayer * 1.6 + Math.abs(r - 135.0) * 0.45;
                    if (score < bestScore) {
                        bestScore = score;
                        bestPlan = new float[]{ (float) sx, (float) sy, (float) g[0], (float) g[1] };
                    }
                }
            }
            if (bestPlan != null && bestScore < 260.0) break;
        }

        if (bestPlan != null) return bestPlan;

        // Ultra-safe fallback: walk right near the landing spot for a short clear lob
        double[] g = goals.get(0);
        for (int a = 0; a < 16; a++) {
            double ang = a * (Math.PI * 2.0 / 16.0);
            double sx = g[0] + Math.cos(ang) * 64.0;
            double sy = g[1] + Math.sin(ang) * 64.0;
            if (sx >= 52 && sx <= 815 && sy >= 88 && sy <= 438 && !isPointBlocked(sx, sy, 20)) {
                return new float[]{ (float) sx, (float) sy, (float) g[0], (float) g[1] };
            }
        }
        return new float[]{ 64f, 240f, (float) g[0], (float) g[1] };
    }

    public PowerUpItem spawnAndrewTossedPowerUp(PowerUpType type, double fromX, double fromY) {
        float[] plan = findClearPowerUpThrowPlan(fromX, fromY);
        return spawnAndrewTossedPowerUpTo(type, fromX, fromY, plan[2], plan[3]);
    }

    public void spawnAndrewTossedPowerUpsTo(List<PowerUpType> types, double fromX, double fromY, double goalX, double goalY) {
        if (types == null || types.isEmpty()) return;
        if (types.size() == 1) {
            spawnAndrewTossedPowerUpTo(types.get(0), fromX, fromY, goalX, goalY);
            return;
        }
        if (isPowerUpThrowPathClear(fromX, fromY, player.getX(), player.getY())) {
            goalX = player.getX();
            goalY = player.getY();
        }
        double baseDx = goalX - fromX;
        double baseDy = goalY - fromY;
        double baseDist = Math.max(1.0, Math.hypot(baseDx, baseDy));
        double ux = baseDx / baseDist;
        double uy = baseDy / baseDist;
        double perpX = -uy;
        double perpY = ux;

        int n = types.size();
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < n; i++) {
            PowerUpType type = types.get(i);
            if (type == null) continue;
            if (names.length() > 0) names.append(", ");
            names.append(type.label);

            double offsetIdx = i - (n - 1) * 0.5;
            double candX = Math.max(72.0, Math.min(790.0, goalX + perpX * offsetIdx * 36.0));
            double candY = Math.max(92.0, Math.min(430.0, goalY + perpY * offsetIdx * 36.0));

            double tx, ty, spd;
            if (isPowerUpThrowPathClear(fromX, fromY, candX, candY)) {
                tx = candX;
                ty = candY;
                double d = Math.max(1.0, Math.hypot(tx - fromX, ty - fromY));
                spd = Math.max(7.5, Math.min(12.5, d / 22.0));
            } else {
                tx = goalX;
                ty = goalY;
                double baseSpd = Math.max(7.5, Math.min(12.5, baseDist / 22.0));
                spd = Math.max(6.8, Math.min(13.2, baseSpd * (1.0 + offsetIdx * 0.13)));
            }

            double dx = tx - fromX;
            double dy = ty - fromY;
            double dist = Math.max(1.0, Math.hypot(dx, dy));
            PowerUpItem pItem = new PowerUpItem(type, fromX - 23.0, fromY - 23.0);
            pItem.launch((dx / dist) * spd, (dy / dist) * spd);
            thrownItems.add(pItem);
        }
        popups.add(new FloatingText("POWER UPS x" + n + "!", fromX, Math.max(70, fromY - 36), Color.YELLOW));
        lastFeedback = "Andrew tossed " + n + " power ups: " + names + "!";
    }

    public PowerUpItem spawnAndrewTossedPowerUpTo(PowerUpType type, double fromX, double fromY, double goalX, double goalY) {
        if (type == null) return null;
        // Re-aim straight at the player only if that updated arc is also 100% clear
        if (isPowerUpThrowPathClear(fromX, fromY, player.getX(), player.getY())) {
            goalX = player.getX();
            goalY = player.getY();
        }
        PowerUpItem pItem = new PowerUpItem(type, fromX - 23.0, fromY - 23.0);
        double dx = goalX - fromX;
        double dy = goalY - fromY;
        double dist = Math.max(1.0, Math.hypot(dx, dy));
        double spd = Math.max(7.5, Math.min(12.5, dist / 22.0));
        pItem.launch((dx / dist) * spd, (dy / dist) * spd);
        thrownItems.add(pItem);
        popups.add(new FloatingText("POWER UP: " + type.label.toUpperCase() + "!", fromX, Math.max(70, fromY - 36), Color.YELLOW));
        lastFeedback = "Andrew tossed you a " + type.label + "! " + type.description;
        return pItem;
    }

    private boolean tryActivateHeldPowerUp(Player actor, WasteItem held) {
        PowerUpType type = held.getPowerUpType();
        if (type == null) return false;
        double px = actor.getX();
        double py = actor.getY();

        switch (type) {
            case ENERGY_CAN -> {
                actor.setHeldItem(null);
                timeSlowTicks += PowerUpType.ENERGY_CAN.durationTicks;
                timeSlowSubTick = 0.0;
                timeSlowOriginX = (float) px;
                timeSlowOriginY = (float) py;
                timeStopJustTriggered = true;
                screenShake = 10;
                popups.add(new FloatingText("CHRONO-CAN! (" + getTimeSlowSeconds() + "s)", px - 48, py - 34, Color.MAGENTA));
                lastFeedback = "TIME SLOWED (" + getTimeSlowSeconds() + "s)! Belt, spawns & timer slowed!";
                return true;
            }
            case MEDKIT -> {
                if (player.getComplianceMeter().getValue() >= 100) {
                    popups.add(new FloatingText("HP ALREADY 100%!", px - 40, py - 30, Color.CYAN));
                    lastFeedback = "Compliance HP is already 100%! Save the Medkit for later.";
                    return true;
                }
                actor.setHeldItem(null);
                player.getComplianceMeter().change(20);
                powerUpSfxPending = true;
                popups.add(new FloatingText("+20% COMPLIANCE HP!", px - 48, py - 32, Color.GREEN));
                lastFeedback = "Inspection Medkit applied! Restored +20% Compliance HP.";
                return true;
            }
            case CRYO_EXTINGUISHER -> {
                actor.setHeldItem(null);
                cryoIncineratorTicks += PowerUpType.CRYO_EXTINGUISHER.durationTicks;
                cryoJustActivated = true;
                popups.add(new FloatingText("INCINERATOR FROZEN! (" + getCryoIncineratorSeconds() + "s)", beltEndX - 38, beltEndY - 22, Color.CYAN));
                lastFeedback = "Cryo Extinguisher deployed! Incinerator sealed in ice (" + getCryoIncineratorSeconds() + "s)!";
                return true;
            }
            case COFFEE -> {
                if (isNearForklift(px, py, 118)) {
                    actor.setHeldItem(null);
                    activateCoffeeOnDriver();
                    return true;
                }
                return false;
            }
            case SUPERCHARGER -> {
                if (cleanerBot.getLevel() > 0 && Math.hypot(cleanerBot.getX() - px, cleanerBot.getY() - py) <= 105) {
                    actor.setHeldItem(null);
                    activateSuperchargerOnBot();
                    return true;
                }
                if (cleanerBot.getLevel() <= 0) {
                    popups.add(new FloatingText("UNLOCK CLEANERBOT FIRST!", px - 54, py - 30, Color.ORANGE));
                    return true;
                }
                return false;
            }
            case GOLDEN_WRENCH -> {
                WorkStation damagedWs = getNearbyStation(px, py, 108);
                if (damagedWs != null && (damagedWs.isBroken() || damagedWs.getHealth() < damagedWs.getMaxHealth())) {
                    actor.setHeldItem(null);
                    damagedWs.repairFull();
                    powerUpSfxPending = true;
                    popups.add(new FloatingText("REPAIRED 100%!", damagedWs.getX() - 10, damagedWs.getY() - 18, Color.YELLOW));
                    lastFeedback = "Golden Wrench repaired " + damagedWs.getType().getLabel() + " to 100% HP!";
                    return true;
                }
                actor.setHeldItem(null);
                wrenchOverclockTicks += PowerUpType.GOLDEN_WRENCH.durationTicks;
                powerUpSfxPending = true;
                popups.add(new FloatingText("3x OVERCLOCK! (" + getWrenchOverclockSeconds() + "s)", px - 54, py - 32, Color.YELLOW));
                lastFeedback = "Golden Wrench popped! Machines running at 3x speed (" + getWrenchOverclockSeconds() + "s)!";
                return true;
            }
            case GOLDEN_STAMP -> {
                StorageBay nearBay = getNearbyBay(px, py, 108);
                if (nearBay != null && !nearBay.isBeingHauled()) {
                    if (nearBay.isDoubleHaulStamped()) {
                        popups.add(new FloatingText("BIN ALREADY 2x STAMPED!", nearBay.getX() - 20, nearBay.getY() - 14, Color.YELLOW));
                        return true;
                    }
                    actor.setHeldItem(null);
                    nearBay.applyDoubleHaulStamp();
                    powerUpSfxPending = true;
                    popups.add(new FloatingText("2x HAUL STAMP APPLIED!", nearBay.getX() - 24, nearBay.getY() - 16, Color.YELLOW));
                    lastFeedback = "Golden Stamp applied to " + nearBay.getType().name() + " bin! Next forklift haul counts 2x!";
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    private boolean tryDeliverThrownPowerUp(WasteItem item, double cx, double cy) {
        PowerUpType type = item.getPowerUpType();
        if (type == null) return false;
        switch (type) {
            case COFFEE -> {
                if (isNearForklift(cx, cy, 74)) {
                    activateCoffeeOnDriver();
                    return true;
                }
            }
            case SUPERCHARGER -> {
                if (cleanerBot.getLevel() > 0 && Math.hypot(cleanerBot.getX() - cx, cleanerBot.getY() - cy) <= 56) {
                    activateSuperchargerOnBot();
                    return true;
                }
            }
            case GOLDEN_WRENCH -> {
                for (WorkStation ws : stations) {
                    if ((ws.isBroken() || ws.getHealth() < ws.getMaxHealth())
                            && circleIntersectsRect(cx, cy, 18, ws.getX() + 2, ws.getY() + 2, 80, 68)) {
                        ws.repairFull();
                        powerUpSfxPending = true;
                        popups.add(new FloatingText("REPAIRED 100%!", ws.getX() - 10, ws.getY() - 18, Color.YELLOW));
                        lastFeedback = "Golden Wrench repaired " + ws.getType().getLabel() + " to 100% HP!";
                        return true;
                    }
                }
            }
            case GOLDEN_STAMP -> {
                for (StorageBay bay : bays.values()) {
                    if (!bay.isBeingHauled() && !bay.isDoubleHaulStamped()
                            && circleIntersectsRect(cx, cy, 18, bay.getX() + 2, bay.getY() + 2, 84, 68)) {
                        bay.applyDoubleHaulStamp();
                        powerUpSfxPending = true;
                        popups.add(new FloatingText("2x HAUL STAMP APPLIED!", bay.getX() - 24, bay.getY() - 16, Color.YELLOW));
                        lastFeedback = "Golden Stamp applied to " + bay.getType().name() + " bin! Next haul counts 2x!";
                        return true;
                    }
                }
            }
            default -> {}
        }
        return false;
    }

    private void activateCoffeeOnDriver() {
        coffeeBuffTicks += PowerUpType.COFFEE.durationTicks;
        powerUpSfxPending = true;
        popups.add(new FloatingText("CAFFEINATED! (" + getCoffeeBuffSeconds() + "s)", forkliftX - 28, forkliftY - 26, Color.YELLOW));
        lastFeedback = "Hot Coffee delivered! Forklift auto-hauling 4+ bins (" + getCoffeeBuffSeconds() + "s)!";
        if (forkliftState == ForkliftState.IDLE && hasAnyFullBin()) {
            tryDispatchForklift();
        }
    }

    private void activateSuperchargerOnBot() {
        cleanerBot.addOverdrive(PowerUpType.SUPERCHARGER.durationTicks);
        int sec = (int) Math.ceil(cleanerBot.getOverdriveTicks() / 60.0);
        powerUpSfxPending = true;
        popups.add(new FloatingText("BOT 2x SPEED! (" + sec + "s)", cleanerBot.getX() - 48, cleanerBot.getY() - 34, Color.YELLOW));
        lastFeedback = "Supercharger installed! CleanerBot boosted to 2x speed (" + sec + "s)!";
    }

    public boolean isCoffeeBuffActive() { return coffeeBuffTicks > 0; }
    public int getCoffeeBuffSeconds() { return (int) Math.ceil(coffeeBuffTicks / 60.0); }
    public boolean isTimeSlowActive() {
        return timeSlowTicks > 0 && !isEndlessBreakActive() && !isEndlessBreakLeadActive() && !endlessNextWaveReady;
    }
    public boolean hasTimeSlowRemaining() { return timeSlowTicks > 0; }
    public void retriggerTimeStopForNewWave() {
        if (timeSlowTicks > 0) {
            timeSlowOriginX = (float) player.getX();
            timeSlowOriginY = (float) player.getY();
            timeSlowSubTick = 0.0;
            timeStopJustTriggered = true;
        }
    }
    public int getTimeSlowSeconds() { return (int) Math.ceil(timeSlowTicks / 60.0); }
    public float getTimeSlowOriginX() { return timeSlowOriginX; }
    public float getTimeSlowOriginY() { return timeSlowOriginY; }
    public boolean consumeTimeStopTriggered() {
        if (!timeStopJustTriggered) return false;
        timeStopJustTriggered = false;
        return true;
    }
    public boolean isWrenchOverclockActive() { return wrenchOverclockTicks > 0; }
    public int getWrenchOverclockSeconds() { return (int) Math.ceil(wrenchOverclockTicks / 60.0); }
    public boolean isCryoIncineratorActive() { return cryoIncineratorTicks > 0; }
    public int getCryoIncineratorSeconds() { return (int) Math.ceil(cryoIncineratorTicks / 60.0); }
    public boolean consumeCryoActivated() {
        if (!cryoJustActivated) return false;
        cryoJustActivated = false;
        return true;
    }
    public boolean consumeCryoEnded() {
        if (!cryoJustEnded) return false;
        cryoJustEnded = false;
        return true;
    }
    public boolean consumePowerUpActivatedSfx() {
        if (!powerUpSfxPending) return false;
        powerUpSfxPending = false;
        return true;
    }

    public List<WasteItem> getThrownItems() { return thrownItems; }
}