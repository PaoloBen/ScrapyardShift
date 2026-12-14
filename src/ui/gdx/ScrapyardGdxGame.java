package ui.gdx;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import game.GameController;
import model.bot.CleanerBot;
import model.item.BinType;
import model.item.PowerUpType;
import model.item.WasteItem;
import model.level.FacilityLevel;
import model.player.Direction;
import model.player.OperatorCosmetics;
import model.player.Player;
import model.save.SaveManager;
import model.shop.UpgradeShop;
import model.station.StationType;
import model.station.StorageBay;
import model.station.WorkStation;
import ui.fx.FloatingText;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ScrapyardGdxGame extends ApplicationAdapter {
    public static final int V_WIDTH = 900;
    public static final int V_HEIGHT = 520;
    private static final String BUILD_VERSION = "Build v1.1.0";

    private enum ScreenState {
        EPILEPSY_WARNING, INTRO_SPLASH, MAIN_MENU, MODE_SELECT, EXIT_CONFIRM, WORLD_MAP, FACILITY_PREVIEW, PAUSED, RESTART_CONFIRM, ENDLESS_EXIT_CONFIRM, SHIFT_COMPLETE,
        SAVE_SLOTS, CUSTOMIZE, PLAYING, SHOP, OPTIONS, CONTROLS, MINIGAME
    }
    private ScreenState screenState = ScreenState.EPILEPSY_WARNING;
    private ScreenState previousState = ScreenState.MAIN_MENU;
    private ScreenState shopReturnState = ScreenState.WORLD_MAP;

    private OrthographicCamera camera;
    private Viewport viewport;
    private SpriteBatch batch;
    private com.badlogic.gdx.graphics.glutils.ShaderProgram pipeCutoutShader;
    private com.badlogic.gdx.graphics.glutils.ShaderProgram timeStopShader;
    private com.badlogic.gdx.graphics.glutils.ShaderProgram activeWorldShader = null;
    private float timeStopWaveRadius = 0f;
    private float timeStopWaveAlpha = 0f;
    private float timeStopBlend = 0f;
    private GlyphLayout glyphLayout;
    private GdxAssets assets;
    private GameController controller;
    private ControlConfig controls;

    private Sound activeBgmSound = null;
    private long activeBgmId = -1;
    private float activeBgmPitch = 1.0f;
    // Live audio-reactive beat/treble state (synced to OpenAL hardware playback cursor)
    private float bgmElapsedSec = 0f;
    private float beatPulse = 0f;
    private float highPulse = 0f;
    private float prevRawBeat = 0f;
    private int beatFlip = 0;
    private float beatBorderAlpha = 0f;
    private float bgmVolume = 0.35f;
    private float sfxVolume = 0.65f;
    private int activeVolumeSlider = 0; // 0 = none, 1 = BGM, 2 = SFX
    private float sfxPreviewCooldown = 0f;
    private float lastSfxPreviewVol = -1f;
    private long lastClickSfxMs = 0L;
    private boolean mouseAimEnabled = true;
    private boolean borderlessFullscreen = false;
    private boolean gameOverSoundPlayed = false;

    private boolean mobileHudEnabled = false;
    private float beltScrollPx = 0f;
    private WasteItem highlightedItemP1 = null;
    private WasteItem highlightedItemP2 = null;
    private float menuAnimTick = 0f;
    private float mouseX = -1, mouseY = -1;
    private int toastTimer = 180;
    private String lastSeenFeedback = "";
    private static final float HUD_TICKET_POP = 0.36f;
    private static final float HUD_TICKET_SHRINK = 0.20f;
    private final List<HudTicketVisual> hudTickets = new ArrayList<>();
    private final com.badlogic.gdx.math.Matrix4 hudTicketMatrix = new com.badlogic.gdx.math.Matrix4();

    private static class HudTicketVisual {
        final WasteItem item;
        String displayTag;
        Color headerCol;
        float x, targetX;
        float animTimer = 0f;
        boolean removing = false;

        HudTicketVisual(WasteItem item, float x, Color headerCol) {
            this.item = item;
            this.displayTag = item.getDisplayTag();
            this.headerCol = headerCol;
            this.x = x;
            this.targetX = x;
        }

        float getScale() {
            if (!removing) {
                if (animTimer >= HUD_TICKET_POP) return 1f;
                float p = Math.max(0f, animTimer / HUD_TICKET_POP);
                float c1 = 1.65f;
                float c3 = c1 + 1f;
                return Math.max(0f, 1f + c3 * (float) Math.pow(p - 1f, 3) + c1 * (float) Math.pow(p - 1f, 2));
            }
            float p = Math.max(0f, animTimer / HUD_TICKET_SHRINK);
            return p * p;
        }
    }
    private final List<Rectangle> activeUiButtons = new ArrayList<>();
    private final java.util.Map<StationType, Long> activeStationSfxIds = new java.util.EnumMap<>(StationType.class);
    private final java.util.Map<StationType, Boolean> prevStationFinished = new java.util.EnumMap<>(StationType.class);
    private final java.util.Map<StationType, Integer> prevStationHealth = new java.util.EnumMap<>(StationType.class);
    private final java.util.Map<StationType, Boolean> prevStationBroken = new java.util.EnumMap<>(StationType.class);
    private boolean prevForkliftBusy = false;
    private boolean prevForkliftHaulingBin = false;
    private long forkliftEngineSfxId = -1L;
    private float forkliftEngineRamp = 0f;
    private float forkliftSnoreDelay = -1f;
    private int prevMistakeCount = 0;
    private final java.util.Map<BinType, Integer> prevBayValid = new java.util.EnumMap<>(BinType.class);
    private final java.util.Map<BinType, Integer> prevBayWrong = new java.util.EnumMap<>(BinType.class);

    private final boolean[] chargingThrow = { false, false };
    private final float[] throwHoldTimer = { 0f, 0f };
    private final float[] throwCharge = { 0f, 0f };
    private static final float THROW_HOLD_DELAY = 0.22f; // seconds before hold becomes a throw

    // Mode Select, Dual-Customize Onboarding & Visual Keyboard State
    private boolean customizeOnboardingFlow = false;
    private boolean customizeOnboardingNewSave = false;
    private boolean pendingNewSave = false;
    private ScreenState modeSelectBackState = ScreenState.MAIN_MENU;
    private int modeSelectChosen = -1; // -1 = none, 0 = Solo, 1 = Co-Op
    private float modeSelectConfirmTimer = 0f;
    private static final float MODE_SELECT_CONFIRM_DUR = 0.68f;
    private int customizePlayerIdx = 0; // 0 = Player 1, 1 = Player 2
    private int customizePreviewDirIdx = 0; // 0:DOWN, 1:RIGHT, 2:UP, 3:LEFT
    private static final Direction[] PREVIEW_DIRS = { Direction.DOWN, Direction.RIGHT, Direction.UP, Direction.LEFT };
    private boolean customizeExitConfirmOpen = false;
    private boolean prevCustomizeExitConfirm = false;
    private OperatorCosmetics.ColorSlot hexModalSlot = null;
    private boolean prevHexModalOpen = false;
    private String hexInputBuffer = "";
    private String hexInputError = "";
    private String hexInputStatus = "";
    private int hexCursor = 0;
    private int hexSelAnchor = 0;
    private boolean hexDraggingSelect = false;
    private long hexLastClickMs = 0L;
    private final Rectangle rectHexInputBox = new Rectangle(318, 226, 320, 44);
    private Rectangle hoveredColorSwatchRect = null;
    private final OperatorCosmetics savedCosmeticsSnapshotP1 = new OperatorCosmetics();
    private final OperatorCosmetics savedCosmeticsSnapshotP2 = new OperatorCosmetics();
    private ControlConfig.Action selectedBindAction = ControlConfig.Action.P1_UP;
    private boolean awaitingKeyRebind = false;

    // Roblox-style Controller D-Pad UI & HUD Navigation State
    private boolean uiNavActive = false;
    private Rectangle uiNavTarget = null;
    private float mapStickCooldown = 0f;

    // Background hover suppression + smooth UI/screen transition animations
    private boolean suppressHover = false;
    private ScreenState lastRenderedState = null;
    private ScreenState lastFullScreenState = null;
    private float uiAnimProgress = 1f;
    private float screenFadeAlpha = 0f;
    private float epilepsyTimer = 0f;
    private static final float EPILEPSY_TOTAL_SEC = 4.6f;
    private float introTimer = 0f;
    private boolean introJumpSfxPlayed = false;
    private boolean introChimeSfxPlayed = false;
    private float introWhiteRevealAlpha = 0f;
    private static final float INTRO_TOTAL_SEC = 3.15f;
    private float subModalAnimProgress = 1f;
    private float botHudAnimProgress = 1f;
    private boolean prevDeployPrompt = false;
    private ConfirmAction prevConfirmAction = ConfirmAction.NONE;
    private boolean prevDebriefOpen = false;
    private boolean prevBotHudExpanded = false;
    private final com.badlogic.gdx.math.Matrix4 uiTransform = new com.badlogic.gdx.math.Matrix4();
    private final com.badlogic.gdx.math.Matrix4 uiIdentity = new com.badlogic.gdx.math.Matrix4();
    private boolean uiTransformActive = false;
    private float uiTransformProgress = 1f;
    private float dimCurrentAlpha = 0f;
    private float subDimCurrentAlpha = 0f;
    private boolean dimDrawnThisFrame = false;
    private boolean subDimDrawnThisFrame = false;

    private static class VisualKey {
        final Rectangle rect;
        final String label;
        final int keycode;
        VisualKey(float x, float y, float w, float h, String label, int keycode) {
            this.rect = new Rectangle(x, y, w, h);
            this.label = label;
            this.keycode = keycode;
        }
    }
    private final List<VisualKey> visualKeys = new ArrayList<>();

    // NSMB Bird's-Eye Scrolling World Map State (2,800px wide scenic map with camera pan!)
    private static final float MAP_WORLD_WIDTH = 2850f;
    private final float[] mapNodeX = new float[20];
    private final float[] mapNodeY = new float[20];
    private int selectedMapNode = 0;
    private float mapAvatarX = 0, mapAvatarY = 0;
    private float mapCameraX = 0f;
    private boolean mapDeployPromptOpen = false;
    private boolean mapIntroTourActive = false;
    private float mapIntroTourProgress = 0f; // 0..1 forward camera pan, 1..2 return camera pan
    private boolean mapIntroPlayedThisSession = false;
    private int mapUnlockAnimFrom = -1, mapUnlockAnimTo = -1;
    private float mapUnlockAnimProgress = 0f;
    private boolean mapUnlockRoadSfxPlayed = false;
    private int mapUnlockLastRoadStep = -1;
    private boolean mapUnlockWalkAfterPave = true;

    private float mapPathPos = 0f;
    private float mapWalkAnimCycle = 0f;
    private Direction mapAvatarFacing = Direction.DOWN;
    private float mapP1RenderX = 0f, mapP1RenderY = 0f;
    private float mapP2X = 0f, mapP2Y = 0f;
    private float mapP2WalkCycle = 0f;
    private Direction mapP2Facing = Direction.DOWN;
    private boolean mapDragCandidate = false;
    private boolean mapDragging = false;
    private float mapDragStartX = 0f;
    private float mapDragLastX = 0f;
    private float mapDragTargetX = 0f;
    private float mapCamVelocityX = 0f;
    private float mapCamReturnDelay = 0f;
    private static final float MAP_CAM_RETURN_WAIT = 0.85f;
    private boolean mapZoomActive = false;
    private boolean mapZoomIn = true;
    private boolean mapZoomPanning = false;
    private float mapZoomProgress = 0f;
    private float mapZoomFocusX = 450f;
    private float mapZoomFocusY = 260f;

    private boolean mapSpeedUpActive = false;
    private boolean mapSpeedUpEligible = false;
    private float mapSpeedUpAnim = 0f;
    private float mapEndlessBtnAnim = 0f;
    private final com.badlogic.gdx.math.Matrix4 mapSpeedUpMatrix = new com.badlogic.gdx.math.Matrix4();

    private static class StageDrawEntry {
        final float sortY;
        final Runnable draw;
        StageDrawEntry(float sortY, Runnable draw) {
            this.sortY = sortY;
            this.draw = draw;
        }
    }
    private final List<StageDrawEntry> stageDrawQueue = new ArrayList<>(32);

    private boolean victoryCelebrationActive = false;
    private float victoryTimer = 0f;
    private float victoryPostCollectTimer = 0f;
    private int victoryDisplayedCredits = 0;
    private int victoryFinalCredits = 0;
    private int victoryCoinsTotal = 0;
    private int victoryCoinsCollected = 0;
    private float coinHudPopTimer = 0f;
    private float coinBounceSfxCooldown = 0f;
    private float coinCollectSfxCooldown = 0f;
    private int coinBounceSfxCount = 0;
    private static final int MAX_VICTORY_COINS = 85; // Keeps 80k+ payouts buttery smooth at 60 FPS
    private final List<ConfettiPiece> confetti = new ArrayList<>();
    private final List<VictoryCoin> victoryCoins = new ArrayList<>();
    private boolean creditAwardActive = false;
    private boolean recenterAwardCoinsOnMap = false;
    private int creditAwardDisplayed = 0;
    private int creditAwardFinal = 0;
    private int creditAwardTotalEarned = 0;
    private int creditAwardCoinsTotal = 0;
    private int creditAwardCoinsCollected = 0;
    private float creditAwardBadgePop = 0f;
    private float creditAwardSfxCooldown = 0f;
    private float creditAwardBannerTimer = 0f;
    private final List<VictoryCoin> creditAwardCoins = new ArrayList<>();
    private enum ParticleKind { SPARK, BURN, SPLASH, GREASE, DUST, DASH_WIND, SMOKE }
    private final List<FxParticle> fxParticles = new ArrayList<>();
    private float sparkEmitTimer = 0f;
    private float washerSplashTimer = 0f;
    private float emberEmitTimer = 0f;
    private float brokenSmokeTimer = 0f;
    private float rollTrailTimer = 0f;
    private float botOverdriveSparkTimer = 0f;
    private float itemBounceSfxCooldown = 0f;

    // Per-player dash angle & trail timers (supports both P1 & P2 in Co-Op)
    private final float[] prevPlayerX = { -1f, -1f };
    private final float[] prevPlayerY = { -1f, -1f };
    private final float[] playerDashAngle = { 0f, 0f };
    private final float[] playerDashAnimTime = { 0f, 0f };
    private final float[] dashTrailEmitTimer = { 0f, 0f };
    private final boolean[] prevPlayerDashing = { false, false };
    private final boolean[] prevDashReady = { true, true };
    private final float[] dashReadyFlashTimer = { 0f, 0f };
    private final float[] prevWalkCos = { 1f, 1f };
    private final float[] playerMoveSpeedFactor = { 0f, 0f };
    private float prevBotX = -1f, prevBotY = -1f;
    private float botWalkCycle = 0f;
    private float botMoveBlend = 0f;

    private static class FxParticle {
        float x, y, vx, vy, gravity;
        float age, life, size;
        float angle;
        ParticleKind kind;
        boolean flipX;

        FxParticle(float x, float y, float vx, float vy, float gravity, float life, float size, ParticleKind kind) {
            this(x, y, vx, vy, gravity, life, size, kind, 0f);
        }

        FxParticle(float x, float y, float vx, float vy, float gravity, float life, float size, ParticleKind kind, float angle) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.gravity = gravity;
            this.life = life;
            this.size = size;
            this.kind = kind;
            this.angle = angle;
            this.flipX = Math.random() < 0.5;
        }
    }

    private static class VictoryCoin {
        float x, y, z;
        float vx, vy, vz;
        float spawnDelay;
        float magnetDelay;
        float animTimer;
        float scale;
        int value;
        boolean spawned = false;
        boolean settled = false;
        int bounceCount = 0;
        boolean magnetizing = false;
        float magnetSpeed = 240f;

        VictoryCoin(float x, float y, float vx, float vy, float vz,
                    float spawnDelay, float magnetDelay, float scale, int value) {
            this.x = x;
            this.y = y;
            this.z = 12f;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            this.spawnDelay = spawnDelay;
            this.magnetDelay = magnetDelay;
            this.animTimer = (float) (Math.random() * 0.7f);
            this.scale = scale;
            this.value = value;
        }
    }

    private static class ConfettiPiece {
        float x, y, vx, vy, swayPhase;
        Color color;
        ConfettiPiece(float x, float y, Color color) {
            this.x = x;
            this.y = y;
            this.vx = (float) ((Math.random() - 0.5) * 3.5);
            this.vy = (float) (1.2 + Math.random() * 2.4);
            this.swayPhase = (float) (Math.random() * 6.28);
            this.color = color;
        }
    }

    private enum AndrewDemoAction {
        NONE, WAVE, GRAB_ITEM, DROP_IN_BIN, LOAD_MACHINE, WAKE_FORKLIFT, WAKE_FORKLIFT_SHOUT, INSPECT_INCINERATOR, INSPECT_BELT
    }

    private static class TutorialStep {
        final String topic;
        final String body;
        final float focusX, focusY;
        final float boxW, boxH;
        final boolean hasTrail;
        final float trailStartX, trailStartY;
        final float trailEndX, trailEndY;
        final float targetBoxW, targetBoxH;
        final Texture icon;
        final Color accent;
        final Runnable onComplete;
        final AndrewDemoAction demoAction;
        final WasteItem demoRealItem;
        final String demoItemTag;
        final BinType demoBinType;
        final StationType demoStationType;

        TutorialStep(String topic, String body, float focusX, float focusY,
                     float boxW, float boxH, Texture icon, Color accent, Runnable onComplete) {
            this(topic, body, focusX, focusY, boxW, boxH, false, 0f, 0f, 0f, 0f, 0f, 0f,
                    icon, accent, onComplete, AndrewDemoAction.NONE, null, null, null, null);
        }

        TutorialStep(String topic, String body, float focusX, float focusY,
                     float boxW, float boxH,
                     float trailStartX, float trailStartY,
                     float trailEndX, float trailEndY,
                     float targetBoxW, float targetBoxH,
                     Texture icon, Color accent, Runnable onComplete) {
            this(topic, body, focusX, focusY, boxW, boxH, true,
                    trailStartX, trailStartY, trailEndX, trailEndY, targetBoxW, targetBoxH,
                    icon, accent, onComplete, AndrewDemoAction.NONE, null, null, null, null);
        }

        private TutorialStep(String topic, String body, float focusX, float focusY,
                             float boxW, float boxH, boolean hasTrail,
                             float trailStartX, float trailStartY,
                             float trailEndX, float trailEndY,
                             float targetBoxW, float targetBoxH,
                             Texture icon, Color accent, Runnable onComplete,
                             AndrewDemoAction demoAction, WasteItem demoRealItem,
                             String demoItemTag, BinType demoBinType, StationType demoStationType) {
            this.topic = topic;
            this.body = body;
            this.focusX = focusX;
            this.focusY = focusY;
            this.boxW = boxW;
            this.boxH = boxH;
            this.hasTrail = hasTrail;
            this.trailStartX = trailStartX;
            this.trailStartY = trailStartY;
            this.trailEndX = trailEndX;
            this.trailEndY = trailEndY;
            this.targetBoxW = targetBoxW;
            this.targetBoxH = targetBoxH;
            this.icon = icon;
            this.accent = accent;
            this.onComplete = onComplete;
            this.demoAction = (demoAction != null) ? demoAction : AndrewDemoAction.NONE;
            this.demoRealItem = demoRealItem;
            this.demoItemTag = demoItemTag;
            this.demoBinType = demoBinType;
            this.demoStationType = demoStationType;
        }

        TutorialStep withDemo(AndrewDemoAction action, WasteItem realItem, String itemTag,
                              BinType binType, StationType stationType) {
            return new TutorialStep(topic, body, focusX, focusY, boxW, boxH, hasTrail,
                    trailStartX, trailStartY, trailEndX, trailEndY, targetBoxW, targetBoxH,
                    icon, accent, onComplete, action, realItem, itemTag, binType, stationType);
        }
    }

    private final java.util.Queue<TutorialStep> tutorialSteps = new java.util.ArrayDeque<>();
    private TutorialStep activeTutorialStep = null;
    private TutorialStep lingeringTrailStep = null;
    private float tutorialTrailFadeTimer = 0f;
    private float tutorialZoomProgress = 0f;
    private float tutorialFocusX = V_WIDTH / 2f;
    private float tutorialFocusY = V_HEIGHT / 2f;
    private float tutorialRevealChars = 0f;
    private float tutorialInputLock = 0f;
    private final com.badlogic.gdx.math.Matrix4 tutorialZoomMatrix = new com.badlogic.gdx.math.Matrix4();
    private final java.util.Set<BinType> shownSortingTutBins = java.util.EnumSet.noneOf(BinType.class);
    private boolean shownForkliftTut = false;
    private boolean shownMachineTutThisShift = false;
    private boolean shownEndlessTutThisShift = false;
    private int shopTourStep = -1;
    private float shopTourReveal = 0f;
    private float shopTourInputLock = 0f;
    private static final String[] SHOP_TOUR_LINES = {
            "Welcome to my workshop! Spend your credits here on permanent upgrades for your boots, machines, bins, and CleanerBot. They activate on your next shift.",
            "See that orange button down below? That switches over to my [#FFD93D]Power Up Loadout[] counter, where you can buy up to three tactical items before clocking in.",
            "You can pack up to three [#FFD93D]power ups[] for your next shift, like Hot Coffee for the forklift driver, a Chrono Can to slow time, or a Golden Stamp for double haul.",
            "As soon as your shift begins, I will toss all of your packed items onto the floor at once. Tap Action to use one, or hold Action to throw it. Browse away!"
    };
    private boolean shopGuideDialogueOpen = false;
    private boolean shopGuideArrowActive = false;
    private float shopGuideRevealChars = 0f;
    private float shopGuideInputLock = 0f;
    private float shopGuideAndrewX = -65f;
    private float shopGuideAndrewWalk = 0f;
    private Direction shopGuideAndrewFacing = Direction.RIGHT;
    private static final String SHOP_GUIDE_TOPIC = "";
    private static final String SHOP_GUIDE_BODY = "Nice work out there! You've got some solid credits saved up. Swing by my [#FFD93D]Shop[] to upgrade your gear or pack a [#FFD93D]power up[] for your next shift!";

    // Andrew (Guide & Shopkeeper NPC) state
    private final Player andrewNpc = new Player("Andrew");
    private enum AndrewFloorState { HIDDEN, CALLING_OUT, JUMPING_IN, WALKING_IN, PRESENT, TOSS_IN, TOSS_HOLD, WALKING_OUT }
    private final List<PowerUpType> andrewPendingTossTypes = new ArrayList<>();
    private float andrewTossHoldTimer = 0f;
    private float andrewTossGoalX = 400f, andrewTossGoalY = 260f;
    private boolean andrewStayAfterToss = false;
    private AndrewFloorState andrewFloorState = AndrewFloorState.HIDDEN;
    private float andrewX = -48f, andrewY = 230f;
    private float andrewTargetX = 64f, andrewTargetY = 230f;
    private float andrewWalkCycle = 0f;
    private Direction andrewFacing = Direction.RIGHT;
    private boolean andrewWaitingForProcessedSort = false;
    private float andrewExitDelay = -1f;
    private float andrewEntranceTimer = 0f;
    private int andrewCallStage = 0;
    private float andrewJumpStartX = -46f;
    private float andrewJumpEndX = 58f;
    private float andrewJumpHeight = 0f;
    private boolean shownAndrewIntroThisShift = false;
    private final List<TutorialStep> lastTutorialSequence = new ArrayList<>();
    private String lastAndrewReminderText = "";
    private Texture lastAndrewReminderIcon = null;
    private Color lastAndrewReminderAccent = Color.GOLD;
    private final java.util.Deque<float[]> andrewPath = new java.util.ArrayDeque<>();
    private float andrewLookTargetX = -1f, andrewLookTargetY = -1f;
    private boolean andrewStepActionDone = false;
    private float andrewActionHopTimer = 0f;
    private WasteItem andrewHeldRealItem = null;
    private String andrewDemoItemTag = null;
    private float forkliftJumpTimer = 0f;
    private float forkliftWakePauseTimer = 0f;
    private boolean forkliftWakeSnorePlayed = false;
    private boolean forkliftForceAwakeVisual = false;
    private Runnable forkliftWakePendingOnComplete = null;
    private float prevForkliftTrackX = -999f, prevForkliftTrackY = -999f;
    private boolean forkliftActuallyMoving = false;
    private float forkliftWheelPhase = 0f;
    private final com.badlogic.gdx.math.Matrix4 forkliftJumpMatrix = new com.badlogic.gdx.math.Matrix4();
    private WasteItem playerPracticeItem = null;
    private BinType playerPracticeBin = null;
    private StationType playerPracticeStation = null;
    private boolean playerPracticeWaitingSpawn = false;
    private float playerPracticeWaitTimer = 0f;

    private String shopBubbleText = "";
    private Color shopBubbleAccent = Color.GOLD;
    private float shopBubbleReveal = 0f;
    private float shopAndrewJumpTimer = 0f;
    private int shopTipCycle = 0;

    private boolean shopLoadoutTab = false;
    private final Rectangle btnShopBoots   = new Rectangle(282, 104, 534, 70);
    private final Rectangle btnShopStation = new Rectangle(282, 182, 534, 70);
    private final Rectangle btnShopHoppers = new Rectangle(282, 260, 534, 70);
    private final Rectangle btnShopBot     = new Rectangle(282, 338, 534, 72);
    private final Rectangle btnShopTab     = new Rectangle(282, 424, 260, 44);
    private final Rectangle btnShopBack    = new Rectangle(556, 424, 260, 44);
    private final Rectangle rectShopAndrew = new Rectangle(90, 224, 174, 168);

    private boolean doorTransitionActive = false;
    private float doorProgress = 0f;
    private boolean doorClosing = true;
    private int doorHoldTimer = 0;
    private float doorPlateAnim = 0f;
    private float doorShake = 0f;
    private float countdownTimer = 0f;
    private float countdownBeatDur = 0.90f;
    private int countdownStage = 0;        // 3 -> 2 -> 1 -> 0 (GO!)
    private float countdownBeatAge = 0f;
    private float goBannerTimer = 0f;      // Plays over live gameplay right as GO! explodes
    private float breakBannerTimer = 0f;   // Plays over live gameplay when Endless Break starts
    private int lastBreakLeadStage = 0;
    private float breakLeadBeatAge = 0f;
    private int lastBreakEndStage = 0;
    private float breakEndBeatAge = 0f;
    private float countdownShake = 0f;
    private float countdownFlashAlpha = 0f;
    private final List<FxParticle> countdownParticles = new ArrayList<>();
    private final com.badlogic.gdx.math.Matrix4 countdownMatrix = new com.badlogic.gdx.math.Matrix4();
    private Runnable onDoorClosedCallback = null;

    private boolean cloudTransitionActive = false;
    private float cloudProgress = 0f;
    private boolean cloudClosing = true;
    private int cloudHoldTimer = 0;
    private Runnable onCloudCoveredCallback = null;

    private static final String[] MENU_TIPS = {
            "Welcome to Scrapyard Shift!",
            "Tip: Hold Action to charge throw scrap into machines!",
            "Tip: Quick tap Action for a flat toss, or hold for an arc!",
            "Tip: Processed scrap is worth 4x Haul value when sorted!",
            "Tip: Wake up the sleeping forklift driver once a bin has 4+ items!",
            "Tip: Walk up to Bins to sort. Throwing into them won't work!",
            "Tip: Aimed at an empty machine? Watch for the green lock on!",
            "Tip: Wrong items break machines. Interact to repair them!",
            "Tip: Don't let scrap reach the incinerator or you lose 5% HP!",
            "Tip: Conveyor speed ramps up 4x across every 5:00 shift!",
            "Tip: Upgrade CleanerBot in the Shop to automate your shift!",
            "Tip: CleanerBot Lv.4 runs machines and Lv.7 wakes the forklift!",
            "Tip: Shop upgrades activate right after your current shift!",
            "Tip: Pack up to 3 Power Ups in Andrew's Workshop before clocking in!",
            "Tip: Click a packed Loadout slot in the Shop to refund and swap it!",
            "Tip: Tap Action to use a Power Up, or hold Action to throw it!",
            "Tip: Beat all 20 facilities to unlock Endless Overtime and the Master Crown!",
            "Tip: In Endless Mode, floor clutter rots fast and machines take wear!",
            "Tip: Give Hot Coffee to the Forklift Driver for automatic bin hauling!",
            "Tip: Toss a Supercharger to CleanerBot for 2x speed and near instant grabs!",
            "Tip: Drink a Chrono Can to slow time while you move at full speed!",
            "Tip: Pop a Golden Wrench to fix a damaged machine or run all machines 3x faster!",
            "Tip: Stamp a bin with the Golden Stamp so its next haul counts double!",
            "Tip: Stacking extra Power Ups adds even more time to active buffs!",
            "Tip: Controllers are supported!",
            "Tip: Customize your operator anytime from the World Map!",
            "Tip: Press F11 anytime to toggle Borderless Fullscreen!"
    };

    private static final float MENU_TIP_INTERVAL = 9.0f; // Slower tip rotation (9s)
    private static final float MENU_TIP_SHRINK = 0.20f;  // Shrink-out duration
    private static final float MENU_TIP_POP = 0.36f;     // Bouncy pop-in duration
    private float menuTipTimer = MENU_TIP_POP;
    private int menuTipIndex = 0;
    private final com.badlogic.gdx.math.Matrix4 menuTipMatrix = new com.badlogic.gdx.math.Matrix4();
    private final float[] lightConeVerts = new float[20];

    // Main Menu Hover Icon Animation State
    private float playIconPhase = 0f;
    private float playIconOffsetX = 0f;
    private float savesIconPhase = 0f;
    private float savesIconOffsetY = 0f;
    private float savesIconTilt = 0f;
    private float exitIconPhase = 0f;
    private float exitIconOffsetX = 0f;
    private float optionsGearAngle = 0f;
    private float optionsGearVel = 0f;
    private float optionsGearSpinTimer = 0f;
    private float optionsGearIdleTimer = 0f;

    private enum ConfirmAction { NONE, LOAD_SLOT, SAVE_OVERWRITE, DELETE_SLOT }
    private ConfirmAction pendingConfirmAction = ConfirmAction.NONE;
    private int pendingConfirmSlot = -1;
    private boolean confirmSyncExternalFile = true;

    private volatile boolean fileDialogOpen = false;
    private String saveSlotStatusMsg = "";
    private Color saveSlotStatusCol = Color.CYAN;
    private float saveSlotStatusTimer = 0f;

    private WorkStation activeMinigameStation = null;
    private final List<Rectangle> washerValves = new ArrayList<>();
    private float sawMarkerPos = 0.5f;
    private float sawMarkerDir = 1.0f;
    private int sawHitsRemaining = 3;
    private final float[] plasmaHeat = { 0.85f, 0.90f, 0.80f };

    // Clean 4-Button Main Menu (centered at x=186 inside the 38..334 console)
    private final Rectangle btnMenuPlay    = new Rectangle(58, 198, 256, 50);
    private final Rectangle btnMenuSaves   = new Rectangle(58, 262, 256, 50);
    private final Rectangle btnMenuOptions = new Rectangle(58, 326, 256, 50);
    private final Rectangle btnMenuQuit    = new Rectangle(58, 390, 256, 50);
    private final Rectangle btnMenuTip     = new Rectangle(355, 430, 510, 52);

    // Mode Select Modal (Singleplayer vs Co-Op)
    private final Rectangle btnModeSingle = new Rectangle(190, 185, 240, 145);
    private final Rectangle btnModeCoop   = new Rectangle(470, 185, 240, 145);
    private final Rectangle btnModeBack   = new Rectangle(330, 358, 240, 42);

    private final Rectangle btnHudPause     = new Rectangle(832, 10, 58, 30);
    private final Rectangle btnHudSkipBreak = new Rectangle(776, 46, 114, 28);

    // World Map HUD Buttons (Includes Shop, Customize, & Saves)
    private final Rectangle btnMapDeploy    = new Rectangle(430, 444, 170, 48);
    private final Rectangle btnMapShop      = new Rectangle(608, 444, 76, 48);
    private final Rectangle btnMapCustomize = new Rectangle(692, 444, 100, 48);
    private final Rectangle btnMapSaves     = new Rectangle(800, 444, 72, 48);
    private final Rectangle btnMapBack      = new Rectangle(24, 16, 120, 36);
    private final Rectangle btnMapEndless   = new Rectangle(706, 54, 174, 38);

    private final Rectangle btnMapSpeedUp   = new Rectangle(736, 52, 144, 44);
    // Facility Interior Preview Screen Buttons
    private final Rectangle btnPreviewBack   = new Rectangle(46, 433, 142, 48);
    private final Rectangle btnPreviewShop   = new Rectangle(600, 433, 94, 48);
    private final Rectangle btnPreviewDeploy = new Rectangle(702, 433, 152, 48);

    private final Rectangle btnPauseResume  = new Rectangle(310, 155, 280, 42);
    private final Rectangle btnPauseRestart = new Rectangle(310, 207, 280, 42);
    private final Rectangle btnPauseSaves   = new Rectangle(310, 259, 280, 42);
    private final Rectangle btnPauseOptions = new Rectangle(310, 311, 280, 42);
    private final Rectangle btnPauseMenu    = new Rectangle(310, 363, 280, 42);

    private final Rectangle btnPostNext      = new Rectangle(176, 304, 264, 46);
    private final Rectangle btnPostShop      = new Rectangle(460, 304, 264, 46);
    private final Rectangle btnPostCustomize = new Rectangle(176, 357, 264, 46);
    private final Rectangle btnPostSaves     = new Rectangle(460, 357, 264, 46);
    private final Rectangle btnPostOptions   = new Rectangle(176, 410, 264, 46);
    private final Rectangle btnPostMenu      = new Rectangle(460, 410, 264, 46);

    // Options Modal Controls (Includes Borderless Fullscreen & Controls/Keybinds Screen!)
    private final Rectangle sliderBgmBar    = new Rectangle(280, 132, 340, 20);
    private final Rectangle sliderSfxBar    = new Rectangle(280, 184, 340, 20);
    private final Rectangle btnToggleAim    = new Rectangle(250, 218, 400, 34);
    private final Rectangle btnToggleFull   = new Rectangle(250, 260, 400, 34);
    private final Rectangle btnOpenControls = new Rectangle(250, 302, 400, 38);

    // Controls / Visual Keyboard Footer Buttons
    private final Rectangle btnCtrlPadAssign = new Rectangle(42, 434, 340, 42);
    private final Rectangle btnCtrlReset     = new Rectangle(396, 434, 210, 42);
    private final Rectangle btnCtrlBack      = new Rectangle(620, 434, 238, 42);

    // Left-Side Digital CleanerBot Control HUD (Visible when CleanerBot Lv.1+)
    private boolean botHudExpanded = false;
    private final Rectangle rectBotHudPanel  = new Rectangle(8, 104, 148, 168);
    private final Rectangle btnBotHudTab     = new Rectangle(8, 104, 46, 52);
    private final Rectangle btnBotHudToggle  = new Rectangle(126, 110, 24, 22);
    private final Rectangle btnBotPriority   = new Rectangle(16, 140, 132, 24);
    private final Rectangle btnBotToggleBins = new Rectangle(16, 170, 132, 28);
    private final Rectangle btnBotToggleMach = new Rectangle(16, 203, 132, 28);
    private final Rectangle btnBotToggleFork = new Rectangle(16, 236, 132, 28);

    private final Rectangle btnDebriefRetry = new Rectangle(190, 415, 165, 44);
    private final Rectangle btnDebriefShop  = new Rectangle(368, 415, 165, 44);
    private final Rectangle btnDebriefMenu  = new Rectangle(546, 415, 165, 44);

    private float debriefLogScroll = 0f;
    private float debriefLogScrollTarget = 0f;
    private float debriefLogMaxScroll = 0f;
    private boolean debriefLogDragging = false;
    private float debriefLogDragGrabY = 0f;
    private final Rectangle debriefScrollTrackRect = new Rectangle();
    private final Rectangle debriefScrollThumbRect = new Rectangle();
    private final Rectangle debriefScissorArea = new Rectangle();
    private final Rectangle debriefScissorOut = new Rectangle();

    @Override
    public void create() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(V_WIDTH, V_HEIGHT, camera);
        camera.position.set(V_WIDTH / 2f, V_HEIGHT / 2f, 0);
        camera.update();

        batch = new SpriteBatch();
        pipeCutoutShader = createPipeCutoutShader();
        timeStopShader = createTimeStopShader();
        glyphLayout = new GlyphLayout();
        assets = new GdxAssets();
        controls = new ControlConfig();
        bgmVolume = controls.getBgmVolume() < 0.01f ? 0f : controls.getBgmVolume();
        sfxVolume = controls.getSfxVolume() < 0.01f ? 0f : controls.getSfxVolume();
        initVisualKeyboard();
        andrewNpc.getCosmetics().applyGuideAndrew();
        controller = new GameController("Operator Paul");
        controller.setInLockerRoom(false);
        controller.applyStageLayout();
        initWorldMapNodes();

        toggleBorderlessFullscreen();
        syncBackgroundMusic();

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                Vector3 world = viewport.unproject(new Vector3(screenX, screenY, 0));
                float nx = world.x;
                float ny = V_HEIGHT - world.y;
                if (uiNavActive && Math.hypot(nx - mouseX, ny - mouseY) > 6f) {
                    uiNavActive = false;
                    uiNavTarget = null;
                }
                mouseX = nx;
                mouseY = ny;
                if (screenState == ScreenState.PLAYING && isEffectiveMouseAim()
                        && !isGameplayPausedByTransition() && !isWaitingForInitialTutorialItem()) {
                    controller.getPlayer().aimAt(mouseX, mouseY);
                }
                return true;
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                Vector3 world = viewport.unproject(new Vector3(screenX, screenY, 0));
                mouseX = world.x;
                mouseY = V_HEIGHT - world.y;
                if (screenState == ScreenState.WORLD_MAP && mapDragCandidate && !mapDeployPromptOpen && mapUnlockAnimTo == -1) {
                    if (!mapDragging && Math.abs(mouseX - mapDragStartX) > 6f) {
                        mapDragging = true;
                        mapIntroTourActive = false;
                        mapDragTargetX = mapCameraX;
                        mapDragLastX = mouseX;
                    }
                    if (mapDragging) {
                        float dx = mouseX - mapDragLastX;
                        mapDragTargetX = Math.max(0f, Math.min(MAP_WORLD_WIDTH - V_WIDTH, mapDragTargetX - dx));
                        mapDragLastX = mouseX;
                        mapCamReturnDelay = MAP_CAM_RETURN_WAIT;
                    }
                } else if (screenState == ScreenState.CUSTOMIZE && hexModalSlot != null && hexDraggingSelect) {
                    hexCursor = getHexCharIndexAt(mouseX);
                } else if (isDebriefOpen() && debriefLogDragging) {
                    updateDebriefScrollFromDrag(mouseY);
                } else if (screenState == ScreenState.OPTIONS && activeVolumeSlider != 0) {
                    updateVolumeSliders(mouseX, mouseY, true);
                } else if (screenState == ScreenState.PLAYING && isEffectiveMouseAim()
                        && !isGameplayPausedByTransition() && !isWaitingForInitialTutorialItem()) {
                    controller.getPlayer().aimAt(mouseX, mouseY);
                }
                return true;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                Vector3 world = viewport.unproject(new Vector3(screenX, screenY, 0));
                mouseX = world.x;
                mouseY = V_HEIGHT - world.y;
                handleMouseDown(mouseX, mouseY);
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                if (isDebriefOpen()) {
                    scrollDebriefLog(amountY * 34f);
                    return true;
                }
                return false;
            }

            @Override
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
                hexDraggingSelect = false;
                debriefLogDragging = false;
                if (screenState == ScreenState.OPTIONS && activeVolumeSlider != 0) {
                    boolean wasSfx = (activeVolumeSlider == 2);
                    activeVolumeSlider = 0;
                    controls.setAudioVolumes(bgmVolume, sfxVolume);
                    controls.save();
                    if (wasSfx && sfxVolume > 0.005f && sfxPreviewCooldown <= 0.07f) {
                        playSfx(assets.sfxClick, 0.90f + sfxVolume * 0.25f, 1.0f);
                    }
                }
                if (screenState == ScreenState.WORLD_MAP && mapDragCandidate) {
                    boolean wasDragging = mapDragging;
                    mapDragCandidate = false;
                    mapDragging = false;
                    if (!wasDragging && !mapDeployPromptOpen && mapUnlockAnimTo == -1) {
                        handleWorldMapNodeClick(mouseX, mouseY);
                    }
                }
                if (chargingThrow[0] && screenState == ScreenState.PLAYING) {
                    releaseThrowOrPlace(0);
                }
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                handleKeyPress(keycode);
                return true;
            }

            @Override
            public boolean keyTyped(char character) {
                if (screenState == ScreenState.CUSTOMIZE && hexModalSlot != null) {
                    boolean ctrl = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
                            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
                    if (!ctrl && ((character >= '0' && character <= '9')
                            || (character >= 'a' && character <= 'f')
                            || (character >= 'A' && character <= 'F'))) {
                        insertHexChars(String.valueOf(Character.toUpperCase(character)), false);
                    }
                    return true;
                }
                return false;
            }

            @Override
            public boolean keyUp(int keycode) {
                if (screenState == ScreenState.PLAYING) {
                    if (keycode == controls.getKey(ControlConfig.Action.P1_ACTION) && chargingThrow[0]) {
                        releaseThrowOrPlace(0);
                    }
                    if (controller.isCoopMode() && keycode == controls.getKey(ControlConfig.Action.P2_ACTION) && chargingThrow[1]) {
                        releaseThrowOrPlace(1);
                    }
                }
                return true;
            }
        });
    }

    private void initVisualKeyboard() {
        visualKeys.clear();
        float startX = 42f;
        float kw = 40f, kh = 28f, gap = 2f;

        // Row 0: Numbers + Backspace
        String[] r0Lbl = {"1","2","3","4","5","6","7","8","9","0","-","="};
        int[] r0Code = {
                Input.Keys.NUM_1, Input.Keys.NUM_2, Input.Keys.NUM_3, Input.Keys.NUM_4,
                Input.Keys.NUM_5, Input.Keys.NUM_6, Input.Keys.NUM_7, Input.Keys.NUM_8,
                Input.Keys.NUM_9, Input.Keys.NUM_0, Input.Keys.MINUS, Input.Keys.EQUALS
        };
        float x = startX;
        for (int i = 0; i < r0Lbl.length; i++) {
            visualKeys.add(new VisualKey(x, 228f, kw, kh, r0Lbl[i], r0Code[i]));
            x += kw + gap;
        }
        visualKeys.add(new VisualKey(x, 228f, 80f, kh, "BKSP", Input.Keys.BACKSPACE));

        // Row 1: TAB + QWERTY
        String[] r1Lbl = {"Q","W","E","R","T","Y","U","I","O","P","[","]"};
        int[] r1Code = {
                Input.Keys.Q, Input.Keys.W, Input.Keys.E, Input.Keys.R, Input.Keys.T, Input.Keys.Y,
                Input.Keys.U, Input.Keys.I, Input.Keys.O, Input.Keys.P, Input.Keys.LEFT_BRACKET, Input.Keys.RIGHT_BRACKET
        };
        x = startX;
        visualKeys.add(new VisualKey(x, 260f, 56f, kh, "TAB", Input.Keys.TAB));
        x += 56f + gap;
        for (int i = 0; i < r1Lbl.length; i++) {
            visualKeys.add(new VisualKey(x, 260f, kw, kh, r1Lbl[i], r1Code[i]));
            x += kw + gap;
        }

        // Row 2: CAPS + ASDFGHJKL + ENTER
        String[] r2Lbl = {"A","S","D","F","G","H","J","K","L",";","'"};
        int[] r2Code = {
                Input.Keys.A, Input.Keys.S, Input.Keys.D, Input.Keys.F, Input.Keys.G, Input.Keys.H,
                Input.Keys.J, Input.Keys.K, Input.Keys.L, Input.Keys.SEMICOLON, Input.Keys.APOSTROPHE
        };
        x = startX;
        visualKeys.add(new VisualKey(x, 292f, 64f, kh, "CAPS", Input.Keys.CAPS_LOCK));
        x += 64f + gap;
        for (int i = 0; i < r2Lbl.length; i++) {
            visualKeys.add(new VisualKey(x, 292f, kw, kh, r2Lbl[i], r2Code[i]));
            x += kw + gap;
        }
        visualKeys.add(new VisualKey(x, 292f, 78f, kh, "ENTER", Input.Keys.ENTER));

        // Row 3: L-SHIFT + ZXCVBNM + R-SHIFT
        String[] r3Lbl = {"Z","X","C","V","B","N","M",",",".","/"};
        int[] r3Code = {
                Input.Keys.Z, Input.Keys.X, Input.Keys.C, Input.Keys.V, Input.Keys.B,
                Input.Keys.N, Input.Keys.M, Input.Keys.COMMA, Input.Keys.PERIOD, Input.Keys.SLASH
        };
        x = startX;
        visualKeys.add(new VisualKey(x, 324f, 76f, kh, "L-SHF", Input.Keys.SHIFT_LEFT));
        x += 76f + gap;
        for (int i = 0; i < r3Lbl.length; i++) {
            visualKeys.add(new VisualKey(x, 324f, kw, kh, r3Lbl[i], r3Code[i]));
            x += kw + gap;
        }
        visualKeys.add(new VisualKey(x, 324f, 92f, kh, "R-SHF", Input.Keys.SHIFT_RIGHT));

        // Row 4: Modifiers + SPACE
        x = startX;
        visualKeys.add(new VisualKey(x, 356f, 64f, kh, "L-CTL", Input.Keys.CONTROL_LEFT));  x += 66f;
        visualKeys.add(new VisualKey(x, 356f, 56f, kh, "L-ALT", Input.Keys.ALT_LEFT));      x += 58f;
        visualKeys.add(new VisualKey(x, 356f, 280f, kh, "SPACE", Input.Keys.SPACE));        x += 282f;
        visualKeys.add(new VisualKey(x, 356f, 56f, kh, "R-ALT", Input.Keys.ALT_RIGHT));     x += 58f;
        visualKeys.add(new VisualKey(x, 356f, 64f, kh, "R-CTL", Input.Keys.CONTROL_RIGHT));

        // Arrow Keys Cluster (Right Side)
        visualKeys.add(new VisualKey(750f, 324f, 48f, kh, "UP", Input.Keys.UP));
        visualKeys.add(new VisualKey(698f, 356f, 48f, kh, "LEFT", Input.Keys.LEFT));
        visualKeys.add(new VisualKey(750f, 356f, 48f, kh, "DOWN", Input.Keys.DOWN));
        visualKeys.add(new VisualKey(802f, 356f, 48f, kh, "RIGHT", Input.Keys.RIGHT));
    }

    // 2,850px Scrolling Highway across Cebu & Mactan (Camera pans horizontally across all 20 facilities!)
    private void initWorldMapNodes() {
        float[] relX = { 76f, 192f, 308f, 424f };
        float[][] islandY = {
                { 288f, 336f, 316f, 266f }, // Island 0: Coastal
                { 258f, 314f, 342f, 286f }, // Island 1: Industrial
                { 268f, 250f, 328f, 300f }, // Island 2: Harbor
                { 284f, 338f, 278f, 254f }, // Island 3: Mountain
                { 268f, 328f, 314f, 260f }  // Island 4: Mega-Core
        };
        for (int b = 0; b < 5; b++) {
            float bx = 70f + b * 550f;
            for (int k = 0; k < 4; k++) {
                int idx = b * 4 + k;
                mapNodeX[idx] = bx + relX[k];
                mapNodeY[idx] = islandY[b][k];
            }
        }
        snapMapAvatarToNode(controller.getCurrentLevelIndex());
    }

    private float evalCatmullRom(float p0, float p1, float p2, float p3, float t) {
        float t2 = t * t;
        float t3 = t2 * t;
        return 0.5f * ((2f * p1)
                + (-p0 + p2) * t
                + (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2
                + (-p0 + 3f * p1 - 3f * p2 + p3) * t3);
    }

    private float evalMapPathX(int segIdx, float t) {
        int i0 = Math.max(0, segIdx - 1);
        int i1 = segIdx;
        int i2 = Math.min(19, segIdx + 1);
        int i3 = Math.min(19, segIdx + 2);
        return evalCatmullRom(mapNodeX[i0], mapNodeX[i1], mapNodeX[i2], mapNodeX[i3], t);
    }

    private float evalMapPathY(int segIdx, float t) {
        int i0 = Math.max(0, segIdx - 1);
        int i1 = segIdx;
        int i2 = Math.min(19, segIdx + 1);
        int i3 = Math.min(19, segIdx + 2);
        return evalCatmullRom(mapNodeY[i0], mapNodeY[i1], mapNodeY[i2], mapNodeY[i3], t);
    }

    private float evalMapPosX(float pathPos) {
        float clamped = Math.max(0f, Math.min(19f, pathPos));
        int seg = Math.min(18, (int) clamped);
        return evalMapPathX(seg, clamped - seg);
    }

    private float evalMapPosY(float pathPos) {
        float clamped = Math.max(0f, Math.min(19f, pathPos));
        int seg = Math.min(18, (int) clamped);
        return evalMapPathY(seg, clamped - seg);
    }

    private boolean isMapAvatarWalking() {
        return Math.abs(selectedMapNode - mapPathPos) > 0.008f;
    }

    private void snapMapAvatarToNode(int nodeIdx) {
        selectedMapNode = Math.max(0, Math.min(19, nodeIdx));
        controller.setCurrentLevelIndex(selectedMapNode);
        mapPathPos = selectedMapNode;
        mapAvatarX = evalMapPosX(mapPathPos);
        mapAvatarY = evalMapPosY(mapPathPos);
        mapAvatarFacing = Direction.DOWN;
        mapWalkAnimCycle = 0f;
        mapP1RenderX = controller.isCoopMode() ? (mapAvatarX - 16f) : mapAvatarX;
        mapP1RenderY = mapAvatarY;
        mapP2X = mapAvatarX + 16f;
        mapP2Y = mapAvatarY;
        mapP2WalkCycle = 0f;
        mapP2Facing = Direction.DOWN;
        mapCamReturnDelay = 0f;
        mapCamVelocityX = 0f;
        mapDragCandidate = false;
        mapDragging = false;
        mapCameraX = Math.max(0f, Math.min(MAP_WORLD_WIDTH - V_WIDTH, mapAvatarX - V_WIDTH / 2f));
        mapDragTargetX = mapCameraX;
        mapSpeedUpActive = false;
    }

    private void stepMapSelection(int delta) {
        if (isMapAvatarWalking()) return;
        int maxUnl = controller.getMaxUnlockedLevel();
        int next = Math.max(0, Math.min(maxUnl, selectedMapNode + delta));
        if (next != selectedMapNode) {
            mapSpeedUpEligible = false;
            selectedMapNode = next;
            controller.setCurrentLevelIndex(selectedMapNode);
            mapCamReturnDelay = 0f;
            mapCamVelocityX = 0f;
            playSfx(assets.sfxGrab, delta > 0 ? 1.1f : 0.95f);
        }
    }

    private void handleWorldMapNodeClick(float mx, float my) {
        if (isMapAvatarWalking()) return;
        float worldClickX = mx + mapCameraX;
        for (int i = 0; i < 20; i++) {
            if (Math.hypot(worldClickX - mapNodeX[i], my - mapNodeY[i]) <= 34f) {
                if (i <= controller.getMaxUnlockedLevel()) {
                    mapCamReturnDelay = 0f;
                    mapCamVelocityX = 0f;
                    if (selectedMapNode == i) {
                        startFacilityPreviewZoom();
                    } else {
                        mapSpeedUpEligible = Math.abs(i - mapPathPos) >= 1.95f;
                        selectedMapNode = i;
                        controller.setCurrentLevelIndex(selectedMapNode);
                        playSfx(assets.sfxGrab, 1.1f);
                    }
                } else {
                    playSfx(assets.sfxError, 1.0f);
                }
                return;
            }
        }
    }

    private void startFacilityPreviewZoom() {
        startFacilityPreviewZoom(true);
    }

    private void startFacilityPreviewZoom(boolean playClick) {
        if (mapZoomActive || mapIntroTourActive || mapUnlockAnimTo != -1 || isMapAvatarWalking()) return;
        float maxCam = MAP_WORLD_WIDTH - V_WIDTH;
        float targetCam = Math.max(0f, Math.min(maxCam, mapNodeX[selectedMapNode] - V_WIDTH / 2f));
        mapZoomPanning = Math.abs(targetCam - mapCameraX) > 6f;
        mapZoomFocusX = Math.max(40f, Math.min(V_WIDTH - 40f, mapNodeX[selectedMapNode] - mapCameraX));
        mapZoomFocusY = Math.max(60f, Math.min(V_HEIGHT - 60f, mapNodeY[selectedMapNode] - 8f));
        mapZoomActive = true;
        mapZoomIn = true;
        mapZoomProgress = 0f;
        mapDragCandidate = false;
        mapDragging = false;
        mapCamVelocityX = 0f;
        mapCamReturnDelay = 0f;
        mapSpeedUpActive = false;
        uiNavActive = false;
        uiNavTarget = null;
        if (playClick) {
            playSfx(assets.sfxClick, 1.15f);
        }
    }

    private void exitFacilityPreviewToMap() {
        if (mapZoomActive) return;
        mapZoomPanning = false;
        mapZoomFocusX = Math.max(40f, Math.min(V_WIDTH - 40f, mapNodeX[selectedMapNode] - mapCameraX));
        mapZoomFocusY = Math.max(60f, Math.min(V_HEIGHT - 60f, mapNodeY[selectedMapNode] - 8f));
        mapZoomActive = true;
        mapZoomIn = false;
        mapZoomProgress = 1.0f;
        uiNavActive = false;
        uiNavTarget = null;
        screenState = ScreenState.WORLD_MAP;
        lastFullScreenState = ScreenState.WORLD_MAP;
        screenFadeAlpha = 0f;
        syncBackgroundMusic();
    }

    private void updateMapAvatarPositions(float dtMap, boolean walkingRoad, float speedMul) {
        // P1 smoothly steps between road center (walking) and left idle slot (Co-Op stopped)
        float p1TargetX = (walkingRoad || !controller.isCoopMode()) ? mapAvatarX : (mapAvatarX - 16f);
        float p1TargetY = mapAvatarY;
        float dx1 = p1TargetX - mapP1RenderX;
        float dy1 = p1TargetY - mapP1RenderY;
        float d1 = (float) Math.hypot(dx1, dy1);

        if (walkingRoad) {
            float step1 = Math.min(d1, Math.max(210f * speedMul, d1 * 12f * speedMul) * dtMap);
            if (d1 > 0.5f) {
                mapP1RenderX += (dx1 / d1) * step1;
                mapP1RenderY += (dy1 / d1) * step1;
            } else {
                mapP1RenderX = p1TargetX;
                mapP1RenderY = p1TargetY;
            }
        } else if (d1 > 1.2f) {
            float step1 = Math.min(d1, 115f * dtMap);
            mapP1RenderX += (dx1 / d1) * step1;
            mapP1RenderY += (dy1 / d1) * step1;
            mapAvatarFacing = (dx1 >= 0f) ? Direction.RIGHT : Direction.LEFT;
            mapWalkAnimCycle += dtMap * 10.5f;
        } else {
            mapP1RenderX = p1TargetX;
            mapP1RenderY = p1TargetY;
            mapAvatarFacing = Direction.DOWN;
            mapWalkAnimCycle = 0f;
        }

        // P2 trails smoothly along the road behind P1, then walks into place beside P1 on arrival
        if (controller.isCoopMode()) {
            float p2TargetX, p2TargetY;
            if (walkingRoad) {
                float trailPos = Math.max(0f, Math.min(19f, mapPathPos + (mapAvatarFacing == Direction.RIGHT ? -0.22f : 0.22f)));
                p2TargetX = evalMapPosX(trailPos);
                p2TargetY = evalMapPosY(trailPos);
            } else {
                p2TargetX = mapAvatarX + 16f;
                p2TargetY = mapAvatarY;
            }

            float dx2 = p2TargetX - mapP2X;
            float dy2 = p2TargetY - mapP2Y;
            float d2 = (float) Math.hypot(dx2, dy2);
            if (d2 > 1.2f) {
                float speed2 = walkingRoad
                        ? Math.max(155f * speedMul, d2 * 6.5f * speedMul)
                        : Math.max(115f, d2 * 3.8f);
                float step2 = Math.min(d2, speed2 * dtMap);
                mapP2X += (dx2 / d2) * step2;
                mapP2Y += (dy2 / d2) * step2;
                mapP2Facing = (Math.abs(dx2) > 1.0f)
                        ? (dx2 > 0f ? Direction.RIGHT : Direction.LEFT)
                        : (walkingRoad ? mapAvatarFacing : Direction.DOWN);
                mapP2WalkCycle += dtMap * (10.5f * (walkingRoad ? Math.min(1.85f, speedMul) : 1.0f));
            } else {
                mapP2X = p2TargetX;
                mapP2Y = p2TargetY;
                mapP2Facing = walkingRoad ? mapAvatarFacing : Direction.DOWN;
                if (walkingRoad) {
                    mapP2WalkCycle += dtMap * (10.5f * Math.min(1.85f, speedMul));
                } else {
                    mapP2WalkCycle = 0f;
                }
            }
        }

        float p1TargetFac = walkingRoad ? Math.min(2.3f, speedMul) : (mapWalkAnimCycle > 0.001f ? 0.65f : 0f);
        playerMoveSpeedFactor[0] += (p1TargetFac - playerMoveSpeedFactor[0]) * Math.min(1f, dtMap * 10f);
        if (controller.isCoopMode()) {
            float p2TargetFac = (mapP2WalkCycle > 0.001f) ? (walkingRoad ? Math.min(2.3f, speedMul) : 0.65f) : 0f;
            playerMoveSpeedFactor[1] += (p2TargetFac - playerMoveSpeedFactor[1]) * Math.min(1f, dtMap * 10f);
        } else {
            playerMoveSpeedFactor[1] = 0f;
        }
    }

    private boolean isPointOnIslandLand(int biomeIdx, float relX, float worldY) {
        double px = relX / 2.0;
        double py = (worldY - 162.0) / 2.0;
        double nx = (px - 125.0) / 104.0;
        double ny = (py - 63.0) / 43.0;
        double ang = Math.atan2(ny, nx);
        double seed = biomeIdx * 1.65 + 0.7;
        double rEdge = 1.0
                + 0.085 * Math.sin(3.0 * ang + seed)
                + 0.055 * Math.cos(5.0 * ang - seed * 1.4)
                + 0.038 * Math.sin(7.0 * ang + seed * 2.1)
                + 0.022 * Math.cos(11.0 * ang + seed * 0.8);
        return (Math.hypot(nx, ny) / rEdge) <= 0.79;
    }

    private boolean isNearMapRoad(int biomeIdx, float worldX, float worldY, float minDist) {
        int startSeg = Math.max(0, biomeIdx * 4 - 1);
        int endSeg = Math.min(18, biomeIdx * 4 + 4);
        for (int i = startSeg; i <= endSeg; i++) {
            for (int s = 0; s <= 12; s++) {
                float t = s / 12f;
                if (Math.hypot(evalMapPathX(i, t) - worldX, evalMapPathY(i, t) - worldY) < minDist) {
                    return true;
                }
            }
        }
        return false;
    }

    private String formatMoney(int amount) {
        return String.format(java.util.Locale.US, "%,d", amount);
    }

    private void startCloudTransition(Runnable midPointAction) {
        if (cloudTransitionActive) {
            midPointAction.run();
            return;
        }
        resetAllThrowCharges();
        uiNavActive = false;
        uiNavTarget = null;
        cloudTransitionActive = true;
        cloudClosing = true;
        cloudProgress = 0f;
        cloudHoldTimer = 14;
        onCloudCoveredCallback = midPointAction;
        playSfx(assets.sfxCloudWhoosh, 1.0f, 0.85f);
    }

    private void returnToPreviousScreen() {
        ScreenState target = (screenState == ScreenState.SHOP) ? shopReturnState : previousState;
        final boolean leavingShop = (screenState == ScreenState.SHOP);
        if ((target == ScreenState.WORLD_MAP || target == ScreenState.FACILITY_PREVIEW)
                && screenState != target
                && (leavingShop || screenState == ScreenState.CUSTOMIZE)) {
            final ScreenState dest = target;
            startCloudTransition(() -> {
                if (leavingShop) shopLoadoutTab = false;
                screenState = dest;
                syncBackgroundMusic();
            });
        } else {
            if (leavingShop) shopLoadoutTab = false;
            screenState = target;
            syncBackgroundMusic();
        }
    }

    private void openWorldMap(boolean forceIntroTour) {
        if (screenState != ScreenState.WORLD_MAP && screenState != ScreenState.INTRO_SPLASH) {
            startCloudTransition(() -> openWorldMapImmediate(forceIntroTour));
        } else {
            openWorldMapImmediate(forceIntroTour);
        }
    }

    private void openWorldMapImmediate(boolean forceIntroTour) {
        openWorldMapImmediate(forceIntroTour, -1);
    }

    private void openWorldMapImmediate(boolean forceIntroTour, int stayOnNode) {
        clearVictoryOverlayState();
        countdownTimer = 0f;
        countdownStage = 0;
        goBannerTimer = 0f;
        breakBannerTimer = 0f;
        lastBreakLeadStage = 0;
        breakLeadBeatAge = 0f;
        lastBreakEndStage = 0;
        breakEndBeatAge = 0f;
        countdownShake = 0f;
        controller.clearScreenShake();
        countdownFlashAlpha = 0f;
        countdownParticles.clear();
        controller.setEndlessMode(false);
        uiNavActive = false;
        uiNavTarget = null;
        mapDeployPromptOpen = false;
        mapZoomActive = false;
        mapZoomProgress = 0f;
        mapSpeedUpActive = false;
        mapSpeedUpAnim = 0f;
        mapEndlessBtnAnim = 0f;
        int newlyUnlocked = controller.consumeJustUnlockedLevel();
        if (newlyUnlocked > 0) {
            mapUnlockAnimFrom = newlyUnlocked - 1;
            mapUnlockAnimTo = newlyUnlocked;
            mapUnlockAnimProgress = 0f;
            mapUnlockRoadSfxPlayed = false;
            mapUnlockLastRoadStep = -1;
            mapUnlockWalkAfterPave = (stayOnNode < 0);
            snapMapAvatarToNode(stayOnNode >= 0 ? stayOnNode : mapUnlockAnimFrom);
            mapIntroTourActive = false;
        } else if (forceIntroTour || !mapIntroPlayedThisSession) {
            mapIntroPlayedThisSession = true;
            int targetNode = (stayOnNode >= 0) ? stayOnNode : Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex());
            snapMapAvatarToNode(targetNode);
            mapIntroTourActive = true;
            mapIntroTourProgress = 0f;
            mapCameraX = 0f;
        } else {
            int targetNode = (stayOnNode >= 0) ? stayOnNode : Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex());
            snapMapAvatarToNode(targetNode);
        }
        if (recenterAwardCoinsOnMap && creditAwardActive && !creditAwardCoins.isEmpty()) {
            float ox = Math.max(80f, Math.min(V_WIDTH - 80f, mapAvatarX - mapCameraX));
            float oy = Math.max(90f, Math.min(V_HEIGHT - 90f, mapAvatarY - 18f));
            for (VictoryCoin c : creditAwardCoins) {
                if (!c.magnetizing) {
                    c.x = ox;
                    c.y = oy;
                    c.z = 12f;
                }
            }
            recenterAwardCoinsOnMap = false;
        }
        screenState = ScreenState.WORLD_MAP;
        syncBackgroundMusic();
    }

    private void clearVictoryOverlayState() {
        victoryCelebrationActive = false;
        victoryTimer = 0f;
        victoryPostCollectTimer = 0f;
        coinHudPopTimer = 0f;
        confetti.clear();
        victoryCoins.clear();
        controller.clearShiftVictoryPending();
    }

    private void toggleBorderlessFullscreen() {
        borderlessFullscreen = !borderlessFullscreen;
        if (borderlessFullscreen) {
            Graphics.DisplayMode dm = Gdx.graphics.getDisplayMode();
            Gdx.graphics.setUndecorated(true);
            Gdx.graphics.setWindowedMode(dm.width, dm.height);
        } else {
            Gdx.graphics.setUndecorated(false);
            Gdx.graphics.setWindowedMode(V_WIDTH, V_HEIGHT);
        }
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        // Re-apply window icon after the event loop is actively polling so Windows updates the taskbar icon
        Gdx.app.postRunnable(() -> Gdx.app.postRunnable(this::refreshWindowIcon));
    }

    private void refreshWindowIcon() {
        try {
            if (Gdx.graphics instanceof com.badlogic.gdx.backends.lwjgl3.Lwjgl3Graphics lg) {
                com.badlogic.gdx.files.FileHandle iconFh = Gdx.files.local("src/assets/app_icon.png");
                if (!iconFh.exists()) iconFh = Gdx.files.local("assets/app_icon.png");
                if (iconFh.exists()) {
                    com.badlogic.gdx.graphics.Pixmap pm = new com.badlogic.gdx.graphics.Pixmap(iconFh);
                    lg.getWindow().setIcon(pm);
                    pm.dispose();
                }
            }
        } catch (Throwable ignored) {}
    }

    private void finishIntroSplash() {
        screenState = ScreenState.MAIN_MENU;
        previousState = ScreenState.MAIN_MENU;
        uiAnimProgress = 1f;
        screenFadeAlpha = 0f;
        introWhiteRevealAlpha = 1.0f; // Smooth white dissolve into the live Main Menu
        syncBackgroundMusic();
    }

    private void syncBackgroundMusic() {
        boolean waitingForStageGo = doorTransitionActive
                || (countdownTimer > 0f && (screenState == ScreenState.PLAYING || screenState == ScreenState.PAUSED));
        if (bgmVolume <= 0.005f || screenState == ScreenState.EPILEPSY_WARNING
                || screenState == ScreenState.INTRO_SPLASH || waitingForStageGo) {
            if (bgmVolume <= 0.005f) bgmVolume = 0f;
            if (activeBgmSound != null && activeBgmId != -1) {
                activeBgmSound.stop(activeBgmId);
                activeBgmSound = null;
                activeBgmId = -1;
            }
            return;
        }
        Sound desired;
        float desiredPitch = 1.0f;

        if (screenState == ScreenState.MAIN_MENU || screenState == ScreenState.MODE_SELECT
                || screenState == ScreenState.EXIT_CONFIRM || screenState == ScreenState.WORLD_MAP || screenState == ScreenState.FACILITY_PREVIEW
                || (screenState == ScreenState.SAVE_SLOTS && (previousState == ScreenState.MAIN_MENU || previousState == ScreenState.MODE_SELECT))
                || ((screenState == ScreenState.OPTIONS || screenState == ScreenState.CONTROLS) && previousState == ScreenState.MAIN_MENU)) {
            desired = assets.bgmMenu;
        } else if (screenState == ScreenState.CUSTOMIZE) {
            desired = assets.bgmCustomize;
        } else {
            boolean inBreak = controller.isEndlessBreakActive()
                    && (screenState == ScreenState.PLAYING || screenState == ScreenState.PAUSED
                    || screenState == ScreenState.OPTIONS || screenState == ScreenState.CONTROLS
                    || screenState == ScreenState.SAVE_SLOTS || screenState == ScreenState.RESTART_CONFIRM
                    || screenState == ScreenState.ENDLESS_EXIT_CONFIRM || screenState == ScreenState.MINIGAME);
            int idx = inBreak ? 0
                    : (controller.isEndlessMode() ? 13 : Math.max(0, Math.min(19, controller.getCurrentLevelIndex())));
            desired = assets.bgmStages[idx];
            if (screenState == ScreenState.PLAYING || screenState == ScreenState.PAUSED) {
                desiredPitch = inBreak
                        ? 1.00f
                        : switch (controller.getTimerSpeedStage()) {
                    case 1 -> 1.00f;
                    case 2 -> 1.08f;
                    case 3 -> 1.16f;
                    case 4 -> 1.25f;
                    default -> 1.32f;
                };
                if (controller.isTimeSlowActive()) {
                    desiredPitch *= 0.58f;
                }
            }
        }

        if (desired != activeBgmSound) {
            if (activeBgmSound != null && activeBgmId != -1) {
                activeBgmSound.stop(activeBgmId);
            }
            activeBgmSound = desired;
            activeBgmPitch = desiredPitch;
            bgmElapsedSec = 0f;
            beatPulse = 0f;
            highPulse = 0f;
            prevRawBeat = 0f;
            if (activeBgmSound != null) {
                activeBgmId = activeBgmSound.loop(getEffectiveBgmGain(), activeBgmPitch, 0f);
            }
        } else if (activeBgmSound != null && activeBgmId != -1) {
            activeBgmSound.setVolume(activeBgmId, getEffectiveBgmGain());
            if (Math.abs(activeBgmPitch - desiredPitch) > 0.01f) {
                activeBgmPitch = desiredPitch;
                activeBgmSound.setPitch(activeBgmId, activeBgmPitch);
            }
        }
    }

    private boolean isEffectiveMouseAim() {
        return mouseAimEnabled
                && !mobileHudEnabled
                && !controller.isCoopMode()
                && !controls.isControllerControlling(0);
    }

    private void resetAllThrowCharges() {
        chargingThrow[0] = chargingThrow[1] = false;
        throwHoldTimer[0] = throwHoldTimer[1] = 0f;
        throwCharge[0] = throwCharge[1] = 0f;
    }

    private void snapshotCustomizeState() {
        customizeExitConfirmOpen = false;
        hexModalSlot = null;
        hexInputBuffer = "";
        hexInputError = "";
        savedCosmeticsSnapshotP1.copyFrom(controller.getPlayer().getCosmetics());
        savedCosmeticsSnapshotP2.copyFrom(controller.getPlayer2().getCosmetics());
    }

    private void exitCustomizeWithoutSaving() {
        controller.getPlayer().getCosmetics().copyFrom(savedCosmeticsSnapshotP1);
        controller.getPlayer2().getCosmetics().copyFrom(savedCosmeticsSnapshotP2);
        customizeExitConfirmOpen = false;
        if (customizeOnboardingFlow) {
            customizeOnboardingFlow = false;
            screenState = ScreenState.MODE_SELECT;
        } else {
            returnToPreviousScreen();
            return;
        }
        syncBackgroundMusic();
    }

    private void enterAfterSaveSelection(boolean isNewSave) {
        if (isNewSave || !controller.isP1Customized()) {
            customizeOnboardingFlow = true;
            customizeOnboardingNewSave = isNewSave;
            customizePlayerIdx = 0;
            snapshotCustomizeState();
            screenState = ScreenState.CUSTOMIZE;
            syncBackgroundMusic();
        } else if (controller.isCoopMode() && !controller.isP2Customized()) {
            customizeOnboardingFlow = true;
            customizeOnboardingNewSave = false;
            customizePlayerIdx = 1;
            snapshotCustomizeState();
            screenState = ScreenState.CUSTOMIZE;
            syncBackgroundMusic();
        } else {
            customizeOnboardingFlow = false;
            openWorldMap(isNewSave);
        }
    }

    private void finishCustomizeStep() {
        if (customizeOnboardingFlow) {
            controller.setP1Customized(true);
            if (controller.isCoopMode()) {
                controller.setP2Customized(true);
            }
            SaveManager.save(controller);
            snapshotCustomizeState();
            customizeOnboardingFlow = false;
            playSfx(assets.sfxSuccess, 1.15f);
            openWorldMap(customizeOnboardingNewSave);
        } else {
            if (customizePlayerIdx == 0) controller.setP1Customized(true);
            else controller.setP2Customized(true);
            SaveManager.save(controller);
            snapshotCustomizeState();
            playSfx(assets.sfxSuccess, 1.1f);
            returnToPreviousScreen();
        }
    }

    private void beginOrTriggerAction(int playerIdx) {
        Player p = (playerIdx == 0) ? controller.getPlayer() : controller.getPlayer2();
        if (p.getHeldItem() != null) {
            chargingThrow[playerIdx] = true;
            throwHoldTimer[playerIdx] = 0f;
            throwCharge[playerIdx] = 0f;
            return;
        }
        triggerActionOrMinigame(playerIdx);
    }

    private float[] getDirectPowerUpTargetRect(Player p, PowerUpType pt) {
        if (p == null || pt == null) return null;
        return switch (pt) {
            case GOLDEN_STAMP -> {
                StorageBay bay = controller.getNearbyBay(p.getX(), p.getY(), 108);
                yield (bay != null && !bay.isBeingHauled() && !bay.isDoubleHaulStamped())
                        ? new float[]{ bay.getX() - 3f, bay.getY() - 3f, 94f, 78f } : null;
            }
            case SUPERCHARGER -> {
                CleanerBot bot = controller.getCleanerBot();
                yield (bot.getLevel() > 0 && Math.hypot(bot.getX() - p.getX(), bot.getY() - p.getY()) <= 105)
                        ? new float[]{ (float) bot.getX() - 26f, (float) bot.getY() - 36f, 52f, 58f } : null;
            }
            case COFFEE -> controller.isNearForklift(p.getX(), p.getY(), 118)
                    ? new float[]{ controller.getForkliftX() - 10f, controller.getForkliftY() - 12f, 122f, 88f } : null;
            case GOLDEN_WRENCH -> {
                WorkStation ws = controller.getNearbyStation(p.getX(), p.getY(), 108);
                yield (ws != null && (ws.isBroken() || ws.getHealth() < ws.getMaxHealth()))
                        ? new float[]{ (float) ws.getX() - 4f, (float) ws.getY() - 4f, 92f, 80f } : null;
            }
            default -> null;
        };
    }

    private void releaseThrowOrPlace(int playerIdx) {
        chargingThrow[playerIdx] = false;
        Player p = (playerIdx == 0) ? controller.getPlayer() : controller.getPlayer2();
        if (p.getHeldItem() != null) {
            boolean isPUp = p.getHeldItem().isPowerUp();
            boolean heldLongEnough = throwHoldTimer[playerIdx] >= THROW_HOLD_DELAY;
            if (isPUp) {
                // Click/Tap = Use power-up; Hold = Throw power-up (works for all 7 power-ups!)
                if (!heldLongEnough) {
                    controller.interact(p);
                } else {
                    float power = throwCharge[playerIdx];
                    controller.throwHeldItem(p, power);
                    playSfx(assets.sfxThrow, 0.85f + power * 0.4f);
                }
            } else {
                boolean nearBin = controller.getNearbyBay(p, 96) != null;
                if (nearBin || !heldLongEnough) {
                    controller.interact(p);
                    if (!nearBin) {
                        playSfx(assets.sfxGrab, 1.0f);
                    }
                } else {
                    float power = throwCharge[playerIdx];
                    controller.throwHeldItem(p, power);
                    playSfx(assets.sfxThrow, 0.85f + power * 0.4f);
                }
            }
        }
        throwHoldTimer[playerIdx] = 0f;
        throwCharge[playerIdx] = 0f;
    }

    private float getEffectiveBgmGain() {
        return (bgmVolume <= 0.005f) ? 0f : (bgmVolume * bgmVolume);
    }

    private float getEffectiveSfxGain() {
        return (sfxVolume <= 0.005f) ? 0f : (sfxVolume * sfxVolume);
    }

    private void playSfx(Sound sound, float pitchMultiplier) {
        playSfx(sound, pitchMultiplier, 1.0f);
    }

    private void playSfx(Sound sound, float pitchMultiplier, float volumeScale) {
        if (sound == null || volumeScale <= 0.001f) return;
        float baseGain = getEffectiveSfxGain();
        if (baseGain <= 0f) return;

        // Keep UI clicks consistent everywhere and prevent same-frame stacking
        float soundTrim = 1.0f;
        if (sound == assets.sfxClick) {
            long now = com.badlogic.gdx.utils.TimeUtils.millis();
            if (now - lastClickSfxMs < 35L) return;
            lastClickSfxMs = now;
            soundTrim = 0.50f;
        }

        float gain = Math.min(1.0f, baseGain * volumeScale * soundTrim);
        sound.play(gain, pitchMultiplier, 0f);
    }

    private void startVictoryCelebration() {
        resetAllThrowCharges();
        controller.getPopups().clear();
        highlightedItemP1 = null;
        highlightedItemP2 = null;
        victoryCelebrationActive = true;
        victoryTimer = 6.0f; // Safety cap; ends cleanly once all coins finish magnetizing
        victoryPostCollectTimer = 0.55f;
        coinHudPopTimer = 0f;
        coinBounceSfxCooldown = 0f;
        coinCollectSfxCooldown = 0f;
        coinBounceSfxCount = 0;

        confetti.clear();
        victoryCoins.clear();
        Color[] palette = {
                Color.GOLD, Color.CYAN, Color.GREEN, Color.MAGENTA, Color.ORANGE, Color.SCARLET, Color.WHITE
        };
        for (int i = 0; i < 130; i++) {
            float cx = (float) (Math.random() * V_WIDTH);
            float cy = (float) (-220 + Math.random() * 240);
            confetti.add(new ConfettiPiece(cx, cy, palette[i % palette.length]));
        }

        // Balance coin count: $100 per coin up to MAX_VICTORY_COINS (85), scaling value per coin for 80k+ payouts
        int earned = Math.max(0, controller.getLastEarnedShiftCredits());
        victoryFinalCredits = controller.getPlayer().getCredits();
        victoryDisplayedCredits = Math.max(0, victoryFinalCredits - earned);
        victoryCoinsCollected = 0;

        if (earned > 0) {
            int rawCount = Math.max(1, (earned + 50) / 100);
            int coinCount = Math.min(MAX_VICTORY_COINS, rawCount);
            victoryCoinsTotal = coinCount;
            int baseVal = earned / coinCount;
            int remainder = earned % coinCount;

            Player p1 = controller.getPlayer();
            float originX = Math.max(120f, Math.min(V_WIDTH - 120f, (float) p1.getX()));
            float originY = Math.max(130f, Math.min(V_HEIGHT - 110f, (float) p1.getY()));

            for (int i = 0; i < coinCount; i++) {
                int val = baseVal + (i < remainder ? 1 : 0);
                double angle = Math.random() * Math.PI * 2.0;
                float speed = 2.0f + (float) (Math.random() * 6.8f);
                float vx = (float) (Math.cos(angle) * speed);
                float vy = (float) (Math.sin(angle) * speed * 0.78f);
                float vz = 5.4f + (float) (Math.random() * 5.2f);
                float spawnDelay = (i / (float) Math.max(1, coinCount)) * 0.45f;
                // Sit & bounce on floor, then individually peel off into a rapid magnet cascade
                float magnetDelay = 1.45f + (i / (float) Math.max(1, coinCount)) * 1.35f + (float) (Math.random() * 0.14f);
                float sizeScale = (val >= 500) ? (1.12f + (float) Math.random() * 0.18f) : 1.0f;

                victoryCoins.add(new VictoryCoin(originX, originY, vx, vy, vz, spawnDelay, magnetDelay, sizeScale, val));
            }
        } else {
            victoryCoinsTotal = 0;
            victoryTimer = 2.8f;
        }
        playSfx(assets.sfxVictoryFanfare, 1.0f);
    }

    private void startBlastDoorTransition(Runnable midPointAction) {
        resetAllThrowCharges();
        fxParticles.clear();
        uiNavActive = false;
        resetAllThrowCharges();
        fxParticles.clear();
        hudTickets.clear();
        prevPlayerX[0] = prevPlayerX[1] = -1f;
        prevPlayerDashing[0] = prevPlayerDashing[1] = false;
        prevDashReady[0] = prevDashReady[1] = true;
        dashReadyFlashTimer[0] = dashReadyFlashTimer[1] = 0f;
        prevWalkCos[0] = prevWalkCos[1] = 1f;
        prevBotX = prevBotY = -1f;
        botWalkCycle = 0f;
        botMoveBlend = 0f;
        countdownStage = 0;
        countdownBeatAge = 0f;
        goBannerTimer = 0f;
        breakBannerTimer = 0f;
        lastBreakLeadStage = 0;
        breakLeadBeatAge = 0f;
        lastBreakEndStage = 0;
        breakEndBeatAge = 0f;
        countdownShake = 0f;
        countdownFlashAlpha = 0f;
        countdownParticles.clear();
        resetTutorialSessionState();
        for (java.util.Map.Entry<StationType, Long> e : activeStationSfxIds.entrySet()) {
            Sound s = switch (e.getKey()) {
                case WASHER -> assets.sfxWasher;
                case DISMANTLER -> assets.sfxDismantler;
                case NEUTRALIZER -> assets.sfxNeutralizer;
            };
            if (s != null) s.stop(e.getValue());
        }
        activeStationSfxIds.clear();
        uiNavActive = false;
        uiNavTarget = null;
        doorTransitionActive = true;
        doorClosing = true;
        doorProgress = 0f;
        doorHoldTimer = 34;
        doorPlateAnim = 0f;
        onDoorClosedCallback = midPointAction;
        syncBackgroundMusic();
        playSfx(assets.sfxDoorSlam, 1.0f);
    }

    private boolean isGameplayPausedByTransition() {
        return victoryCelebrationActive || doorTransitionActive || cloudTransitionActive
                || countdownTimer > 0f || activeTutorialStep != null || forkliftWakePauseTimer > 0f
                || tutorialZoomProgress > 0.02f;
    }

    private void updateVolumeSliders(float mx, float my, boolean allowSfxPreview) {
        if (activeVolumeSlider == 1) {
            float raw = (mx - sliderBgmBar.x) / sliderBgmBar.width;
            bgmVolume = (raw <= 0.015f) ? 0f : (raw >= 0.985f ? 1f : raw);
            controls.setAudioVolumes(bgmVolume, sfxVolume);
            syncBackgroundMusic();
        } else if (activeVolumeSlider == 2) {
            float raw = (mx - sliderSfxBar.x) / sliderSfxBar.width;
            sfxVolume = (raw <= 0.015f) ? 0f : (raw >= 0.985f ? 1f : raw);
            controls.setAudioVolumes(bgmVolume, sfxVolume);
            if (allowSfxPreview && sfxVolume > 0.005f && sfxPreviewCooldown <= 0f
                    && (lastSfxPreviewVol < 0f || Math.abs(sfxVolume - lastSfxPreviewVol) >= 0.04f)) {
                playSfx(assets.sfxClick, 0.90f + sfxVolume * 0.25f, 1.0f);
                lastSfxPreviewVol = sfxVolume;
                sfxPreviewCooldown = 0.14f;
            }
        }
    }

    private void launchMachineMinigame(WorkStation ws) {
        activeMinigameStation = ws;
        switch (ws.getType()) {
            case WASHER -> {
                washerValves.clear();
                for (int i = 0; i < 4; i++) {
                    float tx = 220 + (i % 2) * 240 + (float) (Math.random() * 55);
                    float ty = 195 + (i / 2) * 105 + (float) (Math.random() * 25);
                    washerValves.add(new Rectangle(tx, ty, 104, 50));
                }
            }
            case DISMANTLER -> {
                sawMarkerPos = 0.1f;
                sawMarkerDir = 1.0f;
                sawHitsRemaining = 3;
            }
            case NEUTRALIZER -> {
                plasmaHeat[0] = 0.85f;
                plasmaHeat[1] = 0.92f;
                plasmaHeat[2] = 0.78f;
            }
        }
        if (controls.isControllerControlling(0) || controls.isControllerControlling(1)) {
            uiNavActive = true;
            uiNavTarget = null;
        }
        screenState = ScreenState.MINIGAME;
    }

    private void completeMachineMinigame() {
        if (activeMinigameStation != null) {
            if (activeMinigameStation.isBroken()) {
                activeMinigameStation.repairFull();
                controller.getPopups().add(new FloatingText(activeMinigameStation.getType().name() + " REPAIRED!",
                        activeMinigameStation.getX(), activeMinigameStation.getY() - 12, java.awt.Color.GREEN));
            } else {
                for (int i = 0; i < 6; i++) activeMinigameStation.boostProcess();
                controller.getPlayer().addPendingCredits(20);
            }
            playSfx(assets.sfxSuccess, 1.15f);
            activeMinigameStation = null;
        }
        screenState = ScreenState.PLAYING;
    }

    private void handleMouseDown(float mx, float my) {
        if (fileDialogOpen || doorTransitionActive || cloudTransitionActive || mapZoomActive) return;
        if (screenState == ScreenState.EPILEPSY_WARNING) {
            if (epilepsyTimer > 0.65f) {
                finishEpilepsyDisclaimer();
            }
            return;
        }
        if (screenState == ScreenState.INTRO_SPLASH) {
            if (introTimer > 0.35f) {
                finishIntroSplash();
            }
            return;
        }
        if (screenState == ScreenState.MODE_SELECT && modeSelectChosen != -1) return;
        if (screenState == ScreenState.PLAYING && activeTutorialStep != null) {
            if (btnHudPause.contains(mx, my)) {
                playSfx(assets.sfxClick, 1.0f);
                screenState = ScreenState.PAUSED;
                return;
            }
            advanceTutorialDialogue();
            return;
        }
        for (Rectangle uiBtn : activeUiButtons) {
            if (uiBtn.contains(mx, my)) {
                boolean isModeCard = (screenState == ScreenState.MODE_SELECT)
                        && (sameRect(uiBtn, btnModeSingle) || sameRect(uiBtn, btnModeCoop));
                boolean isMapSpeedBtn = (screenState == ScreenState.WORLD_MAP) && sameRect(uiBtn, btnMapSpeedUp);
                boolean isVolumeSlider = (screenState == ScreenState.OPTIONS)
                        && (sameRect(uiBtn, sliderBgmBar) || sameRect(uiBtn, sliderSfxBar));
                if (!isModeCard && !isMapSpeedBtn && !isVolumeSlider) {
                    playSfx(assets.sfxClick, 1.0f);
                }
                break;
            }
        }

        if (screenState == ScreenState.MAIN_MENU) {
            if (btnMenuPlay.contains(mx, my)) {
                pendingNewSave = !SaveManager.slotExists(SaveManager.getActiveSlot()) || !controller.isP1Customized();
                previousState = ScreenState.MAIN_MENU;
                modeSelectBackState = ScreenState.MAIN_MENU;
                screenState = ScreenState.MODE_SELECT;
            } else if (btnMenuSaves.contains(mx, my)) {
                previousState = ScreenState.MAIN_MENU;
                screenState = ScreenState.SAVE_SLOTS;
            } else if (btnMenuOptions.contains(mx, my)) {
                previousState = ScreenState.MAIN_MENU;
                screenState = ScreenState.OPTIONS;
            } else if (btnMenuQuit.contains(mx, my)) {
                screenState = ScreenState.EXIT_CONFIRM;
            } else if (btnMenuTip.contains(mx, my)) {
                if (menuTipTimer >= 0.15f && menuTipTimer < MENU_TIP_INTERVAL - MENU_TIP_SHRINK) {
                    menuTipTimer = MENU_TIP_INTERVAL - MENU_TIP_SHRINK;
                }
            }
            return;
        }

        if (screenState == ScreenState.EXIT_CONFIRM) {
            Rectangle btnYes = new Rectangle(255, 285, 185, 44);
            Rectangle btnNo  = new Rectangle(460, 285, 185, 44);
            if (btnYes.contains(mx, my)) {
                Gdx.app.exit();
            } else if (btnNo.contains(mx, my)) {
                screenState = ScreenState.MAIN_MENU;
            }
            return;
        }

        if (screenState == ScreenState.MODE_SELECT) {
            if (btnModeSingle.contains(mx, my)) {
                modeSelectChosen = 0;
                modeSelectConfirmTimer = MODE_SELECT_CONFIRM_DUR;
                playSfx(assets.sfxSuccess, 1.0f);
            } else if (btnModeCoop.contains(mx, my)) {
                modeSelectChosen = 1;
                modeSelectConfirmTimer = MODE_SELECT_CONFIRM_DUR;
                playSfx(assets.sfxSuccess, 1.0f);
            } else if (btnModeBack.contains(mx, my)) {
                screenState = modeSelectBackState;
            }
            return;
        }

        if (screenState == ScreenState.WORLD_MAP) {
            if (mapUnlockAnimTo != -1) return;
            if (mapIntroTourActive) {
                mapIntroTourActive = false;
                mapCamReturnDelay = 0f;
                mapCamVelocityX = 0f;
                mapDragCandidate = true;
                mapDragging = false;
                mapDragStartX = mx;
                mapDragLastX = mx;
                mapDragTargetX = mapCameraX;
                return;
            }

            // Handle "Start working in this facility?" Confirmation Modal!
            if (mapDeployPromptOpen) {
                Rectangle btnYes = new Rectangle(250, 290, 190, 44);
                Rectangle btnNo  = new Rectangle(460, 290, 190, 44);
                if (btnYes.contains(mx, my)) {
                    mapDeployPromptOpen = false;
                    final int chosen = selectedMapNode;
                    startBlastDoorTransition(() -> {
                        controller.selectLevel(chosen);
                        screenState = ScreenState.PLAYING;
                        syncBackgroundMusic();
                    });
                } else if (btnNo.contains(mx, my)) {
                    mapDeployPromptOpen = false;
                }
                return;
            }

            if (btnMapBack.contains(mx, my)) {
                startCloudTransition(() -> {
                    previousState = ScreenState.MAIN_MENU;
                    modeSelectBackState = ScreenState.MAIN_MENU;
                    pendingNewSave = !SaveManager.slotExists(SaveManager.getActiveSlot()) || !controller.isP1Customized();
                    modeSelectChosen = -1;
                    screenState = ScreenState.MODE_SELECT;
                    syncBackgroundMusic();
                });
                return;
            }
            if (btnMapShop.contains(mx, my)) {
                startCloudTransition(() -> {
                    previousState = ScreenState.WORLD_MAP;
                    screenState = ScreenState.SHOP;
                });
                return;
            }
            if (btnMapCustomize.contains(mx, my)) {
                startCloudTransition(() -> {
                    customizeOnboardingFlow = false;
                    customizePlayerIdx = 0;
                    previousState = ScreenState.WORLD_MAP;
                    snapshotCustomizeState();
                    screenState = ScreenState.CUSTOMIZE;
                    syncBackgroundMusic();
                });
                return;
            }
            if (btnMapSaves.contains(mx, my)) {
                previousState = ScreenState.WORLD_MAP;
                screenState = ScreenState.SAVE_SLOTS;
                return;
            }
            if (controller.isCampaignCompleted() && !isMapAvatarWalking() && mapEndlessBtnAnim > 0.35f && btnMapEndless.contains(mx, my)) {
                finishCreditAwardImmediate();
                startBlastDoorTransition(() -> {
                    controller.startEndlessOvertime();
                    gameOverSoundPlayed = false;
                    screenState = ScreenState.PLAYING;
                    syncBackgroundMusic();
                });
                return;
            }
            if (btnMapDeploy.contains(mx, my) && selectedMapNode <= controller.getMaxUnlockedLevel()) {
                startFacilityPreviewZoom(false);
                return;
            }

            if (mapSpeedUpEligible && isMapAvatarWalking() && mapSpeedUpAnim > 0.25f && btnMapSpeedUp.contains(mx, my)) {
                mapSpeedUpActive = !mapSpeedUpActive;
                playSfx(assets.sfxGrab, mapSpeedUpActive ? 1.35f : 0.95f);
                return;
            }

            // Arm drag-to-pan & stop any active camera coast immediately on grab
            mapDragCandidate = true;
            mapDragging = false;
            mapDragStartX = mx;
            mapDragLastX = mx;
            mapDragTargetX = mapCameraX;
            mapCamVelocityX = 0f;
            return;
        }

        if (screenState == ScreenState.FACILITY_PREVIEW) {
            if (btnPreviewDeploy.contains(mx, my)) {
                final int chosen = selectedMapNode;
                startBlastDoorTransition(() -> {
                    controller.selectLevel(chosen);
                    screenState = ScreenState.PLAYING;
                    syncBackgroundMusic();
                });
            } else if (btnPreviewShop.contains(mx, my)) {
                startCloudTransition(() -> {
                    previousState = ScreenState.FACILITY_PREVIEW;
                    shopReturnState = ScreenState.FACILITY_PREVIEW;
                    screenState = ScreenState.SHOP;
                });
            } else if (btnPreviewBack.contains(mx, my)) {
                exitFacilityPreviewToMap();
            }
            return;
        }

        if (screenState == ScreenState.RESTART_CONFIRM) {
            Rectangle btnYes = new Rectangle(255, 285, 185, 44);
            Rectangle btnNo  = new Rectangle(460, 285, 185, 44);
            if (btnYes.contains(mx, my)) {
                finishCreditAwardImmediate();
                clearVictoryOverlayState();
                screenState = ScreenState.PLAYING;
                startBlastDoorTransition(() -> {
                    controller.resetGame();
                    gameOverSoundPlayed = false;
                    syncBackgroundMusic();
                });
            } else if (btnNo.contains(mx, my)) {
                screenState = previousState;
            }
            return;
        }

        if (screenState == ScreenState.ENDLESS_EXIT_CONFIRM) {
            Rectangle btnYes = new Rectangle(255, 292, 185, 44);
            Rectangle btnNo  = new Rectangle(460, 292, 185, 44);
            if (btnYes.contains(mx, my)) {
                int earned = controller.exitEndlessAbruptly();
                if (earned > 0) {
                    startCreditAwardAnimation(earned, 450f, 260f, true);
                }
                openWorldMap(false);
            } else if (btnNo.contains(mx, my)) {
                screenState = ScreenState.PAUSED;
            }
            return;
        }

        if (screenState == ScreenState.SHIFT_COMPLETE) {
            if (shopGuideDialogueOpen) {
                if (btnPostShop.contains(mx, my)) {
                    shopGuideDialogueOpen = false;
                    shopGuideArrowActive = false;
                    controller.setTutShopDone(true);
                    SaveManager.save(controller);
                    previousState = ScreenState.SHIFT_COMPLETE;
                    screenState = ScreenState.SHOP;
                } else {
                    advanceShopGuideDialogue();
                }
                return;
            }
            if (btnPostNext.contains(mx, my)) {
                shopGuideArrowActive = false;
                if (controller.getCurrentLevelIndex() >= 19) {
                    controller.completeShiftPromotion();
                    debriefLogScroll = 0f;
                    debriefLogScrollTarget = 0f;
                    screenState = ScreenState.PLAYING;
                    playSfx(assets.sfxVictoryFanfare, 1.05f);
                } else {
                    startCloudTransition(() -> {
                        controller.completeShiftPromotion();
                        openWorldMapImmediate(false);
                    });
                }
            } else if (btnPostShop.contains(mx, my)) {
                shopGuideArrowActive = false;
                previousState = ScreenState.SHIFT_COMPLETE;
                screenState = ScreenState.SHOP;
            } else if (btnPostCustomize.contains(mx, my)) {
                customizeOnboardingFlow = false;
                customizePlayerIdx = 0;
                previousState = ScreenState.SHIFT_COMPLETE;
                snapshotCustomizeState();
                screenState = ScreenState.CUSTOMIZE;
                syncBackgroundMusic();
            } else if (btnPostSaves.contains(mx, my)) {
                previousState = ScreenState.SHIFT_COMPLETE;
                screenState = ScreenState.SAVE_SLOTS;
            } else if (btnPostOptions.contains(mx, my)) {
                previousState = ScreenState.SHIFT_COMPLETE;
                screenState = ScreenState.OPTIONS;
            } else if (btnPostMenu.contains(mx, my)) {
                shopGuideArrowActive = false;
                final int completedNode = controller.getCurrentLevelIndex();
                startCloudTransition(() -> {
                    controller.completeShiftPromotion();
                    openWorldMapImmediate(false, completedNode);
                });
            }
            return;
        }

        if (screenState == ScreenState.PAUSED) {
            if (btnPauseResume.contains(mx, my)) {
                screenState = ScreenState.PLAYING;
            } else if (btnPauseOptions.contains(mx, my)) {
                previousState = ScreenState.PAUSED;
                screenState = ScreenState.OPTIONS;
            } else if (btnPauseSaves.contains(mx, my)) {
                previousState = ScreenState.PAUSED;
                screenState = ScreenState.SAVE_SLOTS;
            } else if (btnPauseRestart.contains(mx, my)) {
                previousState = ScreenState.PAUSED;
                screenState = ScreenState.RESTART_CONFIRM;
            } else if (btnPauseMenu.contains(mx, my)) {
                resetAllThrowCharges();
                if (controller.isEndlessMode()) {
                    previousState = ScreenState.PAUSED;
                    screenState = ScreenState.ENDLESS_EXIT_CONFIRM;
                } else {
                    openWorldMap(false);
                }
            }
            return;
        }

        if (screenState == ScreenState.SAVE_SLOTS) {
            if (pendingConfirmAction != ConfirmAction.NONE) {
                boolean isSaveOverwrite = (pendingConfirmAction == ConfirmAction.SAVE_OVERWRITE);
                float btnY = isSaveOverwrite ? 296f : 285f;
                Rectangle btnSyncToggle = new Rectangle(246, 244, 408, 36);
                Rectangle btnConfirmYes = new Rectangle(265, btnY, 175, 42);
                Rectangle btnConfirmNo  = new Rectangle(460, btnY, 175, 42);

                if (isSaveOverwrite && btnSyncToggle.contains(mx, my)) {
                    confirmSyncExternalFile = !confirmSyncExternalFile;
                    return;
                }
                if (btnConfirmYes.contains(mx, my)) {
                    int targetSlot = pendingConfirmSlot;
                    ConfirmAction act = pendingConfirmAction;
                    boolean syncFile = confirmSyncExternalFile;
                    pendingConfirmAction = ConfirmAction.NONE;
                    pendingConfirmSlot = -1;

                    if (act == ConfirmAction.LOAD_SLOT) {
                        SaveManager.loadSlot(targetSlot, controller);
                        snapMapAvatarToNode(Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex()));
                        gameOverSoundPlayed = false;
                        playSfx(assets.sfxSuccess, 1.0f);
                        pendingNewSave = false;
                        if (previousState == ScreenState.MAIN_MENU) {
                            screenState = ScreenState.MAIN_MENU;
                            syncBackgroundMusic();
                        } else {
                            openWorldMap(false);
                        }
                    } else if (act == ConfirmAction.SAVE_OVERWRITE) {
                        if (syncFile) {
                            java.io.File synced = SaveManager.saveSlotAndSyncExport(targetSlot, controller);
                            if (synced != null) {
                                playSfx(assets.sfxSuccess, 1.15f);
                                showSaveSlotStatus("Saved Slot " + targetSlot + " & updated " + synced.getName() + "!", Color.GREEN);
                            } else {
                                playSfx(assets.sfxError, 1.0f);
                                showSaveSlotStatus("Saved Slot " + targetSlot + ", but failed to update file.", Color.ORANGE);
                            }
                        } else {
                            SaveManager.saveSlot(targetSlot, controller);
                            playSfx(assets.sfxSuccess, 1.15f);
                            showSaveSlotStatus("Saved Slot " + targetSlot + " (local slot only).", Color.CYAN);
                        }
                    } else if (act == ConfirmAction.DELETE_SLOT) {
                        boolean deletedActive = (targetSlot == SaveManager.getActiveSlot());
                        SaveManager.deleteSlot(targetSlot);
                        playSfx(assets.sfxError, 0.95f);
                        if (deletedActive) {
                            clearVictoryOverlayState();
                            resetAllThrowCharges();
                            mapZoomActive = false;
                            mapZoomProgress = 0f;
                            SaveManager.load(controller);
                            snapMapAvatarToNode(Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex()));
                            gameOverSoundPlayed = false;
                            mapIntroPlayedThisSession = false;
                            pendingNewSave = !SaveManager.slotExists(SaveManager.getActiveSlot()) || !controller.isP1Customized();
                            if (previousState != ScreenState.MAIN_MENU) {
                                previousState = ScreenState.MAIN_MENU;
                                screenState = ScreenState.MAIN_MENU;
                                syncBackgroundMusic();
                            }
                        }
                    }
                } else if (btnConfirmNo.contains(mx, my)) {
                    pendingConfirmAction = ConfirmAction.NONE;
                    pendingConfirmSlot = -1;
                }
                return;
            }

            for (int slot = 1; slot <= 5; slot++) {
                float rowY = 118 + (slot - 1) * 58;
                final int targetSlot = slot;

                if (!SaveManager.slotExists(slot)) {
                    Rectangle btnCreateNew = new Rectangle(486, rowY + 6, 156, 38);
                    Rectangle btnImport    = new Rectangle(648, rowY + 6, 143, 38);
                    if (btnCreateNew.contains(mx, my)) {
                        SaveManager.createNewSlot(targetSlot, controller);
                        snapMapAvatarToNode(0);
                        gameOverSoundPlayed = false;
                        playSfx(assets.sfxSuccess, 1.1f);
                        mapIntroPlayedThisSession = false;
                        pendingNewSave = true;
                        if (previousState == ScreenState.MAIN_MENU) {
                            screenState = ScreenState.MAIN_MENU;
                            syncBackgroundMusic();
                        } else {
                            enterAfterSaveSelection(true);
                        }
                        return;
                    } else if (btnImport.contains(mx, my)) {
                        openSaveImportDialog(targetSlot);
                        return;
                    }
                } else {
                    Rectangle btnLoadSlot   = new Rectangle(452, rowY + 6, 72, 38);
                    Rectangle btnSaveSlot   = new Rectangle(529, rowY + 6, 72, 38);
                    Rectangle btnExportSlot = new Rectangle(606, rowY + 6, 96, 38);
                    Rectangle btnDelSlot    = new Rectangle(707, rowY + 6, 84, 38);

                    if (btnLoadSlot.contains(mx, my)) {
                        pendingConfirmSlot = targetSlot;
                        pendingConfirmAction = ConfirmAction.LOAD_SLOT;
                        return;
                    } else if (btnSaveSlot.contains(mx, my)) {
                        pendingConfirmSlot = targetSlot;
                        pendingConfirmAction = ConfirmAction.SAVE_OVERWRITE;
                        confirmSyncExternalFile = (SaveManager.getLinkedExportFile(targetSlot) != null);
                        return;
                    } else if (btnExportSlot.contains(mx, my)) {
                        openSaveExportDialog(targetSlot);
                        return;
                    } else if (btnDelSlot.contains(mx, my)) {
                        pendingConfirmSlot = targetSlot;
                        pendingConfirmAction = ConfirmAction.DELETE_SLOT;
                        return;
                    }
                }
            }
            if (new Rectangle(310, 425, 280, 44).contains(mx, my)) {
                screenState = previousState;
            }
            return;
        }

        if (screenState == ScreenState.OPTIONS) {
            if (sliderBgmBar.contains(mx, my)) {
                activeVolumeSlider = 1;
                updateVolumeSliders(mx, my, false);
                return;
            } else if (sliderSfxBar.contains(mx, my)) {
                activeVolumeSlider = 2;
                lastSfxPreviewVol = -1f;
                sfxPreviewCooldown = 0f;
                updateVolumeSliders(mx, my, true);
                return;
            }
            if (btnToggleAim.contains(mx, my)) {
                mouseAimEnabled = !mouseAimEnabled;
                controller.getPlayer().setKeyboardAimMode(!mouseAimEnabled);
                playSfx(assets.sfxSuccess, 1.0f);
            } else if (btnToggleFull.contains(mx, my)) {
                toggleBorderlessFullscreen();
                playSfx(assets.sfxSuccess, 1.1f);
            } else if (btnOpenControls.contains(mx, my)) {
                awaitingKeyRebind = false;
                screenState = ScreenState.CONTROLS;
            } else if (new Rectangle(280, 350, 160, 38).contains(mx, my)) {
                bgmVolume = 0f;
                sfxVolume = 0f;
                controls.setAudioVolumes(bgmVolume, sfxVolume);
                controls.save();
                syncBackgroundMusic();
            } else if (new Rectangle(460, 350, 160, 38).contains(mx, my)) {
                bgmVolume = 0.35f;
                sfxVolume = 0.65f;
                controls.setAudioVolumes(bgmVolume, sfxVolume);
                controls.save();
                syncBackgroundMusic();
                playSfx(assets.sfxSuccess, 1.0f);
            } else if (new Rectangle(310, 412, 280, 44).contains(mx, my)) {
                controls.setAudioVolumes(bgmVolume, sfxVolume);
                controls.save();
                screenState = previousState;
            }
            return;
        }

        if (screenState == ScreenState.CONTROLS) {
            // Click any P1/P2 action slot to select it for rebinding
            ControlConfig.Action[] actions = ControlConfig.Action.values();
            for (int i = 0; i < actions.length; i++) {
                float colX = (i < 6) ? 42f : 462f;
                float rowY = 60f + (i % 6) * 22f;
                if (new Rectangle(colX, rowY, 396f, 20f).contains(mx, my)) {
                    selectedBindAction = actions[i];
                    awaitingKeyRebind = true;
                    return;
                }
            }
            // Click any key directly on the Visual Keyboard to assign it!
            for (VisualKey vk : visualKeys) {
                if (vk.rect.contains(mx, my)) {
                    controls.setKey(selectedBindAction, vk.keycode);
                    awaitingKeyRebind = false;
                    playSfx(assets.sfxSuccess, 1.15f);
                    return;
                }
            }
            if (btnCtrlPadAssign.contains(mx, my)) {
                controls.cyclePadAssign();
                playSfx(assets.sfxSuccess, 1.1f);
            } else if (btnCtrlReset.contains(mx, my)) {
                controls.resetDefaults();
                controls.save();
                awaitingKeyRebind = false;
                playSfx(assets.sfxSuccess, 1.0f);
            } else if (btnCtrlBack.contains(mx, my)) {
                awaitingKeyRebind = false;
                screenState = ScreenState.OPTIONS;
            }
            return;
        }

        if (screenState == ScreenState.CUSTOMIZE) {
            if (hexModalSlot != null) {
                Rectangle btnHexApply  = new Rectangle(248, 306, 130, 42);
                Rectangle btnHexClear  = new Rectangle(388, 306, 124, 42);
                Rectangle btnHexCancel = new Rectangle(522, 306, 130, 42);
                if (rectHexInputBox.contains(mx, my)) {
                    long now = com.badlogic.gdx.utils.TimeUtils.millis();
                    if (now - hexLastClickMs < 350L && !hexInputBuffer.isEmpty()) {
                        hexSelAnchor = 0;
                        hexCursor = hexInputBuffer.length();
                        hexDraggingSelect = false;
                    } else {
                        int idx = getHexCharIndexAt(mx);
                        hexCursor = idx;
                        hexSelAnchor = idx;
                        hexDraggingSelect = true;
                    }
                    hexLastClickMs = now;
                    hexInputStatus = "";
                } else if (btnHexApply.contains(mx, my)) {
                    applyHexColorModal();
                } else if (btnHexClear.contains(mx, my)) {
                    hexInputBuffer = "";
                    hexCursor = 0;
                    hexSelAnchor = 0;
                    hexInputError = "";
                    hexInputStatus = "";
                } else if (btnHexCancel.contains(mx, my)) {
                    hexModalSlot = null;
                    hexDraggingSelect = false;
                    hexInputError = "";
                    hexInputStatus = "";
                } else {
                    hexSelAnchor = hexCursor;
                }
                return;
            }
            if (customizeExitConfirmOpen) {
                Rectangle btnConfirmExit = new Rectangle(255, 285, 185, 44);
                Rectangle btnCancelExit  = new Rectangle(460, 285, 185, 44);
                if (btnConfirmExit.contains(mx, my)) {
                    exitCustomizeWithoutSaving();
                } else if (btnCancelExit.contains(mx, my)) {
                    customizeExitConfirmOpen = false;
                }
                return;
            }
            if (controller.isCoopMode()) {
                if (new Rectangle(354, 100, 214, 28).contains(mx, my)) { customizePlayerIdx = 0; return; }
                if (new Rectangle(580, 100, 214, 28).contains(mx, my)) { customizePlayerIdx = 1; return; }
            }
            if (new Rectangle(116, 370, 48, 28).contains(mx, my)) {
                customizePreviewDirIdx = (customizePreviewDirIdx + 3) % 4;
                return;
            }
            if (new Rectangle(276, 370, 48, 28).contains(mx, my)) {
                customizePreviewDirIdx = (customizePreviewDirIdx + 1) % 4;
                return;
            }
            Player target = (customizePlayerIdx == 0) ? controller.getPlayer() : controller.getPlayer2();
            OperatorCosmetics cos = target.getCosmetics();

            Rectangle rSkin  = new Rectangle(580, 136, 214, 36);
            Rectangle rHairC = new Rectangle(580, 178, 214, 36);
            Rectangle rEyeC  = new Rectangle(354, 220, 214, 36);
            Rectangle rHatC  = new Rectangle(580, 262, 214, 36);
            Rectangle rSuitC = new Rectangle(580, 304, 214, 36);
            Rectangle rPantC = new Rectangle(580, 346, 214, 36);

            if (new Rectangle(354, 136, 214, 36).contains(mx, my))      cos.cycleBodyType();
            else if (rSkin.contains(mx, my)) {
                if (getCosmeticSwatchRect(rSkin).contains(mx, my))  openHexColorModal(OperatorCosmetics.ColorSlot.SKIN, cos);
                else cos.cycleSkin();
            } else if (new Rectangle(354, 178, 214, 36).contains(mx, my)) cos.cycleHairStyle();
            else if (rHairC.contains(mx, my)) {
                if (getCosmeticSwatchRect(rHairC).contains(mx, my)) openHexColorModal(OperatorCosmetics.ColorSlot.HAIR, cos);
                else cos.cycleHairColor();
            } else if (rEyeC.contains(mx, my)) {
                if (getCosmeticSwatchRect(rEyeC).contains(mx, my))  openHexColorModal(OperatorCosmetics.ColorSlot.EYE, cos);
                else cos.cycleEyeColor();
            } else if (new Rectangle(580, 220, 214, 36).contains(mx, my)) cos.cycleFaceFeature();
            else if (new Rectangle(354, 262, 214, 36).contains(mx, my))   cos.cycleHatStyle(controller.isCampaignCompleted());
            else if (rHatC.contains(mx, my)) {
                if (getCosmeticSwatchRect(rHatC).contains(mx, my))  openHexColorModal(OperatorCosmetics.ColorSlot.HAT, cos);
                else cos.cycleHardhat();
            } else if (new Rectangle(354, 304, 214, 36).contains(mx, my)) cos.cycleSuitStyle();
            else if (rSuitC.contains(mx, my)) {
                if (getCosmeticSwatchRect(rSuitC).contains(mx, my)) openHexColorModal(OperatorCosmetics.ColorSlot.SUIT, cos);
                else cos.cycleSuit();
            } else if (new Rectangle(354, 346, 214, 36).contains(mx, my)) cos.cycleVisor();
            else if (rPantC.contains(mx, my)) {
                if (getCosmeticSwatchRect(rPantC).contains(mx, my)) openHexColorModal(OperatorCosmetics.ColorSlot.PANTS, cos);
                else cos.cycleBootColor();
            } else if (new Rectangle(104, 420, 232, 44).contains(mx, my)) {
                cos.randomize(controller.isCampaignCompleted());
                playSfx(assets.sfxSuccess, 1.15f);
            } else if (new Rectangle(354, 420, 268, 44).contains(mx, my)) {
                finishCustomizeStep();
            } else if (new Rectangle(632, 420, 162, 44).contains(mx, my)) {
                customizeExitConfirmOpen = true;
            }
            return;
        }

        if (screenState == ScreenState.SHOP) {
            if (shopTourStep >= 0) {
                advanceShopTour();
                return;
            }
            Player p = controller.getPlayer();
            UpgradeShop shop = controller.getShop();
            CleanerBot bot = controller.getCleanerBot();

            if (rectShopAndrew.contains(mx, my)) {
                playSfx(assets.sfxClick, 1.15f);
                triggerAndrewShopBanter();
                return;
            } else if (btnShopTab.contains(mx, my)) {
                shopLoadoutTab = !shopLoadoutTab;
                if (shopLoadoutTab) {
                    setAndrewShopSpeech("Pick up to three power ups for your next shift! I will toss them all onto the floor when you clock in.", Color.CYAN, false);
                } else {
                    initAndrewShopGreeting();
                }
                return;
            } else if (btnShopBack.contains(mx, my)) {
                returnToPreviousScreen();
                return;
            }

            if (shopLoadoutTab) {
                PowerUpType[] types = PowerUpType.values();
                for (int i = 0; i < types.length; i++) {
                    Rectangle card = getShopPowerUpRect(i);
                    if (card.contains(mx, my)) {
                        PowerUpType chosen = types[i];
                        if (shop.isLoadoutFull()) {
                            playSfx(assets.sfxClick, 0.9f);
                            setAndrewShopSpeech("Your loadout is full! Click any packed slot box to refund it and swap in something else.", Color.GOLD, false);
                        } else if (chosen == PowerUpType.SUPERCHARGER && Math.max(bot.getLevel(), shop.getPurchasedBotLevel()) <= 0) {
                            playSfx(assets.sfxError, 1.0f);
                            setAndrewShopSpeech("Unlock CleanerBot first before grabbing a Supercharger battery!", Color.ORANGE, false);
                        } else if (shop.buyLoadoutPowerUp(p, chosen)) {
                            playSfx(assets.sfxPowerUp, 1.1f);
                            int count = shop.getQueuedLoadoutCount();
                            setAndrewShopSpeech("Packed " + chosen.label + " (" + count + "/3)! I will toss all packed items onto the floor when your next shift starts!", new Color(0.28f, 0.96f, 0.56f, 1f), true);
                            SaveManager.save(controller);
                        } else {
                            playSfx(assets.sfxError, 1.0f);
                            triggerAndrewShopCantAfford();
                        }
                        return;
                    }
                }
                for (int s = 0; s < UpgradeShop.MAX_LOADOUT_POWERUPS; s++) {
                    if (s < shop.getQueuedLoadoutCount() && getShopLoadoutSlotRect(s).contains(mx, my)) {
                        PowerUpType refunded = shop.refundLoadoutPowerUpAt(p, s);
                        if (refunded != null) {
                            playSfx(assets.sfxCoin, 0.92f, 0.85f);
                            setAndrewShopSpeech("Put back " + refunded.label + " and refunded $" + refunded.shopCost + "! Pick whatever else you need.", Color.CYAN, false);
                            SaveManager.save(controller);
                        }
                        return;
                    }
                }
                return;
            }

            if (btnShopBoots.contains(mx, my)) {
                if (shop.getPurchasedBootsLevel() >= 10) {
                    playSfx(assets.sfxClick, 0.9f);
                    triggerAndrewShopAlreadyMaxed("Speed Boots");
                } else if (shop.buyBootsUpgrade(p)) {
                    playSfx(assets.sfxSuccess, 1.0f);
                    triggerAndrewShopBought(0, shop.getPurchasedBootsLevel());
                } else {
                    playSfx(assets.sfxError, 1.0f);
                    triggerAndrewShopCantAfford();
                }
            } else if (btnShopStation.contains(mx, my)) {
                if (shop.getPurchasedStationLevel() >= 10) {
                    playSfx(assets.sfxClick, 0.9f);
                    triggerAndrewShopAlreadyMaxed("Station Overclock");
                } else if (shop.buyStationUpgrade(p)) {
                    playSfx(assets.sfxSuccess, 1.0f);
                    triggerAndrewShopBought(1, shop.getPurchasedStationLevel());
                } else {
                    playSfx(assets.sfxError, 1.0f);
                    triggerAndrewShopCantAfford();
                }
            } else if (btnShopHoppers.contains(mx, my)) {
                if (shop.getPurchasedHopperLevel() >= 10) {
                    playSfx(assets.sfxClick, 0.9f);
                    triggerAndrewShopAlreadyMaxed("Bin Hoppers");
                } else if (shop.buyHopperUpgrade(p, controller.getBays())) {
                    playSfx(assets.sfxSuccess, 1.0f);
                    triggerAndrewShopBought(2, shop.getPurchasedHopperLevel());
                } else {
                    playSfx(assets.sfxError, 1.0f);
                    triggerAndrewShopCantAfford();
                }
            } else if (btnShopBot.contains(mx, my)) {
                if (shop.getPurchasedBotLevel() >= 10) {
                    playSfx(assets.sfxClick, 0.9f);
                    triggerAndrewShopAlreadyMaxed("CleanerBot");
                } else if (shop.buyBotUpgrade(p, bot)) {
                    playSfx(assets.sfxSuccess, 1.15f);
                    triggerAndrewShopBought(3, shop.getPurchasedBotLevel());
                } else {
                    playSfx(assets.sfxError, 1.0f);
                    triggerAndrewShopCantAfford();
                }
            }
            SaveManager.save(controller);
            return;
        }

        if (screenState == ScreenState.MINIGAME && activeMinigameStation != null) {
            switch (activeMinigameStation.getType()) {
                case WASHER -> {
                    Iterator<Rectangle> it = washerValves.iterator();
                    while (it.hasNext()) {
                        if (it.next().contains(mx, my)) {
                            it.remove();
                            playSfx(assets.sfxGrab, 1.25f);
                            if (washerValves.isEmpty()) completeMachineMinigame();
                            return;
                        }
                    }
                }
                case DISMANTLER -> {
                    if (new Rectangle(320, 315, 260, 48).contains(mx, my)) {
                        if (sawMarkerPos >= 0.36f && sawMarkerPos <= 0.64f) {
                            sawHitsRemaining--;
                            playSfx(assets.sfxGrab, 1.3f);
                            if (sawHitsRemaining <= 0) completeMachineMinigame();
                        } else {
                            playSfx(assets.sfxError, 1.0f);
                        }
                    }
                }
                case NEUTRALIZER -> {
                    for (int i = 0; i < 3; i++) {
                        Rectangle coolBtn = new Rectangle(275 + i * 125, 325, 100, 42);
                        if (coolBtn.contains(mx, my)) {
                            plasmaHeat[i] = Math.max(0f, plasmaHeat[i] - 0.35f);
                            playSfx(assets.sfxGrab, 1.15f);
                            if (plasmaHeat[0] <= 0.25f && plasmaHeat[1] <= 0.25f && plasmaHeat[2] <= 0.25f) {
                                completeMachineMinigame();
                            }
                            return;
                        }
                    }
                }
            }
            return;
        }

        if (controller.isGameOver() || controller.isGameWon()) {
            if (debriefLogMaxScroll > 0.5f && debriefScrollTrackRect.contains(mx, my)) {
                if (debriefScrollThumbRect.contains(mx, my)) {
                    debriefLogDragging = true;
                    debriefLogDragGrabY = my - debriefScrollThumbRect.y;
                } else {
                    debriefLogDragging = true;
                    debriefLogDragGrabY = debriefScrollThumbRect.height * 0.5f;
                    updateDebriefScrollFromDrag(my);
                }
                return;
            }
            if (controller.isGameWon()) {
                if (btnDebriefRetry.contains(mx, my)) {
                    startBlastDoorTransition(() -> {
                        controller.startEndlessOvertime();
                        gameOverSoundPlayed = false;
                        screenState = ScreenState.PLAYING;
                        syncBackgroundMusic();
                    });
                } else if (btnDebriefShop.contains(mx, my)) {
                    startCloudTransition(() -> {
                        controller.resetGame();
                        gameOverSoundPlayed = false;
                        customizeOnboardingFlow = false;
                        customizePlayerIdx = 0;
                        previousState = ScreenState.WORLD_MAP;
                        snapshotCustomizeState();
                        screenState = ScreenState.CUSTOMIZE;
                        syncBackgroundMusic();
                    });
                } else if (btnDebriefMenu.contains(mx, my)) {
                    startCloudTransition(() -> {
                        controller.resetGame();
                        gameOverSoundPlayed = false;
                        openWorldMapImmediate(false);
                    });
                }
                return;
            }
            if (btnDebriefRetry.contains(mx, my)) {
                previousState = ScreenState.PLAYING;
                screenState = ScreenState.RESTART_CONFIRM;
            } else if (btnDebriefShop.contains(mx, my)) {
                previousState = ScreenState.PLAYING;
                screenState = ScreenState.SHOP;
            } else if (btnDebriefMenu.contains(mx, my)) {
                startCloudTransition(() -> {
                    controller.setEndlessMode(false);
                    controller.resetGame();
                    gameOverSoundPlayed = false;
                    openWorldMapImmediate(false);
                });
            }
            return;
        }

        if (btnHudPause.contains(mx, my)) { screenState = ScreenState.PAUSED; return; }
        if (controller.isEndlessBreakActive() && !controller.isEndlessBreakEndLeadActive()
                && countdownTimer <= 0f && btnHudSkipBreak.contains(mx, my)) {
            controller.skipEndlessBreak();
            return;
        }

        CleanerBot hudBot = controller.getCleanerBot();
        if (hudBot.getLevel() > 0) {
            if (!botHudExpanded) {
                if (btnBotHudTab.contains(mx, my)) {
                    botHudExpanded = true;
                    return;
                }
            } else if (rectBotHudPanel.contains(mx, my)) {
                boolean changed = false;
                if (btnBotHudToggle.contains(mx, my)) {
                    botHudExpanded = false;
                } else if (btnBotPriority.contains(mx, my)) {
                    hudBot.cyclePriority();
                    playSfx(assets.sfxSuccess, 1.18f);
                    changed = true;
                } else if (btnBotToggleBins.contains(mx, my)) {
                    hudBot.toggleSortBins();
                    changed = true;
                } else if (btnBotToggleMach.contains(mx, my)) {
                    if (hudBot.canUseMachines()) {
                        hudBot.toggleProcessMachines();
                        changed = true;
                    } else {
                        playSfx(assets.sfxError, 1.0f);
                    }
                } else if (btnBotToggleFork.contains(mx, my)) {
                    if (hudBot.canUseForklift()) {
                        hudBot.toggleWakeForklift();
                        changed = true;
                    } else {
                        playSfx(assets.sfxError, 1.0f);
                    }
                }
                if (changed) SaveManager.save(controller);
                return;
            }
        }

        if (isGameplayPausedByTransition() || isWaitingForInitialTutorialItem()) return;

        if (mobileHudEnabled) {
            if (new Rectangle(760, 360, 110, 52).contains(mx, my)) {
                beginOrTriggerAction(0);
                return;
            }
            if (new Rectangle(640, 360, 105, 52).contains(mx, my)) {
                controller.getPlayer().triggerDash();
                return;
            }
        }

        controls.notifyKeyboardMouseInput(0);
        if (isEffectiveMouseAim()) {
            controller.getPlayer().aimAt(mx, my);
        }
        beginOrTriggerAction(0);
    }

    private void handleKeyPress(int keycode) {
        // Global [F11] Hotkey for Borderless Fullscreen from anywhere in the game!
        if (keycode == Input.Keys.F11) {
            toggleBorderlessFullscreen();
            playSfx(assets.sfxClick, 1.1f);
            return;
        }

        if (fileDialogOpen || doorTransitionActive || cloudTransitionActive || mapZoomActive) return;

        if (screenState == ScreenState.EPILEPSY_WARNING) {
            if (epilepsyTimer > 0.65f) {
                finishEpilepsyDisclaimer();
            }
            return;
        }

        if (screenState == ScreenState.INTRO_SPLASH) {
            if (introTimer > 0.35f) {
                finishIntroSplash();
            }
            return;
        }

        if (screenState == ScreenState.PLAYING && activeTutorialStep != null) {
            if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER || keycode == Input.Keys.ESCAPE
                    || keycode == controls.getKey(ControlConfig.Action.P1_ACTION)
                    || (controller.isCoopMode() && keycode == controls.getKey(ControlConfig.Action.P2_ACTION))) {
                advanceTutorialDialogue();
            }
            return;
        }

        if (screenState == ScreenState.SHIFT_COMPLETE && shopGuideDialogueOpen) {
            if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER || keycode == Input.Keys.ESCAPE
                    || keycode == controls.getKey(ControlConfig.Action.P1_ACTION)
                    || (controller.isCoopMode() && keycode == controls.getKey(ControlConfig.Action.P2_ACTION))) {
                advanceShopGuideDialogue();
            }
            return;
        }

        if (screenState == ScreenState.SHOP && shopTourStep >= 0) {
            if (keycode == Input.Keys.SPACE || keycode == Input.Keys.ENTER || keycode == Input.Keys.ESCAPE
                    || keycode == controls.getKey(ControlConfig.Action.P1_ACTION)
                    || (controller.isCoopMode() && keycode == controls.getKey(ControlConfig.Action.P2_ACTION))) {
                advanceShopTour();
            }
            return;
        }

        // Capture typing, selection, and clipboard controls when the Customize Hex Color modal is open
        if (screenState == ScreenState.CUSTOMIZE && hexModalSlot != null) {
            boolean ctrl = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
                    || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
            boolean shift = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                    || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);

            if (keycode == Input.Keys.ESCAPE) {
                hexModalSlot = null;
                hexDraggingSelect = false;
                hexInputError = "";
                hexInputStatus = "";
                playSfx(assets.sfxClick, 0.9f);
            } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                applyHexColorModal();
            } else if (ctrl && keycode == Input.Keys.A) {
                hexSelAnchor = 0;
                hexCursor = hexInputBuffer.length();
                hexInputStatus = "";
            } else if (ctrl && keycode == Input.Keys.C) {
                copyHexSelection(false);
            } else if (ctrl && keycode == Input.Keys.X) {
                copyHexSelection(true);
            } else if (ctrl && keycode == Input.Keys.V) {
                String clip = Gdx.app.getClipboard() != null ? Gdx.app.getClipboard().getContents() : null;
                if (clip != null) {
                    StringBuilder cleaned = new StringBuilder();
                    for (int i = 0; i < clip.length() && cleaned.length() < 6; i++) {
                        char ch = clip.charAt(i);
                        if ((ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f') || (ch >= 'A' && ch <= 'F')) {
                            cleaned.append(Character.toUpperCase(ch));
                        }
                    }
                    if (!cleaned.isEmpty()) {
                        insertHexChars(cleaned.toString(), true);
                        hexInputStatus = "Pasted #" + cleaned + "!";
                    }
                }
            } else if (keycode == Input.Keys.LEFT) {
                if (hexSelAnchor != hexCursor && !shift) {
                    hexCursor = Math.min(hexSelAnchor, hexCursor);
                    hexSelAnchor = hexCursor;
                } else {
                    hexCursor = Math.max(0, hexCursor - 1);
                    if (!shift) hexSelAnchor = hexCursor;
                }
                hexInputStatus = "";
            } else if (keycode == Input.Keys.RIGHT) {
                if (hexSelAnchor != hexCursor && !shift) {
                    hexCursor = Math.max(hexSelAnchor, hexCursor);
                    hexSelAnchor = hexCursor;
                } else {
                    hexCursor = Math.min(hexInputBuffer.length(), hexCursor + 1);
                    if (!shift) hexSelAnchor = hexCursor;
                }
                hexInputStatus = "";
            } else if (keycode == Input.Keys.HOME) {
                hexCursor = 0;
                if (!shift) hexSelAnchor = hexCursor;
            } else if (keycode == Input.Keys.END) {
                hexCursor = hexInputBuffer.length();
                if (!shift) hexSelAnchor = hexCursor;
            } else if (keycode == Input.Keys.BACKSPACE) {
                if (ctrl) {
                    hexInputBuffer = "";
                    hexCursor = 0;
                    hexSelAnchor = 0;
                } else if (hexSelAnchor != hexCursor) {
                    deleteHexSelection();
                } else if (hexCursor > 0) {
                    hexInputBuffer = hexInputBuffer.substring(0, hexCursor - 1) + hexInputBuffer.substring(hexCursor);
                    hexCursor--;
                    hexSelAnchor = hexCursor;
                }
                hexInputError = "";
                hexInputStatus = "";
            } else if (keycode == Input.Keys.FORWARD_DEL) {
                if (hexSelAnchor != hexCursor) {
                    deleteHexSelection();
                } else if (hexCursor < hexInputBuffer.length()) {
                    hexInputBuffer = hexInputBuffer.substring(0, hexCursor) + hexInputBuffer.substring(hexCursor + 1);
                }
                hexInputError = "";
                hexInputStatus = "";
            }
            return;
        }

        // Capture ANY physical key when rebinding on the Visual Keyboard screen
        if (screenState == ScreenState.CONTROLS && awaitingKeyRebind) {
            if (keycode == Input.Keys.ESCAPE) {
                awaitingKeyRebind = false;
                playSfx(assets.sfxClick, 0.9f);
            } else {
                controls.setKey(selectedBindAction, keycode);
                awaitingKeyRebind = false;
                playSfx(assets.sfxSuccess, 1.15f);
            }
            return;
        }

        if (keycode == Input.Keys.ESCAPE) {
            resetAllThrowCharges();
            boolean changed = true;
            if (victoryCelebrationActive) {
                openShiftCompleteScreen();
            } else if (isDebriefOpen()) {
                startCloudTransition(() -> {
                    controller.resetGame();
                    gameOverSoundPlayed = false;
                    openWorldMapImmediate(false);
                });
            } else if (screenState == ScreenState.SHIFT_COMPLETE) {
                shopGuideArrowActive = false;
                final int completedNode = controller.getCurrentLevelIndex();
                startCloudTransition(() -> {
                    controller.completeShiftPromotion();
                    openWorldMapImmediate(false, completedNode);
                });
            } else if (screenState == ScreenState.CONTROLS) {
                awaitingKeyRebind = false;
                screenState = ScreenState.OPTIONS;
            } else if (screenState == ScreenState.MAIN_MENU) {
                screenState = ScreenState.EXIT_CONFIRM;
            } else if (screenState == ScreenState.EXIT_CONFIRM) {
                screenState = ScreenState.MAIN_MENU;
            } else if (screenState == ScreenState.MODE_SELECT) {
                if (modeSelectChosen != -1) return;
                screenState = modeSelectBackState;
            } else if (screenState == ScreenState.FACILITY_PREVIEW) {
                exitFacilityPreviewToMap();
            } else if (screenState == ScreenState.SAVE_SLOTS && pendingConfirmAction != ConfirmAction.NONE) {
                pendingConfirmAction = ConfirmAction.NONE;
                pendingConfirmSlot = -1;
            } else if (screenState == ScreenState.PLAYING) {
                screenState = ScreenState.PAUSED;
            } else if (screenState == ScreenState.PAUSED) {
                screenState = ScreenState.PLAYING;
            } else if (screenState == ScreenState.WORLD_MAP) {
                if (mapIntroTourActive) {
                    mapIntroTourActive = false;
                    mapCamReturnDelay = 0f;
                } else if (mapDeployPromptOpen) {
                    mapDeployPromptOpen = false;
                } else {
                    startCloudTransition(() -> {
                        previousState = ScreenState.MAIN_MENU;
                        modeSelectBackState = ScreenState.MAIN_MENU;
                        pendingNewSave = !SaveManager.slotExists(SaveManager.getActiveSlot()) || !controller.isP1Customized();
                        modeSelectChosen = -1;
                        screenState = ScreenState.MODE_SELECT;
                        syncBackgroundMusic();
                    });
                }
            } else if (screenState == ScreenState.CUSTOMIZE) {
                if (customizeExitConfirmOpen) {
                    customizeExitConfirmOpen = false;
                } else {
                    customizeExitConfirmOpen = true;
                }
            } else if (screenState == ScreenState.OPTIONS || screenState == ScreenState.SAVE_SLOTS
                    || screenState == ScreenState.SHOP || screenState == ScreenState.RESTART_CONFIRM
                    || screenState == ScreenState.ENDLESS_EXIT_CONFIRM) {
                returnToPreviousScreen();
            } else {
                changed = false;
            }
            if (changed) {
                playSfx(assets.sfxClick, 1.0f);
            }
            return;
        }

        if (screenState == ScreenState.CONTROLS) return;

        if (keycode == Input.Keys.O && screenState != ScreenState.CUSTOMIZE && screenState != ScreenState.PLAYING) {
            resetAllThrowCharges();
            playSfx(assets.sfxClick, 1.0f);
            if (screenState == ScreenState.OPTIONS) {
                screenState = previousState;
            } else {
                previousState = screenState;
                screenState = ScreenState.OPTIONS;
            }
            return;
        }

        if (screenState == ScreenState.WORLD_MAP) {
            if (mapIntroTourActive) {
                mapIntroTourActive = false;
                mapCamReturnDelay = 0f;
                return;
            }
            if (mapUnlockAnimTo != -1) return;

            if (mapDeployPromptOpen) {
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    mapDeployPromptOpen = false;
                    final int chosen = selectedMapNode;
                    startBlastDoorTransition(() -> {
                        controller.selectLevel(chosen);
                        screenState = ScreenState.PLAYING;
                        syncBackgroundMusic();
                    });
                }
                return;
            }

            if (keycode == Input.Keys.D || keycode == Input.Keys.RIGHT || keycode == Input.Keys.W || keycode == Input.Keys.UP) {
                stepMapSelection(1);
            } else if (keycode == Input.Keys.A || keycode == Input.Keys.LEFT || keycode == Input.Keys.S || keycode == Input.Keys.DOWN) {
                stepMapSelection(-1);
            } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                if (isMapAvatarWalking()) {
                    if (mapSpeedUpEligible) {
                        mapSpeedUpActive = !mapSpeedUpActive;
                        playSfx(assets.sfxGrab, mapSpeedUpActive ? 1.35f : 0.95f);
                    }
                } else {
                    startFacilityPreviewZoom();
                }
            }
            return;
        }

        if (screenState == ScreenState.FACILITY_PREVIEW) {
            if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                final int chosen = selectedMapNode;
                startBlastDoorTransition(() -> {
                    controller.selectLevel(chosen);
                    screenState = ScreenState.PLAYING;
                    syncBackgroundMusic();
                });
            }
            return;
        }

        if (screenState == ScreenState.CUSTOMIZE) {
            if (customizeExitConfirmOpen) return;
            Player target = (customizePlayerIdx == 0) ? controller.getPlayer() : controller.getPlayer2();
            OperatorCosmetics cos = target.getCosmetics();
            if (keycode == Input.Keys.LEFT || keycode == Input.Keys.A) {
                customizePreviewDirIdx = (customizePreviewDirIdx + 3) % 4;
                playSfx(assets.sfxClick, 1.1f);
                return;
            } else if (keycode == Input.Keys.RIGHT || keycode == Input.Keys.D) {
                customizePreviewDirIdx = (customizePreviewDirIdx + 1) % 4;
                playSfx(assets.sfxClick, 1.1f);
                return;
            } else if (keycode == Input.Keys.R) {
                cos.randomize(controller.isCampaignCompleted());
                playSfx(assets.sfxSuccess, 1.15f);
            } else if (keycode == Input.Keys.NUM_1) cos.cycleBodyType();
            else if (keycode == Input.Keys.NUM_2) cos.cycleHairStyle();
            else if (keycode == Input.Keys.NUM_3) cos.cycleHatStyle(controller.isCampaignCompleted());
            else if (keycode == Input.Keys.NUM_4) cos.cycleVisor();
            else if (keycode == Input.Keys.TAB && controller.isCoopMode()) {
                customizePlayerIdx = 1 - customizePlayerIdx;
            } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                finishCustomizeStep();
                return;
            }
            return;
        }

        if (screenState == ScreenState.SHOP || screenState == ScreenState.OPTIONS || screenState == ScreenState.SAVE_SLOTS) {
            if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE || keycode == Input.Keys.B) {
                returnToPreviousScreen();
            }
            return;
        }

        if (screenState == ScreenState.PAUSED) {
            if (keycode == Input.Keys.R) {
                resetAllThrowCharges();
                previousState = ScreenState.PAUSED;
                screenState = ScreenState.RESTART_CONFIRM;
            }
            return;
        }

        if (screenState == ScreenState.PLAYING) {
            if (keycode == Input.Keys.R && controls.findActionForKey(Input.Keys.R) == null) {
                resetAllThrowCharges();
                previousState = ScreenState.PLAYING;
                screenState = ScreenState.RESTART_CONFIRM;
                return;
            }

            if (controller.isGameOver() || controller.isGameWon()) return;

            if (keycode == Input.Keys.M && controls.findActionForKey(Input.Keys.M) == null) { mobileHudEnabled = !mobileHudEnabled; return; }

            if (isGameplayPausedByTransition() || isWaitingForInitialTutorialItem()) return;

            if (keycode == controls.getKey(ControlConfig.Action.P1_DASH)) {
                controller.getPlayer().triggerDash();
            } else if (keycode == controls.getKey(ControlConfig.Action.P1_ACTION)) {
                beginOrTriggerAction(0);
            }
            if (controller.isCoopMode()) {
                if (keycode == controls.getKey(ControlConfig.Action.P2_DASH)) {
                    controller.getPlayer2().triggerDash();
                } else if (keycode == controls.getKey(ControlConfig.Action.P2_ACTION)) {
                    beginOrTriggerAction(1);
                }
            }
        }
    }

    private void triggerActionOrMinigame(int playerIdx) {
        Player p = (playerIdx == 0) ? controller.getPlayer() : controller.getPlayer2();
        if (p.getHeldItem() == null) {
            WorkStation brokenWs = controller.getNearbyStation(p, 84);
            if (brokenWs != null && brokenWs.isBroken()) {
                launchMachineMinigame(brokenWs);
                return;
            }
            if (isNearAndrew(p, 76f) && canReplayTutorialWithAndrew()) {
                replayCurrentTutorial();
                return;
            }
        }

        boolean wasHolding = p.getHeldItem() != null;
        controller.interact(p);
        if (wasHolding && p.getHeldItem() == null) {
            playSfx(assets.sfxThrow, 1.0f);
        } else if (!wasHolding && p.getHeldItem() != null) {
            playSfx(assets.sfxGrab, 1.0f);
        }
    }

    @Override
    public void render() {
        updateGameLoop();

        Gdx.gl.glClearColor(0.08f, 0.11f, 0.15f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        camera.position.set(V_WIDTH / 2f, V_HEIGHT / 2f, 0);
        float shakeMag = doorShake;
        if (screenState == ScreenState.PLAYING) {
            float gameplayShake = (!isGameplayPausedByTransition()
                    && !controller.isGameOver() && !controller.isGameWon()
                    && controller.getScreenShake() > 0) ? 8f : 0f;
            shakeMag = Math.max(shakeMag, Math.max(gameplayShake, countdownShake));
        }
        if (shakeMag > 0.1f) {
            camera.position.x += (float) ((Math.random() - 0.5) * shakeMag);
            camera.position.y += (float) ((Math.random() - 0.5) * shakeMag);
        }
        camera.update();
        batch.setProjectionMatrix(camera.combined);

        updateUiTransitions();

        activeUiButtons.clear();
        suppressHover = false;
        dimDrawnThisFrame = false;
        subDimDrawnThisFrame = false;
        if ((doorTransitionActive && doorProgress >= 0.95f) || (cloudTransitionActive && cloudProgress >= 0.95f)) {
            dimCurrentAlpha = 0f;
            subDimCurrentAlpha = 0f;
        }
        batch.begin();
        switch (screenState) {
            case EPILEPSY_WARNING -> renderEpilepsyWarning();
            case INTRO_SPLASH -> renderIntroSplash();
            case MAIN_MENU -> renderOvercookedMainMenu();
            case MODE_SELECT -> {
                renderBackgroundForOverlay(previousState);
                beginUiPopTransform(uiAnimProgress);
                renderModeSelectModal();
                endUiPopTransform();
            }
            case EXIT_CONFIRM -> {
                renderBackgroundForOverlay(ScreenState.MAIN_MENU);
                beginUiPopTransform(uiAnimProgress);
                renderExitConfirmModal();
                endUiPopTransform();
            }
            case WORLD_MAP -> renderWorldMapScreen();

            case FACILITY_PREVIEW -> renderFacilityPreviewScreen();
            case PAUSED -> {
                renderBackgroundForOverlay(ScreenState.PLAYING);
                beginUiPopTransform(uiAnimProgress);
                renderPauseModal();
                endUiPopTransform();
            }
            case RESTART_CONFIRM -> {
                renderBackgroundForOverlay(ScreenState.PLAYING);
                beginUiPopTransform(uiAnimProgress);
                renderRestartConfirmModal();
                endUiPopTransform();
            }
            case ENDLESS_EXIT_CONFIRM -> {
                renderBackgroundForOverlay(ScreenState.PLAYING);
                beginUiPopTransform(uiAnimProgress);
                renderEndlessExitConfirmModal();
                endUiPopTransform();
            }
            case SHIFT_COMPLETE -> {
                renderBackgroundForOverlay(ScreenState.PLAYING);
                beginUiPopTransform(uiAnimProgress);
                renderShiftCompleteModal();
                endUiPopTransform();
                renderShopGuideOverlay();
            }
            case SAVE_SLOTS -> {
                renderBackgroundForOverlay(previousState);
                beginUiPopTransform(uiAnimProgress);
                renderSaveSlotsModal();
                endUiPopTransform();
            }
            case CUSTOMIZE -> renderCustomizeScreen();
            case SHOP -> renderShop();
            case OPTIONS -> {
                renderBackgroundForOverlay(previousState);
                beginUiPopTransform(uiAnimProgress);
                renderOptionsModal();
                endUiPopTransform();
            }
            case CONTROLS -> {
                renderBackgroundForOverlay(previousState);
                beginUiPopTransform(uiAnimProgress);
                renderControlsScreen();
                endUiPopTransform();
            }
            case PLAYING -> renderFactoryStage();
            case MINIGAME -> {
                renderBackgroundForOverlay(ScreenState.PLAYING);
                beginUiPopTransform(uiAnimProgress);
                renderMinigameOverlay();
                endUiPopTransform();
            }
        }

        boolean countdownDimActive = !doorTransitionActive && countdownTimer > 0f && screenState == ScreenState.PLAYING;
        if (!dimDrawnThisFrame && !countdownDimActive && dimCurrentAlpha > 0.004f) {
            float dtDim = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            dimCurrentAlpha += (0f - dimCurrentAlpha) * Math.min(1f, dtDim * 11f);
            if (dimCurrentAlpha < 0.004f) dimCurrentAlpha = 0f;
            if (dimCurrentAlpha > 0f) {
                renderGbaDimLayers(dimCurrentAlpha);
            }
        }
        if (!subDimDrawnThisFrame && subDimCurrentAlpha > 0.004f) {
            float dtDim = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            subDimCurrentAlpha += (0f - subDimCurrentAlpha) * Math.min(1f, dtDim * 13f);
            if (subDimCurrentAlpha < 0.004f) subDimCurrentAlpha = 0f;
        }

        if (victoryCelebrationActive && screenState == ScreenState.PLAYING) {
            renderVictoryCelebrationOverlay();
        }
        if ((creditAwardActive || creditAwardBannerTimer > 0f)
                && (screenState == ScreenState.PLAYING || screenState == ScreenState.WORLD_MAP)) {
            renderCreditAwardOverlay();
        }

        if (uiNavActive && !shopGuideDialogueOpen && !doorTransitionActive && !cloudTransitionActive && uiAnimProgress >= 0.95f && subModalAnimProgress >= 0.95f && !mapZoomActive) {
            renderGamepadUiHighlight();
        }

        if (screenFadeAlpha > 0.005f) {
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0.05f, 0.08f, 0.12f, screenFadeAlpha), Color.CLEAR);
        }

        if (introWhiteRevealAlpha > 0.005f) {
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0.98f, 0.99f, 1.0f, introWhiteRevealAlpha), Color.CLEAR);
        }

        if (doorTransitionActive || ((countdownTimer > 0f || goBannerTimer > 0f || breakBannerTimer > 0f
                || controller.isEndlessBreakLeadActive() || controller.isEndlessBreakEndLeadActive()
                || !countdownParticles.isEmpty()) && screenState == ScreenState.PLAYING)) {
            renderBlastDoorsAndCountdown();
        }
        if (cloudTransitionActive) {
            renderCloudTransition();
        }
        batch.end();
    }

    private void syncStationAudio() {
        boolean gameplayActive = (screenState == ScreenState.PLAYING)
                && !isGameplayPausedByTransition()
                && !controller.isGameOver()
                && !controller.isGameWon();

        int activeStationLv = controller.getShop().getStationLevel();
        for (WorkStation ws : controller.getStations()) {
            if (ws.getUpgradeLevel() != activeStationLv) {
                ws.setUpgradeLevel(activeStationLv);
            }
            StationType type = ws.getType();
            boolean finished = ws.isFinished();
            int health = ws.getHealth();
            boolean broken = ws.isBroken();

            boolean wasFinished = prevStationFinished.getOrDefault(type, finished);
            int prevHp = prevStationHealth.getOrDefault(type, health);
            boolean wasBroken = prevStationBroken.getOrDefault(type, broken);

            if (gameplayActive) {
                if (finished && !wasFinished) {
                    playSfx(assets.sfxMachineDone, 1.0f);
                }
                if (health < prevHp && !finished) {
                    playSfx(assets.sfxMachineWrong, 1.0f);
                    playSfx(assets.sfxItemZap, 0.95f, 0.90f);
                    if (!broken) {
                        spawnMachineDamageSparks(ws);
                    }
                }
                if (broken && !wasBroken) {
                    playSfx(assets.sfxMachineBreak, 1.0f);
                    spawnMachineBreakBurst(ws);
                }
            }

            prevStationFinished.put(type, finished);
            prevStationHealth.put(type, health);
            prevStationBroken.put(type, broken);

            Sound snd = switch (type) {
                case WASHER -> assets.sfxWasher;
                case DISMANTLER -> assets.sfxDismantler;
                case NEUTRALIZER -> assets.sfxNeutralizer;
            };
            if (snd == null) continue;

            float stationGain = getEffectiveSfxGain() * 0.55f;
            boolean running = gameplayActive && stationGain > 0f
                    && ws.getStoredItem() != null && !finished && !broken;
            Long activeId = activeStationSfxIds.get(type);

            if (running) {
                if (activeId == null) {
                    activeStationSfxIds.put(type, snd.loop(stationGain));
                } else {
                    snd.setVolume(activeId, stationGain);
                }
            } else if (activeId != null) {
                snd.stop(activeId);
                activeStationSfxIds.remove(type);
            }
        }

        // Forklift engine startup, continuous awake hum, bin pickup/drop, & shutoff + snore
        boolean fkBusy = controller.isForkliftBusy();
        StorageBay activeHaul = controller.getActiveHaulBay();
        boolean fkHaulingBin = (activeHaul != null && activeHaul.isBeingHauled());
        float dtAudio = Math.min(0.05f, Gdx.graphics.getDeltaTime());

        if (gameplayActive) {
            if (fkBusy && !prevForkliftBusy) {
                playSfx(assets.sfxForkliftStart, 1.0f);
                forkliftEngineRamp = 0f;
                forkliftSnoreDelay = -1f;
            } else if (!fkBusy && prevForkliftBusy) {
                playSfx(assets.sfxForkliftStop, 1.0f);
                forkliftSnoreDelay = 0.44f;
            }

            if (fkHaulingBin && !prevForkliftHaulingBin) {
                playSfx(assets.sfxForkliftPickup, 1.0f);
            } else if (!fkHaulingBin && prevForkliftHaulingBin) {
                playSfx(assets.sfxForkliftDrop, 1.0f);
            }
        }

        if (forkliftSnoreDelay >= 0f) {
            if (!gameplayActive || fkBusy) {
                forkliftSnoreDelay = -1f;
            } else {
                forkliftSnoreDelay -= dtAudio;
                if (forkliftSnoreDelay <= 0f) {
                    forkliftSnoreDelay = -1f;
                    playSfx(assets.sfxForkliftSnore, 1.0f, 0.85f);
                }
            }
        }

        float engineTargetGain = getEffectiveSfxGain() * 0.42f;
        boolean engineRunning = gameplayActive && fkBusy && engineTargetGain > 0f;
        if (engineRunning && assets.sfxForkliftEngine != null) {
            forkliftEngineRamp = Math.min(1f, forkliftEngineRamp + dtAudio * 2.2f);
            float vol = engineTargetGain * (0.15f + 0.85f * forkliftEngineRamp);
            float engPitch = controller.isTimeSlowActive() ? 0.58f : 1.0f;
            if (forkliftEngineSfxId == -1L) {
                forkliftEngineSfxId = assets.sfxForkliftEngine.loop(vol, engPitch, 0f);
            } else {
                assets.sfxForkliftEngine.setVolume(forkliftEngineSfxId, vol);
                assets.sfxForkliftEngine.setPitch(forkliftEngineSfxId, engPitch);
            }
        } else if (forkliftEngineSfxId != -1L) {
            if (assets.sfxForkliftEngine != null) {
                assets.sfxForkliftEngine.stop(forkliftEngineSfxId);
            }
            forkliftEngineSfxId = -1L;
            forkliftEngineRamp = 0f;
        }

        prevForkliftBusy = fkBusy;
        prevForkliftHaulingBin = fkHaulingBin;

        // Trigger incinerator burn SFX when a missed item gets logged on the belt
        List<String> mistakes = controller.getMistakeLog();
        int curMistakes = mistakes.size();
        if (gameplayActive && curMistakes > prevMistakeCount) {
            for (int i = prevMistakeCount; i < curMistakes; i++) {
                if (mistakes.get(i).startsWith("Missed on belt:")) {
                    playSfx(assets.sfxIncineratorBurn, 1.0f);
                    spawnIncineratorBurnBurst();
                    break;
                }
            }
        }
        prevMistakeCount = curMistakes;

        // Trigger right-bin / wrong-bin sort SFX whenever a StorageBay accepts an item
        for (StorageBay bay : controller.getBays()) {
            BinType bt = bay.getType();
            int curValid = bay.getValidHaulUnits();
            int curWrong = bay.getWrongItemCount();
            int oldValid = prevBayValid.getOrDefault(bt, curValid);
            int oldWrong = prevBayWrong.getOrDefault(bt, curWrong);

            if (gameplayActive) {
                if (curValid > oldValid) {
                    playSfx(assets.sfxBinCorrect, 1.0f);
                    if (andrewWaitingForProcessedSort && (curValid - oldValid) >= 4) {
                        andrewWaitingForProcessedSort = false;
                        andrewExitDelay = 1.05f;
                        controller.getPopups().add(new FloatingText("Andrew: Nailed it! See ya at the Shop!",
                                Math.max(24f, andrewX - 10f), Math.max(76f, andrewY - 40f), java.awt.Color.YELLOW));
                    }
                } else if (curWrong > oldWrong) {
                    playSfx(assets.sfxBinWrong, 1.0f);
                }
            }
            prevBayValid.put(bt, curValid);
            prevBayWrong.put(bt, curWrong);
        }
    }

    private boolean isHovered(Rectangle rect) {
        if (suppressHover || doorTransitionActive || cloudTransitionActive || mapZoomActive) return false;
        if (uiNavActive) {
            return sameRect(uiNavTarget, rect);
        }
        return rect.contains(mouseX, mouseY);
    }

    private boolean isFullScreenState(ScreenState s) {
        return s == ScreenState.EPILEPSY_WARNING || s == ScreenState.INTRO_SPLASH || s == ScreenState.MAIN_MENU || s == ScreenState.WORLD_MAP || s == ScreenState.FACILITY_PREVIEW
                || s == ScreenState.CUSTOMIZE || s == ScreenState.SHOP || s == ScreenState.PLAYING;
    }

    private void renderBackgroundForOverlay(ScreenState bgState) {
        suppressHover = true;
        if (bgState == ScreenState.MAIN_MENU || bgState == ScreenState.MODE_SELECT || bgState == ScreenState.EXIT_CONFIRM) {
            renderOvercookedMainMenu();
        } else if (bgState == ScreenState.WORLD_MAP) {
            renderWorldMapScreen();
        } else {
            renderFactoryStage();
        }
        suppressHover = false;
        activeUiButtons.clear();
    }

    private void updateUiTransitions() {
        float dt = Math.min(0.05f, Gdx.graphics.getDeltaTime());

        if (screenState != lastRenderedState) {
            uiAnimProgress = 0f;
            if (screenState != ScreenState.PLAYING) {
                controller.clearScreenShake();
                countdownShake = 0f;
            }
            if (screenState == ScreenState.SHOP || screenState == ScreenState.CUSTOMIZE
                    || screenState == ScreenState.MAIN_MENU || screenState == ScreenState.FACILITY_PREVIEW) {
                finishCreditAwardImmediate();
            }
            if (screenState == ScreenState.SHOP) {
                if (lastRenderedState != ScreenState.OPTIONS && lastRenderedState != ScreenState.CONTROLS) {
                    shopReturnState = (previousState != ScreenState.SHOP) ? previousState : ScreenState.WORLD_MAP;
                }
                shopLoadoutTab = false;
                initAndrewShopGreeting();
                if (!controller.isTutShopPowerUpDone()) {
                    shopTourStep = 0;
                    shopTourReveal = 0f;
                    shopTourInputLock = 0.28f;
                } else {
                    shopTourStep = -1;
                }
            } else {
                shopTourStep = -1;
            }
            optionsGearAngle = 0f;
            optionsGearVel = 0f;
            optionsGearSpinTimer = 0f;
            optionsGearIdleTimer = 0f;
            if (isFullScreenState(screenState)) {
                if (!doorTransitionActive && !cloudTransitionActive && lastFullScreenState != null
                        && lastFullScreenState != ScreenState.EPILEPSY_WARNING
                        && lastFullScreenState != ScreenState.INTRO_SPLASH
                        && screenState != lastFullScreenState) {
                    screenFadeAlpha = 0.82f;
                }
                lastFullScreenState = screenState;
            }
            lastRenderedState = screenState;
        }
        if (uiAnimProgress < 1f) {
            uiAnimProgress = Math.min(1f, uiAnimProgress + dt * 5.8f); // ~0.17s snappy arcade pop
        }
        if (screenFadeAlpha > 0f) {
            float fadeRate = (screenState == ScreenState.FACILITY_PREVIEW) ? 2.2f : 4.4f;
            screenFadeAlpha = Math.max(0f, screenFadeAlpha - dt * fadeRate);
        }
        if (introWhiteRevealAlpha > 0f) {
            introWhiteRevealAlpha = Math.max(0f, introWhiteRevealAlpha - dt * 2.2f);
        }

        boolean debriefOpen = (screenState == ScreenState.PLAYING) && (controller.isGameOver() || controller.isGameWon());
        boolean hexModalOpen = (screenState == ScreenState.CUSTOMIZE && hexModalSlot != null);
        if ((mapDeployPromptOpen && !prevDeployPrompt)
                || (pendingConfirmAction != ConfirmAction.NONE && prevConfirmAction == ConfirmAction.NONE)
                || (debriefOpen && !prevDebriefOpen)
                || (customizeExitConfirmOpen && !prevCustomizeExitConfirm)
                || (hexModalOpen && !prevHexModalOpen)) {
            subModalAnimProgress = 0f;
        }
        prevDeployPrompt = mapDeployPromptOpen;
        prevConfirmAction = pendingConfirmAction;
        prevDebriefOpen = debriefOpen;
        prevCustomizeExitConfirm = customizeExitConfirmOpen;
        prevHexModalOpen = hexModalOpen;
        if (subModalAnimProgress < 1f) {
            subModalAnimProgress = Math.min(1f, subModalAnimProgress + dt * 6.0f);
        }

        if (botHudExpanded && !prevBotHudExpanded) {
            botHudAnimProgress = 0f;
        }
        prevBotHudExpanded = botHudExpanded;
        if (botHudAnimProgress < 1f) {
            botHudAnimProgress = Math.min(1f, botHudAnimProgress + dt * 6.8f);
        }
    }

    private void beginUiPopTransform(float progress) {
        beginUiPopTransformAt(V_WIDTH / 2f, V_HEIGHT / 2f, progress);
    }

    private void beginUiPopTransformAt(float topDownCx, float topDownCy, float progress) {
        float t = Math.max(0f, Math.min(1f, progress));
        if (t >= 0.999f) return;
        float c1 = 1.15f;
        float c3 = c1 + 1f;
        float ease = 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
        float scale = 0.88f + 0.12f * ease;
        float slideY = -18f * (1f - Math.min(1f, ease));
        float gdxCy = V_HEIGHT - topDownCy;

        uiTransform.idt()
                .translate(topDownCx, gdxCy + slideY, 0f)
                .scale(scale, scale, 1f)
                .translate(-topDownCx, -gdxCy, 0f);
        batch.setTransformMatrix(uiTransform);
        uiTransformActive = true;
        uiTransformProgress = t;
    }

    private void endUiPopTransform() {
        if (uiTransformActive) {
            batch.setTransformMatrix(uiIdentity);
            uiTransformActive = false;
            uiTransformProgress = 1f;
        }
    }

    private boolean sameRect(Rectangle a, Rectangle b) {
        return a != null && b != null
                && Math.abs(a.x - b.x) < 1f && Math.abs(a.y - b.y) < 1f
                && Math.abs(a.width - b.width) < 1f && Math.abs(a.height - b.height) < 1f;
    }

    private Rectangle findNearestUiButton(float cx, float cy) {
        Rectangle best = null;
        float bestD = Float.MAX_VALUE;
        for (Rectangle r : activeUiButtons) {
            float d = (float) Math.hypot((r.x + r.width / 2f) - cx, (r.y + r.height / 2f) - cy);
            if (d < bestD) {
                bestD = d;
                best = r;
            }
        }
        return best;
    }

    private Rectangle findNextUiButton(Rectangle cur, int dirX, int dirY) {
        float cx = cur.x + cur.width / 2f;
        float cy = cur.y + cur.height / 2f;
        Rectangle best = cur;
        float bestScore = Float.MAX_VALUE;
        for (Rectangle r : activeUiButtons) {
            if (sameRect(r, cur)) continue;
            float dx = (r.x + r.width / 2f) - cx;
            float dy = (r.y + r.height / 2f) - cy;
            float primary = dx * dirX + dy * dirY;
            if (primary <= 4f) continue;
            float cross = Math.abs(dx * dirY) + Math.abs(dy * dirX);
            float score = primary + cross * 2.4f;
            if (score < bestScore) {
                bestScore = score;
                best = r;
            }
        }
        return best;
    }

    private boolean handleGamepadUiNavigation() {
        if (fileDialogOpen) return true;
        if (doorTransitionActive || cloudTransitionActive || mapZoomActive) return false;
        if (modeSelectChosen != -1) return true;
        if (screenState == ScreenState.PLAYING && activeTutorialStep != null) {
            if (controls.isPadUiConfirmJustPressed() || controls.isPadUiCancelJustPressed()) {
                advanceTutorialDialogue();
            }
            return false;
        }
        if (screenState == ScreenState.SHIFT_COMPLETE && shopGuideDialogueOpen) {
            if (controls.isPadUiConfirmJustPressed() || controls.isPadUiCancelJustPressed()) {
                advanceShopGuideDialogue();
            }
            return true;
        }
        if (screenState == ScreenState.SHOP && shopTourStep >= 0) {
            if (controls.isPadUiConfirmJustPressed() || controls.isPadUiCancelJustPressed()) {
                advanceShopTour();
            }
            return true;
        }
        if (screenState == ScreenState.EPILEPSY_WARNING) {
            if (epilepsyTimer > 0.65f && (controls.isPadUiConfirmJustPressed()
                    || controls.isPadUiCancelJustPressed()
                    || controls.isPadPauseJustPressed())) {
                finishEpilepsyDisclaimer();
                return true;
            }
            return false;
        }
        if (screenState == ScreenState.INTRO_SPLASH) {
            if (introTimer > 0.35f && (controls.isPadUiConfirmJustPressed()
                    || controls.isPadUiCancelJustPressed()
                    || controls.isPadPauseJustPressed())) {
                finishIntroSplash();
                return true;
            }
            return false;
        }

        // World Map: Left Stick walks between unlocked facility nodes while Right Stick pans camera
        if (screenState == ScreenState.WORLD_MAP && !mapIntroTourActive && mapUnlockAnimTo == -1 && !mapDeployPromptOpen) {
            mapStickCooldown = Math.max(0f, mapStickCooldown - Gdx.graphics.getDeltaTime());
            double sx = controls.getMenuStickX();
            if (Math.abs(sx) > 0.55 && mapStickCooldown <= 0f) {
                stepMapSelection(sx > 0 ? 1 : -1);
                mapStickCooldown = 0.22f;
            }
        }

        boolean up    = controls.isPadUiUpJustPressed();
        boolean down  = controls.isPadUiDownJustPressed();
        boolean left  = controls.isPadUiLeftJustPressed();
        boolean right = controls.isPadUiRightJustPressed();
        boolean anyDpad = up || down || left || right;

        // Sync existing focus target against this frame's live UI buttons
        if (uiNavActive && !activeUiButtons.isEmpty()) {
            boolean stillValid = false;
            if (uiNavTarget != null) {
                for (Rectangle r : activeUiButtons) {
                    if (sameRect(r, uiNavTarget)) {
                        uiNavTarget = r;
                        stillValid = true;
                        break;
                    }
                }
            }
            if (!stillValid) {
                uiNavTarget = (uiNavTarget != null)
                        ? findNearestUiButton(uiNavTarget.x + uiNavTarget.width / 2f, uiNavTarget.y + uiNavTarget.height / 2f)
                        : activeUiButtons.get(0);
            }
        } else if (activeUiButtons.isEmpty()) {
            uiNavTarget = null;
        }

        boolean onWorldMapExplore = (screenState == ScreenState.WORLD_MAP && !mapDeployPromptOpen);
        boolean inMenu = (screenState != ScreenState.PLAYING && !onWorldMapExplore)
                || controller.isGameOver() || controller.isGameWon();

        // While exploring the World Map with UI Nav OFF, D-Pad Left/Right steps between unlocked facilities
        if (onWorldMapExplore && !uiNavActive && !mapIntroTourActive && mapUnlockAnimTo == -1) {
            if (right) {
                stepMapSelection(1);
                return true;
            } else if (left) {
                stepMapSelection(-1);
                return true;
            }
        }

        // Touchpad toggles Roblox-style UI Navigation ON and OFF
        if (controls.isPadUiToggleJustPressed()) {
            if (uiNavActive) {
                uiNavActive = false;
                uiNavTarget = null;
                playSfx(assets.sfxClick, 0.85f);
            } else if (!activeUiButtons.isEmpty()) {
                uiNavActive = true;
                uiNavTarget = activeUiButtons.get(0);
                playSfx(assets.sfxClick, 1.15f);
            }
            return true;
        }

        // D-Pad moves the UI selection highlight (only wakes UI Nav automatically on menu screens, not mid-shift)
        if (anyDpad && !activeUiButtons.isEmpty() && (uiNavActive || inMenu)) {
            if (!uiNavActive || uiNavTarget == null) {
                uiNavActive = true;
                uiNavTarget = activeUiButtons.get(0);
                playSfx(assets.sfxClick, 1.15f);
            } else if (screenState == ScreenState.OPTIONS && (left || right)
                    && (sameRect(uiNavTarget, sliderBgmBar) || sameRect(uiNavTarget, sliderSfxBar))) {
                float delta = right ? 0.10f : -0.10f;
                if (sameRect(uiNavTarget, sliderBgmBar)) {
                    float v = bgmVolume + delta;
                    bgmVolume = (v <= 0.01f) ? 0f : (v >= 0.99f ? 1f : v);
                    syncBackgroundMusic();
                } else {
                    float v = sfxVolume + delta;
                    sfxVolume = (v <= 0.01f) ? 0f : (v >= 0.99f ? 1f : v);
                }
                controls.setAudioVolumes(bgmVolume, sfxVolume);
                controls.save();
                playSfx(assets.sfxClick, 0.90f + sfxVolume * 0.25f, 1.0f);
            } else {
                int dx = right ? 1 : (left ? -1 : 0);
                int dy = down ? 1 : (up ? -1 : 0);
                Rectangle next = findNextUiButton(uiNavTarget, dx, dy);
                if (!sameRect(next, uiNavTarget)) {
                    uiNavTarget = next;
                    playSfx(assets.sfxClick, 1.1f);
                }
            }
            return inMenu;
        }

        // Cross (X) confirms the focused UI/HUD button (returning true prevents leaking into Dash)
        if (controls.isPadUiConfirmJustPressed()) {
            if (uiNavActive && uiNavTarget != null) {
                ScreenState before = screenState;
                float clickX = uiNavTarget.x + uiNavTarget.width / 2f;
                float clickY = uiNavTarget.y + uiNavTarget.height / 2f;
                handleMouseDown(clickX, clickY);
                if (screenState != before) {
                    if (screenState == ScreenState.PLAYING) {
                        uiNavActive = false;
                        uiNavTarget = null;
                    } else {
                        uiNavTarget = null;
                    }
                }
                return true;
            } else if (screenState == ScreenState.WORLD_MAP || screenState == ScreenState.FACILITY_PREVIEW) {
                handleKeyPress(Input.Keys.ENTER);
                return true;
            }
        }

        // Circle (O) mirrors the ESC key (sfxClick now fires directly inside handleKeyPress)
        if (controls.isPadUiCancelJustPressed()) {
            if (uiNavActive || inMenu || onWorldMapExplore || victoryCelebrationActive) {
                handleKeyPress(Input.Keys.ESCAPE);
                if (screenState == ScreenState.PLAYING && !isDebriefOpen()) {
                    uiNavActive = false;
                }
                uiNavTarget = null;
                return true;
            }
        }
        return false;
    }

    private void renderGamepadUiHighlight() {
        if (uiNavTarget == null) return;
        float pulse = 0.65f + 0.35f * (float) Math.sin(menuAnimTick * 0.9f);
        float pad = 3f + (1f - pulse) * 2f;
        float x = uiNavTarget.x - pad;
        float y = uiNavTarget.y - pad;
        float w = uiNavTarget.width + pad * 2f;
        float h = uiNavTarget.height + pad * 2f;
        float gdxY = V_HEIGHT - y - h;
        float t = 3f;

        Color gold = getShinyGoldBorder();

        // Shimmering metallic gold selection outline
        batch.setColor(gold.r, gold.g, gold.b, 0.72f + 0.28f * pulse);
        batch.draw(assets.whitePixel, x, gdxY + h - t, w, t);
        batch.draw(assets.whitePixel, x, gdxY, w, t);
        batch.draw(assets.whitePixel, x, gdxY, t, h);
        batch.draw(assets.whitePixel, x + w - t, gdxY, t, h);

        // Bright specular white-gold corner brackets
        float c = 9f;
        batch.setColor(1.0f, 0.97f, 0.78f, 1f);
        batch.draw(assets.whitePixel, x, gdxY + h - t, c, t);
        batch.draw(assets.whitePixel, x, gdxY + h - c, t, c);
        batch.draw(assets.whitePixel, x + w - c, gdxY + h - t, c, t);
        batch.draw(assets.whitePixel, x + w - t, gdxY + h - c, t, c);
        batch.draw(assets.whitePixel, x, gdxY, c, t);
        batch.draw(assets.whitePixel, x, gdxY, t, c);
        batch.draw(assets.whitePixel, x + w - c, gdxY, c, t);
        batch.draw(assets.whitePixel, x + w - t, gdxY, t, c);
        batch.setColor(Color.WHITE);

        if (screenState == ScreenState.PLAYING) {
            drawHudPanel(180, 486, 540, 24, new Color(0.08f, 0.13f, 0.20f, 0.94f), gold);
            drawCenteredText(assets.fontSmall, "UI NAV: [D-PAD] Move | [X] Select | [O] ESC | [TOUCHPAD] Exit", 450, 498, new Color(1.0f, 0.90f, 0.36f, 1f));
        }
    }

    private void updateGameLoop() {
        menuAnimTick += 0.16f;
        updateCreditAwardAnimation(Math.min(0.05f, Gdx.graphics.getDeltaTime()));
        if (sfxPreviewCooldown > 0f) {
            sfxPreviewCooldown = Math.max(0f, sfxPreviewCooldown - Math.min(0.05f, Gdx.graphics.getDeltaTime()));
        }
        if (doorShake > 0f) {
            doorShake = Math.max(0f, doorShake - Math.min(0.05f, Gdx.graphics.getDeltaTime()) * 34f);
        }
        if (saveSlotStatusTimer > 0f) {
            saveSlotStatusTimer = Math.max(0f, saveSlotStatusTimer - Math.min(0.05f, Gdx.graphics.getDeltaTime()));
        }
        if (screenState == ScreenState.SHOP) {
            float dtShop = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            shopBubbleReveal = Math.min(shopBubbleText.length(), shopBubbleReveal + dtShop * 64f);
            if (shopAndrewJumpTimer > 0f) shopAndrewJumpTimer = Math.max(0f, shopAndrewJumpTimer - dtShop);
            if (shopTourStep >= 0 && shopTourStep < SHOP_TOUR_LINES.length) {
                int len = countVisibleMarkupChars(SHOP_TOUR_LINES[shopTourStep]);
                shopTourReveal = Math.min(len, shopTourReveal + dtShop * 62f);
                if (shopTourInputLock > 0f) shopTourInputLock = Math.max(0f, shopTourInputLock - dtShop);
            }
        }
        if (screenState == ScreenState.SHIFT_COMPLETE) {
            float dtGuide = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            if (shopGuideDialogueOpen) {
                int shopBodyLen = countVisibleMarkupChars(SHOP_GUIDE_BODY);
                shopGuideRevealChars = Math.min(shopBodyLen, shopGuideRevealChars + dtGuide * 62f);
                if (shopGuideInputLock > 0f) shopGuideInputLock = Math.max(0f, shopGuideInputLock - dtGuide);
                if (shopGuideAndrewX < 64f) {
                    shopGuideAndrewX = Math.min(64f, shopGuideAndrewX + 260f * dtGuide);
                    shopGuideAndrewWalk += dtGuide * 10.5f;
                    shopGuideAndrewFacing = Direction.RIGHT;
                } else {
                    shopGuideAndrewWalk = 0f;
                    shopGuideAndrewFacing = Direction.DOWN;
                }
            } else if (shopGuideAndrewX > -65f) {
                shopGuideAndrewX = Math.max(-65f, shopGuideAndrewX - 280f * dtGuide);
                shopGuideAndrewWalk += dtGuide * 10.5f;
                shopGuideAndrewFacing = Direction.LEFT;
            }
        }
        if (screenState == ScreenState.MAIN_MENU) {
            float dtMenu = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            menuTipTimer += dtMenu;
            if (menuTipTimer >= MENU_TIP_INTERVAL) {
                menuTipTimer -= MENU_TIP_INTERVAL;
                menuTipIndex = (menuTipIndex + 1) % MENU_TIPS.length;
            }

            // Play Icon: smooth slide right & back on hover
            if (isHovered(btnMenuPlay) || (uiNavActive && sameRect(uiNavTarget, btnMenuPlay))) {
                playIconPhase += dtMenu * 5.2f;
                playIconOffsetX = 7.0f * 0.5f * (1f - (float) Math.cos(playIconPhase));
            } else {
                playIconPhase = 0f;
                playIconOffsetX += (0f - playIconOffsetX) * Math.min(1f, dtMenu * 14f);
            }

            // Saves Floppy: snappy vertical click-bounce + subtle tilt on hover
            if (isHovered(btnMenuSaves) || (uiNavActive && sameRect(uiNavTarget, btnMenuSaves))) {
                savesIconPhase += dtMenu * 6.4f;
                float hop = (float) Math.abs(Math.sin(savesIconPhase));
                savesIconOffsetY = -4.2f * hop;
                savesIconTilt = (float) Math.sin(savesIconPhase * 2.0f) * 8.0f;
            } else {
                savesIconPhase = 0f;
                savesIconOffsetY += (0f - savesIconOffsetY) * Math.min(1f, dtMenu * 14f);
                savesIconTilt += (0f - savesIconTilt) * Math.min(1f, dtMenu * 14f);
            }

        }
        if (screenState == ScreenState.MAIN_MENU || screenState == ScreenState.SHIFT_COMPLETE || isDebriefOpen()) {
            float dtIcon = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            boolean hovOptions = (screenState == ScreenState.MAIN_MENU
                    && (isHovered(btnMenuOptions) || (uiNavActive && sameRect(uiNavTarget, btnMenuOptions))))
                    || (screenState == ScreenState.SHIFT_COMPLETE
                    && (isHovered(btnPostOptions) || (uiNavActive && sameRect(uiNavTarget, btnPostOptions))));
            boolean hovExit = (screenState == ScreenState.MAIN_MENU
                    && (isHovered(btnMenuQuit) || (uiNavActive && sameRect(uiNavTarget, btnMenuQuit))))
                    || (screenState == ScreenState.SHIFT_COMPLETE
                    && (isHovered(btnPostMenu) || (uiNavActive && sameRect(uiNavTarget, btnPostMenu))))
                    || (isDebriefOpen()
                    && (isHovered(btnDebriefMenu) || (uiNavActive && sameRect(uiNavTarget, btnDebriefMenu))));

            // Options Gear: flick-spin on hover, then smoothly spring upright to 0 deg when left untouched
            if (hovOptions) {
                optionsGearIdleTimer = 0f;
                optionsGearSpinTimer -= dtIcon;
                if (optionsGearSpinTimer <= 0f) {
                    optionsGearVel = 540f;
                    optionsGearSpinTimer = 1.15f;
                }
            } else {
                optionsGearSpinTimer = 0f;
                optionsGearIdleTimer += dtIcon;
            }

            if (!hovOptions && optionsGearIdleTimer >= 0.65f && optionsGearVel < 24f) {
                optionsGearVel = 0f;
                float norm = optionsGearAngle % 360f;
                if (norm > 180f) norm -= 360f;
                if (norm < -180f) norm += 360f;
                optionsGearAngle = norm + (0f - norm) * Math.min(1f, dtIcon * 10f);
                if (Math.abs(optionsGearAngle) < 0.6f) {
                    optionsGearAngle = 0f;
                }
            } else {
                optionsGearAngle = (optionsGearAngle - optionsGearVel * dtIcon) % 360f;
                optionsGearVel *= (float) Math.pow(0.055, dtIcon);
                if (optionsGearVel < 2f) optionsGearVel = 0f;
            }

            // Exit Icon: snappy horizontal slide pulse on hover
            if (hovExit) {
                exitIconPhase += dtIcon * 10.5f;
                exitIconOffsetX = 3.5f * 0.5f * (1f - (float) Math.cos(exitIconPhase));
            } else {
                exitIconPhase = 0f;
                exitIconOffsetX += (0f - exitIconOffsetX) * Math.min(1f, dtIcon * 16f);
            }
        }
        if (screenState == ScreenState.MODE_SELECT && modeSelectChosen != -1) {
            float dtMode = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            modeSelectConfirmTimer -= dtMode;
            if (modeSelectConfirmTimer <= 0f) {
                boolean chosenCoop = (modeSelectChosen == 1);
                modeSelectChosen = -1;
                modeSelectConfirmTimer = 0f;
                controller.setCoopMode(chosenCoop);
                enterAfterSaveSelection(pendingNewSave);
            }
        }
        controls.pollControllers(controller.isCoopMode());
        syncStationAudio();

        if (isDebriefOpen()) {
            float dtLog = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            debriefLogMaxScroll = computeDebriefMaxScroll();
            double rStickY = 0.0;
            if (controls.hasPadAim(0)) rStickY = controls.getPadAimY(0);
            else if (controls.hasPadAim(1)) rStickY = controls.getPadAimY(1);
            if (Math.abs(rStickY) > 0.18 && debriefLogMaxScroll > 0.5f) {
                debriefLogScrollTarget += (float) (rStickY * 280.0 * dtLog);
            }
            debriefLogScrollTarget = Math.max(0f, Math.min(debriefLogMaxScroll, debriefLogScrollTarget));
            if (!debriefLogDragging) {
                debriefLogScroll += (debriefLogScrollTarget - debriefLogScroll) * Math.min(1f, dtLog * 16f);
                if (Math.abs(debriefLogScrollTarget - debriefLogScroll) < 0.25f) {
                    debriefLogScroll = debriefLogScrollTarget;
                }
            }
            debriefLogScroll = Math.max(0f, Math.min(debriefLogMaxScroll, debriefLogScroll));
        } else {
            debriefLogDragging = false;
        }

        if (controls.isPadPauseJustPressed()) {
            if (screenState == ScreenState.PLAYING && !isGameplayPausedByTransition() && !isDebriefOpen()) {
                resetAllThrowCharges();
                uiNavActive = true;
                uiNavTarget = null;
                screenState = ScreenState.PAUSED;
                return;
            } else if (screenState == ScreenState.PAUSED) {
                uiNavActive = false;
                uiNavTarget = null;
                screenState = ScreenState.PLAYING;
                return;
            }
        }

        if (handleGamepadUiNavigation()) {
            return;
        }

        if (screenState == ScreenState.EPILEPSY_WARNING) {
            epilepsyTimer += Math.min(0.05f, Gdx.graphics.getDeltaTime());
            if (epilepsyTimer >= EPILEPSY_TOTAL_SEC) {
                finishEpilepsyDisclaimer();
            }
            return;
        }

        if (screenState == ScreenState.INTRO_SPLASH) {
            float dtIntro = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            introTimer += dtIntro;
            if (!introJumpSfxPlayed && introTimer >= 0.55f) {
                introJumpSfxPlayed = true;
                playSfx(assets.sfxIntroJump, 1.0f);
            }
            if (!introChimeSfxPlayed && introTimer >= 1.25f) {
                introChimeSfxPlayed = true;
                playSfx(assets.sfxIntroChime, 1.0f);
            }
            if (introTimer >= INTRO_TOTAL_SEC) {
                finishIntroSplash();
            }
            return;
        }

        // 1. Always tick Hydraulic Blast Door Transition FIRST so transitions from the World Map never freeze!
        if (doorTransitionActive) {
            float dtDoor = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            if (doorClosing) {
                float prevDoorProgress = doorProgress;
                doorProgress = Math.min(1f, doorProgress + 0.055f);
                if (prevDoorProgress < 1f && doorProgress >= 1f) {
                    doorShake = 13f;
                }
                if (doorProgress >= 0.85f) {
                    doorPlateAnim = Math.min(1f, doorPlateAnim + dtDoor * 5.6f);
                }
                if (doorProgress >= 1f) {
                    if (onDoorClosedCallback != null) {
                        onDoorClosedCallback.run();
                        onDoorClosedCallback = null;
                        timeStopWaveRadius = 0f;
                        timeStopWaveAlpha = 0f;
                        timeStopBlend = 0f;
                    }
                    doorHoldTimer--;
                    if (doorHoldTimer <= 0) {
                        doorClosing = false;
                        playSfx(assets.sfxGrab, 0.75f);
                    }
                }
            } else {
                doorProgress = Math.max(0f, doorProgress - 0.055f);
                if (doorProgress <= 0f) {
                    doorTransitionActive = false;
                    if (!controller.isGameWon() && screenState == ScreenState.PLAYING) {
                        uiNavActive = false;
                        uiNavTarget = null;
                        countdownBeatDur = controller.isEndlessBreakActive() ? 1.00f : 0.90f;
                        countdownTimer = countdownBeatDur * 3.0f;
                        countdownStage = 3;
                        countdownBeatAge = 0f;
                        goBannerTimer = 0f;
                        breakBannerTimer = 0f;
                        countdownParticles.clear();
                        triggerCountdownBeat(3);
                    }
                }
            }
            return;
        }

        // 1.5 Clash of Clans-Style Billowing Cloud Transition for World Map Entry/Exit
        if (cloudTransitionActive) {
            float dtCloud = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            if (cloudClosing) {
                cloudProgress = Math.min(1f, cloudProgress + dtCloud * 2.85f);
                if (cloudProgress >= 1f) {
                    if (onCloudCoveredCallback != null) {
                        onCloudCoveredCallback.run();
                        onCloudCoveredCallback = null;
                    }
                    cloudHoldTimer--;
                    if (cloudHoldTimer <= 0) {
                        cloudClosing = false;
                        playSfx(assets.sfxCloudWhoosh, 1.18f, 0.72f);
                    }
                }
            } else {
                cloudProgress = Math.max(0f, cloudProgress - dtCloud * 2.45f);
                if (cloudProgress <= 0f) {
                    cloudTransitionActive = false;
                }
            }
            return;
        }

        // 2. Update Scrolling World Map Eagle-Eye Intro, Road Path-Following, & Momentum Drag/R3 Camera Pan
        if (screenState == ScreenState.WORLD_MAP) {
            float dtMap = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            float maxCam = MAP_WORLD_WIDTH - V_WIDTH;

            if (mapZoomActive) {
                if (mapZoomIn) {
                    if (mapZoomPanning) {
                        float targetCam = Math.max(0f, Math.min(maxCam, mapNodeX[selectedMapNode] - V_WIDTH / 2f));
                        float diff = targetCam - mapCameraX;
                        float step = Math.max(160f * dtMap, Math.abs(diff) * Math.min(1f, dtMap * 9.5f));
                        if (Math.abs(diff) <= step + 1.5f) {
                            mapCameraX = targetCam;
                            mapZoomPanning = false;
                            mapZoomFocusX = Math.max(40f, Math.min(V_WIDTH - 40f, mapNodeX[selectedMapNode] - mapCameraX));
                            mapZoomFocusY = Math.max(60f, Math.min(V_HEIGHT - 60f, mapNodeY[selectedMapNode] - 8f));
                        } else {
                            mapCameraX += Math.signum(diff) * step;
                        }
                        return;
                    }
                    mapZoomProgress = Math.min(1f, mapZoomProgress + dtMap * 1.05f);
                    if (mapZoomProgress >= 1f) {
                        mapZoomActive = false;
                        screenState = ScreenState.FACILITY_PREVIEW;
                        lastFullScreenState = ScreenState.FACILITY_PREVIEW;
                        screenFadeAlpha = 1.0f;
                        if (controls.isControllerControlling(0) || controls.isControllerControlling(1)) {
                            uiNavActive = true;
                            uiNavTarget = btnPreviewDeploy;
                        }
                        syncBackgroundMusic();
                    }
                } else {
                    mapZoomProgress = Math.max(0f, mapZoomProgress - dtMap * 1.35f);
                    if (mapZoomProgress <= 0f) {
                        mapZoomActive = false;
                    }
                }
                return;
            }

            double rStickX = 0.0;
            if (!mapDeployPromptOpen && mapUnlockAnimTo == -1) {
                if (controls.hasPadAim(0)) rStickX = controls.getPadAimX(0);
                else if (controls.hasPadAim(1)) rStickX = controls.getPadAimX(1);
            }
            boolean padPanning = Math.abs(rStickX) > 0.18;
            if (padPanning) {
                mapIntroTourActive = false;
                float targetVel = (float) (rStickX * 720.0);
                mapCamVelocityX += (targetVel - mapCamVelocityX) * Math.min(1f, dtMap * 10f);
                mapCameraX = Math.max(0f, Math.min(maxCam, mapCameraX + mapCamVelocityX * dtMap));
                if (mapCameraX <= 0f || mapCameraX >= maxCam) mapCamVelocityX = 0f;
                mapCamReturnDelay = MAP_CAM_RETURN_WAIT;
            } else if (mapDragging) {
                float prevCam = mapCameraX;
                mapCameraX += (mapDragTargetX - mapCameraX) * Math.min(1f, dtMap * 26f);
                float instVel = (mapCameraX - prevCam) / Math.max(0.001f, dtMap);
                mapCamVelocityX = Math.max(-1800f, Math.min(1800f, mapCamVelocityX * 0.45f + instVel * 0.55f));
                mapCamReturnDelay = MAP_CAM_RETURN_WAIT;
            }

            if (mapIntroTourActive) {
                mapIntroTourProgress += dtMap * 0.21f;
                mapAvatarFacing = Direction.DOWN;
                mapWalkAnimCycle = 0f;
                if (mapIntroTourProgress < 1.0f) {
                    float smooth = (float) (0.5 - 0.5 * Math.cos(mapIntroTourProgress * Math.PI));
                    mapCameraX = smooth * maxCam;
                } else if (mapIntroTourProgress < 2.0f) {
                    float back = mapIntroTourProgress - 1.0f;
                    float smooth = (float) (0.5 - 0.5 * Math.cos(back * Math.PI));
                    float targetCam = Math.max(0f, Math.min(maxCam, mapAvatarX - V_WIDTH / 2f));
                    mapCameraX = maxCam - smooth * (maxCam - targetCam);
                } else {
                    mapIntroTourActive = false;
                    mapCamReturnDelay = 0f;
                }
            } else if (mapUnlockAnimTo != -1) {
                // 0.0..1.0: pave golden road & unlock facility | 1.0..1.25: brief pause | 1.25..2.25: walk over
                mapUnlockAnimProgress += dtMap * 1.05f;
                if (mapUnlockAnimProgress < 1.0f) {
                    int roadStep = (int) (mapUnlockAnimProgress * 12f);
                    if (roadStep > mapUnlockLastRoadStep) {
                        mapUnlockLastRoadStep = roadStep;
                        float pitch = 0.80f * (float) Math.pow(2.0, roadStep / 11.0);
                        playSfx(assets.sfxRoadPave, Math.min(2.0f, pitch), 0.72f);
                    }
                    float roadTipX = evalMapPosX(mapUnlockAnimFrom + (mapUnlockAnimTo - mapUnlockAnimFrom) * mapUnlockAnimProgress);
                    float desiredCam = Math.max(0f, Math.min(maxCam, roadTipX - V_WIDTH / 2f));
                    mapCameraX += (desiredCam - mapCameraX) * Math.min(1f, dtMap * 6f);
                    updateMapAvatarPositions(dtMap, false, 1.0f);
                } else {
                    if (!mapUnlockRoadSfxPlayed) {
                        mapUnlockRoadSfxPlayed = true;
                        playSfx(assets.sfxSuccess, 1.2f);
                    }
                    if (!mapUnlockWalkAfterPave) {
                        updateMapAvatarPositions(dtMap, false, 1.0f);
                        if (mapUnlockAnimProgress >= 1.20f) {
                            mapUnlockAnimFrom = -1;
                            mapUnlockAnimTo = -1;
                            mapUnlockWalkAfterPave = true;
                        }
                    } else if (mapUnlockAnimProgress >= 1.25f) {
                        float walkT = Math.min(1f, (mapUnlockAnimProgress - 1.25f) / 1.0f);
                        float easeT = walkT * walkT * (3f - 2f * walkT);
                        mapPathPos = mapUnlockAnimFrom + (mapUnlockAnimTo - mapUnlockAnimFrom) * easeT;
                        mapAvatarX = evalMapPosX(mapPathPos);
                        mapAvatarY = evalMapPosY(mapPathPos);
                        mapAvatarFacing = (mapUnlockAnimTo >= mapUnlockAnimFrom) ? Direction.RIGHT : Direction.LEFT;
                        mapWalkAnimCycle += dtMap * 10.5f;
                        updateMapAvatarPositions(dtMap, true, 1.0f);
                        float desiredCam = Math.max(0f, Math.min(maxCam, mapAvatarX - V_WIDTH / 2f));
                        mapCameraX += (desiredCam - mapCameraX) * Math.min(1f, dtMap * 8f);
                        if (walkT >= 1f) {
                            selectedMapNode = mapUnlockAnimTo;
                            mapPathPos = mapUnlockAnimTo;
                            mapAvatarX = evalMapPosX(mapPathPos);
                            mapAvatarY = evalMapPosY(mapPathPos);
                            mapUnlockAnimFrom = -1;
                            mapUnlockAnimTo = -1;
                        }
                    } else {
                        updateMapAvatarPositions(dtMap, false, 1.0f);
                    }
                }
            } else {
                // Hold Left/Right keys (or L-Stick) to keep walking smoothly node-to-node
                boolean holdRight = !mapDeployPromptOpen && (
                        Gdx.input.isKeyPressed(Input.Keys.D)
                                || Gdx.input.isKeyPressed(Input.Keys.RIGHT)
                                || Gdx.input.isKeyPressed(Input.Keys.W)
                                || Gdx.input.isKeyPressed(Input.Keys.UP)
                                || controls.getMenuStickX() > 0.55);
                boolean holdLeft = !mapDeployPromptOpen && (
                        Gdx.input.isKeyPressed(Input.Keys.A)
                                || Gdx.input.isKeyPressed(Input.Keys.LEFT)
                                || Gdx.input.isKeyPressed(Input.Keys.S)
                                || Gdx.input.isKeyPressed(Input.Keys.DOWN)
                                || controls.getMenuStickX() < -0.55);

                if (!isMapAvatarWalking()) {
                    if (holdRight && !holdLeft) stepMapSelection(1);
                    else if (holdLeft && !holdRight) stepMapSelection(-1);
                }

                float diff = selectedMapNode - mapPathPos;
                float dist = Math.abs(diff);
                boolean walkingRoad = dist > 0.008f;
                float speedMul = (walkingRoad && mapSpeedUpActive) ? 3.2f : 1.0f;
                if (walkingRoad) {
                    float dir = Math.signum(diff);
                    boolean keepMoving = (dir > 0f && holdRight && selectedMapNode < controller.getMaxUnlockedLevel())
                            || (dir < 0f && holdLeft && selectedMapNode > 0);
                    float easeNearEnd = (keepMoving || mapSpeedUpActive) ? 1f : Math.min(1f, 0.38f + dist * 1.85f);
                    float step = 1.95f * speedMul * easeNearEnd * dtMap;
                    if (step >= dist) {
                        mapPathPos = selectedMapNode;
                        walkingRoad = false;
                    } else {
                        mapPathPos += dir * step;
                        mapAvatarFacing = (dir > 0f) ? Direction.RIGHT : Direction.LEFT;
                        mapWalkAnimCycle += dtMap * (mapSpeedUpActive ? 19.0f : 10.5f);
                    }
                    mapAvatarX = evalMapPosX(mapPathPos);
                    mapAvatarY = evalMapPosY(mapPathPos);
                } else {
                    mapPathPos = selectedMapNode;
                    mapAvatarX = evalMapPosX(mapPathPos);
                    mapAvatarY = evalMapPosY(mapPathPos);
                }

                if (walkingRoad && mapSpeedUpEligible && !mapDeployPromptOpen) {
                    mapSpeedUpAnim = Math.min(1f, mapSpeedUpAnim + dtMap * 4.2f);
                } else {
                    if (!walkingRoad) mapSpeedUpEligible = false;
                    mapSpeedUpActive = false;
                    mapSpeedUpAnim = Math.max(0f, mapSpeedUpAnim - dtMap * 5.2f);
                }

                updateMapAvatarPositions(dtMap, walkingRoad, speedMul);

                if (!mapDragging && !padPanning) {
                    if (Math.abs(mapCamVelocityX) > 4f) {
                        mapCameraX += mapCamVelocityX * dtMap;
                        if (mapCameraX <= 0f) {
                            mapCameraX = 0f;
                            mapCamVelocityX = 0f;
                        } else if (mapCameraX >= maxCam) {
                            mapCameraX = maxCam;
                            mapCamVelocityX = 0f;
                        } else {
                            mapCamVelocityX *= (float) Math.pow(0.035, dtMap);
                        }
                    } else {
                        mapCamVelocityX = 0f;
                    }

                    if (Math.abs(mapCamVelocityX) <= 35f) {
                        if (mapCamReturnDelay > 0f) {
                            mapCamReturnDelay = Math.max(0f, mapCamReturnDelay - dtMap);
                        } else {
                            mapCamVelocityX = 0f;
                            float desiredCam = Math.max(0f, Math.min(maxCam, mapAvatarX - V_WIDTH / 2f));
                            float followRate = walkingRoad ? (mapSpeedUpActive ? 12.0f : 6.5f) : 3.2f;
                            mapCameraX += (desiredCam - mapCameraX) * Math.min(1f, dtMap * followRate);
                        }
                    }
                }
            }

            boolean showEndlessBtn = controller.isCampaignCompleted()
                    && !isMapAvatarWalking()
                    && !mapIntroTourActive
                    && mapUnlockAnimTo == -1
                    && !mapDeployPromptOpen;
            if (showEndlessBtn) {
                mapEndlessBtnAnim = Math.min(1f, mapEndlessBtnAnim + dtMap * 3.4f);
            } else {
                mapEndlessBtnAnim = Math.max(0f, mapEndlessBtnAnim - dtMap * 5.5f);
            }
            return;
        }

        if (screenState == ScreenState.MINIGAME && activeMinigameStation != null) {
            if (activeMinigameStation.getType() == StationType.DISMANTLER) {
                sawMarkerPos += sawMarkerDir * 0.022f;
                if (sawMarkerPos >= 0.95f) { sawMarkerPos = 0.95f; sawMarkerDir = -1f; }
                if (sawMarkerPos <= 0.05f) { sawMarkerPos = 0.05f; sawMarkerDir = 1f; }
            } else if (activeMinigameStation.getType() == StationType.NEUTRALIZER) {
                for (int i = 0; i < 3; i++) {
                    plasmaHeat[i] = Math.min(1.0f, plasmaHeat[i] + 0.0025f);
                }
            }
            return;
        }

        if (screenState != ScreenState.PLAYING) return;

        float dtStage = Math.min(0.05f, Gdx.graphics.getDeltaTime());
        updateFxParticles(dtStage);
        updateHudTickets(dtStage);
        updateCountdownParticles(dtStage);
        if (countdownShake > 0f) countdownShake = Math.max(0f, countdownShake - dtStage * 34f);
        if (countdownFlashAlpha > 0f) countdownFlashAlpha = Math.max(0f, countdownFlashAlpha - dtStage * 3.8f);
        if (goBannerTimer > 0f) goBannerTimer = Math.max(0f, goBannerTimer - dtStage);
        if (breakBannerTimer > 0f) breakBannerTimer = Math.max(0f, breakBannerTimer - dtStage);
        if (forkliftJumpTimer > 0f) forkliftJumpTimer = Math.max(0f, forkliftJumpTimer - dtStage);
        updatePlayerPracticeArrow(dtStage);
        updateAndrewOnFloor(dtStage);
        if (updateTutorialState(dtStage)) {
            forkliftActuallyMoving = false;
            return;
        }

        int speedStage = controller.getTimerSpeedStage();
        syncBackgroundMusic();

        float dtBeat = Math.min(0.05f, Gdx.graphics.getDeltaTime());
        AudioBeatAnalyzer analyzer = assets.getBgmAnalyzer(activeBgmSound);
        float rawBeat = 0f;
        float rawHigh = 0f;
        if (analyzer != null) {
            float hwSec = AudioBeatAnalyzer.getActivePlaybackSeconds(activeBgmId);
            if (hwSec >= 0f) {
                bgmElapsedSec = hwSec;
            } else {
                bgmElapsedSec = (bgmElapsedSec + dtBeat * activeBgmPitch) % analyzer.getDurationSec();
            }
            rawBeat = analyzer.sampleBeat(bgmElapsedSec);
            rawHigh = analyzer.sampleHigh(bgmElapsedSec);
        }

        // Track the pre-shaped kick-drum surge directly (crisp attack, zero double-flicker)
        beatPulse = rawBeat;
        highPulse = rawHigh;
        if (rawBeat > 0.65f && prevRawBeat <= 0.65f) {
            beatFlip++;
        }
        prevRawBeat = rawBeat;

        float targetBorderAlpha = (speedStage >= 2 && !isGameplayPausedByTransition()
                && !controller.isGameOver() && !controller.isGameWon()) ? 1f : 0f;
        beatBorderAlpha += (targetBorderAlpha - beatBorderAlpha) * Math.min(1f, dtBeat * 8f);

        if (victoryCelebrationActive) {
            float dtVic = Math.min(0.05f, Gdx.graphics.getDeltaTime());
            float step60 = dtVic * 60f;
            coinHudPopTimer = Math.max(0f, coinHudPopTimer - dtVic);
            coinBounceSfxCooldown = Math.max(0f, coinBounceSfxCooldown - dtVic);
            coinCollectSfxCooldown = Math.max(0f, coinCollectSfxCooldown - dtVic);

            for (ConfettiPiece cp : confetti) {
                cp.y += cp.vy;
                cp.x += cp.vx + (float) Math.sin(menuAnimTick * 0.5f + cp.swayPhase) * 1.4f;
                if (cp.y > V_HEIGHT + 10) {
                    cp.y = -15;
                    cp.x = (float) (Math.random() * V_WIDTH);
                }
            }

            // Target center of the top-left HUD currency icon (x=26, y=25)
            final float targetX = 26f;
            final float targetY = 25f;
            Iterator<VictoryCoin> coinIt = victoryCoins.iterator();
            while (coinIt.hasNext()) {
                VictoryCoin c = coinIt.next();
                if (!c.spawned) {
                    c.spawnDelay -= dtVic;
                    if (c.spawnDelay <= 0f) {
                        c.spawned = true;
                    } else {
                        continue;
                    }
                }

                // Spin faster while flying toward the HUD
                c.animTimer += dtVic * (c.magnetizing ? 1.55f : 1.0f);

                if (!c.magnetizing) {
                    c.magnetDelay -= dtVic;
                    c.x += c.vx * step60;
                    c.y += c.vy * step60;
                    if (!c.settled) {
                        c.z += c.vz * step60;
                        c.vz -= 0.44f * step60;
                    }

                    // Bounce cleanly off arena walls so coins never fly off-screen
                    if (c.x < 32f) { c.x = 32f; c.vx = Math.abs(c.vx) * 0.72f; }
                    else if (c.x > V_WIDTH - 32f) { c.x = V_WIDTH - 32f; c.vx = -Math.abs(c.vx) * 0.72f; }
                    if (c.y < 76f) { c.y = 76f; c.vy = Math.abs(c.vy) * 0.72f; }
                    else if (c.y > V_HEIGHT - 36f) { c.y = V_HEIGHT - 36f; c.vy = -Math.abs(c.vy) * 0.72f; }

                    // Floor bounce + throttled metallic clink (strictly downward, capped, & hard-settled)
                    if (!c.settled && c.z <= 0f) {
                        c.z = 0f;
                        if (c.vz < -2.1f && c.bounceCount < 3) {
                            float impactVol = Math.min(0.36f, Math.abs(c.vz) * 0.042f);
                            c.vz = -c.vz * 0.52f;
                            c.vx *= 0.76f;
                            c.vy *= 0.76f;
                            c.bounceCount++;
                            if (c.bounceCount <= 2 && coinBounceSfxCooldown <= 0f && coinBounceSfxCount < 16) {
                                playSfx(assets.sfxCoinBounce, 0.88f + (float) Math.random() * 0.36f, impactVol);
                                coinBounceSfxCooldown = 0.075f;
                                coinBounceSfxCount++;
                            }
                        } else {
                            c.vz = 0f;
                            c.settled = true;
                        }
                    }

                    if (c.settled) {
                        c.vx *= (float) Math.pow(0.84, step60);
                        c.vy *= (float) Math.pow(0.84, step60);
                        if (Math.abs(c.vx) < 0.04f) c.vx = 0f;
                        if (Math.abs(c.vy) < 0.04f) c.vy = 0f;
                    }

                    if (c.magnetDelay <= 0f) {
                        c.magnetizing = true;
                        c.magnetSpeed = 280f;
                    }
                } else {
                    // Magnetize individually toward the top-left currency icon
                    float curY = c.y - c.z;
                    float dx = targetX - c.x;
                    float dy = targetY - curY;
                    float dist = (float) Math.hypot(dx, dy);
                    c.magnetSpeed = Math.min(1350f, c.magnetSpeed + 2200f * dtVic);
                    float stepDist = c.magnetSpeed * dtVic;

                    if (dist <= Math.max(16f, stepDist)) {
                        victoryDisplayedCredits = Math.min(victoryFinalCredits, victoryDisplayedCredits + c.value);
                        victoryCoinsCollected++;
                        coinHudPopTimer = 0.14f;
                        if (coinCollectSfxCooldown <= 0f) {
                            float ratio = victoryCoinsCollected / (float) Math.max(1, victoryCoinsTotal);
                            playSfx(assets.sfxCoin, 0.92f + ratio * 0.52f, 0.72f);
                            coinCollectSfxCooldown = 0.048f;
                        }
                        coinIt.remove();
                    } else {
                        c.x += (dx / dist) * stepDist;
                        c.y += (dy / dist) * stepDist;
                        c.z *= (float) Math.pow(0.82, step60);
                    }
                }
            }

            victoryTimer -= dtVic;
            if (victoryCoins.isEmpty()) {
                victoryDisplayedCredits = victoryFinalCredits;
                victoryPostCollectTimer -= dtVic;
            }
            if ((victoryCoins.isEmpty() && victoryPostCollectTimer <= 0f) || victoryTimer <= 0f) {
                victoryDisplayedCredits = victoryFinalCredits;
                openShiftCompleteScreen();
            }
            return;
        }

        if (countdownTimer > 0f) {
            countdownTimer = Math.max(0f, countdownTimer - dtStage);
            countdownBeatAge += dtStage;
            if (controller.isEndlessBreakActive()) {
                controller.syncBreakCountdownTicks((int) Math.ceil(countdownTimer * 60f));
            }
            int newStage = (countdownTimer > countdownBeatDur * 2.0f) ? 3
                    : (countdownTimer > countdownBeatDur ? 2
                    : (countdownTimer > 0f ? 1 : 0));
            if (newStage != countdownStage) {
                countdownStage = newStage;
                countdownBeatAge = 0f;
                if (newStage > 0) {
                    triggerCountdownBeat(newStage);
                } else {
                    if (controller.isEndlessBreakActive()) {
                        controller.finishEndlessBreak();
                    }
                    goBannerTimer = 0.92f;
                    triggerCountdownBeat(0);
                    if (controller.hasTimeSlowRemaining()) {
                        controller.retriggerTimeStopForNewWave();
                    }
                    syncBackgroundMusic(); // Start stage BGM the exact instant GO! explodes
                    maybeSummonAndrewForStageStart();
                }
            }
            if (countdownTimer > 0f) return; // Player unlocks the instant GO! explodes
        }

        boolean waitInitialTut = isWaitingForInitialTutorialItem();
        int activePlayers = controller.isCoopMode() ? 2 : 1;
        float dt = Gdx.graphics.getDeltaTime();
        if (!waitInitialTut) {
            for (int i = 0; i < activePlayers; i++) {
                Player actor = (i == 0) ? controller.getPlayer() : controller.getPlayer2();
                if (!uiNavActive) {
                    if (controls.isPadDashJustPressed(i)) {
                        actor.triggerDash();
                    }
                    if (controls.isPadActionJustPressed(i)) {
                        beginOrTriggerAction(i);
                    }
                    if (controls.isPadActionJustReleased(i) && chargingThrow[i]) {
                        releaseThrowOrPlace(i);
                    }
                }
                if (chargingThrow[i]) {
                    if (actor.getHeldItem() == null) {
                        chargingThrow[i] = false;
                        throwHoldTimer[i] = 0f;
                        throwCharge[i] = 0f;
                    } else {
                        throwHoldTimer[i] += dt;
                        if (throwHoldTimer[i] >= THROW_HOLD_DELAY) {
                            throwCharge[i] = Math.min(1.0f, throwCharge[i] + dt * 1.4f);
                        }
                    }
                }
            }
        }

        double p1Dx = waitInitialTut ? 0 : controls.getMoveX(0, controller.isCoopMode());
        double p1Dy = waitInitialTut ? 0 : controls.getMoveY(0, controller.isCoopMode());
        double p2Dx = (!waitInitialTut && controller.isCoopMode()) ? controls.getMoveX(1, true) : 0;
        double p2Dy = (!waitInitialTut && controller.isCoopMode()) ? controls.getMoveY(1, true) : 0;

        if (!waitInitialTut && mobileHudEnabled && Gdx.input.isTouched()) {
            Vector3 world = viewport.unproject(new Vector3(Gdx.input.getX(), Gdx.input.getY(), 0));
            float tx = world.x;
            float ty = V_HEIGHT - world.y;
            if (Math.hypot(tx - 95, ty - 385) <= 65) {
                p1Dx = tx - 95;
                p1Dy = ty - 385;
            }
        }

        // Auto-sync P1 keyboard/stick aiming when in Co-Op or when controller takes over
        Player p1 = controller.getPlayer();
        boolean effMouseAim = isEffectiveMouseAim();
        p1.setKeyboardAimMode(!effMouseAim);

        controller.updateTick(p1Dx, p1Dy, p2Dx, p2Dy);

        float curFkX = controller.getForkliftX();
        float curFkY = controller.getForkliftY();
        if (prevForkliftTrackX > -900f) {
            double fkDist = Math.hypot(curFkX - prevForkliftTrackX, curFkY - prevForkliftTrackY);
            forkliftActuallyMoving = controller.isForkliftBusy() && fkDist > 0.15;
            if (forkliftActuallyMoving) {
                forkliftWheelPhase += dtStage * (controller.isTimeSlowActive() ? 3.0f : 13.5f);
            }
        } else {
            forkliftActuallyMoving = false;
        }
        prevForkliftTrackX = curFkX;
        prevForkliftTrackY = curFkY;

        checkTutorialTriggers();

        if (!controller.isGameOver() && !controller.isGameWon() && !controller.isShiftVictoryPending()) {
            beltScrollPx += (float) controller.getEffectiveBeltSpeed();
        }

        if (controller.isEndlessBreakLeadActive()) {
            int leadTicks = controller.getEndlessBreakLeadTicks();
            int leadStage = (leadTicks > 120) ? 3 : (leadTicks > 60 ? 2 : 1);
            if (leadStage != lastBreakLeadStage) {
                lastBreakLeadStage = leadStage;
                breakLeadBeatAge = 0f;
                triggerCountdownBeat(leadStage, false);
            } else {
                breakLeadBeatAge += dtStage;
            }
        } else {
            lastBreakLeadStage = 0;
            breakLeadBeatAge = 0f;
        }

        if (controller.isEndlessBreakEndLeadActive()) {
            int endTicks = controller.getEndlessBreakTicks();
            int endStage = (endTicks > 120) ? 3 : (endTicks > 60 ? 2 : 1);
            if (endStage != lastBreakEndStage) {
                lastBreakEndStage = endStage;
                breakEndBeatAge = 0f;
                triggerCountdownBeat(endStage, false);
            } else {
                breakEndBeatAge += dtStage;
            }
        } else {
            lastBreakEndStage = 0;
            breakEndBeatAge = 0f;
        }

        // Time-Stop (Chrono-Can) shader shockwave & Power-Up SFX triggers
        if (controller.consumeTimeStopTriggered()) {
            timeStopWaveRadius = 10f;
            timeStopWaveAlpha = 1.0f;
            timeStopBlend = 1.0f;
            countdownShake = Math.max(countdownShake, 12f);
            countdownFlashAlpha = Math.max(countdownFlashAlpha, 0.36f);
            playSfx(assets.sfxTimeStop, 1.0f, 1.0f);
            syncBackgroundMusic();
        }
        if (controller.consumeCryoActivated()) {
            playSfx(assets.sfxIceFreeze, 1.0f, 0.95f);
            spawnIncineratorFreezeBurst();
        }
        if (controller.consumeCryoEnded()) {
            playSfx(assets.sfxDoorSlam, 1.28f, 0.68f);
            playSfx(assets.sfxIncineratorBurn, 1.06f, 0.95f);
            countdownShake = Math.max(countdownShake, 6.5f);
            spawnIncineratorUnfreezeBurst();
        }
        if (controller.consumePowerUpActivatedSfx()) {
            playSfx(assets.sfxPowerUp, 1.06f, 0.90f);
        }
        boolean timeStopActive = isTimeStopEffectActive();
        if (timeStopWaveAlpha > 0f) {
            timeStopWaveRadius += dtStage * 1280f;
            if (!timeStopActive || timeStopWaveRadius > 1080f) {
                timeStopWaveAlpha = Math.max(0f, timeStopWaveAlpha - dtStage * 4.5f);
            }
        }
        if (timeStopActive && timeStopWaveAlpha <= 0.01f && timeStopWaveRadius < 1200f) {
            timeStopWaveRadius = 1200f;
        }
        float targetTimeBlend = timeStopActive ? 1f : 0f;
        timeStopBlend += (targetTimeBlend - timeStopBlend) * Math.min(1f, dtStage * 6.5f);
        if (timeStopBlend < 0.005f && targetTimeBlend == 0f) timeStopBlend = 0f;

        // Trigger Andrew's Breakroom Toss whenever streak/break/loadout power-ups are queued (batched into one throw!)
        if (!isGameplayPausedByTransition() && !isWaitingForInitialTutorialItem()
                && goBannerTimer <= 0.10f && !controller.isGameOver() && !controller.isGameWon()) {
            if (andrewFloorState == AndrewFloorState.TOSS_IN && !andrewPendingTossTypes.isEmpty()) {
                List<PowerUpType> extra = controller.pollAllPendingPowerUpTosses();
                if (!extra.isEmpty()) {
                    andrewPendingTossTypes.addAll(extra);
                }
            } else if (andrewPendingTossTypes.isEmpty()
                    && (andrewFloorState == AndrewFloorState.HIDDEN || andrewFloorState == AndrewFloorState.PRESENT)) {
                List<PowerUpType> queuedBatch = controller.pollAllPendingPowerUpTosses();
                if (!queuedBatch.isEmpty()) {
                    triggerAndrewPowerUpToss(queuedBatch);
                }
            }
        }

        if (controller.consumeEndlessBreakJustStarted()) {
            triggerBreakTimeBanner();
            syncBackgroundMusic();
        }

        if (controller.isEndlessNextWaveReady() && !doorTransitionActive) {
            controller.clearEndlessNextWaveReady();
            if (!andrewPendingTossTypes.isEmpty()) {
                for (PowerUpType pt : andrewPendingTossTypes) {
                    controller.preservePowerUpForNextWave(pt);
                }
                andrewPendingTossTypes.clear();
            }
            for (PowerUpType pt : controller.pollAllPendingPowerUpTosses()) {
                controller.preservePowerUpForNextWave(pt);
            }
            startBlastDoorTransition(() -> {
                controller.advanceToNextEndlessWave();
                syncBackgroundMusic();
            });
        }

        // Lock player facing onto Andrew during entrances & tutorials (disables mouse/stick aim drift)
        if (activeTutorialStep != null || forkliftWakePauseTimer > 0f || waitInitialTut) {
            if (andrewFloorState != AndrewFloorState.HIDDEN) {
                facePlayersTowardAndrew();
            }
        } else {
            // Aim P1 (Right Analog Stick overrides mouse; mouse auto-disables in Co-Op or on controller takeover)
            if (controls.hasPadAim(0)) {
                p1.aimAt(p1.getX() + controls.getPadAimX(0) * 100.0, p1.getY() + controls.getPadAimY(0) * 100.0);
            } else if (effMouseAim && mouseX >= 0 && mouseY >= 0) {
                p1.aimAt(mouseX, mouseY);
            }

            // Aim P2 (Right Analog Stick or automatic movement-direction aiming)
            if (controller.isCoopMode() && controls.hasPadAim(1)) {
                Player p2 = controller.getPlayer2();
                p2.aimAt(p2.getX() + controls.getPadAimX(1) * 100.0, p2.getY() + controls.getPadAimY(1) * 100.0);
            }
        }

        if (controller.isShiftVictoryPending() && !victoryCelebrationActive) {
            startVictoryCelebration();
        }

        if (controller.isGameOver() && !gameOverSoundPlayed) {
            gameOverSoundPlayed = true;
            debriefLogScroll = 0f;
            debriefLogScrollTarget = 0f;
            debriefLogDragging = false;
            if (controller.isEndlessMode() && controller.getLastEarnedShiftCredits() > 0) {
                startCreditAwardAnimation(controller.getLastEarnedShiftCredits(),
                        (float) controller.getPlayer().getX(), (float) controller.getPlayer().getY(), false);
            }
            if (controls.isControllerControlling(0) || controls.isControllerControlling(1)) {
                uiNavActive = true;
                uiNavTarget = btnDebriefRetry;
            }
            playSfx(assets.sfxGameOverTrack, 1.0f);
        } else if (!controller.isGameOver()) {
            gameOverSoundPlayed = false;
        }

        if (!controller.getLastFeedback().equals(lastSeenFeedback)) {
            lastSeenFeedback = controller.getLastFeedback();
            toastTimer = 190;
        } else if (toastTimer > 0) {
            toastTimer--;
        }
    }

    // Dynamic Scrolling NSMB World Map (2,850px wide with Biomes, Scenic Landmarks, & Confirmation Modal!)
    private void renderWorldMapScreen() {
        boolean zoomTransformApplied = false;
        float zoomFade = 0f;
        if (mapZoomActive) {
            float zt = Math.max(0f, Math.min(1f, mapZoomProgress));
            float zoomEase = zt * zt * (3f - 2f * zt);
            float zoomScale = 1.0f + 2.35f * zoomEase;
            float gdxFy = V_HEIGHT - mapZoomFocusY;
            float halfVisW = (V_WIDTH / 2f) / zoomScale;
            float halfVisH = (V_HEIGHT / 2f) / zoomScale;
            float curCenterX = Math.max(halfVisW, Math.min(V_WIDTH - halfVisW,
                    (V_WIDTH / 2f) + (mapZoomFocusX - V_WIDTH / 2f) * zoomEase));
            float curCenterY = Math.max(halfVisH, Math.min(V_HEIGHT - halfVisH,
                    (V_HEIGHT / 2f) + (gdxFy - V_HEIGHT / 2f) * zoomEase));
            uiTransform.idt()
                    .translate(V_WIDTH / 2f, V_HEIGHT / 2f, 0f)
                    .scale(zoomScale, zoomScale, 1f)
                    .translate(-curCenterX, -curCenterY, 0f);
            batch.setTransformMatrix(uiTransform);
            zoomTransformApplied = true;
            float rawFade = Math.max(0f, Math.min(1f, (zt - 0.42f) / 0.58f));
            zoomFade = rawFade * rawFade * (3f - 2f * rawFade);
        }

        // 1. Replaceable Sonic 3-Style Sky Backdrop + Drifting High-Altitude Clouds + Horizon Cumulus
        float horizonY = 148f;
        Texture skyTex = assets.mapSkyBackdropTexture;
        float skyTileW = Math.max(32f, horizonY * (skyTex.getWidth() / (float) Math.max(1, skyTex.getHeight())));
        float skyU0 = (mapCameraX * 0.06f) / skyTileW;
        float skyU1 = skyU0 + (V_WIDTH / skyTileW);
        batch.setColor(Color.WHITE);
        batch.draw(skyTex, 0f, V_HEIGHT - horizonY, V_WIDTH, horizonY, skyU0, 1f, skyU1, 0f);

        // Mid-high flat-bottomed drifting clouds (0.14x parallax + gentle breeze)
        Texture highCloudTex = assets.mapHighCloudsTexture;
        float hcH = 82f;
        float hcTileW = Math.max(64f, hcH * (highCloudTex.getWidth() / (float) Math.max(1, highCloudTex.getHeight())));
        float hcU0 = (mapCameraX * 0.14f + menuAnimTick * 0.22f) / hcTileW;
        float hcU1 = hcU0 + (V_WIDTH / hcTileW);
        batch.draw(highCloudTex, 0f, V_HEIGHT - (16f + hcH), V_WIDTH, hcH, hcU0, 1f, hcU1, 0f);

        // Distant towering cumulus clouds rising behind the horizon (0.24x parallax)
        Texture bgCloudTex = assets.mapHorizonCloudTexture;
        for (int c = 0; c < 11; c++) {
            float cx = (c * 215f + 20f) - mapCameraX * 0.24f;
            float cw = (c % 2 == 0) ? 176f : 140f;
            float ch = (c % 2 == 0) ? 96f : 76f;
            if (cx + cw < -20f || cx > V_WIDTH + 20f) continue;
            drawSpriteTopDown(bgCloudTex, cx, horizonY - ch + 8f, cw, ch, Color.WHITE, (c % 3 == 0));
        }

        // Sonic 3-style 4-frame animated perspective ocean (world-locked horizontally, zero drift under islands!)
        Texture oceanTex = assets.mapOceanTexture;
        int oceanFrames = 4;
        int oceanFrame = ((int) (menuAnimTick * 0.65f)) % oceanFrames;
        float oceanH = V_HEIGHT - horizonY;
        float framePxH = Math.max(1f, oceanTex.getHeight() / (float) oceanFrames);
        float tileWorldW = Math.max(32f, oceanH * (oceanTex.getWidth() / framePxH));
        float u0 = mapCameraX / tileWorldW;
        float u1 = u0 + (V_WIDTH / tileWorldW);
        float frameFrac = 1f / oceanFrames;
        float eps = 0.0005f;
        float vTop = oceanFrame * frameFrac + eps;
        float vBot = (oceanFrame + 1) * frameFrac - eps;
        batch.setColor(Color.WHITE);
        batch.draw(oceanTex, 0f, 0f, V_WIDTH, oceanH, u0, vBot, u1, vTop);

        // 2. Five Sculpted Organic Islands + Towering Landmarks + Ground-Verified Biome Props
        float[] propRelX = { 96f, 152f, 214f, 286f, 352f, 404f, 132f, 248f, 344f };
        float[] propRelY = { 256f, 282f, 266f, 276f, 258f, 294f, 336f, 342f, 334f };
        for (int b = 0; b < 5; b++) {
            float islandWorldX = 70f + b * 550f;
            float bx = islandWorldX - mapCameraX;
            if (bx + 540f < -40f || bx > V_WIDTH + 40f) continue;

            // Organic island silhouette
            drawSpriteTopDown(assets.mapIslands[b], bx, 162f, 500f, 260f, Color.WHITE, false);

            // Wooden boat dock extending off the leftmost shore of Island 1 (for arrival lore/cutscene!)
            if (b == 0) {
                float dockX = bx - 44f;
                float dockY = 270f;
                drawSpriteTopDown(assets.mapBoatDockTexture, dockX, dockY, 108f, 56f, Color.WHITE, false);
                float lap = (float) Math.sin(menuAnimTick * 0.55f) * 3f;
                drawBox(dockX + 10f + lap, dockY + 47f, 18f, 2f, new Color(0.80f, 0.96f, 1f, 0.72f), Color.CLEAR);
                drawBox(dockX + 46f - lap, dockY + 49f, 16f, 2f, new Color(0.35f, 0.80f, 1f, 0.65f), Color.CLEAR);
            }

            // Animated rising smoke sprite puffs behind/above Island 2's 3 industrial smokestacks
            if (b == 1 && assets.mapSmokeFrames != null && assets.mapSmokeFrames.length > 0) {
                float[] stackX = { bx + 168f, bx + 328f, bx + 352f };
                float[] stackY = { 124f, 100f, 124f };
                for (int s = 0; s < stackX.length; s++) {
                    for (int k = 0; k < 4; k++) {
                        float phase = (menuAnimTick * 0.042f + s * 0.29f + k * 0.25f) % 1.0f;
                        float sx = stackX[s] + phase * 24f + (float) Math.sin(phase * 6.28f + s) * 3.5f;
                        float sy = stackY[s] - 4f - phase * 46f;
                        float sz = 14f + phase * 18f;
                        float alpha = Math.min(1f, phase * 5.5f) * (1f - phase);
                        int fIdx = Math.min(assets.mapSmokeFrames.length - 1, (int) (phase * assets.mapSmokeFrames.length));
                        batch.setColor(1f, 1f, 1f, alpha * 0.92f);
                        batch.draw(assets.mapSmokeFrames[fIdx], sx - sz / 2f, V_HEIGHT - (sy + sz / 2f), sz, sz);
                    }
                }
                batch.setColor(Color.WHITE);
            }

            // Iconic towering biome landmark
            drawSpriteTopDown(assets.mapLandmarks[b], bx + 110f, 64f, 280f, 200f, Color.WHITE, false);

            // Ground-verified biome props (strictly inside dry land, never floating in water or on roads)
            Texture propTex = assets.mapBiomeProps[b];
            for (int p = 0; p < propRelX.length; p++) {
                float rx = propRelX[p];
                float py = propRelY[p];
                if (!isPointOnIslandLand(b, rx, py + 12f)) continue;

                float worldPx = islandWorldX + rx;
                if (isNearMapRoad(b, worldPx, py, 24f)) continue;

                boolean overlapsNode = false;
                for (int n = b * 4; n < b * 4 + 4; n++) {
                    if (Math.hypot(mapNodeX[n] - worldPx, mapNodeY[n] - py) < 46f) {
                        overlapsNode = true;
                        break;
                    }
                }
                if (!overlapsNode) {
                    float px = bx + rx;
                    float pSize = (p % 2 == 0) ? 32f : 26f;
                    drawSpriteTopDown(propTex, px - pSize / 2f, py - pSize / 2f, pSize, pSize, Color.WHITE, (p % 3 == 0));
                }
            }
        }

        // 3. Smooth Connected Catmull-Rom Curved Road (with Sea-Channel Bridge Pilings!)
        int maxUnl = controller.getMaxUnlockedLevel();
        Texture brush = assets.mapPathBrushTexture;
        int stepsPerSeg = 34;

        // Bridge pilings where the curved highway crosses open ocean between islands (3->4, 7->8, 11->12, 15->16)
        for (int i = 3; i < 19; i += 4) {
            float x1 = mapNodeX[i] - mapCameraX, x2 = mapNodeX[i + 1] - mapCameraX;
            if (Math.max(x1, x2) < -40f || Math.min(x1, x2) > V_WIDTH + 40f) continue;
            for (int s = 8; s <= 26; s += 6) {
                float t = s / (float) stepsPerSeg;
                float rx = evalMapPathX(i, t) - mapCameraX;
                float ry = evalMapPathY(i, t);
                drawBox(rx - 3f, ry + 5f, 6f, 16f, new Color(0.36f, 0.25f, 0.16f, 1f), Color.BLACK);
            }
        }

        // Pass 3A: Continuous dark outer curb along the full spline
        for (int i = 0; i < 19; i++) {
            float x1 = mapNodeX[i] - mapCameraX, x2 = mapNodeX[i + 1] - mapCameraX;
            if (Math.max(x1, x2) < -60f || Math.min(x1, x2) > V_WIDTH + 60f) continue;
            for (int s = 0; s <= stepsPerSeg; s++) {
                float t = s / (float) stepsPerSeg;
                float rx = evalMapPathX(i, t) - mapCameraX;
                float ry = evalMapPathY(i, t);
                drawSpriteTopDown(brush, rx - 8f, ry - 8f, 16f, 16f, new Color(0.10f, 0.13f, 0.17f, 1f), false);
            }
        }

        // Pass 3B: Smooth merged inner road surface (golden paved unlocked / slate locked)
        Color roadUnlockedCol = new Color(0.95f, 0.78f, 0.28f, 1f);
        Color roadLockedCol   = new Color(0.30f, 0.36f, 0.42f, 1f);
        for (int i = 0; i < 19; i++) {
            float x1 = mapNodeX[i] - mapCameraX, x2 = mapNodeX[i + 1] - mapCameraX;
            if (Math.max(x1, x2) < -60f || Math.min(x1, x2) > V_WIDTH + 60f) continue;
            boolean unlockedRoad = (i < maxUnl) && !(mapUnlockAnimTo == i + 1);
            for (int s = 0; s <= stepsPerSeg; s++) {
                float t = s / (float) stepsPerSeg;
                float rx = evalMapPathX(i, t) - mapCameraX;
                float ry = evalMapPathY(i, t);
                boolean segUnlocked = (mapUnlockAnimTo == i + 1) ? (t <= mapUnlockAnimProgress) : unlockedRoad;
                drawSpriteTopDown(brush, rx - 5.5f, ry - 5.5f, 11f, 11f, segUnlocked ? roadUnlockedCol : roadLockedCol, false);
            }
        }

        // Pass 3C: Crisp center dashes following the curve
        Color dashUnlockedCol = new Color(1.0f, 0.96f, 0.76f, 0.92f);
        Color dashLockedCol   = new Color(0.48f, 0.54f, 0.60f, 0.70f);
        for (int i = 0; i < 19; i++) {
            float x1 = mapNodeX[i] - mapCameraX, x2 = mapNodeX[i + 1] - mapCameraX;
            if (Math.max(x1, x2) < -60f || Math.min(x1, x2) > V_WIDTH + 60f) continue;
            boolean unlockedRoad = (i < maxUnl) && !(mapUnlockAnimTo == i + 1);
            for (int s = 2; s < stepsPerSeg; s += 5) {
                float t = s / (float) stepsPerSeg;
                float rx = evalMapPathX(i, t) - mapCameraX;
                float ry = evalMapPathY(i, t);
                boolean segUnlocked = (mapUnlockAnimTo == i + 1) ? (t <= mapUnlockAnimProgress) : unlockedRoad;
                drawSpriteTopDown(brush, rx - 2f, ry - 2f, 4f, 4f, segUnlocked ? dashUnlockedCol : dashLockedCol, false);
            }
        }

        // 4. Per-Biome Facility Building Sprites (1 to 20)
        List<FacilityLevel> lvls = controller.getLevels();
        for (int i = 0; i < 20; i++) {
            float nx = mapNodeX[i] - mapCameraX;
            float ny = mapNodeY[i];
            if (nx < -60f || nx > V_WIDTH + 60f) continue;

            boolean unlocked = (i <= maxUnl) && !(mapUnlockAnimTo == i && mapUnlockAnimProgress < 1f);
            boolean selected = (i == selectedMapNode) && !mapIntroTourActive;
            int biomeIdx = Math.min(4, i / 4);

            float size = selected ? 54f : 48f;
            Color tint = unlocked ? Color.WHITE : new Color(0.42f, 0.45f, 0.50f, 0.92f);
            drawSpriteTopDown(assets.mapBiomeFacilities[biomeIdx], nx - size / 2f, ny - size / 2f - 4f, size, size, tint, false);

            if (selected) {
                drawSelectionCorners(nx - size / 2f - 2f, ny - size / 2f - 6f, size + 4f, size + 4f, Color.YELLOW);
            }

            boolean cleared = (i < maxUnl) || (i == 19 && controller.isCampaignCompleted());
            Color badgeBg = !unlocked
                    ? new Color(0.24f, 0.27f, 0.32f, 0.96f)
                    : (cleared ? new Color(0.16f, 0.72f, 0.40f, 0.96f) : new Color(0.18f, 0.60f, 0.92f, 0.96f));
            drawBox(nx - size / 2f - 2f, ny + size / 2f - 18f, 20f, 15f, badgeBg, selected ? Color.YELLOW : Color.WHITE);
            drawCenteredText(assets.fontSmall, String.valueOf(i + 1), nx - size / 2f + 8f, ny + size / 2f - 10.5f, Color.WHITE);

            if (selected) {
                String shortName = lvls.get(i).getTitle();
                glyphLayout.setText(assets.fontSmall, shortName);
                float tagW = glyphLayout.width + 12f;
                drawBox(nx - tagW / 2f, ny + 26f, tagW, 16f, new Color(0.06f, 0.10f, 0.14f, 0.88f), selected ? Color.YELLOW : Color.GRAY);
                drawCenteredText(assets.fontSmall, shortName, nx, ny + 34f, selected ? Color.YELLOW : Color.WHITE);
            }
        }

        // 5. Puffy Yoshi's Island-Style Floating Clouds Drifting in Front of Mountain Peaks & Skylines (Depth!)
        Texture fgCloudTex = assets.mapFloatCloudTexture;
        for (int b = 0; b < 5; b++) {
            float bx = 70f + b * 550f - mapCameraX;
            float drift1 = (float) Math.sin(menuAnimTick * 0.08f + b * 1.4f) * 18f;
            float drift2 = (float) Math.cos(menuAnimTick * 0.06f + b * 2.1f) * 14f;
            float c1x = bx + 135f + drift1;
            float c2x = bx + 285f + drift2;
            if (c1x + 70f >= -20f && c1x <= V_WIDTH + 20f) {
                drawSpriteTopDown(fgCloudTex, c1x, 108f + (b % 2) * 16f, 64f, 36f, Color.WHITE, false);
            }
            if (c2x + 70f >= -20f && c2x <= V_WIDTH + 20f) {
                drawSpriteTopDown(fgCloudTex, c2x, 82f + ((b + 1) % 2) * 18f, 54f, 30f, Color.WHITE, true);
            }
        }

        // 6. Draw Player Avatar(s) Idle on Node or Walking Along the Curved Road (Side-Facing)
        if (controller.isCoopMode()) {
            drawPlayerAvatar(controller.getPlayer2(), mapP2X - mapCameraX, mapP2Y - 22f, 0.88f,
                    mapP2WalkCycle, mapP2Facing, 0f);
            drawPlayerAvatar(controller.getPlayer(), mapP1RenderX - mapCameraX, mapP1RenderY - 22f, 0.88f,
                    mapWalkAnimCycle, mapAvatarFacing, 0f);
        } else {
            drawPlayerAvatar(controller.getPlayer(), mapP1RenderX - mapCameraX, mapP1RenderY - 22f, 0.95f,
                    mapWalkAnimCycle, mapAvatarFacing, 0f);
        }

        if (zoomTransformApplied) {
            batch.setTransformMatrix(uiIdentity);
        }

        if (mapZoomActive) {
            if (zoomFade > 0.005f) {
                drawBox(0f, 0f, V_WIDTH, V_HEIGHT, new Color(0.05f, 0.08f, 0.12f, zoomFade), Color.CLEAR);
            }
            return;
        }

        // 7. Top Bar HUD (mute background hovers while Deploy modal is open)
        boolean prevMapSuppress = suppressHover;
        if (mapDeployPromptOpen) suppressHover = true;
        drawArcadeButton(btnMapBack, "< BACK", new Color(0.24f, 0.35f, 0.48f, 1f));
        drawArcadePanel(155, 12, 530, 42, new Color(0.10f, 0.16f, 0.24f, 0.95f), Color.GOLD);
        String modeTag = controller.isCoopMode() ? "[CO-OP] " : "[SOLO] ";
        String masterTag = controller.isCampaignCompleted() ? " [MASTER]" : "";
        String mapHdr = mapIntroTourActive
                ? "Welcome to Scrapyard Shift!"
                : modeTag + "WORLD MAP" + masterTag + "  ---  Unlocked: " + (controller.getMaxUnlockedLevel() + 1) + "/20";
        drawCenteredText(assets.fontSmall, mapHdr, 420, 33, Color.GOLD);
        int mapCreditsShown = creditAwardActive ? creditAwardDisplayed : controller.getPlayer().getCredits();
        float mapBadgePop = Math.min(1f, creditAwardBadgePop / 0.15f);
        drawCurrencyBadge(700, 14, mapCreditsShown, mapBadgePop);

        if (mapEndlessBtnAnim > 0.01f && !mapDeployPromptOpen) {
            boolean endlessReady = controller.isCampaignCompleted()
                    && !isMapAvatarWalking()
                    && !mapIntroTourActive
                    && mapUnlockAnimTo == -1;
            float p = mapEndlessBtnAnim;
            float scale;
            if (endlessReady) {
                float c1 = 1.95f;
                float c3 = c1 + 1f;
                scale = (p >= 0.999f)
                        ? 1f
                        : Math.max(0f, 1f + c3 * (float) Math.pow(p - 1f, 3) + c1 * (float) Math.pow(p - 1f, 2));
            } else {
                scale = p * p;
            }
            if (scale > 0.02f) {
                float cx = btnMapEndless.x + btnMapEndless.width * 0.5f;
                float gdxCy = V_HEIGHT - (btnMapEndless.y + btnMapEndless.height * 0.5f);
                float slideY = (1f - Math.min(1f, p)) * -10f;
                mapSpeedUpMatrix.idt()
                        .translate(cx, gdxCy + slideY, 0f)
                        .scale(scale, scale, 1f)
                        .translate(-cx, -gdxCy, 0f);
                batch.setTransformMatrix(mapSpeedUpMatrix);
                drawArcadeButton(btnMapEndless, "ENDLESS MODE", new Color(0.86f, 0.54f, 0.10f, 1f));
                batch.setTransformMatrix(uiIdentity);
                if (!endlessReady || p < 0.35f) {
                    activeUiButtons.remove(btnMapEndless);
                }
            }
        }

        // Bubbly pop-up + breathing Top-Right Speed-Up button while walking between facilities
        if (mapSpeedUpAnim > 0.01f && !mapDeployPromptOpen) {
            boolean walkingNow = isMapAvatarWalking() && mapSpeedUpEligible;
            float finalScale;
            if (walkingNow) {
                float p = mapSpeedUpAnim;
                float c1 = 2.15f;
                float c3 = c1 + 1f;
                float popScale = (p >= 0.999f)
                        ? 1f
                        : Math.max(0f, 1f + c3 * (float) Math.pow(p - 1f, 3) + c1 * (float) Math.pow(p - 1f, 2));
                float breath = 1.0f + (mapSpeedUpActive ? 0.045f : 0.075f)
                        * (float) Math.sin(menuAnimTick * (mapSpeedUpActive ? 1.45f : 0.92f));
                finalScale = popScale * breath;
                if (p > 0.25f) {
                    activeUiButtons.add(btnMapSpeedUp);
                }
            } else {
                finalScale = mapSpeedUpAnim * mapSpeedUpAnim;
            }

            if (finalScale > 0.02f) {
                boolean spHov = walkingNow && isHovered(btnMapSpeedUp);
                float cx = btnMapSpeedUp.x + btnMapSpeedUp.width / 2f;
                float gdxCy = V_HEIGHT - (btnMapSpeedUp.y + btnMapSpeedUp.height / 2f);
                mapSpeedUpMatrix.idt()
                        .translate(cx, gdxCy, 0f)
                        .scale(finalScale, finalScale, 1f)
                        .translate(-cx, -gdxCy, 0f);
                batch.setTransformMatrix(mapSpeedUpMatrix);

                Color tint = mapSpeedUpActive
                        ? new Color(0.55f, 1.0f, 0.70f, 1f)
                        : (spHov ? Color.WHITE : new Color(0.95f, 0.95f, 0.95f, 1f));
                drawSpriteTopDown(assets.btnSpeedUpTexture, btnMapSpeedUp.x, btnMapSpeedUp.y,
                        btnMapSpeedUp.width, btnMapSpeedUp.height, tint, false);
                if (spHov || mapSpeedUpActive) {
                    drawButtonGlint(btnMapSpeedUp.x + 2f, btnMapSpeedUp.y + 2f,
                            btnMapSpeedUp.width - 4f, btnMapSpeedUp.height - 4f);
                }
                if (spHov) {
                    batch.setColor(getShinyGoldBorder());
                    assets.uiPanelBorderPatch.draw(batch, btnMapSpeedUp.x - 1f,
                            V_HEIGHT - btnMapSpeedUp.y - btnMapSpeedUp.height - 1f,
                            btnMapSpeedUp.width + 2f, btnMapSpeedUp.height + 2f);
                    batch.setColor(Color.WHITE);
                }
                drawCenteredText(assets.fontSmall, mapSpeedUpActive ? " " : "FASTFOWARD",
                        btnMapSpeedUp.x + 93f, btnMapSpeedUp.y + btnMapSpeedUp.height / 2f,
                        mapSpeedUpActive ? Color.GREEN : Color.GOLD);
                batch.setTransformMatrix(uiIdentity);
            }
        }

        // 8. Bottom Bar HUD (Includes Deploy, Shop, Customize, & Saves!)
        FacilityLevel selLvl = lvls.get(selectedMapNode);
        drawArcadePanel(20, 432, 860, 74, new Color(0.09f, 0.14f, 0.22f, 0.96f), Color.CYAN);

        assets.fontMedium.setColor(Color.YELLOW);
        assets.fontMedium.draw(batch, "FACILITY " + (selectedMapNode + 1) + ": " + selLvl.getTitle().toUpperCase(), 38, V_HEIGHT - 448);

        assets.fontSmall.setColor(Color.WHITE);
        String quotaInfo = "Quota: Haul " + selLvl.getTrashQuota() + " Scrap";
        assets.fontSmall.draw(batch, quotaInfo, 38, V_HEIGHT - 478);

        drawArcadeButton(btnMapDeploy,    "DEPLOY",    new Color(0.14f, 0.82f, 0.50f, 1f));
        drawArcadeButton(btnMapShop,      "SHOP",      new Color(0.24f, 0.36f, 0.50f, 1f));
        drawArcadeButton(btnMapCustomize, "CUSTOMIZE", new Color(0.24f, 0.36f, 0.50f, 1f));
        drawArcadeButton(btnMapSaves,     "SAVES",     new Color(0.24f, 0.36f, 0.50f, 1f));

        // 9. Facility Deployment Confirmation Modal ("Start working in this facility?")
        suppressHover = prevMapSuppress;
        if (mapDeployPromptOpen) {
            activeUiButtons.clear();
            beginUiPopTransform(subModalAnimProgress);
            drawGbaDim(0.72f);
            drawArcadePanel(210, 150, 480, 205, new Color(0.09f, 0.14f, 0.20f, 0.98f), Color.GOLD);
            drawCenteredText(assets.fontLarge, "DEPLOY TO FACILITY " + (selectedMapNode + 1) + "?", 450, 192, Color.GOLD);
            drawCenteredText(assets.fontMedium, selLvl.getTitle(), 450, 228, Color.CYAN);
            drawCenteredText(assets.fontSmall, "Forklift Quota: " + selLvl.getTrashQuota() + " Items   |   Time Limit: 5:00", 450, 260, Color.WHITE);

            drawArcadeButton(new Rectangle(250, 290, 190, 44), "YES, START", new Color(0.18f, 0.80f, 0.42f, 1f));
            drawArcadeButton(new Rectangle(460, 290, 190, 44), "STAY ON MAP",  new Color(0.75f, 0.22f, 0.18f, 1f));
            endUiPopTransform();
        }
    }

    private void renderFacilityPreviewScreen() {
        FacilityLevel selLvl = controller.getLevels().get(Math.max(0, Math.min(19, selectedMapNode)));

        // Dark industrial backdrop + main framed facility briefing viewport
        drawBox(0f, 0f, V_WIDTH, V_HEIGHT, new Color(0.05f, 0.08f, 0.12f, 1f), Color.CLEAR);
        drawArcadePanel(28f, 18f, 844f, 484f, new Color(0.08f, 0.11f, 0.16f, 0.98f), new Color(0.98f, 0.62f, 0.12f, 1f));

        // Main Menu Warehouse Interior Backdrop
        float vpX = 34f, vpY = 56f, vpW = 832f, vpH = 358f;
        drawSpriteTopDown(assets.menuStageBgTexture, vpX, vpY, vpW, vpH, Color.WHITE, false);

        // Volumetric spotlight cones aligned to the 3 warehouse ceiling lamps
        float lampGlow = 0.09f + 0.055f * (float) Math.sin(menuAnimTick * 0.45f);
        float[] lampRelX = { 0.223f, 0.500f, 0.779f };
        float coneTopY = vpY + vpH * 0.152f;
        float coneBotY = vpY + vpH * 0.906f;
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (float rx : lampRelX) {
            float lx = vpX + vpW * rx;
            drawLightCone(lx, coneTopY, coneBotY, 26f, 84f, lampGlow, 0f);
            drawLightCone(lx, coneTopY, coneBotY - 18f, 15f, 46f, lampGlow * 0.55f, 0f);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Top Orange Header Bar
        drawHudPanel(28f, 18f, 844f, 38f, new Color(0.92f, 0.48f, 0.12f, 1f), Color.WHITE);
        String hdr = "FACILITY " + (selectedMapNode + 1) + "  |  " + selLvl.getTitle().toUpperCase();
        drawCenteredText(assets.fontMedium, hdr, 450f, 37f, Color.WHITE);

        // Top-Left Mode Badge & Top-Right Balance Badge inside the interior
        boolean coop = controller.isCoopMode();
        boolean hasBot = controller.getCleanerBot().getLevel() > 0;
        drawHudPanel(48f, 68f, 128f, 28f, new Color(0.09f, 0.14f, 0.21f, 0.94f), coop ? Color.ORANGE : Color.CYAN);
        drawCenteredText(assets.fontSmall, coop ? "2P CO-OP" : "SOLO SHIFT", 112f, 82f, coop ? Color.ORANGE : Color.CYAN);

        String balTxt = "BALANCE: $" + formatMoney(controller.getPlayer().getCredits());
        glyphLayout.setText(assets.fontSmall, balTxt);
        float balW = Math.max(142f, glyphLayout.width + 32f);
        drawCurrencyBadge(852f - balW, 68f, controller.getPlayer().getCredits());

        // Live Operator(s) & CleanerBot (if unlocked) standing inside the facility under the spotlights
        float patrolOffset = (float) (Math.sin(menuAnimTick * 0.25f) * 20f);
        if (coop && hasBot) {
            drawPlayerAvatar(controller.getPlayer(),  295f + patrolOffset, 304f, 2.15f, menuAnimTick, Direction.DOWN, 0f);
            drawPlayerAvatar(controller.getPlayer2(), 450f - patrolOffset * 0.6f, 304f, 2.15f, menuAnimTick + 1.5f, Direction.DOWN, 0f);
            drawCleanerBot(620f - patrolOffset, 314f, 1.90f, menuAnimTick * 1.2f, 0f);
        } else if (coop) {
            drawPlayerAvatar(controller.getPlayer(),  365f + patrolOffset, 304f, 2.25f, menuAnimTick, Direction.DOWN, 0f);
            drawPlayerAvatar(controller.getPlayer2(), 535f - patrolOffset, 304f, 2.25f, menuAnimTick + 1.5f, Direction.DOWN, 0f);
        } else if (hasBot) {
            drawPlayerAvatar(controller.getPlayer(),  355f + patrolOffset, 304f, 2.25f, menuAnimTick, Direction.DOWN, 0f);
            drawCleanerBot(555f - patrolOffset, 314f, 1.95f, menuAnimTick * 1.2f, 0f);
        } else {
            drawPlayerAvatar(controller.getPlayer(),  450f + patrolOffset, 304f, 2.35f, menuAnimTick, Direction.DOWN, 0f);
        }

        // Bottom Mission Briefing Dock & Action Buttons
        drawHudPanel(34f, 420f, 832f, 74f, new Color(0.08f, 0.13f, 0.20f, 0.97f), Color.CYAN);
        drawCenteredText(assets.fontMedium, "SHIFT BRIEFING  --  FACILITY " + (selectedMapNode + 1) + "/20", 394f, 444f, Color.GOLD);
        String briefStats = "Quota: " + selLvl.getTrashQuota() + " Scrap   |   Time Limit: 5:00   |   Belt Speed: "
                + String.format(java.util.Locale.US, "%.1fx", selLvl.getBeltSpeed());
        drawCenteredText(assets.fontSmall, briefStats, 394f, 469f, Color.WHITE);

        drawArcadeButton(btnPreviewBack,   "< BACK TO MAP",  new Color(0.24f, 0.36f, 0.50f, 1f));
        drawArcadeButton(btnPreviewShop,   "SHOP",           new Color(0.82f, 0.50f, 0.12f, 1f));
        drawArcadeButton(btnPreviewDeploy, "START SHIFT >>", new Color(0.14f, 0.82f, 0.50f, 1f));
    }

    private void renderVictoryCelebrationOverlay() {
        for (ConfettiPiece cp : confetti) {
            drawBox(cp.x, cp.y, 8, 5, cp.color, Color.BLACK);
        }

        String subMsg = controller.getCurrentLevel().getTitle() + " Cleared! Earned +$" + formatMoney(controller.getLastEarnedShiftCredits()) + " Credits!";
        glyphLayout.setText(assets.fontMedium, subMsg);
        float bannerW = Math.max(540f, glyphLayout.width + 48f);
        drawArcadePanel(450f - bannerW / 2f, 110, bannerW, 95, new Color(0.10f, 0.16f, 0.22f, 0.96f), Color.GOLD);
        drawCenteredText(assets.fontLarge, controller.getCurrentLevel().getTitle().toUpperCase() + " COMPLETE!", 450, 145, Color.GOLD);
        drawCenteredText(assets.fontMedium, subMsg, 450, 182, Color.CYAN);

        // Draw bouncing & magnetizing 7-frame spinning coins (10 fps, matching Minecraft frametime=2)
        com.badlogic.gdx.graphics.g2d.TextureRegion[] frames = assets.coinAnimFrames;
        if (frames != null && frames.length > 0) {
            for (VictoryCoin c : victoryCoins) {
                if (!c.spawned) continue;
                int fIdx = ((int) (c.animTimer * 10f)) % frames.length;
                float size = 20f * c.scale;

                // Ground shadow (fades out once the coin magnetizes toward the HUD)
                if (!c.magnetizing) {
                    float shadowScale = Math.max(0.45f, 1f - c.z / 110f);
                    float sw = 14f * c.scale * shadowScale;
                    float sh = 5f * c.scale * shadowScale;
                    drawBox(c.x - sw / 2f, c.y + 4f, sw, sh, new Color(0f, 0f, 0f, 0.36f), Color.CLEAR);
                }

                float drawX = c.x - size / 2f;
                float drawY = (c.y - c.z) - size / 2f;
                batch.setColor(Color.WHITE);
                batch.draw(frames[fIdx], drawX, V_HEIGHT - drawY - size, size, size);
            }
            batch.setColor(Color.WHITE);
        }
    }

    private void renderShiftCompleteModal() {
        drawGbaDim(0.80f);

        // Replaceable industrial Victory chassis (src/assets/ui/victory_panel.png)
        drawSpriteTopDown(assets.victoryPanelTexture, 120f, 20f, 660f, 480f, Color.WHITE, false);

        // Animated warm golden celebration glow on the twin top lamps & trophy medallion
        float glowL = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 0.95f);
        float glowR = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 0.95f + 1.4f);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        drawSpriteTopDown(assets.mapPathBrushTexture, 188f - 34f, 44f - 34f, 68f, 68f,
                new Color(1.0f, 0.78f, 0.18f, 0.46f * glowL), false);
        drawSpriteTopDown(assets.mapPathBrushTexture, 712f - 34f, 44f - 34f, 68f, 68f,
                new Color(1.0f, 0.78f, 0.18f, 0.46f * glowR), false);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Top facility name plate + replaceable chunky emerald COMPLETE! banner
        FacilityLevel lvl = controller.getCurrentLevel();
        String facTitle = lvl.getTitle().toUpperCase();
        assets.fontMedium.getData().setScale(1.35f);
        glyphLayout.setText(assets.fontMedium, facTitle);
        if (glyphLayout.width > 376f) {
            assets.fontMedium.getData().setScale(1.35f * (376f / glyphLayout.width));
        }
        drawCenteredText(assets.fontMedium, facTitle, 450f, 77f, Color.GOLD);
        assets.fontMedium.getData().setScale(1.35f);

        drawSpriteTopDown(assets.victoryBannerTexture, 450f - 230f, 97f, 460f, 58f, Color.WHITE, false);

        // 4-Column Shift Stats Deck (Score | Transported | Payout | Total Balance)
        drawVictoryStatCell(229.5f, "FACILITY SCORE",    formatMoney(controller.getPlayer().getScore()), Color.GOLD);
        drawVictoryStatCell(376.5f, "TRASH TRANSPORTED", controller.getTransportedTrash() + "/" + lvl.getTrashQuota(), Color.WHITE);
        drawVictoryStatCell(523.5f, "FACILITY PAYOUT",   "+$" + formatMoney(controller.getLastEarnedShiftCredits()), new Color(0.28f, 0.96f, 0.48f, 1f));
        drawVictoryStatCell(670.5f, "TOTAL BALANCE",     "$" + formatMoney(controller.getPlayer().getCredits()), Color.CYAN);

        // Cyan Upgrade Notice Bar (only announces upgrades if pending purchases exist)
        UpgradeShop shop = controller.getShop();
        boolean hasShopPurchase = shop.getPurchasedBootsLevel() > shop.getBootsLevel()
                || shop.getPurchasedStationLevel() > shop.getStationLevel()
                || shop.getPurchasedHopperLevel() > shop.getHopperLevel()
                || shop.getPurchasedBotLevel() > controller.getCleanerBot().getLevel();
        boolean isFinalFacility = (controller.getCurrentLevelIndex() >= 19);
        if (isFinalFacility && controller.isCampaignCompleted()) {
            String rewardLine = controller.isJustCompletedCampaign()
                    ? "REWARDS UNLOCKED: +$25,000 BONUS, MASTER CROWN & ENDLESS MODE!"
                    : "CAMPAIGN MASTERED! Master Crown & Endless Overtime Unlocked!";
            drawCenteredText(assets.fontSmall, rewardLine, 450f, 254f, Color.GOLD);
            drawCenteredText(assets.fontSmall, "Click VIEW REWARDS to celebrate or jump into Endless Overtime:", 450f, 273f, new Color(0.78f, 0.84f, 0.90f, 1f));
        } else if (hasShopPurchase) {
            drawCenteredText(assets.fontSmall, "UPGRADES PURCHASED IN THE SHOP ARE NOW ACTIVE!", 450f, 254f, Color.CYAN);
            drawCenteredText(assets.fontSmall, "Choose your next action:", 450f, 273f, new Color(0.78f, 0.84f, 0.90f, 1f));
        } else {
            drawCenteredText(assets.fontSmall, "Choose your next action:", 450f, 264f, new Color(0.78f, 0.84f, 0.90f, 1f));
        }

        // 2x3 Action Button Grid matching the industrial navy/steel/emerald/crimson theme
        boolean hasNext = !isFinalFacility;
        Color utilBg = new Color(0.24f, 0.36f, 0.50f, 1f);
        drawArcadeButton(btnPostNext,      hasNext ? "NEXT LEVEL" : "VIEW REWARDS!", new Color(0.14f, 0.82f, 0.50f, 1f));
        drawArcadeButton(btnPostShop,      "SHOP", utilBg);
        drawArcadeButton(btnPostCustomize, "CUSTOMIZE",    utilBg);
        drawArcadeButton(btnPostSaves,     "SAVES",        utilBg);
        drawDebriefActionButton(btnPostOptions, "OPTIONS", assets.iconOptionsTexture, utilBg);
        drawDebriefActionButton(btnPostMenu,    "EXIT",    assets.iconExitTexture,    new Color(0.68f, 0.22f, 0.24f, 1f));
    }

    private void drawVictoryStatCell(float centerX, String label, String value, Color valueCol) {
        assets.fontSmall.getData().setScale(0.84f);
        drawCenteredText(assets.fontSmall, label, centerX, 185f, new Color(0.72f, 0.78f, 0.85f, 1f));
        assets.fontSmall.getData().setScale(1.0f);

        float valScale = 1.32f;
        assets.fontMedium.getData().setScale(valScale);
        glyphLayout.setText(assets.fontMedium, value);
        if (glyphLayout.width > 134f) {
            assets.fontMedium.getData().setScale(valScale * (134f / glyphLayout.width));
        }
        drawCenteredText(assets.fontMedium, value, centerX, 211f, valueCol);
        assets.fontMedium.getData().setScale(1.35f);
    }

    private void renderExitConfirmModal() {
        drawGbaDim(0.76f);
        drawArcadePanel(200, 155, 500, 195, new Color(0.10f, 0.14f, 0.19f, 0.98f), Color.SCARLET);
        drawCenteredText(assets.fontLarge, "EXIT TO DESKTOP?", 450, 198, Color.SCARLET);
        drawCenteredText(assets.fontSmall, "Are you sure you want to close Scrapyard Shift?", 450, 242, Color.WHITE);

        drawArcadeButton(new Rectangle(255, 285, 185, 44), "YES, EXIT", new Color(0.85f, 0.25f, 0.18f, 1f));
        drawArcadeButton(new Rectangle(460, 285, 185, 44), "CANCEL", new Color(0.30f, 0.36f, 0.42f, 1f));
    }

    private void renderRestartConfirmModal() {
        drawGbaDim(0.76f);
        drawArcadePanel(200, 155, 500, 195, new Color(0.10f, 0.14f, 0.19f, 0.98f), Color.ORANGE);
        String facName = controller.getCurrentLevel().getTitle();
        drawCenteredText(assets.fontLarge, "RESTART CURRENT FACILITY?", 450, 198, Color.ORANGE);
        drawCenteredText(assets.fontSmall, "Restarting will reset your current shift in " + facName + ".", 450, 242, Color.WHITE);

        drawArcadeButton(new Rectangle(255, 285, 185, 44), "YES, RESTART", new Color(0.85f, 0.25f, 0.18f, 1f));
        drawArcadeButton(new Rectangle(460, 285, 185, 44), "CANCEL", new Color(0.30f, 0.36f, 0.42f, 1f));
    }

    private void renderEndlessExitConfirmModal() {
        drawGbaDim(0.78f);
        drawArcadePanel(180, 142, 540, 218, new Color(0.10f, 0.14f, 0.19f, 0.98f), Color.ORANGE);
        drawCenteredText(assets.fontLarge, "EXIT ENDLESS OVERTIME?", 450, 182, Color.ORANGE);
        drawCenteredText(assets.fontSmall, "Your current wave progress and Endless score will not be saved!", 450, 222, new Color(1.0f, 0.62f, 0.56f, 1f));
        int pending = controller.getPlayer().getPendingCredits();
        String creditMsg = (pending > 0)
                ? ("You will still collect +$" + formatMoney(pending) + " earned so far.")
                : "No credits have been earned yet this run.";
        drawCenteredText(assets.fontSmall, creditMsg, 450, 252,
                pending > 0 ? new Color(0.28f, 0.96f, 0.56f, 1f) : Color.LIGHT_GRAY);

        drawArcadeButton(new Rectangle(255, 292, 185, 44), "YES, EXIT", new Color(0.85f, 0.25f, 0.18f, 1f));
        drawArcadeButton(new Rectangle(460, 292, 185, 44), "CANCEL", new Color(0.30f, 0.36f, 0.42f, 1f));
    }

    private void startCreditAwardAnimation(int earned, float originX, float originY, boolean recenterOnMap) {
        if (earned <= 0) return;
        creditAwardActive = true;
        recenterAwardCoinsOnMap = recenterOnMap;
        creditAwardTotalEarned = earned;
        creditAwardFinal = controller.getPlayer().getCredits();
        creditAwardDisplayed = Math.max(0, creditAwardFinal - earned);
        creditAwardCoinsCollected = 0;
        creditAwardBadgePop = 0f;
        creditAwardSfxCooldown = 0f;
        creditAwardBannerTimer = 1.6f;
        creditAwardCoins.clear();

        int coinCount = Math.min(48, Math.max(8, (earned + 60) / 100));
        creditAwardCoinsTotal = coinCount;
        int baseVal = earned / coinCount;
        int remainder = earned % coinCount;

        float ox = Math.max(80f, Math.min(V_WIDTH - 80f, originX));
        float oy = Math.max(90f, Math.min(V_HEIGHT - 90f, originY));
        for (int i = 0; i < coinCount; i++) {
            int val = baseVal + (i < remainder ? 1 : 0);
            double ang = Math.random() * Math.PI * 2.0;
            float spd = 1.6f + (float) (Math.random() * 4.2f);
            float vx = (float) (Math.cos(ang) * spd);
            float vy = (float) (Math.sin(ang) * spd * 0.72f);
            float vz = 4.2f + (float) (Math.random() * 4.0f);
            float spawnDelay = (i / (float) Math.max(1, coinCount)) * 0.32f;
            float magnetDelay = 0.28f + (i / (float) Math.max(1, coinCount)) * 1.15f + (float) (Math.random() * 0.10f);
            float scale = (val >= 500) ? 1.15f : 1.0f;
            creditAwardCoins.add(new VictoryCoin(ox, oy, vx, vy, vz, spawnDelay, magnetDelay, scale, val));
        }
    }

    private void finishCreditAwardImmediate() {
        creditAwardActive = false;
        recenterAwardCoinsOnMap = false;
        creditAwardDisplayed = controller.getPlayer().getCredits();
        creditAwardFinal = creditAwardDisplayed;
        creditAwardCoins.clear();
        creditAwardBadgePop = 0f;
        creditAwardBannerTimer = 0f;
    }

    private void updateCreditAwardAnimation(float dt) {
        if (creditAwardBadgePop > 0f) {
            creditAwardBadgePop = Math.max(0f, creditAwardBadgePop - dt);
        }
        if (creditAwardSfxCooldown > 0f) {
            creditAwardSfxCooldown = Math.max(0f, creditAwardSfxCooldown - dt);
        }
        if (!creditAwardActive) {
            if (creditAwardBannerTimer > 0f && !cloudTransitionActive && !doorTransitionActive) {
                creditAwardBannerTimer = Math.max(0f, creditAwardBannerTimer - dt);
            }
            return;
        }
        if (cloudTransitionActive || doorTransitionActive) return;
        if (screenState != ScreenState.PLAYING && screenState != ScreenState.WORLD_MAP) return;

        float step60 = dt * 60f;
        float targetX = (screenState == ScreenState.WORLD_MAP) ? 715f : 26f;
        float targetY = (screenState == ScreenState.WORLD_MAP) ? 29f : 25f;

        Iterator<VictoryCoin> it = creditAwardCoins.iterator();
        while (it.hasNext()) {
            VictoryCoin c = it.next();
            if (!c.spawned) {
                c.spawnDelay -= dt;
                if (c.spawnDelay <= 0f) {
                    c.spawned = true;
                } else {
                    continue;
                }
            }
            c.animTimer += dt * (c.magnetizing ? 1.6f : 1.0f);
            if (!c.magnetizing) {
                c.magnetDelay -= dt;
                c.x += c.vx * step60;
                c.y += c.vy * step60;
                if (!c.settled) {
                    c.z += c.vz * step60;
                    c.vz -= 0.42f * step60;
                }
                if (c.x < 32f) { c.x = 32f; c.vx = Math.abs(c.vx) * 0.72f; }
                else if (c.x > V_WIDTH - 32f) { c.x = V_WIDTH - 32f; c.vx = -Math.abs(c.vx) * 0.72f; }
                if (c.y < 68f) { c.y = 68f; c.vy = Math.abs(c.vy) * 0.72f; }
                else if (c.y > V_HEIGHT - 36f) { c.y = V_HEIGHT - 36f; c.vy = -Math.abs(c.vy) * 0.72f; }
                if (!c.settled && c.z <= 0f) {
                    c.z = 0f;
                    if (c.vz < -1.8f && c.bounceCount < 2) {
                        c.vz = -c.vz * 0.48f;
                        c.vx *= 0.76f;
                        c.vy *= 0.76f;
                        c.bounceCount++;
                    } else {
                        c.vz = 0f;
                        c.settled = true;
                    }
                }
                if (c.settled) {
                    c.vx *= (float) Math.pow(0.84, step60);
                    c.vy *= (float) Math.pow(0.84, step60);
                }
                if (c.magnetDelay <= 0f) {
                    c.magnetizing = true;
                    c.magnetSpeed = 320f;
                }
            } else {
                float curY = c.y - c.z;
                float dx = targetX - c.x;
                float dy = targetY - curY;
                float dist = (float) Math.hypot(dx, dy);
                c.magnetSpeed = Math.min(1450f, c.magnetSpeed + 2400f * dt);
                float stepDist = c.magnetSpeed * dt;
                if (dist <= Math.max(16f, stepDist)) {
                    creditAwardDisplayed = Math.min(creditAwardFinal, creditAwardDisplayed + c.value);
                    creditAwardCoinsCollected++;
                    creditAwardBadgePop = 0.15f;
                    if (creditAwardSfxCooldown <= 0f) {
                        float ratio = creditAwardCoinsCollected / (float) Math.max(1, creditAwardCoinsTotal);
                        playSfx(assets.sfxCoin, 0.92f + ratio * 0.52f, 0.72f);
                        creditAwardSfxCooldown = 0.048f;
                    }
                    it.remove();
                } else {
                    c.x += (dx / dist) * stepDist;
                    c.y += (dy / dist) * stepDist;
                    c.z *= (float) Math.pow(0.82, step60);
                }
            }
        }

        if (creditAwardCoins.isEmpty()) {
            creditAwardDisplayed = creditAwardFinal;
            creditAwardActive = false;
            creditAwardBannerTimer = 1.25f;
        }
    }

    private void renderCreditAwardOverlay() {
        // Re-draw top-left balance cleanly above the Game Over dim so the live roll-up stays bright
        if (screenState == ScreenState.PLAYING && isDebriefOpen()) {
            int shown = creditAwardActive ? creditAwardDisplayed : controller.getPlayer().getCredits();
            float pop = Math.min(1f, creditAwardBadgePop / 0.15f);
            String balTxt = "$" + formatMoney(shown);
            glyphLayout.setText(assets.fontSmall, balTxt);
            float balW = Math.max(82f, glyphLayout.width + 36f);
            Color border = (pop > 0f)
                    ? new Color(1f, 0.92f + 0.08f * pop, 0.25f + 0.65f * pop, 1f)
                    : Color.GOLD;
            drawHudPanel(12f, 10f, balW, 30f, new Color(0.12f, 0.18f, 0.24f, 0.98f), border);
            float iconSize = 16f + 4f * pop;
            float iconOff = (iconSize - 16f) * 0.5f;
            drawSpriteTopDown(assets.currencyIconTexture, 18f - iconOff, 17f - iconOff, iconSize, iconSize, Color.WHITE, false);
            drawCenteredText(assets.fontSmall, balTxt, 22f + balW * 0.5f, 25f, (pop > 0f) ? Color.WHITE : Color.GOLD);
        }

        com.badlogic.gdx.graphics.g2d.TextureRegion[] frames = assets.coinAnimFrames;
        if (frames != null && frames.length > 0) {
            for (VictoryCoin c : creditAwardCoins) {
                if (!c.spawned) continue;
                int fIdx = ((int) (c.animTimer * 10f)) % frames.length;
                float size = 20f * c.scale;
                float drawX = c.x - size * 0.5f;
                float drawY = (c.y - c.z) - size * 0.5f;
                batch.setColor(Color.WHITE);
                batch.draw(frames[fIdx], drawX, V_HEIGHT - drawY - size, size, size);
            }
            batch.setColor(Color.WHITE);
        }

        if (creditAwardTotalEarned > 0 && (creditAwardActive || creditAwardBannerTimer > 0f)) {
            float alpha = creditAwardActive ? 1f : Math.min(1f, creditAwardBannerTimer / 0.55f);
            String tag = "+$" + formatMoney(creditAwardTotalEarned);
            glyphLayout.setText(assets.fontSmall, tag);
            float pillW = glyphLayout.width + 18f;
            float pillX = (screenState == ScreenState.WORLD_MAP) ? (694f - pillW) : 12f;
            float pillY = (screenState == ScreenState.WORLD_MAP) ? 58f : 44f;
            drawHudPanel(pillX, pillY, pillW, 22f,
                    new Color(0.06f, 0.18f, 0.12f, 0.94f * alpha),
                    new Color(0.28f, 0.96f, 0.52f, alpha));
            drawCenteredText(assets.fontSmall, tag, pillX + pillW * 0.5f, pillY + 11f,
                    new Color(0.32f, 1.0f, 0.56f, alpha));
        }
    }

    private void renderBlastDoorsAndCountdown() {
        if (doorTransitionActive && doorProgress > 0f) {
            float maxHalfH = V_HEIGHT / 2f;
            float halfH = maxHalfH * doorProgress;
            float visFrac = halfH / maxHalfH;
            Texture shutterTex = assets.shutterDoorTexture;
            float tileW = Math.max(16f, maxHalfH * shutterTex.getWidth() / Math.max(1f, shutterTex.getHeight()));
            float repeats = V_WIDTH / tileW;

            batch.setColor(Color.WHITE);
            // Top shutter slides smoothly downward (hazard stripe leads along the bottom edge)
            batch.draw(shutterTex, 0f, V_HEIGHT - halfH, V_WIDTH, halfH, 0f, 1f, repeats, 1f - visFrac);
            // Bottom shutter rotated 180 deg (flips both U & V so hazard stripes keep the exact same slant & seam alignment)
            batch.draw(shutterTex, 0f, 0f, V_WIDTH, halfH, repeats, 1f - visFrac, 0f, 1f);

            float plateVis = doorClosing ? doorPlateAnim : Math.max(0f, (doorProgress - 0.72f) / 0.28f);
            if (plateVis > 0.01f) {
                FacilityLevel lvl = controller.getCurrentLevel();
                Color accent = getStageAccentColor();
                float cx = 450f;
                float cy = 260f;
                float gdxCy = V_HEIGHT - cy;

                // Bouncy slam-in on lock, crisp shrink-out as the metal hatch parts
                float scale;
                if (doorClosing) {
                    float c1 = 1.45f;
                    float c3 = c1 + 1f;
                    scale = Math.max(0.05f, 1f + c3 * (float) Math.pow(plateVis - 1f, 3) + c1 * (float) Math.pow(plateVis - 1f, 2));
                } else {
                    scale = 0.72f + 0.28f * (plateVis * plateVis);
                }
                float alpha = Math.min(1f, plateVis * 1.4f);

                countdownMatrix.idt()
                        .translate(cx, gdxCy, 0f)
                        .scale(scale, scale, 1f)
                        .translate(-cx, -gdxCy, 0f);
                batch.setTransformMatrix(countdownMatrix);

                float plateW = 540f;
                float plateH = 168f;
                float plateX = cx - plateW / 2f;
                float plateY = cy - plateH / 2f;

                // Soft dark drop shadow behind the bolted plate
                drawBox(plateX + 24f, plateY + 32f, plateW - 48f, plateH - 42f, new Color(0f, 0f, 0f, 0.48f * alpha), Color.CLEAR);

                // Replaceable industrial steel plate sprite (src/assets/ui/stage_banner_plate.png)
                drawSpriteTopDown(assets.stageBannerPlateTexture, plateX, plateY, plateW, plateH, new Color(1f, 1f, 1f, alpha), false);

                // Animated additive glow on the twin top lamps & 4 corner pods
                float lampPulse = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 1.6f);
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
                Color glowCol = new Color(accent.r, accent.g, accent.b, (0.35f + 0.30f * lampPulse) * alpha);
                drawSpriteTopDown(assets.mapPathBrushTexture, plateX + 114f - 22f, plateY + 22f - 22f, 44f, 44f, glowCol, false);
                drawSpriteTopDown(assets.mapPathBrushTexture, plateX + 426f - 22f, plateY + 22f - 22f, 44f, 44f, glowCol, false);
                Color podGlow = new Color(1f, 0.78f, 0.20f, 0.30f * lampPulse * alpha);
                for (float[] p : new float[][]{{44f, 38f}, {496f, 38f}, {44f, 144f}, {496f, 144f}}) {
                    drawSpriteTopDown(assets.mapPathBrushTexture, plateX + p[0] - 14f, plateY + p[1] - 10f, 28f, 20f, podGlow, false);
                }
                batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

                // Animated flanking energy chevrons (<< >>) inside the display bay
                float chevShift = (float) Math.sin(menuAnimTick * 1.4f) * 3f;
                Color chevCol = new Color(accent.r, accent.g, accent.b, (0.65f + 0.35f * lampPulse) * alpha);
                drawCenteredText(assets.fontMedium, "<<", plateX + 76f - chevShift, plateY + 74f, chevCol);
                drawCenteredText(assets.fontMedium, ">>", plateX + plateW - 76f + chevShift, plateY + 74f, chevCol);

                // Facility title (auto-fitted cleanly between the chevrons)
                String titleTxt = controller.isEndlessMode()
                        ? ("ENDLESS WAVE " + controller.getEndlessWave())
                        : lvl.getTitle().toUpperCase();
                assets.fontLarge.getData().setScale(2.0f);
                glyphLayout.setText(assets.fontLarge, titleTxt);
                float maxTitleW = 336f;
                if (glyphLayout.width > maxTitleW) {
                    assets.fontLarge.getData().setScale(2.0f * (maxTitleW / glyphLayout.width));
                }
                drawCenteredText(assets.fontLarge, titleTxt, cx, plateY + 74f, new Color(1f, 0.88f, 0.24f, alpha));
                assets.fontLarge.getData().setScale(2.0f);

                // Quota & Time Limit inside the bolted lower metallic nameplate
                String subTxt = controller.isEndlessMode()
                        ? (controller.getEndlessModifier().label + "  |  Quota: " + controller.getEndlessWaveQuota() + "  |  1:30")
                        : ("Quota: " + lvl.getTrashQuota() + " Items  |  Time Limit: 5:00");
                assets.fontSmall.getData().setScale(1.12f);
                drawCenteredText(assets.fontSmall, subTxt, cx, plateY + 129f, new Color(0.55f, 0.96f, 1f, alpha));
                assets.fontSmall.getData().setScale(1.0f);

                batch.setTransformMatrix(uiIdentity);
            }
        } else if (countdownTimer > 0f || goBannerTimer > 0f || breakBannerTimer > 0f
                || controller.isEndlessBreakLeadActive() || controller.isEndlessBreakEndLeadActive()
                || !countdownParticles.isEmpty()) {
            // Subtle dim backdrop during 3-2-1 that blasts clear on GO!
            if (countdownTimer > 0f) {
                drawGbaDim(0.36f);
            }

            // Render smoke/fire/spark countdown explosion particles behind the banner
            renderCountdownParticleList(true);

            float cx = 450f;
            float cy = 236f;
            float gdxCy = V_HEIGHT - cy;

            boolean breakLeadCountdown = controller.isEndlessBreakLeadActive()
                    && countdownTimer <= 0f && lastBreakLeadStage >= 1 && lastBreakLeadStage <= 3;
            boolean breakEndCountdown = controller.isEndlessBreakEndLeadActive()
                    && countdownTimer <= 0f && lastBreakEndStage >= 1 && lastBreakEndStage <= 3;

            // Steady facility/wave title pill (solid across 3-2-1, fades cleanly once on GO!)
            if (countdownTimer > 0f || goBannerTimer > 0f || breakLeadCountdown || breakEndCountdown) {
                float tagAlpha = (countdownTimer > 0f || breakLeadCountdown || breakEndCountdown)
                        ? 1f
                        : Math.max(0f, 1f - (0.92f - goBannerTimer) / 0.22f);
                if (tagAlpha > 0.01f) {
                    String facTag;
                    if (breakLeadCountdown) {
                        facTag = "WAVE " + controller.getEndlessWave() + " CLEARED!  |  BREAK TIME INCOMING";
                    } else if (breakEndCountdown) {
                        facTag = "BREAK ENDING!  |  WAVE " + (controller.getEndlessWave() + 1) + " INCOMING";
                    } else if (controller.isEndlessMode()) {
                        facTag = "WAVE " + controller.getEndlessWave() + "  |  " + controller.getEndlessModifier().label;
                    } else {
                        facTag = controller.getCurrentLevel().getTitle().toUpperCase();
                    }
                    glyphLayout.setText(assets.fontSmall, facTag);
                    float tagW = Math.max(180f, glyphLayout.width + 28f);
                    Color acc = breakLeadCountdown ? Color.CYAN : (controller.isEndlessMode() ? Color.GOLD : getStageAccentColor());
                    drawArcadePanel(cx - tagW / 2f, cy + 84f, tagW, 24f,
                            new Color(0.08f, 0.12f, 0.18f, 0.92f * tagAlpha),
                            new Color(acc.r, acc.g, acc.b, tagAlpha));
                    drawCenteredText(assets.fontSmall, facTag, cx, cy + 96f, new Color(1f, 1f, 1f, tagAlpha));
                }
            }

            int activeNumStage = (countdownTimer > 0f && countdownStage >= 1 && countdownStage <= 3)
                    ? countdownStage
                    : (breakLeadCountdown ? lastBreakLeadStage : (breakEndCountdown ? lastBreakEndStage : 0));

            if (activeNumStage >= 1 && activeNumStage <= 3) {
                Texture plateTex = (activeNumStage == 3) ? assets.countdown3Texture
                        : (activeNumStage == 2 ? assets.countdown2Texture : assets.countdown1Texture);

                // Elastic slam-in + damped squash/stretch bounce + quick exit pop
                float beatDur = (breakLeadCountdown || breakEndCountdown) ? 1.00f : countdownBeatDur;
                float age = breakLeadCountdown ? breakLeadBeatAge : (breakEndCountdown ? breakEndBeatAge : countdownBeatAge);
                float outStart = beatDur - 0.12f;
                float scaleX = 1f, scaleY = 1f, rotDeg = 0f, alpha = 1f;
                if (age < 0.12f) {
                    float t = age / 0.12f;
                    float slam = 1.90f - 1.02f * (t * t);
                    scaleX = slam * (1f + 0.10f * (1f - t));
                    scaleY = slam * (1f - 0.08f * (1f - t));
                    rotDeg = (activeNumStage == 2 ? -5f : 5f) * (1f - t);
                } else if (age < 0.46f) {
                    float dtB = age - 0.12f;
                    float damp = (float) Math.exp(-dtB * 9.5f);
                    float osc = (float) Math.sin(dtB * 24f);
                    scaleX = 1f + 0.18f * damp * osc;
                    scaleY = 1f - 0.14f * damp * osc;
                    rotDeg = (activeNumStage == 2 ? 3.5f : -3.5f) * damp * osc;
                } else if (age > outStart) {
                    float outT = Math.min(1f, (age - outStart) / 0.12f);
                    float shrink = 1f - 0.35f * (outT * outT);
                    scaleX = shrink;
                    scaleY = shrink;
                    alpha = 1f - outT;
                }

                float drawW = plateTex.getWidth() * 1.15f;
                float drawH = plateTex.getHeight() * 1.15f;
                countdownMatrix.idt()
                        .translate(cx, gdxCy, 0f)
                        .rotate(0f, 0f, 1f, rotDeg)
                        .scale(scaleX, scaleY, 1f)
                        .translate(-cx, -gdxCy, 0f);
                batch.setTransformMatrix(countdownMatrix);
                drawSpriteTopDown(plateTex, cx - drawW / 2f, cy - drawH / 2f, drawW, drawH, new Color(1f, 1f, 1f, alpha), false);
                batch.setTransformMatrix(uiIdentity);

            } else if (goBannerTimer > 0f) {
                float elapsed = 0.92f - goBannerTimer;
                float scaleX = 1f, scaleY = 1f, rotDeg = 0f, alpha = 1f;
                if (elapsed < 0.14f) {
                    float t = elapsed / 0.14f;
                    float pop = 0.32f + 1.06f * (1f - (1f - t) * (1f - t));
                    scaleX = pop * 1.06f;
                    scaleY = pop * 0.96f;
                    rotDeg = -4f * (1f - t);
                } else if (elapsed < 0.56f) {
                    float dtB = elapsed - 0.14f;
                    float damp = (float) Math.exp(-dtB * 7.5f);
                    float osc = (float) Math.sin(dtB * 26f);
                    scaleX = 1.04f + 0.18f * damp * osc;
                    scaleY = 1.04f - 0.14f * damp * osc;
                    rotDeg = 2.8f * damp * osc;
                } else {
                    float outT = Math.min(1f, (elapsed - 0.56f) / 0.36f);
                    scaleX = 1.04f + 0.36f * outT;
                    scaleY = 1.04f + 0.24f * outT;
                    alpha = 1f - outT * outT;
                }

                Texture goTex = assets.countdownGoTexture;
                float drawW = goTex.getWidth() * 1.32f;
                float drawH = goTex.getHeight() * 1.32f;
                countdownMatrix.idt()
                        .translate(cx, gdxCy, 0f)
                        .rotate(0f, 0f, 1f, rotDeg)
                        .scale(scaleX, scaleY, 1f)
                        .translate(-cx, -gdxCy, 0f);
                batch.setTransformMatrix(countdownMatrix);
                drawSpriteTopDown(goTex, cx - drawW / 2f, cy - drawH / 2f, drawW, drawH, new Color(1f, 1f, 1f, alpha), false);
                batch.setTransformMatrix(uiIdentity);
            } else if (breakBannerTimer > 0f) {
                float elapsed = 2.35f - breakBannerTimer;
                float scaleX = 1f, scaleY = 1f, rotDeg = 0f, alpha = 1f;
                if (elapsed < 0.16f) {
                    float t = elapsed / 0.16f;
                    float pop = 0.30f + 0.84f * (1f - (1f - t) * (1f - t));
                    scaleX = pop * 1.08f;
                    scaleY = pop * 0.94f;
                    rotDeg = -3.5f * (1f - t);
                } else if (elapsed < 0.62f) {
                    float dtB = elapsed - 0.16f;
                    float damp = (float) Math.exp(-dtB * 7.5f);
                    float osc = (float) Math.sin(dtB * 22f);
                    scaleX = 1f + 0.15f * damp * osc;
                    scaleY = 1f - 0.12f * damp * osc;
                    rotDeg = 2.4f * damp * osc;
                } else if (elapsed > 1.90f) {
                    float outT = Math.min(1f, (elapsed - 1.90f) / 0.45f);
                    scaleX = 1f + 0.18f * outT;
                    scaleY = 1f + 0.12f * outT;
                    alpha = 1f - outT * outT;
                }

                countdownMatrix.idt()
                        .translate(cx, gdxCy, 0f)
                        .rotate(0f, 0f, 1f, rotDeg)
                        .scale(scaleX, scaleY, 1f)
                        .translate(-cx, -gdxCy, 0f);
                batch.setTransformMatrix(countdownMatrix);

                float bw = 420f, bh = 104f;
                drawArcadePanel(cx - bw / 2f, cy - bh / 2f, bw, bh,
                        new Color(0.06f, 0.13f, 0.21f, 0.96f * alpha),
                        new Color(0.24f, 0.88f, 1.0f, alpha));
                drawBox(cx - bw / 2f + 6f, cy - bh / 2f + 6f, bw - 12f, bh - 12f,
                        new Color(0.08f, 0.18f, 0.28f, 0.90f * alpha),
                        new Color(1.0f, 0.84f, 0.22f, 0.85f * alpha));

                assets.fontLarge.getData().setScale(2.75f);
                drawCenteredText(assets.fontLarge, "BREAK TIME!", cx, cy - 10f,
                        new Color(1.0f, 0.88f, 0.26f, alpha));
                assets.fontLarge.getData().setScale(2.0f);

                String sub = "WAVE " + controller.getEndlessWave() + " CLEARED!  +15% HP  |  30s BREATHER";
                drawCenteredText(assets.fontSmall, sub, cx, cy + 30f,
                        new Color(0.55f, 0.96f, 1.0f, alpha));
                batch.setTransformMatrix(uiIdentity);
            }

            // Render hot foreground sparks & flying embers right over the banner
            renderCountdownParticleList(false);

            if (countdownFlashAlpha > 0.01f) {
                drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(1f, 0.95f, 0.78f, countdownFlashAlpha), Color.CLEAR);
            }
        }
    }

    private void triggerBreakTimeBanner() {
        breakBannerTimer = 2.35f;
        countdownShake = 6.5f;
        countdownFlashAlpha = 0.24f;
        playSfx(assets.sfxSuccess, 1.15f, 0.95f);
        playSfx(assets.sfxIntroChime, 1.05f, 0.72f);

        float cx = 450f, cy = 236f;
        for (int i = 0; i < 24; i++) {
            double ang = (Math.PI * 2.0 * i / 24.0) + (Math.random() - 0.5) * 0.25;
            float spd = 130f + (float) (Math.random() * 210.0);
            ParticleKind k = (i % 2 == 0) ? ParticleKind.SPARK : ParticleKind.SPLASH;
            countdownParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 90.0),
                    cy + (float) ((Math.random() - 0.5) * 28.0),
                    (float) (Math.cos(ang) * spd),
                    (float) (Math.sin(ang) * spd) - 20f,
                    210f, 0.45f + (float) (Math.random() * 0.28f),
                    14f + (float) (Math.random() * 10f), k));
        }
    }

    private void triggerCountdownBeat(int stage) {
        triggerCountdownBeat(stage, true);
    }

    private void triggerCountdownBeat(int stage, boolean playSound) {
        float cx = 450f, cy = 236f;
        if (stage > 0) {
            if (playSound) {
                float pitch = (stage == 3) ? 0.92f : (stage == 2 ? 1.06f : 1.24f);
                playSfx(assets.sfxCountdownTick, pitch, 0.92f);
                countdownShake = (stage == 1) ? 10f : (stage == 2 ? 7f : 5.5f);
            }
            countdownFlashAlpha = (stage == 1) ? 0.26f : 0.14f;

            // Radial sparks & dust burst around the slammed number plate
            int sparks = (stage == 1) ? 20 : 12;
            for (int i = 0; i < sparks; i++) {
                double ang = (Math.PI * 2.0 * i / sparks) + (Math.random() - 0.5) * 0.25;
                float spd = 135f + (float) (Math.random() * 185.0);
                ParticleKind k = (stage == 1 && i % 3 == 0) ? ParticleKind.BURN
                        : (stage == 2 && i % 3 == 0 ? ParticleKind.SPLASH : ParticleKind.SPARK);
                countdownParticles.add(new FxParticle(
                        cx + (float) (Math.cos(ang) * 42.0),
                        cy + (float) (Math.sin(ang) * 24.0),
                        (float) (Math.cos(ang) * spd),
                        (float) (Math.sin(ang) * spd),
                        160f, 0.34f + (float) (Math.random() * 0.22f),
                        14f + (float) (Math.random() * 10f), k));
            }
            for (int i = 0; i < 8; i++) {
                double ang = Math.random() * Math.PI * 2.0;
                float spd = 65f + (float) (Math.random() * 95.0);
                countdownParticles.add(new FxParticle(
                        cx + (float) (Math.cos(ang) * 54.0),
                        cy + (float) (Math.sin(ang) * 28.0),
                        (float) (Math.cos(ang) * spd),
                        (float) (Math.sin(ang) * spd) - 18f,
                        35f, 0.42f + (float) (Math.random() * 0.20f),
                        20f + (float) (Math.random() * 12f), ParticleKind.DUST));
            }
        } else {
            // Loud explosive GO! blast
            playSfx(assets.sfxCountdownGo, 1.0f, 1.0f);
            countdownShake = 16f;
            countdownFlashAlpha = 0.52f;

            // Inner billowing fireballs
            for (int i = 0; i < 24; i++) {
                double ang = (Math.PI * 2.0 * i / 24.0) + (Math.random() - 0.5) * 0.22;
                float spd = 110f + (float) (Math.random() * 210.0);
                countdownParticles.add(new FxParticle(
                        cx + (float) ((Math.random() - 0.5) * 60.0),
                        cy + (float) ((Math.random() - 0.5) * 32.0),
                        (float) (Math.cos(ang) * spd),
                        (float) (Math.sin(ang) * spd) - 25f,
                        60f, 0.48f + (float) (Math.random() * 0.32f),
                        24f + (float) (Math.random() * 18f), ParticleKind.BURN));
            }
            // High-speed golden sparks & debris
            for (int i = 0; i < 28; i++) {
                double ang = Math.random() * Math.PI * 2.0;
                float spd = 210f + (float) (Math.random() * 290.0);
                countdownParticles.add(new FxParticle(
                        cx + (float) ((Math.random() - 0.5) * 40.0),
                        cy + (float) ((Math.random() - 0.5) * 24.0),
                        (float) (Math.cos(ang) * spd),
                        (float) (Math.sin(ang) * spd),
                        260f, 0.36f + (float) (Math.random() * 0.28f),
                        14f + (float) (Math.random() * 12f), ParticleKind.SPARK));
            }
            // Outer cartoon smoke shockwave ring
            for (int i = 0; i < 16; i++) {
                double ang = Math.PI * 2.0 * i / 16.0;
                float spd = 85f + (float) (Math.random() * 110.0);
                countdownParticles.add(new FxParticle(
                        cx + (float) (Math.cos(ang) * 76.0),
                        cy + (float) (Math.sin(ang) * 40.0),
                        (float) (Math.cos(ang) * spd),
                        (float) (Math.sin(ang) * spd) - 15f,
                        -15f, 0.58f + (float) (Math.random() * 0.28f),
                        28f + (float) (Math.random() * 16f), ParticleKind.DUST));
            }
        }
    }

    private void updateCountdownParticles(float dt) {
        Iterator<FxParticle> it = countdownParticles.iterator();
        while (it.hasNext()) {
            FxParticle p = it.next();
            p.age += dt;
            if (p.age >= p.life) {
                it.remove();
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vx *= (float) Math.pow(0.28, dt);
            p.vy = p.vy * (float) Math.pow(0.35, dt) + p.gravity * dt;
        }
    }

    private void renderCountdownParticleList(boolean backgroundPass) {
        for (FxParticle p : countdownParticles) {
            boolean isBack = (p.kind == ParticleKind.DUST || p.kind == ParticleKind.BURN);
            if (isBack != backgroundPass) continue;

            com.badlogic.gdx.graphics.g2d.TextureRegion[] frames = switch (p.kind) {
                case BURN   -> assets.burnFrames;
                case SPLASH -> assets.splashFrames;
                case DUST   -> assets.dustFrames;
                default     -> assets.sparkFrames;
            };
            if (frames == null || frames.length == 0) continue;

            float prog = Math.max(0f, Math.min(0.999f, p.age / p.life));
            int fIdx = (int) (prog * frames.length);
            float alpha = Math.min(1f, (1f - prog) * 1.55f);
            float drawSize = p.size * (isBack ? (0.90f + 0.50f * prog) : (1.10f - 0.35f * prog));
            float drawX = p.x - drawSize / 2f;
            float drawY = V_HEIGHT - (p.y + drawSize / 2f);

            batch.setColor(1f, 1f, 1f, alpha);
            com.badlogic.gdx.graphics.g2d.TextureRegion reg = frames[fIdx];
            if (p.flipX) {
                batch.draw(reg, drawX + drawSize, drawY, -drawSize, drawSize);
            } else {
                batch.draw(reg, drawX, drawY, drawSize, drawSize);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void renderCloudTransition() {
        float t = Math.max(0f, Math.min(1f, cloudProgress));
        if (t <= 0.001f) return;
        // Smooth snappy Clash-style rush inward & gentle parting outward
        float ease = t * t * (3f - 2f * t);
        float outDist = 1f - ease;

        // Soft bright mist core once clouds converge (guarantees zero peek-through at swap midpoint)
        float mistAlpha = Math.max(0f, Math.min(1f, (ease - 0.58f) / 0.34f));
        if (mistAlpha > 0.01f) {
            drawBox(0f, 0f, V_WIDTH, V_HEIGHT, new Color(0.92f, 0.97f, 1.0f, mistAlpha), Color.CLEAR);
        }

        // 16 overlapping billowing cloud puffs rushing in from all 4 screen edges
        // { targetCenterX, targetCenterY, offscreenDirX, offscreenDirY, width, height, flipX(0/1) }
        float[][] layout = {
                // Outer ring (rushes from left, right, top, bottom)
                { 80f,   70f,  -520f, -240f, 390f, 260f, 0f },
                { 330f,  55f,  -120f, -340f, 400f, 265f, 1f },
                { 590f,  55f,   120f, -340f, 400f, 265f, 0f },
                { 830f,  75f,   520f, -240f, 390f, 260f, 1f },

                { 55f,   255f, -560f,   0f,  410f, 275f, 1f },
                { 845f,  255f,  560f,   0f,  410f, 275f, 0f },

                { 80f,   445f, -520f,  250f, 395f, 265f, 0f },
                { 330f,  465f, -120f,  340f, 405f, 270f, 1f },
                { 590f,  465f,  120f,  340f, 405f, 270f, 0f },
                { 830f,  445f,  520f,  250f, 395f, 265f, 1f },

                // Inner center curtain (seals the middle & parts dramatically outward)
                { 270f,  185f, -490f, -150f, 380f, 255f, 0f },
                { 630f,  185f,  490f, -150f, 380f, 255f, 1f },
                { 270f,  335f, -490f,  150f, 380f, 255f, 1f },
                { 630f,  335f,  490f,  150f, 380f, 255f, 0f },
                { 450f,  195f, -420f, -220f, 420f, 280f, 0f },
                { 450f,  325f,  420f,  220f, 420f, 280f, 1f }
        };

        Texture cloudTex = assets.transitionCloudTexture;
        float puffScale = 0.90f + 0.14f * ease;
        for (int i = 0; i < layout.length; i++) {
            float[] c = layout[i];
            float sway = (float) Math.sin(menuAnimTick * 0.35f + i) * 4f * ease;
            float cx = c[0] + c[2] * outDist + sway;
            float cy = c[1] + c[3] * outDist;
            float cw = c[4] * puffScale;
            float ch = c[5] * puffScale;
            float alpha = Math.min(1f, t * 2.2f);
            drawSpriteTopDown(cloudTex, cx - cw / 2f, cy - ch / 2f, cw, ch,
                    new Color(1f, 1f, 1f, alpha), c[6] > 0.5f);
        }
    }

    private void finishEpilepsyDisclaimer() {
        screenState = ScreenState.INTRO_SPLASH;
        introTimer = 0f;
        introJumpSfxPlayed = false;
        introChimeSfxPlayed = false;
        screenFadeAlpha = 0f;
        syncBackgroundMusic();
    }

    private void renderEpilepsyWarning() {
        // Calm PS5-style pitch-black backdrop with slow deep-navy ambient glow (zero flashing)
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0.01f, 0.015f, 0.025f, 1f), Color.CLEAR);

        float alpha;
        if (epilepsyTimer < 0.75f) {
            float t = epilepsyTimer / 0.75f;
            alpha = t * t * (3f - 2f * t);
        } else if (epilepsyTimer > EPILEPSY_TOTAL_SEC - 0.75f) {
            float t = Math.max(0f, (EPILEPSY_TOTAL_SEC - epilepsyTimer) / 0.75f);
            alpha = t * t * (3f - 2f * t);
        } else {
            alpha = 1f;
        }

        // Subtle drifting deep-blue ambient bokeh matching PS5 boot disclaimer
        float drift = (float) Math.sin(epilepsyTimer * 0.45f) * 18f;
        drawSpriteTopDown(assets.epilepsyBokehTexture, 140f + drift, -40f, 620f, 600f,
                new Color(0.06f, 0.20f, 0.34f, 0.26f * alpha), false);
        drawSpriteTopDown(assets.epilepsyBokehTexture, 360f - drift, 40f, 520f, 500f,
                new Color(0.08f, 0.24f, 0.38f, 0.20f * alpha), false);

        Color textCol = new Color(0.84f, 0.87f, 0.90f, alpha);
        assets.fontSmall.getData().setScale(0.95f);
        drawCenteredText(assets.fontSmall, "PHOTOSENSITIVE EPILEPSY WARNING", 450f, 224f, new Color(0.95f, 0.96f, 0.98f, alpha));
        drawCenteredText(assets.fontSmall, "IF YOU HAVE A HISTORY OF EPILEPSY OR SEIZURES, CONSULT A DOCTOR BEFORE USE.", 450f, 254f, textCol);
        drawCenteredText(assets.fontSmall, "CERTAIN VISUAL PATTERNS OR FLASHING LIGHTS MAY TRIGGER SEIZURES WITH NO PRIOR HISTORY.", 450f, 274f, textCol);
        drawCenteredText(assets.fontSmall, "PLAY IN A WELL-LIT ROOM AND TAKE REGULAR BREAKS.", 450f, 294f, textCol);
        assets.fontSmall.getData().setScale(1.0f);
    }

    private void renderIntroSplash() {
        // 1. Fade from Black (0.00s) -> Crisp SEGA White (0.55s)
        float bgFade = Math.min(1f, introTimer / 0.55f);
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0.97f * bgFade, 0.98f * bgFade, 1.0f * bgFade, 1f), Color.CLEAR);

        // 2. Character pops up from underneath the screen (0.55s -> 1.25s) and lands with a quick bounce
        if (introTimer >= 0.55f) {
            float landingY = 205f;
            float jumpT = Math.min(1f, (introTimer - 0.55f) / 0.70f);
            float ease = 1f - (1f - jumpT) * (1f - jumpT);
            float arc = (float) Math.sin(jumpT * Math.PI) * 95f;
            float charY = 585f + (landingY - 585f) * ease - arc;

            // Small celebratory rebound hop right after landing
            if (introTimer > 1.25f && introTimer < 1.50f) {
                float hopT = (introTimer - 1.25f) / 0.25f;
                charY -= (float) Math.sin(hopT * Math.PI) * 14f;
            }

            float jumpHeight = landingY - charY;
            float shadowAlpha = (jumpT < 1f) ? Math.max(0f, Math.min(1f, (jumpT - 0.52f) / 0.24f)) : 1f;
            float animTick = (jumpT < 1f) ? (menuAnimTick * 1.4f) : 0f;
            drawPlayerAvatar(controller.getPlayer(), 450f, landingY, 2.45f, animTick, Direction.DOWN, jumpHeight, false, shadowAlpha);
        }

        // 3. Game Logo Reveal + Glossy SEGA Sweep (1.25s+, natural pixel scale for expandable canvases)
        if (introTimer >= 1.25f) {
            float titleT = Math.min(1f, (introTimer - 1.25f) / 0.22f);
            float scaleBoost = 1.0f + 0.16f * (1f - titleT);
            float logoScale = 1.55f * scaleBoost;
            float logoW = assets.gameLogoTexture.getWidth() * logoScale;
            float logoH = assets.gameLogoTexture.getHeight() * logoScale;
            float logoX = 450f - logoW / 2f;
            float logoY = 314f - logoH / 2f;

            drawSpriteTopDown(assets.gameLogoTexture, logoX, logoY, logoW, logoH, new Color(1f, 1f, 1f, titleT), false);

            // Sweeping white light sheen across the logo (1.42s -> 2.15s)
            if (introTimer >= 1.42f && introTimer <= 2.15f) {
                float sweepP = (introTimer - 1.42f) / 0.73f;
                float sheenX = logoX + sweepP * (logoW - 44f);
                drawBox(sheenX, logoY + 8f, 44f, Math.max(16f, logoH - 16f), new Color(1f, 1f, 1f, 0.52f), Color.CLEAR);
            }

            // Crisp accent bar + creator credit pinned cleanly near bottom
            float subT = Math.min(1f, Math.max(0f, (introTimer - 1.48f) / 0.30f));
            if (subT > 0.01f) {
                float barW = 240f * subT;
                drawBox(450f - barW / 2f, 424f, barW, 3f, new Color(0.14f, 0.56f, 0.86f, subT), Color.CLEAR);
                drawCenteredText(assets.fontMedium, "by benndevs", 450f, 446f, new Color(0.28f, 0.34f, 0.42f, subT));
            }

            // Bright impact flash right on landing (1.25s -> 1.72s)
            float flashAlpha = Math.max(0f, 1f - (introTimer - 1.25f) / 0.47f);
            if (flashAlpha > 0.01f) {
                drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(1f, 1f, 1f, flashAlpha * 0.92f), Color.CLEAR);
            }
        }

        // 4. Smooth Wash-Out to White Before Handing Off to Main Menu (2.75s -> 3.15s)
        if (introTimer >= 2.75f) {
            float outT = Math.min(1f, (introTimer - 2.75f) / (INTRO_TOTAL_SEC - 2.75f));
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0.98f, 0.99f, 1.0f, outT), Color.CLEAR);
        }
    }

    private void renderOvercookedMainMenu() {
        // 1. Replaceable Scrapyard Exterior Backdrop + Scrolling World Map High Clouds
        drawSpriteTopDown(assets.menuBgTexture, 0f, 0f, V_WIDTH, V_HEIGHT, Color.WHITE, false);
        Texture highCloudTex = assets.mapHighCloudsTexture;
        float hcH = 74f;
        float hcTileW = Math.max(64f, hcH * (highCloudTex.getWidth() / (float) Math.max(1, highCloudTex.getHeight())));
        float hcU0 = (menuAnimTick * 0.22f) / hcTileW;
        float hcU1 = hcU0 + (V_WIDTH / hcTileW);
        batch.setColor(Color.WHITE);
        batch.draw(highCloudTex, 0f, V_HEIGHT - (4f + hcH), V_WIDTH, hcH, hcU0, 1f, hcU1, 0f);

        // 2. Right Lit Warehouse Preview Monitor (shows current facility from World Map!)
        drawArcadePanel(355, 38, 510, 382, new Color(0.08f, 0.11f, 0.15f, 0.98f), new Color(0.98f, 0.62f, 0.12f, 1f));
        drawSpriteTopDown(assets.menuStageBgTexture, 359f, 74f, 502f, 342f, Color.WHITE, false);

        // Smooth GPU-interpolated angled light cones matching the 3 warehouse lamps (zero banding!)
        float lampGlow = 0.08f + 0.055f * (float) Math.sin(menuAnimTick * 0.45f);
        float[] lampCentersX = { 471f, 610f, 750f };
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (float lx : lampCentersX) {
            // Outer cone aligned with the painted spotlight rays
            drawLightCone(lx, 126f, 384f, 19f, 56f, lampGlow, 0f);
            // Slightly narrower inner core for soft horizontal volumetric falloff
            drawLightCone(lx, 126f, 366f, 11f, 32f, lampGlow * 0.55f, 0f);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // Top Orange Header Bar: Save Slot + Current Facility Standing On
        drawHudPanel(355, 38, 510, 36, new Color(0.92f, 0.48f, 0.12f, 1f), Color.WHITE);
        int curFacIdx = Math.max(0, Math.min(19, selectedMapNode));
        String curFacName = controller.getLevels().get(curFacIdx).getTitle().toUpperCase();
        String menuHdr = "SAVE " + SaveManager.getActiveSlot()
                + (controller.isCampaignCompleted() ? " [MASTER]" : "")
                + "  |  CURRENT FACILITY: " + curFacName;
        drawCenteredText(assets.fontSmall, menuHdr, 610f, 56f, Color.WHITE);

        // Right-Aligned Currency Balance Badge inside Preview Window (never overflows on large numbers!)
        String balPreviewTxt = "BALANCE: $" + formatMoney(controller.getPlayer().getCredits());
        glyphLayout.setText(assets.fontSmall, balPreviewTxt);
        float balPreviewW = Math.max(142f, glyphLayout.width + 32f);
        drawCurrencyBadge(854f - balPreviewW, 82f, controller.getPlayer().getCredits());

        // Live Operator & CleanerBot standing under the warehouse spotlights
        float patrolOffset = (float) (Math.sin(menuAnimTick * 0.25f) * 24f);
        if (controller.getCleanerBot().getLevel() > 0) {
            drawPlayerAvatar(525 + patrolOffset, 304, 2.15f, menuAnimTick, Direction.DOWN, 0f);
            drawCleanerBot(695 - patrolOffset, 312, 1.90f, menuAnimTick * 1.2f, 0f);
        } else {
            drawPlayerAvatar(610 + patrolOffset, 304, 2.30f, menuAnimTick, Direction.DOWN, 0f);
        }

        // 3. Bottom-Right Rotating Tips Box (shrinks whole panel & bounces back with overshoot)
        float tipScale = 1f;
        if (menuTipTimer < MENU_TIP_POP) {
            float t = menuTipTimer / MENU_TIP_POP;
            float c1 = 1.65f;
            float c3 = c1 + 1f;
            tipScale = Math.max(0f, 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2));
        } else if (menuTipTimer > MENU_TIP_INTERVAL - MENU_TIP_SHRINK) {
            float t = Math.max(0f, (MENU_TIP_INTERVAL - menuTipTimer) / MENU_TIP_SHRINK);
            tipScale = t * t;
        }
        activeUiButtons.add(btnMenuTip);
        boolean tipHovered = isHovered(btnMenuTip);
        if (tipScale > 0.02f) {
            float tipCx = 610f;
            float tipGdxCy = V_HEIGHT - 456f;
            boolean animatingTip = Math.abs(tipScale - 1f) > 0.002f;
            if (animatingTip) {
                menuTipMatrix.idt()
                        .translate(tipCx, tipGdxCy, 0f)
                        .scale(tipScale, tipScale, 1f)
                        .translate(-tipCx, -tipGdxCy, 0f);
                batch.setTransformMatrix(menuTipMatrix);
            }

            Color tipBg = tipHovered ? new Color(0.14f, 0.21f, 0.30f, 0.98f) : new Color(0.10f, 0.15f, 0.22f, 0.96f);
            Color tipBorder = tipHovered ? Color.GOLD : new Color(0.35f, 0.56f, 0.78f, 1f);
            drawHudPanel(btnMenuTip.x, btnMenuTip.y, btnMenuTip.width, btnMenuTip.height, tipBg, tipBorder);
            drawSpriteTopDown(assets.iconInfoTexture, 368f, 444f, 24f, 24f, Color.WHITE, false);

            String tipText = MENU_TIPS[menuTipIndex];
            glyphLayout.setText(assets.fontSmall, tipText);
            float tipTextY = V_HEIGHT - 456f + (glyphLayout.height / 2f);
            assets.fontSmall.setColor(0.06f, 0.08f, 0.12f, 0.85f);
            assets.fontSmall.draw(batch, tipText, 403.5f, tipTextY - 1.5f);
            assets.fontSmall.setColor(Color.WHITE);
            assets.fontSmall.draw(batch, tipText, 402f, tipTextY);

            if (animatingTip) {
                batch.setTransformMatrix(uiTransformActive ? uiTransform : uiIdentity);
            }
        }

        // 4. Left Riveted Industrial Steel Console + Pulsing Top Beacon + Game Logo
        drawSpriteTopDown(assets.menuConsoleTexture, 38f, 38f, 296f, 444f, Color.WHITE, false);
        // Replaceable animated warning beacon sprite mounted on top-right of the console
        if (assets.menuBeaconFrames != null && assets.menuBeaconFrames.length > 0) {
            int bIdx = ((int) (menuAnimTick * 0.55f)) % assets.menuBeaconFrames.length;
            batch.setColor(Color.WHITE);
            batch.draw(assets.menuBeaconFrames[bIdx], 284f, V_HEIGHT - 40f, 24f, 24f);
        }

        float menuLogoScale = 1.08f;
        float menuLogoW = assets.gameLogoTexture.getWidth() * menuLogoScale;
        float menuLogoH = assets.gameLogoTexture.getHeight() * menuLogoScale;
        drawSpriteTopDown(assets.gameLogoTexture, 186f - menuLogoW / 2f, 108f - menuLogoH / 2f, menuLogoW, menuLogoH, Color.WHITE, false);

        drawOvercookedMenuOption(btnMenuPlay,    "PLAY",    assets.iconPlayTexture,    0);
        drawOvercookedMenuOption(btnMenuSaves,   "SAVES",   assets.iconSavesTexture,   3);
        drawOvercookedMenuOption(btnMenuOptions, "OPTIONS", assets.iconOptionsTexture, 1);
        drawOvercookedMenuOption(btnMenuQuit,    "EXIT",    assets.iconExitTexture,    2);

        // Subtle build number in bottom-right corner
        assets.fontSmall.getData().setScale(0.88f);
        glyphLayout.setText(assets.fontSmall, BUILD_VERSION);
        float buildX = V_WIDTH - glyphLayout.width - 10f;
        float buildY = 16f;
        assets.fontSmall.setColor(0.05f, 0.06f, 0.09f, 0.85f);
        assets.fontSmall.draw(batch, BUILD_VERSION, buildX + 1.5f, buildY - 1.5f);
        assets.fontSmall.setColor(0.82f, 0.86f, 0.92f, 0.88f);
        assets.fontSmall.draw(batch, BUILD_VERSION, buildX, buildY);
        assets.fontSmall.getData().setScale(1.0f);
    }

    private void drawLightCone(float centerX, float topDownTopY, float topDownBotY,
                               float topHalfW, float botHalfW, float topAlpha, float botAlpha) {
        float gdxTopY = V_HEIGHT - topDownTopY;
        float gdxBotY = V_HEIGHT - topDownBotY;
        float cTop = Color.toFloatBits(1f, 0.96f, 0.78f, topAlpha);
        float cBot = Color.toFloatBits(1f, 0.92f, 0.68f, botAlpha);

        // LibGDX SpriteBatch quad vertex order: BL, TL, TR, BR
        lightConeVerts[0]  = centerX - botHalfW; lightConeVerts[1]  = gdxBotY; lightConeVerts[2]  = cBot; lightConeVerts[3]  = 0f; lightConeVerts[4]  = 1f;
        lightConeVerts[5]  = centerX - topHalfW; lightConeVerts[6]  = gdxTopY; lightConeVerts[7]  = cTop; lightConeVerts[8]  = 0f; lightConeVerts[9]  = 0f;
        lightConeVerts[10] = centerX + topHalfW; lightConeVerts[11] = gdxTopY; lightConeVerts[12] = cTop; lightConeVerts[13] = 1f; lightConeVerts[14] = 0f;
        lightConeVerts[15] = centerX + botHalfW; lightConeVerts[16] = gdxBotY; lightConeVerts[17] = cBot; lightConeVerts[18] = 1f; lightConeVerts[19] = 1f;
        batch.draw(assets.whitePixel, lightConeVerts, 0, 20);
    }

    private void renderModeSelectModal() {
        drawGbaDim(0.76f);
        drawArcadePanel(150, 100, 600, 325, new Color(0.08f, 0.13f, 0.21f, 0.98f), new Color(1.0f, 0.82f, 0.22f, 1f));
        drawCenteredText(assets.fontLarge, "SELECT GAME MODE", 450, 142, Color.GOLD);

        boolean confirming = (modeSelectChosen != -1);
        boolean selS = (modeSelectChosen == 0);
        boolean selC = (modeSelectChosen == 1);
        boolean hovS = !confirming && (isHovered(btnModeSingle) || (uiNavActive && sameRect(uiNavTarget, btnModeSingle)));
        boolean hovC = !confirming && (isHovered(btnModeCoop) || (uiNavActive && sameRect(uiNavTarget, btnModeCoop)));

        float elapsed = confirming ? (MODE_SELECT_CONFIRM_DUR - Math.max(0f, modeSelectConfirmTimer)) : 0f;
        float hopT1 = Math.min(1f, elapsed / (MODE_SELECT_CONFIRM_DUR * 0.88f));
        float hopT2 = Math.max(0f, Math.min(1f, (elapsed - 0.07f) / (MODE_SELECT_CONFIRM_DUR * 0.84f)));
        float jumpS  = selS ? (float) Math.abs(Math.sin(hopT1 * Math.PI * 2.0)) * 12.5f : 0f;
        float jumpC1 = selC ? (float) Math.abs(Math.sin(hopT1 * Math.PI * 2.0)) * 12.5f : 0f;
        float jumpC2 = selC ? (float) Math.abs(Math.sin(hopT2 * Math.PI * 2.0)) * 12.5f : 0f;
        float flashWave = confirming ? (0.5f + 0.5f * (float) Math.cos(elapsed * 32f)) : 0f;

        // Singleplayer Card (Electric Azure)
        activeUiButtons.add(btnModeSingle);
        Color singleBg = selS
                ? new Color(0.22f + 0.44f * flashWave, 0.64f + 0.28f * flashWave, 0.96f, 1f)
                : (hovS ? new Color(0.18f, 0.56f, 0.90f, 1f)
                : (selC ? new Color(0.08f, 0.22f, 0.36f, 1f) : new Color(0.12f, 0.36f, 0.62f, 1f)));
        Color singleBorder = (selS || hovS) ? getShinyGoldBorder() : new Color(0.32f, 0.86f, 1.0f, 1f);
        drawArcadePanel(btnModeSingle.x, btnModeSingle.y, btnModeSingle.width, btnModeSingle.height, singleBg, singleBorder);
        if (hovS || selS) {
            drawButtonGlint(btnModeSingle.x, btnModeSingle.y, btnModeSingle.width, btnModeSingle.height);
        }
        if (selS) {
            drawBox(btnModeSingle.x + 2f, btnModeSingle.y + 2f, btnModeSingle.width - 4f, btnModeSingle.height - 4f,
                    new Color(1.0f, 0.97f, 0.82f, 0.28f * flashWave), Color.CLEAR);
        }
        drawPlayerAvatar(controller.getPlayer(), btnModeSingle.x + 120f, btnModeSingle.y + 62f, 1.2f,
                selS ? (menuAnimTick * 1.35f) : (hovS ? menuAnimTick : 0f), Direction.DOWN, jumpS);
        drawCenteredText(assets.fontMedium, "SINGLEPLAYER", btnModeSingle.x + 120f, btnModeSingle.y + 106f, Color.WHITE);
        drawCenteredText(assets.fontSmall, "Solo Operator", btnModeSingle.x + 120f, btnModeSingle.y + 128f,
                (hovS || selS) ? new Color(0.86f, 0.98f, 1.0f, 1f) : new Color(0.68f, 0.88f, 0.98f, 1f));

        // 2P Co-Op Card (Vibrant Sunset Coral-Orange)
        activeUiButtons.add(btnModeCoop);
        Color coopBg = selC
                ? new Color(1.0f, 0.52f + 0.36f * flashWave, 0.20f + 0.45f * flashWave, 1f)
                : (hovC ? new Color(0.94f, 0.46f, 0.18f, 1f)
                : (selS ? new Color(0.40f, 0.18f, 0.10f, 1f) : new Color(0.74f, 0.33f, 0.14f, 1f)));
        Color coopBorder = (selC || hovC) ? getShinyGoldBorder() : new Color(1.0f, 0.74f, 0.28f, 1f);
        drawArcadePanel(btnModeCoop.x, btnModeCoop.y, btnModeCoop.width, btnModeCoop.height, coopBg, coopBorder);
        if (hovC || selC) {
            drawButtonGlint(btnModeCoop.x, btnModeCoop.y, btnModeCoop.width, btnModeCoop.height);
        }
        if (selC) {
            drawBox(btnModeCoop.x + 2f, btnModeCoop.y + 2f, btnModeCoop.width - 4f, btnModeCoop.height - 4f,
                    new Color(1.0f, 0.97f, 0.82f, 0.28f * flashWave), Color.CLEAR);
        }
        drawPlayerAvatar(controller.getPlayer(), btnModeCoop.x + 88f, btnModeCoop.y + 62f, 1.15f,
                selC ? (menuAnimTick * 1.35f) : (hovC ? menuAnimTick : 0f), Direction.DOWN, jumpC1);
        drawPlayerAvatar(controller.getPlayer2(), btnModeCoop.x + 152f, btnModeCoop.y + 62f, 1.15f,
                selC ? (menuAnimTick * 1.35f + 1.5f) : (hovC ? (menuAnimTick + 1.5f) : 0f), Direction.DOWN, jumpC2);
        drawCenteredText(assets.fontMedium, "CO-OP", btnModeCoop.x + 120f, btnModeCoop.y + 106f, Color.WHITE);
        drawCenteredText(assets.fontSmall, "Keyboard + Controller", btnModeCoop.x + 120f, btnModeCoop.y + 128f,
                (hovC || selC) ? new Color(1.0f, 0.96f, 0.78f, 1f) : new Color(1.0f, 0.86f, 0.56f, 1f));

        boolean prevModeSuppress = suppressHover;
        if (confirming) suppressHover = true;
        drawArcadeButton(btnModeBack, "BACK", new Color(0.24f, 0.33f, 0.44f, 1f));
        suppressHover = prevModeSuppress;
    }

    private void drawOvercookedMenuOption(Rectangle rect, String label, Texture icon, int iconAnimType) {
        activeUiButtons.add(rect);
        boolean hovered = isHovered(rect);
        Color goldBorder = getShinyGoldBorder();
        Color bg = hovered ? new Color(1.0f, 0.80f, 0.16f, 1f) : new Color(0.70f, 0.74f, 0.80f, 1f);
        Color border = hovered ? goldBorder : new Color(0.28f, 0.32f, 0.38f, 1f);
        Color textCol = hovered ? new Color(0.10f, 0.11f, 0.14f, 1f) : new Color(0.14f, 0.16f, 0.20f, 1f);

        drawSpriteButton(rect.x, rect.y, rect.width, rect.height, bg, border, hovered);
        if (hovered) {
            drawSelectionCorners(rect.x - 3f, rect.y - 3f, rect.width + 6f, rect.height + 6f, goldBorder);
        }

        if (icon != null) {
            float ix = rect.x + 14f;
            float iy = rect.y + (rect.height - 24f) / 2f;
            if (iconAnimType == 0) {
                drawSpriteTopDown(icon, ix + playIconOffsetX, iy, 24f, 24f, Color.WHITE, false);
            } else if (iconAnimType == 1) {
                float gdxY = V_HEIGHT - iy - 24f;
                batch.setColor(Color.WHITE);
                batch.draw(icon, ix, gdxY, 12f, 12f, 24f, 24f, 1f, 1f, optionsGearAngle,
                        0, 0, icon.getWidth(), icon.getHeight(), false, false);
            } else if (iconAnimType == 3) {
                float gdxY = V_HEIGHT - (iy + savesIconOffsetY) - 24f;
                batch.setColor(Color.WHITE);
                batch.draw(icon, ix, gdxY, 12f, 12f, 24f, 24f, 1f, 1f, savesIconTilt,
                        0, 0, icon.getWidth(), icon.getHeight(), false, false);
            } else {
                drawSpriteTopDown(icon, ix + exitIconOffsetX, iy, 24f, 24f, Color.WHITE, false);
            }
        }

        // Crisp single-pass larger label cleanly centered on the button
        float targetScale = 1.60f;
        assets.fontMedium.getData().setScale(targetScale);
        glyphLayout.setText(assets.fontMedium, label);
        float maxTextW = rect.width - 84f;
        if (glyphLayout.width > maxTextW) {
            assets.fontMedium.getData().setScale(targetScale * (maxTextW / glyphLayout.width));
            glyphLayout.setText(assets.fontMedium, label);
        }
        float textX = rect.x + (rect.width - glyphLayout.width) / 2f;
        float textY = V_HEIGHT - (rect.y + rect.height / 2f - 1f) + (glyphLayout.height / 2f);
        assets.fontMedium.setColor(textCol);
        assets.fontMedium.draw(batch, label, textX, textY);
        assets.fontMedium.getData().setScale(1.35f);
    }

    private void renderPauseModal() {
        drawGbaDim(0.72f);
        drawArcadePanel(250, 85, 400, 345, new Color(0.08f, 0.13f, 0.21f, 0.98f), new Color(1.0f, 0.82f, 0.22f, 1f));
        drawCenteredText(assets.fontLarge, "GAME PAUSED", 450, 122, Color.GOLD);

        Color utilBg = new Color(0.24f, 0.36f, 0.50f, 1f);
        drawArcadeButton(btnPauseResume,  "RESUME",  new Color(0.14f, 0.82f, 0.50f, 1f));
        drawArcadeButton(btnPauseRestart, "RESTART", utilBg);
        drawArcadeButton(btnPauseSaves,   "SAVES",   utilBg);
        drawArcadeButton(btnPauseOptions, "OPTIONS", utilBg);
        drawArcadeButton(btnPauseMenu,    "EXIT",    new Color(0.68f, 0.22f, 0.24f, 1f));
    }

    private void showSaveSlotStatus(String msg, Color col) {
        saveSlotStatusMsg = msg;
        saveSlotStatusCol = col;
        saveSlotStatusTimer = 4.0f;
    }

    private void openSaveExportDialog(int slot) {
        if (fileDialogOpen) return;
        fileDialogOpen = true;
        javax.swing.SwingUtilities.invokeLater(() -> {
            javax.swing.JFrame owner = null;
            try {
                javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName());
            } catch (Throwable ignored) {}
            try {
                owner = new javax.swing.JFrame();
                owner.setUndecorated(true);
                owner.setAlwaysOnTop(true);
                owner.setLocationRelativeTo(null);
                owner.setVisible(true);

                java.io.File savesDir = SaveManager.getDocumentsSavesDir();
                javax.swing.JFileChooser chooser = new javax.swing.JFileChooser(savesDir);
                chooser.setDialogTitle("Export Save Slot " + slot);
                chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                        "Scrapyard Save Files (*.scysave, *.properties)", "scysave", "properties"));
                chooser.setSelectedFile(new java.io.File(savesDir, "scrapyard_slot_" + slot + ".scysave"));

                if (chooser.showSaveDialog(owner) == javax.swing.JFileChooser.APPROVE_OPTION) {
                    java.io.File outFile = chooser.getSelectedFile();
                    String low = outFile.getName().toLowerCase(java.util.Locale.ROOT);
                    if (!low.endsWith(".scysave") && !low.endsWith(".properties")) {
                        outFile = new java.io.File(outFile.getParentFile(), outFile.getName() + ".scysave");
                    }
                    boolean ok = SaveManager.exportSlotToFile(slot, outFile);
                    final String finalName = outFile.getName();
                    Gdx.app.postRunnable(() -> {
                        if (ok) {
                            playSfx(assets.sfxSuccess, 1.15f);
                            showSaveSlotStatus("Exported Slot " + slot + " to " + finalName + "!", Color.GREEN);
                        } else {
                            playSfx(assets.sfxError, 1.0f);
                            showSaveSlotStatus("Failed to export Slot " + slot + ".", Color.SCARLET);
                        }
                    });
                }
            } catch (Throwable ex) {
                Gdx.app.postRunnable(() -> showSaveSlotStatus("Could not open file dialog.", Color.SCARLET));
            } finally {
                if (owner != null) owner.dispose();
                fileDialogOpen = false;
            }
        });
    }

    private void openSaveImportDialog(int targetSlot) {
        if (fileDialogOpen) return;
        fileDialogOpen = true;
        javax.swing.SwingUtilities.invokeLater(() -> {
            javax.swing.JFrame owner = null;
            try {
                javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName());
            } catch (Throwable ignored) {}
            try {
                owner = new javax.swing.JFrame();
                owner.setUndecorated(true);
                owner.setAlwaysOnTop(true);
                owner.setLocationRelativeTo(null);
                owner.setVisible(true);

                javax.swing.JFileChooser chooser = new javax.swing.JFileChooser(SaveManager.getDocumentsSavesDir());
                chooser.setDialogTitle("Import Save into Slot " + targetSlot);
                chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                        "Scrapyard Save Files (*.scysave, *.properties)", "scysave", "properties"));

                if (chooser.showOpenDialog(owner) == javax.swing.JFileChooser.APPROVE_OPTION) {
                    java.io.File inFile = chooser.getSelectedFile();
                    Gdx.app.postRunnable(() -> {
                        if (SaveManager.importSlotFromFile(targetSlot, inFile, controller)) {
                            snapMapAvatarToNode(Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex()));
                            gameOverSoundPlayed = false;
                            pendingNewSave = false;
                            playSfx(assets.sfxSuccess, 1.15f);
                            showSaveSlotStatus("Imported " + inFile.getName() + " into Slot " + targetSlot + "!", Color.GREEN);
                        } else {
                            playSfx(assets.sfxError, 1.0f);
                            showSaveSlotStatus("Invalid Scrapyard save file!", Color.SCARLET);
                        }
                    });
                }
            } catch (Throwable ex) {
                Gdx.app.postRunnable(() -> showSaveSlotStatus("Could not open file dialog.", Color.SCARLET));
            } finally {
                if (owner != null) owner.dispose();
                fileDialogOpen = false;
            }
        });
    }

    private void renderSaveSlotsModal() {
        drawGbaDim(0.76f);
        drawArcadePanel(85, 45, 730, 435, new Color(0.10f, 0.15f, 0.22f, 0.98f), Color.GOLD);
        drawCenteredText(assets.fontLarge, "SELECT SAVE SLOT", 450, 82, Color.GOLD);

        boolean prevSaveSuppress = suppressHover;
        if (pendingConfirmAction != ConfirmAction.NONE) suppressHover = true;
        for (int slot = 1; slot <= 5; slot++) {
            float rowY = 118 + (slot - 1) * 58;
            boolean exists = SaveManager.slotExists(slot);
            boolean isCurrent = (slot == SaveManager.getActiveSlot()) && exists;
            drawArcadePanel(105, rowY, 695, 50, isCurrent ? new Color(0.16f, 0.28f, 0.40f, 1f) : new Color(0.14f, 0.18f, 0.24f, 1f), isCurrent ? Color.CYAN : Color.GRAY);

            String summary = SaveManager.getSlotSummary(slot);
            int splitIdx = summary.indexOf("  |  ");
            if (splitIdx != -1) {
                String topLine = summary.substring(0, splitIdx);
                String statsLine = summary.substring(splitIdx + 5);
                assets.fontSmall.setColor(isCurrent ? Color.YELLOW : Color.WHITE);
                assets.fontSmall.draw(batch, topLine, 122, V_HEIGHT - (rowY + 9));

                glyphLayout.setText(assets.fontSmall, statsLine);
                float maxStatsW = 320f;
                float fitScale = (glyphLayout.width > maxStatsW) ? (maxStatsW / glyphLayout.width) : 1.0f;
                assets.fontSmall.getData().setScale(fitScale);
                assets.fontSmall.setColor(isCurrent ? new Color(1f, 0.95f, 0.65f, 1f) : Color.LIGHT_GRAY);
                assets.fontSmall.draw(batch, statsLine, 122, V_HEIGHT - (rowY + 28));
                assets.fontSmall.getData().setScale(1.0f);
            } else {
                assets.fontSmall.setColor(isCurrent ? Color.YELLOW : (exists ? Color.WHITE : Color.LIGHT_GRAY));
                assets.fontSmall.draw(batch, summary, 122, V_HEIGHT - (rowY + 19));
            }

            if (!exists) {
                drawArcadeButton(new Rectangle(486, rowY + 6, 156, 38), "+ NEW SAVE",  new Color(0.14f, 0.82f, 0.50f, 1f));
                drawArcadeButton(new Rectangle(648, rowY + 6, 143, 38), "IMPORT FILE", new Color(0.24f, 0.36f, 0.50f, 1f));
            } else {
                drawArcadeButton(new Rectangle(452, rowY + 6, 72, 38), "LOAD",   new Color(0.14f, 0.82f, 0.50f, 1f));
                drawArcadeButton(new Rectangle(529, rowY + 6, 72, 38), "SAVE",   new Color(0.24f, 0.36f, 0.50f, 1f));
                drawArcadeButton(new Rectangle(606, rowY + 6, 96, 38), "EXPORT", new Color(0.18f, 0.52f, 0.66f, 1f));
                drawArcadeButton(new Rectangle(707, rowY + 6, 84, 38), "DELETE", new Color(0.68f, 0.22f, 0.24f, 1f));
            }
        }

        if (saveSlotStatusTimer > 0f && !saveSlotStatusMsg.isEmpty()) {
            drawCenteredText(assets.fontSmall, saveSlotStatusMsg, 450, 412, saveSlotStatusCol);
        }

        drawArcadeButton(new Rectangle(310, 425, 280, 42), "BACK", new Color(0.24f, 0.36f, 0.50f, 1f));

        suppressHover = prevSaveSuppress;
        if (pendingConfirmAction != ConfirmAction.NONE) {
            endUiPopTransform();
            activeUiButtons.clear();
            beginUiPopTransform(subModalAnimProgress);
            drawGbaDim(0.72f);
            Color borderCol = switch (pendingConfirmAction) {
                case LOAD_SLOT -> Color.GREEN;
                case SAVE_OVERWRITE -> Color.CYAN;
                default -> Color.SCARLET;
            };
            boolean isSaveOverwrite = (pendingConfirmAction == ConfirmAction.SAVE_OVERWRITE);
            drawArcadePanel(220, isSaveOverwrite ? 146 : 165, 460, isSaveOverwrite ? 214 : 185,
                    new Color(0.09f, 0.13f, 0.18f, 0.98f), borderCol);

            String title = switch (pendingConfirmAction) {
                case LOAD_SLOT -> "LOAD SAVE SLOT " + pendingConfirmSlot + "?";
                case SAVE_OVERWRITE -> "OVERWRITE SAVE SLOT " + pendingConfirmSlot + "?";
                default -> "DELETE SAVE SLOT " + pendingConfirmSlot + "?";
            };
            String desc = switch (pendingConfirmAction) {
                case LOAD_SLOT -> "Unsaved progress in your current session will be lost.";
                case SAVE_OVERWRITE -> "Existing data in Slot " + pendingConfirmSlot + " will be overwritten.";
                default -> "Slot " + pendingConfirmSlot + " will be permanently deleted.";
            };
            String yesLabel = switch (pendingConfirmAction) {
                case LOAD_SLOT -> "YES, LOAD";
                case SAVE_OVERWRITE -> "YES, OVERWRITE";
                default -> "YES, DELETE";
            };

            drawCenteredText(assets.fontLarge, title, 450, isSaveOverwrite ? 184 : 205, borderCol);
            drawCenteredText(assets.fontSmall, desc, 450, isSaveOverwrite ? 218 : 245, Color.WHITE);

            if (isSaveOverwrite) {
                java.io.File linkedFile = SaveManager.getLinkedExportFile(pendingConfirmSlot);
                String targetName = (linkedFile != null)
                        ? linkedFile.getName()
                        : SaveManager.getDefaultExportFile(pendingConfirmSlot).getName();
                if (targetName.length() > 24) {
                    targetName = "..." + targetName.substring(targetName.length() - 21);
                }
                String syncLabel = (confirmSyncExternalFile ? "[X] UPDATE FILE: " : "[ ] UPDATE FILE: ") + targetName;
                drawArcadeButton(new Rectangle(246, 244, 408, 36), syncLabel,
                        confirmSyncExternalFile ? new Color(0.16f, 0.52f, 0.64f, 1f) : new Color(0.18f, 0.22f, 0.28f, 1f));
            }

            float btnY = isSaveOverwrite ? 296f : 285f;
            drawArcadeButton(new Rectangle(265, btnY, 175, 42), yesLabel, new Color(0.18f, 0.75f, 0.42f, 1f));
            drawArcadeButton(new Rectangle(460, btnY, 175, 42), "CANCEL", new Color(0.75f, 0.22f, 0.18f, 1f));
            endUiPopTransform();
        }
    }

    private void renderOptionsModal() {
        drawGbaDim(0.72f);
        drawArcadePanel(195, 52, 510, 426, new Color(0.08f, 0.13f, 0.21f, 0.98f), new Color(1.0f, 0.82f, 0.22f, 1f));

        drawCenteredText(assets.fontLarge, "OPTIONS", 450, 86, Color.GOLD);

        activeUiButtons.add(sliderBgmBar);
        drawCenteredText(assets.fontMedium, "BGM Music Volume: " + Math.round(bgmVolume * 100f) + "%", 450, 118, Color.WHITE);
        drawSpriteProgressBar(sliderBgmBar.x, sliderBgmBar.y, sliderBgmBar.width, sliderBgmBar.height, bgmVolume, new Color(0.14f, 0.82f, 0.50f, 1f));

        activeUiButtons.add(sliderSfxBar);
        drawCenteredText(assets.fontMedium, "Sound Effects (SFX): " + Math.round(sfxVolume * 100f) + "%", 450, 170, Color.WHITE);
        drawSpriteProgressBar(sliderSfxBar.x, sliderSfxBar.y, sliderSfxBar.width, sliderSfxBar.height, sfxVolume, new Color(0.24f, 0.64f, 0.92f, 1f));

        Color toggleOnBg  = new Color(0.18f, 0.52f, 0.66f, 1f);
        Color toggleOffBg = new Color(0.18f, 0.25f, 0.34f, 1f);
        Color utilBg      = new Color(0.24f, 0.36f, 0.50f, 1f);

        String aimLabel = !mouseAimEnabled
                ? "P1 AIM: KEYBOARD / STICK (OFF)"
                : (controller.isCoopMode()
                ? "P1 AIM: MOUSE (AUTO-OFF: CO-OP)"
                : (controls.isControllerControlling(0) ? "P1 AIM: MOUSE (AUTO-OFF: PAD)" : "P1 AIM: MOUSE CURSOR (ON)"));
        drawArcadeButton(btnToggleAim, aimLabel, isEffectiveMouseAim() ? toggleOnBg : toggleOffBg);

        String fullLabel = borderlessFullscreen ? "DISPLAY: BORDERLESS FULLSCREEN (ON)" : "DISPLAY: WINDOWED 900x520 (OFF)";
        drawArcadeButton(btnToggleFull, fullLabel, borderlessFullscreen ? toggleOnBg : toggleOffBg);

        drawArcadeButton(btnOpenControls, "CONTROLS", utilBg);

        drawArcadeButton(new Rectangle(280, 350, 160, 38), "MUTE AUDIO", new Color(0.68f, 0.22f, 0.24f, 1f));
        drawArcadeButton(new Rectangle(460, 350, 160, 38), "RESET AUDIO", utilBg);
        drawArcadeButton(new Rectangle(310, 412, 280, 44), "SAVE & RETURN", new Color(0.14f, 0.82f, 0.50f, 1f));
    }

    private void renderControlsScreen() {
        drawGbaDim(0.82f);
        drawArcadePanel(24, 16, 852, 488, new Color(0.08f, 0.12f, 0.18f, 0.98f), Color.CYAN);
        drawCenteredText(assets.fontLarge, "CONTROLS", 450, 40, Color.GOLD);

        // Top 2 Columns: Player 1 (Left, Cyan) & Player 2 (Right, Orange) Action Slots
        ControlConfig.Action[] actions = ControlConfig.Action.values();
        for (int i = 0; i < actions.length; i++) {
            ControlConfig.Action act = actions[i];
            float colX = (i < 6) ? 42f : 462f;
            float rowY = 60f + (i % 6) * 22f;
            Rectangle r = new Rectangle(colX, rowY, 396f, 20f);
            activeUiButtons.add(r);

            boolean selected = (act == selectedBindAction);
            boolean hov = isHovered(r);
            Color accent = (act.playerIdx == 0) ? Color.CYAN : Color.ORANGE;
            Color bg = selected
                    ? new Color(0.22f, 0.30f, 0.14f, 1f)
                    : (hov ? new Color(0.16f, 0.22f, 0.30f, 1f) : new Color(0.11f, 0.15f, 0.21f, 1f));
            drawBox(r.x, r.y, r.width, r.height, bg, selected ? Color.YELLOW : accent);

            assets.fontSmall.setColor(selected ? Color.YELLOW : Color.WHITE);
            assets.fontSmall.draw(batch, act.label, r.x + 8f, V_HEIGHT - (r.y + 4f));

            String keyTag = (selected && awaitingKeyRebind) ? "[ PRESS KEY... ]" : "[ " + controls.getKeyName(act) + " ]";
            drawCenteredText(assets.fontSmall, keyTag, r.x + r.width - 66f, r.y + 10f,
                    (selected && awaitingKeyRebind) ? Color.YELLOW : accent);
        }

        // Rebind Instruction Strip
        String prompt = awaitingKeyRebind
                ? "LISTENING FOR " + selectedBindAction.label.toUpperCase() + " -- Press any physical key or click a key below! [ESC: Cancel]"
                : "Click any action above, then press a physical key (or click the visual keyboard) to assign it.";
        drawCenteredText(assets.fontSmall, prompt, 450, 208, awaitingKeyRebind ? Color.YELLOW : Color.LIGHT_GRAY);

        // Comprehensive Interactive Visual Keyboard
        int selKeycode = controls.getKey(selectedBindAction);
        for (VisualKey vk : visualKeys) {
            activeUiButtons.add(vk.rect);
            boolean hov = isHovered(vk.rect);
            boolean physPressed = Gdx.input.isKeyPressed(vk.keycode);
            ControlConfig.Action boundAct = controls.findActionForKey(vk.keycode);
            boolean isSelectedKey = (vk.keycode == selKeycode);

            Color fill;
            if (physPressed) {
                fill = new Color(0.20f, 0.82f, 0.44f, 1f);
            } else if (boundAct != null) {
                fill = (boundAct.playerIdx == 0)
                        ? new Color(0.12f, 0.48f, 0.66f, 1f)
                        : new Color(0.76f, 0.40f, 0.12f, 1f);
            } else {
                fill = hov ? new Color(0.24f, 0.30f, 0.38f, 1f) : new Color(0.13f, 0.17f, 0.23f, 1f);
            }
            Color border = isSelectedKey ? Color.YELLOW : (hov ? Color.WHITE : new Color(0.40f, 0.48f, 0.56f, 1f));
            drawBox(vk.rect.x, vk.rect.y, vk.rect.width, vk.rect.height, fill, border);
            drawCenteredText(assets.fontSmall, vk.label,
                    vk.rect.x + vk.rect.width / 2f, vk.rect.y + vk.rect.height / 2f,
                    isSelectedKey ? Color.YELLOW : Color.WHITE);
        }

        // PS5 DualSense Legend Box (Above Arrow Keys)
        drawArcadePanel(676, 228, 182, 86, new Color(0.10f, 0.14f, 0.22f, 1f), new Color(0.35f, 0.62f, 0.98f, 1f));
        drawCenteredText(assets.fontSmall, "PS5 DUALSENSE", 767, 241, Color.CYAN);
        drawCenteredText(assets.fontSmall, "L: Move | R: Aim", 767, 258, Color.WHITE);
        drawCenteredText(assets.fontSmall, "X/Sq/R1-R3: Act", 767, 273, Color.YELLOW);
        drawCenteredText(assets.fontSmall, "Tri/O/L1-L3: Dash", 767, 288, Color.GREEN);
        drawCenteredText(assets.fontSmall, "Pad: UI | O: ESC", 767, 303, Color.CYAN);

        // Live Controller Status Strip
        String padStatus = controls.getControllerStatusText();
        Color padCol = padStatus.startsWith("NO ") ? Color.LIGHT_GRAY : Color.GREEN;
        drawBox(42, 396, 816, 26, new Color(0.05f, 0.08f, 0.12f, 1f), padCol);
        drawCenteredText(assets.fontSmall, padStatus, 450, 409, padCol);

        // Footer Controls
        drawArcadeButton(btnCtrlPadAssign, controls.getPadAssign().label, new Color(0.22f, 0.46f, 0.78f, 1f));
        drawArcadeButton(btnCtrlReset, "RESET DEFAULTS", new Color(0.75f, 0.28f, 0.20f, 1f));
        drawArcadeButton(btnCtrlBack, "SAVE & BACK", new Color(0.18f, 0.76f, 0.42f, 1f));
    }

    private void renderCustomizeScreen() {
        drawTiledFloor();
        beginUiPopTransform(uiAnimProgress);
        boolean isP2 = (customizePlayerIdx == 1);
        Color accent = isP2 ? Color.ORANGE : Color.CYAN;
        drawArcadePanel(80, 42, 740, 440, new Color(0.10f, 0.15f, 0.22f, 0.96f), accent);

        String title = controller.isCoopMode()
                ? (isP2 ? "CUSTOMIZE PLAYER 2" : "CUSTOMIZE PLAYER 1")
                : "CUSTOMIZE OPERATOR";
        drawCenteredText(assets.fontLarge, title, 450, 76, isP2 ? Color.ORANGE : Color.YELLOW);

        boolean prevCustSuppress = suppressHover;
        if (customizeExitConfirmOpen || hexModalSlot != null) suppressHover = true;

        if (controller.isCoopMode()) {
            drawArcadeButton(new Rectangle(354, 100, 214, 28), "PLAYER 1",
                    !isP2 ? new Color(0.16f, 0.65f, 0.82f, 1f) : new Color(0.22f, 0.26f, 0.32f, 1f));
            drawArcadeButton(new Rectangle(580, 100, 214, 28), "PLAYER 2",
                    isP2 ? new Color(0.88f, 0.50f, 0.12f, 1f) : new Color(0.22f, 0.26f, 0.32f, 1f));
        }

        Player target = isP2 ? controller.getPlayer2() : controller.getPlayer();
        OperatorCosmetics cos = target.getCosmetics();

        // Left Live Preview Stage + Turn Controls
        drawArcadePanel(104, 100, 232, 308, new Color(0.14f, 0.20f, 0.27f, 1f), accent);
        if (controller.isCoopMode()) {
            drawCenteredText(assets.fontMedium, isP2 ? "PLAYER 2" : "PLAYER 1", 220, 122, accent);
        }
        Direction previewDir = PREVIEW_DIRS[customizePreviewDirIdx];
        drawPlayerAvatar(target, 220, 260, 2.25f, menuAnimTick, previewDir, 0f);
        drawArcadeButton(new Rectangle(116, 370, 48, 28), "<", new Color(0.22f, 0.30f, 0.40f, 1f));
        drawCenteredText(assets.fontSmall, previewDir.name(), 220, 384, Color.LIGHT_GRAY);
        drawArcadeButton(new Rectangle(276, 370, 48, 28), ">", new Color(0.22f, 0.30f, 0.40f, 1f));

        // 2-Column 12-Trait Customization Grid
        hoveredColorSwatchRect = null;
        drawCosmeticButton(new Rectangle(354, 136, 214, 36), "Body: " + cos.getBodyTypeLabel(), null);
        drawCosmeticButton(new Rectangle(580, 136, 214, 36), "Skin Tone", toGdxColor(cos.getSkinColor()));

        drawCosmeticButton(new Rectangle(354, 178, 214, 36), "Hair: " + cos.getHairStyleLabel(), null);
        drawCosmeticButton(new Rectangle(580, 178, 214, 36), "Hair Color", toGdxColor(cos.getHairColor()));

        drawCosmeticButton(new Rectangle(354, 220, 214, 36), "Eye Color", toGdxColor(cos.getEyeColor()));
        drawCosmeticButton(new Rectangle(580, 220, 214, 36), "Face: " + cos.getFaceFeatureLabel(), null);

        drawCosmeticButton(new Rectangle(354, 262, 214, 36), "Hat: " + cos.getHatStyleLabel(), null);
        drawCosmeticButton(new Rectangle(580, 262, 214, 36), "Hat Color", toGdxColor(cos.getHardhatColor()));

        drawCosmeticButton(new Rectangle(354, 304, 214, 36), "Suit: " + cos.getSuitStyleLabel(), null);
        drawCosmeticButton(new Rectangle(580, 304, 214, 36), "Suit Color", toGdxColor(cos.getSuitColor()));

        drawCosmeticButton(new Rectangle(354, 346, 214, 36), "Eyewear: " + cos.getVisorStyle(), null);
        drawCosmeticButton(new Rectangle(580, 346, 214, 36), "Pants Color", toGdxColor(cos.getBootColor()));

        drawArcadeButton(new Rectangle(104, 420, 232, 44), "RANDOMIZE", new Color(0.56f, 0.30f, 0.72f, 1f));
        String saveLabel = customizeOnboardingFlow ? "SAVE & CONTINUE >>" : "SAVE";
        drawArcadeButton(new Rectangle(354, 420, 268, 44), saveLabel, new Color(0.18f, 0.80f, 0.44f, 1f));
        drawArcadeButton(new Rectangle(632, 420, 162, 44), "EXIT", new Color(0.78f, 0.24f, 0.20f, 1f));

        // Floating hover tooltip when pointing at any color swatch box
        if (hoveredColorSwatchRect != null && !customizeExitConfirmOpen && hexModalSlot == null) {
            String tip = "Enter Color Code";
            glyphLayout.setText(assets.fontSmall, tip);
            float tipW = glyphLayout.width + 16f;
            float tipH = 22f;
            float tipX = Math.max(92f, Math.min(808f - tipW,
                    hoveredColorSwatchRect.x + hoveredColorSwatchRect.width / 2f - tipW / 2f));
            float tipY = hoveredColorSwatchRect.y - tipH - 6f;
            drawArcadePanel(tipX, tipY, tipW, tipH, new Color(0.06f, 0.09f, 0.14f, 0.98f), Color.YELLOW);
            drawCenteredText(assets.fontSmall, tip, tipX + tipW / 2f, tipY + tipH / 2f, Color.YELLOW);
        }
        endUiPopTransform();

        suppressHover = prevCustSuppress;
        if (hexModalSlot != null) {
            activeUiButtons.clear();
            beginUiPopTransform(subModalAnimProgress);
            drawGbaDim(0.76f);
            drawArcadePanel(225, 145, 450, 224, new Color(0.10f, 0.14f, 0.20f, 0.98f), Color.CYAN);

            drawCenteredText(assets.fontLarge, "HEX COLOR CODE", 450, 178, Color.GOLD);
            drawCenteredText(assets.fontSmall, hexModalSlot.label + "  (Ctrl+A / Ctrl+C / Ctrl+V supported)", 450, 206, Color.LIGHT_GRAY);

            // Live preview box + hex input field
            java.awt.Color parsed = OperatorCosmetics.parseHexColor(hexInputBuffer);
            Color previewCol = (parsed != null) ? toGdxColor(parsed) : toGdxColor(cos.getColor(hexModalSlot));
            drawBox(262, 226, 44, 44, previewCol, (parsed != null) ? Color.YELLOW : Color.GRAY);

            drawArcadePanel(rectHexInputBox.x, rectHexInputBox.y, rectHexInputBox.width, rectHexInputBox.height,
                    new Color(0.05f, 0.08f, 0.12f, 1f),
                    hexInputError.isEmpty() ? Color.CYAN : Color.SCARLET);

            // Highlight selected characters behind the text
            if (hexSelAnchor != hexCursor && !hexInputBuffer.isEmpty()) {
                int sMin = Math.min(hexSelAnchor, hexCursor);
                int sMax = Math.max(hexSelAnchor, hexCursor);
                float selX1 = getHexXForIndex(sMin) - 1f;
                float selX2 = getHexXForIndex(sMax) - 1f;
                drawBox(selX1, rectHexInputBox.y + 8f, Math.max(2f, selX2 - selX1), 28f,
                        new Color(0.16f, 0.56f, 0.88f, 0.72f), Color.CLEAR);
            }

            drawCenteredText(assets.fontLarge, "#" + hexInputBuffer,
                    rectHexInputBox.x + rectHexInputBox.width / 2f,
                    rectHexInputBox.y + rectHexInputBox.height / 2f, Color.WHITE);

            // Blinking vertical caret when no selection is active
            boolean cursorOn = ((int) (menuAnimTick * 0.45f) % 2) == 0;
            if (hexSelAnchor == hexCursor && cursorOn) {
                float caretX = getHexXForIndex(hexCursor) - 1f;
                drawBox(caretX, rectHexInputBox.y + 8f, 2f, 28f, Color.YELLOW, Color.CLEAR);
            }

            String statusTxt = !hexInputError.isEmpty()
                    ? hexInputError
                    : (!hexInputStatus.isEmpty()
                    ? hexInputStatus
                    : (parsed != null ? "Valid hex color! Press ENTER or click APPLY." : "Enter 3 or 6 hex digits (0-9, A-F)."));
            Color statusCol = !hexInputError.isEmpty()
                    ? Color.SCARLET
                    : (!hexInputStatus.isEmpty() ? Color.CYAN : (parsed != null ? Color.GREEN : Color.GRAY));
            drawCenteredText(assets.fontSmall, statusTxt, 450, 286, statusCol);

            drawArcadeButton(new Rectangle(248, 306, 130, 42), "APPLY",  new Color(0.18f, 0.80f, 0.44f, 1f));
            drawArcadeButton(new Rectangle(388, 306, 124, 42), "CLEAR",  new Color(0.32f, 0.38f, 0.46f, 1f));
            drawArcadeButton(new Rectangle(522, 306, 130, 42), "CANCEL", new Color(0.78f, 0.24f, 0.20f, 1f));
            endUiPopTransform();
        } else if (customizeExitConfirmOpen) {
            activeUiButtons.clear();
            beginUiPopTransform(subModalAnimProgress);
            drawGbaDim(0.76f);
            drawArcadePanel(200, 155, 500, 195, new Color(0.10f, 0.14f, 0.19f, 0.98f), Color.SCARLET);
            drawCenteredText(assets.fontLarge, "EXIT WITHOUT SAVING?", 450, 198, Color.SCARLET);
            drawCenteredText(assets.fontSmall, "Unsaved customization changes will be discarded.", 450, 242, Color.WHITE);

            drawArcadeButton(new Rectangle(255, 285, 185, 44), "YES, EXIT", new Color(0.85f, 0.25f, 0.18f, 1f));
            drawArcadeButton(new Rectangle(460, 285, 185, 44), "CANCEL", new Color(0.30f, 0.36f, 0.42f, 1f));
            endUiPopTransform();
        }
    }

    private Rectangle getCosmeticSwatchRect(Rectangle btnRect) {
        return new Rectangle(btnRect.x + 10f, btnRect.y + (btnRect.height - 20f) / 2f, 20f, 20f);
    }

    private void openHexColorModal(OperatorCosmetics.ColorSlot slot, OperatorCosmetics cos) {
        hexModalSlot = slot;
        hexInputBuffer = OperatorCosmetics.toHexString(cos.getColor(slot));
        hexSelAnchor = 0;
        hexCursor = hexInputBuffer.length();
        hexDraggingSelect = false;
        hexInputError = "";
        hexInputStatus = "";
    }

    private void deleteHexSelection() {
        int sMin = Math.min(hexSelAnchor, hexCursor);
        int sMax = Math.max(hexSelAnchor, hexCursor);
        if (sMax > sMin) {
            hexInputBuffer = hexInputBuffer.substring(0, sMin) + hexInputBuffer.substring(sMax);
            hexCursor = sMin;
            hexSelAnchor = sMin;
        }
    }

    private void insertHexChars(String chars, boolean isPaste) {
        if (chars == null || chars.isEmpty()) return;
        boolean hasSelection = (hexSelAnchor != hexCursor);
        if (hasSelection) {
            deleteHexSelection();
        } else if (isPaste && hexInputBuffer.length() + chars.length() > 6
                && (chars.length() == 6 || chars.length() == 3)) {
            hexInputBuffer = chars;
            hexCursor = hexInputBuffer.length();
            hexSelAnchor = hexCursor;
            hexInputError = "";
            return;
        }

        int room = 6 - hexInputBuffer.length();
        if (room <= 0) return;
        String toInsert = chars.length() > room ? chars.substring(0, room) : chars;
        hexInputBuffer = hexInputBuffer.substring(0, hexCursor) + toInsert + hexInputBuffer.substring(hexCursor);
        hexCursor += toInsert.length();
        hexSelAnchor = hexCursor;
        hexInputError = "";
        hexInputStatus = "";
    }

    private void copyHexSelection(boolean cut) {
        if (hexInputBuffer.isEmpty() || Gdx.app.getClipboard() == null) return;
        boolean hasSelection = (hexSelAnchor != hexCursor);
        int sMin = hasSelection ? Math.min(hexSelAnchor, hexCursor) : 0;
        int sMax = hasSelection ? Math.max(hexSelAnchor, hexCursor) : hexInputBuffer.length();
        String slice = hexInputBuffer.substring(sMin, sMax);
        if (slice.isEmpty()) return;

        boolean fullCode = (sMin == 0 && sMax == hexInputBuffer.length());
        String clipText = fullCode ? ("#" + slice) : slice;
        Gdx.app.getClipboard().setContents(clipText);

        if (cut) {
            hexInputBuffer = hexInputBuffer.substring(0, sMin) + hexInputBuffer.substring(sMax);
            hexCursor = sMin;
            hexSelAnchor = sMin;
            hexInputStatus = "Cut " + clipText + "!";
        } else {
            hexInputStatus = "Copied " + clipText + "!";
        }
        hexInputError = "";
        playSfx(assets.sfxClick, 1.15f);
    }

    private float getHexXForIndex(int idx) {
        String full = "#" + hexInputBuffer;
        glyphLayout.setText(assets.fontLarge, full);
        float startX = rectHexInputBox.x + (rectHexInputBox.width - glyphLayout.width) / 2f;
        float scaleX = assets.fontLarge.getScaleX();
        float x = startX;
        BitmapFont.Glyph hashGlyph = assets.fontLarge.getData().getGlyph('#');
        if (hashGlyph != null) x += hashGlyph.xadvance * scaleX;
        int clamped = Math.max(0, Math.min(hexInputBuffer.length(), idx));
        for (int i = 0; i < clamped; i++) {
            BitmapFont.Glyph g = assets.fontLarge.getData().getGlyph(hexInputBuffer.charAt(i));
            if (g != null) x += g.xadvance * scaleX;
        }
        return x;
    }

    private int getHexCharIndexAt(float screenX) {
        int bestIdx = 0;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i <= hexInputBuffer.length(); i++) {
            float d = Math.abs(screenX - getHexXForIndex(i));
            if (d < bestDist) {
                bestDist = d;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private void applyHexColorModal() {
        if (hexModalSlot == null) return;
        java.awt.Color parsed = OperatorCosmetics.parseHexColor(hexInputBuffer);
        if (parsed == null) {
            hexInputError = "Invalid hex code! Use 3 or 6 chars (0-9, A-F).";
            playSfx(assets.sfxError, 1.0f);
            return;
        }
        Player target = (customizePlayerIdx == 0) ? controller.getPlayer() : controller.getPlayer2();
        target.getCosmetics().setCustomColor(hexModalSlot, parsed);
        hexModalSlot = null;
        hexInputError = "";
        playSfx(assets.sfxSuccess, 1.15f);
    }

    private void drawCosmeticButton(Rectangle rect, String label, Color swatch) {
        activeUiButtons.add(rect);
        Rectangle swatchRect = (swatch != null) ? getCosmeticSwatchRect(rect) : null;
        if (swatchRect != null) {
            activeUiButtons.add(swatchRect);
        }
        boolean swatchHovered = (swatchRect != null) && isHovered(swatchRect);
        boolean hovered = isHovered(rect) && !swatchHovered;
        Color goldBorder = getShinyGoldBorder();
        Color fill = hovered ? new Color(0.22f, 0.34f, 0.48f, 1f) : new Color(0.14f, 0.20f, 0.28f, 1f);
        drawArcadePanel(rect.x, rect.y, rect.width, rect.height, fill, hovered ? goldBorder : new Color(0.55f, 0.72f, 0.85f, 1f));
        if (hovered) {
            drawButtonGlint(rect.x, rect.y, rect.width, rect.height);
        }
        if (swatch != null) {
            if (swatchHovered) {
                hoveredColorSwatchRect = swatchRect;
                drawBox(swatchRect.x - 1f, swatchRect.y - 1f, swatchRect.width + 2f, swatchRect.height + 2f, swatch, goldBorder);
            } else {
                drawBox(swatchRect.x, swatchRect.y, swatchRect.width, swatchRect.height, swatch, Color.WHITE);
            }
            drawCenteredText(assets.fontSmall, label, rect.x + 18f + (rect.width - 18f) / 2f, rect.y + rect.height / 2f, Color.WHITE);
        } else {
            drawCenteredText(assets.fontSmall, label, rect.x + rect.width / 2f, rect.y + rect.height / 2f, Color.WHITE);
        }
    }

    private boolean areAllShopUpgradesMaxed() {
        UpgradeShop s = controller.getShop();
        return s.getPurchasedBootsLevel() >= 10
                && s.getPurchasedStationLevel() >= 10
                && s.getPurchasedHopperLevel() >= 10
                && s.getPurchasedBotLevel() >= 10;
    }

    private void setAndrewShopSpeech(String msg, Color accent, boolean cheerHop) {
        shopBubbleText = msg;
        shopBubbleAccent = accent;
        shopBubbleReveal = 0f;
        if (cheerHop) shopAndrewJumpTimer = 0.42f;
    }

    private void initAndrewShopGreeting() {
        if (areAllShopUpgradesMaxed()) {
            setAndrewShopSpeech(
                    "Whoa, every single upgrade is maxed! Honestly, there's nothing left I can do for you. Go crush those shifts!",
                    Color.GOLD, true);
            return;
        }
        int credits = controller.getPlayer().getCredits();
        if (credits < 450) {
            setAndrewShopSpeech(
                    "Hey! Just browsing? Haul a few 4x processed bins and I'll hook you up with fresh gear!",
                    Color.CYAN, false);
        } else {
            String[] greetings = {
                    "Hey! Welcome to the workshop! Pick any upgrade you need for the next shift.",
                    "Good to see ya! Fresh parts just came off the dock. Ready to tune up your floor?",
                    "Back from the floor? Let's get those boots, bins, and machines humming!"
            };
            setAndrewShopSpeech(greetings[(int) (Math.random() * greetings.length)], Color.GOLD, false);
        }
    }

    private void triggerAndrewShopBought(int upgradeIdx, int newLevel) {
        if (areAllShopUpgradesMaxed()) {
            setAndrewShopSpeech(
                    "EVERYTHING IS MAXED! There's nothing else I can do for you. You've got the sharpest MRF on the islands!",
                    Color.GOLD, true);
            return;
        }
        if (newLevel >= 10) {
            setAndrewShopSpeech(
                    "LV.10 MAXED OUT! Peak engineering right there. I couldn't tune that any higher if I tried!",
                    Color.GOLD, true);
            return;
        }
        String msg = switch (upgradeIdx) {
            case 0 -> "Nice pick! Those pneumatic boots will have you zipping past the belt in no time.";
            case 1 -> "Solid upgrade! Faster cycles and tougher plating. Just try not to feed it wrong scrap!";
            case 2 -> "Smart move! Bigger bin hoppers mean way less panic before waking the forklift driver.";
            default -> switch (newLevel) {
                case 1 -> "You actually sprang for CleanerBot! Treat the little guy right and check his HUD on the floor!";
                case 4 -> "CleanerBot Lv.4! He can operate machines now. That's gonna save you a ton of running.";
                case 7 -> "CleanerBot Lv.7! He'll even wake the forklift driver for you now. Living the dream!";
                default -> "Tuned up your CleanerBot! He's rolling sharper than ever.";
            };
        };
        setAndrewShopSpeech(msg, new Color(0.28f, 0.96f, 0.56f, 1f), true);
    }

    private void triggerAndrewShopCantAfford() {
        String[] roasts = {
                "Oof, a little short on credits there! Process some scrap for that 4x haul bonus first.",
                "Nice try, pal! My workshop runs on credits, not good vibes. Go haul a few more bins.",
                "Wallet's looking a bit light for that one! Clear a shift and come right back.",
                "I'd spot you if I could, but parts aren't cheap! Run another shift and we'll talk."
        };
        setAndrewShopSpeech(roasts[(int) (Math.random() * roasts.length)], Color.ORANGE, false);
    }

    private void triggerAndrewShopAlreadyMaxed(String itemName) {
        if (areAllShopUpgradesMaxed()) {
            setAndrewShopSpeech(
                    "Everything's already at Lv.10! There's really nothing more I can do for you here. Go win it all!",
                    Color.GOLD, false);
        } else {
            setAndrewShopSpeech(
                    "Your " + itemName + " is already maxed at Lv.10! Put those credits toward your other gear.",
                    Color.CYAN, false);
        }
    }

    private void triggerAndrewShopBanter() {
        if (areAllShopUpgradesMaxed()) {
            setAndrewShopSpeech(
                    "All 40 upgrade levels done! Nothing left for me to tweak. Just cheering you on from here!",
                    Color.GOLD, true);
            return;
        }
        String[] tips = {
                "Tip: Throw a raw item straight into a finished machine to swap them out in one move!",
                "Tip: Processed scrap counts for 4x haul! Wash, dismantle, or neutralize whenever you can.",
                "Tip: Hold Action past a split second to launch scrap right over the conveyor belt!",
                "Need a hand? Once CleanerBot hits Lv.4 he runs machines, and at Lv.7 he wakes the forklift!"
        };
        setAndrewShopSpeech(tips[shopTipCycle % tips.length], Color.CYAN, true);
        shopTipCycle++;
    }

    // Icon-Based Upgrade Shop with Andrew's Counter Booth & Reactive Speech Bubbles
    private void renderShop() {
        // 1. Dedicated Workshop Backdrop + Stocked Clean/Processed Items + Animated Spotlights
        drawSpriteTopDown(assets.shopBgTexture, 0f, 0f, V_WIDTH, V_HEIGHT, Color.WHITE, false);
        drawShopShelfItems();

        float lampGlow = 0.08f + 0.045f * (float) Math.sin(menuAnimTick * 0.40f);
        float[] shopLampsX = { 42f, 450f, 858f };
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (float lx : shopLampsX) {
            drawLightCone(lx, 38f, 476f, 20f, 92f, lampGlow, 0f);
            drawLightCone(lx, 38f, 440f, 10f, 48f, lampGlow * 0.55f, 0f);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        for (int i = 0; i < 8; i++) {
            boolean rightSide = (i % 2 == 1);
            float phase = (menuAnimTick * 0.025f + i * 0.17f) % 1.0f;
            float mx = (rightSide ? 856f : 44f) + (float) Math.sin(phase * 6.28f + i) * 20f;
            float my = 56f + phase * 395f;
            float alpha = (float) Math.sin(phase * Math.PI) * 0.34f;
            drawBox(mx, my, 3f, 3f, new Color(1f, 0.92f, 0.68f, alpha), Color.CLEAR);
        }

        float tilePx = 4f;
        batch.setColor(0.01f, 0.02f, 0.05f, 0.14f);
        batch.draw(assets.ditherCheckerTexture, 0f, 0f, V_WIDTH, V_HEIGHT,
                0f, 0f, V_WIDTH / tilePx, V_HEIGHT / tilePx);
        batch.setColor(0.01f, 0.02f, 0.06f, 0.52f);
        batch.draw(assets.vignetteTexture, 0f, 0f, V_WIDTH, V_HEIGHT);
        batch.setColor(Color.WHITE);

        boolean prevShopSuppress = suppressHover;
        if (shopTourStep >= 0) suppressHover = true;
        beginUiPopTransform(uiAnimProgress);
        drawArcadePanel(68, 28, 764, 464, new Color(0.08f, 0.13f, 0.21f, 0.95f), new Color(1.0f, 0.82f, 0.22f, 1f));

        Player p = controller.getPlayer();
        UpgradeShop shop = controller.getShop();
        CleanerBot bot = controller.getCleanerBot();

        drawCurrencyBadge(84, 40, p.getCredits());
        drawCenteredText(assets.fontLarge, "ANDREW'S WORKSHOP", 536, 54, Color.GOLD);
        String shopSub = shopLoadoutTab
                ? "Pack up to 3 Power Ups! Andrew tosses them all onto the floor when your next shift starts."
                : "Upgrades go up to Lv.10 and activate after your current shift ends!";
        drawCenteredText(assets.fontSmall, shopSub, 536, 82, Color.CYAN);

        drawAndrewShopCounter(shop);

        if (shopLoadoutTab) {
            PowerUpType[] allP = PowerUpType.values();
            List<PowerUpType> packed = shop.getQueuedLoadoutPowerUps();
            boolean full = shop.isLoadoutFull();
            for (int i = 0; i < allP.length; i++) {
                drawShopPowerUpCard(getShopPowerUpRect(i), allP[i], shop.getQueuedLoadoutCount(allP[i]), full);
            }
            Rectangle statusCard = getShopPowerUpRect(7);
            drawArcadePanel(statusCard.x, statusCard.y, statusCard.width, statusCard.height,
                    new Color(0.06f, 0.11f, 0.18f, 0.98f), !packed.isEmpty() ? Color.GOLD : Color.GRAY);

            int hoveredSlot = -1;
            for (int s = 0; s < packed.size(); s++) {
                if (isHovered(getShopLoadoutSlotRect(s))) {
                    hoveredSlot = s;
                    break;
                }
            }
            String slotHdr = (hoveredSlot >= 0)
                    ? ("REFUND " + packed.get(hoveredSlot).displayTag.toUpperCase() + " (+$" + packed.get(hoveredSlot).shopCost + ")")
                    : ("NEXT SHIFT LOADOUT (" + packed.size() + "/3):");
            drawCenteredText(assets.fontSmall, slotHdr,
                    statusCard.x + statusCard.width / 2f, statusCard.y + 15f,
                    (hoveredSlot >= 0) ? Color.SCARLET : Color.CYAN);

            for (int s = 0; s < UpgradeShop.MAX_LOADOUT_POWERUPS; s++) {
                Rectangle sr = getShopLoadoutSlotRect(s);
                boolean filled = s < packed.size();
                if (filled) {
                    activeUiButtons.add(sr);
                }
                boolean hov = filled && isHovered(sr);
                Color boxBg = hov ? new Color(0.28f, 0.08f, 0.10f, 1f) : new Color(0.04f, 0.07f, 0.12f, 1f);
                Color boxBorder = hov ? Color.SCARLET : (filled ? Color.GOLD : Color.DARK_GRAY);
                drawBox(sr.x, sr.y, sr.width, sr.height, boxBg, boxBorder);
                if (filled) {
                    drawSpriteTopDown(assets.getItemSprite(packed.get(s).displayTag),
                            sr.x + 3f, sr.y + 3f, 30f, 30f,
                            hov ? new Color(1f, 0.72f, 0.72f, 1f) : Color.WHITE, false);
                    if (hov) {
                        drawBox(sr.x + sr.width - 12f, sr.y + 1f, 11f, 11f, new Color(0.75f, 0.16f, 0.18f, 0.96f), Color.WHITE);
                        assets.fontSmall.getData().setScale(0.72f);
                        drawCenteredText(assets.fontSmall, "X", sr.x + sr.width - 6.5f, sr.y + 6.5f, Color.WHITE);
                        assets.fontSmall.getData().setScale(1.0f);
                    }
                } else {
                    drawCenteredText(assets.fontSmall, "+", sr.x + sr.width * 0.5f, sr.y + sr.height * 0.5f, Color.DARK_GRAY);
                }
            }
        } else {
            String bootsCost = shop.getPurchasedBootsLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getBootsCost());
            drawShopUpgradeRow(btnShopBoots,
                    formatUpgradeTitle("Pneumatic Speed Boots", shop.getBootsLevel(), shop.getPurchasedBootsLevel()),
                    "+12% Walk & Dash Speed per level", bootsCost, new Color(0.16f, 0.65f, 0.45f, 1f), 1);

            String stCost = shop.getPurchasedStationLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getStationCost());
            drawShopUpgradeRow(btnShopStation,
                    formatUpgradeTitle("Turbo Station Overclock", shop.getStationLevel(), shop.getPurchasedStationLevel()),
                    "+8% Speed & +25 Max HP per level (350 HP at Lv.10)", stCost, new Color(0.88f, 0.48f, 0.14f, 1f), 2);

            String hopCost = shop.getPurchasedHopperLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getHopperCost());
            drawShopUpgradeRow(btnShopHoppers,
                    formatUpgradeTitle("Expanded Bin Hoppers", shop.getHopperLevel(), shop.getPurchasedHopperLevel()),
                    "+2 Max Capacity for all 4 sorting bins per level", hopCost, new Color(0.52f, 0.28f, 0.72f, 1f), 3);

            String botCost = shop.getPurchasedBotLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getBotCost());
            String botTitle = shop.getPurchasedBotLevel() == 0
                    ? "UNLOCK CLEANERBOT (Lv.0 -> 1)"
                    : formatUpgradeTitle("Upgrade CleanerBot", bot.getLevel(), shop.getPurchasedBotLevel());
            drawShopUpgradeRow(btnShopBot,
                    botTitle, "Lv.1-3: Bins | Lv.4+: Machines | Lv.7+: Forklift",
                    botCost, new Color(0.15f, 0.52f, 0.78f, 1f), 4);
        }

        int queuedCount = shop.getQueuedLoadoutCount();
        String tabLabel = shopLoadoutTab
                ? "<< BACK TO UPGRADES"
                : (queuedCount > 0 ? ("LOADOUT (" + queuedCount + "/3) >>") : "POWER UP LOADOUT >>");
        drawArcadeButton(btnShopTab, tabLabel, shopLoadoutTab ? new Color(0.18f, 0.52f, 0.66f, 1f) : new Color(0.82f, 0.50f, 0.12f, 1f));
        drawArcadeButton(btnShopBack, "EXIT SHOP", new Color(0.68f, 0.22f, 0.24f, 1f));
        endUiPopTransform();
        suppressHover = prevShopSuppress;
        if (shopTourStep >= 0) {
            renderShopTourOverlay();
        }
    }

    private void advanceShopTour() {
        if (shopTourStep < 0 || shopTourStep >= SHOP_TOUR_LINES.length || shopTourInputLock > 0f) return;
        int totalVisible = countVisibleMarkupChars(SHOP_TOUR_LINES[shopTourStep]);
        if (shopTourReveal < totalVisible) {
            shopTourReveal = totalVisible;
            playSfx(assets.sfxClick, 1.05f);
            return;
        }
        shopTourStep++;
        if (shopTourStep >= SHOP_TOUR_LINES.length) {
            shopTourStep = -1;
            shopLoadoutTab = false;
            controller.setTutShopPowerUpDone(true);
            SaveManager.save(controller);
            initAndrewShopGreeting();
            playSfx(assets.sfxSuccess, 1.08f);
        } else {
            shopTourReveal = 0f;
            shopTourInputLock = 0.26f;
            shopLoadoutTab = (shopTourStep >= 2);
            playSfx(assets.sfxClick, 1.15f);
        }
    }

    private void renderShopTourOverlay() {
        if (shopTourStep < 0 || shopTourStep >= SHOP_TOUR_LINES.length) return;

        Color accent = (shopTourStep == 0) ? Color.CYAN : Color.GOLD;
        float bob = (float) Math.sin(menuAnimTick * 0.95f) * 4.5f;

        Rectangle hl;
        float boxY;
        boolean pointDownArrow = false;
        Texture icon;
        switch (shopTourStep) {
            case 0 -> {
                hl = new Rectangle(278f, 100f, 542f, 314f);
                boxY = 398f;
                icon = assets.iconSpeedBootsTexture;
            }
            case 1 -> {
                hl = new Rectangle(btnShopTab.x - 4f, btnShopTab.y - 4f, btnShopTab.width + 8f, btnShopTab.height + 8f);
                boxY = 278f;
                pointDownArrow = true;
                icon = assets.getItemSprite(PowerUpType.COFFEE.displayTag);
            }
            case 2 -> {
                hl = new Rectangle(278f, 100f, 542f, 310f);
                boxY = 398f;
                icon = assets.getItemSprite(PowerUpType.ENERGY_CAN.displayTag);
            }
            default -> {
                Rectangle statusCard = getShopPowerUpRect(7);
                hl = new Rectangle(statusCard.x - 4f, statusCard.y - 4f, statusCard.width + 8f, statusCard.height + 8f);
                boxY = 192f;
                pointDownArrow = true;
                icon = assets.getItemSprite(PowerUpType.GOLDEN_STAMP.displayTag);
            }
        }

        drawSelectionCorners(hl.x, hl.y, hl.width, hl.height, accent);
        if (pointDownArrow) {
            float ax = hl.x + hl.width * 0.5f;
            drawTutorialChevron(ax, hl.y - 8f + bob, -90f, accent, 1f);
            drawTutorialChevron(ax, hl.y - 20f + bob, -90f, accent, 0.72f);
        }

        float boxW = 636f;
        float boxH = 108f;
        float boxX = (V_WIDTH - boxW) * 0.5f;
        Color boxBg = new Color(0.06f, 0.10f, 0.16f, 0.98f);
        drawArcadePanel(boxX, boxY, boxW, boxH, boxBg, accent);

        float iconFrame = 70f;
        float ix = boxX + 16f;
        float iy = boxY + (boxH - iconFrame) * 0.5f;
        drawArcadePanel(ix, iy, iconFrame, iconFrame, new Color(0.11f, 0.16f, 0.23f, 0.98f), accent);
        drawSpriteTopDown(icon, ix + (iconFrame - 48f) * 0.5f, iy + (iconFrame - 48f) * 0.5f, 48f, 48f, Color.WHITE, false);

        float textX = ix + iconFrame + 16f;
        float textW = boxW - (textX - boxX) - 20f;

        drawBox(textX, boxY + 12f, 66f, 17f, new Color(0.18f, 0.24f, 0.34f, 0.96f), Color.GOLD);
        assets.fontSmall.getData().setScale(0.84f);
        drawCenteredText(assets.fontSmall, "ANDREW", textX + 33f, boxY + 20.5f, Color.GOLD);
        assets.fontSmall.getData().setScale(1.0f);

        String line = SHOP_TOUR_LINES[shopTourStep];
        int totalVisible = countVisibleMarkupChars(line);
        int shown = Math.max(0, Math.min(totalVisible, (int) shopTourReveal));
        String visibleBody = sliceMarkupText(line, shown);
        assets.fontSmall.getData().markupEnabled = true;
        assets.fontSmall.setColor(0.95f, 0.97f, 1f, 1f);
        assets.fontSmall.draw(batch, visibleBody, textX, V_HEIGHT - (boxY + 38f),
                textW, com.badlogic.gdx.utils.Align.left, true);
        assets.fontSmall.getData().markupEnabled = false;

        if (shown >= totalVisible && shopTourInputLock <= 0f) {
            float blink = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 0.9f);
            String prompt = (shopTourStep == SHOP_TOUR_LINES.length - 1) ? "[Got it!]" : "[Continue]";
            glyphLayout.setText(assets.fontSmall, prompt);
            assets.fontSmall.setColor(1.0f, 0.90f, 0.34f, blink);
            assets.fontSmall.draw(batch, prompt, boxX + boxW - glyphLayout.width - 16f, V_HEIGHT - (boxY + boxH - 18f));
        }
        batch.setColor(Color.WHITE);
    }

    private Rectangle getShopPowerUpRect(int index) {
        int col = index % 2;
        int row = index / 2;
        return new Rectangle(282f + col * 271f, 104f + row * 77f, 263f, 70f);
    }

    private Rectangle getShopLoadoutSlotRect(int slotIdx) {
        Rectangle statusCard = getShopPowerUpRect(7);
        float slotW = 36f;
        float gap = 12f;
        float startX = statusCard.x + (statusCard.width - (slotW * 3f + gap * 2f)) * 0.5f;
        float slotY = statusCard.y + 27f;
        return new Rectangle(startX + slotIdx * (slotW + gap), slotY, slotW, slotW);
    }

    private void drawShopPowerUpCard(Rectangle r, PowerUpType type, int packedCount, boolean loadoutFull) {
        activeUiButtons.add(r);
        boolean hov = isHovered(r);
        boolean hasAny = packedCount > 0;
        Color baseBg = hasAny
                ? new Color(0.16f, 0.44f, 0.28f, 1f)
                : (hov ? new Color(0.20f, 0.30f, 0.44f, 1f) : new Color(0.12f, 0.18f, 0.27f, 1f));
        Color border = hasAny ? Color.GREEN : (hov ? getShinyGoldBorder() : new Color(0.45f, 0.62f, 0.78f, 1f));
        drawArcadePanel(r.x, r.y, r.width, r.height, baseBg, border);

        drawBox(r.x + 8f, r.y + 11f, 48f, 48f, new Color(0.06f, 0.09f, 0.14f, 1f), hasAny ? Color.GREEN : Color.GOLD);
        drawSpriteTopDown(assets.getItemSprite(type.displayTag), r.x + 12f, r.y + 15f, 40f, 40f, Color.WHITE, false);
        if (hasAny) {
            drawBox(r.x + 36f, r.y + 42f, 20f, 16f, new Color(0.08f, 0.28f, 0.16f, 0.96f), Color.GREEN);
            drawCenteredText(assets.fontSmall, "x" + packedCount, r.x + 46f, r.y + 50f, Color.GOLD);
        }

        float tx = r.x + 62f;
        float tw = r.width - 70f;
        assets.fontSmall.getData().setScale(0.92f);
        assets.fontSmall.setColor(hasAny ? Color.GREEN : Color.GOLD);
        assets.fontSmall.draw(batch, type.label, tx, V_HEIGHT - (r.y + 9f));

        String priceTxt = loadoutFull ? (hasAny ? ("x" + packedCount) : "FULL") : ("$" + type.shopCost);
        glyphLayout.setText(assets.fontSmall, priceTxt);
        assets.fontSmall.setColor(loadoutFull ? (hasAny ? Color.GREEN : Color.GRAY) : Color.YELLOW);
        assets.fontSmall.draw(batch, priceTxt, r.x + r.width - glyphLayout.width - 8f, V_HEIGHT - (r.y + 9f));

        assets.fontSmall.getData().setScale(0.76f);
        assets.fontSmall.setColor(0.90f, 0.94f, 0.98f, 0.94f);
        assets.fontSmall.draw(batch, type.description, tx, V_HEIGHT - (r.y + 27f),
                tw, com.badlogic.gdx.utils.Align.left, true);
        assets.fontSmall.getData().setScale(1.0f);
    }

    private void drawAndrewShopCounter(UpgradeShop shop) {
        drawArcadePanel(84, 104, 186, 364, new Color(0.10f, 0.14f, 0.20f, 0.98f), new Color(0.36f, 0.52f, 0.68f, 1f));

        // 1. Workshop Alcove & Live Andrew Behind the Counter (drawn first so speech tail overlaps cleanly)
        drawBox(94f, 240f, 166f, 118f, new Color(0.07f, 0.10f, 0.15f, 1f), new Color(0.22f, 0.30f, 0.40f, 1f));
        for (float py = 252f; py < 334f; py += 16f) {
            drawBox(100f, py, 154f, 2f, new Color(0.13f, 0.18f, 0.25f, 0.85f), Color.CLEAR);
        }

        int shown = Math.max(0, Math.min(shopBubbleText.length(), (int) shopBubbleReveal));
        float hopH = (shopAndrewJumpTimer > 0f)
                ? (float) Math.abs(Math.sin((shopAndrewJumpTimer / 0.42f) * Math.PI * 2.0)) * 10f
                : 0f;
        float talkBob = (shown < shopBubbleText.length()) ? (float) Math.abs(Math.sin(menuAnimTick * 1.6f)) * 2.2f : 0f;
        drawPlayerAvatar(andrewNpc, 177f, 344f, 1.92f, 0f, Direction.DOWN, hopH + talkBob, false, 0f);

        // 2. Reactive Speech Bubble + Crisp Pixel Speech Tail Pointing to Andrew
        float bubX = 92f, bubY = 112f, bubW = 170f, bubH = 120f;
        Color bubBg = new Color(0.05f, 0.08f, 0.13f, 0.98f);
        drawArcadePanel(bubX, bubY, bubW, bubH, bubBg, shopBubbleAccent);
        drawPixelSpeechTail(177f, bubY + bubH, 0, true, bubBg, shopBubbleAccent);

        String visibleMsg = shopBubbleText.substring(0, shown);
        float textPadX = 11f;
        float textMaxW = bubW - textPadX * 2f;
        assets.fontSmall.getData().setScale(0.86f);
        glyphLayout.setText(assets.fontSmall, shopBubbleText, Color.WHITE, textMaxW, com.badlogic.gdx.utils.Align.left, true);
        float textTopOffset = Math.max(10f, (bubH - glyphLayout.height) * 0.5f);
        assets.fontSmall.setColor(0.95f, 0.97f, 1f, 1f);
        assets.fontSmall.draw(batch, visibleMsg, bubX + textPadX, V_HEIGHT - (bubY + textTopOffset),
                textMaxW, com.badlogic.gdx.utils.Align.left, true);
        assets.fontSmall.getData().setScale(1.0f);

        // 3. Sprite-Based Counter Desk & Desk Props (editable PNGs in src/assets/ui/)
        drawSpriteTopDown(assets.shopCounterDeskTexture, 89f, 342f, 176f, 68f, Color.WHITE, false);
        drawSpriteTopDown(assets.shopDeskMugTexture, 97f, 323f, 24f, 24f, Color.WHITE, false);
        drawSpriteTopDown(assets.shopDeskClipboardTexture, 224f, 325f, 32f, 24f, Color.WHITE, false);

        // Bolted Nameplate on Desk Front
        drawHudPanel(122f, 368f, 110f, 26f, new Color(0.08f, 0.12f, 0.18f, 0.98f), Color.GOLD);
        drawCenteredText(assets.fontSmall, "ANDREW", 177f, 381f, Color.GOLD);

        // 4. Total Workshop Progress Footer
        int totalLv = shop.getPurchasedBootsLevel() + shop.getPurchasedStationLevel()
                + shop.getPurchasedHopperLevel() + shop.getPurchasedBotLevel();
        boolean allMax = (totalLv >= 40);
        drawBox(92f, 416f, 170f, 44f, new Color(0.06f, 0.09f, 0.14f, 0.96f), allMax ? Color.GOLD : new Color(0.26f, 0.38f, 0.50f, 1f));
        drawCenteredText(assets.fontSmall, allMax ? "ALL GEAR MAXED!" : ("UPGRADES: " + totalLv + "/40"),
                177f, 429f, allMax ? Color.GOLD : Color.CYAN);
        drawSpriteProgressBar(102f, 441f, 150f, 11f, totalLv / 40f, allMax ? Color.GOLD : new Color(0.18f, 0.84f, 0.54f, 1f));
    }

    private void drawShopShelfItems() {
        float[] shelfTopY = { 116f, 216f, 316f, 416f };
        String[][] leftItems = {
                { "Battery (Sealed)", "Chem (Sealed)" },
                { "Phone (Frame)",    "Bottle (Clean)" },
                { "Box (Clean)",      "Soda Can" },
                { "Chem (Sealed)",    "Battery (Sealed)" }
        };
        String[][] rightItems = {
                { "Phone (Frame)",    "Battery (Sealed)" },
                { "Chem (Sealed)",    "Box (Clean)" },
                { "Bottle (Clean)",   "Phone (Frame)" },
                { "Soda Can",         "Box (Clean)" }
        };
        Color shelfTint = new Color(0.84f, 0.88f, 0.94f, 1f);
        float itemSize = 28f;

        for (int r = 0; r < shelfTopY.length; r++) {
            float y = shelfTopY[r] - itemSize + 2f;
            // Left shelving bay (fits cleanly in x = 16..68 margin)
            drawShopShelfItem(leftItems[r][0],  15f, y, itemSize, shelfTint);
            drawShopShelfItem(leftItems[r][1],  40f, y, itemSize, shelfTint);
            // Right shelving bay (fits cleanly in x = 832..884 margin)
            drawShopShelfItem(rightItems[r][0], 832f, y, itemSize, shelfTint);
            drawShopShelfItem(rightItems[r][1], 857f, y, itemSize, shelfTint);
        }
    }

    private void drawShopShelfItem(String tag, float x, float y, float size, Color tint) {
        drawBox(x + 4f, y + size - 3f, size - 8f, 3f, new Color(0f, 0f, 0f, 0.42f), Color.CLEAR);
        drawSpriteTopDown(assets.getItemSprite(tag), x, y, size, size, tint, false);
    }

    private String formatUpgradeTitle(String name, int activeLv, int purchasedLv) {
        if (purchasedLv >= 10) {
            return name + "  (Lv.10/10 MAX)";
        }
        return name + "  (Lv." + purchasedLv + " -> Lv." + (purchasedLv + 1) + "/10)";
    }

    private void drawShopUpgradeRow(Rectangle row, String title, String subtitle, String priceTag, Color rowColor, int iconType) {
        activeUiButtons.add(row);
        boolean hovered = isHovered(row);
        Color fill = hovered ? new Color(Math.min(1f, rowColor.r + 0.10f), Math.min(1f, rowColor.g + 0.10f), Math.min(1f, rowColor.b + 0.10f), 1f) : rowColor;
        drawArcadePanel(row.x, row.y, row.width, row.height, fill, hovered ? getShinyGoldBorder() : Color.WHITE);

        float ix = row.x + 8f;
        float iy = row.y + (row.height - 50f) / 2f;
        drawArcadePanel(ix, iy, 54f, 50f, new Color(0.10f, 0.14f, 0.18f, 1f), Color.GOLD);

        batch.setColor(Color.WHITE);
        switch (iconType) {
            case 1 -> batch.draw(assets.iconSpeedBootsTexture, ix + 5f, V_HEIGHT - (iy + 47f), 44f, 44f);
            case 2 -> batch.draw(assets.getStationSprite(StationType.WASHER), ix + 5f, V_HEIGHT - (iy + 44f), 44f, 38f);
            case 3 -> batch.draw(assets.getBaySprite(BinType.RECYCLABLE, 2, 4), ix + 5f, V_HEIGHT - (iy + 44f), 44f, 38f);
            case 4 -> drawCleanerBot(ix + 27f, iy + 32f, 0.82f, menuAnimTick * 1.2f, 0f);
        }

        float textX = row.x + 70f;
        float pillW = 114f;
        float maxTextW = (row.x + row.width - pillW - 16f) - textX;

        assets.fontMedium.getData().setScale(1.12f);
        glyphLayout.setText(assets.fontMedium, title);
        if (glyphLayout.width > maxTextW) {
            assets.fontMedium.getData().setScale(1.12f * (maxTextW / glyphLayout.width));
        }
        assets.fontMedium.setColor(Color.WHITE);
        assets.fontMedium.draw(batch, title, textX, V_HEIGHT - (row.y + 12f));
        assets.fontMedium.getData().setScale(1.35f);

        assets.fontSmall.getData().setScale(0.90f);
        assets.fontSmall.setColor(new Color(0.92f, 0.96f, 1f, 0.92f));
        assets.fontSmall.draw(batch, subtitle, textX, V_HEIGHT - (row.y + 36f),
                maxTextW, com.badlogic.gdx.utils.Align.left, true);
        assets.fontSmall.getData().setScale(1.0f);

        float pillX = row.x + row.width - pillW - 8f;
        drawArcadePanel(pillX, row.y + 14f, pillW, row.height - 28f, new Color(0.12f, 0.16f, 0.22f, 1f), Color.GOLD);
        drawCenteredText(assets.fontMedium, priceTag, pillX + pillW / 2f, row.y + row.height / 2f,
                "MAXED".equals(priceTag) ? Color.GREEN : Color.GOLD);
    }

    private void drawCurrencyBadge(float x, float y, int amount) {
        drawCurrencyBadge(x, y, amount, 0f);
    }

    private void drawCurrencyBadge(float x, float y, int amount, float popRatio) {
        String txt = "BALANCE: $" + formatMoney(amount);
        glyphLayout.setText(assets.fontSmall, txt);
        float w = Math.max(142f, glyphLayout.width + 32f);
        Color border = (popRatio > 0f)
                ? new Color(1f, 0.92f + 0.08f * popRatio, 0.25f + 0.65f * popRatio, 1f)
                : Color.GOLD;
        drawArcadePanel(x, y, w, 30, new Color(0.12f, 0.18f, 0.24f, 0.96f), border);
        float iconSize = 16f + 4f * popRatio;
        float iconOff = (iconSize - 16f) * 0.5f;
        drawSpriteTopDown(assets.currencyIconTexture, x + 7 - iconOff, y + 7 - iconOff, iconSize, iconSize, Color.WHITE, false);
        drawCenteredText(assets.fontSmall, txt, x + 11 + w / 2f, y + 15, (popRatio > 0f) ? Color.WHITE : Color.GOLD);
    }

    private boolean isStageEnded() {
        return victoryCelebrationActive || controller.isGameOver() || controller.isGameWon();
    }

    private void renderFactoryStage() {
        boolean stageEnded = isStageEnded();
        highlightedItemP1 = stageEnded ? null : getInteractableWasteItem(controller.getPlayer());
        highlightedItemP2 = (stageEnded || !controller.isCoopMode()) ? null : getInteractableWasteItem(controller.getPlayer2());

        boolean tutZoomApplied = false;
        if (tutorialZoomProgress > 0.002f) {
            float zt = Math.max(0f, Math.min(1f, tutorialZoomProgress));
            float ease = zt * zt * (3f - 2f * zt);
            float zoomScale = 1.0f + 0.85f * ease;
            float halfVisW = (V_WIDTH / 2f) / zoomScale;
            float halfVisH = (V_HEIGHT / 2f) / zoomScale;
            float targetCamX = Math.max(halfVisW, Math.min(V_WIDTH - halfVisW, tutorialFocusX));
            float targetCamY = Math.max(halfVisH, Math.min(V_HEIGHT - halfVisH, (V_HEIGHT - tutorialFocusY) - 48f));
            float curCamX = (V_WIDTH / 2f) + (targetCamX - V_WIDTH / 2f) * ease;
            float curCamY = (V_HEIGHT / 2f) + (targetCamY - V_HEIGHT / 2f) * ease;

            tutorialZoomMatrix.idt()
                    .translate(V_WIDTH / 2f, V_HEIGHT / 2f, 0f)
                    .scale(zoomScale, zoomScale, 1f)
                    .translate(-curCamX, -curCamY, 0f);
            batch.setTransformMatrix(tutorialZoomMatrix);
            tutZoomApplied = true;
        }

        boolean timeStopActive = isTimeStopEffectActive();
        if (timeStopActive) {
            if (timeStopWaveAlpha <= 0.01f && timeStopWaveRadius < 1200f) {
                timeStopWaveRadius = 1200f;
            }
            if (timeStopBlend < 0.02f && timeStopWaveAlpha <= 0.01f) {
                timeStopBlend = 1f;
            }
        }
        boolean applyTimeStopShader = (timeStopShader != null)
                && (timeStopActive || timeStopBlend > 0.01f || timeStopWaveAlpha > 0.01f);
        activeWorldShader = applyTimeStopShader ? timeStopShader : null;
        if (applyTimeStopShader) {
            bindTimeStopShader();
        }

        drawTiledFloor();
        drawStageFloorHighlights();

        float celebJump = victoryCelebrationActive ? (float) Math.abs(Math.sin(menuAnimTick * 0.9f)) * 22f : 0f;
        stageDrawQueue.clear();

        // 1. Conveyor Belt
        int sx = controller.getBeltStartX(), sy = controller.getBeltStartY();
        int ex = controller.getBeltEndX(), ey = controller.getBeltEndY();
        boolean horizontalBelt = Math.abs(ex - sx) >= Math.abs(ey - sy);
        float beltSortY = horizontalBelt ? (sy + 48f) : (Math.min(sy, ey) + 20f);
        stageDrawQueue.add(new StageDrawEntry(beltSortY, this::drawConveyorBeltOnly));

        // 2. Conveyor Belt Items (always sort above their belt surface, behind the incinerator mouth)
        for (WasteItem item : controller.getBeltItems()) {
            final WasteItem wi = item;
            float itemSortY = Math.max(beltSortY + 1f, (float) wi.getRenderY() + 38f);
            stageDrawQueue.add(new StageDrawEntry(itemSortY, () -> drawWasteItem(wi)));
        }

        // 3. Incinerator
        stageDrawQueue.add(new StageDrawEntry(ey + 52f, this::drawIncineratorOnly));

        // 4. Processing WorkStations
        for (WorkStation ws : controller.getStations()) {
            final WorkStation station = ws;
            stageDrawQueue.add(new StageDrawEntry((float) station.getY() + 68f, () -> drawSingleWorkStation(station)));
        }

        // 5. Storage Bays (Bins)
        for (StorageBay bay : controller.getBays()) {
            if (bay.isBeingHauled()) continue;
            final StorageBay b = bay;
            stageDrawQueue.add(new StageDrawEntry(b.getY() + 68f, () -> drawSingleBay(b)));
        }

        // 6. Grounded Thrown / Floor Items (always above the conveyor if overlapping it, Y-sorted everywhere else)
        for (WasteItem item : controller.getThrownItems()) {
            if (item.getZ() < 3.0) {
                final WasteItem wi = item;
                float itemSortY = (float) wi.getRenderY() + 36f;
                if (overlapsConveyor(wi)) {
                    itemSortY = Math.max(beltSortY + 1f, itemSortY);
                }
                stageDrawQueue.add(new StageDrawEntry(itemSortY, () -> drawWasteItem(wi)));
            }
        }

        // 7. Forklift, Andrew NPC, CleanerBot, P2, & P1
        final boolean zoomActiveForForklift = tutZoomApplied;
        stageDrawQueue.add(new StageDrawEntry(controller.getForkliftY() + 72f, () -> {
            if (forkliftJumpTimer > 0f) {
                float jt = forkliftJumpTimer / 0.44f;
                float jumpPx = (float) Math.sin(jt * Math.PI) * 26f;
                com.badlogic.gdx.math.Matrix4 baseMat = zoomActiveForForklift
                        ? tutorialZoomMatrix
                        : (uiTransformActive ? uiTransform : uiIdentity);
                forkliftJumpMatrix.set(baseMat).translate(0f, jumpPx, 0f);
                batch.setTransformMatrix(forkliftJumpMatrix);
                drawForklift();
                batch.setTransformMatrix(baseMat);
            } else {
                drawForklift();
            }
        }));
        if (andrewFloorState != AndrewFloorState.HIDDEN && andrewFloorState != AndrewFloorState.CALLING_OUT) {
            stageDrawQueue.add(new StageDrawEntry(andrewY + 19f, () -> {
                boolean celeb = victoryCelebrationActive && andrewFloorState == AndrewFloorState.PRESENT;
                float demoHop = (andrewActionHopTimer > 0f)
                        ? (float) Math.sin((andrewActionHopTimer / 0.28f) * Math.PI) * 11f : 0f;
                float aJump = (celeb ? celebJump * 0.9f : 0f) + demoHop + andrewJumpHeight;
                Direction aDir = celeb ? Direction.DOWN : andrewFacing;
                float aCycle = celeb ? (menuAnimTick * 1.4f) : andrewWalkCycle;
                String heldTag = (andrewHeldRealItem != null) ? andrewHeldRealItem.getDisplayTag() : andrewDemoItemTag;
                boolean holding = (heldTag != null && !celeb);

                if (holding && aDir == Direction.UP) {
                    drawAndrewHeldProp(andrewX, andrewY - aJump, aDir, heldTag);
                }
                drawPlayerAvatar(andrewNpc, andrewX, andrewY, 1.0f, aCycle, aDir, aJump, holding);
                if (holding && aDir != Direction.UP) {
                    drawAndrewHeldProp(andrewX, andrewY - aJump, aDir, heldTag);
                    drawPlayerHeldHands(andrewNpc, andrewX, andrewY, 1.0f, aCycle, aDir, aJump);
                }
            }));
        }

        CleanerBot bot = controller.getCleanerBot();
        if (bot.getLevel() > 0) {
            float botSortY = (float) bot.getY() + 17f;
            WasteItem botHeld = bot.getHeldItem();
            boolean deferBotHeld = botHeld != null && botSortY <= beltSortY + 1f && overlapsConveyor(botHeld);
            float botAnim = victoryCelebrationActive ? (menuAnimTick * 1.4f) : botWalkCycle;
            boolean botLiveDir = !victoryCelebrationActive;
            boolean botFacingUp = botLiveDir && getBotFacingRow(bot, true) == 2;
            stageDrawQueue.add(new StageDrawEntry(botSortY, () -> {
                if (botHeld != null && !deferBotHeld && botFacingUp) {
                    drawWasteItem(botHeld);
                }
                drawCleanerBot((float) bot.getX(), (float) bot.getY(), 1.0f, botAnim, celebJump * 0.85f, botLiveDir);
                if (botHeld != null && !deferBotHeld && !botFacingUp) {
                    drawWasteItem(botHeld);
                    if (botLiveDir) {
                        drawCleanerBotHeldArms((float) bot.getX(), (float) bot.getY(), 1.0f, botAnim, celebJump * 0.85f, botLiveDir);
                    }
                }
            }));
            if (deferBotHeld) {
                stageDrawQueue.add(new StageDrawEntry(beltSortY + 1.5f, () -> {
                    drawWasteItem(botHeld);
                    if (botLiveDir && !botFacingUp) {
                        drawCleanerBotHeldArms((float) bot.getX(), (float) bot.getY(), 1.0f, botAnim, celebJump * 0.85f, botLiveDir);
                    }
                }));
            }
        }
        if (controller.isCoopMode()) {
            Player p2 = controller.getPlayer2();
            float p2SortY = (float) p2.getY() + 19f;
            WasteItem p2Held = p2.getHeldItem();
            boolean deferP2Held = p2Held != null && p2SortY <= beltSortY + 1f && overlapsConveyor(p2Held);
            stageDrawQueue.add(new StageDrawEntry(p2SortY, () -> {
                if (activeWorldShader != null) batch.setShader(null);
                renderActivePlayer(p2, 1, celebJump, deferP2Held);
                if (activeWorldShader != null) bindTimeStopShader();
            }));
            if (deferP2Held) {
                stageDrawQueue.add(new StageDrawEntry(beltSortY + 1.5f, () -> drawDeferredHeldItem(p2, celebJump)));
            }
        }
        Player p1 = controller.getPlayer();
        float p1SortY = (float) p1.getY() + 19f;
        WasteItem p1Held = p1.getHeldItem();
        boolean deferP1Held = p1Held != null && p1SortY <= beltSortY + 1f && overlapsConveyor(p1Held);
        stageDrawQueue.add(new StageDrawEntry(p1SortY, () -> {
            if (activeWorldShader != null) batch.setShader(null);
            renderActivePlayer(p1, 0, celebJump, deferP1Held);
            if (activeWorldShader != null) bindTimeStopShader();
        }));
        if (deferP1Held) {
            stageDrawQueue.add(new StageDrawEntry(beltSortY + 1.5f, () -> drawDeferredHeldItem(p1, celebJump)));
        }

        // Stable insertion sort by ground baseline Y
        for (int i = 1; i < stageDrawQueue.size(); i++) {
            StageDrawEntry key = stageDrawQueue.get(i);
            int j = i - 1;
            while (j >= 0 && stageDrawQueue.get(j).sortY > key.sortY) {
                stageDrawQueue.set(j + 1, stageDrawQueue.get(j));
                j--;
            }
            stageDrawQueue.set(j + 1, key);
        }
        for (StageDrawEntry entry : stageDrawQueue) {
            entry.draw.run();
        }

        // Airborne thrown items visibly arc over conveyors, stations, and operators
        for (WasteItem item : controller.getThrownItems()) {
            if (item.getZ() >= 3.0) {
                drawWasteItem(item);
            }
        }

        renderFxParticles();
        drawIncineratorRoofVents();
        if (activeWorldShader != null) {
            batch.setShader(null);
            activeWorldShader = null;
        }
        if (!stageEnded && activeTutorialStep == null) {
            drawPlayerDashIndicator(controller.getPlayer(), 0);
            drawPlayerAimIndicator(controller.getPlayer(), 0);
            if (controller.isCoopMode()) {
                drawPlayerDashIndicator(controller.getPlayer2(), 1);
                drawPlayerAimIndicator(controller.getPlayer2(), 1);
            }
            drawProximityIndicators();
        }
        drawTutorialHighlightsAndTrail();

        for (FloatingText ft : controller.getPopups()) {
            Color c = toGdxColor(ft.getColor());
            assets.fontMedium.setColor(c.r, c.g, c.b, ft.getAlpha());
            assets.fontMedium.draw(batch, ft.getText(), (float) ft.getX(), V_HEIGHT - (float) ft.getY());
        }

        if (tutZoomApplied) {
            batch.setTransformMatrix(uiTransformActive ? uiTransform : uiIdentity);
        }

        boolean debriefShowing = controller.isGameOver() || controller.isGameWon();
        boolean prevStageSuppress = suppressHover;
        if (debriefShowing) suppressHover = true;

        drawRhythmicSpeedBorder();
        drawOvercookedMinimalistHud();

        if (mobileHudEnabled) {
            drawMobileTouchControls();
        }

        suppressHover = prevStageSuppress;
        if (debriefShowing) {
            beginUiPopTransform(subModalAnimProgress);
            renderDebriefOverlay();
            endUiPopTransform();
        }
        if (activeTutorialStep != null) {
            renderTutorialDialogueBox();
        }
    }

    private void resetTutorialSessionState() {
        tutorialSteps.clear();
        activeTutorialStep = null;
        lingeringTrailStep = null;
        tutorialTrailFadeTimer = 0f;
        tutorialZoomProgress = 0f;
        tutorialRevealChars = 0f;
        tutorialInputLock = 0f;
        shownSortingTutBins.clear();
        shownForkliftTut = false;
        shownMachineTutThisShift = false;
        shownEndlessTutThisShift = false;
        andrewFloorState = AndrewFloorState.HIDDEN;
        andrewX = -48f;
        andrewWalkCycle = 0f;
        andrewFacing = Direction.RIGHT;
        andrewWaitingForProcessedSort = false;
        andrewExitDelay = -1f;
        andrewEntranceTimer = 0f;
        andrewCallStage = 0;
        andrewJumpHeight = 0f;
        andrewPendingTossTypes.clear();
        andrewTossHoldTimer = 0f;
        shownAndrewIntroThisShift = false;
        lastTutorialSequence.clear();
        lastAndrewReminderText = "";
        lastAndrewReminderIcon = null;
        lastAndrewReminderAccent = Color.GOLD;
        andrewPath.clear();
        andrewLookTargetX = -1f;
        andrewLookTargetY = -1f;
        andrewStepActionDone = false;
        andrewActionHopTimer = 0f;
        andrewHeldRealItem = null;
        andrewDemoItemTag = null;
        forkliftJumpTimer = 0f;
        forkliftWakePauseTimer = 0f;
        forkliftWakeSnorePlayed = false;
        forkliftForceAwakeVisual = false;
        forkliftWakePendingOnComplete = null;
        prevForkliftTrackX = -999f;
        prevForkliftTrackY = -999f;
        forkliftActuallyMoving = false;
        forkliftWheelPhase = 0f;
        playerPracticeItem = null;
        playerPracticeBin = null;
        playerPracticeStation = null;
        playerPracticeWaitingSpawn = false;
        playerPracticeWaitTimer = 0f;
    }

    private void facePlayersTowardAndrew() {
        controller.getPlayer().aimAt(andrewX, andrewY);
        if (controller.isCoopMode()) {
            controller.getPlayer2().aimAt(andrewX, andrewY);
        }
    }

    private void setAndrewReminder(String text, Texture icon, Color accent) {
        lastAndrewReminderText = text;
        lastAndrewReminderIcon = icon;
        lastAndrewReminderAccent = accent;
    }

    private int countVisibleMarkupChars(String text) {
        if (text == null) return 0;
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '[') {
                int close = text.indexOf(']', i + 1);
                if (close != -1) {
                    i = close;
                    continue;
                }
            }
            count++;
        }
        return count;
    }

    private String sliceMarkupText(String text, int maxVisible) {
        if (text == null || maxVisible <= 0) return "";
        StringBuilder sb = new StringBuilder(text.length() + 4);
        int visible = 0;
        for (int i = 0; i < text.length() && visible < maxVisible; i++) {
            char c = text.charAt(i);
            if (c == '[') {
                int close = text.indexOf(']', i + 1);
                if (close != -1) {
                    sb.append(text, i, close + 1);
                    i = close;
                    continue;
                }
            }
            sb.append(c);
            visible++;
        }
        sb.append("[]");
        return sb.toString();
    }

    private Color getBinHighlightColor(BinType bin) {
        return switch (bin) {
            case BIODEGRADABLE -> new Color(0.22f, 0.90f, 0.48f, 1f);
            case RECYCLABLE    -> new Color(0.24f, 0.78f, 1.0f, 1f);
            case RESIDUAL      -> new Color(0.76f, 0.80f, 0.86f, 1f);
            case HAZARDOUS     -> new Color(1.0f, 0.36f, 0.32f, 1f);
        };
    }

    private float[] getLiveItemCenter(WasteItem item) {
        if (item == null) return null;
        if (controller.getPlayer().getHeldItem() == item) {
            return new float[]{ (float) controller.getPlayer().getX(), (float) controller.getPlayer().getY() - 10f };
        }
        if (controller.isCoopMode() && controller.getPlayer2().getHeldItem() == item) {
            return new float[]{ (float) controller.getPlayer2().getX(), (float) controller.getPlayer2().getY() - 10f };
        }
        if (controller.getBeltItems().contains(item) || controller.getThrownItems().contains(item)) {
            return new float[]{ (float) item.getRenderX() + 23f, (float) item.getRenderY() + 23f };
        }
        return null;
    }

    private void updatePlayerPracticeArrow(float dt) {
        if (playerPracticeItem != null) {
            if (playerPracticeWaitingSpawn) {
                playerPracticeWaitTimer += dt;
                if (controller.getBeltItems().contains(playerPracticeItem)) {
                    playerPracticeWaitingSpawn = false;
                } else if (playerPracticeWaitTimer > 6.0f) {
                    playerPracticeItem = null;
                    playerPracticeBin = null;
                    playerPracticeWaitingSpawn = false;
                }
            } else if (getLiveItemCenter(playerPracticeItem) == null) {
                playerPracticeItem = null;
                playerPracticeBin = null;
            }
        }
        if (playerPracticeStation != null && !andrewWaitingForProcessedSort) {
            playerPracticeStation = null;
            playerPracticeBin = null;
        }
    }

    private void drawAndrewHeldProp(float ax, float ay, Direction dir, String tag) {
        if (tag == null) return;
        float offsetX = dir.getDx() * 24f - 20f;
        float offsetY = (dir == Direction.UP) ? -48f : (dir.getDy() * 22f - 14f);
        Texture tex = assets.getItemSprite(tag);
        drawSpriteTopDown(tex, ax + offsetX, ay + offsetY, 46f, 46f, Color.WHITE, false);
    }

    private boolean isNearAndrew(Player actor, float maxDist) {
        if (actor == null || andrewFloorState != AndrewFloorState.PRESENT) return false;
        double dist = Math.hypot(andrewX - actor.getX(), andrewY - actor.getY());
        return dist <= maxDist && actor.isFacingTarget(andrewX, andrewY, 0.25);
    }

    private boolean canReplayTutorialWithAndrew() {
        return andrewFloorState == AndrewFloorState.PRESENT
                && (!lastAndrewReminderText.isEmpty() || !lastTutorialSequence.isEmpty());
    }

    private void replayCurrentTutorial() {
        if (!canReplayTutorialWithAndrew()) return;
        facePlayersTowardAndrew();
        faceAndrewToward((float) controller.getPlayer().getX(), (float) controller.getPlayer().getY());
        if (!lastAndrewReminderText.isEmpty()) {
            TutorialStep reminder = new TutorialStep(
                    "", lastAndrewReminderText,
                    andrewX, andrewY - 12f, 0f, 0f,
                    lastAndrewReminderIcon, lastAndrewReminderAccent, null);
            queueTutorialSequence(false, reminder);
            return;
        }
        TutorialStep[] copies = new TutorialStep[lastTutorialSequence.size()];
        for (int i = 0; i < lastTutorialSequence.size(); i++) {
            TutorialStep s = lastTutorialSequence.get(i);
            copies[i] = new TutorialStep(
                    "", s.body, andrewX, andrewY - 12f, 0f, 0f,
                    s.icon, s.accent, null);
        }
        queueTutorialSequence(false, copies);
    }

    private boolean isAndrewCollidingForkliftVisual(float cx, float cy, float pad) {
        if (controller.isForkliftBusy()) return false;
        float fkX = controller.getForkliftX();
        float fkY = controller.getForkliftY();
        return cx >= (fkX - 18f - pad) && cx <= (fkX + 126f + pad)
                && cy >= (fkY - 8f - pad) && cy <= (fkY + 84f + pad);
    }

    private boolean isAndrewSpotClear(float cx, float cy, boolean strict) {
        if (cx < 42f || cx > 854f || cy < 84f || cy > 446f) return false;
        double footR = strict ? 24.0 : 18.0;
        if (controller.isPointBlocked(cx, cy, footR)) return false;
        if (strict && controller.isPointBlocked(cx, cy - 16.0, 18.0)) return false;
        if (isAndrewCollidingForkliftVisual(cx, cy, strict ? 12f : 4f)) return false;
        if (strict) {
            Player p1 = controller.getPlayer();
            if (Math.hypot(cx - p1.getX(), cy - p1.getY()) < 44.0) return false;
            if (controller.isCoopMode()) {
                Player p2 = controller.getPlayer2();
                if (Math.hypot(cx - p2.getX(), cy - p2.getY()) < 44.0) return false;
            }
        }
        return true;
    }

    private float[] findOpenStandSpotNear(float targetX, float targetY, float fromX, float fromY) {
        float[] radii = { 62f, 76f, 92f, 108f, 126f, 144f };
        for (int pass = 0; pass < 2; pass++) {
            boolean strict = (pass == 0);
            for (float r : radii) {
                boolean found = false;
                float bestX = 64f, bestY = 240f;
                float bestScore = Float.MAX_VALUE;
                for (int a = 0; a < 20; a++) {
                    double ang = a * (Math.PI * 2.0 / 20.0);
                    float cx = targetX + (float) (Math.cos(ang) * r);
                    float cy = targetY + (float) (Math.sin(ang) * r);
                    if (!isAndrewSpotClear(cx, cy, strict)) continue;
                    float distFromCur = (float) Math.hypot(cx - fromX, cy - fromY);
                    float frontBias = (cy >= targetY + 12f) ? -14f : 10f;
                    float score = distFromCur + frontBias;
                    if (score < bestScore) {
                        bestScore = score;
                        bestX = cx;
                        bestY = cy;
                        found = true;
                    }
                }
                if (found) return new float[]{ bestX, bestY };
            }
        }
        return findAndrewFloorSpot();
    }

    private void planAndrewPathTo(float goalX, float goalY) {
        andrewPath.clear();
        andrewTargetX = goalX;
        andrewTargetY = goalY;

        float startX = Math.max(30f, Math.min(860f, andrewX));
        float startY = Math.max(74f, Math.min(454f, andrewY));
        if (Math.hypot(goalX - startX, goalY - startY) <= 18f) {
            andrewPath.add(new float[]{ goalX, goalY });
            return;
        }

        int cell = 20;
        int cols = 45, rows = 26;
        int sCol = Math.max(1, Math.min(cols - 2, (int) (startX / cell)));
        int sRow = Math.max(4, Math.min(rows - 3, (int) (startY / cell)));
        int gCol = Math.max(1, Math.min(cols - 2, (int) (goalX / cell)));
        int gRow = Math.max(4, Math.min(rows - 3, (int) (goalY / cell)));

        boolean[][] vis = new boolean[rows][cols];
        int[][] pR = new int[rows][cols];
        int[][] pC = new int[rows][cols];
        java.util.Queue<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{ sRow, sCol });
        vis[sRow][sCol] = true;

        int[] dR = { -1, 1, 0, 0 };
        int[] dC = { 0, 0, -1, 1 };
        int bR = sRow, bC = sCol;
        double bDist = Math.hypot(sCol - gCol, sRow - gRow);

        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int r = cur[0], c = cur[1];
            if (r == gRow && c == gCol) { bR = r; bC = c; break; }
            double d = Math.hypot(c - gCol, r - gRow);
            if (d < bDist) { bDist = d; bR = r; bC = c; }

            for (int i = 0; i < 4; i++) {
                int nr = r + dR[i], nc = c + dC[i];
                if (nr < 4 || nr >= rows - 2 || nc < 1 || nc >= cols - 2 || vis[nr][nc]) continue;
                float wx = nc * cell + 10f;
                float wy = nr * cell + 10f;
                if (controller.isPointBlocked(wx, wy, 19.0) || isAndrewCollidingForkliftVisual(wx, wy, 4f)) continue;
                vis[nr][nc] = true;
                pR[nr][nc] = r;
                pC[nr][nc] = c;
                q.add(new int[]{ nr, nc });
            }
        }

        List<float[]> rev = new ArrayList<>();
        int trR = bR, trC = bC;
        while (!(trR == sRow && trC == sCol)) {
            rev.add(new float[]{ trC * cell + 10f, trR * cell + 10f });
            int pr = pR[trR][trC], pc = pC[trR][trC];
            trR = pr;
            trC = pc;
        }
        for (int i = rev.size() - 1; i >= 0; i--) {
            andrewPath.add(rev.get(i));
        }
        andrewPath.add(new float[]{ goalX, goalY });
    }

    private boolean isAndrewWalkingPath() {
        return !andrewPath.isEmpty() || Math.hypot(andrewTargetX - andrewX, andrewTargetY - andrewY) > 4f;
    }

    private void stepAndrewAlongPath(float dt, float speed) {
        float rem = speed * dt;
        while (rem > 0f && !andrewPath.isEmpty()) {
            float[] wp = andrewPath.peek();
            float dx = wp[0] - andrewX;
            float dy = wp[1] - andrewY;
            float dist = (float) Math.hypot(dx, dy);
            if (dist <= rem) {
                andrewX = wp[0];
                andrewY = wp[1];
                andrewPath.poll();
                rem -= dist;
            } else {
                andrewX += (dx / dist) * rem;
                andrewY += (dy / dist) * rem;
                rem = 0f;
            }
            if (dist > 0.5f) {
                if (Math.abs(dx) >= Math.abs(dy)) {
                    andrewFacing = (dx >= 0f) ? Direction.RIGHT : Direction.LEFT;
                } else {
                    andrewFacing = (dy >= 0f) ? Direction.DOWN : Direction.UP;
                }
            }
        }
        andrewWalkCycle += dt * (speed > 180f ? 14.0f : 10.5f);
    }

    private void faceAndrewToward(float tx, float ty) {
        double dx = tx - andrewX;
        double dy = ty - andrewY;
        if (Math.hypot(dx, dy) < 2.0) {
            andrewFacing = Direction.DOWN;
            return;
        }
        if (Math.abs(dx) >= Math.abs(dy)) {
            andrewFacing = (dx >= 0) ? Direction.RIGHT : Direction.LEFT;
        } else {
            andrewFacing = (dy >= 0) ? Direction.DOWN : Direction.UP;
        }
    }

    private void spawnTutorialDemoParticles(float cx, float cy, ParticleKind kind, int count) {
        for (int i = 0; i < count; i++) {
            double ang = -Math.PI * (0.05 + Math.random() * 0.90);
            float spd = 48f + (float) (Math.random() * 92.0);
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 18.0),
                    cy + (float) ((Math.random() - 0.5) * 14.0),
                    (float) (Math.cos(ang) * spd),
                    (float) (Math.sin(ang) * spd) - 18f,
                    (kind == ParticleKind.BURN) ? -18f : 210f,
                    0.34f + (float) (Math.random() * 0.24f),
                    11f + (float) (Math.random() * 6f), kind));
        }
    }

    private void performAndrewStepAction(TutorialStep step) {
        if (step == null || step.demoAction == AndrewDemoAction.NONE) return;
        faceAndrewToward(step.focusX, step.focusY);

        switch (step.demoAction) {
            case WAVE -> {
                andrewActionHopTimer = 0.28f;
                playSfx(assets.sfxGrab, 1.15f, 0.65f);
            }
            case GRAB_ITEM -> {
                andrewActionHopTimer = 0.24f;
                if (step.demoRealItem != null && controller.getBeltItems().remove(step.demoRealItem)) {
                    step.demoRealItem.stopProjectile();
                    step.demoRealItem.clearSpawnDrop();
                    andrewHeldRealItem = step.demoRealItem;
                }
                andrewDemoItemTag = step.demoItemTag;
                playSfx(assets.sfxGrab, 1.1f);
                spawnTutorialDemoParticles(step.focusX, step.focusY, ParticleKind.DUST, 5);
                controller.getPopups().add(new FloatingText("GRABBED!", step.focusX - 28f, step.focusY - 26f, java.awt.Color.YELLOW));
            }
            case DROP_IN_BIN -> {
                andrewActionHopTimer = 0.26f;
                StorageBay bay = (step.demoBinType != null) ? findBayByType(step.demoBinType) : null;
                if (andrewHeldRealItem != null && bay != null) {
                    try {
                        bay.accept(andrewHeldRealItem);
                    } catch (Exception ignored) {}
                    andrewHeldRealItem = null;
                }
                andrewDemoItemTag = null;
                playSfx(assets.sfxBinCorrect, 1.0f);
                spawnTutorialDemoParticles(step.focusX, step.focusY - 6f, ParticleKind.SPARK, 7);
                controller.getPopups().add(new FloatingText("SORTED!", step.focusX - 24f, step.focusY - 30f, java.awt.Color.GREEN));
            }
            case LOAD_MACHINE -> {
                andrewActionHopTimer = 0.26f;
                WorkStation ws = (step.demoStationType != null) ? findStationByType(step.demoStationType) : null;
                if (andrewHeldRealItem != null && ws != null && ws.isEmpty() && !ws.isBroken()) {
                    ws.placeItem(andrewHeldRealItem);
                    andrewHeldRealItem = null;
                }
                andrewDemoItemTag = null;
                playSfx(assets.sfxGrab, 1.18f);
                ParticleKind pk = (step.demoStationType == StationType.WASHER) ? ParticleKind.SPLASH : ParticleKind.SPARK;
                spawnTutorialDemoParticles(step.focusX, step.focusY - 6f, pk, 7);
                controller.getPopups().add(new FloatingText("LOADED!", step.focusX - 24f, step.focusY - 32f, java.awt.Color.CYAN));
            }
            case WAKE_FORKLIFT -> {
                // Forklift stays asleep while Andrew explains; the scream fires after the awkward pause
            }
            case WAKE_FORKLIFT_SHOUT -> {
                andrewActionHopTimer = 0.34f;
                forkliftJumpTimer = 0.50f;
                countdownShake = 18.0f;
                playSfx(assets.sfxCountdownGo, 1.12f, 0.90f);
                playSfx(assets.sfxIntroJump, 1.18f, 0.85f);
                spawnTutorialDemoParticles(step.focusX, step.focusY + 14f, ParticleKind.DUST, 10);
                spawnTutorialDemoParticles(step.focusX, step.focusY - 14f, ParticleKind.SPARK, 10);
                controller.getPopups().add(new FloatingText("WAKE UP!", andrewX - 34f, andrewY - 48f, java.awt.Color.YELLOW));
            }
            case INSPECT_INCINERATOR -> {
                andrewActionHopTimer = 0.26f;
                playSfx(assets.sfxIncineratorBurn, 1.05f, 0.45f);
                spawnTutorialDemoParticles(step.focusX, step.focusY - 4f, ParticleKind.BURN, 9);
            }
            case INSPECT_BELT -> {
                andrewActionHopTimer = 0.26f;
                playSfx(assets.sfxGrab, 1.25f, 0.72f);
                spawnTutorialDemoParticles(step.focusX, step.focusY, ParticleKind.SPARK, 6);
            }
            default -> {}
        }
    }

    private float[] findAndrewFloorSpot() {
        float[][] candidates = {
                { 64f, 240f }, { 64f, 200f }, { 64f, 285f }, { 64f, 330f },
                { 64f, 155f }, { 96f, 240f }, { 96f, 310f }, { 96f, 175f }
        };
        for (float[] c : candidates) {
            if (!controller.isPointBlocked(c[0], c[1], 18)) {
                return c;
            }
        }
        return new float[]{ 64f, 240f };
    }

    private void summonAndrewToFloor(boolean waitForProcessedSort) {
        if (andrewFloorState == AndrewFloorState.HIDDEN || andrewFloorState == AndrewFloorState.WALKING_OUT) {
            boolean doIntroJump = (controller.getCurrentLevel().getLevelNumber() == 1
                    && !shownAndrewIntroThisShift && andrewFloorState == AndrewFloorState.HIDDEN);
            float[] spot;
            if (controller.getCurrentLevel().getLevelNumber() == 1 && !shownAndrewIntroThisShift) {
                Player p1 = controller.getPlayer();
                spot = findOpenStandSpotNear((float) p1.getX() - 56f, (float) p1.getY(), 58f, (float) p1.getY());
            } else {
                spot = findAndrewFloorSpot();
            }

            if (doIntroJump) {
                andrewX = -46f;
                andrewY = spot[1];
                andrewTargetX = spot[0];
                andrewTargetY = spot[1];
                andrewEntranceTimer = 0f;
                andrewCallStage = 0;
                andrewJumpHeight = 0f;
                andrewFacing = Direction.RIGHT;
                andrewFloorState = AndrewFloorState.CALLING_OUT;
            } else {
                if (andrewFloorState == AndrewFloorState.HIDDEN) {
                    andrewX = -38f;
                    andrewY = spot[1];
                }
                andrewFloorState = AndrewFloorState.WALKING_IN;
                andrewFacing = Direction.RIGHT;
                planAndrewPathTo(spot[0], spot[1]);
            }
        }
        if (waitForProcessedSort) andrewWaitingForProcessedSort = true;
        andrewExitDelay = -1f;
    }

    private void dismissAndrewToExit() {
        if (andrewFloorState != AndrewFloorState.HIDDEN && andrewFloorState != AndrewFloorState.WALKING_OUT) {
            andrewFloorState = AndrewFloorState.WALKING_OUT;
            andrewWaitingForProcessedSort = false;
            andrewExitDelay = -1f;
            andrewPendingTossTypes.clear();
            float[] leftDoor = findAndrewFloorSpot();
            planAndrewPathTo(leftDoor[0], leftDoor[1]);
        }
    }

    private void triggerAndrewPowerUpToss(List<PowerUpType> types) {
        if (types == null || types.isEmpty()) return;
        boolean alreadyOnFloor = (andrewFloorState == AndrewFloorState.PRESENT);
        andrewStayAfterToss = alreadyOnFloor;
        andrewPendingTossTypes.clear();
        andrewPendingTossTypes.addAll(types);
        andrewTossHoldTimer = 0f;

        if (!alreadyOnFloor) {
            float[] entry = findAndrewFloorSpot();
            andrewX = -28f;
            andrewY = entry[1];
        }

        float[] plan = controller.findClearPowerUpThrowPlan(Math.max(48f, andrewX), andrewY);
        andrewTossGoalX = plan[2];
        andrewTossGoalY = plan[3];

        // If already standing at a completely clear angle, toss the whole batch right away
        if (alreadyOnFloor && controller.isPowerUpThrowPathClear(andrewX, andrewY, andrewTossGoalX, andrewTossGoalY)) {
            faceAndrewToward(andrewTossGoalX, andrewTossGoalY);
            andrewActionHopTimer = 0.28f;
            controller.spawnAndrewTossedPowerUpsTo(andrewPendingTossTypes, andrewX, andrewY, andrewTossGoalX, andrewTossGoalY);
            andrewPendingTossTypes.clear();
            playSfx(assets.sfxThrow, 1.15f);
            return;
        }

        andrewFloorState = AndrewFloorState.TOSS_IN;
        planAndrewPathTo(plan[0], plan[1]);
        String callout = (types.size() > 1)
                ? "Special delivery!"
                : (types.get(0) == PowerUpType.COFFEE ? "Fresh brew!" : "Heads up!");
        controller.getPopups().add(new FloatingText(callout, Math.max(16f, andrewX), Math.max(74f, andrewY - 34f), java.awt.Color.YELLOW));
        playSfx(assets.sfxGrab, 1.25f, 0.72f);
    }

    private void maybeSummonAndrewForStageStart() {
        if (controller.isEndlessMode()) {
            if (!controller.isTutEndlessDone()) {
                summonAndrewToFloor(false);
            }
            return;
        }
        int lvlNum = controller.getCurrentLevel().getLevelNumber();
        if (lvlNum == 1 && (!controller.isTutSortingDone() || !controller.isTutSpeedUpDone())) {
            summonAndrewToFloor(false);
        } else if ((lvlNum == FacilityLevel.DISMANTLER_UNLOCK_LEVEL && !controller.isTutDismantlerDone())
                || (lvlNum == FacilityLevel.WASHER_UNLOCK_LEVEL && !controller.isTutWasherDone())
                || (lvlNum == FacilityLevel.NEUTRALIZER_UNLOCK_LEVEL && !controller.isTutNeutralizerDone())) {
            summonAndrewToFloor(true);
        }
    }

    private void updateAndrewOnFloor(float dt) {
        if (andrewActionHopTimer > 0f) {
            andrewActionHopTimer = Math.max(0f, andrewActionHopTimer - dt);
        }
        if (andrewFloorState == AndrewFloorState.HIDDEN) return;
        if (controller.isGameOver() || controller.isGameWon()) return;

        // During an active tutorial step, Andrew walks right up to the focused object and interacts with it!
        if (activeTutorialStep != null) {
            if (!andrewPath.isEmpty()) {
                stepAndrewAlongPath(dt, 230f);
                if (andrewPath.isEmpty()) {
                    andrewWalkCycle = 0f;
                    if (!andrewStepActionDone) {
                        andrewStepActionDone = true;
                        performAndrewStepAction(activeTutorialStep);
                    }
                }
            } else {
                andrewWalkCycle = 0f;
                if (andrewLookTargetX >= 0f) {
                    faceAndrewToward(andrewLookTargetX, andrewLookTargetY);
                }
                if (!andrewStepActionDone) {
                    andrewStepActionDone = true;
                    performAndrewStepAction(activeTutorialStep);
                }
            }
            return;
        }

        switch (andrewFloorState) {
            case CALLING_OUT -> {
                andrewEntranceTimer += dt;
                facePlayersTowardAndrew();
                if (andrewCallStage == 0 && andrewEntranceTimer >= 0.08f) {
                    andrewCallStage = 1;
                    playSfx(assets.sfxGrab, 1.25f, 0.72f);
                    controller.getPopups().add(new FloatingText("Hey!", 14f, Math.max(76f, andrewY - 26f), java.awt.Color.YELLOW));
                } else if (andrewCallStage == 1 && andrewEntranceTimer >= 0.72f) {
                    andrewCallStage = 2;
                    playSfx(assets.sfxGrab, 1.38f, 0.78f);
                    controller.getPopups().add(new FloatingText("Hey there!", 16f, Math.max(76f, andrewY - 38f), java.awt.Color.YELLOW));
                }
                if (andrewEntranceTimer >= 1.38f) {
                    andrewFloorState = AndrewFloorState.JUMPING_IN;
                    andrewEntranceTimer = 0f;
                    andrewJumpStartX = -46f;
                    andrewJumpEndX = 58f;
                    andrewFacing = Direction.RIGHT;
                    playSfx(assets.sfxIntroJump, 1.05f, 0.78f);
                }
            }
            case JUMPING_IN -> {
                andrewEntranceTimer += dt;
                facePlayersTowardAndrew();
                float jt = Math.min(1f, andrewEntranceTimer / 0.46f);
                andrewX = andrewJumpStartX + (andrewJumpEndX - andrewJumpStartX) * jt;
                andrewJumpHeight = (float) Math.sin(jt * Math.PI) * 46f;
                andrewFacing = Direction.RIGHT;
                andrewWalkCycle += dt * 11.5f;
                if (jt >= 1f) {
                    andrewX = andrewJumpEndX;
                    andrewJumpHeight = 0f;
                    andrewFloorState = AndrewFloorState.WALKING_IN;
                    playSfx(assets.sfxFootstep, 0.95f, 0.85f);
                    spawnTutorialDemoParticles(andrewX, andrewY + 14f, ParticleKind.DUST, 6);
                    planAndrewPathTo(andrewTargetX, andrewTargetY);
                }
            }
            case WALKING_IN -> {
                if (controller.getCurrentLevel().getLevelNumber() == 1 && !shownAndrewIntroThisShift) {
                    facePlayersTowardAndrew();
                }
                if (!andrewPath.isEmpty()) {
                    stepAndrewAlongPath(dt, 165f);
                } else {
                    andrewWalkCycle = 0f;
                    andrewFloorState = AndrewFloorState.PRESENT;
                }
            }
            case PRESENT -> {
                andrewWalkCycle = 0f;
                Player p1 = controller.getPlayer();
                faceAndrewToward((float) p1.getX(), (float) p1.getY());
                if (andrewExitDelay > 0f && !victoryCelebrationActive) {
                    andrewExitDelay -= dt;
                    if (andrewExitDelay <= 0f) {
                        dismissAndrewToExit();
                    }
                }
            }
            case TOSS_IN -> {
                if (!andrewPath.isEmpty()) {
                    stepAndrewAlongPath(dt, 215f);
                } else {
                    andrewWalkCycle = 0f;
                    faceAndrewToward(andrewTossGoalX, andrewTossGoalY);
                    andrewActionHopTimer = 0.28f;
                    if (!andrewPendingTossTypes.isEmpty()) {
                        controller.spawnAndrewTossedPowerUpsTo(andrewPendingTossTypes, andrewX, andrewY, andrewTossGoalX, andrewTossGoalY);
                        andrewPendingTossTypes.clear();
                        playSfx(assets.sfxThrow, 1.15f);
                    }
                    andrewTossHoldTimer = 0.65f;
                    andrewFloorState = AndrewFloorState.TOSS_HOLD;
                }
            }
            case TOSS_HOLD -> {
                andrewWalkCycle = 0f;
                faceAndrewToward((float) controller.getPlayer().getX(), (float) controller.getPlayer().getY());
                andrewTossHoldTimer -= dt;
                if (andrewTossHoldTimer <= 0f) {
                    if (andrewStayAfterToss) {
                        andrewStayAfterToss = false;
                        andrewFloorState = AndrewFloorState.PRESENT;
                    } else {
                        dismissAndrewToExit();
                    }
                }
            }
            case WALKING_OUT -> {
                if (!andrewPath.isEmpty()) {
                    stepAndrewAlongPath(dt, 175f);
                } else {
                    andrewFacing = Direction.LEFT;
                    andrewWalkCycle += dt * 11.0f;
                    andrewX -= 150f * dt;
                    if (andrewX <= -48f) {
                        andrewX = -48f;
                        andrewWalkCycle = 0f;
                        andrewFloorState = AndrewFloorState.HIDDEN;
                    }
                }
            }
            default -> {}
        }
    }

    private void startTutorialStep(TutorialStep step) {
        if (step == null) return;
        resetAllThrowCharges();
        controller.clearScreenShake();
        if (activeTutorialStep == null) {
            tutorialFocusX = step.focusX;
            tutorialFocusY = step.focusY;
        }
        activeTutorialStep = step;
        if (step.hasTrail) {
            lingeringTrailStep = step;
            tutorialTrailFadeTimer = 1.6f;
        }
        tutorialRevealChars = 0f;
        tutorialInputLock = 0.28f;

        andrewStepActionDone = false;
        andrewLookTargetX = step.focusX;
        andrewLookTargetY = step.focusY;
        if (step.demoAction != AndrewDemoAction.NONE) {
            if (andrewFloorState == AndrewFloorState.HIDDEN) {
                andrewX = -32f;
                andrewY = Math.max(84f, Math.min(440f, step.focusY));
            }
            andrewFloorState = AndrewFloorState.PRESENT;
            if (step.demoAction == AndrewDemoAction.WAVE || step.demoAction == AndrewDemoAction.WAKE_FORKLIFT_SHOUT) {
                andrewPath.clear();
                andrewTargetX = andrewX;
                andrewTargetY = andrewY;
                if (step.demoAction == AndrewDemoAction.WAVE) {
                    Player p1 = controller.getPlayer();
                    andrewLookTargetX = (float) p1.getX();
                    andrewLookTargetY = (float) p1.getY();
                }
                facePlayersTowardAndrew();
                andrewStepActionDone = true;
                performAndrewStepAction(step);
            } else {
                float[] stand = findOpenStandSpotNear(step.focusX, step.focusY, andrewX, andrewY);
                planAndrewPathTo(stand[0], stand[1]);
                if (andrewPath.isEmpty()) {
                    andrewStepActionDone = true;
                    performAndrewStepAction(step);
                }
            }
        } else {
            andrewStepActionDone = true;
            andrewPath.clear();
            facePlayersTowardAndrew();
        }
        playSfx(assets.sfxClick, 1.15f);
    }

    private void queueTutorialSequence(TutorialStep... steps) {
        queueTutorialSequence(true, steps);
    }

    private void queueTutorialSequence(boolean recordForReplay, TutorialStep... steps) {
        if (recordForReplay) {
            lastTutorialSequence.clear();
        }
        for (TutorialStep s : steps) {
            if (s != null) {
                tutorialSteps.add(s);
                if (recordForReplay) {
                    lastTutorialSequence.add(s);
                }
            }
        }
        if (activeTutorialStep == null && !tutorialSteps.isEmpty()) {
            startTutorialStep(tutorialSteps.poll());
        }
    }

    private void advanceTutorialDialogue() {
        if (activeTutorialStep == null || tutorialInputLock > 0f) return;
        int totalVisible = countVisibleMarkupChars(activeTutorialStep.body);
        if (tutorialRevealChars < totalVisible) {
            tutorialRevealChars = totalVisible;
            playSfx(assets.sfxClick, 1.05f);
            return;
        }
        // If player clicks Continue while Andrew is still walking, finish his demonstration cleanly
        if (!andrewStepActionDone && activeTutorialStep.demoAction != AndrewDemoAction.NONE) {
            andrewX = andrewTargetX;
            andrewY = andrewTargetY;
            andrewPath.clear();
            andrewWalkCycle = 0f;
            andrewStepActionDone = true;
            performAndrewStepAction(activeTutorialStep);
        }
        if (activeTutorialStep.hasTrail) {
            lingeringTrailStep = activeTutorialStep;
            tutorialTrailFadeTimer = 1.6f;
        }
        Runnable doneHook = activeTutorialStep.onComplete;
        if (activeTutorialStep.demoAction == AndrewDemoAction.WAKE_FORKLIFT) {
            activeTutorialStep = null;
            forkliftWakePauseTimer = 2.05f;
            forkliftWakeSnorePlayed = false;
            forkliftWakePendingOnComplete = doneHook;
            playSfx(assets.sfxClick, 0.95f);
            return;
        }
        if (doneHook != null) doneHook.run();
        if (!tutorialSteps.isEmpty()) {
            startTutorialStep(tutorialSteps.poll());
        } else {
            activeTutorialStep = null;
            andrewDemoItemTag = null;
            if (andrewHeldRealItem != null) {
                andrewHeldRealItem.setPosition(andrewX - 23f, andrewY - 23f);
                controller.getThrownItems().add(andrewHeldRealItem);
                andrewHeldRealItem = null;
            }
            playSfx(assets.sfxSuccess, 1.08f);
        }
    }

    private boolean updateTutorialState(float dt) {
        if (forkliftWakePauseTimer > 0f) {
            controller.getPopups().removeIf(FloatingText::update);
            if (andrewFloorState != AndrewFloorState.HIDDEN) {
                facePlayersTowardAndrew();
            }
            tutorialZoomProgress = Math.min(1f, tutorialZoomProgress + dt * 3.4f);
            float fx = controller.getForkliftX() + 46f;
            float fy = controller.getForkliftY() + 28f;
            tutorialFocusX += (fx - tutorialFocusX) * Math.min(1f, dt * 8.5f);
            tutorialFocusY += (fy - tutorialFocusY) * Math.min(1f, dt * 8.5f);
            forkliftWakePauseTimer -= dt;
            if (!forkliftWakeSnorePlayed && forkliftWakePauseTimer <= 1.35f) {
                forkliftWakeSnorePlayed = true;
                playSfx(assets.sfxForkliftSnore, 1.0f, 0.90f);
            }
            if (forkliftWakePauseTimer <= 0f) {
                forkliftWakePauseTimer = 0f;
                forkliftForceAwakeVisual = true;
                Runnable finishHook = forkliftWakePendingOnComplete;
                forkliftWakePendingOnComplete = null;
                TutorialStep shoutStep = new TutorialStep(
                        "",
                        "WAKE UP!",
                        fx, fy, 118f, 88f,
                        assets.forkliftTexture, Color.ORANGE,
                        () -> {
                            forkliftForceAwakeVisual = false;
                            controller.tryDispatchForklift();
                            if (finishHook != null) finishHook.run();
                        }
                ).withDemo(AndrewDemoAction.WAKE_FORKLIFT_SHOUT, null, null, null, null);
                startTutorialStep(shoutStep);
            }
            return true;
        }
        if (activeTutorialStep != null) {
            controller.getPopups().removeIf(FloatingText::update);
            if (andrewFloorState != AndrewFloorState.HIDDEN) {
                facePlayersTowardAndrew();
            }
            tutorialZoomProgress = Math.min(1f, tutorialZoomProgress + dt * 3.4f);
            float goalFocusX = activeTutorialStep.focusX;
            float goalFocusY = activeTutorialStep.focusY;
            if (!andrewStepActionDone && isAndrewWalkingPath()) {
                goalFocusX = andrewX * 0.65f + activeTutorialStep.focusX * 0.35f;
                goalFocusY = andrewY * 0.65f + activeTutorialStep.focusY * 0.35f;
            }
            tutorialFocusX += (goalFocusX - tutorialFocusX) * Math.min(1f, dt * 8.5f);
            tutorialFocusY += (goalFocusY - tutorialFocusY) * Math.min(1f, dt * 8.5f);
            tutorialRevealChars = Math.min(countVisibleMarkupChars(activeTutorialStep.body), tutorialRevealChars + dt * 62f);
            if (tutorialInputLock > 0f) tutorialInputLock = Math.max(0f, tutorialInputLock - dt);
            return true;
        }
        if (tutorialTrailFadeTimer > 0f) {
            tutorialTrailFadeTimer = Math.max(0f, tutorialTrailFadeTimer - dt);
            if (tutorialTrailFadeTimer <= 0f) lingeringTrailStep = null;
        }
        if (tutorialZoomProgress > 0f) {
            tutorialZoomProgress = Math.max(0f, tutorialZoomProgress - dt * 3.6f);
            return tutorialZoomProgress > 0.02f;
        }
        return false;
    }

    private WorkStation findStationByType(StationType type) {
        for (WorkStation ws : controller.getStations()) {
            if (ws.getType() == type) return ws;
        }
        return null;
    }

    private StorageBay findBayByType(BinType type) {
        for (StorageBay bay : controller.getBays()) {
            if (bay.getType() == type) return bay;
        }
        return null;
    }

    private StorageBay findReadyBay() {
        for (StorageBay bay : controller.getBays()) {
            if (bay.isReadyToHaul() && !bay.isBeingHauled()) return bay;
        }
        return null;
    }

    private double getBeltProgress(WasteItem item) {
        int sx = controller.getBeltStartX(), sy = controller.getBeltStartY();
        int ex = controller.getBeltEndX(), ey = controller.getBeltEndY();
        double bdx = ex - sx;
        double bdy = ey - sy;
        double lenSq = Math.max(1.0, bdx * bdx + bdy * bdy);
        return ((item.getX() - sx) * bdx + (item.getY() - sy) * bdy) / lenSq;
    }

    private boolean isWaitingForInitialTutorialItem() {
        if (activeTutorialStep != null || tutorialZoomProgress > 0.02f) return false;
        if (controller.isEndlessMode()) {
            return !controller.isTutEndlessDone() && !shownEndlessTutThisShift;
        }
        int lvlNum = controller.getCurrentLevel().getLevelNumber();
        if (lvlNum == 1) {
            return !controller.isTutSortingDone() && (!shownAndrewIntroThisShift || shownSortingTutBins.isEmpty());
        }
        if (lvlNum == FacilityLevel.DISMANTLER_UNLOCK_LEVEL) {
            return !controller.isTutDismantlerDone() && !shownMachineTutThisShift;
        }
        if (lvlNum == FacilityLevel.WASHER_UNLOCK_LEVEL) {
            return !controller.isTutWasherDone() && !shownMachineTutThisShift;
        }
        if (lvlNum == FacilityLevel.NEUTRALIZER_UNLOCK_LEVEL) {
            return !controller.isTutNeutralizerDone() && !shownMachineTutThisShift;
        }
        return false;
    }

    private void checkTutorialTriggers() {
        if (activeTutorialStep != null || isGameplayPausedByTransition() || goBannerTimer > 0.12f
                || controller.isGameOver() || controller.isGameWon()) return;

        if (controller.isEndlessMode()) {
            if (!controller.isTutEndlessDone() && !shownEndlessTutThisShift) {
                if (andrewFloorState == AndrewFloorState.HIDDEN) {
                    summonAndrewToFloor(false);
                }
                if (andrewFloorState != AndrewFloorState.PRESENT) return;

                shownEndlessTutThisShift = true;
                facePlayersTowardAndrew();

                float beltCx = (controller.getBeltStartX() + controller.getBeltEndX()) * 0.5f + 23f;
                float beltCy = (controller.getBeltStartY() + controller.getBeltEndY()) * 0.5f + 23f;
                boolean horiz = Math.abs(controller.getBeltEndX() - controller.getBeltStartX())
                        >= Math.abs(controller.getBeltEndY() - controller.getBeltStartY());

                WorkStation focusWs = findStationByType(StationType.DISMANTLER);
                if (focusWs == null && !controller.getStations().isEmpty()) {
                    focusWs = controller.getStations().get(0);
                }
                float wsX = (focusWs != null) ? ((float) focusWs.getX() + 42f) : 420f;
                float wsY = (focusWs != null) ? ((float) focusWs.getY() + 36f) : 220f;

                float fkX = controller.getForkliftX() + 46f;
                float fkY = controller.getForkliftY() + 28f;
                float incX = controller.getBeltEndX() + 24f;
                float incY = controller.getBeltEndY() + 24f;

                StorageBay focusBay = findBayByType(BinType.RECYCLABLE);
                float bayX = (focusBay != null) ? (focusBay.getX() + 44f) : 809f;
                float bayY = (focusBay != null) ? (focusBay.getY() + 36f) : 200f;

                setAndrewReminder(
                        "Endless Overtime runs in 90 second waves with floor rot and machine wear. Grab my free [#FFD93D]power ups[] every 10 clean sorts or after each wave, and stack them to push your record!",
                        assets.getItemSprite(PowerUpType.COFFEE.displayTag), Color.GOLD);

                Runnable finishEndlessTut = () -> {
                    controller.setTutEndlessDone(true);
                    SaveManager.save(controller);
                    andrewExitDelay = 0.85f;
                };

                queueTutorialSequence(
                        new TutorialStep(
                                "",
                                "Welcome to Endless Overtime! Unlike regular five minute shifts, you will face nonstop 90 second waves with rising haul quotas.",
                                andrewX, andrewY - 12f, 0f, 0f,
                                null, Color.GOLD, null)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null),
                        new TutorialStep(
                                "",
                                "Clear each wave quota before time runs out to earn a 30 second breather and heal 15% HP. Every new wave shuffles the floor layout and adds a new modifier.",
                                beltCx, beltCy, horiz ? 110f : 64f, horiz ? 64f : 110f,
                                assets.beltHorizontalTexture, Color.CYAN, null)
                                .withDemo(AndrewDemoAction.INSPECT_BELT, null, null, null, null),
                        new TutorialStep(
                                "",
                                "Watch out for two new rules here. Trash left sitting on the floor will rot for 5% HP, and machines wear down after each cycle so keep them repaired.",
                                wsX, wsY, 92f, 80f,
                                assets.getStationSprite(StationType.DISMANTLER), Color.ORANGE, null)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null),
                        new TutorialStep(
                                "",
                                "To help you survive, I will toss a free [#FFD93D]power up[] every 10 clean sorts and a set of three after every cleared wave. Tap Action to use one, or hold Action to throw it.",
                                andrewX, andrewY - 12f, 0f, 0f,
                                assets.getItemSprite(PowerUpType.COFFEE.displayTag), Color.GOLD, null)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null),
                        new TutorialStep(
                                "",
                                "Give [#FFD93D]Hot Coffee[] to the forklift driver so he hauls full bins automatically. Toss a [#FFD93D]Supercharger[] to CleanerBot to double his speed and cut his delay.",
                                fkX, fkY, 118f, 88f,
                                assets.getItemSprite(PowerUpType.SUPERCHARGER.displayTag), Color.GOLD, null)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null),
                        new TutorialStep(
                                "",
                                "Drink a [#D470FF]Chrono Can[] to slow time, the belt, and the music while you move at full speed. Pop a [#3DF0FF]Cryo Extinguisher[] to freeze the incinerator shut.",
                                incX, incY, 82f, 74f,
                                assets.getItemSprite(PowerUpType.ENERGY_CAN.displayTag), new Color(0.82f, 0.44f, 1.0f, 1f), null)
                                .withDemo(AndrewDemoAction.INSPECT_INCINERATOR, null, null, null, null),
                        new TutorialStep(
                                "",
                                "Use a [#FFD93D]Golden Wrench[] to fix a damaged machine or triple all machine speeds. Keep [#42F57E]Medkits[] for 20% HP, and stamp bins with a [#FFD93D]Golden Stamp[] for double haul.",
                                bayX, bayY, 94f, 78f,
                                assets.getItemSprite(PowerUpType.GOLDEN_STAMP.displayTag), Color.GREEN, null)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null),
                        new TutorialStep(
                                "",
                                "Unused power ups and active buffs carry right into the next wave, and extra uses stack more time. Good luck setting a new record!",
                                andrewX, andrewY - 12f, 0f, 0f,
                                assets.getItemSprite(PowerUpType.GOLDEN_WRENCH.displayTag), Color.CYAN, finishEndlessTut)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null)
                );
            }
            return;
        }

        if (!controller.isTutSpeedUpDone() && !isWaitingForInitialTutorialItem()
                && controller.getTimerSpeedStage() >= 2) {
            if (andrewFloorState == AndrewFloorState.HIDDEN || andrewFloorState == AndrewFloorState.WALKING_OUT) {
                summonAndrewToFloor(false);
            }
            float sx = controller.getBeltStartX() + 23f;
            float sy = controller.getBeltStartY() + 23f;
            float ex = controller.getBeltEndX() + 23f;
            float ey = controller.getBeltEndY() + 23f;
            float beltCx = (sx + ex) * 0.5f;
            float beltCy = (sy + ey) * 0.5f;
            boolean horiz = Math.abs(ex - sx) >= Math.abs(ey - sy);
            setAndrewReminder(
                    "The belt speeds up as the shift timer drops! Stay sharp and clear items before they hit the [#FF7043]incinerator[].",
                    assets.beltHorizontalTexture, Color.ORANGE);
            queueTutorialSequence(new TutorialStep(
                    "",
                    "Heads up! The conveyor just kicked into [#FFA633]x2 speed[]! It gets faster as the shift timer drops, so stay sharp. You've got this!",
                    beltCx, beltCy, horiz ? 110f : 64f, horiz ? 64f : 110f,
                    assets.beltHorizontalTexture, Color.ORANGE,
                    () -> {
                        controller.setTutSpeedUpDone(true);
                        SaveManager.save(controller);
                        if (!andrewWaitingForProcessedSort) {
                            andrewExitDelay = 0.65f;
                        }
                    }
            ).withDemo(AndrewDemoAction.INSPECT_BELT, null, null, null, null));
            return;
        }

        int lvlNum = controller.getCurrentLevel().getLevelNumber();

        if (lvlNum == 1 && !controller.isTutSortingDone()) {
            if (!shownAndrewIntroThisShift) {
                if (andrewFloorState == AndrewFloorState.HIDDEN) {
                    summonAndrewToFloor(false);
                }
                if (andrewFloorState != AndrewFloorState.PRESENT) {
                    return;
                }
                shownAndrewIntroThisShift = true;
                facePlayersTowardAndrew();
                String welcomeLine = controller.isCoopMode()
                        ? "Hey, you two must be new here! I'm Andrew, your coworker on the floor and the facility mechanic."
                        : "Hey, you must be new here! I'm Andrew, your coworker on the floor and the facility mechanic.";
                setAndrewReminder(
                        "Grab trash off the belt and walk right up to drop it in the matching bin. Ask me anytime if you need a refresher!",
                        null, Color.CYAN);
                queueTutorialSequence(
                        new TutorialStep(
                                "",
                                welcomeLine,
                                andrewX, andrewY - 12f, 0f, 0f,
                                null, Color.GOLD, null)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null),
                        new TutorialStep(
                                "",
                                "Welcome to Coastal Dock MRF! Let me handle the first piece of each trash type so you can see how it works. Walk up and ask me anytime!",
                                andrewX, andrewY - 12f, 0f, 0f,
                                null, Color.CYAN, null)
                                .withDemo(AndrewDemoAction.WAVE, null, null, null, null)
                );
                return;
            }

            if (!shownForkliftTut && controller.hasAnyFullBin()) {
                shownForkliftTut = true;
                float fx = controller.getForkliftX() + 46f;
                float fy = controller.getForkliftY() + 28f;
                setAndrewReminder(
                        "Whenever a bin reaches 4+ items, walk right up to the [#FFD93D]forklift[] and wake the driver so he hauls it out for your quota!",
                        assets.forkliftTexture, Color.GOLD);
                Runnable finishCheck = () -> {
                    if (shownSortingTutBins.size() >= 4) {
                        controller.setTutSortingDone(true);
                        SaveManager.save(controller);
                    }
                };
                queueTutorialSequence(new TutorialStep(
                        "",
                        "A bin has 4+ items and is ready to haul! Walk right up to the [#FFD93D]forklift[] like this and wake the driver so he hauls it out for your quota.",
                        fx, fy, 118f, 88f,
                        assets.forkliftTexture, Color.GOLD, finishCheck
                ).withDemo(AndrewDemoAction.WAKE_FORKLIFT, null, null, null, null));
                return;
            }

            // Let the player finish sorting their guaranteed practice item before Andrew demos the next bin
            if (playerPracticeItem != null) {
                return;
            }

            for (WasteItem item : controller.getBeltItems()) {
                BinType bin = item.getTargetBin();
                if (shownSortingTutBins.contains(bin)) continue;
                if (item.getSpawnDropTimer() <= 1) {
                    shownSortingTutBins.add(bin);
                    float ix = (float) item.getRenderX() + 23f;
                    float iy = (float) item.getRenderY() + 23f;
                    StorageBay targetBay = findBayByType(bin);
                    float bx = (targetBay != null) ? (targetBay.getX() + 44f) : 809f;
                    float by = (targetBay != null) ? (targetBay.getY() + 36f) : 108f;
                    String tag = item.getDisplayTag();
                    Texture itemTex = assets.getItemSprite(tag);
                    Texture bayTex = assets.getBaySprite(bin, 0, 4);
                    Runnable finishAndSpawnPractice = () -> {
                        playerPracticeItem = controller.enqueuePriorityTutorialItem(bin);
                        playerPracticeBin = bin;
                        playerPracticeWaitingSpawn = true;
                        playerPracticeWaitTimer = 0f;
                        if (shownSortingTutBins.size() >= 4 && shownForkliftTut) {
                            controller.setTutSortingDone(true);
                            SaveManager.save(controller);
                        }
                    };

                    switch (bin) {
                        case BIODEGRADABLE -> {
                            Color col = getBinHighlightColor(BinType.BIODEGRADABLE);
                            setAndrewReminder(
                                    "Food scraps like peels and spoiled fruit belong in the green [#38E67A]Biodegradable[] bin. Walk right up to drop them in!",
                                    bayTex, col);
                            queueTutorialSequence(
                                    new TutorialStep(
                                            "",
                                            "Food scraps like peels and spoiled fruit belong in the green [#38E67A]Biodegradable[] bin. Let me grab this one for you!",
                                            ix, iy, 50f, 50f,
                                            itemTex, col, null)
                                            .withDemo(AndrewDemoAction.GRAB_ITEM, item, tag, bin, null),
                                    new TutorialStep(
                                            "",
                                            "Walk right up to the [#38E67A]Biodegradable[] bin and drop it in like this. Throwing items at bins won't work! Now try the next one coming down the belt.",
                                            bx, by, 94f, 78f,
                                            bayTex, col, finishAndSpawnPractice)
                                            .withDemo(AndrewDemoAction.DROP_IN_BIN, null, tag, bin, null)
                            );
                        }
                        case RECYCLABLE -> {
                            Color col = getBinHighlightColor(BinType.RECYCLABLE);
                            setAndrewReminder(
                                    "Clean cans and clean plastic bottles go straight into the blue [#3DC7FF]Recyclable[] bin. Matching bins builds your streak!",
                                    bayTex, col);
                            queueTutorialSequence(
                                    new TutorialStep(
                                            "",
                                            "Clean cans and clean plastic bottles go straight into the blue [#3DC7FF]Recyclable[] bin. Watch me run this over!",
                                            ix, iy, 50f, 50f,
                                            itemTex, col, null)
                                            .withDemo(AndrewDemoAction.GRAB_ITEM, item, tag, bin, null),
                                    new TutorialStep(
                                            "",
                                            "Matching the [#3DC7FF]Recyclable[] bin builds your streak. Wrong bins cost HP and count for 0 haul! Try sorting the next one yourself.",
                                            bx, by, 94f, 78f,
                                            bayTex, col, finishAndSpawnPractice)
                                            .withDemo(AndrewDemoAction.DROP_IN_BIN, null, tag, bin, null)
                            );
                        }
                        case RESIDUAL -> {
                            Color col = getBinHighlightColor(BinType.RESIDUAL);
                            float incX = controller.getBeltEndX() + 24f;
                            float incY = controller.getBeltEndY() + 24f;
                            setAndrewReminder(
                                    "Chip wrappers and foil packaging belong in the gray [#B8C2D1]Residual[] bin. Don't let scrap fall into the [#FF7043]incinerator[]!",
                                    bayTex, col);
                            queueTutorialSequence(
                                    new TutorialStep(
                                            "",
                                            "Chip wrappers and foil packaging belong in the gray [#B8C2D1]Residual[] bin. I'll grab this wrapper off the belt!",
                                            ix, iy, 50f, 50f,
                                            itemTex, col, null)
                                            .withDemo(AndrewDemoAction.GRAB_ITEM, item, tag, bin, null),
                                    new TutorialStep(
                                            "",
                                            "Drop single use wrappers into the [#B8C2D1]Residual[] bin before the belt carries them too far. Your turn on the next one!",
                                            bx, by, 94f, 78f,
                                            bayTex, col, null)
                                            .withDemo(AndrewDemoAction.DROP_IN_BIN, null, tag, bin, null),
                                    new TutorialStep(
                                            "",
                                            "Watch out for this [#FF7043]incinerator[] at the end of the belt! Any scrap that falls in costs you 5% HP.",
                                            incX, incY, 82f, 74f,
                                            assets.incineratorTexture, Color.ORANGE, finishAndSpawnPractice)
                                            .withDemo(AndrewDemoAction.INSPECT_INCINERATOR, null, null, null, null)
                            );
                        }
                        default -> {
                            Color col = getBinHighlightColor(BinType.HAZARDOUS);
                            setAndrewReminder(
                                    "Sharp or toxic items like used syringes belong in the red [#FF5C52]Hazardous[] bin. Walk right up to seal them away safely!",
                                    bayTex, col);
                            queueTutorialSequence(
                                    new TutorialStep(
                                            "",
                                            "Careful with sharp or toxic scrap like used syringes. I'll pick this up and show you where it goes.",
                                            ix, iy, 50f, 50f,
                                            itemTex, col, null)
                                            .withDemo(AndrewDemoAction.GRAB_ITEM, item, tag, bin, null),
                                    new TutorialStep(
                                            "",
                                            "Safe and sealed in the red [#FF5C52]Hazardous[] bin! Now try handling the next hazardous item yourself.",
                                            bx, by, 94f, 78f,
                                            bayTex, col, finishAndSpawnPractice)
                                            .withDemo(AndrewDemoAction.DROP_IN_BIN, null, tag, bin, null)
                            );
                        }
                    }
                    return;
                }
            }
            return;
        }

        if (shownMachineTutThisShift) return;

        StationType unlockType = null;
        if (lvlNum == FacilityLevel.DISMANTLER_UNLOCK_LEVEL && !controller.isTutDismantlerDone()) {
            unlockType = StationType.DISMANTLER;
        } else if (lvlNum == FacilityLevel.WASHER_UNLOCK_LEVEL && !controller.isTutWasherDone()) {
            unlockType = StationType.WASHER;
        } else if (lvlNum == FacilityLevel.NEUTRALIZER_UNLOCK_LEVEL && !controller.isTutNeutralizerDone()) {
            unlockType = StationType.NEUTRALIZER;
        }
        if (unlockType == null) return;

        WorkStation ws = findStationByType(unlockType);
        if (ws == null) return;

        for (WasteItem item : controller.getBeltItems()) {
            if (item.getRequiredStation() != unlockType) continue;
            if (item.getSpawnDropTimer() <= 1) {
                shownMachineTutThisShift = true;
                float ix = (float) item.getRenderX() + 23f;
                float iy = (float) item.getRenderY() + 23f;
                float wx = (float) ws.getX() + 42f;
                float wy = (float) ws.getY() + 36f;
                BinType outBin = (unlockType == StationType.NEUTRALIZER) ? BinType.HAZARDOUS : BinType.RECYCLABLE;
                String tag = item.getDisplayTag();

                switch (unlockType) {
                    case DISMANTLER -> {
                        setAndrewReminder(
                                "Load intact phones into the [#FFA633]Dismantler[] until the bar turns green, then take the frame to the blue [#3DC7FF]Recyclable[] bin for [#FFD93D]4x haul[]!",
                                assets.getStationSprite(StationType.DISMANTLER), Color.ORANGE);
                        queueTutorialSequence(
                                new TutorialStep(
                                        "",
                                        "Intact phones still have parts inside. Let me grab this one and bring it over to the [#FFA633]Dismantler[]!",
                                        ix, iy, 50f, 50f,
                                        assets.getItemSprite(tag), Color.ORANGE, null)
                                        .withDemo(AndrewDemoAction.GRAB_ITEM, item, tag, null, StationType.DISMANTLER),
                                new TutorialStep(
                                        "",
                                        "I loaded it in for you! Wait until the bar turns green, then grab the dismantled frame and drop it in the blue [#3DC7FF]Recyclable[] bin.",
                                        wx, wy, 92f, 80f,
                                        assets.getStationSprite(StationType.DISMANTLER), Color.ORANGE, null)
                                        .withDemo(AndrewDemoAction.LOAD_MACHINE, null, tag, outBin, StationType.DISMANTLER),
                                new TutorialStep(
                                        "",
                                        "Hold Action to toss scrap into machines from afar! Processed scrap gives [#FFD93D]4x haul[], while wrong items damage and break the machine.",
                                        wx, wy, 92f, 80f,
                                        assets.getStationSprite(StationType.DISMANTLER), Color.GOLD,
                                        () -> {
                                            controller.setTutDismantlerDone(true);
                                            SaveManager.save(controller);
                                            playerPracticeStation = StationType.DISMANTLER;
                                            playerPracticeBin = outBin;
                                        })
                                        .withDemo(AndrewDemoAction.WAVE, null, null, null, StationType.DISMANTLER)
                        );
                    }
                    case WASHER -> {
                        setAndrewReminder(
                                "Load dirty bottles and greasy pizza boxes into the [#3DF0FF]Hydro Washer[] until the bar turns green, then drop them in the blue [#3DC7FF]Recyclable[] bin!",
                                assets.getStationSprite(StationType.WASHER), Color.CYAN);
                        queueTutorialSequence(
                                new TutorialStep(
                                        "",
                                        "Dirty bottles and greasy pizza boxes need a wash first. I'll grab this one and bring it to the [#3DF0FF]Hydro Washer[]!",
                                        ix, iy, 50f, 50f,
                                        assets.getItemSprite(tag), Color.CYAN, null)
                                        .withDemo(AndrewDemoAction.GRAB_ITEM, item, tag, null, StationType.WASHER),
                                new TutorialStep(
                                        "",
                                        "Loaded right into the [#3DF0FF]Hydro Washer[]! Once the bar turns green, grab the clean scrap and drop it in the blue [#3DC7FF]Recyclable[] bin.",
                                        wx, wy, 92f, 80f,
                                        assets.getStationSprite(StationType.WASHER), Color.CYAN,
                                        () -> {
                                            controller.setTutWasherDone(true);
                                            SaveManager.save(controller);
                                            playerPracticeStation = StationType.WASHER;
                                            playerPracticeBin = outBin;
                                        })
                                        .withDemo(AndrewDemoAction.LOAD_MACHINE, null, tag, outBin, StationType.WASHER)
                        );
                    }
                    case NEUTRALIZER -> {
                        setAndrewReminder(
                                "Load live batteries and leaking chemical jugs into the [#42F57E]Neutralizer[] until the bar turns green, then move them to the red [#FF5C52]Hazardous[] bin!",
                                assets.getStationSprite(StationType.NEUTRALIZER), Color.GREEN);
                        queueTutorialSequence(
                                new TutorialStep(
                                        "",
                                        "Live batteries and leaking chemical jugs are unstable! Let me grab this one and take it to the [#42F57E]Neutralizer[]!",
                                        ix, iy, 50f, 50f,
                                        assets.getItemSprite(tag), Color.GREEN, null)
                                        .withDemo(AndrewDemoAction.GRAB_ITEM, item, tag, null, StationType.NEUTRALIZER),
                                new TutorialStep(
                                        "",
                                        "Loaded into the [#42F57E]Neutralizer[]! Once it seals up and turns green, carry it over to the red [#FF5C52]Hazardous[] bin for [#FFD93D]4x haul[]!",
                                        wx, wy, 92f, 80f,
                                        assets.getStationSprite(StationType.NEUTRALIZER), Color.GREEN,
                                        () -> {
                                            controller.setTutNeutralizerDone(true);
                                            SaveManager.save(controller);
                                            playerPracticeStation = StationType.NEUTRALIZER;
                                            playerPracticeBin = outBin;
                                        })
                                        .withDemo(AndrewDemoAction.LOAD_MACHINE, null, tag, outBin, StationType.NEUTRALIZER)
                        );
                    }
                }
                return;
            }
        }
    }

    private void drawTutorialHighlightsAndTrail() {
        TutorialStep step = activeTutorialStep;
        if (step != null && tutorialZoomProgress > 0.20f) {
            if (step.boxW > 1f && step.boxH > 1f) {
                drawSelectionCorners(
                        step.focusX - step.boxW / 2f,
                        step.focusY - step.boxH / 2f,
                        step.boxW, step.boxH,
                        step.accent);
            }
            return;
        }

        // Player's turn arrows: guide the player from their guaranteed matching item straight to its bin!
        if (!isStageEnded() && playerPracticeItem != null && !playerPracticeWaitingSpawn && playerPracticeBin != null) {
            float[] itemPos = getLiveItemCenter(playerPracticeItem);
            StorageBay targetBay = findBayByType(playerPracticeBin);
            if (itemPos != null && targetBay != null) {
                Color col = getBinHighlightColor(playerPracticeBin);
                float bx = targetBay.getX() + 44f;
                float by = targetBay.getY() + 36f;
                drawTutorialArrowTrail(itemPos[0], itemPos[1], bx, by, col, 1f);
                drawSelectionCorners(targetBay.getX() - 3f, targetBay.getY() - 3f, 94f, 78f, col);
                if (controller.getPlayer().getHeldItem() != playerPracticeItem
                        && (!controller.isCoopMode() || controller.getPlayer2().getHeldItem() != playerPracticeItem)) {
                    drawSelectionCorners(itemPos[0] - 25f, itemPos[1] - 25f, 50f, 50f, col);
                }
            }
        } else if (!isStageEnded() && playerPracticeStation != null && playerPracticeBin != null) {
            WorkStation ws = findStationByType(playerPracticeStation);
            StorageBay targetBay = findBayByType(playerPracticeBin);
            if (ws != null && targetBay != null) {
                Color col = getBinHighlightColor(playerPracticeBin);
                float bx = targetBay.getX() + 44f;
                float by = targetBay.getY() + 36f;
                Player p1 = controller.getPlayer();
                Player p2 = controller.getPlayer2();
                if (p1.getHeldItem() != null && p1.getHeldItem().isPersonallyProcessed()) {
                    drawTutorialArrowTrail((float) p1.getX(), (float) p1.getY() - 10f, bx, by, col, 1f);
                    drawSelectionCorners(targetBay.getX() - 3f, targetBay.getY() - 3f, 94f, 78f, col);
                } else if (controller.isCoopMode() && p2.getHeldItem() != null && p2.getHeldItem().isPersonallyProcessed()) {
                    drawTutorialArrowTrail((float) p2.getX(), (float) p2.getY() - 10f, bx, by, col, 1f);
                    drawSelectionCorners(targetBay.getX() - 3f, targetBay.getY() - 3f, 94f, 78f, col);
                } else if (ws.isFinished()) {
                    float wx = (float) ws.getX() + 42f;
                    float wy = (float) ws.getY() + 36f;
                    drawTutorialArrowTrail(wx, wy, bx, by, col, 1f);
                    drawSelectionCorners((float) ws.getX() - 4f, (float) ws.getY() - 4f, 92f, 80f, col);
                    drawSelectionCorners(targetBay.getX() - 3f, targetBay.getY() - 3f, 94f, 78f, col);
                }
            }
        }
    }

    private void drawTutorialArrowTrail(float x1, float y1, float x2, float y2, Color col, float alpha) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dist = (float) Math.hypot(dx, dy);
        if (dist < 42f || alpha <= 0.01f) return;

        float ux = dx / dist;
        float uy = dy / dist;
        float startOff = 30f;
        float endOff = 44f;
        float usable = dist - startOff - endOff;
        if (usable < 14f) return;

        float spacing = 26f;
        float phase = (menuAnimTick * 0.14f) % 1f;
        float angDeg = (float) Math.toDegrees(Math.atan2(-dy, dx));

        for (float d = phase * spacing; d <= usable; d += spacing) {
            float prog = d / usable;
            float edgeFade = Math.min(1f, Math.min(prog * 5f, (1f - prog) * 5f));
            float wave = 0.72f + 0.28f * (float) Math.sin((prog * 6.28f) - menuAnimTick * 0.55f);
            float a = alpha * edgeFade * wave;
            float px = x1 + ux * (startOff + d);
            float py = y1 + uy * (startOff + d);
            drawTutorialChevron(px, py, angDeg, col, a);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawTutorialChevron(float tipX, float tipY, float angDeg, Color col, float alpha) {
        if (alpha <= 0.01f) return;
        float gdxY = V_HEIGHT - tipY;
        float wingA = angDeg + 138f;
        float wingB = angDeg - 138f;

        batch.setColor(0.05f, 0.07f, 0.10f, alpha * 0.85f);
        drawChevronWing(tipX, gdxY, 12.5f, 5.2f, wingA);
        drawChevronWing(tipX, gdxY, 12.5f, 5.2f, wingB);

        batch.setColor(col.r, col.g, col.b, alpha);
        drawChevronWing(tipX, gdxY, 11.0f, 3.0f, wingA);
        drawChevronWing(tipX, gdxY, 11.0f, 3.0f, wingB);

        batch.setColor(Math.min(1f, col.r + 0.45f), Math.min(1f, col.g + 0.45f), Math.min(1f, col.b + 0.45f), alpha * 0.9f);
        drawChevronWing(tipX, gdxY, 8.5f, 1.4f, wingA);
        drawChevronWing(tipX, gdxY, 8.5f, 1.4f, wingB);
    }

    private void drawChevronWing(float gdxX, float gdxY, float len, float thick, float deg) {
        float halfT = thick * 0.5f;
        batch.draw(assets.whitePixel, gdxX - 1f, gdxY - halfT, 1f, halfT, len, thick,
                1f, 1f, deg, 0, 0, 1, 1, false, false);
    }

    // Draws an unstretched 2x nearest-neighbor pixel speech tail (0: straight, 1: left, 2: right)
    private void drawPixelSpeechTail(float baseX, float edgeY, int dirVariant, boolean pointDown,
                                     Color fillCol, Color borderCol) {
        if (assets.speechTailFillFrames == null || assets.speechTailBorderFrames == null) return;
        int idx = Math.max(0, Math.min(2, dirVariant));
        com.badlogic.gdx.graphics.g2d.TextureRegion fillReg = assets.speechTailFillFrames[idx];
        com.badlogic.gdx.graphics.g2d.TextureRegion borderReg = assets.speechTailBorderFrames[idx];

        float drawW = fillReg.getRegionWidth() * 2f;
        float drawH = fillReg.getRegionHeight() * 2f;
        float drawX = Math.round(baseX - drawW * 0.5f);
        float topDownY = pointDown ? Math.round(edgeY - 3f) : Math.round(edgeY - drawH + 3f);
        float gdxY = V_HEIGHT - topDownY - drawH;

        batch.setColor(fillCol);
        batch.draw(fillReg.getTexture(), drawX, gdxY, drawW, drawH,
                fillReg.getRegionX(), fillReg.getRegionY(), fillReg.getRegionWidth(), fillReg.getRegionHeight(),
                false, pointDown);
        batch.setColor(borderCol);
        batch.draw(borderReg.getTexture(), drawX, gdxY, drawW, drawH,
                borderReg.getRegionX(), borderReg.getRegionY(), borderReg.getRegionWidth(), borderReg.getRegionHeight(),
                false, pointDown);
        batch.setColor(Color.WHITE);
    }

    private void drawAndrewDynamicSpeechTail(float boxX, float boxY, float boxW, Color panelFill, Color borderCol) {
        if (andrewFloorState == AndrewFloorState.HIDDEN) return;

        // Project Andrew's world position through the active tutorial camera zoom
        float zt = Math.max(0f, Math.min(1f, tutorialZoomProgress));
        float ease = zt * zt * (3f - 2f * zt);
        float zoomScale = 1.0f + 0.85f * ease;
        float halfVisW = (V_WIDTH / 2f) / zoomScale;
        float halfVisH = (V_HEIGHT / 2f) / zoomScale;
        float targetCamX = Math.max(halfVisW, Math.min(V_WIDTH - halfVisW, tutorialFocusX));
        float targetCamY = Math.max(halfVisH, Math.min(V_HEIGHT - halfVisH, (V_HEIGHT - tutorialFocusY) - 48f));
        float curCamX = (V_WIDTH / 2f) + (targetCamX - V_WIDTH / 2f) * ease;
        float curCamY = (V_HEIGHT / 2f) + (targetCamY - V_HEIGHT / 2f) * ease;

        float spkX = (V_WIDTH / 2f) + (andrewX - curCamX) * zoomScale;
        float baseX = Math.max(boxX + 34f, Math.min(boxX + boxW - 34f, spkX));
        int variant = (spkX < baseX - 10f) ? 1 : ((spkX > baseX + 10f) ? 2 : 0);

        drawPixelSpeechTail(baseX, boxY, variant, false, panelFill, borderCol);
    }

    private void renderTutorialDialogueBox() {
        TutorialStep step = activeTutorialStep;
        if (step == null) return;

        float fade = Math.min(1f, tutorialZoomProgress * 1.4f);
        batch.setColor(0.01f, 0.02f, 0.05f, 0.42f * fade);
        batch.draw(assets.vignetteTexture, 0f, 0f, V_WIDTH, V_HEIGHT);
        batch.setColor(Color.WHITE);

        float boxW = 650f;
        float boxH = 122f;
        float boxX = (V_WIDTH - boxW) / 2f;
        float boxY = 380f;

        Color panelFill = new Color(0.07f, 0.11f, 0.17f, 0.96f * fade);
        Color borderCol = new Color(step.accent.r, step.accent.g, step.accent.b, fade);
        drawArcadePanel(boxX, boxY, boxW, boxH, panelFill, borderCol);
        drawAndrewDynamicSpeechTail(boxX, boxY, boxW, panelFill, borderCol);

        float textX;
        if (step.icon != null) {
            float iconFrame = 78f;
            float ix = boxX + 16f;
            float iy = boxY + (boxH - iconFrame) / 2f;
            drawArcadePanel(ix, iy, iconFrame, iconFrame,
                    new Color(0.11f, 0.16f, 0.23f, 0.98f * fade),
                    new Color(step.accent.r, step.accent.g, step.accent.b, 0.85f * fade));
            float maxDim = 56f;
            float iw = step.icon.getWidth();
            float ih = step.icon.getHeight();
            float sc = Math.min(maxDim / Math.max(1f, iw), maxDim / Math.max(1f, ih));
            float dw = iw * sc;
            float dh = ih * sc;
            drawSpriteTopDown(step.icon, ix + (iconFrame - dw) / 2f, iy + (iconFrame - dh) / 2f,
                    dw, dh, new Color(1f, 1f, 1f, fade), false);
            textX = ix + iconFrame + 16f;
        } else {
            textX = boxX + 20f;
        }

        float textW = boxW - (textX - boxX) - 20f;

        drawBox(textX, boxY + 13f, 66f, 17f, new Color(0.18f, 0.24f, 0.34f, 0.96f * fade), new Color(1.0f, 0.84f, 0.24f, fade));
        assets.fontSmall.getData().setScale(0.84f);
        drawCenteredText(assets.fontSmall, "ANDREW", textX + 33f, boxY + 21.5f, new Color(1.0f, 0.88f, 0.28f, fade));
        assets.fontSmall.getData().setScale(1.0f);

        int totalVisible = countVisibleMarkupChars(step.body);
        int shown = Math.max(0, Math.min(totalVisible, (int) tutorialRevealChars));
        if (step.demoAction == AndrewDemoAction.WAKE_FORKLIFT_SHOUT) {
            float jitterX = (countdownShake > 0.5f) ? (float) ((Math.random() - 0.5) * 6.0) : 0f;
            float jitterY = (countdownShake > 0.5f) ? (float) ((Math.random() - 0.5) * 6.0) : 0f;
            assets.fontLarge.getData().setScale(3.15f);
            drawCenteredText(assets.fontLarge, "WAKE UP!",
                    textX + textW * 0.5f + jitterX,
                    boxY + 68f + jitterY,
                    new Color(1.0f, 0.84f, 0.16f, fade));
            assets.fontLarge.getData().setScale(2.0f);
            shown = totalVisible;
        } else {
            String visibleBody = sliceMarkupText(step.body, shown);
            assets.fontSmall.getData().markupEnabled = true;
            assets.fontSmall.setColor(0.95f, 0.97f, 1f, fade);
            assets.fontSmall.draw(batch, visibleBody, textX, V_HEIGHT - (boxY + 40f),
                    textW, com.badlogic.gdx.utils.Align.left, true);
            assets.fontSmall.getData().markupEnabled = false;
        }

        boolean doneTyping = shown >= totalVisible;
        if (doneTyping && tutorialInputLock <= 0f) {
            float blink = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 0.9f);
            String prompt = "[Continue]";
            glyphLayout.setText(assets.fontSmall, prompt);
            assets.fontSmall.setColor(1.0f, 0.90f, 0.34f, blink * fade);
            assets.fontSmall.draw(batch, prompt, boxX + boxW - glyphLayout.width - 16f, V_HEIGHT - (boxY + boxH - 22f));
        }
        batch.setColor(Color.WHITE);
    }

    private void openShiftCompleteScreen() {
        clearVictoryOverlayState();
        screenState = ScreenState.SHIFT_COMPLETE;
        boolean triggerShopGuide = (controller.getCurrentLevel().getLevelNumber() == 2) && !controller.isTutShopDone();
        shopGuideDialogueOpen = triggerShopGuide;
        shopGuideArrowActive = triggerShopGuide;
        shopGuideRevealChars = 0f;
        shopGuideInputLock = triggerShopGuide ? 0.28f : 0f;
        shopGuideAndrewX = -65f;
        shopGuideAndrewWalk = 0f;
        shopGuideAndrewFacing = Direction.RIGHT;
        if (triggerShopGuide) {
            playSfx(assets.sfxClick, 1.15f);
        }
        if (controls.isControllerControlling(0) || controls.isControllerControlling(1)) {
            uiNavActive = true;
            uiNavTarget = triggerShopGuide ? btnPostShop : btnPostNext;
        }
    }

    private void advanceShopGuideDialogue() {
        if (!shopGuideDialogueOpen || shopGuideInputLock > 0f) return;
        int totalVisible = countVisibleMarkupChars(SHOP_GUIDE_BODY);
        if (shopGuideRevealChars < totalVisible) {
            shopGuideRevealChars = totalVisible;
            playSfx(assets.sfxClick, 1.05f);
            return;
        }
        shopGuideDialogueOpen = false;
        controller.setTutShopDone(true);
        SaveManager.save(controller);
        if (controls.isControllerControlling(0) || controls.isControllerControlling(1)) {
            uiNavActive = true;
            uiNavTarget = btnPostShop;
        }
        playSfx(assets.sfxSuccess, 1.08f);
    }

    private void renderShopGuideOverlay() {
        if (!shopGuideDialogueOpen && !shopGuideArrowActive && shopGuideAndrewX <= -64f) return;

        Color accent = Color.GOLD;
        float bob = (float) Math.sin(menuAnimTick * 0.95f) * 5f;
        float shopCx = btnPostShop.x + btnPostShop.width / 2f;

        if (shopGuideDialogueOpen || shopGuideArrowActive) {
            drawSelectionCorners(btnPostShop.x - 4f, btnPostShop.y - 4f,
                    btnPostShop.width + 8f, btnPostShop.height + 8f, accent);
        }

        int shopBodyVisibleLen = countVisibleMarkupChars(SHOP_GUIDE_BODY);

        // Enlarged Andrew sprite stepping in from the left edge of the screen
        if (shopGuideAndrewX > -60f) {
            boolean typing = shopGuideDialogueOpen && shopGuideRevealChars < shopBodyVisibleLen;
            float talkBob = (typing && shopGuideAndrewFacing == Direction.DOWN)
                    ? (float) Math.abs(Math.sin(menuAnimTick * 1.6f)) * 2.5f : 0f;
            drawPlayerAvatar(andrewNpc, shopGuideAndrewX, 292f, 2.35f,
                    shopGuideAndrewWalk, shopGuideAndrewFacing, talkBob, false, 0.85f);
        }

        if (shopGuideDialogueOpen) {
            drawTutorialChevron(shopCx, btnPostShop.y + btnPostShop.height + 10f + bob, 90f, accent, 1f);
            drawTutorialChevron(shopCx, btnPostShop.y + btnPostShop.height + 22f + bob, 90f, accent, 0.72f);

            float boxW = 650f;
            float boxH = 114f;
            float boxX = (V_WIDTH - boxW) / 2f;
            float boxY = 392f;

            Color boxBg = new Color(0.07f, 0.11f, 0.17f, 0.97f);
            drawArcadePanel(boxX, boxY, boxW, boxH, boxBg, accent);
            drawPixelSpeechTail(boxX + 34f, boxY, 1, false, boxBg, accent);

            float iconFrame = 74f;
            float ix = boxX + 16f;
            float iy = boxY + (boxH - iconFrame) / 2f;
            drawArcadePanel(ix, iy, iconFrame, iconFrame,
                    new Color(0.11f, 0.16f, 0.23f, 0.98f), accent);
            drawSpriteTopDown(assets.iconSpeedBootsTexture,
                    ix + (iconFrame - 50f) / 2f, iy + (iconFrame - 50f) / 2f,
                    50f, 50f, Color.WHITE, false);

            float textX = ix + iconFrame + 16f;
            float textW = boxW - (textX - boxX) - 20f;

            drawBox(textX, boxY + 13f, 66f, 17f, new Color(0.18f, 0.24f, 0.34f, 0.96f), Color.GOLD);
            assets.fontSmall.getData().setScale(0.84f);
            drawCenteredText(assets.fontSmall, "ANDREW", textX + 33f, boxY + 21.5f, Color.GOLD);
            assets.fontSmall.getData().setScale(1.0f);

            int shown = Math.max(0, Math.min(shopBodyVisibleLen, (int) shopGuideRevealChars));
            String visibleBody = sliceMarkupText(SHOP_GUIDE_BODY, shown);
            assets.fontSmall.getData().markupEnabled = true;
            assets.fontSmall.setColor(0.95f, 0.97f, 1f, 1f);
            assets.fontSmall.draw(batch, visibleBody, textX, V_HEIGHT - (boxY + 40f),
                    textW, com.badlogic.gdx.utils.Align.left, true);
            assets.fontSmall.getData().markupEnabled = false;

            if (shown >= shopBodyVisibleLen && shopGuideInputLock <= 0f) {
                float blink = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 0.9f);
                String prompt = "[Continue]";
                glyphLayout.setText(assets.fontSmall, prompt);
                assets.fontSmall.setColor(1.0f, 0.90f, 0.34f, blink);
                assets.fontSmall.draw(batch, prompt, boxX + boxW - glyphLayout.width - 16f, V_HEIGHT - (boxY + boxH - 20f));
            }
            batch.setColor(Color.WHITE);
        } else if (shopGuideArrowActive) {
            drawTutorialChevron(shopCx, btnPostShop.y - 8f + bob, -90f, accent, 1f);
            drawTutorialChevron(shopCx, btnPostShop.y - 20f + bob, -90f, accent, 0.72f);
        }
    }

    private boolean overlapsConveyor(WasteItem item) {
        if (item == null) return false;
        int sx = controller.getBeltStartX(), sy = controller.getBeltStartY();
        int ex = controller.getBeltEndX(), ey = controller.getBeltEndY();
        boolean horizontal = Math.abs(ex - sx) >= Math.abs(ey - sy);

        float convLeft, convTop, convRight, convBottom;
        if (horizontal) {
            int minX = Math.min(sx, ex);
            int maxX = Math.max(sx, ex);
            convLeft = minX - 6f;
            convRight = maxX + 54f;
            convTop = sy - 12f;
            convBottom = sy + 68f;
        } else {
            int minY = Math.min(sy, ey);
            int maxY = Math.max(sy, ey);
            convLeft = sx - 19f;
            convRight = sx + 57f;
            convTop = minY - 6f;
            convBottom = maxY + 70f;
        }

        float ix = (float) item.getRenderX();
        float iy = (float) item.getRenderY();
        float z = (float) item.getZ();
        return ix < convRight && (ix + 46f) > convLeft
                && (iy - z) < convBottom && (iy + 46f) > convTop;
    }

    private void drawDeferredHeldItem(Player p, float celebJump) {
        WasteItem held = p.getHeldItem();
        if (held == null) return;
        Direction avatarDir = victoryCelebrationActive ? Direction.DOWN : p.getFacing();
        float animCycle = victoryCelebrationActive ? menuAnimTick * 1.4f : (float) p.getWalkCycle();
        drawWasteItem(held);
        if (!victoryCelebrationActive && avatarDir != Direction.UP) {
            drawPlayerHeldHands(p, (float) p.getX(), (float) p.getY(), 1.0f, animCycle, avatarDir, celebJump);
        }
    }

    private void drawPlayerDashIndicator(Player p, int idx) {
        if (p == null) return;
        boolean ready = p.isDashReady();
        float flash = dashReadyFlashTimer[idx];
        if (ready && flash <= 0f) return;

        float barW = 42f;
        float barH = 9f;
        float x = (float) p.getX() - barW / 2f;
        float y = (float) p.getY() + 21f;
        float gdxY = V_HEIGHT - y - barH;

        float alpha = ready ? Math.min(1f, flash / 0.22f) : 0.96f;
        float ratio = ready ? 1f : Math.max(0f, Math.min(1f, p.getDashCooldownRatio()));

        batch.setColor(1f, 1f, 1f, alpha);
        assets.uiBarFramePatch.draw(batch, x, gdxY, barW, barH);

        Color fillCol;
        if (ready) {
            float pop = Math.min(1f, flash / 0.42f);
            fillCol = new Color(0.35f + 0.65f * pop, 1.0f, 0.72f + 0.28f * pop, alpha);
        } else if (p.isDashing()) {
            fillCol = new Color(0.85f, 0.98f, 1.0f, alpha);
        } else {
            fillCol = new Color(0.20f, 0.84f, 1.0f, alpha);
        }

        float fillW = (barW - 4f) * ratio;
        if (fillW > 1.5f) {
            batch.setColor(fillCol);
            assets.uiBarFillPatch.draw(batch, x + 2f, gdxY + 2f, fillW, barH - 4f);
        }

        if (ready && flash > 0.18f) {
            float ringT = 1f - ((flash - 0.18f) / 0.24f);
            float pad = 1f + ringT * 4f;
            batch.setColor(0.55f, 1.0f, 0.85f, (1f - ringT) * 0.85f);
            assets.uiBarFramePatch.draw(batch, x - pad, gdxY - pad, barW + pad * 2f, barH + pad * 2f);
        }

        batch.setColor(Color.WHITE);
    }

    private void drawPlayerAimIndicator(Player p, int idx) {
        if (p == null || p.getHeldItem() == null) return;
        WasteItem held = p.getHeldItem();
        boolean isPUp = held.isPowerUp();
        PowerUpType pt = isPUp ? held.getPowerUpType() : null;
        boolean selfUsePUp = (pt == PowerUpType.ENERGY_CAN || pt == PowerUpType.CRYO_EXTINGUISHER || pt == PowerUpType.MEDKIT);

        boolean activeThrowCharge = chargingThrow[idx] && throwHoldTimer[idx] >= THROW_HOLD_DELAY;
        if (selfUsePUp && !activeThrowCharge) return;

        if (isPUp) {
            if (!activeThrowCharge) {
                float[] directTarget = getDirectPowerUpTargetRect(p, pt);
                if (directTarget != null) {
                    drawSelectionCorners(directTarget[0], directTarget[1], directTarget[2], directTarget[3], Color.GOLD);
                    return;
                }
            }
        } else {
            boolean nearBin = controller.getNearbyBay(p, 96) != null;
            if (nearBin) return;
            WorkStation directWs = controller.getNearbyStation(p, 92);
            boolean canSwapStation = directWs != null && directWs.isReadyToSwap()
                    && held.getRequiredStation() != null;
            boolean directStationPlace = directWs != null && !directWs.isBroken()
                    && (directWs.isEmpty() || canSwapStation);
            if (!activeThrowCharge && directStationPlace) return;
        }

        if (!activeThrowCharge) {
            float[] powerTarget = isPUp ? controller.predictQuickThrowPowerUpTarget(p) : null;
            WorkStation quickWs = isPUp ? null : controller.predictQuickThrowStation(p);
            Color dotCol = (powerTarget != null)
                    ? new Color(1.0f, 0.88f, 0.24f, 0.92f)
                    : ((quickWs != null) ? new Color(0.22f, 1.0f, 0.52f, 0.85f) : new Color(1f, 1f, 1f, 0.55f));
            batch.setColor(dotCol);
            for (int step = 15; step <= 85; step += 15) {
                float ax = (float) (p.getX() + p.getThrowDx() * step);
                float ay = (float) (p.getY() + p.getThrowDy() * step);
                batch.draw(assets.whitePixel, ax - 2, V_HEIGHT - ay - 2, 5, 5);
            }
            if (powerTarget != null) {
                drawSelectionCorners(powerTarget[0], powerTarget[1], powerTarget[2], powerTarget[3], Color.GOLD);
            } else if (quickWs != null) {
                drawSelectionCorners((float) quickWs.getX() - 4f, (float) quickWs.getY() - 4f, 92f, 80f, Color.GREEN);
            }
        } else {
            GameController.ThrowPreview preview = controller.predictThrowTrajectory(p, throwCharge[idx]);
            boolean lockedPowerUp = (preview.powerUpTargetRect != null);
            boolean lockedStation = (preview.caughtStation != null);
            Color arcCol = lockedPowerUp
                    ? new Color(1.0f, 0.88f, 0.24f, 0.96f)
                    : (lockedStation
                    ? new Color(0.22f, 1.0f, 0.52f, 0.94f)
                    : new Color(1f, Math.max(0.22f, 1f - throwCharge[idx] * 0.68f), 0.18f, 0.88f));

            int totalPts = preview.points.size();
            for (int k = 0; k < totalPts; k++) {
                GameController.ThrowPoint ptPos = preview.points.get(k);
                float fade = 1f - 0.35f * (k / (float) Math.max(1, totalPts));
                float liftY = ptPos.y - ptPos.z;
                batch.setColor(arcCol.r, arcCol.g, arcCol.b, arcCol.a * fade);
                batch.draw(assets.whitePixel, ptPos.x - 2.5f, V_HEIGHT - liftY - 2.5f, 5f, 5f);
            }

            if (lockedPowerUp) {
                float[] r = preview.powerUpTargetRect;
                drawSelectionCorners(r[0], r[1], r[2], r[3], Color.GOLD);
            } else if (lockedStation) {
                WorkStation ws = preview.caughtStation;
                drawSelectionCorners((float) ws.getX() - 4f, (float) ws.getY() - 4f, 92f, 80f, Color.GREEN);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void renderActivePlayer(Player p, int idx, float celebJump, boolean deferHeldItem) {
        boolean isPUp = (p.getHeldItem() != null && p.getHeldItem().isPowerUp());
        boolean nearBin = !isPUp && controller.getNearbyBay(p, 96) != null;
        boolean activeThrowCharge = chargingThrow[idx] && !nearBin && throwHoldTimer[idx] >= THROW_HOLD_DELAY;

        Direction avatarDir = victoryCelebrationActive ? Direction.DOWN : p.getFacing();
        float animCycle = victoryCelebrationActive ? menuAnimTick * 1.4f : (float) p.getWalkCycle();
        boolean holdingItem = (!victoryCelebrationActive && p.getHeldItem() != null);

        // Render held item behind the operator when facing away (UP)
        if (!deferHeldItem && p.getHeldItem() != null && avatarDir == Direction.UP) {
            drawWasteItem(p.getHeldItem());
        }

        drawPlayerAvatar(p, (float) p.getX(), (float) p.getY(), 1.0f, animCycle, avatarDir, celebJump, holdingItem);

        // Subtle animated sonic-boom wind cone wrapping the leading edge of a dash
        if (p.isDashing() && assets.dashConeFrames != null && assets.dashConeFrames.length > 0) {
            int fIdx = ((int) (playerDashAnimTime[idx] * 22f)) % assets.dashConeFrames.length;
            float angle = playerDashAngle[idx];
            float rad = (float) Math.toRadians(angle);
            float dirX = (float) Math.cos(rad);
            float dirY = (float) -Math.sin(rad);

            float popIn = Math.min(1f, playerDashAnimTime[idx] / 0.055f);
            float coneW = 60f * (0.88f + 0.14f * popIn);
            float coneH = 60f * (0.92f + 0.10f * popIn);
            float cx = (float) p.getX() + dirX * 14f;
            float cy = (float) p.getY() - 8f + dirY * 14f;

            batch.setColor(1f, 1f, 1f, 0.78f * popIn);
            batch.draw(assets.dashConeFrames[fIdx],
                    cx - coneW / 2f, V_HEIGHT - (cy + coneH / 2f),
                    coneW / 2f, coneH / 2f,
                    coneW, coneH,
                    1f, 1f, angle);
            batch.setColor(Color.WHITE);
        }

        if (!deferHeldItem && p.getHeldItem() != null && avatarDir != Direction.UP) {
            drawWasteItem(p.getHeldItem());
            if (holdingItem) {
                drawPlayerHeldHands(p, (float) p.getX(), (float) p.getY(), 1.0f, animCycle, avatarDir, celebJump);
            }
        }

        // Crisp P1 / P2 overhead tag in Co-Op mode
        if (controller.isCoopMode()) {
            float tagY = (float) p.getY() - (activeThrowCharge ? 62f : 48f) - celebJump;
            Color tagCol = (idx == 0) ? Color.CYAN : Color.ORANGE;
            drawBox((float) p.getX() - 12f, tagY - 7f, 24f, 14f, new Color(0.06f, 0.10f, 0.14f, 0.85f), tagCol);
            drawCenteredText(assets.fontSmall, idx == 0 ? "P1" : "P2", (float) p.getX(), tagY, tagCol);
        }

        if (activeThrowCharge && p.getHeldItem() != null) {
            float barX = (float) p.getX() - 28f;
            float barY = (float) p.getY() - 50f;
            Color chargeCol = new Color(1f, Math.max(0f, 1f - throwCharge[idx] * 0.85f), 0.1f, 1f);
            drawSpriteProgressBar(barX, barY, 56f, 10f, throwCharge[idx], chargeCol);
        }
    }

    private void drawRhythmicSpeedBorder() {
        int speedSt = controller.getTimerSpeedStage();
        if (screenState != ScreenState.PLAYING || speedSt < 2 || beatBorderAlpha <= 0.01f) return;

        // Live low-end beat punch + high-end shimmer directly from the audio track
        float pulse = Math.min(1f, beatPulse);
        float treble = Math.min(1f, highPulse);
        int beatIdx = beatFlip;

        // x1: none | x2: HUD accent color | x3: Orange | x4: Red (+ Fever Gold peak)
        Color base = (speedSt >= 4) ? Color.RED
                : (speedSt == 3 ? Color.ORANGE : getStageAccentColor());
        float alphaScale = beatBorderAlpha;

        // 1. Soft inward rhythmic glow along all 4 screen edges
        int glowSteps = (speedSt >= 4) ? 5 : (speedSt == 3 ? 4 : 3);
        float maxGlowDepth = ((speedSt >= 4) ? 24f : (speedSt == 3 ? 17f : 11f)) * (0.55f + 0.45f * pulse);
        float maxGlowAlpha = ((speedSt >= 4) ? 0.24f : (speedSt == 3 ? 0.17f : 0.12f)) * (0.35f + 0.65f * pulse) * alphaScale;
        for (int i = 0; i < glowSteps; i++) {
            float t = (float) i / glowSteps;
            float inset = t * maxGlowDepth;
            float strip = (maxGlowDepth / glowSteps) + 1f;
            float a = maxGlowAlpha * (1f - t);
            batch.setColor(base.r, base.g, base.b, a);
            batch.draw(assets.whitePixel, inset, V_HEIGHT - inset - strip, V_WIDTH - inset * 2f, strip); // Top
            batch.draw(assets.whitePixel, inset, inset, V_WIDTH - inset * 2f, strip);                    // Bottom
            batch.draw(assets.whitePixel, inset, inset, strip, V_HEIGHT - inset * 2f);                   // Left
            batch.draw(assets.whitePixel, V_WIDTH - inset - strip, inset, strip, V_HEIGHT - inset * 2f); // Right
        }

        // 2. Crisp pumping outer beat frame (sits cleanly outside the 10px HUD margin)
        float thick = ((speedSt >= 4) ? 4.0f : (speedSt == 3 ? 3.0f : 2.2f))
                + ((speedSt >= 4) ? 4.8f : (speedSt == 3 ? 3.8f : 2.8f)) * pulse;
        float frameAlpha = (0.48f + 0.52f * pulse) * alphaScale;
        batch.setColor(base.r, base.g, base.b, frameAlpha);
        batch.draw(assets.whitePixel, 0, V_HEIGHT - thick, V_WIDTH, thick); // Top
        batch.draw(assets.whitePixel, 0, 0, V_WIDTH, thick);                // Bottom
        batch.draw(assets.whitePixel, 0, 0, thick, V_HEIGHT);               // Left
        batch.draw(assets.whitePixel, V_WIDTH - thick, 0, thick, V_HEIGHT); // Right

        // 3. Hot inner flash line strictly synced to kick-drum surges (Fever Gold tint on x4)
        float flashAlpha = pulse * 0.85f * alphaScale;
        if (flashAlpha > 0.04f) {
            float fr = (speedSt >= 4) ? 1.0f : Math.min(1f, base.r + 0.45f);
            float fg = (speedSt >= 4) ? (0.85f * pulse + 0.15f) : Math.min(1f, base.g + 0.45f);
            float fb = (speedSt >= 4) ? (0.25f * pulse) : Math.min(1f, base.b + 0.45f);
            batch.setColor(fr, fg, fb, flashAlpha);
            float f = 1.6f;
            batch.draw(assets.whitePixel, thick, V_HEIGHT - thick - f, V_WIDTH - thick * 2f, f);
            batch.draw(assets.whitePixel, thick, thick, V_WIDTH - thick * 2f, f);
            batch.draw(assets.whitePixel, thick, thick, f, V_HEIGHT - thick * 2f);
            batch.draw(assets.whitePixel, V_WIDTH - thick - f, thick, f, V_HEIGHT - thick * 2f);
        }

        // 4. Patapon-style pulsing corner L-brackets (alternating pop on beat)
        float cLen = ((speedSt >= 4) ? 26f : (speedSt == 3 ? 22f : 18f)) + 10f * pulse;
        float cThk = 2.5f + 2.0f * pulse;
        float cPad = 3f + (1f - pulse) * 3f;
        float cr = (speedSt >= 4 && beatIdx % 2 == 0) ? 1.0f : Math.min(1f, base.r + 0.35f);
        float cg = (speedSt >= 4 && beatIdx % 2 == 0) ? 0.88f : Math.min(1f, base.g + 0.35f);
        float cb = (speedSt >= 4 && beatIdx % 2 == 0) ? 0.20f : Math.min(1f, base.b + 0.35f);
        batch.setColor(cr, cg, cb, (0.55f + 0.45f * pulse) * alphaScale);

        // Top-Left, Top-Right, Bottom-Left, Bottom-Right brackets
        batch.draw(assets.whitePixel, cPad, V_HEIGHT - cPad - cThk, cLen, cThk);
        batch.draw(assets.whitePixel, cPad, V_HEIGHT - cPad - cLen, cThk, cLen);

        batch.draw(assets.whitePixel, V_WIDTH - cPad - cLen, V_HEIGHT - cPad - cThk, cLen, cThk);
        batch.draw(assets.whitePixel, V_WIDTH - cPad - cThk, V_HEIGHT - cPad - cLen, cThk, cLen);

        batch.draw(assets.whitePixel, cPad, cPad, cLen, cThk);
        batch.draw(assets.whitePixel, cPad, cPad, cThk, cLen);

        batch.draw(assets.whitePixel, V_WIDTH - cPad - cLen, cPad, cLen, cThk);
        batch.draw(assets.whitePixel, V_WIDTH - cPad - cThk, cPad, cThk, cLen);

        // 5. Mid-edge rhythm ticks at x3 & x4 (pump inward on every beat)
        if (speedSt >= 3) {
            float tickH = 22f + 18f * pulse;
            float tickW = (speedSt >= 4 ? 5f : 3.5f) + 3.5f * pulse;
            float midY = (V_HEIGHT - tickH) / 2f;
            batch.setColor(cr, cg, cb, (0.45f + 0.55f * pulse) * alphaScale);
            batch.draw(assets.whitePixel, thick, midY, tickW, tickH);
            batch.draw(assets.whitePixel, V_WIDTH - thick - tickW, midY, tickW, tickH);

            if (speedSt >= 4) {
                float topTickW = 36f + 24f * pulse;
                float midX = (V_WIDTH - topTickW) / 2f;
                batch.draw(assets.whitePixel, midX, thick, topTickW, tickW * 0.75f);
                batch.draw(assets.whitePixel, midX, V_HEIGHT - thick - tickW * 0.75f, topTickW, tickW * 0.75f);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void updateHudTickets(float dt) {
        List<WasteItem> belt = controller.getBeltItems();
        int visibleCount = Math.min(3, belt.size());

        // 1. Add any new items entering the top 3 slots
        for (int i = 0; i < visibleCount; i++) {
            WasteItem item = belt.get(i);
            boolean exists = false;
            for (HudTicketVisual t : hudTickets) {
                if (!t.removing && t.item == item) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                Color hdr = (item.getRequiredStation() != null)
                        ? new Color(0.95f, 0.61f, 0.07f, 1f)
                        : new Color(0.18f, 0.8f, 0.44f, 1f);
                hudTickets.add(new HudTicketVisual(item, 12f + i * 54f, hdr));
            }
        }

        // 2. Sync active slots (pop-in + smooth left slide) and shrink out removed items
        Iterator<HudTicketVisual> it = hudTickets.iterator();
        while (it.hasNext()) {
            HudTicketVisual t = it.next();
            if (!t.removing) {
                int slotIdx = -1;
                for (int i = 0; i < visibleCount; i++) {
                    if (belt.get(i) == t.item) {
                        slotIdx = i;
                        break;
                    }
                }
                if (slotIdx == -1) {
                    float curScale = Math.min(1f, t.getScale());
                    t.removing = true;
                    t.animTimer = HUD_TICKET_SHRINK * (float) Math.sqrt(Math.max(0.01f, curScale));
                } else {
                    t.targetX = 12f + slotIdx * 54f;
                    t.x += (t.targetX - t.x) * Math.min(1f, dt * 14f);
                    t.displayTag = t.item.getDisplayTag();
                    t.headerCol = (t.item.getRequiredStation() != null)
                            ? new Color(0.95f, 0.61f, 0.07f, 1f)
                            : new Color(0.18f, 0.8f, 0.44f, 1f);
                    t.animTimer = Math.min(HUD_TICKET_POP, t.animTimer + dt);
                }
            } else {
                t.animTimer -= dt;
                if (t.animTimer <= 0f) {
                    it.remove();
                }
            }
        }
    }

    private void drawOvercookedMinimalistHud() {
        Player p = controller.getPlayer();
        FacilityLevel lvl = controller.getCurrentLevel();

        // 1. Compact Top-Left Currency Badge (counts up live as victory or Endless coins magnetize in!)
        int shownCredits = victoryCelebrationActive
                ? victoryDisplayedCredits
                : (creditAwardActive ? creditAwardDisplayed : p.getCredits());
        float popRatio = Math.min(1f, Math.max(coinHudPopTimer, creditAwardBadgePop) / 0.14f);
        String balTxt = "$" + formatMoney(shownCredits);
        glyphLayout.setText(assets.fontSmall, balTxt);
        float balW = Math.max(82f, glyphLayout.width + 36f);
        Color balBorder = (popRatio > 0f)
                ? new Color(1f, 0.92f + 0.08f * popRatio, 0.25f + 0.65f * popRatio, 1f)
                : Color.GOLD;
        drawHudPanel(12, 10, balW, 30, new Color(0.12f, 0.18f, 0.24f, 0.96f), balBorder);
        float iconSize = 16f + 4f * popRatio;
        float iconOff = (iconSize - 16f) / 2f;
        drawSpriteTopDown(assets.currencyIconTexture, 18f - iconOff, 17f - iconOff, iconSize, iconSize, Color.WHITE, false);
        drawCenteredText(assets.fontSmall, balTxt, 22f + balW / 2f, 25, (popRatio > 0f) ? Color.WHITE : Color.GOLD);

        // Draw shrinking cards behind active cards so incoming/sliding items layer cleanly
        for (int pass = 0; pass < 2; pass++) {
            boolean drawRemoving = (pass == 0);
            for (HudTicketVisual t : hudTickets) {
                if (t.removing != drawRemoving) continue;
                float scale = t.getScale();
                if (scale <= 0.02f) continue;

                float cx = t.x + 24f;
                float gdxCy = V_HEIGHT - 68f;
                boolean scaled = Math.abs(scale - 1f) > 0.002f;
                if (scaled) {
                    hudTicketMatrix.idt()
                            .translate(cx, gdxCy, 0f)
                            .scale(scale, scale, 1f)
                            .translate(-cx, -gdxCy, 0f);
                    batch.setTransformMatrix(hudTicketMatrix);
                }

                drawArcadePanel(t.x, 44f, 48f, 48f, new Color(0.96f, 0.96f, 0.96f, 0.94f), new Color(0.18f, 0.22f, 0.26f, 1f));
                drawBox(t.x + 2f, 46f, 44f, 7f, t.headerCol, Color.BLACK);
                batch.setColor(Color.WHITE);
                batch.draw(assets.getItemSprite(t.displayTag), t.x + 8f, V_HEIGHT - 88f, 32f, 32f);

                if (scaled) {
                    batch.setTransformMatrix(uiTransformActive ? uiTransform : uiIdentity);
                }
            }
        }

        int speedSt = controller.getTimerSpeedStage();
        float minPillX = 12f + balW + 10f;
        float maxRightX = btnHudPause.x - 10f;
        float maxPillW = maxRightX - minPillX;
        String shiftLabel;
        if (controller.isEndlessMode()) {
            if (controller.isEndlessBreakLeadActive()) {
                shiftLabel = "WAVE " + controller.getEndlessWave() + " CLEAR!  |  BREAK INCOMING...";
            } else if (controller.isEndlessBreakActive()) {
                shiftLabel = controller.isEndlessBreakEndLeadActive()
                        ? ("BREAK ENDING!  |  WAVE " + (controller.getEndlessWave() + 1) + " IN " + controller.getFormattedTimeRemaining())
                        : ("WAVE " + controller.getEndlessWave() + " CLEAR!  |  BREAK: " + controller.getFormattedTimeRemaining());
            } else {
                String modTag = (controller.getEndlessModifier() != GameController.EndlessModifier.STANDARD)
                        ? (" [" + controller.getEndlessModifier().label + "]") : "";
                shiftLabel = "WAVE " + controller.getEndlessWave() + modTag
                        + " | Haul: " + controller.getEndlessWaveHauled() + "/" + controller.getEndlessWaveQuota()
                        + " | " + controller.getFormattedTimeRemaining() + " (x" + speedSt + ")";
            }
        } else {
            shiftLabel = lvl.getTitle() + " | Haul: " + controller.getTransportedTrash() + "/" + lvl.getTrashQuota()
                    + " | " + controller.getFormattedTimeRemaining() + " (Spd x" + speedSt + ")";
        }
        glyphLayout.setText(assets.fontSmall, shiftLabel);
        if (glyphLayout.width + 18f > maxPillW) {
            shiftLabel = controller.isEndlessMode()
                    ? ("W" + controller.getEndlessWave() + " | " + controller.getEndlessWaveHauled() + "/" + controller.getEndlessWaveQuota()
                    + " | " + controller.getFormattedTimeRemaining() + " (x" + speedSt + ")")
                    : (lvl.getTitle() + " | " + controller.getTransportedTrash() + "/" + lvl.getTrashQuota()
                    + " | " + controller.getFormattedTimeRemaining() + " (x" + speedSt + ")");
            glyphLayout.setText(assets.fontSmall, shiftLabel);
        }
        float pillW = Math.min(maxPillW, Math.max(260f, glyphLayout.width + 24f));
        float pillX = Math.max(minPillX, Math.min(maxRightX - pillW, 450f - pillW / 2f));
        Color timerBorder = controller.isEndlessBreakActive()
                ? Color.CYAN
                : (speedSt >= 4 ? Color.RED : (speedSt == 3 ? Color.ORANGE : getStageAccentColor()));
        drawHudPanel(pillX, 10, pillW, 30, new Color(0.1f, 0.14f, 0.20f, 0.94f), timerBorder);
        drawCenteredText(assets.fontSmall, shiftLabel, pillX + pillW / 2f, 25,
                controller.isEndlessBreakActive() ? Color.GOLD : Color.WHITE);

        if (toastTimer > 0) {
            float alpha = Math.min(1f, toastTimer / 35f);
            glyphLayout.setText(assets.fontSmall, controller.getLastFeedback());
            float toastW = Math.max(380f, Math.min(680f, glyphLayout.width + 28f));
            drawArcadePanel(450f - toastW / 2f, 44, toastW, 20, new Color(0.08f, 0.11f, 0.14f, 0.85f * alpha), new Color(1f, 1f, 1f, 0.4f * alpha));
            drawCenteredText(assets.fontSmall, controller.getLastFeedback(), 450, 54, new Color(1f, 0.95f, 0.6f, alpha));
        }

        drawArcadeButton(btnHudPause, "PAUSE", new Color(0.32f, 0.40f, 0.50f, 0.96f));
        if (controller.isEndlessBreakActive() && !controller.isEndlessBreakEndLeadActive()
                && countdownTimer <= 0f && !isStageEnded()) {
            drawArcadeButton(btnHudSkipBreak, "SKIP BREAK >>", new Color(0.16f, 0.64f, 0.80f, 0.96f));
        }

        // 3.5 Left-Side Digital CleanerBot Interface (Unlocked at Lv.1+)
        if (controller.getCleanerBot().getLevel() > 0) {
            drawBotControlHud();
        }

        // 4. Bottom-Left Score & Streak (Dark Steel HUD Chassis aligned flush with HP box)
        String scoreTxt = String.valueOf(p.getScore());
        assets.fontLarge.getData().setScale(1.65f);
        glyphLayout.setText(assets.fontLarge, scoreTxt);
        float scoreW = Math.max(94f, glyphLayout.width + 26f);
        drawHudPanel(14, 452, scoreW, 54, new Color(0.10f, 0.15f, 0.22f, 0.96f), new Color(1.0f, 0.82f, 0.22f, 1f));
        assets.fontSmall.getData().setScale(0.78f);
        drawCenteredText(assets.fontSmall, "SCORE", 14f + scoreW / 2f, 464, new Color(0.68f, 0.80f, 0.92f, 1f));
        assets.fontSmall.getData().setScale(1.0f);
        drawCenteredText(assets.fontLarge, scoreTxt, 14f + scoreW / 2f, 486, new Color(1.0f, 0.88f, 0.28f, 1f));
        assets.fontLarge.getData().setScale(2.0f);

        int streakVal = p.getStreakMeter().getValue();
        if (streakVal > 0) {
            boolean hotStreak = streakVal >= 5;
            float streakX = 14f + scoreW + 8f;
            Color streakBg = hotStreak
                    ? new Color(0.24f, 0.15f, 0.08f, 0.96f)
                    : new Color(0.08f, 0.21f, 0.22f, 0.96f);
            Color streakBorder = hotStreak
                    ? new Color(1.0f, 0.78f, 0.20f, 1f)
                    : new Color(0.18f, 0.90f, 0.64f, 1f);
            Color streakTxt = hotStreak
                    ? new Color(1.0f, 0.90f, 0.38f, 1f)
                    : new Color(0.44f, 1.0f, 0.78f, 1f);
            drawHudPanel(streakX, 474, 102, 32, streakBg, streakBorder);
            drawCenteredText(assets.fontSmall, "STREAK x" + streakVal, streakX + 51f, 490, streakTxt);
        }

        // 4.5 Active Power-Up Buff Strip (top-center below toast)
        drawActivePowerUpHudStrip();

        // 5. Bottom-Right Compliance HP
        int comp = p.getComplianceMeter().getValue();
        Color gaugeCol = comp > 50 ? new Color(0.18f, 0.82f, 0.44f, 1f) : (comp > 25 ? Color.ORANGE : Color.RED);
        drawHudPanel(762, 452, 124, 54, new Color(0.12f, 0.16f, 0.20f, 0.94f), Color.LIGHT_GRAY);
        drawSpriteProgressBar(772, 483, 104, 13, comp / 100f, gaugeCol);
        drawCenteredText(assets.fontMedium, "HP: " + comp + "%", 824, 467, Color.WHITE);
    }

    private void drawActivePowerUpHudStrip() {
        List<String> labels = new ArrayList<>();
        List<Color> cols = new ArrayList<>();
        if (controller.hasTimeSlowRemaining()) {
            labels.add("CHRONO " + controller.getTimeSlowSeconds() + "s");
            cols.add(new Color(0.82f, 0.44f, 1.0f, 1f));
        }
        if (controller.isCoffeeBuffActive()) {
            labels.add("COFFEE " + controller.getCoffeeBuffSeconds() + "s");
            cols.add(Color.GOLD);
        }
        if (controller.isCryoIncineratorActive()) {
            labels.add("CRYO " + controller.getCryoIncineratorSeconds() + "s");
            cols.add(Color.CYAN);
        }
        if (controller.isWrenchOverclockActive()) {
            labels.add("3x MACH " + controller.getWrenchOverclockSeconds() + "s");
            cols.add(Color.ORANGE);
        }
        if (controller.getCleanerBot().isOvercharged()) {
            int sec = (int) Math.ceil(controller.getCleanerBot().getOverdriveTicks() / 60.0);
            labels.add("BOT 2x " + sec + "s");
            cols.add(Color.YELLOW);
        }
        if (labels.isEmpty()) return;

        float pillW = 92f;
        float gap = 6f;
        float totalW = labels.size() * pillW + (labels.size() - 1) * gap;
        float x = 450f - totalW * 0.5f;
        float y = (toastTimer > 0) ? 68f : 44f;
        assets.fontSmall.getData().setScale(0.82f);
        for (int i = 0; i < labels.size(); i++) {
            drawHudPanel(x + i * (pillW + gap), y, pillW, 19f, new Color(0.06f, 0.10f, 0.16f, 0.94f), cols.get(i));
            drawCenteredText(assets.fontSmall, labels.get(i), x + i * (pillW + gap) + pillW * 0.5f, y + 9.5f, cols.get(i));
        }
        assets.fontSmall.getData().setScale(1.0f);
    }

    private void renderMinigameOverlay() {
        if (activeMinigameStation == null) return;
        drawGbaDim(0.65f);

        boolean repairing = activeMinigameStation.isBroken();
        StationType type = activeMinigameStation.getType();
        Color borderCol = repairing ? Color.RED : Color.YELLOW;
        drawArcadePanel(140, 105, 620, 305, new Color(0.06f, 0.10f, 0.15f, 0.98f), borderCol);

        switch (type) {
            case WASHER -> {
                String hdr = repairing ? "HYDRO-WASHER REPAIR: SEAL LEAKING VALVES!" : "HYDRO-WASHER OVERDRIVE: SEAL VALVES!";
                drawCenteredText(assets.fontMedium, hdr, 450, 142, Color.CYAN);
                drawCenteredText(assets.fontSmall, "Click all remaining pressure valves to seal the drum!", 450, 170, Color.WHITE);
                for (Rectangle v : washerValves) {
                    drawArcadeButton(v, "SEAL VALVE", new Color(0.12f, 0.62f, 0.92f, 1f));
                }
            }
            case DISMANTLER -> {
                String hdr = repairing ? "DISMANTLER REPAIR: CALIBRATE LASER SAW!" : "DISMANTLER OVERDRIVE: LASER CUT!";
                drawCenteredText(assets.fontMedium, hdr, 450, 142, Color.ORANGE);
                drawCenteredText(assets.fontSmall, "Click [CALIBRATE] when the laser hits the GREEN zone! (" + sawHitsRemaining + " left)", 450, 172, Color.WHITE);

                batch.setColor(Color.WHITE);
                assets.uiBarFramePatch.draw(batch, 250f, V_HEIGHT - 225f - 36f, 400f, 36f);
                batch.setColor(new Color(0.18f, 0.82f, 0.42f, 0.78f));
                assets.uiBarFillPatch.draw(batch, 394f, V_HEIGHT - 228f - 30f, 112f, 30f);
                batch.setColor(Color.WHITE);
                float markerX = 254 + sawMarkerPos * 384;
                drawBox(markerX, 220, 8, 46, Color.RED, Color.YELLOW);

                drawArcadeButton(new Rectangle(320, 315, 260, 48), "CALIBRATE LASER!", new Color(0.90f, 0.45f, 0.12f, 1f));
            }
            case NEUTRALIZER -> {
                String hdr = repairing ? "NEUTRALIZER REPAIR: VENT OVERHEATED COILS!" : "NEUTRALIZER OVERDRIVE: COOL CORES!";
                drawCenteredText(assets.fontMedium, hdr, 450, 142, Color.GREEN);
                drawCenteredText(assets.fontSmall, "Click [COOL ROD] to drop all 3 plasma cores below 25%!", 450, 172, Color.WHITE);

                for (int i = 0; i < 3; i++) {
                    float rx = 275 + i * 125;
                    float hRatio = plasmaHeat[i];
                    Color rodCol = hRatio <= 0.25f ? Color.GREEN : (hRatio <= 0.6f ? Color.ORANGE : Color.RED);
                    drawSpriteVerticalBar(rx + 20f, 195f, 60f, 115f, hRatio, rodCol);
                    drawArcadeButton(new Rectangle(rx, 325, 100, 42), "COOL ROD " + (i + 1), new Color(0.15f, 0.72f, 0.58f, 1f));
                }
            }
        }
    }

    private Color getStageTint(boolean altTile) {
        int lvl = controller.isEndlessMode() ? 4 : ((controller.getCurrentLevel().getLevelNumber() - 1) % 5 + 1);
        return switch (lvl) {
            case 1 -> altTile ? new Color(0.82f, 1.0f, 0.88f, 1f) : new Color(0.75f, 0.94f, 0.82f, 1f);
            case 2 -> altTile ? new Color(1.0f, 0.88f, 0.72f, 1f) : new Color(0.94f, 0.82f, 0.66f, 1f);
            case 3 -> altTile ? new Color(0.68f, 0.85f, 1.0f, 1f) : new Color(0.60f, 0.78f, 0.96f, 1f);
            case 4 -> altTile ? new Color(0.68f, 0.98f, 0.96f, 1f) : new Color(0.60f, 0.90f, 0.88f, 1f);
            default -> altTile ? new Color(1.0f, 0.72f, 0.78f, 1f) : new Color(0.92f, 0.64f, 0.70f, 1f);
        };
    }

    private Color getStageAccentColor() {
        int theme = controller.isEndlessMode() ? 4 : ((controller.getCurrentLevel().getLevelNumber() - 1) % 5 + 1);
        return switch (theme) {
            case 1 -> new Color(0.18f, 0.85f, 0.44f, 1f);
            case 2 -> new Color(0.95f, 0.61f, 0.07f, 1f);
            case 3 -> new Color(0.0f, 0.82f, 0.95f, 1f);
            case 4 -> new Color(0.28f, 0.86f, 0.98f, 1f);
            default -> new Color(0.95f, 0.30f, 0.30f, 1f);
        };
    }

    private void drawTiledFloor() {
        for (int x = 0; x < V_WIDTH; x += 45) {
            for (int y = 0; y < V_HEIGHT; y += 45) {
                boolean alt = ((x / 45) + (y / 45)) % 2 == 0;
                batch.setColor(getStageTint(alt));
                batch.draw(alt ? assets.floorTileA : assets.floorTileB, x, y);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private ParticleKind getItemParticleKind(String tag) {
        if ("Chem (Leaking!)".equals(tag)) return ParticleKind.SPLASH;
        if ("Battery (Live!)".equals(tag)) return ParticleKind.SPARK;
        if ("Bottle (Dirty)".equals(tag) || "Box (Greasy)".equals(tag)) return ParticleKind.GREASE;
        return ParticleKind.DUST;
    }

    private void spawnItemImpactParticles(float cx, float cy, String tag, float intensity, boolean hitSolid) {
        ParticleKind kind = getItemParticleKind(tag);
        int count = (kind == ParticleKind.DUST)
                ? (hitSolid ? 5 : 3)
                : Math.max(4, Math.round((hitSolid ? 9 : 6) * Math.max(0.45f, intensity)));

        for (int i = 0; i < count; i++) {
            double ang = -Math.PI * (0.08 + Math.random() * 0.84);
            float spd = (32f + (float) (Math.random() * 88.0)) * (0.55f + 0.55f * intensity);
            float vx = (float) (Math.cos(ang) * spd);
            float vy = (float) (Math.sin(ang) * spd) - (hitSolid ? 18f : 10f);
            float grav = (kind == ParticleKind.DUST) ? 110f : 230f;
            float life = (kind == ParticleKind.DUST)
                    ? (0.20f + (float) (Math.random() * 0.14f))
                    : (0.28f + (float) (Math.random() * 0.24f));
            float size = (kind == ParticleKind.DUST)
                    ? (7f + (float) (Math.random() * 4f))
                    : (10f + (float) (Math.random() * 6f));
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 14.0),
                    cy + (float) ((Math.random() - 0.5) * 10.0),
                    vx, vy, grav, life, size, kind));
        }

        if (itemBounceSfxCooldown <= 0f) {
            float pitch = 0.88f + (float) (Math.random() * 0.28f) + (hitSolid ? 0.08f : 0f);
            float vol = 0.32f + 0.45f * Math.max(0.25f, intensity);
            switch (kind) {
                case SPLASH -> {
                    playSfx(assets.sfxItemSplash, pitch, vol);
                    if (hitSolid) playSfx(assets.sfxItemBounce, pitch * 0.9f, vol * 0.45f);
                }
                case SPARK -> {
                    playSfx(assets.sfxItemZap, pitch, vol * 0.85f);
                    if (hitSolid) playSfx(assets.sfxItemBounce, pitch * 1.1f, vol * 0.55f);
                }
                case GREASE -> {
                    playSfx(assets.sfxItemSplat, pitch, vol);
                    if (hitSolid) playSfx(assets.sfxItemBounce, pitch * 0.85f, vol * 0.40f);
                }
                default -> playSfx(assets.sfxItemBounce, pitch, vol * 0.78f);
            }
            itemBounceSfxCooldown = 0.045f;
        }
    }

    private void spawnIncineratorBurnBurst() {
        float cx = controller.getBeltEndX() + 24f;
        float cy = controller.getBeltEndY() + 24f;
        for (int i = 0; i < 18; i++) {
            float vx = (float) ((Math.random() - 0.5) * 95.0);
            float vy = -35f - (float) (Math.random() * 85.0);
            float life = 0.42f + (float) (Math.random() * 0.48f);
            float size = 12f + (float) (Math.random() * 10f);
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 28.0),
                    cy + (float) ((Math.random() - 0.5) * 14.0),
                    vx, vy, -25f, life, size, ParticleKind.BURN));
        }
    }

    private void spawnIncineratorFreezeBurst() {
        float cx = controller.getBeltEndX() + 24f;
        float cy = controller.getBeltEndY() + 24f;
        for (int i = 0; i < 14; i++) {
            double ang = Math.random() * Math.PI * 2.0;
            float spd = 38f + (float) (Math.random() * 75.0);
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 24.0),
                    cy + (float) ((Math.random() - 0.5) * 16.0),
                    (float) (Math.cos(ang) * spd),
                    (float) (Math.sin(ang) * spd) - 18f,
                    90f, 0.36f + (float) (Math.random() * 0.28f),
                    10f + (float) (Math.random() * 6f), ParticleKind.SPLASH));
        }
    }

    private void spawnIncineratorUnfreezeBurst() {
        float cx = controller.getBeltEndX() + 24f;
        float cy = controller.getBeltEndY() + 24f;
        for (int i = 0; i < 12; i++) {
            double ang = Math.random() * Math.PI * 2.0;
            float spd = 48f + (float) (Math.random() * 82.0);
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 20.0),
                    cy + (float) ((Math.random() - 0.5) * 14.0),
                    (float) (Math.cos(ang) * spd),
                    (float) (Math.sin(ang) * spd) - 24f,
                    -18f, 0.36f + (float) (Math.random() * 0.30f),
                    14f + (float) (Math.random() * 8f), ParticleKind.BURN));
        }
        for (int i = 0; i < 8; i++) {
            double ang = -Math.PI * (0.08 + Math.random() * 0.84);
            float spd = 65f + (float) (Math.random() * 95.0);
            ParticleKind k = (i % 2 == 0) ? ParticleKind.SPARK : ParticleKind.SPLASH;
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 22.0),
                    cy + (float) ((Math.random() - 0.5) * 12.0),
                    (float) (Math.cos(ang) * spd),
                    (float) (Math.sin(ang) * spd) - 15f,
                    220f, 0.30f + (float) (Math.random() * 0.22f),
                    10f + (float) (Math.random() * 6f), k));
        }
    }

    private void spawnMachineDamageSparks(WorkStation ws) {
        float cx = (float) ws.getX() + 42f;
        float cy = (float) ws.getY() + 34f;
        for (int i = 0; i < 12; i++) {
            double ang = -Math.PI * (0.05 + Math.random() * 0.90);
            float spd = 65f + (float) (Math.random() * 115.0);
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 22.0),
                    cy + (float) ((Math.random() - 0.5) * 14.0),
                    (float) (Math.cos(ang) * spd),
                    (float) (Math.sin(ang) * spd) - 20f,
                    270f, 0.28f + (float) (Math.random() * 0.22f),
                    11f + (float) (Math.random() * 6f), ParticleKind.SPARK));
        }
    }

    private void spawnMachineBreakBurst(WorkStation ws) {
        float cx = (float) ws.getX() + 42f;
        float cy = (float) ws.getY() + 34f;
        for (int i = 0; i < 18; i++) {
            double ang = Math.random() * Math.PI * 2.0;
            float spd = 75f + (float) (Math.random() * 140.0);
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 20.0),
                    cy + (float) ((Math.random() - 0.5) * 14.0),
                    (float) (Math.cos(ang) * spd),
                    (float) (Math.sin(ang) * spd) - 35f,
                    290f, 0.30f + (float) (Math.random() * 0.24f),
                    12f + (float) (Math.random() * 7f), ParticleKind.SPARK));
        }
        for (int i = 0; i < 4; i++) {
            fxParticles.add(new FxParticle(
                    cx + (float) ((Math.random() - 0.5) * 22.0),
                    cy - 6f,
                    (float) ((Math.random() - 0.5) * 24.0),
                    -24f - (float) (Math.random() * 20.0),
                    -16f, 0.65f + (float) (Math.random() * 0.25f),
                    18f + (float) (Math.random() * 8f), ParticleKind.SMOKE));
        }
    }

    private void updateFxParticles(float dt) {
        itemBounceSfxCooldown = Math.max(0f, itemBounceSfxCooldown - dt);

        if (!isGameplayPausedByTransition() && !controller.isGameOver() && !controller.isGameWon()) {
            // 0. Track 8-way player dash angle & emit wind-streak + dust trail sprites
            int activeCount = controller.isCoopMode() ? 2 : 1;
            for (int i = 0; i < activeCount; i++) {
                Player actor = (i == 0) ? controller.getPlayer() : controller.getPlayer2();
                float px = (float) actor.getX();
                float py = (float) actor.getY();

                float moveDist = 0f;
                if (prevPlayerX[i] >= 0f) {
                    float mvX = px - prevPlayerX[i];
                    float mvY = py - prevPlayerY[i];
                    moveDist = (float) Math.hypot(mvX, mvY);
                    if (moveDist > 0.45f) {
                        playerDashAngle[i] = (float) Math.toDegrees(Math.atan2(-mvY, mvX));
                    } else if (actor.isDashing() && !prevPlayerDashing[i]) {
                        playerDashAngle[i] = (float) Math.toDegrees(Math.atan2(-actor.getFacing().getDy(), actor.getFacing().getDx()));
                    }
                } else {
                    playerDashAngle[i] = (float) Math.toDegrees(Math.atan2(-actor.getFacing().getDy(), actor.getFacing().getDx()));
                }
                prevPlayerX[i] = px;
                prevPlayerY[i] = py;

                float pxPerSec = moveDist / Math.max(0.001f, dt);
                float targetSpeedFac = Math.min(2.6f, pxPerSec / 240f);
                if (actor.isDashing()) {
                    targetSpeedFac = Math.max(targetSpeedFac, 2.35f);
                }
                playerMoveSpeedFactor[i] += (targetSpeedFac - playerMoveSpeedFactor[i]) * Math.min(1f, dt * 10f);
                if (playerMoveSpeedFactor[i] < 0.01f && targetSpeedFac == 0f) {
                    playerMoveSpeedFactor[i] = 0f;
                }

                boolean dashing = actor.isDashing();
                if (dashing) {
                    float rad = (float) Math.toRadians(playerDashAngle[i]);
                    float dirX = (float) Math.cos(rad);
                    float dirY = (float) -Math.sin(rad); // Top-down Y

                    // Snappy initial sonic-boom SFX + boot-dust burst right as the dash breaks
                    if (!prevPlayerDashing[i]) {
                        playerDashAnimTime[i] = 0f;
                        dashTrailEmitTimer[i] = 0f;
                        playSfx(assets.sfxDash, 0.96f + (float) (Math.random() * 0.10f), 0.82f);
                        for (int k = 0; k < 3; k++) {
                            float spread = (float) ((Math.random() - 0.5) * 18.0);
                            fxParticles.add(new FxParticle(
                                    px - dirX * 14f - dirY * spread,
                                    py + 12f - dirY * 10f + dirX * spread * 0.5f,
                                    -dirX * (36f + (float) Math.random() * 28f) + (float) ((Math.random() - 0.5) * 20.0),
                                    -dirY * (36f + (float) Math.random() * 28f) - 10f,
                                    25f, 0.28f + (float) (Math.random() * 0.12f),
                                    13f + (float) (Math.random() * 5f), ParticleKind.DUST));
                        }
                    }

                    playerDashAnimTime[i] += dt;
                    dashTrailEmitTimer[i] -= dt;
                    if (dashTrailEmitTimer[i] <= 0f) {
                        dashTrailEmitTimer[i] = 0.032f;
                        float side = (float) ((Math.random() - 0.5) * 22.0);
                        // Swept wind-streak sprite aligned to the dash angle
                        fxParticles.add(new FxParticle(
                                px - dirX * 16f - dirY * side,
                                py - dirY * 16f + dirX * side,
                                -dirX * (42f + (float) Math.random() * 26f),
                                -dirY * (42f + (float) Math.random() * 26f),
                                0f, 0.22f + (float) (Math.random() * 0.09f),
                                20f + (float) (Math.random() * 7f), ParticleKind.DASH_WIND, playerDashAngle[i]));
                        // Subtle floor dust puff at the boots
                        if (Math.random() < 0.65) {
                            fxParticles.add(new FxParticle(
                                    px - dirX * 12f + (float) ((Math.random() - 0.5) * 10.0),
                                    py + 13f + (float) ((Math.random() - 0.5) * 6.0),
                                    -dirX * 22f + (float) ((Math.random() - 0.5) * 18.0),
                                    -dirY * 18f - 8f,
                                    18f, 0.26f + (float) (Math.random() * 0.10f),
                                    11f + (float) (Math.random() * 5f), ParticleKind.DUST));
                        }
                    }
                } else {
                    playerDashAnimTime[i] = 0f;
                    dashTrailEmitTimer[i] = 0f;

                    // Sync footsteps to exact stride peaks (cos(walkCycle) zero-crossings = left/right boot strikes)
                    double wc = actor.getWalkCycle();
                    float curCos = (float) Math.cos(wc);
                    if (moveDist > 0.35f && wc > 0.01) {
                        if (prevWalkCos[i] > 0f && curCos <= 0f) {
                            playSfx(assets.sfxFootstep, 0.92f + (float) (Math.random() * 0.06f), 0.42f);
                        } else if (prevWalkCos[i] < 0f && curCos >= 0f) {
                            playSfx(assets.sfxFootstep, 1.04f + (float) (Math.random() * 0.06f), 0.42f);
                        }
                    }
                    prevWalkCos[i] = curCos;
                }
                boolean dashReadyNow = actor.isDashReady();
                if (dashReadyNow && !prevDashReady[i]) {
                    dashReadyFlashTimer[i] = 0.42f;
                }
                prevDashReady[i] = dashReadyNow;
                if (dashReadyFlashTimer[i] > 0f) {
                    dashReadyFlashTimer[i] = Math.max(0f, dashReadyFlashTimer[i] - dt);
                }
                prevPlayerDashing[i] = dashing;
            }

            CleanerBot botActor = controller.getCleanerBot();
            if (botActor.getLevel() > 0) {
                float bx = (float) botActor.getX();
                float by = (float) botActor.getY();
                float botDist = (prevBotX >= 0f) ? (float) Math.hypot(bx - prevBotX, by - prevBotY) : 0f;
                prevBotX = bx;
                prevBotY = by;

                boolean botMoving = botDist > 0.08f;
                float targetBlend = botMoving ? 1f : 0f;
                botMoveBlend += (targetBlend - botMoveBlend) * Math.min(1f, dt * 12f);
                if (!botMoving && botMoveBlend < 0.01f) botMoveBlend = 0f;
                if (botMoving) {
                    float botPxPerSec = botDist / Math.max(0.001f, dt);
                    float cycleRate = Math.min(14.5f, 7.5f + botPxPerSec * 0.025f);
                    botWalkCycle += dt * cycleRate;
                }
            } else {
                prevBotX = prevBotY = -1f;
                botMoveBlend = 0f;
            }

            // Subtle Super Saiyan electric spark aura while CleanerBot is Supercharged
            if (botActor.getLevel() > 0 && botActor.isOvercharged()) {
                botOverdriveSparkTimer -= dt;
                if (botOverdriveSparkTimer <= 0f) {
                    botOverdriveSparkTimer = 0.14f + (float) (Math.random() * 0.10f);
                    float sx = (float) botActor.getX() + (float) ((Math.random() - 0.5) * 34.0);
                    float sy = (float) botActor.getY() - 8f + (float) ((Math.random() - 0.5) * 32.0);
                    fxParticles.add(new FxParticle(
                            sx, sy,
                            (float) ((Math.random() - 0.5) * 26.0),
                            -28f - (float) (Math.random() * 30.0),
                            -18f, 0.22f + (float) (Math.random() * 0.14f),
                            9f + (float) (Math.random() * 4f), ParticleKind.SPARK));
                }
            } else {
                botOverdriveSparkTimer = 0f;
            }

            // 1. Drain physical item bounce events from GameController
            for (GameController.ItemBounceEvent ev : controller.consumeBounceEvents()) {
                spawnItemImpactParticles((float) ev.x, (float) ev.y, ev.itemTag, ev.intensity, ev.hitSolid);
            }

            // 2. Subtle rolling/flying trail droplets for leaking, live, & greasy items
            rollTrailTimer -= dt;
            if (rollTrailTimer <= 0f) {
                rollTrailTimer = 0.075f;
                for (WasteItem item : controller.getThrownItems()) {
                    if (!item.isPhysicsActive() || item.getSpeed() < 1.6) continue;
                    ParticleKind k = getItemParticleKind(item.getDisplayTag());
                    if (k == ParticleKind.DUST) continue;
                    fxParticles.add(new FxParticle(
                            (float) item.getX() + 23f + (float) ((Math.random() - 0.5) * 12.0),
                            (float) (item.getY() - item.getZ()) + 28f,
                            (float) (-item.getVx() * 4.5 + (Math.random() - 0.5) * 28.0),
                            -18f - (float) (Math.random() * 24.0),
                            180f, 0.24f + (float) (Math.random() * 0.16f),
                            8f + (float) (Math.random() * 4f), k));
                }
            }

            // 3. Dismantler spark emission
            sparkEmitTimer -= dt;
            if (sparkEmitTimer <= 0f) {
                sparkEmitTimer = 0.045f;
                for (WorkStation ws : controller.getStations()) {
                    if (ws.getType() != StationType.DISMANTLER) continue;
                    boolean running = ws.getStoredItem() != null && !ws.isFinished() && !ws.isBroken();
                    if (running) {
                        for (int k = 0; k < 2; k++) {
                            float sx = (float) ws.getX() + 42f + (float) ((Math.random() - 0.5) * 20.0);
                            float sy = (float) ws.getY() + 36f + (float) ((Math.random() - 0.5) * 10.0);
                            double ang = -Math.PI * (0.15 + Math.random() * 0.70);
                            float spd = 55f + (float) (Math.random() * 95.0);
                            fxParticles.add(new FxParticle(
                                    sx, sy,
                                    (float) (Math.cos(ang) * spd),
                                    (float) (Math.sin(ang) * spd),
                                    260f, 0.28f + (float) (Math.random() * 0.22f),
                                    11f + (float) (Math.random() * 6f), ParticleKind.SPARK));
                        }
                    }
                }
            }

            // 4. Washer aqua splash emission while processing
            washerSplashTimer -= dt;
            if (washerSplashTimer <= 0f) {
                washerSplashTimer = 0.075f;
                for (WorkStation ws : controller.getStations()) {
                    if (ws.getType() != StationType.WASHER) continue;
                    boolean running = ws.getStoredItem() != null && !ws.isFinished() && !ws.isBroken();
                    if (running) {
                        for (int k = 0; k < 2; k++) {
                            float wx = (float) ws.getX() + 42f + (float) ((Math.random() - 0.5) * 26.0);
                            float wy = (float) ws.getY() + 34f + (float) ((Math.random() - 0.5) * 12.0);
                            double ang = -Math.PI * (0.18 + Math.random() * 0.64);
                            float spd = 38f + (float) (Math.random() * 64.0);
                            fxParticles.add(new FxParticle(
                                    wx, wy,
                                    (float) (Math.cos(ang) * spd),
                                    (float) (Math.sin(ang) * spd),
                                    210f, 0.32f + (float) (Math.random() * 0.22f),
                                    10f + (float) (Math.random() * 6f), ParticleKind.SPLASH));
                        }
                    }
                }
            }

            // 5. Incinerator ambient embers (extinguished & swapped to icy mist while Cryo-frozen!)
            emberEmitTimer -= dt;
            if (emberEmitTimer <= 0f) {
                boolean frozen = controller.isCryoIncineratorActive();
                emberEmitTimer = frozen ? 0.22f : 0.11f;
                float cx = controller.getBeltEndX() + 24f + (float) ((Math.random() - 0.5) * 28.0);
                float cy = controller.getBeltEndY() + 26f + (float) ((Math.random() - 0.5) * 10.0);
                if (frozen) {
                    fxParticles.add(new FxParticle(
                            cx, cy,
                            (float) ((Math.random() - 0.5) * 16.0),
                            -14f - (float) (Math.random() * 18.0),
                            -6f, 0.45f + (float) (Math.random() * 0.25f),
                            8f + (float) (Math.random() * 4f), ParticleKind.SPLASH));
                } else {
                    fxParticles.add(new FxParticle(
                            cx, cy,
                            (float) ((Math.random() - 0.5) * 26.0),
                            -28f - (float) (Math.random() * 34.0),
                            -12f, 0.55f + (float) (Math.random() * 0.35f),
                            10f + (float) (Math.random() * 6f), ParticleKind.BURN));
                }
            }

            // 6. Broken machine rising smoke (all station types)
            brokenSmokeTimer -= dt;
            if (brokenSmokeTimer <= 0f) {
                brokenSmokeTimer = 0.14f;
                for (WorkStation ws : controller.getStations()) {
                    if (!ws.isBroken()) continue;
                    float mx = (float) ws.getX() + 42f + (float) ((Math.random() - 0.5) * 28.0);
                    float my = (float) ws.getY() + 26f + (float) ((Math.random() - 0.5) * 10.0);
                    fxParticles.add(new FxParticle(
                            mx, my,
                            (float) ((Math.random() - 0.5) * 18.0) + 6f,
                            -22f - (float) (Math.random() * 20.0),
                            -14f, 0.72f + (float) (Math.random() * 0.32f),
                            16f + (float) (Math.random() * 8f), ParticleKind.SMOKE));
                }
            }
        }

        boolean cryoFrozen = controller.isCryoIncineratorActive();
        Iterator<FxParticle> it = fxParticles.iterator();
        while (it.hasNext()) {
            FxParticle p = it.next();
            if (cryoFrozen && p.kind == ParticleKind.BURN) {
                it.remove();
                continue;
            }
            p.age += dt;
            if (p.age >= p.life) {
                it.remove();
                continue;
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy += p.gravity * dt;
        }
    }

    private void renderFxParticles() {
        for (FxParticle p : fxParticles) {
            float prog = Math.max(0f, Math.min(0.999f, p.age / p.life));
            float alpha = (p.kind == ParticleKind.SMOKE)
                    ? (Math.min(1f, prog * 5f) * (1f - prog) * 0.90f)
                    : Math.min(1f, (1f - prog) * 1.45f);

            com.badlogic.gdx.graphics.g2d.TextureRegion[] frames = switch (p.kind) {
                case BURN      -> assets.burnFrames;
                case SPLASH    -> assets.splashFrames;
                case GREASE    -> assets.greaseFrames;
                case DUST      -> assets.dustFrames;
                case DASH_WIND -> assets.dashTrailFrames;
                case SMOKE     -> (assets.mapSmokeFrames != null && assets.mapSmokeFrames.length > 0) ? assets.mapSmokeFrames : assets.dustFrames;
                default        -> assets.sparkFrames;
            };
            if (frames == null || frames.length == 0) continue;
            int fIdx = (int) (prog * frames.length);
            float scaleMul = (p.kind == ParticleKind.SMOKE)
                    ? (0.75f + 0.70f * prog)
                    : ((p.kind == ParticleKind.BURN || p.kind == ParticleKind.SPLASH || p.kind == ParticleKind.DUST)
                    ? (0.85f + 0.35f * prog)
                    : (p.kind == ParticleKind.DASH_WIND ? (0.95f + 0.25f * prog) : (1.0f - 0.25f * prog)));
            float drawSize = p.size * scaleMul;
            float drawX = p.x - drawSize / 2f;
            float drawY = V_HEIGHT - (p.y + drawSize / 2f);
            batch.setColor(1f, 1f, 1f, (p.kind == ParticleKind.DASH_WIND) ? (alpha * 0.78f) : alpha);
            com.badlogic.gdx.graphics.g2d.TextureRegion reg = frames[fIdx];
            if (p.kind == ParticleKind.DASH_WIND) {
                batch.draw(reg, drawX, drawY, drawSize / 2f, drawSize / 2f, drawSize, drawSize, 1f, 1f, p.angle);
            } else if (p.flipX) {
                batch.draw(reg, drawX + drawSize, drawY, -drawSize, drawSize);
            } else {
                batch.draw(reg, drawX, drawY, drawSize, drawSize);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private void drawStageFloorHighlights() {
        if (isStageEnded()) return;
        WorkStation nearestWs1 = controller.getNearbyStation(controller.getPlayer(), 92);
        WorkStation nearestWs2 = controller.isCoopMode()
                ? controller.getNearbyStation(controller.getPlayer2(), 92)
                : null;
        for (WorkStation ws : controller.getStations()) {
            if (ws == nearestWs1 || ws == nearestWs2) {
                Color hl = ws.isBroken() ? Color.RED : (ws == nearestWs1 ? Color.CYAN : Color.ORANGE);
                drawBox((float) ws.getX() - 3f, (float) ws.getY() - 3f, 90f, 78f, hl, Color.WHITE);
            }
        }

        Player p1 = controller.getPlayer();
        Player p2 = controller.getPlayer2();
        boolean p1Stamp = p1.getHeldItem() != null && p1.getHeldItem().getPowerUpType() == PowerUpType.GOLDEN_STAMP;
        boolean p2Stamp = controller.isCoopMode() && p2.getHeldItem() != null && p2.getHeldItem().getPowerUpType() == PowerUpType.GOLDEN_STAMP;
        StorageBay nearestBay1 = p1Stamp ? controller.getNearbyBay(p1.getX(), p1.getY(), 108) : controller.getNearbyBay(p1, 96);
        StorageBay nearestBay2 = controller.isCoopMode()
                ? (p2Stamp ? controller.getNearbyBay(p2.getX(), p2.getY(), 108) : controller.getNearbyBay(p2, 96))
                : null;
        for (StorageBay bay : controller.getBays()) {
            if (!bay.isBeingHauled() && (bay == nearestBay1 || bay == nearestBay2)) {
                boolean goldHl = (bay == nearestBay1 && p1Stamp) || (bay == nearestBay2 && p2Stamp);
                drawBox(bay.getX() - 3f, bay.getY() - 3f, 94f, 78f, goldHl ? Color.GOLD : Color.GREEN, Color.WHITE);
            }
        }
    }

    private void drawConveyorBeltOnly() {
        int sx = controller.getBeltStartX();
        int sy = controller.getBeltStartY();
        int ex = controller.getBeltEndX();
        int ey = controller.getBeltEndY();

        boolean horizontal = Math.abs(ex - sx) >= Math.abs(ey - sy);
        if (horizontal) {
            int minX = Math.min(sx, ex);
            int maxX = Math.max(sx, ex);
            int bw = (maxX - minX) + 48;
            int by = sy - 8;

            // 3-slice rounded steel support deck, legs, & cast shadow tucked cleanly under the horizontal belt
            drawHorizontalPlatform3Slice(assets.beltPlatformHorizontalTexture, minX - 6f, by + 54f, bw + 12f, 22f);

            drawArcadePanel(minX - 6, by - 4, bw + 12, 62, new Color(0.20f, 0.24f, 0.28f, 1f), getStageAccentColor());

            int dir = (ex >= sx) ? 1 : -1;
            Texture beltTex = assets.beltHorizontalTexture;
            float tileW = Math.max(8f, 54f * beltTex.getWidth() / Math.max(1f, beltTex.getHeight()));
            float scrollFrac = (beltScrollPx / tileW) % 1f;
            float repeats = bw / tileW;
            float u0 = (dir > 0) ? -scrollFrac : (repeats - scrollFrac);
            float u1 = (dir > 0) ? (repeats - scrollFrac) : -scrollFrac;
            batch.setColor(Color.WHITE);
            batch.draw(beltTex, minX, V_HEIGHT - (by + 54), bw, 54, u0, 1f, u1, 0f);
        } else {
            int minY = Math.min(sy, ey);
            int maxY = Math.max(sy, ey);
            int bh = (maxY - minY) + 48;
            int bx = sx - 8;

            // 3-slice rounded vertical support gantry, side-brackets, & bottom pedestal (tucked inside top corners)
            drawVerticalPlatform3Slice(assets.beltPlatformVerticalTexture, bx - 11f, minY - 6f, 76f, bh + 28f);

            drawArcadePanel(bx - 4, minY - 6, 62, bh + 12, new Color(0.20f, 0.24f, 0.28f, 1f), getStageAccentColor());

            int dir = (ey >= sy) ? 1 : -1;
            Texture beltTex = assets.beltVerticalTexture;
            float tileH = Math.max(8f, 54f * beltTex.getHeight() / Math.max(1f, beltTex.getWidth()));
            float scrollFrac = (beltScrollPx / tileH) % 1f;
            float repeats = bh / tileH;
            float v0 = (dir > 0) ? (repeats - scrollFrac) : -scrollFrac;
            float v1 = (dir > 0) ? -scrollFrac : (repeats - scrollFrac);
            batch.setColor(Color.WHITE);
            batch.draw(beltTex, bx, V_HEIGHT - (minY + bh), 54, bh, 0f, v0, 1f, v1);
        }
    }

    private void drawHorizontalPlatform3Slice(Texture tex, float topDownX, float topDownY, float totalW, float drawH) {
        int texW = Math.max(4, tex.getWidth());
        int texH = Math.max(1, tex.getHeight());
        int capSrcW = Math.max(1, texW / 4);
        int midSrcW = Math.max(1, texW - capSrcW * 2);
        float scale = drawH / texH;
        float capW = Math.min(totalW * 0.5f, capSrcW * scale);
        float midW = midSrcW * scale;
        float gdxY = V_HEIGHT - (topDownY + drawH);

        batch.setColor(Color.WHITE);
        batch.draw(tex, topDownX, gdxY, capW, drawH, 0, 0, capSrcW, texH, false, false);
        batch.draw(tex, topDownX + totalW - capW, gdxY, capW, drawH, texW - capSrcW, 0, capSrcW, texH, false, false);

        float curX = topDownX + capW;
        float endMidX = topDownX + totalW - capW;
        while (curX < endMidX - 0.5f) {
            float chunkW = Math.min(midW, endMidX - curX);
            int chunkSrcW = Math.max(1, Math.min(midSrcW, Math.round(chunkW / scale)));
            batch.draw(tex, curX, gdxY, chunkW, drawH, capSrcW, 0, chunkSrcW, texH, false, false);
            curX += chunkW;
        }
    }

    private void drawVerticalPlatform3Slice(Texture tex, float topDownX, float topDownY, float drawW, float totalH) {
        int texW = Math.max(1, tex.getWidth());
        int texH = Math.max(4, tex.getHeight());
        int capSrcH = Math.max(1, texH / 4);
        int midSrcH = Math.max(1, texH - capSrcH * 2);
        float scale = drawW / texW;
        float capH = Math.min(totalH * 0.5f, capSrcH * scale);
        float midH = midSrcH * scale;

        batch.setColor(Color.WHITE);
        batch.draw(tex, topDownX, V_HEIGHT - (topDownY + capH), drawW, capH, 0, 0, texW, capSrcH, false, false);
        batch.draw(tex, topDownX, V_HEIGHT - (topDownY + totalH), drawW, capH, 0, texH - capSrcH, texW, capSrcH, false, false);

        float curY = topDownY + capH;
        float endMidY = topDownY + totalH - capH;
        while (curY < endMidY - 0.5f) {
            float chunkH = Math.min(midH, endMidY - curY);
            int chunkSrcH = Math.max(1, Math.min(midSrcH, Math.round(chunkH / scale)));
            batch.draw(tex, topDownX, V_HEIGHT - (curY + chunkH), drawW, chunkH, 0, capSrcH, texW, chunkSrcH, false, false);
            curY += chunkH;
        }
    }

    private void drawIncineratorOnly() {
        float incX = controller.getBeltEndX() - 14f;
        float incY = controller.getBeltEndY() - 10f;
        batch.setColor(Color.WHITE);
        batch.draw(assets.incineratorTexture, incX, V_HEIGHT - incY - 68f);

        if (controller.isCryoIncineratorActive()) {
            float shimmer = 0.78f + 0.22f * (float) Math.sin(menuAnimTick * 1.1f);
            drawBox(incX + 16f, incY + 16f, 44f, 38f, new Color(0.28f, 0.88f, 1.0f, 0.84f * shimmer), Color.WHITE);
            drawBox(incX + 22f, incY + 22f, 32f, 24f, new Color(0.75f, 0.97f, 1.0f, 0.80f), Color.CLEAR);
            drawCenteredText(assets.fontSmall, "ICE", incX + 38f, incY + 34f, new Color(0.06f, 0.22f, 0.36f, 1f));
        } else {
            float flicker1 = (float) (Math.sin(menuAnimTick * 1.8f) * 4f);
            float flicker2 = (float) (Math.cos(menuAnimTick * 2.5f) * 3f);
            drawBox(incX + 20f, incY + 24f - flicker1, 36f, 26f + flicker1, new Color(0.92f, 0.25f, 0.12f, 0.95f), Color.CLEAR);
            drawBox(incX + 26f, incY + 28f - flicker2, 24f, 20f + flicker2, new Color(0.98f, 0.62f, 0.10f, 0.95f), Color.CLEAR);
            drawBox(incX + 31f, incY + 34f, 14f, 13f, new Color(1f, 0.95f, 0.4f, 1f), Color.CLEAR);
        }

        for (int gx = 20; gx <= 54; gx += 11) {
            drawBox(incX + gx, incY + 18f, 3f, 34f, new Color(0.12f, 0.14f, 0.16f, 0.85f), Color.CLEAR);
        }
    }

    private com.badlogic.gdx.graphics.glutils.ShaderProgram createPipeCutoutShader() {
        String vert = """
                attribute vec4 a_position;
                attribute vec4 a_color;
                attribute vec2 a_texCoord0;
                uniform mat4 u_projTrans;
                varying vec4 v_color;
                varying vec2 v_texCoords;
                varying vec2 v_worldPos;
                void main() {
                    v_color = a_color;
                    v_color.a = v_color.a * (255.0 / 254.0);
                    v_texCoords = a_texCoord0;
                    v_worldPos = a_position.xy;
                    gl_Position = u_projTrans * a_position;
                }
                """;
        String frag = """
                #ifdef GL_ES
                #define LOWP lowp
                precision mediump float;
                #else
                #define LOWP
                #endif
                varying LOWP vec4 v_color;
                varying vec2 v_texCoords;
                varying vec2 v_worldPos;
                uniform sampler2D u_texture;
                uniform vec2 u_p1Pos;
                uniform vec2 u_p2Pos;
                uniform float u_hasP2;
                uniform float u_innerR;
                uniform float u_outerR;
                uniform float u_minAlpha;
                void main() {
                    vec4 texCol = v_color * texture2D(u_texture, v_texCoords);
                    float d = distance(v_worldPos, u_p1Pos);
                    if (u_hasP2 > 0.5) {
                        d = min(d, distance(v_worldPos, u_p2Pos));
                    }
                    float fade = mix(u_minAlpha, 1.0, smoothstep(u_innerR, u_outerR, d));
                    gl_FragColor = vec4(texCol.rgb, texCol.a * fade);
                }
                """;
        com.badlogic.gdx.graphics.glutils.ShaderProgram shader =
                new com.badlogic.gdx.graphics.glutils.ShaderProgram(vert, frag);
        if (!shader.isCompiled()) {
            shader.dispose();
            return null;
        }
        return shader;
    }

    private void drawIncineratorRoofVents() {
        int sx = controller.getBeltStartX();
        int sy = controller.getBeltStartY();
        int ex = controller.getBeltEndX();
        int ey = controller.getBeltEndY();
        float incX = ex - 14;
        float incY = ey - 10;

        float pipeCenterX = sx + 23;
        float nozzleBottomY = Math.max(18, sy - 22);
        drawBox(pipeCenterX - 20, sy + 6, 40, 12, new Color(0f, 0f, 0f, 0.38f), Color.CLEAR);

        boolean useCutout = (pipeCutoutShader != null);
        if (useCutout) {
            Player p1 = controller.getPlayer();
            Player p2 = controller.getPlayer2();
            batch.setShader(pipeCutoutShader);
            pipeCutoutShader.setUniformf("u_p1Pos", (float) p1.getX(), V_HEIGHT - ((float) p1.getY() - 10f));
            pipeCutoutShader.setUniformf("u_p2Pos", (float) p2.getX(), V_HEIGHT - ((float) p2.getY() - 10f));
            pipeCutoutShader.setUniformf("u_hasP2", controller.isCoopMode() ? 1f : 0f);
            pipeCutoutShader.setUniformf("u_innerR", 46f);
            pipeCutoutShader.setUniformf("u_outerR", 122f);
            pipeCutoutShader.setUniformf("u_minAlpha", 0.14f);
        }

        if (incY > 0) {
            Texture ventTex = assets.ventPipeTexture;
            float ventTileH = Math.max(8f, 24f * ventTex.getHeight() / Math.max(1f, ventTex.getWidth()));
            boolean verticalTopToBottom = Math.abs(ey - sy) > Math.abs(ex - sx) && ey > sy;
            if (verticalTopToBottom) {
                float ductX = incX - 28;
                // Rotated horizontal elbow segment joining the side duct into the incinerator
                batch.setColor(Color.WHITE);
                batch.draw(ventTex, ductX + 12f, V_HEIGHT - (incY + 22f) - 14f, 12f, 14f, 24f, 28f,
                        1f, 1f, 90f, 0, 0, ventTex.getWidth(), ventTex.getHeight(), false, false);
                drawTiledPipeVertical(ventTex, ductX - 2f, 0f, 24f, incY + 30f, ventTileH);
            } else {
                drawTiledPipeVertical(ventTex, incX + 9f, 0f, 24f, incY + 4f, ventTileH);
                drawTiledPipeVertical(ventTex, incX + 43f, 0f, 24f, incY + 4f, ventTileH);
            }
        }

        if (nozzleBottomY > 14) {
            Texture pipeTex = assets.intakePipeTexture;
            float pipeTileH = Math.max(8f, 40f * pipeTex.getHeight() / Math.max(1f, pipeTex.getWidth()));
            drawTiledPipeVertical(pipeTex, pipeCenterX - 20f, 0f, 40f, nozzleBottomY - 12f, pipeTileH);
        }

        drawSpriteTopDown(assets.intakeNozzleTexture, pipeCenterX - 26f, nozzleBottomY - 18f, 52f, 20f, Color.WHITE, false);

        if (useCutout) {
            if (activeWorldShader != null) {
                bindTimeStopShader();
            } else {
                batch.setShader(null);
            }
        }
    }

    private boolean isTimeStopEffectActive() {
        return controller.isTimeSlowActive() && !doorTransitionActive && countdownTimer <= 0f;
    }

    private void bindTimeStopShader() {
        if (timeStopShader == null) return;
        batch.setShader(timeStopShader);
        timeStopShader.setUniformf("u_origin", controller.getTimeSlowOriginX(), V_HEIGHT - controller.getTimeSlowOriginY());
        timeStopShader.setUniformf("u_waveRadius", timeStopWaveRadius);
        timeStopShader.setUniformf("u_waveAlpha", timeStopWaveAlpha);
        float strength = (isTimeStopEffectActive() && timeStopWaveAlpha <= 0.01f) ? 1f : timeStopBlend;
        timeStopShader.setUniformf("u_tintStrength", strength);
    }

    private com.badlogic.gdx.graphics.glutils.ShaderProgram createTimeStopShader() {
        String vert = """
                attribute vec4 a_position;
                attribute vec4 a_color;
                attribute vec2 a_texCoord0;
                uniform mat4 u_projTrans;
                varying vec4 v_color;
                varying vec2 v_texCoords;
                varying vec2 v_worldPos;
                void main() {
                    v_color = a_color;
                    v_color.a = v_color.a * (255.0 / 254.0);
                    v_texCoords = a_texCoord0;
                    v_worldPos = a_position.xy;
                    gl_Position = u_projTrans * a_position;
                }
                """;
        String frag = """
                #ifdef GL_ES
                #define LOWP lowp
                precision mediump float;
                #else
                #define LOWP
                #endif
                varying LOWP vec4 v_color;
                varying vec2 v_texCoords;
                varying vec2 v_worldPos;
                uniform sampler2D u_texture;
                uniform vec2 u_origin;
                uniform float u_waveRadius;
                uniform float u_waveAlpha;
                uniform float u_tintStrength;
                void main() {
                    vec4 texCol = v_color * texture2D(u_texture, v_texCoords);
                    float d = distance(v_worldPos, u_origin);
                    vec3 rgb = texCol.rgb;

                    // ZA WARUDO moody indigo-sepia frozen time wash inside the sphere
                    float insideMask = 1.0 - smoothstep(u_waveRadius - 26.0, u_waveRadius + 10.0, d);
                    float luma = dot(rgb, vec3(0.299, 0.587, 0.114));
                    vec3 frozen = mix(vec3(luma * 0.72, luma * 0.68, luma * 1.08), rgb * vec3(0.76, 0.72, 1.08), 0.35);
                    rgb = mix(rgb, frozen, insideMask * u_tintStrength * 0.85);

                    // Expanding negative-inversion shockwave ring
                    float ring = (1.0 - smoothstep(0.0, 56.0, abs(d - u_waveRadius))) * u_waveAlpha;
                    vec3 inv = vec3(1.0) - rgb;
                    vec3 ringTint = mix(inv, vec3(0.88, 0.52, 1.0), 0.28);
                    rgb = mix(rgb, ringTint, ring);

                    gl_FragColor = vec4(rgb, texCol.a);
                }
                """;
        com.badlogic.gdx.graphics.glutils.ShaderProgram shader =
                new com.badlogic.gdx.graphics.glutils.ShaderProgram(vert, frag);
        if (!shader.isCompiled()) {
            shader.dispose();
            return null;
        }
        return shader;
    }

    private void drawTiledPipeVertical(Texture tex, float topDownX, float topDownY, float w, float h, float tileH) {
        if (h <= 0f) return;
        float gdxY = V_HEIGHT - topDownY - h;
        float repeats = h / Math.max(1f, tileH);
        batch.setColor(Color.WHITE);
        // Anchored to bottom seam (v=1) so collars always align cleanly with the nozzle/incinerator
        batch.draw(tex, topDownX, gdxY, w, h, 0f, 1f, 1f, 1f - repeats);
    }

    private void drawSingleWorkStation(WorkStation ws) {
        float sx = (float) ws.getX();
        float sy = (float) ws.getY();
        boolean running = ws.getStoredItem() != null && !ws.isFinished() && !ws.isBroken();
        float shake = running ? (float) (Math.sin(menuAnimTick * 3.0f) * 1.8f) : 0f;

        float hpRatio = ws.getHealthRatio();
        batch.setColor(1f, 0.45f + 0.55f * hpRatio, 0.45f + 0.55f * hpRatio, 1f);
        batch.draw(assets.getStationSprite(ws.getType()), sx + shake, V_HEIGHT - sy - 72f);
        batch.setColor(Color.WHITE);

        if (ws.getHealth() < ws.getMaxHealth()) {
            Color hpCol = ws.isBroken() ? Color.RED : (hpRatio > 0.5f ? Color.ORANGE : Color.SCARLET);
            drawSpriteProgressBar(sx + 7f, sy + 62f, 70f, 10f, hpRatio, hpCol);
        }

        if (!ws.isBroken() && running && ws.getType() == StationType.NEUTRALIZER) {
            float pulse = 0.35f + (float) Math.abs(Math.sin(menuAnimTick * 1.4f)) * 0.45f;
            drawBox(sx + 20f, sy + 18f, 44f, 36f, new Color(0.1f, 1f, 0.6f, pulse), Color.CLEAR);
        }

        if (ws.getStoredItem() != null) {
            ws.getStoredItem().setPosition(sx + 19f + shake, sy + 16f);
            drawWasteItem(ws.getStoredItem());
            Color barCol = ws.isWrongItemProcessing() ? Color.RED : (ws.isFinished() ? Color.GREEN : Color.YELLOW);
            drawSpriteProgressBar(sx + 7f, sy - 13f, 70f, 10f, ws.getProgressRatio(), barCol);
        }
    }

    private void drawForklift() {
        // Draw Large Side-Profile Forklift (138x102) + Sleeping/Active Human Operator Seated Inside Cab!
        float fx = controller.getForkliftX() - 18;
        float fy = controller.getForkliftY() - 24;
        boolean busy = controller.isForkliftBusy();
        boolean caffeinated = controller.isCoffeeBuffActive();
        boolean driverAwake = busy || forkliftForceAwakeVisual || caffeinated;
        boolean wheelsMoving = busy && forkliftActuallyMoving && !isGameplayPausedByTransition();
        boolean nearFk = !driverAwake && !isStageEnded()
                && (controller.isNearForklift(controller.getPlayer(), 96)
                || (controller.isCoopMode() && controller.isNearForklift(controller.getPlayer2(), 96)));

        float vehicleBob = wheelsMoving ? (float) (Math.sin(menuAnimTick * (controller.isTimeSlowActive() ? 0.6f : 2.4f)) * 1.5f) : 0f;
        float driverBob  = busy
                ? vehicleBob
                : (float) (Math.sin(menuAnimTick * (caffeinated ? 0.85f : 0.45f)) * 1.5f);
        boolean flipX = controller.isForkliftFacingLeft();

        // Clean dark tire shadow (driver outline handles the interaction highlight)
        float shadowX = flipX ? (fx + 22f) : (fx + 10f);
        float shadowY = fy + 85f;
        drawSpriteTopDown(assets.mapPathBrushTexture, shadowX, shadowY, 104f, 14f, new Color(0f, 0f, 0f, 0.42f), false);

        float npcX = flipX ? (fx + 84f) : (fx + 54f);
        float npcY = fy + 48f + driverBob + (driverAwake ? 0f : 3f); // Only the sleeping driver breathes while parked!
        float driverSize = 64f;
        float driverX0 = npcX - driverSize * 0.5f;
        float driverTopY = npcY - 32f;

        // Auto-generated pixel-accurate silhouette outline hugging the driver inside the cab
        if (nearFk && assets.driverHighlightMask != null) {
            float pulse = 0.72f + 0.28f * (float) Math.sin(menuAnimTick * 0.9f);
            Color hlCol = controller.hasAnyFullBin()
                    ? new Color(0.22f, 1.0f, 0.54f, pulse)
                    : new Color(1.0f, 0.90f, 0.28f, pulse);
            drawPlayerLayer(assets.driverHighlightMask[1], driverX0, driverTopY, driverSize, hlCol, flipX);
        }

        drawPlayerLayer(assets.driverBody[1], driverX0, driverTopY, driverSize, Color.WHITE, flipX);
        drawPlayerLayer(assets.driverHat[1],  driverX0, driverTopY, driverSize, Color.WHITE, flipX);
        boolean driverBlinking = driverAwake && !forkliftForceAwakeVisual && (((menuAnimTick + 9.5f) % 32.0f) > 30.8f);
        drawPlayerLayer((driverAwake && !driverBlinking) ? assets.driverEyesOpen[1] : assets.driverEyesSleep[1],
                driverX0, driverTopY, driverSize, Color.WHITE, flipX);

        Texture fkTex = assets.forkliftTexture;
        if (wheelsMoving && assets.forkliftMoveFrames != null) {
            int fIdx = ((int) forkliftWheelPhase) % assets.forkliftMoveFrames.length;
            if (assets.forkliftMoveFrames[fIdx] != null) {
                fkTex = assets.forkliftMoveFrames[fIdx];
            }
        }
        batch.setColor(Color.WHITE);
        batch.draw(fkTex, fx, V_HEIGHT - (fy + vehicleBob) - 102,
                138, 102,
                0, 0, fkTex.getWidth(), fkTex.getHeight(), flipX, false);

        if (caffeinated) {
            drawSelectionCorners(fx + 10f, fy + 16f, 118f, 76f, Color.GOLD);
            drawCompactItemTag(npcX, fy + 6f, "CAFFEINATED " + controller.getCoffeeBuffSeconds() + "s", Color.GOLD);
        }

        // Floating "Zzz" Sleep Bubbles Above the Forklift Driver When Idle!
        if (!driverAwake) {
            for (int z = 0; z < 3; z++) {
                float phase = (menuAnimTick * 0.12f + z * 0.33f) % 1.0f;
                float zx = npcX + 10 + phase * 18f + (float) Math.sin(phase * 6.28f) * 4f;
                float zy = (npcY - 40) - phase * 28f;
                assets.fontSmall.setColor(0.75f, 0.92f, 1.0f, 1.0f - phase * 0.85f);
                assets.fontSmall.draw(batch, z == 0 ? "z" : "Z", zx, V_HEIGHT - zy);
            }
            batch.setColor(Color.WHITE);
        }

        StorageBay hauledBay = controller.getActiveHaulBay();
        if (hauledBay != null && hauledBay.isBeingHauled()) {
            int fillVis = controller.isCarryingFullBin() ? hauledBay.getCapacity() : 0;
            Texture binTex = assets.getBaySprite(hauledBay.getType(), fillVis, hauledBay.getCapacity());
            float binX = flipX ? (fx - 54) : (fx + 104);
            float binY = fy + 20 + vehicleBob;
            batch.setColor(Color.WHITE);
            batch.draw(binTex, binX, V_HEIGHT - binY - 72, 88, 72);
        }
    }

    private void drawSingleBay(StorageBay bay) {
        batch.setColor(Color.WHITE);
        batch.draw(
                assets.getBaySprite(bay.getType(), bay.getFillLevel(), bay.getCapacity()),
                bay.getX(),
                V_HEIGHT - bay.getY() - 72f
        );

        if (bay.isDoubleHaulStamped()) {
            drawSelectionCorners(bay.getX() - 2f, bay.getY() - 2f, 92f, 76f, getShinyGoldBorder());
            drawBox(bay.getX() + 58f, bay.getY() + 2f, 26f, 16f, new Color(0.14f, 0.10f, 0.02f, 0.96f), Color.GOLD);
            drawCenteredText(assets.fontSmall, "2x", bay.getX() + 71f, bay.getY() + 10f, Color.GOLD);
        }

        int cap = Math.max(1, bay.getCapacity());
        float barX = bay.getX() + 7f;
        float barY = bay.getY() + 61f;
        float barW = 74f;
        float barH = 10f;
        float ratio = Math.min(1f, (float) bay.getFillLevel() / cap);
        Color fillCol = bay.isFull() ? Color.RED : (bay.isReadyToHaul() ? Color.GREEN : Color.YELLOW);
        drawSpriteProgressBar(barX, barY, barW, barH, ratio, fillCol);

        // Subtle capacity tick marks + bright haul-ready threshold tick over the sprite bar
        float innerX = barX + 2f;
        float innerW = barW - 4f;
        float innerGdxY = V_HEIGHT - barY - barH + 2f;
        float innerH = barH - 4f;
        int tickStep = (cap <= 12) ? 1 : 2;
        batch.setColor(0f, 0f, 0f, 0.42f);
        for (int i = tickStep; i < cap; i += tickStep) {
            batch.draw(assets.whitePixel, innerX + (innerW * i / cap), innerGdxY, 1f, innerH);
        }
        if (cap > bay.getBaseCapacity()) {
            float markX = innerX + (innerW * bay.getBaseCapacity() / cap);
            batch.setColor(Color.WHITE);
            batch.draw(assets.whitePixel, markX, innerGdxY - 1f, 1.5f, innerH + 2f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawProximityIndicators() {
        if (isStageEnded()) return;
        Player p1 = controller.getPlayer();

        if (p1.getHeldItem() != null && p1.getHeldItem().isPowerUp()) {
            PowerUpType pt = p1.getHeldItem().getPowerUpType();
            String hint = switch (pt) {
                case COFFEE -> "Give Driver";
                case ENERGY_CAN -> "Slow Time";
                case SUPERCHARGER -> "Boost Bot";
                case GOLDEN_WRENCH -> {
                    WorkStation ws = controller.getNearbyStation(p1.getX(), p1.getY(), 108);
                    yield (ws != null && (ws.isBroken() || ws.getHealth() < ws.getMaxHealth())) ? "Fix Machine" : "3x Machines";
                }
                case CRYO_EXTINGUISHER -> "Freeze Fire";
                case MEDKIT -> "+20% HP";
                case GOLDEN_STAMP -> "2x Bin";
            };
            drawCompactItemTag((float) p1.getX(), (float) p1.getY() - 48f, hint, Color.GOLD);
            return;
        }

        if (p1.getHeldItem() == null && isNearAndrew(p1, 76f) && canReplayTutorialWithAndrew()) {
            drawFloatingIndicatorBadge(andrewX, andrewY - 46f, "Ask Andrew", Color.GOLD);
            return;
        }

        if (highlightedItemP1 != null) {
            float itemY = (float) highlightedItemP1.getY() - (highlightedItemP1.getSpawnDropTimer() * 2.2f);
            drawCompactItemTag((float) highlightedItemP1.getX() + 23f, itemY - 19f,
                    highlightedItemP1.getDisplayTag(), Color.CYAN);
            return;
        }

        StorageBay nearBay = controller.getNearbyBay(p1, 96);
        if (nearBay != null) {
            String tag = nearBay.getType().name() + " BIN (" + nearBay.getFillLevel() + "/" + nearBay.getCapacity() + ") [Tap: Drop Off]";
            drawFloatingIndicatorBadge(nearBay.getX() + 44f, nearBay.getY() - 16f, tag, Color.GREEN);
            return;
        }

        WorkStation nearWs = controller.getNearbyStation(p1, 92);
        if (nearWs != null) {
            String action = nearWs.isBroken()
                    ? "[SPACE/Click: Repair Minigame!]"
                    : (nearWs.isEmpty() ? "[Tap/Throw: Load]" : (nearWs.isFinished() ? "[Tap: Grab]" : "[Processing...]"));
            String tag = nearWs.getType().getLabel() + " (HP:" + nearWs.getHealth() + "/" + nearWs.getMaxHealth() + ") " + action;
            drawFloatingIndicatorBadge((float) nearWs.getX() + 42f, (float) nearWs.getY() - 22f, tag,
                    nearWs.isBroken() ? Color.RED : Color.CYAN);
            return;
        }

        if (!controller.isForkliftBusy() && controller.isNearForklift(p1, 92)) {
            boolean ready = controller.hasAnyFullBin();
            String msg = ready
                    ? "[SPACE: Wake Up & Haul Bins!]"
                    : "(Zzz... Put 4+ items in a Bin first)";
            drawFloatingIndicatorBadge(controller.getForkliftX() + 46f, controller.getForkliftY() - 28f,
                    msg, ready ? Color.GREEN : Color.ORANGE);
        }
    }

    private void drawFloatingIndicatorBadge(float centerX, float topDownY, String text, Color borderCol) {
        glyphLayout.setText(assets.fontSmall, text);
        float w = glyphLayout.width + 18f;
        float h = 22f;
        float clampedX = Math.max(10f, Math.min(V_WIDTH - w - 10f, centerX - w / 2f));
        float clampedY = Math.max(48f, topDownY);
        drawArcadePanel(clampedX, clampedY, w, h, new Color(0.08f, 0.12f, 0.16f, 0.94f), borderCol);
        drawCenteredText(assets.fontSmall, text, clampedX + w / 2f, clampedY + h / 2f, Color.WHITE);
    }

    private void drawCompactItemTag(float centerX, float topDownY, String text, Color accent) {
        assets.fontSmall.getData().setScale(0.82f);
        glyphLayout.setText(assets.fontSmall, text);
        float w = glyphLayout.width + 10f;
        float h = 15f;
        float clampedX = Math.max(10f, Math.min(V_WIDTH - w - 10f, centerX - w / 2f));
        float clampedY = Math.max(46f, topDownY);
        drawBox(clampedX, clampedY, w, h,
                new Color(0.06f, 0.09f, 0.13f, 0.86f),
                new Color(accent.r, accent.g, accent.b, 0.70f));
        drawCenteredText(assets.fontSmall, text, clampedX + w / 2f, clampedY + h / 2f, Color.WHITE);
        assets.fontSmall.getData().setScale(1.0f);
    }

    private WasteItem getInteractableWasteItem(Player actor) {
        if (actor == null || actor.getHeldItem() != null) return null;

        WorkStation brokenWs = controller.getNearbyStation(actor, 84);
        if (brokenWs != null && brokenWs.isBroken()) return null;

        double px = actor.getX();
        double py = actor.getY();

        WasteItem closestFloor = null;
        double bestFloorDist = GameController.FLOOR_GRAB_RANGE;
        for (WasteItem item : controller.getThrownItems()) {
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
        if (closestFloor != null) return closestFloor;

        if (controller.isNearForklift(actor, 92) && controller.hasAnyFullBin()) return null;

        WorkStation nearWs = controller.getNearbyStation(actor, 92);
        if (nearWs != null && nearWs.isFinished()) return null;

        WasteItem closestBelt = null;
        double bestBeltDist = GameController.BELT_GRAB_RANGE;
        for (WasteItem item : controller.getBeltItems()) {
            double ix = item.getX() + 23;
            double iy = item.getY() + 23;
            double dist = Math.hypot(ix - px, iy - py);
            if (dist < bestBeltDist && actor.isFacingTarget(ix, iy, 0.45)) {
                bestBeltDist = dist;
                closestBelt = item;
            }
        }
        return closestBelt;
    }

    private void drawWasteItem(WasteItem item) {
        if (screenState == ScreenState.PLAYING && !isGameplayPausedByTransition()) {
            item.updateVisualEase(Math.min(0.05f, Gdx.graphics.getDeltaTime()));
        }
        float ix = (float) item.getRenderX();
        float iy = (float) item.getRenderY();
        float bounceZ = (float) item.getZ();
        int dropTicks = item.getSpawnDropTimer();
        float drawY = iy;

        if (bounceZ > 0.5f || item.isPhysicsActive()) {
            float shadowScale = Math.max(0.50f, 1f - bounceZ / 95f);
            float sw = 32f * shadowScale;
            float sh = 9f * shadowScale;
            drawBox(ix + (46f - sw) / 2f, iy + 36f, sw, sh, new Color(0f, 0f, 0f, 0.38f * shadowScale), Color.CLEAR);
            drawY = iy - bounceZ;
        } else if (dropTicks > 0) {
            drawBox(ix + 8, iy + 34, 30, 8, new Color(0f, 0f, 0f, 0.32f), Color.CLEAR);
            drawY = iy - (dropTicks * 2.2f);
        }

        boolean isHeld = (item == controller.getPlayer().getHeldItem())
                || (controller.isCoopMode() && item == controller.getPlayer2().getHeldItem());
        if (item.isPowerUp() && !item.isPhysicsActive() && !isHeld) {
            drawY -= (float) Math.sin(menuAnimTick * 0.9f) * 3.5f;
        }

        float decayRatio = controller.getFloorDecayRatio(item);
        Texture itemTex = assets.getItemSprite(item.getDisplayTag());

        if (item.isPowerUp()) {
            Texture outlineTex = assets.getPowerUpOutlineMask(item.getPowerUpType());
            if (outlineTex != null) {
                float glow = 0.5f + 0.5f * (float) Math.sin(menuAnimTick * 1.15f);
                float padX = 2f * (46f / Math.max(1f, itemTex.getWidth()));
                float padY = 2f * (46f / Math.max(1f, itemTex.getHeight()));
                float outW = 46f + padX * 2f;
                float outH = 46f + padY * 2f;
                batch.setColor(1.0f, 0.82f + 0.16f * glow, 0.16f + 0.42f * glow, 0.72f + 0.28f * glow);
                batch.draw(outlineTex,
                        ix - padX, V_HEIGHT - drawY - 46f - padY,
                        23f + padX, 23f + padY,
                        outW, outH,
                        1f, 1f,
                        item.getRotation(),
                        0, 0, outlineTex.getWidth(), outlineTex.getHeight(),
                        false, false);
            }
        }

        boolean decayBlinkHidden = (decayRatio > 0.50f)
                && (((int) (menuAnimTick * (decayRatio > 0.78f ? 2.8f : 1.45f))) % 2 == 0);
        if (!decayBlinkHidden) {
            batch.setColor(Color.WHITE);
            batch.draw(itemTex,
                    ix, V_HEIGHT - drawY - 46f,
                    23f, 23f,
                    46f, 46f,
                    1f, 1f,
                    item.getRotation(),
                    0, 0, itemTex.getWidth(), itemTex.getHeight(),
                    false, false);
        }
        batch.setColor(Color.WHITE);

        if (decayRatio > 0.05f) {
            Color decayCol = (decayRatio > 0.75f) ? Color.RED : (decayRatio > 0.45f ? Color.ORANGE : Color.YELLOW);
            drawSpriteProgressBar(ix + 5f, drawY - 7f, 36f, 7f, 1f - decayRatio, decayCol);
        }

        if (item == highlightedItemP1 || item == highlightedItemP2) {
            boolean isP1 = (item == highlightedItemP1);
            drawSelectionCorners(ix + 5f, drawY + 2f, 36f, 34f,
                    isP1 ? Color.CYAN : Color.ORANGE);
        }
    }

    private void drawSelectionCorners(float topDownX, float topDownY, float w, float h, Color col) {
        float pulse = 0.68f + 0.32f * (float) Math.sin(menuAnimTick * 0.9f);
        float pad = (1f - pulse) * 1.0f;
        float x = topDownX - pad;
        float y = topDownY - pad;
        float fw = w + pad * 2f;
        float fh = h + pad * 2f;
        float gdxY = V_HEIGHT - y - fh;
        float t = 2f;
        float c = 6f;

        batch.setColor(col.r, col.g, col.b, 0.78f + 0.22f * pulse);
        // Top-Left
        batch.draw(assets.whitePixel, x, gdxY + fh - t, c, t);
        batch.draw(assets.whitePixel, x, gdxY + fh - c, t, c);
        // Top-Right
        batch.draw(assets.whitePixel, x + fw - c, gdxY + fh - t, c, t);
        batch.draw(assets.whitePixel, x + fw - t, gdxY + fh - c, t, c);
        // Bottom-Left
        batch.draw(assets.whitePixel, x, gdxY, c, t);
        batch.draw(assets.whitePixel, x, gdxY, t, c);
        // Bottom-Right
        batch.draw(assets.whitePixel, x + fw - c, gdxY, c, t);
        batch.draw(assets.whitePixel, x + fw - t, gdxY, t, c);
        batch.setColor(Color.WHITE);
    }

    private void drawCleanerBot(float bx, float by, float scale, float animTick, float jumpHeight) {
        drawCleanerBot(bx, by, scale, animTick, jumpHeight, false);
    }

    private void drawCleanerBot(float bx, float by, float scale, float animTick, float jumpHeight, boolean faceLiveDir) {
        CleanerBot bot = controller.getCleanerBot();
        float moveBlend = faceLiveDir ? botMoveBlend : (animTick > 0.01f ? 1f : 0f);
        float idleBlend = 1f - moveBlend;

        // Idle: calm hydraulic torso breath + delayed servo-arm float; Moving: tread stride & bounce
        float idlePhase = menuAnimTick * 0.42f;
        float idleBob   = (float) Math.sin(idlePhase) * 1.5f * scale;
        float walkBob   = (float) Math.abs(Math.sin(animTick)) * 1.8f * scale;
        float bob       = (idleBob * idleBlend + walkBob * moveBlend) - jumpHeight;

        float swing     = (float) Math.sin(animTick) * 3.0f * scale * moveBlend;
        float idleArmY  = (float) Math.sin(idlePhase - 0.85f) * 1.4f * scale * idleBlend;

        int row = getBotFacingRow(bot, faceLiveDir);
        boolean flipX = (row == 1) && (bot.getFacingDx() < 0);
        boolean sideView = (row == 1);
        boolean holdingItem = faceLiveDir && bot.getHeldItem() != null;

        float size = 64f * scale;
        float x0 = bx - size / 2f;
        float baseY = by - 41f * scale;
        float bodyY = baseY + bob;
        float bootJump = -jumpHeight;
        float armLift = ((jumpHeight > 6f) ? (-7f * scale) : 0f) + idleArmY;
        float armSwingX = sideView ? (swing * 0.75f) : 0f;
        float armSwingY = sideView ? 0f : (swing * 0.45f);

        // 1. Ground shadow locked to floor
        if (jumpHeight >= 0f) {
            float heightRatio = Math.min(1.35f, jumpHeight / (40f * scale));
            float shScale = Math.max(0.28f, 1f - heightRatio * 0.55f);
            float shW = size * shScale;
            float shH = size * shScale;
            float floorY = baseY + 2f * scale + size * 0.922f;
            drawSpriteTopDown(assets.playerShadow, bx - shW * 0.5f, floorY - shH * 0.922f, shW, shH,
                    new Color(1f, 1f, 1f, Math.max(0.22f, 1f - heightRatio * 0.45f)), false);
        }

        // 2. Back-facing arms (behind chassis)
        if (row == 2) {
            float holdShift = holdingItem ? (-8f * scale) : 0f;
            drawPlayerLayer(assets.botArmLeft[row],  x0, bodyY + armLift + holdShift - armSwingY, size, Color.WHITE, flipX);
            drawPlayerLayer(assets.botArmRight[row], x0, bodyY + armLift + holdShift + armSwingY, size, Color.WHITE, flipX);
        }

        // 3. Independent Tank Treads (planted flat when idle; alternating stride when moving)
        if (sideView) {
            float dirSign = flipX ? -1f : 1f;
            float strideVel = (float) Math.cos(animTick) * dirSign * moveBlend;
            float leftLift  = Math.max(0f, -strideVel) * 2.0f * scale;
            float rightLift = Math.max(0f,  strideVel) * 2.0f * scale;
            drawPlayerLayer(assets.botTreadLeft[row],  x0 - swing * 0.60f, baseY + bootJump - leftLift,  size, Color.WHITE, flipX);
            drawPlayerLayer(assets.botTreadRight[row], x0 + swing * 0.60f, baseY + bootJump - rightLift, size, Color.WHITE, flipX);
        } else {
            drawPlayerLayer(assets.botTreadLeft[row],  x0, baseY + bootJump + swing * 0.55f, size, Color.WHITE, flipX);
            drawPlayerLayer(assets.botTreadRight[row], x0, baseY + bootJump - swing * 0.55f, size, Color.WHITE, flipX);
        }

        // 4. Far mechanical arm (behind chassis when facing sideways)
        if (sideView) {
            float farX = holdingItem ? ((flipX ? -5f : 5f) * scale) : armSwingX;
            drawPlayerLayer(assets.botArmLeft[row], x0 + farX, bodyY + armLift, size, Color.WHITE, flipX);
        }

        // 5. Bobbing Chassis, Visor/Vent Details, LED Eyes (with idle blink), & Beacon
        boolean overcharged = bot.isOvercharged();
        Color chassisCol = overcharged
                ? new Color(1.0f, 0.86f, 0.24f, 1f)
                : (bot.getLevel() >= 7 ? new Color(0.95f, 0.75f, 0.18f, 1f)
                : (bot.getLevel() >= 3 ? new Color(0.18f, 0.85f, 0.65f, 1f) : new Color(0.24f, 0.68f, 0.96f, 1f)));
        Color ledCol = overcharged ? Color.YELLOW : ((bot.getLevel() >= 5) ? Color.CYAN : Color.GREEN);

        // Electric gold strobe while Supercharged; normal standby/working beacon otherwise
        Color beaconCol;
        if (overcharged) {
            beaconCol = ((int) (menuAnimTick * 2.2f) % 2 == 0) ? Color.GOLD : Color.WHITE;
        } else if (moveBlend < 0.25f && jumpHeight <= 0.1f) {
            float standbyPulse = 0.55f + 0.45f * (float) Math.sin(idlePhase);
            beaconCol = new Color(1.0f, 0.72f * standbyPulse + 0.18f, 0.16f, 1f);
        } else {
            beaconCol = ((int) (animTick * 1.8f) % 2 == 0) ? Color.RED : Color.YELLOW;
        }

        boolean idleEyeBlink = (moveBlend < 0.25f && jumpHeight <= 0.1f && ((menuAnimTick + 7.2f) % 34.0f) > 32.8f);

        drawPlayerLayer(assets.botChassis[row], x0, bodyY, size, chassisCol,  flipX);
        drawPlayerLayer(assets.botDetail[row],  x0, bodyY, size, Color.WHITE, flipX);
        if (!idleEyeBlink) {
            drawPlayerLayer(assets.botEyes[row], x0, bodyY, size, ledCol, flipX);
        }
        drawPlayerLayer(assets.botBeacon[row],  x0, bodyY, size, beaconCol,   flipX);

        // 6. Front / Near Mechanical Pincer Arms (drawn over held item in drawCleanerBotHeldArms when carrying)
        if (!holdingItem) {
            if (row == 0) {
                drawPlayerLayer(assets.botArmLeft[row],  x0, bodyY + armLift - armSwingY, size, Color.WHITE, flipX);
                drawPlayerLayer(assets.botArmRight[row], x0, bodyY + armLift + armSwingY, size, Color.WHITE, flipX);
            } else if (sideView) {
                drawPlayerLayer(assets.botArmRight[row], x0 - armSwingX, bodyY + armLift, size, Color.WHITE, flipX);
            }
        }
    }

    private int getBotFacingRow(CleanerBot bot, boolean faceLiveDir) {
        if (!faceLiveDir || bot == null) return 0;
        double dx = bot.getFacingDx();
        double dy = bot.getFacingDy();
        if (Math.abs(dx) >= Math.abs(dy) && Math.abs(dx) > 0.12) return 1;
        if (dy < -0.12) return 2;
        return 0;
    }

    private void drawCleanerBotHeldArms(float bx, float by, float scale, float animTick, float jumpHeight, boolean faceLiveDir) {
        CleanerBot bot = controller.getCleanerBot();
        int row = getBotFacingRow(bot, faceLiveDir);
        if (row == 2) return;
        boolean flipX = (row == 1) && (bot.getFacingDx() < 0);

        float moveBlend = faceLiveDir ? botMoveBlend : (animTick > 0.01f ? 1f : 0f);
        float idleBlend = 1f - moveBlend;
        float idlePhase = menuAnimTick * 0.42f;
        float idleBob   = (float) Math.sin(idlePhase) * 1.5f * scale;
        float walkBob   = (float) Math.abs(Math.sin(animTick)) * 1.8f * scale;
        float bob       = (idleBob * idleBlend + walkBob * moveBlend) - jumpHeight;
        float idleArmY  = (float) Math.sin(idlePhase - 0.85f) * 1.4f * scale * idleBlend;

        float size    = 64f * scale;
        float x0      = bx - size / 2f;
        float bodyY   = (by - 41f * scale) + bob;
        float armLift = ((jumpHeight > 6f) ? (-7f * scale) : 0f) + idleArmY;

        if (row == 0) {
            drawPlayerLayer(assets.botArmLeft[row],  x0 + 2f * scale, bodyY + armLift + 4f * scale, size, Color.WHITE, flipX);
            drawPlayerLayer(assets.botArmRight[row], x0 - 2f * scale, bodyY + armLift + 4f * scale, size, Color.WHITE, flipX);
        } else {
            float nearX = (flipX ? -8f : 8f) * scale;
            drawPlayerLayer(assets.botArmRight[row], x0 + nearX, bodyY + armLift, size, Color.WHITE, flipX);
        }
    }

    private void drawPlayerAvatar(float px, float py, float scale, float cycleTick, Direction renderFacing, float jumpHeight) {
        drawPlayerAvatar(controller.getPlayer(), px, py, scale, cycleTick, renderFacing, jumpHeight);
    }

    private void drawPlayerAvatar(Player p, float px, float py, float scale, float cycleTick, Direction renderFacing, float jumpHeight) {
        drawPlayerAvatar(p, px, py, scale, cycleTick, renderFacing, jumpHeight, false, 1f);
    }

    private void drawPlayerAvatar(Player p, float px, float py, float scale, float cycleTick, Direction renderFacing, float jumpHeight, boolean holdingItem) {
        drawPlayerAvatar(p, px, py, scale, cycleTick, renderFacing, jumpHeight, holdingItem, 1f);
    }

    private void drawPlayerAvatar(Player p, float px, float py, float scale, float cycleTick, Direction renderFacing, float jumpHeight, boolean holdingItem, float shadowAlphaMul) {
        OperatorCosmetics cos = p.getCosmetics();
        int bodyIdx   = cos.isFemale() ? 1 : 0;
        int hairStyle = cos.getHairStyleIndex();
        int hatStyle  = cos.getHatStyleIndex();
        int suitStyle = cos.getSuitStyleIndex();
        int featIdx   = cos.getFaceFeatureIndex();
        int visorIdx  = cos.getVisorIndex();

        int row = switch (renderFacing) {
            case DOWN -> 0;
            case LEFT, RIGHT -> 1;
            case UP -> 2;
        };
        boolean flipX = (renderFacing == Direction.LEFT);
        boolean sideView = (row == 1);

        Color skinCol   = toGdxColor(cos.getSkinColor());
        Color skinShade = new Color(skinCol.r * 0.76f, skinCol.g * 0.74f, skinCol.b * 0.74f, 1f);
        Color suitCol   = toGdxColor(cos.getSuitColor());
        Color hairCol   = toGdxColor(cos.getHairColor());
        Color eyeCol    = toGdxColor(cos.getEyeColor());
        Color hatCol    = toGdxColor(cos.getHardhatColor());
        Color bootCol   = toGdxColor(cos.getBootColor());

        boolean activelyWalking = (cycleTick > 0.01f);
        float idleBreath = (float) (Math.sin(p.getIdleCycle() + menuAnimTick * 0.4f) * 1.4f * scale);
        float bob = activelyWalking
                ? (float) (Math.abs(Math.sin(cycleTick)) * 2.8f * scale) - jumpHeight
                : idleBreath - jumpHeight;
        float swing        = activelyWalking ? (float) (Math.sin(cycleTick) * 3.4f * scale) : 0f;
        float smoothUpWave = 0.5f + 0.5f * (float) Math.cos(cycleTick * 2.0f);
        float hairBob      = activelyWalking ? (smoothUpWave * 2.0f * scale) : 0f;
        float speedFactor;
        if (p == andrewNpc) {
            speedFactor = activelyWalking ? 0.85f : 0f;
        } else if (screenState == ScreenState.PLAYING || screenState == ScreenState.WORLD_MAP) {
            int pIdx = (p == controller.getPlayer2()) ? 1 : 0;
            speedFactor = playerMoveSpeedFactor[pIdx];
        } else {
            speedFactor = activelyWalking ? 1.0f : 0f;
        }
        float baseBackLean = Math.min(8.5f, speedFactor * 2.2f);
        float bobTiltAmp   = Math.min(4.0f, (0.4f + 0.6f * speedFactor) * 2.2f);
        float sideHairTilt = sideView
                ? -(baseBackLean + (activelyWalking ? smoothUpWave * bobTiltAmp : 0f))
                : 0f;

        // Unified 32x32 native frame drawn at exact 2x (64x64) so boots sit cleanly at py + 19*scale
        float size = 64f * scale;
        float x0 = px - size / 2f;
        float baseY = py - 41f * scale;
        float bodyY = baseY + bob;

        float handLift = (jumpHeight > 6f || jumpHeight < -1f) ? (-9f * scale) : 0f;
        float handSwingX = sideView ? (swing * 0.85f) : 0f;
        float handSwingY = sideView ? 0f : (swing * 0.45f);

        // 1. Dynamic Ground Shadow (locked to the floor, shrinks & softens with jump height)
        if (jumpHeight >= 0f && shadowAlphaMul > 0.01f) {
            float heightRatio = Math.min(1.35f, jumpHeight / (40f * scale));
            float shScale = Math.max(0.28f, 1f - heightRatio * 0.55f);
            float shAlpha = Math.max(0.22f, 1f - heightRatio * 0.45f) * shadowAlphaMul;
            float shW = size * shScale;
            float shH = size * shScale;
            float floorY = baseY + 2f * scale + size * 0.922f;
            float shX = px - shW * 0.5f;
            float shY = floorY - shH * 0.922f;
            drawSpriteTopDown(assets.playerShadow, shX, shY, shW, shH, new Color(1f, 1f, 1f, shAlpha), false);
        }

        // 2. Hands (absolutely behind everything when facing backward; shift upward when holding)
        if (row == 2) {
            if (holdingItem) {
                drawPlayerLayer(assets.playerHandLeft[row],  x0, bodyY + handLift - 10f * scale, size, skinCol, flipX);
                drawPlayerLayer(assets.playerHandRight[row], x0, bodyY + handLift - 10f * scale, size, skinCol, flipX);
            } else {
                drawPlayerLayer(assets.playerHandLeft[row],  x0, bodyY + handLift - handSwingY, size, skinCol, flipX);
                drawPlayerLayer(assets.playerHandRight[row], x0, bodyY + handLift + handSwingY, size, skinCol, flipX);
            }
        }

        // Native pixels to clip from the original 32x32 top edge (extra headroom above it is clipped automatically)
        float hairClipPx = (hatStyle >= 0 && hatStyle <= 3) ? 8f : 0f;

        boolean useAndrewHair = cos.isAndrewHairOverride() && assets.andrewHairFront != null;
        boolean usesWideHat = !useAndrewHair && (hairStyle >= 1 && hairStyle <= 6);
        com.badlogic.gdx.graphics.g2d.TextureRegion[] hairBackSheet = useAndrewHair
                ? assets.andrewHairBack
                : ((hairStyle >= 0 && hairStyle < assets.playerHairBack.length) ? assets.playerHairBack[hairStyle] : null);

        if (row != 2 && hairBackSheet != null) {
            float frontDownBob = activelyWalking ? ((1f - smoothUpWave) * 2.0f * scale) : 0f;
            float hairY = (row == 0) ? (bodyY + frontDownBob) : (bodyY - hairBob);
            drawPlayerLayer(hairBackSheet[row], x0, hairY, size, hairCol, flipX, 0f,
                    sideHairTilt, 9f, 8f);
            if (!useAndrewHair && hairStyle == 3 && row == 1 && assets.playerPonytailTie != null) {
                drawPlayerLayer(assets.playerPonytailTie[row], x0, bodyY, size, Color.WHITE, flipX);
            }
        }

        // 4. Boots / Feet (tinted base + untinted detail overlay, behind everything except curtains and back-facing hands)
        float bootJump = -jumpHeight;
        if (sideView) {
            float dirSign = flipX ? -1f : 1f;
            float bootShift = dirSign * (activelyWalking ? 8f : 10f) * scale;
            float leftX = x0 + bootShift - swing * 0.85f;
            float rightX = x0 - bootShift + swing * 0.85f;

            // D-loop walk stride: lift foot only while swinging forward, stay flat pushing backward
            float strideVel = activelyWalking ? (float) Math.cos(cycleTick) * dirSign : 0f;
            float leftLift  = Math.max(0f, -strideVel) * 2.6f * scale;
            float rightLift = Math.max(0f,  strideVel) * 2.6f * scale;

            drawPlayerLayer(assets.playerBootLeft[bodyIdx][row],        leftX,  baseY + bootJump - leftLift,  size, bootCol,     flipX);
            drawPlayerLayer(assets.playerBootLeftDetail[bodyIdx][row],  leftX,  baseY + bootJump - leftLift,  size, Color.WHITE, flipX);
            drawPlayerLayer(assets.playerBootRight[bodyIdx][row],       rightX, baseY + bootJump - rightLift, size, bootCol,     flipX);
            drawPlayerLayer(assets.playerBootRightDetail[bodyIdx][row], rightX, baseY + bootJump - rightLift, size, Color.WHITE, flipX);
        } else {
            float leftY = baseY + bootJump + swing * 0.70f;
            float rightY = baseY + bootJump - swing * 0.70f;
            drawPlayerLayer(assets.playerBootLeft[bodyIdx][row],        x0, leftY,  size, bootCol,     flipX);
            drawPlayerLayer(assets.playerBootLeftDetail[bodyIdx][row],  x0, leftY,  size, Color.WHITE, flipX);
            drawPlayerLayer(assets.playerBootRight[bodyIdx][row],       x0, rightY, size, bootCol,     flipX);
            drawPlayerLayer(assets.playerBootRightDetail[bodyIdx][row], x0, rightY, size, Color.WHITE, flipX);
        }

        // 4.5 Inner / Far Hand (behind body & suit when facing sideways; reaches forward when holding)
        if (sideView) {
            if (holdingItem) {
                float farFwdX = (flipX ? -6f : 6f) * scale;
                drawPlayerLayer(assets.playerHandLeft[row], x0 + farFwdX, bodyY + handLift - 2f * scale, size, skinCol, flipX);
            } else {
                drawPlayerLayer(assets.playerHandLeft[row], x0 + handSwingX, bodyY + handLift, size, skinCol, flipX);
            }
        }

        // 5. Base Body & Head (underneath suit/outfit)
        drawPlayerLayer(assets.playerBody[bodyIdx][row], x0, bodyY, size, skinCol, flipX);
        drawPlayerLayer(assets.playerHead[bodyIdx][row], x0, bodyY, size, skinCol, flipX);

        boolean usePonytailHatHair = !useAndrewHair && (hairStyle == 3 && hatStyle >= 0 && hatStyle <= 3);
        com.badlogic.gdx.graphics.g2d.TextureRegion[] hairDetailSheet = useAndrewHair
                ? assets.andrewHairDetail
                : ((usePonytailHatHair && assets.playerPonytailHatDetail != null)
                ? assets.playerPonytailHatDetail
                : ((hairStyle >= 0 && hairStyle < assets.playerHairDetail.length) ? assets.playerHairDetail[hairStyle] : null));
        com.badlogic.gdx.graphics.g2d.TextureRegion[] hairFrontSheet = useAndrewHair
                ? assets.andrewHairFront
                : ((usePonytailHatHair && assets.playerPonytailHatFront != null)
                ? assets.playerPonytailHatFront
                : ((hairStyle >= 0 && hairStyle < assets.playerHairFront.length) ? assets.playerHairFront[hairStyle] : null));

        if (row != 2 && hairDetailSheet != null) {
            drawPlayerLayer(hairDetailSheet[row], x0, bodyY, size, skinShade, flipX, hairClipPx);
        }

        if (row != 2 && featIdx == 6 && assets.playerFaceFeatures[6] != null) {
            drawPlayerLayer(assets.playerFaceFeatures[6][row], x0, bodyY, size, hairCol, flipX);
        }

        boolean hairUnderSuit = (row == 2 && hairStyle != 3 && hairStyle != 4);
        Color hairLayerTint = (hairStyle == 7) ? skinCol : hairCol;

        if (hairUnderSuit && hairFrontSheet != null) {
            drawPlayerLayer(hairFrontSheet[row], x0, bodyY, size, hairLayerTint, flipX, hairClipPx);
        }

        if (suitStyle >= 0 && suitStyle < assets.playerSuitBase[bodyIdx].length) {
            Color suitDetailTint = (suitStyle == 5) ? bootCol : Color.WHITE;
            drawPlayerLayer(assets.playerSuitBase[bodyIdx][suitStyle][row],   x0, bodyY, size, suitCol, flipX);
            drawPlayerLayer(assets.playerSuitDetail[bodyIdx][suitStyle][row], x0, bodyY, size, suitDetailTint, flipX);
        }

        if (!hairUnderSuit && hairFrontSheet != null) {
            drawPlayerLayer(hairFrontSheet[row], x0, bodyY, size, hairLayerTint, flipX, hairClipPx);
        }

        com.badlogic.gdx.graphics.g2d.TextureRegion[] hatSheet = null;
        if (hatStyle == 1 && usesWideHat && assets.playerHatCapWide != null) {
            hatSheet = assets.playerHatCapWide;
        } else if (hatStyle == 2 && usesWideHat && assets.playerHatBeanieWide != null) {
            hatSheet = assets.playerHatBeanieWide;
        } else if (hatStyle >= 0 && hatStyle < assets.playerHats.length) {
            hatSheet = assets.playerHats[hatStyle];
        }
        if (hatSheet != null) {
            Color hatTint = (hatStyle == OperatorCosmetics.CROWN_HAT_INDEX) ? Color.WHITE : hatCol;
            drawPlayerLayer(hatSheet[row], x0, bodyY, size, hatTint, flipX);
        }

        if (row == 2 && hairBackSheet != null) {
            drawPlayerLayer(hairBackSheet[row], x0, bodyY - hairBob, size, hairCol, flipX, 0f);
            if (!useAndrewHair && hairStyle == 3 && assets.playerPonytailTie != null) {
                drawPlayerLayer(assets.playerPonytailTie[row], x0, bodyY, size, Color.WHITE, flipX);
            }
        }

        // 9. Eyes & Facial Features (above hair & hats)
        if (row != 2) {
            float blinkOffset = (p == controller.getPlayer2()) ? 14.5f : (p == andrewNpc ? 22.0f : 0f);
            boolean blinking = ((menuAnimTick + blinkOffset) % 36.0f) > 34.4f;
            if (blinking) {
                drawPlayerLayer(assets.playerEyesBlink[bodyIdx][row], x0, bodyY, size, Color.WHITE, flipX);
            } else {
                drawPlayerLayer(assets.playerEyesOpen[bodyIdx][row], x0, bodyY, size, Color.WHITE, flipX);
                drawPlayerLayer(assets.playerEyesIris[row],          x0, bodyY, size, eyeCol, flipX);
                drawPlayerLayer(assets.playerEyesShine[row],         x0, bodyY, size, Color.WHITE, flipX);
            }

            if (featIdx > 0 && featIdx != 6 && featIdx < assets.playerFaceFeatures.length && assets.playerFaceFeatures[featIdx] != null) {
                Color featTint = switch (featIdx) {
                    case 2 -> skinShade;
                    case 3, 4 -> hairCol;
                    default -> Color.WHITE;
                };
                drawPlayerLayer(assets.playerFaceFeatures[featIdx][row], x0, bodyY, size, featTint, flipX);
            }
        }

        // 10. Eyewear (above eyes; keeps back straps visible on UP)
        if (visorIdx >= 0 && visorIdx < assets.playerEyewear.length && assets.playerEyewear[visorIdx] != null) {
            drawPlayerLayer(assets.playerEyewear[visorIdx][row], x0, bodyY, size, Color.WHITE, flipX);
        }

        // 11. Hands (above every part of the player when idle/walking; drawn over item when holding)
        if (!holdingItem) {
            if (row == 0) {
                drawPlayerLayer(assets.playerHandLeft[row],  x0, bodyY + handLift - handSwingY, size, skinCol, flipX);
                drawPlayerLayer(assets.playerHandRight[row], x0, bodyY + handLift + handSwingY, size, skinCol, flipX);
            } else if (sideView) {
                float maleHandShift = (bodyIdx == 0) ? ((flipX ? 4f : -4f) * scale) : 0f;
                drawPlayerLayer(assets.playerHandRight[row], x0 - handSwingX + maleHandShift, bodyY + handLift, size, skinCol, flipX);
            }
        }
    }

    private void drawPlayerHeldHands(Player p, float px, float py, float scale, float cycleTick, Direction renderFacing, float jumpHeight) {
        int row = switch (renderFacing) {
            case DOWN -> 0;
            case LEFT, RIGHT -> 1;
            case UP -> 2;
        };
        if (row == 2) return;
        boolean flipX = (renderFacing == Direction.LEFT);
        boolean sideView = (row == 1);

        Color skinCol = toGdxColor(p.getCosmetics().getSkinColor());
        boolean activelyWalking = (cycleTick > 0.01f);
        float idleBreath = (float) (Math.sin(p.getIdleCycle() + menuAnimTick * 0.4f) * 1.4f * scale);
        float bob = activelyWalking
                ? (float) (Math.abs(Math.sin(cycleTick)) * 2.8f * scale) - jumpHeight
                : idleBreath - jumpHeight;

        float size = 64f * scale;
        float x0 = px - size / 2f;
        float bodyY = (py - 41f * scale) + bob;
        float handLift = (jumpHeight > 6f || jumpHeight < -1f) ? (-9f * scale) : 0f;

        if (row == 0) {
            // Front (DOWN): shift both hands downward (and slightly inward) onto the held item
            drawPlayerLayer(assets.playerHandLeft[row],  x0 + 2f * scale, bodyY + handLift + 10f * scale, size, skinCol, flipX);
            drawPlayerLayer(assets.playerHandRight[row], x0 - 2f * scale, bodyY + handLift + 10f * scale, size, skinCol, flipX);
        } else if (sideView) {
            // Sideways (LEFT / RIGHT): shift near hand forward onto the held item
            float fwdX = (flipX ? -12f : 12f) * scale;
            drawPlayerLayer(assets.playerHandRight[row], x0 + fwdX, bodyY + handLift - 2f * scale, size, skinCol, flipX);
        }
    }

    private void drawPlayerLayer(com.badlogic.gdx.graphics.g2d.TextureRegion reg,
                                 float topDownX, float topDownY, float size, Color tint, boolean flipX) {
        drawPlayerLayer(reg, topDownX, topDownY, size, tint, flipX, 0f);
    }

    private void drawPlayerLayer(com.badlogic.gdx.graphics.g2d.TextureRegion reg,
                                 float topDownX, float topDownY, float size, Color tint, boolean flipX, float clipBaseTopPx) {
        drawPlayerLayer(reg, topDownX, topDownY, size, tint, flipX, clipBaseTopPx, 0f, 16f, 8f);
    }

    private void drawPlayerLayer(com.badlogic.gdx.graphics.g2d.TextureRegion reg,
                                 float topDownX, float topDownY, float size, Color tint, boolean flipX, float clipBaseTopPx,
                                 float rotDeg, float pivotNativeX, float pivotNativeY) {
        if (reg == null) return;
        int regW = Math.max(1, reg.getRegionWidth());
        int regH = Math.max(1, reg.getRegionHeight());
        float pxScale = size / 32f;
        float drawW = regW * pxScale;
        float drawH = regH * pxScale;
        float extraTopPx = Math.max(0f, regH - 32f);

        // Anchor bottom-center to the original 32x32 character frame so extra height extends cleanly upward
        float drawX = topDownX + (size - drawW) * 0.5f;
        float gdxY = V_HEIGHT - topDownY - size;

        batch.setColor(tint);
        if (Math.abs(rotDeg) > 0.01f) {
            int clipSrcPx = (clipBaseTopPx > 0.0001f) ? Math.min(regH - 1, Math.round(extraTopPx + clipBaseTopPx)) : 0;
            int srcH = Math.max(1, regH - clipSrcPx);
            float clippedDrawH = srcH * pxScale;
            float offsetFromCenter = (pivotNativeX - 16f) * pxScale;
            float originX = drawW * 0.5f + (flipX ? -offsetFromCenter : offsetFromCenter);
            float originY = (32f - pivotNativeY) * pxScale;
            float mirroredRot = flipX ? -rotDeg : rotDeg;
            batch.draw(reg.getTexture(), drawX, gdxY, originX, originY, drawW, clippedDrawH,
                    1f, 1f, mirroredRot,
                    reg.getRegionX(), reg.getRegionY() + clipSrcPx, regW, srcH,
                    flipX, false);
        } else if (clipBaseTopPx <= 0.0001f) {
            if (flipX) {
                batch.draw(reg, drawX + drawW, gdxY, -drawW, drawH);
            } else {
                batch.draw(reg, drawX, gdxY, drawW, drawH);
            }
        } else {
            float clipFrac = Math.min(0.99f, (extraTopPx + clipBaseTopPx) / (float) regH);
            float clippedDrawH = drawH * (1f - clipFrac);
            float vTop = reg.getV() + (reg.getV2() - reg.getV()) * clipFrac;
            float vBot = reg.getV2();
            float uLeft = flipX ? reg.getU2() : reg.getU();
            float uRight = flipX ? reg.getU() : reg.getU2();
            batch.draw(reg.getTexture(), drawX, gdxY, drawW, clippedDrawH, uLeft, vBot, uRight, vTop);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawGbaDim(float alpha) {
        if (alpha <= 0.005f) return;
        float dt = Math.min(0.05f, Gdx.graphics.getDeltaTime());
        float smoothed;
        if (!dimDrawnThisFrame) {
            dimDrawnThisFrame = true;
            dimCurrentAlpha += (alpha - dimCurrentAlpha) * Math.min(1f, dt * 10.5f);
            if (Math.abs(alpha - dimCurrentAlpha) < 0.004f) dimCurrentAlpha = alpha;
            smoothed = dimCurrentAlpha;
        } else {
            subDimDrawnThisFrame = true;
            subDimCurrentAlpha += (alpha - subDimCurrentAlpha) * Math.min(1f, dt * 10.5f);
            if (Math.abs(alpha - subDimCurrentAlpha) < 0.004f) subDimCurrentAlpha = alpha;
            smoothed = subDimCurrentAlpha;
        }
        renderGbaDimLayers(smoothed);
    }

    private void renderGbaDimLayers(float a) {
        if (a <= 0.004f) return;
        boolean restoreTransform = uiTransformActive;
        if (restoreTransform) {
            batch.setTransformMatrix(uiIdentity);
        }

        // 1. Calm midnight-navy wash so background HUD stays crisp and readable
        batch.setColor(0.03f, 0.06f, 0.11f, a * 0.72f);
        batch.draw(assets.whitePixel, 0f, 0f, V_WIDTH, V_HEIGHT);

        // 2. Subtle 2x2 GBA checkerboard pixel texture
        float tilePx = 4f;
        batch.setColor(0.01f, 0.02f, 0.05f, a * 0.28f);
        batch.draw(assets.ditherCheckerTexture, 0f, 0f, V_WIDTH, V_HEIGHT,
                0f, 0f, V_WIDTH / tilePx, V_HEIGHT / tilePx);

        // 3. Silky GPU-filtered radial vignette (zero banding, spotlighting the modal center)
        batch.setColor(0.01f, 0.02f, 0.06f, Math.min(0.95f, a * 0.85f));
        batch.draw(assets.vignetteTexture, 0f, 0f, V_WIDTH, V_HEIGHT);
        batch.setColor(Color.WHITE);

        if (restoreTransform) {
            batch.setTransformMatrix(uiTransform);
        }
    }

    private void drawTiledTexture(Texture tex, float topDownX, float topDownY, float w, float h, float scrollU, float scrollV) {
        float gdxY = V_HEIGHT - topDownY - h;
        float tw = Math.max(1f, tex.getWidth());
        float th = Math.max(1f, tex.getHeight());
        batch.setColor(Color.WHITE);
        batch.draw(tex, topDownX, gdxY, w, h, scrollU, scrollV + (h / th), scrollU + (w / tw), scrollV);
    }

    private void drawSpriteTopDown(Texture tex, float topDownX, float topDownY, float w, float h, Color tint, boolean flipX) {
        float gdxY = V_HEIGHT - topDownY - h;
        batch.setColor(tint);
        batch.draw(tex, topDownX, gdxY, w, h, 0, 0, tex.getWidth(), tex.getHeight(), flipX, false);
        batch.setColor(Color.WHITE);
    }

    private void drawBotControlHud() {
        CleanerBot bot = controller.getCleanerBot();
        Color hudBg = new Color(0.05f, 0.11f, 0.14f, 0.92f);
        Color cyberBorder = new Color(0.12f, 0.86f, 0.78f, 0.96f);

        if (!botHudExpanded) {
            activeUiButtons.add(btnBotHudTab);
            boolean hov = isHovered(btnBotHudTab);
            drawArcadePanel(btnBotHudTab.x, btnBotHudTab.y, btnBotHudTab.width, btnBotHudTab.height,
                    hudBg, hov ? Color.YELLOW : cyberBorder);
            drawCleanerBot(btnBotHudTab.x + 23f, btnBotHudTab.y + 30f, 0.50f, menuAnimTick * 1.1f, 0f);
            Color led = ((int) (menuAnimTick * 0.5f) % 2 == 0) ? Color.GREEN : Color.CYAN;
            drawBox(btnBotHudTab.x + 36f, btnBotHudTab.y + 6f, 5f, 5f, led, Color.BLACK);
            drawCenteredText(assets.fontSmall, ">", btnBotHudTab.x + 23f, btnBotHudTab.y + 45f, Color.CYAN);
            return;
        }

        // Main Digital Chassis (smooth drawer pop-in when expanded)
        beginUiPopTransformAt(rectBotHudPanel.x + rectBotHudPanel.width / 2f,
                rectBotHudPanel.y + rectBotHudPanel.height / 2f, botHudAnimProgress);
        drawArcadePanel(rectBotHudPanel.x, rectBotHudPanel.y, rectBotHudPanel.width, rectBotHudPanel.height, hudBg, cyberBorder);

        // Subtle CRT Scanlines & Animated Telemetry Sweep
        batch.setColor(0.10f, 0.85f, 0.80f, 0.06f);
        for (float sy = rectBotHudPanel.y + 4f; sy < rectBotHudPanel.y + rectBotHudPanel.height - 4f; sy += 4f) {
            batch.draw(assets.whitePixel, rectBotHudPanel.x + 3f, V_HEIGHT - sy - 1f, rectBotHudPanel.width - 6f, 1f);
        }
        float sweepY = rectBotHudPanel.y + 6f + ((menuAnimTick * 6f) % (rectBotHudPanel.height - 14f));
        batch.setColor(0.15f, 0.95f, 0.88f, 0.12f);
        batch.draw(assets.whitePixel, rectBotHudPanel.x + 3f, V_HEIGHT - sweepY - 5f, rectBotHudPanel.width - 6f, 5f);
        batch.setColor(Color.WHITE);

        // Header: Live Mini Bot Portrait + Title + Collapse Toggle
        drawBox(14f, 108f, 26f, 26f, new Color(0.03f, 0.07f, 0.10f, 1f), cyberBorder);
        drawCleanerBot(27f, 125f, 0.42f, menuAnimTick * 1.1f, 0f);
        Color ledCol = ((int) (menuAnimTick * 0.5f) % 2 == 0) ? Color.GREEN : new Color(0.1f, 0.45f, 0.35f, 1f);
        drawBox(44f, 112f, 5f, 5f, ledCol, Color.BLACK);
        assets.fontSmall.setColor(Color.CYAN);
        assets.fontSmall.draw(batch, "BOT-OS", 52f, V_HEIGHT - 109f);
        assets.fontSmall.setColor(Color.GOLD);
        assets.fontSmall.draw(batch, "LV." + bot.getLevel(), 52f, V_HEIGHT - 122f);
        drawArcadeButton(btnBotHudToggle, "-", new Color(0.14f, 0.28f, 0.34f, 1f));

        // Priority Mode Selector
        activeUiButtons.add(btnBotPriority);
        boolean priHov = isHovered(btnBotPriority);
        drawBox(btnBotPriority.x, btnBotPriority.y, btnBotPriority.width, btnBotPriority.height,
                priHov ? new Color(0.10f, 0.28f, 0.36f, 1f) : new Color(0.07f, 0.18f, 0.24f, 1f),
                priHov ? Color.YELLOW : cyberBorder);
        drawCenteredText(assets.fontSmall, "PRI: " + bot.getPriority().getLabel(),
                btnBotPriority.x + btnBotPriority.width / 2f, btnBotPriority.y + btnBotPriority.height / 2f, Color.YELLOW);

        // 3 Toggleable Module Rows Using Live Game Sprites
        drawBotModuleRow(btnBotToggleBins, assets.getBaySprite(BinType.RECYCLABLE, 2, 4),
                "BINS", true, bot.isSortBinsEnabled(), 1);
        drawBotModuleRow(btnBotToggleMach, assets.getStationSprite(StationType.WASHER),
                "PROC", bot.canUseMachines(), bot.isProcessMachinesEnabled(), 4);
        drawBotModuleRow(btnBotToggleFork, assets.forkliftTexture,
                "HAUL", bot.canUseForklift(), bot.isWakeForkliftEnabled(), 7);
        endUiPopTransform();
    }

    private void drawBotModuleRow(Rectangle row, Texture sprite, String label,
                                  boolean unlocked, boolean enabled, int reqLevel) {
        activeUiButtons.add(row);
        boolean hov = isHovered(row);
        Color rowBg = !unlocked
                ? new Color(0.08f, 0.09f, 0.11f, 0.90f)
                : (hov ? new Color(0.11f, 0.24f, 0.30f, 0.96f) : new Color(0.07f, 0.15f, 0.19f, 0.94f));
        Color rowBorder = !unlocked
                ? Color.DARK_GRAY
                : (enabled ? new Color(0.18f, 0.85f, 0.52f, 1f) : new Color(0.75f, 0.28f, 0.24f, 1f));

        drawBox(row.x, row.y, row.width, row.height, rowBg, hov ? Color.YELLOW : rowBorder);

        // Sprite Icon Frame
        drawBox(row.x + 4f, row.y + 4f, 24f, 20f, new Color(0.04f, 0.08f, 0.10f, 1f), Color.DARK_GRAY);
        batch.setColor(unlocked ? Color.WHITE : new Color(0.45f, 0.45f, 0.45f, 0.65f));
        batch.draw(sprite, row.x + 6f, V_HEIGHT - (row.y + 22f), 20f, 16f);
        batch.setColor(Color.WHITE);

        // Module Label
        drawCenteredText(assets.fontSmall, label, row.x + 54f, row.y + row.height / 2f,
                unlocked ? Color.WHITE : Color.GRAY);

        // Digital Switch Pill (ON / OFF / LV.X Locked)
        float pillX = row.x + row.width - 44f;
        float pillY = row.y + 5f;
        Color pillBg = !unlocked
                ? new Color(0.24f, 0.14f, 0.14f, 1f)
                : (enabled ? new Color(0.14f, 0.72f, 0.38f, 1f) : new Color(0.62f, 0.18f, 0.18f, 1f));
        String pillTxt = !unlocked ? ("LV." + reqLevel) : (enabled ? "ON" : "OFF");
        drawBox(pillX, pillY, 38f, 18f, pillBg, Color.BLACK);
        drawCenteredText(assets.fontSmall, pillTxt, pillX + 19f, pillY + 9f,
                unlocked ? Color.WHITE : Color.ORANGE);
    }

    private void drawMobileTouchControls() {
        drawArcadePanel(45, 335, 100, 100, new Color(1f, 1f, 1f, 0.18f), Color.CYAN);
        drawCenteredText(assets.fontSmall, "TOUCH PAD", 95, 385, Color.CYAN);

        drawArcadeButton(new Rectangle(640, 360, 105, 52), "DASH", new Color(0.2f, 0.6f, 0.86f, 0.85f));
        drawArcadeButton(new Rectangle(760, 360, 110, 52), "ACT / THROW", new Color(0.18f, 0.8f, 0.44f, 0.85f));
    }

    private boolean isDebriefOpen() {
        return screenState == ScreenState.PLAYING && (controller.isGameOver() || controller.isGameWon());
    }

    private float computeDebriefMaxScroll() {
        float viewH = controller.isGameWon() ? 176f : 162f;
        float contentH = controller.getMistakeLog().size() * 26f;
        return Math.max(0f, contentH - viewH);
    }

    private void scrollDebriefLog(float deltaPx) {
        debriefLogMaxScroll = computeDebriefMaxScroll();
        if (debriefLogMaxScroll <= 0.5f) {
            debriefLogScrollTarget = 0f;
            return;
        }
        debriefLogScrollTarget = Math.max(0f, Math.min(debriefLogMaxScroll, debriefLogScrollTarget + deltaPx));
    }

    private void updateDebriefScrollFromDrag(float mouseTopDownY) {
        debriefLogMaxScroll = computeDebriefMaxScroll();
        if (debriefLogMaxScroll <= 0.5f) {
            debriefLogScroll = 0f;
            debriefLogScrollTarget = 0f;
            return;
        }
        float travel = Math.max(1f, (debriefScrollTrackRect.height - 4f) - debriefScrollThumbRect.height);
        float relY = (mouseTopDownY - debriefLogDragGrabY) - (debriefScrollTrackRect.y + 2f);
        float frac = Math.max(0f, Math.min(1f, relY / travel));
        debriefLogScroll = frac * debriefLogMaxScroll;
        debriefLogScrollTarget = debriefLogScroll;
    }

    private void renderDebriefOverlay() {
        activeUiButtons.clear();
        drawGbaDim(0.82f);

        boolean won = controller.isGameWon();
        boolean endless = controller.isEndlessMode();
        FacilityLevel lvl = controller.getCurrentLevel();
        String stats = endless
                ? String.format(java.util.Locale.US, "Wave %d (Best: W%d)  |  Hauled: %d  |  Best Score: %,d  |  +$%,d",
                controller.getEndlessWave(), Math.max(controller.getEndlessWave(), controller.getBestEndlessWave()),
                controller.getTransportedTrash(), controller.getBestEndlessScore(),
                controller.getLastEarnedShiftCredits())
                : String.format(java.util.Locale.US, "%s   |   Transported: %d/%d   |   Score: %,d   |   Balance: $%,d",
                lvl.getTitle(), controller.getTransportedTrash(), lvl.getTrashQuota(),
                controller.getPlayer().getScore(), controller.getPlayer().getCredits());

        if (won) {
            drawSpriteTopDown(assets.victoryPanelTexture, 120f, 20f, 660f, 480f, Color.WHITE, false);
            float glowL = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 0.95f);
            float glowR = 0.55f + 0.45f * (float) Math.sin(menuAnimTick * 0.95f + 1.4f);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            drawSpriteTopDown(assets.mapPathBrushTexture, 188f - 34f, 44f - 34f, 68f, 68f,
                    new Color(1.0f, 0.78f, 0.18f, 0.48f * glowL), false);
            drawSpriteTopDown(assets.mapPathBrushTexture, 712f - 34f, 44f - 34f, 68f, 68f,
                    new Color(1.0f, 0.78f, 0.18f, 0.48f * glowR), false);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

            drawCenteredText(assets.fontMedium, "ALL 20 MRF FACILITIES CLEARED!", 450f, 77f, Color.GOLD);
            drawCenteredText(assets.fontLarge, "CAMPAIGN MASTERED!", 450f, 124f, new Color(0.28f, 0.96f, 0.52f, 1f));
            drawCenteredText(assets.fontSmall, stats, 450f, 166f, Color.CYAN);

            // Three Master Operator Reward Cards
            drawArcadePanel(164f, 192f, 182f, 196f, new Color(0.08f, 0.12f, 0.18f, 0.98f), Color.GOLD);
            if (assets.playerHats[OperatorCosmetics.CROWN_HAT_INDEX] != null) {
                com.badlogic.gdx.graphics.g2d.TextureRegion crownReg = assets.playerHats[OperatorCosmetics.CROWN_HAT_INDEX][0];
                batch.setColor(Color.WHITE);
                batch.draw(crownReg, 255f - 48f, V_HEIGHT - 294f, 96f, 120f);
            }
            drawCenteredText(assets.fontMedium, "MASTER CROWN", 255f, 326f, Color.GOLD);
            drawCenteredText(assets.fontSmall, "Unlocked in Customize!", 255f, 354f, Color.WHITE);

            drawArcadePanel(359f, 192f, 182f, 196f, new Color(0.08f, 0.12f, 0.18f, 0.98f), Color.ORANGE);
            drawSpriteTopDown(assets.incineratorTexture, 450f - 36f, 218f, 72f, 66f, Color.WHITE, false);
            drawCenteredText(assets.fontMedium, "ENDLESS MODE", 450f, 326f, Color.ORANGE);
            drawCenteredText(assets.fontSmall, "Infinite Overtime Shift!", 450f, 354f, Color.WHITE);

            drawArcadePanel(554f, 192f, 182f, 196f, new Color(0.08f, 0.12f, 0.18f, 0.98f), Color.GREEN);
            drawSpriteTopDown(assets.currencyIconTexture, 645f - 28f, 224f, 56f, 56f, Color.WHITE, false);
            drawCenteredText(assets.fontMedium, "+$25,000", 645f, 326f, new Color(0.28f, 0.96f, 0.52f, 1f));
            drawCenteredText(assets.fontSmall, "Master Clear Bonus!", 645f, 354f, Color.WHITE);

            drawArcadeButton(btnDebriefRetry, "ENDLESS MODE", new Color(0.86f, 0.54f, 0.10f, 1f));
            drawArcadeButton(btnDebriefShop,  "EQUIP CROWN",  new Color(0.14f, 0.82f, 0.50f, 1f));
            drawDebriefActionButton(btnDebriefMenu, "MAP", assets.iconExitTexture, new Color(0.24f, 0.36f, 0.50f, 1f));
            return;
        } else {
            // Replaceable heavy industrial Game Over chassis (src/assets/ui/gameover_panel.png)
            drawSpriteTopDown(assets.gameoverPanelTexture, 120f, 20f, 660f, 480f, Color.WHITE, false);

            // Animated alternating crimson siren glow on the twin top emergency beacons
            float strobeL = 0.45f + 0.55f * (float) Math.max(0.0, Math.sin(menuAnimTick * 1.15f));
            float strobeR = 0.45f + 0.55f * (float) Math.max(0.0, Math.sin(menuAnimTick * 1.15f + Math.PI));
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            drawSpriteTopDown(assets.mapPathBrushTexture, 188f - 34f, 44f - 34f, 68f, 68f,
                    new Color(1.0f, 0.22f, 0.12f, 0.48f * strobeL), false);
            drawSpriteTopDown(assets.mapPathBrushTexture, 712f - 34f, 44f - 34f, 68f, 68f,
                    new Color(1.0f, 0.22f, 0.12f, 0.48f * strobeR), false);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

            if (endless) {
                String hdr = controller.isNewEndlessRecord() ? "NEW ENDLESS RECORD!" : "ENDLESS OVERTIME COMPLETE";
                drawCenteredText(assets.fontMedium, hdr, 450f, 77f, controller.isNewEndlessRecord() ? Color.GOLD : Color.CYAN);
                drawCenteredText(assets.fontLarge, "SCORE: " + formatMoney(controller.getPlayer().getScore()), 450f, 126f, Color.GOLD);
            } else {
                drawCenteredText(assets.fontMedium, "FACILITY SHUTDOWN", 450f, 77f, new Color(0.92f, 0.96f, 1.0f, 1f));
                drawSpriteTopDown(assets.gameoverBannerTexture, 450f - 230f, 96f, 460f, 58f, Color.WHITE, false);
            }

            // Cyan shift stats bar & violation terminal header
            drawCenteredText(assets.fontSmall, stats, 450f, 169f, Color.CYAN);
            drawCenteredText(assets.fontMedium, "INCIDENT & VIOLATION LOG", 450f, 198f, Color.GOLD);
            drawDebriefViolationLog(156f, 210f, 588f, 190f);
        }

        drawArcadeButton(btnDebriefRetry, "RESTART",      new Color(0.14f, 0.82f, 0.50f, 1f));
        drawArcadeButton(btnDebriefShop,  "SHOP", new Color(0.24f, 0.36f, 0.50f, 1f));
        drawDebriefActionButton(btnDebriefMenu, "EXIT", assets.iconExitTexture, new Color(0.68f, 0.22f, 0.24f, 1f));
    }

    private void drawDebriefViolationLog(float boxX, float boxY, float boxW, float boxH) {
        List<String> mistakes = controller.getMistakeLog();
        float pad = 4f;
        float hdrH = 20f;
        float hdrX = boxX + pad;
        float hdrY = boxY + 2f;
        float hdrW = boxW - pad * 2f;

        float sbW = 14f;
        float viewX = hdrX;
        float viewY = hdrY + hdrH + 2f;
        float viewW = hdrW - sbW - 4f;
        float viewH = Math.max(26f, (boxY + boxH) - viewY - 4f);
        float rowH = 26f;

        float contentH = mistakes.size() * rowH;
        debriefLogMaxScroll = Math.max(0f, contentH - viewH);
        debriefLogScroll = Math.max(0f, Math.min(debriefLogMaxScroll, debriefLogScroll));
        debriefLogScrollTarget = Math.max(0f, Math.min(debriefLogMaxScroll, debriefLogScrollTarget));

        // Terminal column header strip
        drawBox(hdrX, hdrY, hdrW, hdrH, new Color(0.08f, 0.13f, 0.20f, 1f), new Color(0.20f, 0.30f, 0.42f, 1f));
        assets.fontSmall.getData().setScale(0.82f);
        assets.fontSmall.setColor(0.62f, 0.74f, 0.86f, 1f);
        float hdrTextY = V_HEIGHT - (hdrY + 4f);
        assets.fontSmall.draw(batch, "#", hdrX + 14f, hdrTextY);
        assets.fontSmall.draw(batch, "TYPE", hdrX + 52f, hdrTextY);
        assets.fontSmall.draw(batch, "INCIDENT DETAILS", hdrX + 104f, hdrTextY);

        String countHint = mistakes.size() + (mistakes.size() == 1 ? " ENTRY" : " ENTRIES")
                + (debriefLogMaxScroll > 0.5f ? "  [WHEEL / R3]" : "");
        glyphLayout.setText(assets.fontSmall, countHint);
        assets.fontSmall.setColor(debriefLogMaxScroll > 0.5f ? Color.GOLD : new Color(0.55f, 0.65f, 0.76f, 1f));
        assets.fontSmall.draw(batch, countHint, hdrX + hdrW - glyphLayout.width - 8f, hdrTextY);
        assets.fontSmall.getData().setScale(1.0f);

        // Scrollbar track & draggable thumb on right edge
        debriefScrollTrackRect.set(viewX + viewW + 4f, viewY, sbW, viewH);
        batch.setColor(Color.WHITE);
        assets.uiBarFramePatch.draw(batch, debriefScrollTrackRect.x,
                V_HEIGHT - debriefScrollTrackRect.y - debriefScrollTrackRect.height,
                debriefScrollTrackRect.width, debriefScrollTrackRect.height);

        if (debriefLogMaxScroll > 0.5f) {
            float innerTrackH = debriefScrollTrackRect.height - 4f;
            float thumbH = Math.max(26f, innerTrackH * (viewH / contentH));
            float scrollFrac = debriefLogScroll / debriefLogMaxScroll;
            float thumbY = debriefScrollTrackRect.y + 2f + scrollFrac * (innerTrackH - thumbH);
            debriefScrollThumbRect.set(debriefScrollTrackRect.x + 2f, thumbY, debriefScrollTrackRect.width - 4f, thumbH);
            boolean thumbActive = debriefLogDragging || isHovered(debriefScrollThumbRect);
            Color thumbCol = thumbActive ? Color.GOLD : new Color(0.32f, 0.50f, 0.70f, 1f);
            batch.setColor(thumbCol);
            assets.uiBarFillPatch.draw(batch, debriefScrollThumbRect.x,
                    V_HEIGHT - debriefScrollThumbRect.y - debriefScrollThumbRect.height,
                    debriefScrollThumbRect.width, debriefScrollThumbRect.height);
            batch.setColor(Color.WHITE);
        } else {
            debriefScrollThumbRect.set(0f, 0f, 0f, 0f);
        }

        if (mistakes.isEmpty()) {
            drawCenteredText(assets.fontSmall, "Zero compliance violations logged during this shift!",
                    viewX + viewW * 0.5f, viewY + viewH * 0.5f, new Color(0.28f, 0.96f, 0.48f, 1f));
            return;
        }

        // Scissor-clipped scrollable incident list
        batch.flush();
        debriefScissorArea.set(viewX, V_HEIGHT - (viewY + viewH), viewW, viewH);
        com.badlogic.gdx.scenes.scene2d.utils.ScissorStack.calculateScissors(
                camera, viewport.getScreenX(), viewport.getScreenY(),
                viewport.getScreenWidth(), viewport.getScreenHeight(),
                batch.getTransformMatrix(), debriefScissorArea, debriefScissorOut);

        if (com.badlogic.gdx.scenes.scene2d.utils.ScissorStack.pushScissors(debriefScissorOut)) {
            int firstIdx = Math.max(0, (int) (debriefLogScroll / rowH) - 1);
            int lastIdx = Math.min(mistakes.size() - 1, (int) ((debriefLogScroll + viewH) / rowH) + 1);
            float textStartX = viewX + 104f;
            float maxTextW = viewW - 112f;

            for (int i = firstIdx; i <= lastIdx; i++) {
                float rowY = viewY + i * rowH - debriefLogScroll;
                Color rowBg = (i % 2 == 0)
                        ? new Color(0.07f, 0.10f, 0.16f, 0.94f)
                        : new Color(0.09f, 0.13f, 0.20f, 0.94f);
                drawBox(viewX, rowY, viewW, rowH - 1f, rowBg, Color.CLEAR);
                drawBox(viewX, rowY + rowH - 1f, viewW, 1f, new Color(0.16f, 0.22f, 0.30f, 0.65f), Color.CLEAR);

                // Row number (#01, #02, ...)
                String numTag = String.format(java.util.Locale.US, "#%02d", i + 1);
                assets.fontSmall.getData().setScale(0.84f);
                drawCenteredText(assets.fontSmall, numTag, viewX + 20f, rowY + rowH * 0.5f,
                        new Color(0.56f, 0.66f, 0.78f, 1f));

                // Category badge parsed from violation entry
                String raw = mistakes.get(i);
                String lower = raw.toLowerCase(java.util.Locale.ROOT);
                String badgeLbl;
                Color badgeBg;
                Color badgeBorder;
                if (lower.contains("belt") || lower.contains("incinerator") || lower.startsWith("missed")) {
                    badgeLbl = "BELT";
                    badgeBg = new Color(0.56f, 0.16f, 0.18f, 1f);
                    badgeBorder = new Color(0.95f, 0.38f, 0.32f, 1f);
                } else if (lower.contains("machine") || lower.contains("broke") || lower.contains("washer")
                        || lower.contains("dismantler") || lower.contains("neutralizer")) {
                    badgeLbl = "MACH";
                    badgeBg = new Color(0.54f, 0.24f, 0.10f, 1f);
                    badgeBorder = new Color(1.0f, 0.58f, 0.20f, 1f);
                } else if (lower.contains("time") || lower.contains("shift")) {
                    badgeLbl = "TIME";
                    badgeBg = new Color(0.42f, 0.18f, 0.50f, 1f);
                    badgeBorder = new Color(0.82f, 0.48f, 0.96f, 1f);
                } else if (lower.contains("bin") || lower.contains("sort") || lower.contains("wrong")) {
                    badgeLbl = "SORT";
                    badgeBg = new Color(0.50f, 0.36f, 0.08f, 1f);
                    badgeBorder = new Color(1.0f, 0.80f, 0.24f, 1f);
                } else {
                    badgeLbl = "LOG";
                    badgeBg = new Color(0.20f, 0.32f, 0.46f, 1f);
                    badgeBorder = Color.CYAN;
                }
                drawBox(viewX + 42f, rowY + 5f, 52f, 16f, badgeBg, badgeBorder);
                assets.fontSmall.getData().setScale(0.78f);
                drawCenteredText(assets.fontSmall, badgeLbl, viewX + 68f, rowY + 13f, Color.WHITE);

                // Width-fitted violation text (never overflows into the scrollbar)
                assets.fontSmall.getData().setScale(0.92f);
                String fitted = fitTextToWidth(assets.fontSmall, raw, maxTextW);
                glyphLayout.setText(assets.fontSmall, fitted);
                float msgY = V_HEIGHT - (rowY + rowH * 0.5f) + (glyphLayout.height * 0.5f);
                assets.fontSmall.setColor(0.94f, 0.96f, 0.99f, 1f);
                assets.fontSmall.draw(batch, fitted, textStartX, msgY);
                assets.fontSmall.getData().setScale(1.0f);
            }

            batch.flush();
            com.badlogic.gdx.scenes.scene2d.utils.ScissorStack.popScissors();
        }
    }

    private String fitTextToWidth(BitmapFont font, String text, float maxW) {
        if (text == null) return "";
        glyphLayout.setText(font, text);
        if (glyphLayout.width <= maxW) return text;
        int end = text.length();
        while (end > 4) {
            end--;
            String sub = text.substring(0, end) + "...";
            glyphLayout.setText(font, sub);
            if (glyphLayout.width <= maxW) return sub;
        }
        return text.substring(0, Math.min(4, text.length()));
    }

    private void drawDebriefActionButton(Rectangle rect, String label, Texture icon, Color bg) {
        activeUiButtons.add(rect);
        boolean hovered = isHovered(rect);
        Color fill = hovered
                ? new Color(Math.min(1f, bg.r + 0.14f), Math.min(1f, bg.g + 0.14f), Math.min(1f, bg.b + 0.14f), bg.a)
                : bg;
        drawSpriteButton(rect.x, rect.y, rect.width, rect.height, fill, hovered ? getShinyGoldBorder() : Color.WHITE, hovered);
        if (icon != null) {
            float iconSize = 24f;
            float ix = rect.x + 12f;
            float iy = rect.y + (rect.height - iconSize) / 2f;
            if (icon == assets.iconOptionsTexture) {
                float gdxY = V_HEIGHT - iy - iconSize;
                batch.setColor(Color.WHITE);
                batch.draw(icon, ix, gdxY, iconSize * 0.5f, iconSize * 0.5f, iconSize, iconSize,
                        1f, 1f, optionsGearAngle, 0, 0, icon.getWidth(), icon.getHeight(), false, false);
            } else if (icon == assets.iconExitTexture) {
                drawSpriteTopDown(icon, ix + exitIconOffsetX, iy, iconSize, iconSize, Color.WHITE, false);
            } else {
                drawSpriteTopDown(icon, ix, iy, iconSize, iconSize, Color.WHITE, false);
            }
        }
        drawCenteredText(assets.fontSmall, label, rect.x + 14f + rect.width / 2f, rect.y + rect.height / 2f, Color.WHITE);
    }

    private void drawArcadeButton(Rectangle rect, String label, Color bg) {
        activeUiButtons.add(rect);
        boolean hovered = isHovered(rect);
        Color fill = hovered ? new Color(Math.min(1f, bg.r + 0.14f), Math.min(1f, bg.g + 0.14f), Math.min(1f, bg.b + 0.14f), bg.a) : bg;
        Color border = hovered ? getShinyGoldBorder() : Color.WHITE;
        drawSpriteButton(rect.x, rect.y, rect.width, rect.height, fill, border, hovered);
        drawCenteredText(assets.fontSmall, label, rect.x + rect.width / 2f, rect.y + rect.height / 2f, Color.WHITE);
    }

    private Color getShinyGoldBorder() {
        float shimmer = 0.5f + 0.5f * (float) Math.sin(menuAnimTick * 0.9f);
        return new Color(1.0f, 0.82f + 0.13f * shimmer, 0.18f + 0.47f * shimmer, 1f);
    }

    private void drawSpriteButton(float topDownX, float topDownY, float w, float h, Color fill, Color border, boolean hovered) {
        float gdxY = V_HEIGHT - topDownY - h;
        // Soft pixel drop shadow
        batch.setColor(0f, 0f, 0f, 0.36f);
        assets.uiPanelPatch.draw(batch, topDownX + 2f, gdxY - 3f, w, h);
        // 9-patch tactile pixel button sprite
        batch.setColor(fill);
        (hovered ? assets.uiButtonHoverPatch : assets.uiButtonNormalPatch).draw(batch, topDownX, gdxY, w, h);
        if (hovered) {
            drawButtonGlint(topDownX, topDownY, w, h);
            batch.setColor(border);
            assets.uiPanelBorderPatch.draw(batch, topDownX - 1f, gdxY - 1f, w + 2f, h + 2f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawButtonGlint(float topDownX, float topDownY, float w, float h) {
        float minX = topDownX + 3f;
        float maxX = topDownX + w - 3f;
        if (maxX <= minX) return;
        float gdxBotY = V_HEIGHT - topDownY - h + 3f;
        float gdxTopY = V_HEIGHT - topDownY - 3f;

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        // Top metallic specular rim
        batch.setColor(1.0f, 0.95f, 0.62f, 0.42f);
        batch.draw(assets.whitePixel, minX, gdxTopY - 2f, maxX - minX, 2f);
        batch.setColor(1.0f, 0.82f, 0.22f, 0.22f);
        batch.draw(assets.whitePixel, minX, gdxTopY - 5f, maxX - minX, 3f);

        // Animated diagonal glint sweep (glints across, pauses, repeats)
        float cycle = (menuAnimTick * 0.085f) % 2.1f;
        if (cycle <= 1.0f) {
            float slant = h * 0.36f;
            float cx = (minX - 30f - slant) + cycle * ((maxX - minX) + 60f + slant * 2f);
            drawClippedGlintStrip(minX, maxX, gdxBotY, gdxTopY, cx, 16f, slant, 1.0f, 0.88f, 0.32f, 0.28f);
            drawClippedGlintStrip(minX, maxX, gdxBotY, gdxTopY, cx + 3f, 6f, slant, 1.0f, 0.98f, 0.78f, 0.50f);
        }

        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(Color.WHITE);
    }

    private void drawClippedGlintStrip(float minX, float maxX, float gdxBotY, float gdxTopY,
                                       float centerX, float halfW, float slant,
                                       float r, float g, float b, float a) {
        float blX = Math.max(minX, Math.min(maxX, centerX - halfW - slant * 0.5f));
        float brX = Math.max(minX, Math.min(maxX, centerX + halfW - slant * 0.5f));
        float tlX = Math.max(minX, Math.min(maxX, centerX - halfW + slant * 0.5f));
        float trX = Math.max(minX, Math.min(maxX, centerX + halfW + slant * 0.5f));
        if ((brX - blX) <= 0.5f && (trX - tlX) <= 0.5f) return;

        float col = Color.toFloatBits(r, g, b, a);
        lightConeVerts[0]  = blX; lightConeVerts[1]  = gdxBotY; lightConeVerts[2]  = col; lightConeVerts[3]  = 0f; lightConeVerts[4]  = 1f;
        lightConeVerts[5]  = tlX; lightConeVerts[6]  = gdxTopY; lightConeVerts[7]  = col; lightConeVerts[8]  = 0f; lightConeVerts[9]  = 0f;
        lightConeVerts[10] = trX; lightConeVerts[11] = gdxTopY; lightConeVerts[12] = col; lightConeVerts[13] = 1f; lightConeVerts[14] = 0f;
        lightConeVerts[15] = brX; lightConeVerts[16] = gdxBotY; lightConeVerts[17] = col; lightConeVerts[18] = 1f; lightConeVerts[19] = 1f;
        batch.draw(assets.whitePixel, lightConeVerts, 0, 20);
    }

    private void drawHudPanel(float topDownX, float topDownY, float w, float h, Color fill, Color border) {
        float gdxY = V_HEIGHT - topDownY - h;
        batch.setColor(0f, 0f, 0f, 0.38f);
        assets.uiPanelPatch.draw(batch, topDownX + 2f, gdxY - 3f, w, h);
        batch.setColor(fill);
        assets.uiHudPanelPatch.draw(batch, topDownX, gdxY, w, h);
        if (border.a > 0f) {
            batch.setColor(border);
            assets.uiPanelBorderPatch.draw(batch, topDownX - 1f, gdxY - 1f, w + 2f, h + 2f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawArcadePanel(float topDownX, float topDownY, float w, float h, Color fill, Color border) {
        float gdxY = V_HEIGHT - topDownY - h;
        batch.setColor(0f, 0f, 0f, 0.38f);
        assets.uiPanelPatch.draw(batch, topDownX + 3f, gdxY - 4f, w, h);
        batch.setColor(fill);
        assets.uiPanelPatch.draw(batch, topDownX, gdxY, w, h);
        if (border.a > 0f) {
            batch.setColor(border);
            assets.uiPanelBorderPatch.draw(batch, topDownX - 1f, gdxY - 1f, w + 2f, h + 2f);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawSpriteProgressBar(float topDownX, float topDownY, float w, float h, float ratio, Color fillCol) {
        float gdxY = V_HEIGHT - topDownY - h;
        float clamped = Math.max(0f, Math.min(1f, ratio));
        batch.setColor(Color.WHITE);
        assets.uiBarFramePatch.draw(batch, topDownX, gdxY, w, h);
        float innerW = (w - 4f) * clamped;
        float innerH = Math.max(2f, h - 4f);
        if (innerW >= 4f && innerH >= 4f) {
            batch.setColor(fillCol);
            assets.uiBarFillPatch.draw(batch, topDownX + 2f, gdxY + 2f, innerW, innerH);
        } else if (innerW > 0.5f) {
            batch.setColor(fillCol);
            batch.draw(assets.uiBarFillTexture, topDownX + 2f, gdxY + 2f, innerW, innerH);
        }
        batch.setColor(Color.WHITE);
    }

    private void drawSpriteVerticalBar(float topDownX, float topDownY, float w, float h, float ratio, Color fillCol) {
        float gdxY = V_HEIGHT - topDownY - h;
        float clamped = Math.max(0f, Math.min(1f, ratio));
        batch.setColor(Color.WHITE);
        assets.uiBarFramePatch.draw(batch, topDownX, gdxY, w, h);
        float innerW = Math.max(2f, w - 4f);
        float innerH = (h - 4f) * clamped;
        if (innerW >= 4f && innerH >= 4f) {
            batch.setColor(fillCol);
            assets.uiBarFillPatch.draw(batch, topDownX + 2f, gdxY + 2f, innerW, innerH);
        } else if (innerH > 0.5f) {
            batch.setColor(fillCol);
            batch.draw(assets.uiBarFillTexture, topDownX + 2f, gdxY + 2f, innerW, innerH);
        }

        // Draw top steel cap and outer 2px frame walls over the fluid so liquid stays behind the metal bar
        Texture frameTex = assets.uiBarFrameTexture;
        int tw = frameTex.getWidth();
        int th = frameTex.getHeight();
        int sx = Math.max(1, Math.min((tw - 1) / 2, Math.round(tw * 0.22f)));
        int sy = Math.max(1, Math.min((th - 1) / 2, Math.round(th * 0.25f)));
        float padL = Math.min(sx, w * 0.45f);
        float padR = padL;
        float padT = Math.min(sy, h * 0.45f);
        float midW = Math.max(0f, w - padL - padR);
        float topY = gdxY + h - padT;

        batch.setColor(Color.WHITE);
        batch.draw(frameTex, topDownX, topY, padL, padT, 0, 0, sx, sy, false, false);
        if (midW > 0f) {
            batch.draw(frameTex, topDownX + padL, topY, midW, padT, sx, 0, Math.max(1, tw - sx * 2), sy, false, false);
        }
        batch.draw(frameTex, topDownX + w - padR, topY, padR, padT, tw - sx, 0, sx, sy, false, false);

        int rimX = Math.min(2, tw);
        int rimY = Math.min(2, th);
        batch.draw(frameTex, topDownX, gdxY, rimX, h, 0, 0, rimX, th, false, false);
        batch.draw(frameTex, topDownX + w - rimX, gdxY, rimX, h, tw - rimX, 0, rimX, th, false, false);
        batch.draw(frameTex, topDownX, gdxY, w, rimY, 0, th - rimY, tw, rimY, false, false);
    }

    private void drawCenteredText(BitmapFont font, String text, float centerX, float centerTopDownY, Color color) {
        glyphLayout.setText(font, text);
        float drawX = centerX - (glyphLayout.width / 2f);
        float drawY = V_HEIGHT - centerTopDownY + (glyphLayout.height / 2f);

        // Crisp 1px Minecraft Bedrock drop shadow on bright text
        float lum = color.r * 0.299f + color.g * 0.587f + color.b * 0.114f;
        if (lum > 0.32f && color.a > 0.15f) {
            font.setColor(0.06f, 0.08f, 0.12f, color.a * 0.88f);
            font.draw(batch, text, drawX + 1.5f, drawY - 1.5f);
        }
        font.setColor(color);
        font.draw(batch, text, drawX, drawY);
    }

    private void drawBox(float topDownX, float topDownY, float w, float h, Color fill, Color border) {
        if (uiTransformActive && topDownX <= 0f && topDownY <= 0f && w >= V_WIDTH && h >= V_HEIGHT && border.a == 0f) {
            topDownX -= 120f;
            topDownY -= 120f;
            w += 240f;
            h += 240f;
        }
        float gdxY = V_HEIGHT - topDownY - h;
        if (border.a > 0f) {
            batch.setColor(border);
            batch.draw(assets.whitePixel, topDownX - 1, gdxY - 1, w + 2, h + 2);
        }
        batch.setColor(fill);
        batch.draw(assets.whitePixel, topDownX, gdxY, w, h);
        batch.setColor(Color.WHITE);
    }

    private Color toGdxColor(java.awt.Color c) {
        return new Color(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, 1f);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        if (activeBgmSound != null) {
            activeBgmSound.stop();
        }
        if (controls != null) {
            controls.setAudioVolumes(bgmVolume, sfxVolume);
            controls.save();
            controls.dispose();
        }
        if (pipeCutoutShader != null) {
            pipeCutoutShader.dispose();
        }
        if (timeStopShader != null) {
            timeStopShader.dispose();
        }
        batch.dispose();
        assets.dispose();
    }
}