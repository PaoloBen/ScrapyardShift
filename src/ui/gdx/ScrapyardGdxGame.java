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
    private static final String BUILD_VERSION = "Build v1.0.0";

    private enum ScreenState {
        EPILEPSY_WARNING, INTRO_SPLASH, MAIN_MENU, MODE_SELECT, EXIT_CONFIRM, WORLD_MAP, PAUSED, RESTART_CONFIRM, SHIFT_COMPLETE,
        SAVE_SLOTS, CUSTOMIZE, PLAYING, SHOP, OPTIONS, CONTROLS, MINIGAME
    }
    private ScreenState screenState = ScreenState.EPILEPSY_WARNING;
    private ScreenState previousState = ScreenState.MAIN_MENU;

    private OrthographicCamera camera;
    private Viewport viewport;
    private SpriteBatch batch;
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
    private boolean mouseAimEnabled = true;
    private boolean borderlessFullscreen = false;
    private boolean gameOverSoundPlayed = false;

    private boolean mobileHudEnabled = false;
    private int beltAnimOffset = 0;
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
    private int customizePlayerIdx = 0; // 0 = Player 1, 1 = Player 2
    private int customizePreviewDirIdx = 0; // 0:DOWN, 1:RIGHT, 2:UP, 3:LEFT
    private static final Direction[] PREVIEW_DIRS = { Direction.DOWN, Direction.RIGHT, Direction.UP, Direction.LEFT };
    private boolean customizeExitConfirmOpen = false;
    private boolean prevCustomizeExitConfirm = false;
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
    private static final int MAX_VICTORY_COINS = 85; // Keeps 80k+ payouts buttery smooth at 60 FPS
    private final List<ConfettiPiece> confetti = new ArrayList<>();
    private final List<VictoryCoin> victoryCoins = new ArrayList<>();
    private enum ParticleKind { SPARK, BURN, SPLASH, GREASE, DUST, DASH_WIND }
    private final List<FxParticle> fxParticles = new ArrayList<>();
    private float sparkEmitTimer = 0f;
    private float washerSplashTimer = 0f;
    private float emberEmitTimer = 0f;
    private float rollTrailTimer = 0f;
    private float itemBounceSfxCooldown = 0f;

    // Per-player dash angle & trail timers (supports both P1 & P2 in Co-Op)
    private final float[] prevPlayerX = { -1f, -1f };
    private final float[] prevPlayerY = { -1f, -1f };
    private final float[] playerDashAngle = { 0f, 0f };
    private final float[] playerDashAnimTime = { 0f, 0f };
    private final float[] dashTrailEmitTimer = { 0f, 0f };
    private final boolean[] prevPlayerDashing = { false, false };
    private final float[] prevWalkCos = { 1f, 1f };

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

    private boolean doorTransitionActive = false;
    private float doorProgress = 0f;
    private boolean doorClosing = true;
    private int doorHoldTimer = 0;
    private float doorPlateAnim = 0f;
    private float countdownTimer = 0f;

    private int countdownStage = 0;        // 3 -> 2 -> 1 -> 0 (GO!)
    private float countdownBeatAge = 0f;
    private float goBannerTimer = 0f;      // Plays over live gameplay right as GO! explodes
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
            "Tip: Hold Action to charge-throw scrap into machines!",
            "Tip: Quick-tap Action for a flat toss, or hold for an arc!",
            "Tip: Processed scrap is worth 4x Haul value when sorted!",
            "Tip: Wake up the sleeping forklift driver once a bin has 4+ items!",
            "Tip: Walk up to Bins to sort. Throwing into them won't work!",
            "Tip: Aimed at an empty machine? Watch for the green lock-on!",
            "Tip: Wrong items break machines. Interact to repair them!",
            "Tip: Don't let scrap reach the incinerator or you lose -5% HP!",
            "Tip: Conveyor speed ramps up 4x across every 5:00 shift!",
            "Tip: Upgrade CleanerBot in the Shop to automate your shift!",
            "Tip: CleanerBot Lv.4 runs machines; Lv.7 wakes the forklift!",
            "Tip: Shop upgrades activate right after your current shift!",
            "Tip: Controllers are supported!",
            "Tip: Customize your operator anytime from the Map or the ingame HUD!",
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
    private float exitIconPhase = 0f;
    private float exitIconOffsetX = 0f;
    private float optionsGearAngle = 0f;
    private float optionsGearVel = 0f;
    private float optionsGearSpinTimer = 0f;

    private enum ConfirmAction { NONE, LOAD_SLOT, SAVE_OVERWRITE, DELETE_SLOT }
    private ConfirmAction pendingConfirmAction = ConfirmAction.NONE;
    private int pendingConfirmSlot = -1;

    private WorkStation activeMinigameStation = null;
    private final List<Rectangle> washerValves = new ArrayList<>();
    private float sawMarkerPos = 0.5f;
    private float sawMarkerDir = 1.0f;
    private int sawHitsRemaining = 3;
    private final float[] plasmaHeat = { 0.85f, 0.90f, 0.80f };

    // Clean 3-Button Main Menu (centered at x=186 inside the 38..334 console)
    private final Rectangle btnMenuPlay    = new Rectangle(58, 200, 256, 54);
    private final Rectangle btnMenuOptions = new Rectangle(58, 274, 256, 54);
    private final Rectangle btnMenuQuit    = new Rectangle(58, 348, 256, 54);
    private final Rectangle btnMenuTip     = new Rectangle(355, 430, 510, 52);

    // Mode Select Modal (Singleplayer vs Co-Op)
    private final Rectangle btnModeSingle = new Rectangle(190, 185, 240, 145);
    private final Rectangle btnModeCoop   = new Rectangle(470, 185, 240, 145);
    private final Rectangle btnModeBack   = new Rectangle(330, 358, 240, 42);

    // Top-Right In-Game Pill Buttons (Balanced padding + extra runway for center HUD bar)
    private final Rectangle btnHudShop      = new Rectangle(532, 10, 54, 30);
    private final Rectangle btnHudSaves     = new Rectangle(592, 10, 60, 30);
    private final Rectangle btnHudCustomize = new Rectangle(658, 10, 90, 30);
    private final Rectangle btnHudOptions   = new Rectangle(754, 10, 72, 30);
    private final Rectangle btnHudPause     = new Rectangle(832, 10, 58, 30);

    // World Map HUD Buttons (Includes Shop, Customize, & Saves)
    private final Rectangle btnMapDeploy    = new Rectangle(430, 444, 170, 48);
    private final Rectangle btnMapShop      = new Rectangle(608, 444, 76, 48);
    private final Rectangle btnMapCustomize = new Rectangle(692, 444, 100, 48);
    private final Rectangle btnMapSaves     = new Rectangle(800, 444, 72, 48);
    private final Rectangle btnMapBack      = new Rectangle(24, 16, 120, 36);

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

    @Override
    public void create() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(V_WIDTH, V_HEIGHT, camera);
        camera.position.set(V_WIDTH / 2f, V_HEIGHT / 2f, 0);
        camera.update();

        batch = new SpriteBatch();
        glyphLayout = new GlyphLayout();
        assets = new GdxAssets();
        controls = new ControlConfig();
        initVisualKeyboard();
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
                if (screenState == ScreenState.PLAYING && isEffectiveMouseAim() && !isGameplayPausedByTransition()) {
                    controller.getPlayer().aimAt(mouseX, mouseY);
                }
                return true;
            }

            @Override
            public boolean touchDragged(int screenX, int screenY, int pointer) {
                Vector3 world = viewport.unproject(new Vector3(screenX, screenY, 0));
                mouseX = world.x;
                mouseY = V_HEIGHT - world.y;
                if (screenState == ScreenState.OPTIONS) {
                    updateVolumeSliders(mouseX, mouseY);
                } else if (screenState == ScreenState.PLAYING && isEffectiveMouseAim() && !isGameplayPausedByTransition()) {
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
            public boolean touchUp(int screenX, int screenY, int pointer, int button) {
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
        selectedMapNode = controller.getCurrentLevelIndex();
        mapAvatarX = mapNodeX[selectedMapNode];
        mapAvatarY = mapNodeY[selectedMapNode];
        mapCameraX = Math.max(0f, Math.min(MAP_WORLD_WIDTH - V_WIDTH, mapAvatarX - V_WIDTH / 2f));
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
        if (previousState == ScreenState.WORLD_MAP && screenState != ScreenState.WORLD_MAP
                && (screenState == ScreenState.SHOP || screenState == ScreenState.CUSTOMIZE)) {
            startCloudTransition(() -> {
                screenState = ScreenState.WORLD_MAP;
                syncBackgroundMusic();
            });
        } else {
            screenState = previousState;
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
        clearVictoryOverlayState();
        countdownTimer = 0f;
        countdownStage = 0;
        goBannerTimer = 0f;
        countdownShake = 0f;
        countdownFlashAlpha = 0f;
        countdownParticles.clear();
        uiNavActive = false;
        uiNavTarget = null;
        mapDeployPromptOpen = false;
        int newlyUnlocked = controller.consumeJustUnlockedLevel();
        if (newlyUnlocked > 0) {
            mapUnlockAnimFrom = newlyUnlocked - 1;
            mapUnlockAnimTo = newlyUnlocked;
            mapUnlockAnimProgress = 0f;
            selectedMapNode = mapUnlockAnimFrom;
            mapAvatarX = mapNodeX[selectedMapNode];
            mapAvatarY = mapNodeY[selectedMapNode];
            mapCameraX = Math.max(0f, Math.min(MAP_WORLD_WIDTH - V_WIDTH, mapAvatarX - V_WIDTH / 2f));
            mapIntroTourActive = false;
        } else if (forceIntroTour || !mapIntroPlayedThisSession) {
            mapIntroPlayedThisSession = true;
            mapIntroTourActive = true;
            mapIntroTourProgress = 0f;
            selectedMapNode = Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex());
            mapAvatarX = mapNodeX[selectedMapNode];
            mapAvatarY = mapNodeY[selectedMapNode];
            mapCameraX = 0f;
        } else {
            selectedMapNode = Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex());
            mapAvatarX = mapNodeX[selectedMapNode];
            mapAvatarY = mapNodeY[selectedMapNode];
            mapCameraX = Math.max(0f, Math.min(MAP_WORLD_WIDTH - V_WIDTH, mapAvatarX - V_WIDTH / 2f));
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
        boolean waitingForStageGo = doorTransitionActive || (screenState == ScreenState.PLAYING && countdownTimer > 0f);
        if (screenState == ScreenState.EPILEPSY_WARNING || screenState == ScreenState.INTRO_SPLASH || waitingForStageGo) {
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
                || screenState == ScreenState.EXIT_CONFIRM || screenState == ScreenState.WORLD_MAP
                || (screenState == ScreenState.SAVE_SLOTS && (previousState == ScreenState.MAIN_MENU || previousState == ScreenState.MODE_SELECT))
                || ((screenState == ScreenState.OPTIONS || screenState == ScreenState.CONTROLS) && previousState == ScreenState.MAIN_MENU)) {
            desired = assets.bgmMenu;
        } else if (screenState == ScreenState.CUSTOMIZE) {
            desired = assets.bgmCustomize;
        } else {
            int idx = Math.max(0, Math.min(19, controller.getCurrentLevelIndex()));
            desired = assets.bgmStages[idx];
            if (screenState == ScreenState.PLAYING) {
                desiredPitch = switch (controller.getTimerSpeedStage()) {
                    case 1 -> 1.00f;
                    case 2 -> 1.08f;
                    case 3 -> 1.16f;
                    default -> 1.25f;
                };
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
                activeBgmId = activeBgmSound.loop(bgmVolume);
                activeBgmSound.setPitch(activeBgmId, activeBgmPitch);
            }
        } else if (activeBgmSound != null && activeBgmId != -1) {
            activeBgmSound.setVolume(activeBgmId, bgmVolume);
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
            if (customizePlayerIdx == 0) {
                controller.setP1Customized(true);
                SaveManager.save(controller);
                savedCosmeticsSnapshotP1.copyFrom(controller.getPlayer().getCosmetics());
                if (controller.isCoopMode() && !controller.isP2Customized()) {
                    customizePlayerIdx = 1;
                    playSfx(assets.sfxSuccess, 1.15f);
                    return;
                }
            } else {
                controller.setP2Customized(true);
                SaveManager.save(controller);
            }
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

    private void releaseThrowOrPlace(int playerIdx) {
        chargingThrow[playerIdx] = false;
        Player p = (playerIdx == 0) ? controller.getPlayer() : controller.getPlayer2();
        if (p.getHeldItem() != null) {
            boolean nearBin = controller.getNearbyBay(p, 96) != null;
            if (nearBin || throwHoldTimer[playerIdx] < THROW_HOLD_DELAY) {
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
        throwHoldTimer[playerIdx] = 0f;
        throwCharge[playerIdx] = 0f;
    }

    private void playSfx(Sound sound, float pitchMultiplier) {
        playSfx(sound, pitchMultiplier, 1.0f);
    }

    private void playSfx(Sound sound, float pitchMultiplier, float volumeScale) {
        if (sound != null && sfxVolume > 0.01f) {
            long id = sound.play(sfxVolume * volumeScale);
            sound.setPitch(id, pitchMultiplier);
        }
    }

    private void startVictoryCelebration() {
        resetAllThrowCharges();
        victoryCelebrationActive = true;
        victoryTimer = 6.0f; // Safety cap; ends cleanly once all coins finish magnetizing
        victoryPostCollectTimer = 0.55f;
        coinHudPopTimer = 0f;
        coinBounceSfxCooldown = 0f;
        coinCollectSfxCooldown = 0f;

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
        prevWalkCos[0] = prevWalkCos[1] = 1f;
        countdownStage = 0;
        countdownBeatAge = 0f;
        goBannerTimer = 0f;
        countdownShake = 0f;
        countdownFlashAlpha = 0f;
        countdownParticles.clear();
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
        return victoryCelebrationActive || doorTransitionActive || cloudTransitionActive || countdownTimer > 0f;
    }

    private void updateVolumeSliders(float mx, float my) {
        if (sliderBgmBar.contains(mx, my)) {
            bgmVolume = Math.max(0f, Math.min(1f, (mx - sliderBgmBar.x) / sliderBgmBar.width));
            syncBackgroundMusic();
        } else if (sliderSfxBar.contains(mx, my)) {
            sfxVolume = Math.max(0f, Math.min(1f, (mx - sliderSfxBar.x) / sliderSfxBar.width));
            playSfx(assets.sfxClick, 1.0f);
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
        if (doorTransitionActive || cloudTransitionActive) return;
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
        for (Rectangle uiBtn : activeUiButtons) {
            if (uiBtn.contains(mx, my)) {
                playSfx(assets.sfxClick, 1.0f);
                break;
            }
        }

        if (screenState == ScreenState.MAIN_MENU) {
            if (btnMenuPlay.contains(mx, my)) {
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
                controller.setCoopMode(false);
                enterAfterSaveSelection(pendingNewSave);
            } else if (btnModeCoop.contains(mx, my)) {
                controller.setCoopMode(true);
                enterAfterSaveSelection(pendingNewSave);
            } else if (btnModeBack.contains(mx, my)) {
                screenState = ScreenState.SAVE_SLOTS;
            }
            return;
        }

        if (screenState == ScreenState.WORLD_MAP) {
            if (mapIntroTourActive) {
                mapIntroTourActive = false;
                selectedMapNode = Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex());
                mapAvatarX = mapNodeX[selectedMapNode];
                mapAvatarY = mapNodeY[selectedMapNode];
                mapCameraX = Math.max(0f, Math.min(MAP_WORLD_WIDTH - V_WIDTH, mapAvatarX - V_WIDTH / 2f));
                return;
            }
            if (mapUnlockAnimTo != -1) return;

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
                    screenState = ScreenState.MAIN_MENU;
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
            if (btnMapDeploy.contains(mx, my) && selectedMapNode <= controller.getMaxUnlockedLevel()) {
                mapDeployPromptOpen = true;
                return;
            }

            // Click on any unlocked node on the scrolling map to walk the Avatar there (or open prompt if already there!)
            float worldClickX = mx + mapCameraX;
            for (int i = 0; i < 20; i++) {
                if (Math.hypot(worldClickX - mapNodeX[i], my - mapNodeY[i]) <= 34) {
                    if (i <= controller.getMaxUnlockedLevel()) {
                        if (selectedMapNode == i) {
                            mapDeployPromptOpen = true;
                        } else {
                            selectedMapNode = i;
                        }
                        playSfx(assets.sfxGrab, 1.1f);
                    } else {
                        playSfx(assets.sfxError, 1.0f);
                    }
                    return;
                }
            }
            return;
        }

        if (screenState == ScreenState.RESTART_CONFIRM) {
            Rectangle btnYes = new Rectangle(255, 285, 185, 44);
            Rectangle btnNo  = new Rectangle(460, 285, 185, 44);
            if (btnYes.contains(mx, my)) {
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

        if (screenState == ScreenState.SHIFT_COMPLETE) {
            if (btnPostNext.contains(mx, my)) {
                controller.completeShiftPromotion();
                openWorldMap(false);
            } else if (btnPostShop.contains(mx, my)) {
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
                controller.completeShiftPromotion();
                openWorldMap(false);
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
                openWorldMap(false);
            }
            return;
        }

        if (screenState == ScreenState.SAVE_SLOTS) {
            if (pendingConfirmAction != ConfirmAction.NONE) {
                Rectangle btnConfirmYes = new Rectangle(265, 285, 175, 42);
                Rectangle btnConfirmNo  = new Rectangle(460, 285, 175, 42);
                if (btnConfirmYes.contains(mx, my)) {
                    int targetSlot = pendingConfirmSlot;
                    ConfirmAction act = pendingConfirmAction;
                    pendingConfirmAction = ConfirmAction.NONE;
                    pendingConfirmSlot = -1;

                    if (act == ConfirmAction.LOAD_SLOT) {
                        SaveManager.loadSlot(targetSlot, controller);
                        selectedMapNode = Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex());
                        playSfx(assets.sfxSuccess, 1.0f);
                        pendingNewSave = false;
                        screenState = ScreenState.MODE_SELECT;
                    } else if (act == ConfirmAction.SAVE_OVERWRITE) {
                        SaveManager.saveSlot(targetSlot, controller);
                        playSfx(assets.sfxSuccess, 1.15f);
                    } else if (act == ConfirmAction.DELETE_SLOT) {
                        SaveManager.deleteSlot(targetSlot);
                        playSfx(assets.sfxError, 0.95f);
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
                    Rectangle btnCreateNew = new Rectangle(545, rowY + 6, 245, 38);
                    if (btnCreateNew.contains(mx, my)) {
                        SaveManager.createNewSlot(targetSlot, controller);
                        selectedMapNode = 0;
                        playSfx(assets.sfxSuccess, 1.1f);
                        mapIntroPlayedThisSession = false;
                        pendingNewSave = true;
                        screenState = ScreenState.MODE_SELECT;
                        return;
                    }
                } else {
                    Rectangle btnLoadSlot = new Rectangle(515, rowY + 6, 86, 38);
                    Rectangle btnSaveSlot = new Rectangle(608, rowY + 6, 86, 38);
                    Rectangle btnDelSlot  = new Rectangle(701, rowY + 6, 89, 38);

                    if (btnLoadSlot.contains(mx, my)) {
                        pendingConfirmSlot = targetSlot;
                        pendingConfirmAction = ConfirmAction.LOAD_SLOT;
                        return;
                    } else if (btnSaveSlot.contains(mx, my)) {
                        pendingConfirmSlot = targetSlot;
                        pendingConfirmAction = ConfirmAction.SAVE_OVERWRITE;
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
            updateVolumeSliders(mx, my);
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
                syncBackgroundMusic();
            } else if (new Rectangle(460, 350, 160, 38).contains(mx, my)) {
                bgmVolume = 0.45f;
                sfxVolume = 0.75f;
                syncBackgroundMusic();
                playSfx(assets.sfxSuccess, 1.0f);
            } else if (new Rectangle(310, 412, 280, 44).contains(mx, my)) {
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
            if (!customizeOnboardingFlow && controller.isCoopMode()) {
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

            if (new Rectangle(354, 136, 214, 36).contains(mx, my))      cos.cycleBodyType();
            else if (new Rectangle(580, 136, 214, 36).contains(mx, my)) cos.cycleSkin();
            else if (new Rectangle(354, 178, 214, 36).contains(mx, my)) cos.cycleHairStyle();
            else if (new Rectangle(580, 178, 214, 36).contains(mx, my)) cos.cycleHairColor();
            else if (new Rectangle(354, 220, 214, 36).contains(mx, my)) cos.cycleEyeColor();
            else if (new Rectangle(580, 220, 214, 36).contains(mx, my)) cos.cycleFaceFeature();
            else if (new Rectangle(354, 262, 214, 36).contains(mx, my)) cos.cycleHatStyle();
            else if (new Rectangle(580, 262, 214, 36).contains(mx, my)) cos.cycleHardhat();
            else if (new Rectangle(354, 304, 214, 36).contains(mx, my)) cos.cycleSuitStyle();
            else if (new Rectangle(580, 304, 214, 36).contains(mx, my)) cos.cycleSuit();
            else if (new Rectangle(354, 346, 440, 36).contains(mx, my)) cos.cycleVisor();
            else if (new Rectangle(104, 420, 232, 44).contains(mx, my)) {
                cos.randomize();
                playSfx(assets.sfxSuccess, 1.15f);
            } else if (new Rectangle(354, 420, 268, 44).contains(mx, my)) {
                finishCustomizeStep();
            } else if (new Rectangle(632, 420, 162, 44).contains(mx, my)) {
                customizeExitConfirmOpen = true;
            }
            return;
        }

        if (screenState == ScreenState.SHOP) {
            Player p = controller.getPlayer();
            UpgradeShop shop = controller.getShop();
            CleanerBot bot = controller.getCleanerBot();

            // Row 1: Boots, Row 2: Station Overclock, Row 3: Bay Hoppers, Row 4 (Bottom): Assistant CleanerBot ($50k)!
            if (new Rectangle(85, 128, 730, 62).contains(mx, my)) {
                if (shop.buyBootsUpgrade(p)) playSfx(assets.sfxSuccess, 1.0f);
                else playSfx(assets.sfxError, 1.0f);
            } else if (new Rectangle(85, 198, 730, 62).contains(mx, my)) {
                if (shop.buyStationUpgrade(p)) playSfx(assets.sfxSuccess, 1.0f);
                else playSfx(assets.sfxError, 1.0f);
            } else if (new Rectangle(85, 268, 730, 62).contains(mx, my)) {
                if (shop.buyHopperUpgrade(p, controller.getBays())) playSfx(assets.sfxSuccess, 1.0f);
                else playSfx(assets.sfxError, 1.0f);
            } else if (new Rectangle(85, 338, 730, 66).contains(mx, my)) {
                if (shop.buyBotUpgrade(p, bot)) playSfx(assets.sfxSuccess, 1.15f);
                else playSfx(assets.sfxError, 1.0f);
            } else if (new Rectangle(310, 422, 280, 44).contains(mx, my)) {
                returnToPreviousScreen();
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
            if (btnDebriefRetry.contains(mx, my)) {
                previousState = ScreenState.PLAYING;
                screenState = ScreenState.RESTART_CONFIRM;
            } else if (btnDebriefShop.contains(mx, my)) {
                previousState = ScreenState.PLAYING;
                screenState = ScreenState.SHOP;
            } else if (btnDebriefMenu.contains(mx, my)) {
                controller.resetGame();
                gameOverSoundPlayed = false;
                openWorldMap(false);
            }
            return;
        }

        if (btnHudShop.contains(mx, my)) { previousState = ScreenState.PLAYING; screenState = ScreenState.SHOP; return; }
        if (btnHudSaves.contains(mx, my)) { previousState = ScreenState.PLAYING; screenState = ScreenState.SAVE_SLOTS; return; }
        if (btnHudCustomize.contains(mx, my)) {
            customizeOnboardingFlow = false;
            customizePlayerIdx = 0;
            previousState = ScreenState.PLAYING;
            snapshotCustomizeState();
            screenState = ScreenState.CUSTOMIZE;
            syncBackgroundMusic();
            return;
        }
        if (btnHudOptions.contains(mx, my)) { previousState = ScreenState.PLAYING; screenState = ScreenState.OPTIONS; return; }
        if (btnHudPause.contains(mx, my)) { screenState = ScreenState.PAUSED; return; }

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

        if (isGameplayPausedByTransition()) return;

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

        if (doorTransitionActive || cloudTransitionActive) return;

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
                clearVictoryOverlayState();
                screenState = ScreenState.SHIFT_COMPLETE;
            } else if (screenState == ScreenState.CONTROLS) {
                awaitingKeyRebind = false;
                screenState = ScreenState.OPTIONS;
            } else if (screenState == ScreenState.MAIN_MENU) {
                screenState = ScreenState.EXIT_CONFIRM;
            } else if (screenState == ScreenState.EXIT_CONFIRM) {
                screenState = ScreenState.MAIN_MENU;
            } else if (screenState == ScreenState.MODE_SELECT) {
                screenState = ScreenState.SAVE_SLOTS;
            } else if (screenState == ScreenState.WORLD_MAP && mapDeployPromptOpen) {
                mapDeployPromptOpen = false;
            } else if (screenState == ScreenState.SAVE_SLOTS && pendingConfirmAction != ConfirmAction.NONE) {
                pendingConfirmAction = ConfirmAction.NONE;
                pendingConfirmSlot = -1;
            } else if (screenState == ScreenState.PLAYING) {
                screenState = ScreenState.PAUSED;
            } else if (screenState == ScreenState.PAUSED) {
                screenState = ScreenState.PLAYING;
            } else if (screenState == ScreenState.WORLD_MAP) {
                startCloudTransition(() -> {
                    screenState = ScreenState.MAIN_MENU;
                    syncBackgroundMusic();
                });
            } else if (screenState == ScreenState.CUSTOMIZE) {
                if (customizeExitConfirmOpen) {
                    customizeExitConfirmOpen = false;
                } else {
                    customizeExitConfirmOpen = true;
                }
            } else if (screenState == ScreenState.OPTIONS || screenState == ScreenState.SAVE_SLOTS
                    || screenState == ScreenState.SHOP || screenState == ScreenState.RESTART_CONFIRM) {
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

        if (keycode == Input.Keys.O && screenState != ScreenState.CUSTOMIZE) {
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
                selectedMapNode = Math.min(controller.getMaxUnlockedLevel(), controller.getCurrentLevelIndex());
                mapAvatarX = mapNodeX[selectedMapNode];
                mapAvatarY = mapNodeY[selectedMapNode];
                mapCameraX = Math.max(0f, Math.min(MAP_WORLD_WIDTH - V_WIDTH, mapAvatarX - V_WIDTH / 2f));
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
                if (selectedMapNode < controller.getMaxUnlockedLevel()) {
                    selectedMapNode++;
                    playSfx(assets.sfxGrab, 1.1f);
                }
            } else if (keycode == Input.Keys.A || keycode == Input.Keys.LEFT || keycode == Input.Keys.S || keycode == Input.Keys.DOWN) {
                if (selectedMapNode > 0) {
                    selectedMapNode--;
                    playSfx(assets.sfxGrab, 0.95f);
                }
            } else if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                mapDeployPromptOpen = true;
                playSfx(assets.sfxClick, 1.1f);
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
                cos.randomize();
                playSfx(assets.sfxSuccess, 1.15f);
            } else if (keycode == Input.Keys.NUM_1) cos.cycleBodyType();
            else if (keycode == Input.Keys.NUM_2) cos.cycleHairStyle();
            else if (keycode == Input.Keys.NUM_3) cos.cycleHatStyle();
            else if (keycode == Input.Keys.NUM_4) cos.cycleVisor();
            else if (keycode == Input.Keys.TAB && !customizeOnboardingFlow && controller.isCoopMode()) {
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

            if (keycode == Input.Keys.B && controls.findActionForKey(Input.Keys.B) == null) { previousState = ScreenState.PLAYING; screenState = ScreenState.SHOP; return; }
            if (keycode == Input.Keys.C && controls.findActionForKey(Input.Keys.C) == null) {
                customizeOnboardingFlow = false;
                customizePlayerIdx = 0;
                previousState = ScreenState.PLAYING;
                snapshotCustomizeState();
                screenState = ScreenState.CUSTOMIZE;
                syncBackgroundMusic();
                return;
            }
            if (keycode == Input.Keys.L && controls.findActionForKey(Input.Keys.L) == null) { previousState = ScreenState.PLAYING; screenState = ScreenState.SAVE_SLOTS; return; }
            if (keycode == Input.Keys.M && controls.findActionForKey(Input.Keys.M) == null) { mobileHudEnabled = !mobileHudEnabled; return; }

            if (isGameplayPausedByTransition()) return;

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
        if (screenState == ScreenState.PLAYING && (controller.getScreenShake() > 0 || countdownShake > 0.1f)) {
            float mag = Math.max(controller.getScreenShake() > 0 ? 8f : 0f, countdownShake);
            camera.position.x += (float) ((Math.random() - 0.5) * mag);
            camera.position.y += (float) ((Math.random() - 0.5) * mag);
        }
        camera.update();
        batch.setProjectionMatrix(camera.combined);

        updateUiTransitions();

        activeUiButtons.clear();
        suppressHover = false;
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
            case SHIFT_COMPLETE -> {
                renderBackgroundForOverlay(ScreenState.PLAYING);
                beginUiPopTransform(uiAnimProgress);
                renderShiftCompleteModal();
                endUiPopTransform();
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

        if (victoryCelebrationActive && screenState == ScreenState.PLAYING) {
            renderVictoryCelebrationOverlay();
        }

        if (uiNavActive && !doorTransitionActive && !cloudTransitionActive && uiAnimProgress >= 0.95f && subModalAnimProgress >= 0.95f) {
            renderGamepadUiHighlight();
        }

        if (screenFadeAlpha > 0.005f) {
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0.05f, 0.08f, 0.12f, screenFadeAlpha), Color.CLEAR);
        }

        if (introWhiteRevealAlpha > 0.005f) {
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0.98f, 0.99f, 1.0f, introWhiteRevealAlpha), Color.CLEAR);
        }

        if (doorTransitionActive || ((countdownTimer > 0f || goBannerTimer > 0f || !countdownParticles.isEmpty()) && screenState == ScreenState.PLAYING)) {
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

        for (WorkStation ws : controller.getStations()) {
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
                if (health < prevHp) {
                    playSfx(assets.sfxMachineWrong, 1.0f);
                }
                if (broken && !wasBroken) {
                    playSfx(assets.sfxMachineBreak, 1.0f);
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

            boolean running = gameplayActive && sfxVolume > 0.01f
                    && ws.getStoredItem() != null && !finished && !broken;
            Long activeId = activeStationSfxIds.get(type);

            if (running) {
                if (activeId == null) {
                    activeStationSfxIds.put(type, snd.loop(sfxVolume * 0.55f));
                } else {
                    snd.setVolume(activeId, sfxVolume * 0.55f);
                }
            } else if (activeId != null) {
                snd.stop(activeId);
                activeStationSfxIds.remove(type);
            }
        }

        // Trigger engine startup only when the sleeping forklift driver wakes up for a full bin
        boolean fkBusy = controller.isForkliftBusy();
        if (gameplayActive && fkBusy && !prevForkliftBusy) {
            playSfx(assets.sfxForkliftStart, 1.0f);
        }
        prevForkliftBusy = fkBusy;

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
                } else if (curWrong > oldWrong) {
                    playSfx(assets.sfxBinWrong, 1.0f);
                }
            }
            prevBayValid.put(bt, curValid);
            prevBayWrong.put(bt, curWrong);
        }
    }

    private boolean isHovered(Rectangle rect) {
        return !suppressHover && !doorTransitionActive && !cloudTransitionActive && rect.contains(mouseX, mouseY);
    }

    private boolean isFullScreenState(ScreenState s) {
        return s == ScreenState.EPILEPSY_WARNING || s == ScreenState.INTRO_SPLASH || s == ScreenState.MAIN_MENU || s == ScreenState.WORLD_MAP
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
            screenFadeAlpha = Math.max(0f, screenFadeAlpha - dt * 4.4f); // ~0.19s smooth cross-fade
        }
        if (introWhiteRevealAlpha > 0f) {
            introWhiteRevealAlpha = Math.max(0f, introWhiteRevealAlpha - dt * 2.2f);
        }

        boolean debriefOpen = (screenState == ScreenState.PLAYING) && (controller.isGameOver() || controller.isGameWon());
        if ((mapDeployPromptOpen && !prevDeployPrompt)
                || (pendingConfirmAction != ConfirmAction.NONE && prevConfirmAction == ConfirmAction.NONE)
                || (debriefOpen && !prevDebriefOpen)
                || (customizeExitConfirmOpen && !prevCustomizeExitConfirm)) {
            subModalAnimProgress = 0f;
        }
        prevDeployPrompt = mapDeployPromptOpen;
        prevConfirmAction = pendingConfirmAction;
        prevDebriefOpen = debriefOpen;
        prevCustomizeExitConfirm = customizeExitConfirmOpen;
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
    }

    private void endUiPopTransform() {
        if (uiTransformActive) {
            batch.setTransformMatrix(uiIdentity);
            uiTransformActive = false;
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
        if (doorTransitionActive || cloudTransitionActive) return false;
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

        // World Map: Left Stick walks between unlocked facility nodes while D-Pad controls HUD buttons
        if (screenState == ScreenState.WORLD_MAP && !mapIntroTourActive && mapUnlockAnimTo == -1 && !mapDeployPromptOpen) {
            mapStickCooldown = Math.max(0f, mapStickCooldown - Gdx.graphics.getDeltaTime());
            double sx = controls.getMenuStickX();
            if (Math.abs(sx) > 0.55 && mapStickCooldown <= 0f) {
                if (sx > 0 && selectedMapNode < controller.getMaxUnlockedLevel()) {
                    selectedMapNode++;
                    playSfx(assets.sfxGrab, 1.1f);
                    mapStickCooldown = 0.22f;
                } else if (sx < 0 && selectedMapNode > 0) {
                    selectedMapNode--;
                    playSfx(assets.sfxGrab, 0.95f);
                    mapStickCooldown = 0.22f;
                }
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
            if (right && selectedMapNode < controller.getMaxUnlockedLevel()) {
                selectedMapNode++;
                playSfx(assets.sfxGrab, 1.1f);
                return true;
            } else if (left && selectedMapNode > 0) {
                selectedMapNode--;
                playSfx(assets.sfxGrab, 0.95f);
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
                    bgmVolume = Math.max(0f, Math.min(1f, bgmVolume + delta));
                    syncBackgroundMusic();
                } else {
                    sfxVolume = Math.max(0f, Math.min(1f, sfxVolume + delta));
                }
                playSfx(assets.sfxClick, 1.0f);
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
            } else if (screenState == ScreenState.WORLD_MAP) {
                handleKeyPress(Input.Keys.ENTER);
                return true;
            }
        }

        // Circle (O) mirrors the ESC key (sfxClick now fires directly inside handleKeyPress)
        if (controls.isPadUiCancelJustPressed()) {
            if (uiNavActive || inMenu || onWorldMapExplore) {
                handleKeyPress(Input.Keys.ESCAPE);
                if (screenState == ScreenState.PLAYING && !(controller.isGameOver() || controller.isGameWon())) {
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

        // Glowing cyan-gold Roblox-style selection outline
        batch.setColor(0.15f, 0.95f, 1.0f, pulse);
        batch.draw(assets.whitePixel, x, gdxY + h - t, w, t);
        batch.draw(assets.whitePixel, x, gdxY, w, t);
        batch.draw(assets.whitePixel, x, gdxY, t, h);
        batch.draw(assets.whitePixel, x + w - t, gdxY, t, h);

        // Bright yellow corner accents
        float c = 9f;
        batch.setColor(Color.YELLOW);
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
            drawArcadePanel(180, 486, 540, 24, new Color(0.05f, 0.10f, 0.16f, 0.92f), Color.CYAN);
            drawCenteredText(assets.fontSmall, "UI NAV: [D-PAD] Move | [X] Select | [O] ESC | [TOUCHPAD] Exit", 450, 498, Color.YELLOW);
        }
    }

    private void updateGameLoop() {
        menuAnimTick += 0.16f;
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

            // Options Gear: dynamic flick-spin (fast burst -> coasts slow -> flicks again)
            if (isHovered(btnMenuOptions) || (uiNavActive && sameRect(uiNavTarget, btnMenuOptions))) {
                optionsGearSpinTimer -= dtMenu;
                if (optionsGearSpinTimer <= 0f) {
                    optionsGearVel = 540f; // Fast initial flick (deg/sec)
                    optionsGearSpinTimer = 1.15f;
                }
            } else {
                optionsGearSpinTimer = 0f; // Ready to flick immediately on next hover
            }
            optionsGearAngle = (optionsGearAngle - optionsGearVel * dtMenu) % 360f;
            optionsGearVel *= (float) Math.pow(0.055, dtMenu);
            if (optionsGearVel < 2f) optionsGearVel = 0f;

            // Exit Icon: same motion as Play, lower intensity & faster frequency
            if (isHovered(btnMenuQuit) || (uiNavActive && sameRect(uiNavTarget, btnMenuQuit))) {
                exitIconPhase += dtMenu * 10.5f;
                exitIconOffsetX = 3.5f * 0.5f * (1f - (float) Math.cos(exitIconPhase));
            } else {
                exitIconPhase = 0f;
                exitIconOffsetX += (0f - exitIconOffsetX) * Math.min(1f, dtMenu * 16f);
            }
        }
        controls.pollControllers(controller.isCoopMode());
        syncStationAudio();

        if (controls.isPadPauseJustPressed()) {
            if (screenState == ScreenState.PLAYING && !isGameplayPausedByTransition()) {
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
                doorProgress = Math.min(1f, doorProgress + 0.055f);
                if (doorProgress >= 0.85f) {
                    doorPlateAnim = Math.min(1f, doorPlateAnim + dtDoor * 5.6f);
                }
                if (doorProgress >= 1f) {
                    if (onDoorClosedCallback != null) {
                        onDoorClosedCallback.run();
                        onDoorClosedCallback = null;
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
                        countdownTimer = 2.70f; // 0.90s each for 3 -> 2 -> 1, then instant explosive GO!
                        countdownStage = 3;
                        countdownBeatAge = 0f;
                        goBannerTimer = 0f;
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

        // 2. Update Scrolling World Map Camera Tour & Avatar Walking
        if (screenState == ScreenState.WORLD_MAP) {
            float maxCam = MAP_WORLD_WIDTH - V_WIDTH;
            if (mapIntroTourActive) {
                // Smoothly pan the camera across the entire 20-facility map and back while the Avatar waits at Facility 1!
                mapIntroTourProgress += 0.0032f;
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
                }
            } else if (mapUnlockAnimTo != -1) {
                mapUnlockAnimProgress += 0.018f;
                float t = Math.min(1f, mapUnlockAnimProgress);
                mapAvatarX = evalMapPathX(mapUnlockAnimFrom, t);
                mapAvatarY = evalMapPathY(mapUnlockAnimFrom, t);
                float desiredCam = Math.max(0f, Math.min(maxCam, mapAvatarX - V_WIDTH / 2f));
                mapCameraX += (desiredCam - mapCameraX) * 0.15f;
                if (mapUnlockAnimProgress >= 1f) {
                    selectedMapNode = mapUnlockAnimTo;
                    mapUnlockAnimFrom = -1;
                    mapUnlockAnimTo = -1;
                    playSfx(assets.sfxSuccess, 1.2f);
                }
            } else {
                // Avatar walks smoothly along the road to the selected facility while the camera follows!
                mapAvatarX += (mapNodeX[selectedMapNode] - mapAvatarX) * 0.14f;
                mapAvatarY += (mapNodeY[selectedMapNode] - mapAvatarY) * 0.14f;
                float desiredCam = Math.max(0f, Math.min(maxCam, mapAvatarX - V_WIDTH / 2f));
                mapCameraX += (desiredCam - mapCameraX) * 0.10f;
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

        int speedStage = controller.getTimerSpeedStage();
        beltAnimOffset = (beltAnimOffset + 1 + speedStage) % 24;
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
                    c.z += c.vz * step60;
                    c.vz -= 0.44f * step60;

                    // Bounce cleanly off arena walls so coins never fly off-screen
                    if (c.x < 32f) { c.x = 32f; c.vx = Math.abs(c.vx) * 0.72f; }
                    else if (c.x > V_WIDTH - 32f) { c.x = V_WIDTH - 32f; c.vx = -Math.abs(c.vx) * 0.72f; }
                    if (c.y < 76f) { c.y = 76f; c.vy = Math.abs(c.vy) * 0.72f; }
                    else if (c.y > V_HEIGHT - 36f) { c.y = V_HEIGHT - 36f; c.vy = -Math.abs(c.vy) * 0.72f; }

                    // Floor bounce + subtle metallic clink
                    if (c.z <= 0f) {
                        c.z = 0f;
                        if (Math.abs(c.vz) > 1.35f) {
                            c.vz = -c.vz * 0.56f;
                            c.vx *= 0.78f;
                            c.vy *= 0.78f;
                            if (coinBounceSfxCooldown <= 0f) {
                                playSfx(assets.sfxCoinBounce, 0.88f + (float) Math.random() * 0.36f, 0.34f);
                                coinBounceSfxCooldown = 0.055f;
                            }
                        } else {
                            c.vz = 0f;
                            c.vx *= (float) Math.pow(0.84, step60);
                            c.vy *= (float) Math.pow(0.84, step60);
                        }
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
                clearVictoryOverlayState();
                screenState = ScreenState.SHIFT_COMPLETE;
            }
            return;
        }

        updateCountdownParticles(dtStage);
        if (countdownShake > 0f) countdownShake = Math.max(0f, countdownShake - dtStage * 34f);
        if (countdownFlashAlpha > 0f) countdownFlashAlpha = Math.max(0f, countdownFlashAlpha - dtStage * 3.8f);
        if (goBannerTimer > 0f) goBannerTimer = Math.max(0f, goBannerTimer - dtStage);

        if (countdownTimer > 0f) {
            countdownTimer = Math.max(0f, countdownTimer - dtStage);
            countdownBeatAge += dtStage;
            int newStage = (countdownTimer > 1.80f) ? 3
                    : (countdownTimer > 0.90f ? 2
                    : (countdownTimer > 0f ? 1 : 0));
            if (newStage != countdownStage) {
                countdownStage = newStage;
                countdownBeatAge = 0f;
                if (newStage > 0) {
                    triggerCountdownBeat(newStage);
                } else {
                    goBannerTimer = 0.92f;
                    triggerCountdownBeat(0);
                    syncBackgroundMusic(); // Start stage BGM the exact instant GO! explodes
                }
            }
            if (countdownTimer > 0f) return; // Player unlocks the instant GO! explodes
        }

        int activePlayers = controller.isCoopMode() ? 2 : 1;
        float dt = Gdx.graphics.getDeltaTime();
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

        double p1Dx = controls.getMoveX(0, controller.isCoopMode());
        double p1Dy = controls.getMoveY(0, controller.isCoopMode());
        double p2Dx = controller.isCoopMode() ? controls.getMoveX(1, true) : 0;
        double p2Dy = controller.isCoopMode() ? controls.getMoveY(1, true) : 0;

        if (mobileHudEnabled && Gdx.input.isTouched()) {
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

        if (controller.isShiftVictoryPending() && !victoryCelebrationActive) {
            startVictoryCelebration();
        }

        if (controller.isGameOver() && !gameOverSoundPlayed) {
            gameOverSoundPlayed = true;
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

            Color badgeBg = !unlocked
                    ? new Color(0.24f, 0.27f, 0.32f, 0.96f)
                    : (i < maxUnl ? new Color(0.16f, 0.72f, 0.40f, 0.96f) : new Color(0.18f, 0.60f, 0.92f, 0.96f));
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

        // 6. Draw Player Avatar(s) Standing on the Current Unlocked Node
        float bounce = (float) Math.abs(Math.sin(menuAnimTick * 0.8f)) * 5f;
        if (controller.isCoopMode()) {
            drawPlayerAvatar(controller.getPlayer(), mapAvatarX - mapCameraX - 16f, mapAvatarY - 22 - bounce, 0.88f, menuAnimTick, Direction.DOWN, 0f);
            drawPlayerAvatar(controller.getPlayer2(), mapAvatarX - mapCameraX + 16f, mapAvatarY - 22 - (5f - bounce), 0.88f, menuAnimTick, Direction.DOWN, 0f);
        } else {
            drawPlayerAvatar(controller.getPlayer(), mapAvatarX - mapCameraX, mapAvatarY - 22 - bounce, 0.95f, menuAnimTick, Direction.DOWN, 0f);
        }

        // 7. Top Bar HUD (mute background hovers while Deploy modal is open)
        boolean prevMapSuppress = suppressHover;
        if (mapDeployPromptOpen) suppressHover = true;
        drawArcadeButton(btnMapBack, "< MENU", new Color(0.28f, 0.36f, 0.46f, 1f));
        drawArcadePanel(155, 12, 530, 42, new Color(0.10f, 0.16f, 0.24f, 0.95f), Color.GOLD);
        String modeTag = controller.isCoopMode() ? "[2P CO-OP] " : "[SOLO] ";
        String mapHdr = mapIntroTourActive
                ? "PANNING MRF FACILITY NETWORK... (Click or press any key to skip)"
                : modeTag + "MRF WORLD MAP  --  Unlocked: " + (controller.getMaxUnlockedLevel() + 1) + "/20";
        drawCenteredText(assets.fontSmall, mapHdr, 420, 33, Color.GOLD);
        drawCurrencyBadge(700, 14, controller.getPlayer().getCredits());

        // 8. Bottom Bar HUD (Includes Deploy, Shop, Customize, & Saves!)
        FacilityLevel selLvl = lvls.get(selectedMapNode);
        drawArcadePanel(20, 432, 860, 74, new Color(0.09f, 0.14f, 0.22f, 0.96f), Color.CYAN);

        assets.fontMedium.setColor(Color.YELLOW);
        assets.fontMedium.draw(batch, "FACILITY " + (selectedMapNode + 1) + ": " + selLvl.getTitle().toUpperCase(), 38, V_HEIGHT - 448);

        assets.fontSmall.setColor(Color.WHITE);
        String quotaInfo = "Quota: Haul " + selLvl.getTrashQuota() + " Scrap";
        assets.fontSmall.draw(batch, quotaInfo, 38, V_HEIGHT - 478);

        drawArcadeButton(btnMapDeploy,    "DEPLOY", new Color(0.18f, 0.80f, 0.44f, 1f));
        drawArcadeButton(btnMapShop,      "SHOP",           new Color(0.92f, 0.56f, 0.12f, 1f));
        drawArcadeButton(btnMapCustomize, "CUSTOMIZE",      new Color(0.20f, 0.55f, 0.82f, 1f));
        drawArcadeButton(btnMapSaves,     "SAVES",          new Color(0.18f, 0.68f, 0.52f, 1f));

        // 9. Facility Deployment Confirmation Modal ("Start working in this facility?")
        suppressHover = prevMapSuppress;
        if (mapDeployPromptOpen) {
            activeUiButtons.clear();
            beginUiPopTransform(subModalAnimProgress);
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.72f), Color.CLEAR);
            drawArcadePanel(210, 150, 480, 205, new Color(0.09f, 0.14f, 0.20f, 0.98f), Color.GOLD);
            drawCenteredText(assets.fontLarge, "DEPLOY TO FACILITY " + (selectedMapNode + 1) + "?", 450, 192, Color.GOLD);
            drawCenteredText(assets.fontMedium, selLvl.getTitle(), 450, 228, Color.CYAN);
            drawCenteredText(assets.fontSmall, "Forklift Quota: " + selLvl.getTrashQuota() + " Items   |   Time Limit: 5:00", 450, 260, Color.WHITE);

            drawArcadeButton(new Rectangle(250, 290, 190, 44), "YES, START", new Color(0.18f, 0.80f, 0.42f, 1f));
            drawArcadeButton(new Rectangle(460, 290, 190, 44), "STAY ON MAP",  new Color(0.75f, 0.22f, 0.18f, 1f));
            endUiPopTransform();
        }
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
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.80f), Color.CLEAR);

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
        drawSpriteTopDown(assets.mapPathBrushTexture, 450f - 28f, 46f - 28f, 56f, 56f,
                new Color(1.0f, 0.88f, 0.30f, 0.24f * (0.6f + 0.4f * glowL)), false);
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

        // Cyan Upgrade Notice Bar
        drawCenteredText(assets.fontSmall, "UPGRADES PURCHASED IN THE SHOP ARE NOW ACTIVE!", 450f, 254f, Color.CYAN);
        drawCenteredText(assets.fontSmall, "Choose your next action:", 450f, 273f, new Color(0.78f, 0.84f, 0.90f, 1f));

        // 2x3 Action Button Grid (clean text on primary actions, reusing existing Options & Exit icons only)
        boolean hasNext = controller.getCurrentLevelIndex() < 19;
        drawArcadeButton(btnPostNext,      hasNext ? "NEXT LEVEL" : "FINISH CAMPAIGN!", new Color(0.18f, 0.80f, 0.42f, 1f));
        drawArcadeButton(btnPostShop,      "UPGRADE SHOP", new Color(0.88f, 0.55f, 0.10f, 1f));
        drawArcadeButton(btnPostCustomize, "CUSTOMIZE",    new Color(0.20f, 0.55f, 0.82f, 1f));
        drawArcadeButton(btnPostSaves,     "SAVES",        new Color(0.16f, 0.68f, 0.62f, 1f));
        drawDebriefActionButton(btnPostOptions, "OPTIONS", assets.iconOptionsTexture, new Color(0.55f, 0.27f, 0.68f, 1f));
        drawDebriefActionButton(btnPostMenu,    "EXIT",    assets.iconExitTexture,    new Color(0.78f, 0.22f, 0.18f, 1f));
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
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.76f), Color.CLEAR);
        drawArcadePanel(200, 155, 500, 195, new Color(0.10f, 0.14f, 0.19f, 0.98f), Color.SCARLET);
        drawCenteredText(assets.fontLarge, "EXIT TO DESKTOP?", 450, 198, Color.SCARLET);
        drawCenteredText(assets.fontSmall, "Are you sure you want to close Scrapyard Shift?", 450, 242, Color.WHITE);

        drawArcadeButton(new Rectangle(255, 285, 185, 44), "YES, EXIT", new Color(0.85f, 0.25f, 0.18f, 1f));
        drawArcadeButton(new Rectangle(460, 285, 185, 44), "CANCEL", new Color(0.30f, 0.36f, 0.42f, 1f));
    }

    private void renderRestartConfirmModal() {
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.76f), Color.CLEAR);
        drawArcadePanel(200, 155, 500, 195, new Color(0.10f, 0.14f, 0.19f, 0.98f), Color.ORANGE);
        String facName = controller.getCurrentLevel().getTitle();
        drawCenteredText(assets.fontLarge, "RESTART CURRENT FACILITY?", 450, 198, Color.ORANGE);
        drawCenteredText(assets.fontSmall, "Restarting will reset your current shift in " + facName + ".", 450, 242, Color.WHITE);

        drawArcadeButton(new Rectangle(255, 285, 185, 44), "YES, RESTART", new Color(0.85f, 0.25f, 0.18f, 1f));
        drawArcadeButton(new Rectangle(460, 285, 185, 44), "CANCEL", new Color(0.30f, 0.36f, 0.42f, 1f));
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
                String titleTxt = lvl.getTitle().toUpperCase();
                assets.fontLarge.getData().setScale(2.0f);
                glyphLayout.setText(assets.fontLarge, titleTxt);
                float maxTitleW = 336f;
                if (glyphLayout.width > maxTitleW) {
                    assets.fontLarge.getData().setScale(2.0f * (maxTitleW / glyphLayout.width));
                }
                drawCenteredText(assets.fontLarge, titleTxt, cx, plateY + 74f, new Color(1f, 0.88f, 0.24f, alpha));
                assets.fontLarge.getData().setScale(2.0f);

                // Quota & Time Limit inside the bolted lower metallic nameplate
                String subTxt = "Quota: " + lvl.getTrashQuota() + " Items  |  Time Limit: 5:00";
                assets.fontSmall.getData().setScale(1.12f);
                drawCenteredText(assets.fontSmall, subTxt, cx, plateY + 129f, new Color(0.55f, 0.96f, 1f, alpha));
                assets.fontSmall.getData().setScale(1.0f);

                batch.setTransformMatrix(uiIdentity);
            }
        } else if (countdownTimer > 0f || goBannerTimer > 0f || !countdownParticles.isEmpty()) {
            // Subtle dim backdrop during 3-2-1 that blasts clear on GO!
            if (countdownTimer > 0f) {
                drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.36f), Color.CLEAR);
            }

            // Render smoke/fire/spark countdown explosion particles behind the banner
            renderCountdownParticleList(true);

            float cx = 450f;
            float cy = 236f;
            float gdxCy = V_HEIGHT - cy;

            // Steady facility title pill (solid across 3-2-1, fades cleanly once on GO!)
            float tagAlpha = (countdownTimer > 0f)
                    ? 1f
                    : Math.max(0f, 1f - (0.92f - goBannerTimer) / 0.22f);
            if (tagAlpha > 0.01f) {
                String facTag = controller.getCurrentLevel().getTitle().toUpperCase();
                glyphLayout.setText(assets.fontSmall, facTag);
                float tagW = Math.max(180f, glyphLayout.width + 28f);
                Color acc = getStageAccentColor();
                drawArcadePanel(cx - tagW / 2f, cy + 84f, tagW, 24f,
                        new Color(0.08f, 0.12f, 0.18f, 0.92f * tagAlpha),
                        new Color(acc.r, acc.g, acc.b, tagAlpha));
                drawCenteredText(assets.fontSmall, facTag, cx, cy + 96f, new Color(1f, 1f, 1f, tagAlpha));
            }

            if (countdownTimer > 0f && countdownStage >= 1 && countdownStage <= 3) {
                Texture plateTex = (countdownStage == 3) ? assets.countdown3Texture
                        : (countdownStage == 2 ? assets.countdown2Texture : assets.countdown1Texture);

                // Loud elastic slam-in + damped squash/stretch bounce + quick exit pop
                float age = countdownBeatAge;
                float scaleX = 1f, scaleY = 1f, rotDeg = 0f, alpha = 1f;
                if (age < 0.12f) {
                    float t = age / 0.12f;
                    float slam = 1.90f - 1.02f * (t * t);
                    scaleX = slam * (1f + 0.10f * (1f - t));
                    scaleY = slam * (1f - 0.08f * (1f - t));
                    rotDeg = (countdownStage == 2 ? -5f : 5f) * (1f - t);
                } else if (age < 0.46f) {
                    float dtB = age - 0.12f;
                    float damp = (float) Math.exp(-dtB * 9.5f);
                    float osc = (float) Math.sin(dtB * 24f);
                    scaleX = 1f + 0.18f * damp * osc;
                    scaleY = 1f - 0.14f * damp * osc;
                    rotDeg = (countdownStage == 2 ? 3.5f : -3.5f) * damp * osc;
                } else if (age > 0.78f) {
                    float outT = Math.min(1f, (age - 0.78f) / 0.12f);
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
            }

            // Render hot foreground sparks & flying embers right over the banner
            renderCountdownParticleList(false);

            if (countdownFlashAlpha > 0.01f) {
                drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(1f, 0.95f, 0.78f, countdownFlashAlpha), Color.CLEAR);
            }
        }
    }

    private void triggerCountdownBeat(int stage) {
        float cx = 450f, cy = 236f;
        if (stage > 0) {
            float pitch = (stage == 3) ? 0.92f : (stage == 2 ? 1.06f : 1.24f);
            playSfx(assets.sfxCountdownTick, pitch, 0.92f);
            countdownShake = (stage == 1) ? 10f : (stage == 2 ? 7f : 5.5f);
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
        drawSpriteTopDown(assets.mapPathBrushTexture, 140f + drift, -40f, 620f, 600f,
                new Color(0.04f, 0.14f, 0.24f, 0.16f * alpha), false);
        drawSpriteTopDown(assets.mapPathBrushTexture, 360f - drift, 40f, 520f, 500f,
                new Color(0.05f, 0.18f, 0.28f, 0.12f * alpha), false);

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
            float jumpT = Math.min(1f, (introTimer - 0.55f) / 0.70f);
            float ease = 1f - (1f - jumpT) * (1f - jumpT);
            float arc = (float) Math.sin(jumpT * Math.PI) * 95f;
            float charY = 585f + (205f - 585f) * ease - arc;

            // Small celebratory rebound hop right after landing
            if (introTimer > 1.25f && introTimer < 1.50f) {
                float hopT = (introTimer - 1.25f) / 0.25f;
                charY -= (float) Math.sin(hopT * Math.PI) * 14f;
            }

            float handsLift = (jumpT < 1f) ? 2.5f : 0f;
            float animTick = (jumpT < 1f) ? (menuAnimTick * 1.4f) : 0f;
            drawPlayerAvatar(450f, charY, 2.45f, animTick, Direction.DOWN, handsLift);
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
        String menuHdr = "SAVE " + SaveManager.getActiveSlot() + "  |  CURRENT FACILITY: " + curFacName;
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

        drawOvercookedMenuOption(btnMenuPlay,    "PLAY",            assets.iconPlayTexture,    0);
        drawOvercookedMenuOption(btnMenuOptions, "OPTIONS",         assets.iconOptionsTexture, 1);
        drawOvercookedMenuOption(btnMenuQuit,    "EXIT", assets.iconExitTexture,    2);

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
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.76f), Color.CLEAR);
        drawArcadePanel(150, 100, 600, 325, new Color(0.09f, 0.14f, 0.21f, 0.98f), Color.GOLD);
        drawCenteredText(assets.fontLarge, "SELECT GAME MODE", 450, 142, Color.GOLD);

        // Singleplayer Card
        activeUiButtons.add(btnModeSingle);
        boolean hovS = isHovered(btnModeSingle);
        drawArcadePanel(btnModeSingle.x, btnModeSingle.y, btnModeSingle.width, btnModeSingle.height,
                hovS ? new Color(0.16f, 0.56f, 0.42f, 1f) : new Color(0.12f, 0.36f, 0.30f, 1f),
                hovS ? Color.YELLOW : Color.CYAN);
        drawPlayerAvatar(controller.getPlayer(), btnModeSingle.x + 120f, btnModeSingle.y + 62f, 1.2f, menuAnimTick, Direction.DOWN, 0f);
        drawCenteredText(assets.fontMedium, "SINGLEPLAYER", btnModeSingle.x + 120f, btnModeSingle.y + 106f, Color.WHITE);
        drawCenteredText(assets.fontSmall, "Solo Operator", btnModeSingle.x + 120f, btnModeSingle.y + 128f, Color.LIGHT_GRAY);

        // 2P Co-Op Card
        activeUiButtons.add(btnModeCoop);
        boolean hovC = isHovered(btnModeCoop);
        drawArcadePanel(btnModeCoop.x, btnModeCoop.y, btnModeCoop.width, btnModeCoop.height,
                hovC ? new Color(0.76f, 0.42f, 0.14f, 1f) : new Color(0.46f, 0.26f, 0.12f, 1f),
                hovC ? Color.YELLOW : Color.ORANGE);
        drawPlayerAvatar(controller.getPlayer(), btnModeCoop.x + 88f, btnModeCoop.y + 62f, 1.15f, menuAnimTick, Direction.DOWN, 0f);
        drawPlayerAvatar(controller.getPlayer2(), btnModeCoop.x + 152f, btnModeCoop.y + 62f, 1.15f, menuAnimTick + 1.5f, Direction.DOWN, 0f);
        drawCenteredText(assets.fontMedium, "CO-OP", btnModeCoop.x + 120f, btnModeCoop.y + 106f, Color.WHITE);
        drawCenteredText(assets.fontSmall, "Keyboard + Controller", btnModeCoop.x + 120f, btnModeCoop.y + 128f, Color.YELLOW);

        drawArcadeButton(btnModeBack, "BACK", new Color(0.32f, 0.38f, 0.46f, 1f));
    }

    private void drawOvercookedMenuOption(Rectangle rect, String label, Texture icon, int iconAnimType) {
        activeUiButtons.add(rect);
        boolean hovered = isHovered(rect);
        Color bg = hovered ? new Color(0.98f, 0.66f, 0.10f, 1f) : new Color(0.70f, 0.74f, 0.80f, 1f);
        Color border = hovered ? Color.YELLOW : new Color(0.28f, 0.32f, 0.38f, 1f);
        Color textCol = hovered ? new Color(0.10f, 0.11f, 0.14f, 1f) : new Color(0.14f, 0.16f, 0.20f, 1f);

        drawSpriteButton(rect.x, rect.y, rect.width, rect.height, bg, border, hovered);
        if (hovered) {
            drawSelectionCorners(rect.x - 3f, rect.y - 3f, rect.width + 6f, rect.height + 6f, Color.YELLOW);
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
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.72f), Color.CLEAR);
        drawArcadePanel(250, 85, 400, 345, new Color(0.10f, 0.15f, 0.22f, 0.98f), Color.CYAN);
        drawCenteredText(assets.fontLarge, "GAME PAUSED", 450, 122, Color.YELLOW);

        drawArcadeButton(btnPauseResume,  "RESUME",            new Color(0.18f, 0.78f, 0.42f, 1f));
        drawArcadeButton(btnPauseRestart, "RESTART",           new Color(0.88f, 0.52f, 0.12f, 1f));
        drawArcadeButton(btnPauseSaves,   "SAVES",             new Color(0.20f, 0.55f, 0.86f, 1f));
        drawArcadeButton(btnPauseOptions, "OPTIONS",           new Color(0.55f, 0.27f, 0.68f, 1f));
        drawArcadeButton(btnPauseMenu,    "EXIT", new Color(0.78f, 0.22f, 0.18f, 1f));
    }

    private void renderSaveSlotsModal() {
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.76f), Color.CLEAR);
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
                float maxStatsW = 380f;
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
                drawArcadeButton(new Rectangle(545, rowY + 6, 245, 38), "+ CREATE NEW SAVE", new Color(0.18f, 0.75f, 0.42f, 1f));
            } else {
                drawArcadeButton(new Rectangle(515, rowY + 6, 86, 38), "LOAD",   new Color(0.18f, 0.75f, 0.42f, 1f));
                drawArcadeButton(new Rectangle(608, rowY + 6, 86, 38), "SAVE",   new Color(0.20f, 0.55f, 0.86f, 1f));
                drawArcadeButton(new Rectangle(701, rowY + 6, 89, 38), "DELETE", new Color(0.82f, 0.22f, 0.18f, 1f));
            }
        }

        drawArcadeButton(new Rectangle(310, 425, 280, 42), "BACK", new Color(0.35f, 0.40f, 0.45f, 1f));

        suppressHover = prevSaveSuppress;
        if (pendingConfirmAction != ConfirmAction.NONE) {
            endUiPopTransform();
            activeUiButtons.clear();
            beginUiPopTransform(subModalAnimProgress);
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.72f), Color.CLEAR);
            Color borderCol = switch (pendingConfirmAction) {
                case LOAD_SLOT -> Color.GREEN;
                case SAVE_OVERWRITE -> Color.CYAN;
                default -> Color.SCARLET;
            };
            drawArcadePanel(220, 165, 460, 185, new Color(0.09f, 0.13f, 0.18f, 0.98f), borderCol);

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

            drawCenteredText(assets.fontLarge, title, 450, 205, borderCol);
            drawCenteredText(assets.fontSmall, desc, 450, 245, Color.WHITE);

            drawArcadeButton(new Rectangle(265, 285, 175, 42), yesLabel, new Color(0.18f, 0.75f, 0.42f, 1f));
            drawArcadeButton(new Rectangle(460, 285, 175, 42), "CANCEL", new Color(0.75f, 0.22f, 0.18f, 1f));
            endUiPopTransform();
        }
    }

    private void renderOptionsModal() {
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.72f), Color.CLEAR);
        drawArcadePanel(195, 52, 510, 426, new Color(0.11f, 0.16f, 0.22f, 0.98f), Color.CYAN);

        drawCenteredText(assets.fontLarge, "OPTIONS", 450, 86, Color.YELLOW);

        activeUiButtons.add(sliderBgmBar);
        drawCenteredText(assets.fontMedium, "BGM Music Volume: " + (int) (bgmVolume * 100) + "%", 450, 118, Color.WHITE);
        drawSpriteProgressBar(sliderBgmBar.x, sliderBgmBar.y, sliderBgmBar.width, sliderBgmBar.height, bgmVolume, new Color(0.18f, 0.85f, 0.48f, 1f));

        activeUiButtons.add(sliderSfxBar);
        drawCenteredText(assets.fontMedium, "Sound Effects (SFX): " + (int) (sfxVolume * 100) + "%", 450, 170, Color.WHITE);
        drawSpriteProgressBar(sliderSfxBar.x, sliderSfxBar.y, sliderSfxBar.width, sliderSfxBar.height, sfxVolume, new Color(0.20f, 0.68f, 0.98f, 1f));

        String aimLabel = !mouseAimEnabled
                ? "P1 AIM: KEYBOARD / STICK (OFF)"
                : (controller.isCoopMode()
                ? "P1 AIM: MOUSE (AUTO-OFF: CO-OP)"
                : (controls.isControllerControlling(0) ? "P1 AIM: MOUSE (AUTO-OFF: PAD)" : "P1 AIM: MOUSE CURSOR (ON)"));
        drawArcadeButton(btnToggleAim, aimLabel, isEffectiveMouseAim() ? new Color(0.16f, 0.62f, 0.52f, 1f) : new Color(0.68f, 0.42f, 0.14f, 1f));

        String fullLabel = borderlessFullscreen ? "DISPLAY: BORDERLESS FULLSCREEN (ON)" : "DISPLAY: WINDOWED 900x520 (OFF)";
        drawArcadeButton(btnToggleFull, fullLabel, borderlessFullscreen ? new Color(0.22f, 0.58f, 0.88f, 1f) : new Color(0.36f, 0.42f, 0.50f, 1f));

        drawArcadeButton(btnOpenControls, "CONTROLS", new Color(0.86f, 0.50f, 0.12f, 1f));

        drawArcadeButton(new Rectangle(280, 350, 160, 38), "MUTE AUDIO", new Color(0.75f, 0.22f, 0.17f, 1f));
        drawArcadeButton(new Rectangle(460, 350, 160, 38), "RESET AUDIO", new Color(0.20f, 0.55f, 0.82f, 1f));
        drawArcadeButton(new Rectangle(310, 412, 280, 44), "SAVE & RETURN", new Color(0.18f, 0.78f, 0.42f, 1f));
    }

    private void renderControlsScreen() {
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.82f), Color.CLEAR);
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
        if (customizeExitConfirmOpen) suppressHover = true;

        if (!customizeOnboardingFlow && controller.isCoopMode()) {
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

        // 2-Column 11-Trait Customization Grid
        drawCosmeticButton(new Rectangle(354, 136, 214, 36), "Body: " + cos.getBodyTypeLabel(), null);
        drawCosmeticButton(new Rectangle(580, 136, 214, 36), "Skin Tone", toGdxColor(cos.getSkinColor()));

        drawCosmeticButton(new Rectangle(354, 178, 214, 36), "Hair: " + cos.getHairStyleLabel(), null);
        drawCosmeticButton(new Rectangle(580, 178, 214, 36), "Hair Color", toGdxColor(cos.getHairColor()));

        drawCosmeticButton(new Rectangle(354, 220, 214, 36), "Eyes: " + cos.getEyeColorName(), toGdxColor(cos.getEyeColor()));
        drawCosmeticButton(new Rectangle(580, 220, 214, 36), "Face: " + cos.getFaceFeatureLabel(), null);

        drawCosmeticButton(new Rectangle(354, 262, 214, 36), "Hat: " + cos.getHatStyleLabel(), null);
        drawCosmeticButton(new Rectangle(580, 262, 214, 36), "Hat Color", toGdxColor(cos.getHardhatColor()));

        drawCosmeticButton(new Rectangle(354, 304, 214, 36), "Suit: " + cos.getSuitStyleLabel(), null);
        drawCosmeticButton(new Rectangle(580, 304, 214, 36), "Suit Color", toGdxColor(cos.getSuitColor()));

        drawCosmeticButton(new Rectangle(354, 346, 440, 36), "Eyewear: " + cos.getVisorStyle(), null);

        drawArcadeButton(new Rectangle(104, 420, 232, 44), "RANDOMIZE", new Color(0.56f, 0.30f, 0.72f, 1f));
        String saveLabel = (customizeOnboardingFlow && !isP2 && controller.isCoopMode() && !controller.isP2Customized())
                ? "SAVE"
                : (customizeOnboardingFlow ? "SAVE & CONTINUE >>" : "SAVE");
        drawArcadeButton(new Rectangle(354, 420, 268, 44), saveLabel, new Color(0.18f, 0.80f, 0.44f, 1f));
        drawArcadeButton(new Rectangle(632, 420, 162, 44), "EXIT", new Color(0.78f, 0.24f, 0.20f, 1f));
        endUiPopTransform();

        suppressHover = prevCustSuppress;
        if (customizeExitConfirmOpen) {
            activeUiButtons.clear();
            beginUiPopTransform(subModalAnimProgress);
            drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.76f), Color.CLEAR);
            drawArcadePanel(200, 155, 500, 195, new Color(0.10f, 0.14f, 0.19f, 0.98f), Color.SCARLET);
            drawCenteredText(assets.fontLarge, "EXIT WITHOUT SAVING?", 450, 198, Color.SCARLET);
            drawCenteredText(assets.fontSmall, "Unsaved customization changes will be discarded.", 450, 242, Color.WHITE);

            drawArcadeButton(new Rectangle(255, 285, 185, 44), "YES, EXIT", new Color(0.85f, 0.25f, 0.18f, 1f));
            drawArcadeButton(new Rectangle(460, 285, 185, 44), "CANCEL", new Color(0.30f, 0.36f, 0.42f, 1f));
            endUiPopTransform();
        }
    }

    private void drawCosmeticButton(Rectangle rect, String label, Color swatch) {
        activeUiButtons.add(rect);
        boolean hovered = isHovered(rect);
        Color fill = hovered ? new Color(0.22f, 0.32f, 0.44f, 1f) : new Color(0.14f, 0.20f, 0.28f, 1f);
        drawArcadePanel(rect.x, rect.y, rect.width, rect.height, fill, hovered ? Color.YELLOW : new Color(0.55f, 0.72f, 0.85f, 1f));
        if (swatch != null) {
            drawBox(rect.x + 10f, rect.y + (rect.height - 20f) / 2f, 20f, 20f, swatch, Color.WHITE);
            drawCenteredText(assets.fontSmall, label, rect.x + 18f + (rect.width - 18f) / 2f, rect.y + rect.height / 2f, Color.WHITE);
        } else {
            drawCenteredText(assets.fontSmall, label, rect.x + rect.width / 2f, rect.y + rect.height / 2f, Color.WHITE);
        }
    }

    // Icon-Based Upgrade Shop with Separate Balance Indicator & CleanerBot Model at the Bottom!
    private void renderShop() {
        drawTiledFloor();
        beginUiPopTransform(uiAnimProgress);
        drawArcadePanel(55, 28, 790, 462, new Color(0.09f, 0.14f, 0.20f, 0.97f), Color.GOLD);

        Player p = controller.getPlayer();
        UpgradeShop shop = controller.getShop();
        CleanerBot bot = controller.getCleanerBot();

        drawCurrencyBadge(75, 44, p.getCredits());
        drawCenteredText(assets.fontLarge, "MRF UPGRADE SHOP", 470, 62, Color.GOLD);
        drawCenteredText(assets.fontSmall, "Upgrades go up to Lv.10 and activate after your current facility shift ends!", 470, 96, Color.CYAN);

        // Row 1: Pneumatic Speed Boots (with Boot Icon)
        String bootsCost = shop.getPurchasedBootsLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getBootsCost());
        drawShopUpgradeRow(new Rectangle(85, 128, 730, 62),
                formatUpgradeTitle("Pneumatic Speed Boots", shop.getBootsLevel(), shop.getPurchasedBootsLevel()),
                "+12% Walk & Dash Speed per level", bootsCost, new Color(0.16f, 0.65f, 0.45f, 1f), 1);

        // Row 2: Turbo Station Overclock (with Machine Icon)
        String stCost = shop.getPurchasedStationLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getStationCost());
        drawShopUpgradeRow(new Rectangle(85, 198, 730, 62),
                formatUpgradeTitle("Turbo Station Overclock", shop.getStationLevel(), shop.getPurchasedStationLevel()),
                "+8% Machine Processing Speed per level (Max +80% at Lv.10)", stCost, new Color(0.88f, 0.48f, 0.14f, 1f), 2);

        // Row 3: Expanded Bay Hoppers (with Bin Icon)
        String hopCost = shop.getPurchasedHopperLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getHopperCost());
        drawShopUpgradeRow(new Rectangle(85, 268, 730, 62),
                formatUpgradeTitle("Expanded Bin Hoppers", shop.getHopperLevel(), shop.getPurchasedHopperLevel()),
                "+2 Max Capacity for all 4 sorting bins per level", hopCost, new Color(0.52f, 0.28f, 0.72f, 1f), 3);

        // Row 4 (Bottom): Assistant CleanerBot ($50,000 Unlock, uses live Robot Model as Icon!)
        String botCost = shop.getPurchasedBotLevel() >= 10 ? "MAXED" : "$" + formatMoney(shop.getBotCost());
        String botTitle = shop.getPurchasedBotLevel() == 0
                ? "UNLOCK CLEANERBOT  (Lv.0 -> Lv.1/10)"
                : formatUpgradeTitle("Upgrade CleanerBot", bot.getLevel(), shop.getPurchasedBotLevel());
        drawShopUpgradeRow(new Rectangle(85, 338, 730, 66),
                botTitle, "Lv.1-3: Sort Ready Trash | Lv.4+: Use Machines | Lv.7+: Wake Forklift",
                botCost, new Color(0.15f, 0.52f, 0.78f, 1f), 4);

        drawArcadeButton(new Rectangle(310, 422, 280, 44), "BACK", new Color(0.32f, 0.38f, 0.46f, 1f));
        endUiPopTransform();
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
        drawArcadePanel(row.x, row.y, row.width, row.height, fill, hovered ? Color.YELLOW : Color.WHITE);

        // Left Icon Frame (54x50)
        float ix = row.x + 8;
        float iy = row.y + (row.height - 50) / 2f;
        drawArcadePanel(ix, iy, 54, 50, new Color(0.10f, 0.14f, 0.18f, 1f), Color.GOLD);

        batch.setColor(Color.WHITE);
        switch (iconType) {
            case 1 -> batch.draw(assets.iconSpeedBootsTexture, ix + 5, V_HEIGHT - (iy + 47), 44, 44);
            case 2 -> batch.draw(assets.getStationSprite(StationType.WASHER), ix + 5, V_HEIGHT - (iy + 44), 44, 38);
            case 3 -> batch.draw(assets.getBaySprite(BinType.RECYCLABLE, 2, 4), ix + 5, V_HEIGHT - (iy + 44), 44, 38);
            case 4 -> drawCleanerBot(ix + 27, iy + 32, 0.82f, menuAnimTick * 1.2f, 0f);
        }

        assets.fontMedium.setColor(Color.WHITE);
        assets.fontMedium.draw(batch, title, row.x + 76, V_HEIGHT - (row.y + 14));
        assets.fontSmall.setColor(new Color(0.9f, 0.95f, 1f, 0.9f));
        assets.fontSmall.draw(batch, subtitle, row.x + 76, V_HEIGHT - (row.y + 40));

        // Right Price Button Pill
        drawArcadePanel(row.x + row.width - 145, row.y + 11, 132, row.height - 22, new Color(0.12f, 0.16f, 0.22f, 1f), Color.GOLD);
        drawCenteredText(assets.fontMedium, priceTag, row.x + row.width - 79, row.y + row.height / 2f, Color.GOLD);
    }

    private void drawCurrencyBadge(float x, float y, int amount) {
        String txt = "BALANCE: $" + formatMoney(amount);
        glyphLayout.setText(assets.fontSmall, txt);
        float w = Math.max(142f, glyphLayout.width + 32f);
        drawArcadePanel(x, y, w, 30, new Color(0.12f, 0.18f, 0.24f, 0.96f), Color.GOLD);
        drawSpriteTopDown(assets.currencyIconTexture, x + 7, y + 7, 16, 16, Color.WHITE, false);
        drawCenteredText(assets.fontSmall, txt, x + 11 + w / 2f, y + 15, Color.GOLD);
    }

    private void renderFactoryStage() {
        highlightedItemP1 = getInteractableWasteItem(controller.getPlayer());
        highlightedItemP2 = controller.isCoopMode() ? getInteractableWasteItem(controller.getPlayer2()) : null;

        drawTiledFloor();
        drawConveyorAndIncinerator();
        drawWorkStationsAndForklift();
        drawBays();

        for (WasteItem item : controller.getThrownItems()) {
            drawWasteItem(item);
        }

        float celebJump = victoryCelebrationActive ? (float) Math.abs(Math.sin(menuAnimTick * 0.9f)) * 22f : 0f;

        CleanerBot bot = controller.getCleanerBot();
        if (bot.getLevel() > 0) {
            drawCleanerBot((float) bot.getX(), (float) bot.getY(), 1.0f, (float) bot.getAnimTick(), celebJump * 0.85f);
            if (bot.getHeldItem() != null) {
                drawWasteItem(bot.getHeldItem());
            }
        }

        renderActivePlayer(controller.getPlayer(), 0, celebJump);
        if (controller.isCoopMode()) {
            renderActivePlayer(controller.getPlayer2(), 1, celebJump);
        }

        renderFxParticles();
        drawIncineratorRoofVents();
        drawProximityIndicators();

        for (FloatingText ft : controller.getPopups()) {
            Color c = toGdxColor(ft.getColor());
            assets.fontMedium.setColor(c.r, c.g, c.b, ft.getAlpha());
            assets.fontMedium.draw(batch, ft.getText(), (float) ft.getX(), V_HEIGHT - (float) ft.getY());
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
    }

    private void renderActivePlayer(Player p, int idx, float celebJump) {
        boolean nearBin = controller.getNearbyBay(p, 96) != null;
        WorkStation directWs = controller.getNearbyStation(p, 92);
        boolean directStationPlace = directWs != null && directWs.isEmpty() && !directWs.isBroken();
        boolean activeThrowCharge = chargingThrow[idx] && !nearBin && throwHoldTimer[idx] >= THROW_HOLD_DELAY;

        if (p.getHeldItem() != null && !nearBin && (activeThrowCharge || !directStationPlace)) {
            if (!activeThrowCharge) {
                // Classic short straight aim line for quick tap-throws (+ green lock-on if lined up with a machine)
                WorkStation quickWs = controller.predictQuickThrowStation(p);
                Color dotCol = (quickWs != null)
                        ? new Color(0.22f, 1.0f, 0.52f, 0.85f)
                        : new Color(1f, 1f, 1f, 0.55f);
                batch.setColor(dotCol);
                for (int step = 15; step <= 85; step += 15) {
                    float ax = (float) (p.getX() + p.getThrowDx() * step);
                    float ay = (float) (p.getY() + p.getThrowDy() * step);
                    batch.draw(assets.whitePixel, ax - 2, V_HEIGHT - ay - 2, 5, 5);
                }
                if (quickWs != null) {
                    drawSelectionCorners((float) quickWs.getX() - 4f, (float) quickWs.getY() - 4f, 92f, 80f, Color.GREEN);
                }
            } else {
                // Clean single curved 2.5D flight arc while holding to charge (first path only!)
                GameController.ThrowPreview preview = controller.predictThrowTrajectory(p, throwCharge[idx]);
                boolean lockedStation = (preview.caughtStation != null);
                Color arcCol = lockedStation
                        ? new Color(0.22f, 1.0f, 0.52f, 0.94f)
                        : new Color(1f, Math.max(0.22f, 1f - throwCharge[idx] * 0.68f), 0.18f, 0.88f);

                int totalPts = preview.points.size();
                for (int k = 0; k < totalPts; k++) {
                    GameController.ThrowPoint pt = preview.points.get(k);
                    float fade = 1f - 0.35f * (k / (float) Math.max(1, totalPts));
                    float liftY = pt.y - pt.z;
                    batch.setColor(arcCol.r, arcCol.g, arcCol.b, arcCol.a * fade);
                    batch.draw(assets.whitePixel, pt.x - 2.5f, V_HEIGHT - liftY - 2.5f, 5f, 5f);
                }

                if (lockedStation) {
                    WorkStation ws = preview.caughtStation;
                    drawSelectionCorners((float) ws.getX() - 4f, (float) ws.getY() - 4f, 92f, 80f, Color.GREEN);
                }
            }
            batch.setColor(Color.WHITE);
        }

        Direction avatarDir = victoryCelebrationActive ? Direction.DOWN : p.getFacing();
        float animCycle = victoryCelebrationActive ? menuAnimTick * 1.4f : (float) p.getWalkCycle();

        // Render held item behind the operator when facing away (UP)
        if (p.getHeldItem() != null && avatarDir == Direction.UP) {
            drawWasteItem(p.getHeldItem());
        }

        drawPlayerAvatar(p, (float) p.getX(), (float) p.getY(), 1.0f, animCycle, avatarDir, celebJump);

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

        if (p.getHeldItem() != null && avatarDir != Direction.UP) {
            drawWasteItem(p.getHeldItem());
        }

        // Crisp P1 / P2 overhead tag in Co-Op mode
        if (controller.isCoopMode()) {
            float tagY = (float) p.getY() - (activeThrowCharge ? 62f : 48f) - celebJump;
            Color tagCol = (idx == 0) ? Color.CYAN : Color.ORANGE;
            drawBox((float) p.getX() - 12f, tagY - 7f, 24f, 14f, new Color(0.06f, 0.10f, 0.14f, 0.85f), tagCol);
            drawCenteredText(assets.fontSmall, idx == 0 ? "P1" : "P2", (float) p.getX(), tagY, tagCol);
        }

        if (activeThrowCharge && p.getHeldItem() != null) {
            float barX = (float) p.getX() - 28;
            float barY = (float) p.getY() - 48;
            drawBox(barX, barY, 56, 8, Color.BLACK, Color.WHITE);
            Color chargeCol = new Color(1f, Math.max(0f, 1f - throwCharge[idx] * 0.85f), 0.1f, 1f);
            batch.setColor(chargeCol);
            batch.draw(assets.whitePixel, barX + 1, V_HEIGHT - barY - 7, 54 * throwCharge[idx], 6);
            batch.setColor(Color.WHITE);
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

        // 1. Compact Top-Left Currency Badge (counts up live as victory coins magnetize in!)
        int shownCredits = victoryCelebrationActive ? victoryDisplayedCredits : p.getCredits();
        float popRatio = Math.min(1f, coinHudPopTimer / 0.14f);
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

        // 2. Top-Center Facility Name, Quota & 5:00 Timer Stage Pill (strictly fitted between Balance & SHOP)
        int speedSt = controller.getTimerSpeedStage();
        float minPillX = 12f + balW + 8f;
        float maxPillW = (btnHudShop.x - 8f) - minPillX;
        String shiftLabel = lvl.getTitle() + " | Haul: " + controller.getTransportedTrash() + "/" + lvl.getTrashQuota()
                + " | " + controller.getFormattedTimeRemaining() + " (Spd x" + speedSt + ")";
        glyphLayout.setText(assets.fontSmall, shiftLabel);
        if (glyphLayout.width + 18f > maxPillW) {
            shiftLabel = lvl.getTitle() + " | " + controller.getTransportedTrash() + "/" + lvl.getTrashQuota()
                    + " | " + controller.getFormattedTimeRemaining() + " (x" + speedSt + ")";
            glyphLayout.setText(assets.fontSmall, shiftLabel);
        }
        float pillW = Math.min(maxPillW, Math.max(260f, glyphLayout.width + 20f));
        float pillX = minPillX + (maxPillW - pillW) / 2f;
        Color timerBorder = speedSt >= 4 ? Color.RED : (speedSt == 3 ? Color.ORANGE : getStageAccentColor());
        drawHudPanel(pillX, 10, pillW, 30, new Color(0.1f, 0.14f, 0.20f, 0.94f), timerBorder);
        drawCenteredText(assets.fontSmall, shiftLabel, pillX + pillW / 2f, 25, Color.WHITE);

        if (toastTimer > 0) {
            float alpha = Math.min(1f, toastTimer / 35f);
            glyphLayout.setText(assets.fontSmall, controller.getLastFeedback());
            float toastW = Math.max(380f, Math.min(680f, glyphLayout.width + 28f));
            drawArcadePanel(450f - toastW / 2f, 44, toastW, 20, new Color(0.08f, 0.11f, 0.14f, 0.85f * alpha), new Color(1f, 1f, 1f, 0.4f * alpha));
            drawCenteredText(assets.fontSmall, controller.getLastFeedback(), 450, 54, new Color(1f, 0.95f, 0.6f, alpha));
        }

        // 3. Top-Right Action Buttons (SHOP separated from Currency!)
        drawArcadeButton(btnHudShop,      "SHOP",      new Color(0.88f, 0.55f, 0.10f, 0.95f));
        drawArcadeButton(btnHudSaves,     "SAVES",     new Color(0.18f, 0.72f, 0.45f, 0.95f));
        drawArcadeButton(btnHudCustomize, "CUSTOMIZE", new Color(0.20f, 0.55f, 0.82f, 0.95f));
        drawArcadeButton(btnHudOptions,   "OPTIONS",   new Color(0.55f, 0.27f, 0.68f, 0.95f));
        drawArcadeButton(btnHudPause,     "PAUSE",     new Color(0.30f, 0.36f, 0.42f, 0.95f));

        // 3.5 Left-Side Digital CleanerBot Interface (Unlocked at Lv.1+)
        if (controller.getCleanerBot().getLevel() > 0) {
            drawBotControlHud();
        }

        // 4. Bottom-Left Score & Streak (auto-widens for 5+ digit scores)
        String scoreTxt = String.valueOf(p.getScore());
        glyphLayout.setText(assets.fontLarge, scoreTxt);
        float scoreW = Math.max(74f, glyphLayout.width + 20f);
        drawHudPanel(14, 448, scoreW, 58, new Color(0.95f, 0.76f, 0.12f, 1f), new Color(0.45f, 0.30f, 0.02f, 1f));
        drawCenteredText(assets.fontLarge, scoreTxt, 14f + scoreW / 2f, 477, Color.BLACK);

        if (p.getStreakMeter().getValue() > 0) {
            float streakX = 14f + scoreW + 8f;
            drawHudPanel(streakX, 468, 98, 28, new Color(0.18f, 0.82f, 0.44f, 0.95f), Color.WHITE);
            drawCenteredText(assets.fontSmall, "STREAK x" + p.getStreakMeter().getValue(), streakX + 49f, 482, Color.BLACK);
        }

        // 5. Bottom-Right Compliance HP
        int comp = p.getComplianceMeter().getValue();
        Color gaugeCol = comp > 50 ? new Color(0.18f, 0.82f, 0.44f, 1f) : (comp > 25 ? Color.ORANGE : Color.RED);
        drawHudPanel(762, 452, 124, 54, new Color(0.12f, 0.16f, 0.20f, 0.94f), Color.LIGHT_GRAY);
        drawSpriteProgressBar(772, 483, 104, 13, comp / 100f, gaugeCol);
        drawCenteredText(assets.fontMedium, "HP: " + comp + "%", 824, 467, Color.WHITE);
    }

    private void renderMinigameOverlay() {
        if (activeMinigameStation == null) return;
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.65f), Color.CLEAR);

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

                drawArcadePanel(250, 225, 400, 36, Color.BLACK, Color.WHITE);
                drawBox(394, 228, 112, 30, new Color(0.18f, 0.82f, 0.42f, 0.65f), Color.GREEN);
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
                    drawArcadePanel(rx + 20, 195, 60, 115, Color.BLACK, Color.WHITE);
                    float hRatio = plasmaHeat[i];
                    Color rodCol = hRatio <= 0.25f ? Color.GREEN : (hRatio <= 0.6f ? Color.ORANGE : Color.RED);
                    float barH = 107 * hRatio;
                    drawBox(rx + 24, 306 - barH, 52, barH, rodCol, Color.CLEAR);
                    drawArcadeButton(new Rectangle(rx, 325, 100, 42), "COOL ROD " + (i + 1), new Color(0.15f, 0.72f, 0.58f, 1f));
                }
            }
        }
    }

    private Color getStageTint(boolean altTile) {
        int lvl = (controller.getCurrentLevel().getLevelNumber() - 1) % 5 + 1;
        return switch (lvl) {
            case 1 -> altTile ? new Color(0.82f, 1.0f, 0.88f, 1f) : new Color(0.75f, 0.94f, 0.82f, 1f);
            case 2 -> altTile ? new Color(1.0f, 0.88f, 0.72f, 1f) : new Color(0.94f, 0.82f, 0.66f, 1f);
            case 3 -> altTile ? new Color(0.68f, 0.85f, 1.0f, 1f) : new Color(0.60f, 0.78f, 0.96f, 1f);
            case 4 -> altTile ? new Color(0.68f, 0.98f, 0.96f, 1f) : new Color(0.60f, 0.90f, 0.88f, 1f);
            default -> altTile ? new Color(1.0f, 0.72f, 0.78f, 1f) : new Color(0.92f, 0.64f, 0.70f, 1f);
        };
    }

    private Color getStageAccentColor() {
        return switch ((controller.getCurrentLevel().getLevelNumber() - 1) % 5 + 1) {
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
                prevPlayerDashing[i] = dashing;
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
                    } else if (ws.isBroken() && Math.random() < 0.25) {
                        fxParticles.add(new FxParticle(
                                (float) ws.getX() + 42f + (float) ((Math.random() - 0.5) * 24.0),
                                (float) ws.getY() + 32f,
                                (float) ((Math.random() - 0.5) * 70.0),
                                -40f - (float) (Math.random() * 50.0),
                                240f, 0.35f, 12f, ParticleKind.SPARK));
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

            // 5. Incinerator ambient embers
            emberEmitTimer -= dt;
            if (emberEmitTimer <= 0f) {
                emberEmitTimer = 0.11f;
                float cx = controller.getBeltEndX() + 24f + (float) ((Math.random() - 0.5) * 28.0);
                float cy = controller.getBeltEndY() + 26f + (float) ((Math.random() - 0.5) * 10.0);
                fxParticles.add(new FxParticle(
                        cx, cy,
                        (float) ((Math.random() - 0.5) * 26.0),
                        -28f - (float) (Math.random() * 34.0),
                        -12f, 0.55f + (float) (Math.random() * 0.35f),
                        10f + (float) (Math.random() * 6f), ParticleKind.BURN));
            }
        }

        Iterator<FxParticle> it = fxParticles.iterator();
        while (it.hasNext()) {
            FxParticle p = it.next();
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
            float alpha = Math.min(1f, (1f - prog) * 1.45f);

            com.badlogic.gdx.graphics.g2d.TextureRegion[] frames = switch (p.kind) {
                case BURN      -> assets.burnFrames;
                case SPLASH    -> assets.splashFrames;
                case GREASE    -> assets.greaseFrames;
                case DUST      -> assets.dustFrames;
                case DASH_WIND -> assets.dashTrailFrames;
                default        -> assets.sparkFrames;
            };
            if (frames == null || frames.length == 0) continue;
            int fIdx = (int) (prog * frames.length);
            float scaleMul = (p.kind == ParticleKind.BURN || p.kind == ParticleKind.SPLASH || p.kind == ParticleKind.DUST)
                    ? (0.85f + 0.35f * prog)
                    : (p.kind == ParticleKind.DASH_WIND ? (0.95f + 0.25f * prog) : (1.0f - 0.25f * prog));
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

    private void drawConveyorAndIncinerator() {
        int sx = controller.getBeltStartX();
        int sy = controller.getBeltStartY();
        int ex = controller.getBeltEndX();
        int ey = controller.getBeltEndY();

        boolean horizontal = Math.abs(ex - sx) >= Math.abs(ey - sy);
        float scrollFrac = beltAnimOffset / 24f;
        if (horizontal) {
            int minX = Math.min(sx, ex);
            int maxX = Math.max(sx, ex);
            int bw = (maxX - minX) + 48;
            int by = sy - 8;

            drawArcadePanel(minX - 6, by - 4, bw + 12, 62, new Color(0.20f, 0.24f, 0.28f, 1f), getStageAccentColor());

            int dir = (ex >= sx) ? 1 : -1;
            Texture beltTex = assets.beltHorizontalTexture;
            float tileW = Math.max(8f, 54f * beltTex.getWidth() / Math.max(1f, beltTex.getHeight()));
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

            drawArcadePanel(bx - 4, minY - 6, 62, bh + 12, new Color(0.20f, 0.24f, 0.28f, 1f), getStageAccentColor());

            int dir = (ey >= sy) ? 1 : -1;
            Texture beltTex = assets.beltVerticalTexture;
            float tileH = Math.max(8f, 54f * beltTex.getHeight() / Math.max(1f, beltTex.getWidth()));
            float repeats = bh / tileH;
            float v0 = (dir > 0) ? (repeats - scrollFrac) : -scrollFrac;
            float v1 = (dir > 0) ? -scrollFrac : (repeats - scrollFrac);
            batch.setColor(Color.WHITE);
            batch.draw(beltTex, bx, V_HEIGHT - (minY + bh), 54, bh, 0f, v0, 1f, v1);
        }

        float incX = ex - 14;
        float incY = ey - 10;
        batch.setColor(Color.WHITE);
        batch.draw(assets.incineratorTexture, incX, V_HEIGHT - incY - 68);

        float flicker1 = (float) (Math.sin(menuAnimTick * 1.8f) * 4f);
        float flicker2 = (float) (Math.cos(menuAnimTick * 2.5f) * 3f);
        drawBox(incX + 20, incY + 24 - flicker1, 36, 26 + flicker1, new Color(0.92f, 0.25f, 0.12f, 0.95f), Color.CLEAR);
        drawBox(incX + 26, incY + 28 - flicker2, 24, 20 + flicker2, new Color(0.98f, 0.62f, 0.10f, 0.95f), Color.CLEAR);
        drawBox(incX + 31, incY + 34, 14, 13, new Color(1f, 0.95f, 0.4f, 1f), Color.CLEAR);

        for (int gx = 20; gx <= 54; gx += 11) {
            drawBox(incX + gx, incY + 18, 3, 34, new Color(0.12f, 0.14f, 0.16f, 0.85f), Color.CLEAR);
        }

        for (WasteItem item : controller.getBeltItems()) {
            drawWasteItem(item);
        }
    }

    private void drawIncineratorRoofVents() {
        int sx = controller.getBeltStartX();
        int sy = controller.getBeltStartY();
        int ex = controller.getBeltEndX();
        int ey = controller.getBeltEndY();
        float incX = ex - 14;
        float incY = ey - 10;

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

        float pipeCenterX = sx + 23;
        float nozzleBottomY = Math.max(18, sy - 22);
        drawBox(pipeCenterX - 20, sy + 6, 40, 12, new Color(0f, 0f, 0f, 0.38f), Color.CLEAR);

        if (nozzleBottomY > 14) {
            Texture pipeTex = assets.intakePipeTexture;
            float pipeTileH = Math.max(8f, 40f * pipeTex.getHeight() / Math.max(1f, pipeTex.getWidth()));
            drawTiledPipeVertical(pipeTex, pipeCenterX - 20f, 0f, 40f, nozzleBottomY - 12f, pipeTileH);
        }

        drawSpriteTopDown(assets.intakeNozzleTexture, pipeCenterX - 26f, nozzleBottomY - 18f, 52f, 20f, Color.WHITE, false);
    }

    private void drawTiledPipeVertical(Texture tex, float topDownX, float topDownY, float w, float h, float tileH) {
        if (h <= 0f) return;
        float gdxY = V_HEIGHT - topDownY - h;
        float repeats = h / Math.max(1f, tileH);
        batch.setColor(Color.WHITE);
        // Anchored to bottom seam (v=1) so collars always align cleanly with the nozzle/incinerator
        batch.draw(tex, topDownX, gdxY, w, h, 0f, 1f, 1f, 1f - repeats);
    }

    private void drawWorkStationsAndForklift() {
        WorkStation nearestWs1 = controller.getNearbyStation(controller.getPlayer(), 92);
        WorkStation nearestWs2 = controller.isCoopMode()
                ? controller.getNearbyStation(controller.getPlayer2(), 92)
                : null;

        for (WorkStation ws : controller.getStations()) {
            float sx = (float) ws.getX();
            float sy = (float) ws.getY();
            boolean running = ws.getStoredItem() != null && !ws.isFinished() && !ws.isBroken();
            float shake = running ? (float) (Math.sin(menuAnimTick * 3.0f) * 1.8f) : 0f;

            if (ws == nearestWs1 || ws == nearestWs2) {
                Color hl = ws.isBroken() ? Color.RED : (ws == nearestWs1 ? Color.CYAN : Color.ORANGE);
                drawBox(sx - 3, sy - 3, 90, 78, hl, Color.WHITE);
            }

            float hpRatio = ws.getHealth() / 100f;
            batch.setColor(1f, 0.45f + 0.55f * hpRatio, 0.45f + 0.55f * hpRatio, 1f);
            batch.draw(assets.getStationSprite(ws.getType()), sx + shake, V_HEIGHT - sy - 72);
            batch.setColor(Color.WHITE);

            if (ws.getHealth() < 100) {
                drawBox(sx + 8, sy + 64, 68, 5, Color.BLACK, Color.WHITE);
                Color hpCol = ws.isBroken() ? Color.RED : (ws.getHealth() > 50 ? Color.ORANGE : Color.SCARLET);
                batch.setColor(hpCol);
                batch.draw(assets.whitePixel, sx + 9, V_HEIGHT - (sy + 68), 66 * hpRatio, 3);
                batch.setColor(Color.WHITE);
            }

            if (ws.isBroken()) {
                float sparkX = (float) ((Math.random() - 0.5) * 26f);
                drawBox(sx + 34 + sparkX, sy + 28, 12, 12, Color.RED, Color.YELLOW);
                drawCenteredText(assets.fontSmall, "BROKEN!", sx + 42, sy + 42, Color.RED);
            } else if (running) {
                switch (ws.getType()) {
                    case WASHER -> {
                        // Aqua splash sprite particles are emitted continuously by updateFxParticles()
                    }
                    case DISMANTLER -> {
                        // Metallic spark sprite particles are emitted continuously by updateFxParticles()
                    }
                    case NEUTRALIZER -> {
                        float pulse = 0.35f + (float) Math.abs(Math.sin(menuAnimTick * 1.4f)) * 0.45f;
                        drawBox(sx + 20, sy + 18, 44, 36, new Color(0.1f, 1f, 0.6f, pulse), Color.CLEAR);
                    }
                }
            }

            if (ws.getStoredItem() != null) {
                ws.getStoredItem().setPosition(sx + 19 + shake, sy + 16);
                drawWasteItem(ws.getStoredItem());
                drawBox(sx + 7, sy - 12, 70, 7, Color.BLACK, Color.WHITE);
                Color barCol = ws.isWrongItemProcessing() ? Color.RED : (ws.isFinished() ? Color.GREEN : Color.YELLOW);
                batch.setColor(barCol);
                batch.draw(assets.whitePixel, sx + 8, V_HEIGHT - (sy - 6), 68 * ws.getProgressRatio(), 5);
                batch.setColor(Color.WHITE);
            }
        }

        // Draw Large Side-Profile Forklift (138x102) + Sleeping/Active Human Operator Seated Inside Cab!
        float fx = controller.getForkliftX() - 18;
        float fy = controller.getForkliftY() - 24;
        boolean busy = controller.isForkliftBusy();
        boolean nearFk = controller.isNearForklift(controller.getPlayer(), 96)
                || (controller.isCoopMode() && controller.isNearForklift(controller.getPlayer2(), 96));
        if (!busy && nearFk) {
            drawBox(fx + 4, fy + 6, 130, 92, new Color(1f, 0.85f, 0.1f, 0.35f), Color.GOLD);
        }

        float vehicleBob = busy ? (float) (Math.sin(menuAnimTick * 2.4f) * 1.5f) : 0f;
        float driverBob  = busy ? vehicleBob : (float) (Math.sin(menuAnimTick * 0.45f) * 1.5f);
        boolean flipX = controller.isForkliftFacingLeft();

        float npcX = flipX ? (fx + 84) : (fx + 54);
        float npcY = fy + 48 + driverBob + (busy ? 0f : 3f); // Only the sleeping driver breathes while parked!
        float steerBob = busy ? (float) (Math.cos(menuAnimTick * 2.6f) * 2.0f) : 0f;
        Color skin = new Color(0.92f, 0.72f, 0.54f, 1f);
        Color hatCol = new Color(0.98f, 0.78f, 0.12f, 1f);

        drawBox(npcX - 16, npcY - 6, 32, 20, new Color(0.18f, 0.52f, 0.82f, 1f), Color.BLACK);
        drawBox(npcX - 11, npcY - 6, 5, 20, Color.YELLOW, Color.BLACK);
        drawBox(npcX + 6, npcY - 6, 5, 20, Color.YELLOW, Color.BLACK);

        drawBox(npcX - 14, npcY - 26, 28, 22, skin, Color.BLACK);

        float eyeShift = flipX ? -4.0f : 4.0f;
        if (busy) {
            // Wide-awake eyes steering the forklift
            drawBox(npcX - 8 + eyeShift, npcY - 18, 5, 5, Color.WHITE, Color.BLACK);
            drawBox(npcX + 3 + eyeShift, npcY - 18, 5, 5, Color.WHITE, Color.BLACK);
            drawBox(npcX - 5.5f + eyeShift, npcY - 17, 2.5f, 3, Color.BLACK, Color.BLACK);
            drawBox(npcX + 3.0f + eyeShift, npcY - 17, 2.5f, 3, Color.BLACK, Color.BLACK);
        } else {
            // Closed sleeping eyelids (- -) while parked!
            drawBox(npcX - 8 + eyeShift, npcY - 15, 6, 2, Color.BLACK, Color.BLACK);
            drawBox(npcX + 2 + eyeShift, npcY - 15, 6, 2, Color.BLACK, Color.BLACK);
        }

        drawBox(npcX - 15, npcY - 35, 30, 10, hatCol, Color.BLACK);
        drawBox(npcX - 18, npcY - 26, 36, 4, hatCol, Color.BLACK);

        float handReachX = flipX ? -18 : 10;
        drawBox(npcX + handReachX, npcY - 4 + steerBob, 9, 9, skin, Color.BLACK);

        Texture fkTex = assets.forkliftTexture;
        batch.setColor(Color.WHITE);
        batch.draw(fkTex, fx, V_HEIGHT - (fy + vehicleBob) - 102,
                138, 102,
                0, 0, fkTex.getWidth(), fkTex.getHeight(), flipX, false);

        // Floating "Zzz" Sleep Bubbles Above the Forklift Driver When Idle!
        if (!busy) {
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

    private void drawBays() {
        StorageBay nearest1 = controller.getNearbyBay(controller.getPlayer(), 96);
        StorageBay nearest2 = controller.isCoopMode()
                ? controller.getNearbyBay(controller.getPlayer2(), 96)
                : null;
        for (StorageBay bay : controller.getBays()) {
            if (bay.isBeingHauled()) continue;

            if (bay == nearest1 || bay == nearest2) {
                drawBox(bay.getX() - 3, bay.getY() - 3, 94, 78, Color.GREEN, Color.WHITE);
            }
            batch.setColor(Color.WHITE);
            batch.draw(
                    assets.getBaySprite(bay.getType(), bay.getFillLevel(), bay.getCapacity()),
                    bay.getX(),
                    V_HEIGHT - bay.getY() - 72
            );

            int cap = Math.max(1, bay.getCapacity());
            float barX = bay.getX() + 8f;
            float barY = bay.getY() + 63f;
            float barW = 72f;
            drawBox(barX, barY, barW, 6f, new Color(0.06f, 0.08f, 0.10f, 0.90f), Color.BLACK);

            Color fillCol = bay.isFull() ? Color.RED : (bay.isReadyToHaul() ? Color.GREEN : Color.YELLOW);
            if (cap <= 12) {
                float gap = 1.5f;
                float pipW = (barW - gap * (cap - 1)) / cap;
                for (int i = 0; i < cap; i++) {
                    if (i < bay.getFillLevel()) {
                        drawBox(barX + i * (pipW + gap), barY, pipW, 6f, fillCol, Color.CLEAR);
                    }
                }
            } else {
                float ratio = Math.min(1f, (float) bay.getFillLevel() / cap);
                if (ratio > 0f) {
                    drawBox(barX, barY, barW * ratio, 6f, fillCol, Color.CLEAR);
                }
                batch.setColor(0f, 0f, 0f, 0.45f);
                for (int i = 2; i < cap; i += 2) {
                    batch.draw(assets.whitePixel, barX + (barW * i / cap), V_HEIGHT - barY - 6f, 1f, 6f);
                }
            }
            if (cap > bay.getBaseCapacity()) {
                float markX = barX + (barW * bay.getBaseCapacity() / cap);
                batch.setColor(Color.WHITE);
                batch.draw(assets.whitePixel, markX, V_HEIGHT - barY - 7f, 1.5f, 8f);
            }
            batch.setColor(Color.WHITE);
        }
    }

    private void drawProximityIndicators() {
        Player p1 = controller.getPlayer();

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
            String tag = nearWs.getType().getLabel() + " (HP:" + nearWs.getHealth() + "%) " + action;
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
        double bestFloorDist = 95;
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
        double bestBeltDist = 92;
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

        Texture itemTex = assets.getItemSprite(item.getDisplayTag());
        batch.setColor(Color.WHITE);
        batch.draw(itemTex,
                ix, V_HEIGHT - drawY - 46f,
                23f, 23f,
                46f, 46f,
                1f, 1f,
                item.getRotation(),
                0, 0, itemTex.getWidth(), itemTex.getHeight(),
                false, false);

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
        CleanerBot bot = controller.getCleanerBot();
        float bob = (float) (Math.sin(animTick) * 2.5f * scale) - jumpHeight;
        float treadShift = (float) (Math.cos(animTick * 1.5f) * 3.0f * scale);

        drawBox(bx - 18 * scale, by + 13 * scale, 36 * scale, 8 * scale, new Color(0f, 0f, 0f, 0.45f), Color.CLEAR);
        drawBox(bx - 16 * scale, by + 6 * scale + treadShift, 9 * scale, 10 * scale, Color.DARK_GRAY, Color.BLACK);
        drawBox(bx + 7 * scale, by + 6 * scale - treadShift, 9 * scale, 10 * scale, Color.DARK_GRAY, Color.BLACK);

        Color chassisCol = bot.getLevel() >= 7 ? new Color(0.95f, 0.75f, 0.18f, 1f)
                : (bot.getLevel() >= 3 ? new Color(0.18f, 0.85f, 0.65f, 1f) : new Color(0.2f, 0.65f, 0.95f, 1f));
        drawBox(bx - 16 * scale, by - 10 * scale + bob, 32 * scale, 20 * scale, chassisCol, Color.BLACK);
        drawBox(bx - 6 * scale, by - 4 * scale + bob, 12 * scale, 8 * scale, Color.YELLOW, Color.BLACK);

        float clawX = (float) (bot.getFacingDx() * 10 * scale);
        float clawY = (float) (bot.getFacingDy() * 6 * scale);
        drawBox(bx - 21 * scale + clawX, by - 4 * scale + clawY + bob, 7 * scale, 8 * scale, Color.LIGHT_GRAY, Color.BLACK);
        drawBox(bx + 14 * scale + clawX, by - 4 * scale + clawY + bob, 7 * scale, 8 * scale, Color.LIGHT_GRAY, Color.BLACK);

        drawBox(bx - 13 * scale, by - 24 * scale + bob, 26 * scale, 15 * scale, chassisCol, Color.BLACK);
        drawBox(bx - 10 * scale, by - 20 * scale + bob, 20 * scale, 8 * scale, new Color(0.08f, 0.12f, 0.16f, 1f), Color.BLACK);
        Color ledCol = (bot.getLevel() >= 5) ? Color.CYAN : Color.GREEN;
        drawBox(bx - 6 * scale, by - 18 * scale + bob, 4 * scale, 4 * scale, ledCol, ledCol);
        drawBox(bx + 2 * scale, by - 18 * scale + bob, 4 * scale, 4 * scale, ledCol, ledCol);

        drawBox(bx - 1 * scale, by - 32 * scale + bob, 3 * scale, 8 * scale, Color.LIGHT_GRAY, Color.BLACK);
        Color beacon = ((int) (animTick * 2) % 2 == 0) ? Color.RED : Color.YELLOW;
        drawBox(bx - 3 * scale, by - 36 * scale + bob, 7 * scale, 5 * scale, beacon, Color.BLACK);
    }

    private void drawPlayerAvatar(float px, float py, float scale, float cycleTick, Direction renderFacing, float jumpHeight) {
        drawPlayerAvatar(controller.getPlayer(), px, py, scale, cycleTick, renderFacing, jumpHeight);
    }

    private void drawPlayerAvatar(Player p, float px, float py, float scale, float cycleTick, Direction renderFacing, float jumpHeight) {
        OperatorCosmetics cos = p.getCosmetics();
        boolean female = cos.isFemale();
        int hairStyle = cos.getHairStyleIndex();
        int hatStyle = cos.getHatStyleIndex();
        int suitStyle = cos.getSuitStyleIndex();
        boolean wearingFullHat = (hatStyle <= 3); // Hardhat, Cap, Beanie, Bucket cover top crown
        boolean sideView = (renderFacing == Direction.LEFT || renderFacing == Direction.RIGHT);
        boolean facingRight = (renderFacing == Direction.RIGHT);
        float faceDirX = renderFacing.getDx();

        Color skin = toGdxColor(cos.getSkinColor());
        Color skinShade = new Color(skin.r * 0.80f, skin.g * 0.78f, skin.b * 0.78f, 1f);
        Color suit = toGdxColor(cos.getSuitColor());
        Color suitDark = new Color(suit.r * 0.72f, suit.g * 0.72f, suit.b * 0.72f, 1f);
        Color suitLight = new Color(Math.min(1f, suit.r + 0.16f), Math.min(1f, suit.g + 0.16f), Math.min(1f, suit.b + 0.16f), 1f);
        Color hair = toGdxColor(cos.getHairColor());
        Color hairDark = new Color(hair.r * 0.72f, hair.g * 0.72f, hair.b * 0.72f, 1f);
        Color eyeCol = toGdxColor(cos.getEyeColor());

        boolean activelyWalking = (cycleTick > 0.01f);
        float idleBreath = (float) (Math.sin(p.getIdleCycle() + menuAnimTick * 0.4f) * 1.8f * scale);
        float bob = activelyWalking
                ? (float) (Math.abs(Math.sin(cycleTick)) * 3.0f * scale) - jumpHeight
                : idleBreath - jumpHeight;
        float legSwing = activelyWalking ? (float) (Math.sin(cycleTick) * 4.0f * scale) : 0f;
        float hairSway = (float) (Math.sin(cycleTick * 0.7f + menuAnimTick * 0.35f) * 1.4f * scale);

        float headW = 26 * scale;
        float headHalf = headW / 2f;
        float headLeft = px - headHalf;

        // 1. Ground Shadow
        drawBox(px - 17 * scale, py + 15 * scale, 34 * scale, 8 * scale, new Color(0f, 0f, 0f, 0.45f), Color.CLEAR);

        // 2. Back Hair Layer (Long / Ponytail behind body)
        if (hairStyle == 4 && renderFacing != Direction.UP) { // Long Flowing
            float longTop = wearingFullHat ? (py - 20.5f * scale) : (py - 28.5f * scale);
            float longBottom = py + 9.5f * scale;
            if (!sideView) {
                drawBox(px - 15.5f * scale + hairSway * 0.25f, longTop + bob, 31 * scale, longBottom - longTop, hairDark, Color.BLACK);
            } else {
                float upperBackX = facingRight ? (px - 15.5f * scale) : (px - 2.0f * scale);
                float lowerBackX = facingRight ? (px - 17.0f * scale) : (px - 2.0f * scale);
                float splitY = py - 18.0f * scale;
                if (longTop < splitY) {
                    drawBox(upperBackX, longTop + bob, 17.5f * scale, (splitY - longTop) + 2.0f * scale, hairDark, Color.BLACK);
                }
                drawBox(lowerBackX + hairSway * 0.35f, Math.max(longTop, splitY) + bob,
                        19.0f * scale, longBottom - Math.max(longTop, splitY), hairDark, Color.BLACK);
            }
        } else if (hairStyle == 3 && renderFacing != Direction.UP) { // Ponytail behind head
            float ptX = (renderFacing == Direction.LEFT) ? (px + 10 * scale)
                    : (facingRight ? (px - 18.5f * scale) : (px + 8.5f * scale));
            drawBox(ptX + hairSway * 0.6f, py - 20 * scale + bob, 8.5f * scale, 15.5f * scale, hairDark, Color.BLACK);
            if (sideView) {
                float tieX = (renderFacing == Direction.LEFT) ? (px + 9.5f * scale) : (px - 13.5f * scale);
                drawBox(tieX, py - 19 * scale + bob, 4 * scale, 5 * scale, Color.RED, Color.BLACK);
            }
        }

        // 3. Boots / Legs
        float bootW = female ? 8.5f * scale : 9.5f * scale;
        float bootSpread = female ? 10.5f * scale : 11.5f * scale;
        drawBox(px - bootSpread, py + 12 * scale + legSwing - jumpHeight * 0.5f, bootW, 7 * scale, Color.DARK_GRAY, Color.BLACK);
        drawBox(px + bootSpread - bootW, py + 12 * scale - legSwing - jumpHeight * 0.5f, bootW, 7 * scale, Color.DARK_GRAY, Color.BLACK);

        // 3.5 Hands (drawn behind torso when facing UP)
        float handX = faceDirX * 11 * scale;
        float handY = (jumpHeight > 1f) ? -14 * scale : (renderFacing.getDy() * 7 * scale);
        float handReach = female ? 15.5f * scale : 17.5f * scale;
        float handSize = female ? 7.5f * scale : 8.2f * scale;
        if (renderFacing == Direction.UP) {
            drawBox(px - handReach + handX, py - 1 * scale + handY + bob - legSwing * 0.5f, handSize, handSize, skin, Color.BLACK);
            drawBox(px + handReach - handSize + handX, py - 1 * scale + handY + bob + legSwing * 0.5f, handSize, handSize, skin, Color.BLACK);
        }

        // 4. Creaseless Two-Pass Body Silhouette + 6 Outfit Variations
        // Pass 1: Continuous outer black outline (zero internal horizontal crease lines)
        // Pass 2: Solid inner torso fill + outfit-specific details
        Color baseFill = (suitStyle == 2) ? new Color(0.18f, 0.21f, 0.25f, 1f) : suit; // Safety Vest wears dark shirt underneath
        Color lowerFill = (suitStyle == 5) ? new Color(0.19f, 0.24f, 0.32f, 1f)       // T-Shirt wears dark denim/work pants
                : (suitStyle == 2 ? new Color(0.14f, 0.16f, 0.20f, 1f) : suitDark);

        if (female) {
            // Pass 1: Outer Silhouette Outline
            drawBox(px - 13 * scale - 1, py - 7 * scale + bob - 1, 26 * scale + 2, 10 * scale + 2, Color.BLACK, Color.CLEAR);
            drawBox(px - 11.5f * scale - 1, py + 2 * scale + bob - 1, 23 * scale + 2, 6 * scale + 2, Color.BLACK, Color.CLEAR);
            drawBox(px - 13.5f * scale - 1, py + 7 * scale + bob - 1, 27 * scale + 2, 8 * scale + 2, Color.BLACK, Color.CLEAR);
            // Pass 2: Seamless Inner Fill
            drawBox(px - 13 * scale, py - 7 * scale + bob, 26 * scale, 10 * scale, baseFill, Color.CLEAR);
            drawBox(px - 11.5f * scale, py + 2 * scale + bob, 23 * scale, 6 * scale, baseFill, Color.CLEAR);
            drawBox(px - 13.5f * scale, py + 7 * scale + bob, 27 * scale, 8 * scale, (suitStyle == 5 ? lowerFill : baseFill), Color.CLEAR);
            if (suitStyle != 5) {
                drawBox(px - 13.5f * scale, py + 12 * scale + bob, 27 * scale, 3 * scale, lowerFill, Color.CLEAR);
            }
        } else {
            // Pass 1: Clean Male V-Taper Outer Outline (Broad shoulders -> smooth taper -> trim waist)
            drawBox(px - 16.5f * scale - 1, py - 8 * scale + bob - 1, 33 * scale + 2, 8 * scale + 2, Color.BLACK, Color.CLEAR);
            drawBox(px - 14.5f * scale - 1, py - 1 * scale + bob - 1, 29 * scale + 2, 8 * scale + 2, Color.BLACK, Color.CLEAR);
            drawBox(px - 12.5f * scale - 1, py + 6 * scale + bob - 1, 25 * scale + 2, 9 * scale + 2, Color.BLACK, Color.CLEAR);
            // Pass 2: Seamless Inner Fill (zero horizontal creases!)
            drawBox(px - 16.5f * scale, py - 8 * scale + bob, 33 * scale, 8 * scale, baseFill, Color.CLEAR);
            drawBox(px - 14.5f * scale, py - 1 * scale + bob, 29 * scale, 8 * scale, baseFill, Color.CLEAR);
            drawBox(px - 12.5f * scale, py + 6 * scale + bob, 25 * scale, 9 * scale, (suitStyle == 5 ? lowerFill : baseFill), Color.CLEAR);
            if (suitStyle != 5) {
                drawBox(px - 12.5f * scale, py + 11.5f * scale + bob, 25 * scale, 3.5f * scale, lowerFill, Color.CLEAR);
            }
        }

        // Outfit-Specific Details (0:Overalls, 1:Work Jacket, 2:Safety Vest, 3:Hoodie, 4:Lab Coat, 5:T-Shirt)
        float waistW = female ? 23 * scale : 25 * scale;
        float waistLeft = px - waistW / 2f;
        float detailShift = faceDirX * (female ? 3.8f : 4.5f) * scale;
        boolean showFrontDetails = (renderFacing != Direction.UP);

        switch (suitStyle) {
            case 0 -> { // Overalls (Hi-Vis Straps + Belt + Directional Buckle)
                Color stripeCol = new Color(0.95f, 0.77f, 0.06f, 1f);
                float strapOff = female ? 8.5f * scale : 10.0f * scale;
                float strapW = female ? 3.8f * scale : 4.2f * scale;
                float strapH = female ? 15.5f * scale : 21.5f * scale;
                float strapY = female ? (py - 7 * scale) : (py - 8 * scale);
                drawBox(px - strapOff, strapY + bob, strapW, strapH, stripeCol, Color.BLACK);
                drawBox(px + strapOff - strapW, strapY + bob, strapW, strapH, stripeCol, Color.BLACK);
                float beltY = female ? (py + 5 * scale) : (py + 6.5f * scale);
                drawBox(waistLeft, beltY + bob, waistW, 3.2f * scale, Color.DARK_GRAY, Color.BLACK);
                if (showFrontDetails) {
                    drawBox(px - 2.6f * scale + detailShift, beltY - 0.5f * scale + bob, 5.2f * scale, 4.2f * scale, Color.GOLD, Color.BLACK);
                }
            }
            case 1 -> { // Work Jacket (Collar, Center Zipper, Non-Overlapping Chest Pocket & Hem Trim)
                Color trim = new Color(0.18f, 0.22f, 0.28f, 1f);
                drawBox(waistLeft, py + 11.5f * scale + bob, waistW, 3.2f * scale, trim, Color.CLEAR);
                if (showFrontDetails) {
                    float zipX = px + detailShift * 0.72f;
                    drawBox(zipX - 1.0f * scale, py - 7.0f * scale + bob, 2.0f * scale, 18.5f * scale, Color.LIGHT_GRAY, Color.BLACK);
                    // Subtle collar flaps hugging the zipper
                    drawBox(zipX - 4.4f * scale, py - 5.2f * scale + bob, 3.2f * scale, 2.2f * scale, suitLight, Color.BLACK);
                    drawBox(zipX + 1.2f * scale, py - 5.2f * scale + bob, 3.2f * scale, 2.2f * scale, suitLight, Color.BLACK);
                    // Left-chest breast pocket anchored cleanly to the right of the zipper on all front/side angles
                    float pockW = (renderFacing == Direction.RIGHT) ? 4.2f * scale : 4.8f * scale;
                    float pockX = zipX + ((renderFacing == Direction.RIGHT) ? 2.2f : 2.6f) * scale;
                    drawBox(pockX, py - 2.0f * scale + bob, pockW, 4.2f * scale, suitDark, Color.BLACK);
                } else {
                    // Back yoke seam
                    drawBox(px - 11 * scale, py - 2.5f * scale + bob, 22 * scale, 2.0f * scale, suitDark, Color.CLEAR);
                }
            }
            case 2 -> { // Safety Vest (Fitted Sleeveless Hi-Vis Vest + Cohesive Front/Back H-Harness)
                float vestW = female ? 21.0f * scale : 24.0f * scale;
                float vestLeft = px - vestW / 2f;
                float vestTop = female ? (py - 7.0f * scale) : (py - 8.0f * scale);
                float vestH = (py + 11.5f * scale) - vestTop;
                Color refl = new Color(0.91f, 0.96f, 0.99f, 1f);
                Color reflEdge = new Color(0.64f, 0.72f, 0.78f, 1f);

                // Fitted vest body (leaves dark shirt sleeves & work pants visible cleanly)
                drawBox(vestLeft, vestTop + bob, vestW, vestH, suit, Color.BLACK);
                drawBox(vestLeft, py + 9.5f * scale + bob, vestW, 2.0f * scale, suitDark, Color.CLEAR);

                // Horizontal reflective waist band (consistent height on all 4 directions)
                float bandY = py + 5.2f * scale;
                drawBox(vestLeft, bandY + bob, vestW, 2.6f * scale, refl, Color.CLEAR);
                drawBox(vestLeft, bandY + 2.6f * scale + bob, vestW, 0.7f * scale, reflEdge, Color.CLEAR);

                if (showFrontDetails) {
                    float zipX = px + detailShift * 0.72f;
                    float strapW = 2.4f * scale;
                    float strapH = (bandY + 2.6f * scale) - vestTop;

                    // Vertical reflective shoulder straps flanking the front zipper
                    float lStrapX = zipX - (female ? 6.2f : 7.0f) * scale;
                    float rStrapX = zipX + (female ? 3.8f : 4.6f) * scale;
                    if (lStrapX >= vestLeft + 0.5f * scale) {
                        drawBox(lStrapX, vestTop + bob, strapW, strapH, refl, Color.CLEAR);
                    }
                    if (rStrapX + strapW <= vestLeft + vestW - 0.5f * scale) {
                        drawBox(rStrapX, vestTop + bob, strapW, strapH, refl, Color.CLEAR);
                    }

                    // V-neck undershirt cutout + front zipper splitting the vest cleanly
                    drawBox(zipX - 3.0f * scale, vestTop + bob, 6.0f * scale, 4.0f * scale, baseFill, Color.CLEAR);
                    drawBox(zipX - 1.8f * scale, vestTop + 3.6f * scale + bob, 3.6f * scale, 2.0f * scale, baseFill, Color.CLEAR);
                    drawBox(zipX - 0.9f * scale, vestTop + bob, 1.8f * scale, vestH, Color.DARK_GRAY, Color.CLEAR);
                } else {
                    // Back View: dark collar dip + classic H-pattern vertical & cross reflective strips
                    drawBox(px - 3.8f * scale, vestTop + bob, 7.6f * scale, 2.0f * scale, baseFill, Color.CLEAR);
                    float strapW = 2.4f * scale;
                    float strapH = (bandY + 2.6f * scale) - vestTop;
                    float lStrapX = px - (female ? 6.4f : 7.2f) * scale;
                    float rStrapX = px + (female ? 4.0f : 4.8f) * scale;
                    drawBox(lStrapX, vestTop + bob, strapW, strapH, refl, Color.CLEAR);
                    drawBox(rStrapX, vestTop + bob, strapW, strapH, refl, Color.CLEAR);
                    // Upper-back reflective cross bar connecting the shoulder straps
                    drawBox(lStrapX, py - 0.8f * scale + bob, (rStrapX + strapW) - lStrapX, 2.2f * scale, refl, Color.CLEAR);
                }
            }
            case 3 -> { // Streetwear Hoodie (Drawstrings, Kangaroo Pocket, Back Hood Fold)
                drawBox(waistLeft, py + 12 * scale + bob, waistW, 3.0f * scale, suitDark, Color.CLEAR);
                if (showFrontDetails) {
                    // White drawstrings
                    drawBox(px - 3.2f * scale + detailShift * 0.7f, py - 6.5f * scale + bob, 1.4f * scale, 6.5f * scale, Color.WHITE, Color.CLEAR);
                    drawBox(px + 1.8f * scale + detailShift * 0.7f, py - 6.5f * scale + bob, 1.4f * scale, 6.5f * scale, Color.WHITE, Color.CLEAR);
                    // Kangaroo pocket
                    float pockW = female ? 14 * scale : 15 * scale;
                    drawBox(px - pockW / 2f + detailShift * 0.45f, py + 4.0f * scale + bob, pockW, 6.5f * scale, suitDark, Color.BLACK);
                } else {
                    // Folded hood resting on upper back
                    drawBox(px - 9.5f * scale, py - 7.5f * scale + bob, 19 * scale, 7.5f * scale, suitLight, Color.BLACK);
                }
            }
            case 4 -> { // Lab / Engineer Coat (Inner Shirt V, Lapels & Buttons)
                if (showFrontDetails) {
                    Color innerShirt = new Color(0.16f, 0.22f, 0.30f, 1f);
                    drawBox(px - 3.6f * scale + detailShift * 0.8f, py - 7.2f * scale + bob, 7.2f * scale, 10.5f * scale, innerShirt, Color.CLEAR);
                    drawBox(px - 5.2f * scale + detailShift * 0.8f, py - 7.2f * scale + bob, 2.2f * scale, 10.0f * scale, suitLight, Color.BLACK);
                    drawBox(px + 3.0f * scale + detailShift * 0.8f, py - 7.2f * scale + bob, 2.2f * scale, 10.0f * scale, suitLight, Color.BLACK);
                    // Coat buttons
                    drawBox(px - 1.1f * scale + detailShift * 0.8f, py + 4.8f * scale + bob, 2.2f * scale, 2.2f * scale, Color.DARK_GRAY, Color.CLEAR);
                    drawBox(px - 1.1f * scale + detailShift * 0.8f, py + 9.2f * scale + bob, 2.2f * scale, 2.2f * scale, Color.DARK_GRAY, Color.CLEAR);
                } else {
                    drawBox(px - 10 * scale, py + 4.0f * scale + bob, 20 * scale, 2.6f * scale, suitDark, Color.BLACK);
                    drawBox(px - 0.8f * scale, py + 6.6f * scale + bob, 1.6f * scale, 7.5f * scale, suitDark, Color.CLEAR);
                }
            }
            case 5 -> { // Casual T-Shirt + Work Pants + Belt
                if (showFrontDetails) {
                    drawBox(px - 5.0f * scale + detailShift * 0.6f, py - 7.2f * scale + bob, 10.0f * scale, 2.4f * scale, suitLight, Color.CLEAR);
                }
                float beltY = female ? (py + 5.8f * scale) : (py + 6.0f * scale);
                drawBox(waistLeft, beltY + bob, waistW, 2.8f * scale, Color.DARK_GRAY, Color.BLACK);
                if (showFrontDetails) {
                    drawBox(px - 2.3f * scale + detailShift, beltY - 0.4f * scale + bob, 4.6f * scale, 3.6f * scale, Color.LIGHT_GRAY, Color.BLACK);
                }
            }
        }

        // 5. Hands (drawn in front of torso when facing DOWN, LEFT, or RIGHT)
        if (renderFacing != Direction.UP) {
            drawBox(px - handReach + handX, py - 1 * scale + handY + bob - legSwing * 0.5f, handSize, handSize, skin, Color.BLACK);
            drawBox(px + handReach - handSize + handX, py - 1 * scale + handY + bob + legSwing * 0.5f, handSize, handSize, skin, Color.BLACK);
        }

        // 6. Neck + Ears (Cleanly uncovered on side views)
        drawBox(px - 4.2f * scale, py - 8 * scale + bob, 8.4f * scale, 4 * scale, skinShade, Color.CLEAR);
        if (!sideView) {
            drawBox(headLeft - 3.2f * scale, py - 17 * scale + bob, 3.8f * scale, 7 * scale, skin, Color.BLACK);
            drawBox(headLeft + headW - 0.6f * scale, py - 17 * scale + bob, 3.8f * scale, 7 * scale, skin, Color.BLACK);
            drawBox(headLeft - 2.2f * scale, py - 15.5f * scale + bob, 1.8f * scale, 4 * scale, skinShade, Color.CLEAR);
            drawBox(headLeft + headW + 0.4f * scale, py - 15.5f * scale + bob, 1.8f * scale, 4 * scale, skinShade, Color.CLEAR);
        } else if (facingRight) {
            drawBox(headLeft - 2.8f * scale, py - 17 * scale + bob, 4.2f * scale, 7 * scale, skin, Color.BLACK);
            drawBox(headLeft - 1.6f * scale, py - 15.5f * scale + bob, 1.8f * scale, 4 * scale, skinShade, Color.CLEAR);
        } else {
            drawBox(headLeft + headW - 1.4f * scale, py - 17 * scale + bob, 4.2f * scale, 7 * scale, skin, Color.BLACK);
            drawBox(headLeft + headW - 0.2f * scale, py - 15.5f * scale + bob, 1.8f * scale, 4 * scale, skinShade, Color.CLEAR);
        }

        // 7. Head (Top tucks snugly underneath full hats so zero bald corners peek out)
        float headTop = wearingFullHat ? (py - 21.5f * scale) : (py - 25.0f * scale);
        float headH = (py - 4.0f * scale) - headTop;
        drawBox(headLeft, headTop + bob, headW, headH, skin, Color.BLACK);
        if (female) {
            drawBox(px - 11 * scale, py - 5 * scale + bob, 22 * scale, 2.5f * scale, skin, Color.CLEAR);
        }

        // 8. Face, Cute Inward-Focused Eyes (with Blinking!), & Facial Features
        if (renderFacing != Direction.UP) {
            float ex = faceDirX * 2.8f * scale;
            float ey = renderFacing.getDy() * 1.1f * scale;
            float eyeY = py - 17.0f * scale + ey + bob;
            float lx = px - 8.6f * scale + ex;
            float rx = px + 3.0f * scale + ex;

            float blinkOffset = (p == controller.getPlayer2()) ? 14.5f : 0f;
            float blinkPhase = (menuAnimTick + blinkOffset) % 36.0f;
            boolean blinking = (blinkPhase > 34.4f);

            if (blinking) {
                drawBox(lx, eyeY + 3.2f * scale, 5.6f * scale, 1.8f * scale, Color.BLACK, Color.CLEAR);
                drawBox(rx, eyeY + 3.2f * scale, 5.6f * scale, 1.8f * scale, Color.BLACK, Color.CLEAR);
                if (female) {
                    drawBox(lx - 2.2f * scale, eyeY + 2.2f * scale, 2.4f * scale, 1.4f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(rx + 5.4f * scale, eyeY + 2.2f * scale, 2.4f * scale, 1.4f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(lx - 2.8f * scale, eyeY + 1.4f * scale, 1.6f * scale, 1.2f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(rx + 6.8f * scale, eyeY + 1.4f * scale, 1.6f * scale, 1.2f * scale, Color.BLACK, Color.CLEAR);
                }
            } else {
                // Big cute chibi eyes angled INWARD (sclera on outer edges, irises hugging center)
                drawBox(lx, eyeY, 5.6f * scale, 6.0f * scale, Color.WHITE, Color.BLACK);
                drawBox(rx, eyeY, 5.6f * scale, 6.0f * scale, Color.WHITE, Color.BLACK);
                drawBox(lx, eyeY, 5.6f * scale, 0.9f * scale, Color.BLACK, Color.CLEAR);
                drawBox(rx, eyeY, 5.6f * scale, 0.9f * scale, Color.BLACK, Color.CLEAR);

                float lIrisX = lx + (facingRight ? 1.5f : (renderFacing == Direction.LEFT ? 1.0f : 1.4f)) * scale;
                float rIrisX = rx + (facingRight ? 0.6f : (renderFacing == Direction.LEFT ? 0.1f : 0.2f)) * scale;
                drawBox(lIrisX, eyeY + 0.8f * scale, 4.0f * scale, 4.9f * scale, eyeCol, Color.CLEAR);
                drawBox(rIrisX, eyeY + 0.8f * scale, 4.0f * scale, 4.9f * scale, eyeCol, Color.CLEAR);

                // Deep expressive pupils hugging slightly inward
                drawBox(lIrisX + 0.9f * scale, eyeY + 1.6f * scale, 2.5f * scale, 3.1f * scale, Color.BLACK, Color.CLEAR);
                drawBox(rIrisX + 0.6f * scale, eyeY + 1.6f * scale, 2.5f * scale, 3.1f * scale, Color.BLACK, Color.CLEAR);

                // Symmetrical inner glossy catchlights (keeps gaze cleanly focused inward)
                drawBox(lIrisX + 2.1f * scale, eyeY + 1.0f * scale, 1.4f * scale, 1.4f * scale, Color.WHITE, Color.CLEAR);
                drawBox(rIrisX + 0.5f * scale, eyeY + 1.0f * scale, 1.4f * scale, 1.4f * scale, Color.WHITE, Color.CLEAR);

                if (female) {
                    // Thicker upper lash line + 2-tier winged eyelashes
                    drawBox(lx - 1.2f * scale, eyeY - 0.8f * scale, 6.8f * scale, 1.6f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(rx,                eyeY - 0.8f * scale, 6.8f * scale, 1.6f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(lx - 2.6f * scale, eyeY - 1.5f * scale, 2.2f * scale, 1.4f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(rx + 6.0f * scale, eyeY - 1.5f * scale, 2.2f * scale, 1.4f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(lx - 2.0f * scale, eyeY + 1.0f * scale, 2.0f * scale, 1.2f * scale, Color.BLACK, Color.CLEAR);
                    drawBox(rx + 5.6f * scale, eyeY + 1.0f * scale, 2.0f * scale, 1.2f * scale, Color.BLACK, Color.CLEAR);
                }
            }

            // Facial Features (0:Clean, 1:Blush, 2:Freckles, 3:Mustache, 4:Full Beard, 5:Bandage, 6:Brows)
            int feat = cos.getFaceFeatureIndex();
            switch (feat) {
                case 1 -> {
                    Color blush = new Color(0.96f, 0.45f, 0.52f, 0.72f);
                    drawBox(px - 10.2f * scale + ex, eyeY + 6.6f * scale, 4.2f * scale, 2.4f * scale, blush, Color.CLEAR);
                    drawBox(px + 6.0f * scale + ex, eyeY + 6.6f * scale, 4.2f * scale, 2.4f * scale, blush, Color.CLEAR);
                }
                case 2 -> {
                    drawBox(px - 9.2f * scale + ex, eyeY + 6.6f * scale, 1.4f * scale, 1.4f * scale, skinShade, Color.CLEAR);
                    drawBox(px - 6.8f * scale + ex, eyeY + 7.6f * scale, 1.4f * scale, 1.4f * scale, skinShade, Color.CLEAR);
                    drawBox(px + 5.8f * scale + ex, eyeY + 7.6f * scale, 1.4f * scale, 1.4f * scale, skinShade, Color.CLEAR);
                    drawBox(px + 8.0f * scale + ex, eyeY + 6.6f * scale, 1.4f * scale, 1.4f * scale, skinShade, Color.CLEAR);
                }
                case 3 -> {
                    drawBox(px - 5.2f * scale + ex, eyeY + 7.8f * scale, 10.4f * scale, 2.8f * scale, hairDark, Color.BLACK);
                }
                case 4 -> {
                    drawBox(px - 11.2f * scale + ex * 0.4f, eyeY + 7.4f * scale, 22.4f * scale, 5.8f * scale, hairDark, Color.BLACK);
                    drawBox(px - 3.8f * scale + ex, eyeY + 8.6f * scale, 7.6f * scale, 1.8f * scale, skinShade, Color.CLEAR);
                }
                case 5 -> {
                    drawBox(px + 4.2f * scale + ex, eyeY + 6.4f * scale, 6.2f * scale, 3.0f * scale, new Color(0.96f, 0.88f, 0.74f, 1f), Color.BLACK);
                    drawBox(px + 6.4f * scale + ex, eyeY + 6.9f * scale, 2.0f * scale, 2.0f * scale, Color.WHITE, Color.CLEAR);
                }
                case 6 -> {
                    drawBox(lx - 0.3f * scale, eyeY - 2.3f * scale, 6.0f * scale, 1.8f * scale, hairDark, Color.CLEAR);
                    drawBox(rx - 0.1f * scale, eyeY - 2.3f * scale, 6.0f * scale, 1.8f * scale, hairDark, Color.CLEAR);
                }
            }
        }

        // 9. Hair Layer (No sudden sideburns on short cuts, clean Middle Part back view, 7 = Bald)
        if (hairStyle != 7) {
            if (renderFacing == Direction.UP) {
                float backTop = wearingFullHat ? (py - 21.5f * scale) : (py - 28.5f * scale);
                if (!wearingFullHat) {
                    if (hairStyle == 1) { // Spiky crown from behind
                        drawBox(px - 10.5f * scale, py - 33 * scale + bob, 5 * scale, 5.5f * scale, hair, Color.BLACK);
                        drawBox(px - 2.8f * scale, py - 35 * scale + bob, 5.6f * scale, 7.5f * scale, hair, Color.BLACK);
                        drawBox(px + 5.5f * scale, py - 33 * scale + bob, 5 * scale, 5.5f * scale, hair, Color.BLACK);
                    } else if (hairStyle == 5) { // Curly afro volume from behind
                        drawBox(px - (headHalf + 3 * scale), py - 33 * scale + bob, headW + 6 * scale, 14 * scale, hair, Color.BLACK);
                        drawBox(px - (headHalf - 1 * scale), py - 36 * scale + bob, headW - 2 * scale, 5 * scale, hair, Color.BLACK);
                    }
                }
                drawBox(headLeft - 0.5f * scale, backTop + bob, headW + 1 * scale, (py - 6.0f * scale) - backTop, hair, Color.BLACK);

                switch (hairStyle) {
                    case 1 -> { // Spiky nape tufts
                        drawBox(px - 10 * scale, py - 8.5f * scale + bob, 4.5f * scale, 4.2f * scale, hairDark, Color.BLACK);
                        drawBox(px - 2.2f * scale, py - 8.5f * scale + bob, 4.5f * scale, 4.8f * scale, hairDark, Color.BLACK);
                        drawBox(px + 5.5f * scale, py - 8.5f * scale + bob, 4.5f * scale, 4.2f * scale, hairDark, Color.BLACK);
                    }
                    case 3 -> { // Ponytail in back
                        drawBox(px - 4 * scale, py - 15 * scale + bob, 8 * scale, 4 * scale, Color.RED, Color.BLACK);
                        drawBox(px - 5 * scale + hairSway * 0.5f, py - 11 * scale + bob, 10 * scale, 14.5f * scale, hairDark, Color.BLACK);
                    }
                    case 4 -> { // Long flowing back curtain
                        float longBackTop = wearingFullHat ? (py - 20.5f * scale) : (py - 28.5f * scale);
                        drawBox(px - 15.5f * scale + hairSway * 0.3f, longBackTop + bob, 31 * scale, (py + 9.5f * scale) - longBackTop, hair, Color.BLACK);
                        drawBox(px - 12 * scale + hairSway * 0.3f, py - 7 * scale + bob, 24 * scale, 2.5f * scale, hairDark, Color.CLEAR);
                    }
                    case 5 -> { // Curly side puffs from behind
                        drawBox(headLeft - 3.0f * scale, py - 21 * scale + bob, 5.5f * scale, 12 * scale, hair, Color.BLACK);
                        drawBox(headLeft + headW - 2.5f * scale, py - 21 * scale + bob, 5.5f * scale, 12 * scale, hair, Color.BLACK);
                    }
                    case 6 -> { // Clean Middle Part back (no mullet!)
                        if (!wearingFullHat) {
                            drawBox(px - 0.7f * scale, py - 28.0f * scale + bob, 1.4f * scale, 6 * scale, hairDark, Color.CLEAR);
                        }
                        drawBox(headLeft + 1.5f * scale, py - 8.5f * scale + bob, headW - 3.0f * scale, 2.4f * scale, hairDark, Color.CLEAR);
                    }
                }
            } else {
                float hairTop = wearingFullHat ? (py - 21.5f * scale) : (py - 25.0f * scale);
                float crownShift = -faceDirX * 1.5f * scale;

                // Top crown (when not hidden under a full hat)
                if (!wearingFullHat) {
                    if (hairStyle == 1) { // Spiky
                        drawBox(headLeft, py - 29 * scale + bob, headW, 6.5f * scale, hair, Color.BLACK);
                        float sp = faceDirX * 1.8f * scale;
                        drawBox(px - 10.5f * scale + sp, py - 33 * scale + bob, 5 * scale, 5 * scale, hair, Color.BLACK);
                        drawBox(px - 2.5f * scale + sp, py - 35 * scale + bob, 5.5f * scale, 7 * scale, hair, Color.BLACK);
                        drawBox(px + 5.5f * scale + sp, py - 33 * scale + bob, 5 * scale, 5 * scale, hair, Color.BLACK);
                    } else if (hairStyle == 5) { // Curly Afro
                        drawBox(px - (headHalf + 3 * scale) + crownShift, py - 33 * scale + bob, headW + 6 * scale, 13 * scale, hair, Color.BLACK);
                        drawBox(px - (headHalf - 1 * scale) + crownShift, py - 36 * scale + bob, headW - 2 * scale, 5 * scale, hair, Color.BLACK);
                    } else if (hairStyle == 6) { // Middle Part crown
                        drawBox(headLeft - 0.8f * scale, py - 28.8f * scale + bob, headW + 1.6f * scale, 6.8f * scale, hair, Color.BLACK);
                        float partX = px + faceDirX * 2.5f * scale;
                        drawBox(partX - 0.8f * scale, py - 28.5f * scale + bob, 1.6f * scale, 4.5f * scale, hairDark, Color.CLEAR);
                    } else {
                        drawBox(headLeft - 0.5f * scale, py - 28.5f * scale + bob, headW + 1 * scale, 6.5f * scale, hair, Color.BLACK);
                    }
                }

                // Side-view back wrap: short cuts stay cleanly ABOVE the ear; only long/ponytail/curly drop lower
                if (sideView) {
                    boolean longBackStyle = (hairStyle == 3 || hairStyle == 4 || hairStyle == 5);
                    float upperW = longBackStyle ? 7.5f * scale : 5.5f * scale;
                    float upperH = Math.max(3.5f * scale, (py - 17.2f * scale) - hairTop);
                    float upperX = facingRight ? headLeft : (headLeft + headW - upperW);
                    drawBox(upperX, hairTop + bob, upperW, upperH, hair, Color.CLEAR);
                    if (longBackStyle) {
                        float lowerW = (hairStyle == 4) ? 5.2f * scale : 4.2f * scale;
                        float lowerH = (hairStyle == 4) ? 14.0f * scale : 9.5f * scale;
                        float lowerX = facingRight ? headLeft : (headLeft + headW - lowerW);
                        drawBox(lowerX, py - 17.2f * scale + bob, lowerW, lowerH, hairDark, Color.CLEAR);
                    }
                }

                // Forehead bangs & framing strands
                switch (hairStyle) {
                    case 0 -> { // Short Crop
                        drawBox(headLeft, hairTop + bob, headW, 3.8f * scale, hair, Color.CLEAR);
                        if (!sideView) {
                            drawBox(headLeft, hairTop + 3.2f * scale + bob, 2.4f * scale, 3.5f * scale, hairDark, Color.CLEAR);
                            drawBox(headLeft + headW - 2.4f * scale, hairTop + 3.2f * scale + bob, 2.4f * scale, 3.5f * scale, hairDark, Color.CLEAR);
                        }
                    }
                    case 1 -> { // Spiky Bangs
                        drawBox(headLeft, hairTop + bob, headW, 3.0f * scale, hair, Color.CLEAR);
                        float sx = faceDirX * 2.0f * scale;
                        drawBox(px - 10.5f * scale + sx, hairTop + 1.5f * scale + bob, 5.5f * scale, 4.0f * scale, hair, Color.BLACK);
                        drawBox(px - 2.5f * scale + sx, hairTop + 1.5f * scale + bob, 5.2f * scale, 5.0f * scale, hair, Color.BLACK);
                        drawBox(px + 5.0f * scale + sx, hairTop + 1.5f * scale + bob, 5.5f * scale, 4.0f * scale, hair, Color.BLACK);
                    }
                    case 2 -> { // Side Sweep
                        float sweepW = headW * 0.85f;
                        float sweepX = (renderFacing == Direction.LEFT) ? (headLeft + headW - sweepW) : headLeft;
                        float dropX = (renderFacing == Direction.LEFT) ? (headLeft + headW - 7.5f * scale) : headLeft;
                        drawBox(sweepX, hairTop + bob, sweepW, 4.4f * scale, hair, Color.CLEAR);
                        drawBox(dropX, hairTop + 3.2f * scale + bob, 7.5f * scale, 3.4f * scale, hairDark, Color.CLEAR);
                    }
                    case 3, 4 -> { // Ponytail / Long Front Framing Strands
                        drawBox(headLeft, hairTop + bob, headW, 4.2f * scale, hair, Color.CLEAR);
                        float strandH = (hairStyle == 4 ? 17.0f : 9.0f) * scale;
                        if (!sideView) {
                            drawBox(headLeft - 1.2f * scale, hairTop + 3.5f * scale + bob, 3.0f * scale, strandH, hair, Color.BLACK);
                            drawBox(headLeft + headW - 1.8f * scale, hairTop + 3.5f * scale + bob, 3.0f * scale, strandH, hair, Color.BLACK);
                        } else {
                            float frontX = facingRight ? (headLeft + headW - 1.6f * scale) : (headLeft - 0.2f * scale);
                            drawBox(frontX, hairTop + 3.5f * scale + bob, 1.8f * scale, strandH * 0.65f, hair, Color.CLEAR);
                        }
                    }
                    case 5 -> { // Curly Side Puffs
                        drawBox(headLeft, hairTop + bob, headW, 4.2f * scale, hair, Color.CLEAR);
                        if (!sideView) {
                            drawBox(headLeft - 2.5f * scale, hairTop + 1.5f * scale + bob, 5.0f * scale, 9.0f * scale, hair, Color.BLACK);
                            drawBox(headLeft + headW - 2.5f * scale, hairTop + 1.5f * scale + bob, 5.0f * scale, 9.0f * scale, hair, Color.BLACK);
                        } else {
                            float puffX = facingRight ? (headLeft - 3.0f * scale) : (headLeft + headW - 4.0f * scale);
                            drawBox(puffX, hairTop + 1.0f * scale + bob, 7.0f * scale, 13.5f * scale, hair, Color.BLACK);
                        }
                    }
                    case 6 -> { // Middle Part Curtain Bangs (clean over brow, zero sideburns)
                        if (!sideView) {
                            drawBox(headLeft - 0.5f * scale, hairTop + bob, headHalf - 0.7f * scale, 4.4f * scale, hair, Color.CLEAR);
                            drawBox(px + 1.2f * scale, hairTop + bob, headHalf - 0.7f * scale, 4.4f * scale, hair, Color.CLEAR);
                            drawBox(headLeft - 0.6f * scale, hairTop + 3.2f * scale + bob, 4.6f * scale, 5.2f * scale, hair, Color.BLACK);
                            drawBox(headLeft + headW - 4.0f * scale, hairTop + 3.2f * scale + bob, 4.6f * scale, 5.2f * scale, hair, Color.BLACK);
                        } else {
                            drawBox(headLeft, hairTop + bob, headW, 3.6f * scale, hair, Color.CLEAR);
                            float swoopX = facingRight ? (headLeft + headW - 6.8f * scale) : (headLeft - 0.4f * scale);
                            drawBox(swoopX, hairTop + 2.6f * scale + bob, 7.2f * scale, 4.0f * scale, hair, Color.BLACK);
                        }
                    }
                }
            }
        }

        // 10. Pixel-Art Eyewear Sprite (Real Shades, Safety Goggles, Cyber Visor, Round Glasses)
        if (renderFacing != Direction.UP) {
            Texture eyeTex = assets.getEyewearSprite(cos.getVisorIndex());
            if (eyeTex != null) {
                float ex = faceDirX * 2.4f * scale;
                float ey = renderFacing.getDy() * 1.1f * scale;
                drawSpriteTopDown(eyeTex, px - 12 * scale + ex, py - 18.8f * scale + ey + bob,
                        24 * scale, 10 * scale, Color.WHITE, false);
            }
        }

        // 11. Pixel-Art Hat Sprite (Covers head corners cleanly, flips direction on Cap!)
        Texture hatTex = assets.getHatSprite(hatStyle);
        if (hatTex != null) {
            boolean flipHat = (renderFacing == Direction.LEFT);
            float hatW = 42 * scale;
            drawSpriteTopDown(hatTex, px - hatW / 2f, py - 37.5f * scale + bob,
                    hatW, 22 * scale, toGdxColor(cos.getHardhatColor()), flipHat);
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

    private void renderDebriefOverlay() {
        activeUiButtons.clear();
        drawBox(0, 0, V_WIDTH, V_HEIGHT, new Color(0f, 0f, 0f, 0.82f), Color.CLEAR);

        boolean won = controller.isGameWon();
        FacilityLevel lvl = controller.getCurrentLevel();
        String stats = String.format(java.util.Locale.US, "%s   |   Transported: %d/%d   |   Score: %,d   |   Balance: $%,d",
                lvl.getTitle(), controller.getTransportedTrash(), lvl.getTrashQuota(),
                controller.getPlayer().getScore(), controller.getPlayer().getCredits());

        if (won) {
            drawArcadePanel(120, 42, 660, 436, new Color(0.09f, 0.13f, 0.18f, 0.98f), Color.GOLD);
            drawCenteredText(assets.fontLarge, "ALL 20 FACILITIES CLEARED!", 450, 84, Color.GOLD);
            drawCenteredText(assets.fontSmall, stats, 450, 122, Color.CYAN);
            drawArcadePanel(150, 146, 600, 248, new Color(0.06f, 0.09f, 0.12f, 1f), Color.DARK_GRAY);
            drawCenteredText(assets.fontMedium, "INCIDENT & VIOLATION LOG", 450, 170, Color.YELLOW);
            drawDebriefViolationLines(204, 30);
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

            // Top header + replaceable chunky GAME OVER banner (src/assets/ui/gameover_banner.png)
            drawCenteredText(assets.fontMedium, "FACILITY SHUTDOWN", 450f, 77f, new Color(0.92f, 0.96f, 1.0f, 1f));
            drawSpriteTopDown(assets.gameoverBannerTexture, 450f - 230f, 96f, 460f, 58f, Color.WHITE, false);

            // Cyan shift stats bar & violation terminal header
            drawCenteredText(assets.fontSmall, stats, 450f, 169f, Color.CYAN);
            drawCenteredText(assets.fontMedium, "INCIDENT & VIOLATION LOG", 450f, 198f, Color.GOLD);
            drawDebriefViolationLines(224, 28);
        }

        drawArcadeButton(btnDebriefRetry, "RESTART",      new Color(0.16f, 0.76f, 0.40f, 1f));
        drawArcadeButton(btnDebriefShop,  "UPGRADE SHOP", new Color(0.90f, 0.54f, 0.10f, 1f));
        drawDebriefActionButton(btnDebriefMenu, "EXIT", assets.iconExitTexture, new Color(0.20f, 0.48f, 0.84f, 1f));
    }

    private void drawDebriefViolationLines(int startY, int lineStep) {
        List<String> mistakes = controller.getMistakeLog();
        if (mistakes.isEmpty()) {
            drawCenteredText(assets.fontSmall, "Zero compliance violations logged during this shift!", 450, startY + 72, Color.GREEN);
            return;
        }
        int y = startY;
        for (int i = 0; i < Math.min(6, mistakes.size()); i++) {
            String line = mistakes.get(i);
            if (line.length() > 70) {
                line = line.substring(0, 67) + "...";
            }
            // Amber warning bullet pip
            drawBox(166f, y + 2f, 6f, 6f, Color.GOLD, new Color(0.55f, 0.28f, 0.04f, 1f));
            assets.fontSmall.setColor(0.94f, 0.95f, 0.98f, 1f);
            assets.fontSmall.draw(batch, line, 180f, V_HEIGHT - y);
            y += lineStep;
        }
    }

    private void drawDebriefActionButton(Rectangle rect, String label, Texture icon, Color bg) {
        activeUiButtons.add(rect);
        boolean hovered = isHovered(rect);
        Color fill = hovered
                ? new Color(Math.min(1f, bg.r + 0.14f), Math.min(1f, bg.g + 0.14f), Math.min(1f, bg.b + 0.14f), bg.a)
                : bg;
        drawSpriteButton(rect.x, rect.y, rect.width, rect.height, fill, hovered ? Color.YELLOW : Color.WHITE, hovered);
        if (icon != null) {
            drawSpriteTopDown(icon, rect.x + 12f, rect.y + (rect.height - 20f) / 2f, 20f, 20f, Color.WHITE, false);
        }
        drawCenteredText(assets.fontSmall, label, rect.x + 14f + rect.width / 2f, rect.y + rect.height / 2f, Color.WHITE);
    }

    private void drawArcadeButton(Rectangle rect, String label, Color bg) {
        activeUiButtons.add(rect);
        boolean hovered = isHovered(rect);
        Color fill = hovered ? new Color(Math.min(1f, bg.r + 0.14f), Math.min(1f, bg.g + 0.14f), Math.min(1f, bg.b + 0.14f), bg.a) : bg;
        Color border = hovered ? Color.YELLOW : Color.WHITE;
        drawSpriteButton(rect.x, rect.y, rect.width, rect.height, fill, border, hovered);
        drawCenteredText(assets.fontSmall, label, rect.x + rect.width / 2f, rect.y + rect.height / 2f, Color.WHITE);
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
            batch.setColor(border);
            assets.uiPanelBorderPatch.draw(batch, topDownX - 1f, gdxY - 1f, w + 2f, h + 2f);
        }
        batch.setColor(Color.WHITE);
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
        if (innerW >= 2f) {
            batch.setColor(fillCol);
            assets.uiBarFillPatch.draw(batch, topDownX + 2f, gdxY + 2f, innerW, Math.max(2f, h - 4f));
        }
        batch.setColor(Color.WHITE);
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
            controls.dispose();
        }
        batch.dispose();
        assets.dispose();
    }
}