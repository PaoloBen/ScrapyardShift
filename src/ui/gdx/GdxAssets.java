package ui.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

import com.badlogic.gdx.graphics.g2d.NinePatch;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class GdxAssets {
    public final BitmapFont fontSmall;
    public final BitmapFont fontMedium;
    public final BitmapFont fontLarge;

    public final Texture whitePixel;
    public final Texture ditherCheckerTexture;
    public final Texture vignetteTexture;
    public final Texture epilepsyBokehTexture;
    public final Texture floorTileA;
    public final Texture floorTileB;
    public final Texture botTexture;
    public final Texture incineratorTexture;
    public final Texture forkliftTexture;
    public final Texture[] forkliftMoveFrames = new Texture[4];
    public final Texture currencyIconTexture;
    public final Texture beltHorizontalTexture;
    public final Texture beltVerticalTexture;
    public final Texture beltPlatformHorizontalTexture;
    public final Texture beltPlatformVerticalTexture;
    public final Texture ventPipeTexture;
    public final Texture intakePipeTexture;
    public final Texture intakeNozzleTexture;

    public final Texture coinAnimTexture;
    public final TextureRegion[] coinAnimFrames;

    public final Texture sparkParticlesTexture;
    public final TextureRegion[] sparkFrames;
    public final Texture burnParticlesTexture;
    public final TextureRegion[] burnFrames;

    public final Texture splashParticlesTexture;
    public final TextureRegion[] splashFrames;
    public final Texture greaseParticlesTexture;
    public final TextureRegion[] greaseFrames;

    public final Texture dustParticlesTexture;
    public final TextureRegion[] dustFrames;
    public final Texture mapSmokeParticlesTexture;
    public final TextureRegion[] mapSmokeFrames;
    public final Texture menuBeaconTexture;
    public final TextureRegion[] menuBeaconFrames;

    public final Texture dashConeTexture;
    public final TextureRegion[] dashConeFrames;
    public final Texture dashTrailTexture;
    public final TextureRegion[] dashTrailFrames;

    public final Texture countdown3Texture;
    public final Texture countdown2Texture;
    public final Texture countdown1Texture;
    public final Texture countdownGoTexture;

    public final Texture stageBannerPlateTexture;

    public final Texture gameoverPanelTexture;
    public final Texture gameoverBannerTexture;

    public final Texture victoryPanelTexture;
    public final Texture victoryBannerTexture;

    public final Texture gameLogoTexture;
    public final Texture uiPanelFillTexture;
    public final Texture uiPanelBorderTexture;
    public final Texture uiHudPanelTexture;
    public final Texture uiButtonNormalTexture;
    public final Texture uiButtonHoverTexture;
    public final Texture uiBarFrameTexture;
    public final Texture uiBarFillTexture;

    public final NinePatch uiPanelPatch;
    public final NinePatch uiPanelBorderPatch;
    public final NinePatch uiHudPanelPatch;
    public final NinePatch uiButtonNormalPatch;
    public final NinePatch uiButtonHoverPatch;
    public final NinePatch uiBarFramePatch;
    public final NinePatch uiBarFillPatch;

    public final Texture menuBgTexture;
    public final Texture menuStageBgTexture;
    public final Texture shopBgTexture;
    public final Texture shopCounterDeskTexture;
    public final Texture shopDeskMugTexture;
    public final Texture shopDeskClipboardTexture;
    public final Texture speechTailFillTexture;
    public final Texture speechTailBorderTexture;
    public final TextureRegion[] speechTailFillFrames;
    public final TextureRegion[] speechTailBorderFrames;
    public final Texture menuConsoleTexture;
    public final Texture iconPlayTexture;
    public final Texture iconSavesTexture;
    public final Texture iconOptionsTexture;
    public final Texture iconExitTexture;
    public final Texture iconInfoTexture;
    public final Texture iconSpeedBootsTexture;
    public final Texture btnSpeedUpTexture;
    public final Texture transitionCloudTexture;

    public final Texture shutterDoorTexture;
    public final Texture mapSkyBackdropTexture;
    public final Texture mapHighCloudsTexture;
    public final Texture mapOceanTexture;
    public final Texture mapBoatDockTexture;
    public final Texture mapPathBrushTexture;
    public final Texture mapHorizonCloudTexture;
    public final Texture mapFloatCloudTexture;
    public final Texture[] mapIslands = new Texture[5];
    public final Texture[] mapLandmarks = new Texture[5];
    public final Texture[] mapBiomeProps = new Texture[5];
    public final Texture[] mapBiomeFacilities = new Texture[5];
    public Texture customPlayerSheet;

    private final Map<String, Texture> itemSprites = new HashMap<>();
    private final Map<model.item.PowerUpType, Texture> powerUpOutlineMasks = new java.util.EnumMap<>(model.item.PowerUpType.class);
    private final Map<model.station.StationType, Texture> stationSprites = new java.util.EnumMap<>(model.station.StationType.class);
    private final Map<model.item.BinType, Texture[]> baySprites = new java.util.EnumMap<>(model.item.BinType.class);
    // Unified 48x144 (3-row: Front / Side-Right / Back) editable player paper-doll sprites
    private final java.util.List<Texture> playerPartTextures = new java.util.ArrayList<>();
    public Texture playerShadow;
    public TextureRegion[][] playerHead = new TextureRegion[2][];
    public TextureRegion[][] playerBody = new TextureRegion[2][];
    public TextureRegion[] playerHandLeft, playerHandRight;
    public TextureRegion[][] playerBootLeft        = new TextureRegion[2][];
    public TextureRegion[][] playerBootRight       = new TextureRegion[2][];
    public TextureRegion[][] playerBootLeftDetail  = new TextureRegion[2][];
    public TextureRegion[][] playerBootRightDetail = new TextureRegion[2][];
    public TextureRegion[][] playerEyesOpen = new TextureRegion[2][];
    public TextureRegion[][] playerEyesBlink = new TextureRegion[2][];
    public TextureRegion[] playerEyesIris, playerEyesShine;
    public TextureRegion[][] playerFaceFeatures = new TextureRegion[7][];
    public TextureRegion[][] playerHairFront  = new TextureRegion[8][];
    public TextureRegion[][] playerHairDetail = new TextureRegion[8][];
    public TextureRegion[][] playerHairBack   = new TextureRegion[8][];
    public TextureRegion[] playerPonytailHatFront, playerPonytailHatDetail;
    public TextureRegion[] andrewHairFront, andrewHairDetail, andrewHairBack;
    public TextureRegion[] botChassis, botDetail, botEyes, botBeacon;
    public TextureRegion[] botTreadLeft, botTreadRight, botArmLeft, botArmRight;
    public TextureRegion[] driverBody, driverEyesOpen, driverEyesSleep, driverHat, driverHighlightMask;
    public TextureRegion[] playerPonytailTie;
    public TextureRegion[][][] playerSuitBase = new TextureRegion[2][6][];
    public TextureRegion[][][] playerSuitDetail = new TextureRegion[2][6][];
    public TextureRegion[][] playerEyewear = new TextureRegion[4][];
    public TextureRegion[][] playerHats = new TextureRegion[7][];
    public TextureRegion[] playerHatCapWide, playerHatBeanieWide;

    public Sound sfxGrab;
    public Sound sfxThrow;
    public Sound sfxSuccess;
    public Sound sfxError;
    public Sound sfxClick;
    public Sound sfxDoorSlam;
    public Sound sfxVictoryFanfare;
    public Sound sfxGameOverTrack;
    public Sound sfxWasher;
    public Sound sfxDismantler;
    public Sound sfxNeutralizer;
    public Sound sfxMachineDone;
    public Sound sfxMachineWrong;
    public Sound sfxMachineBreak;
    public Sound sfxForkliftStart;
    public Sound sfxForkliftEngine;
    public Sound sfxForkliftPickup;
    public Sound sfxForkliftDrop;
    public Sound sfxForkliftStop;
    public Sound sfxForkliftSnore;
    public Sound sfxIncineratorBurn;
    public Sound sfxBinCorrect;
    public Sound sfxBinWrong;
    public Sound sfxIntroJump;
    public Sound sfxIntroChime;

    public Sound sfxCoin;
    public Sound sfxCoinBounce;

    public Sound sfxCloudWhoosh;

    public Sound sfxItemBounce;
    public Sound sfxItemSplash;
    public Sound sfxItemZap;
    public Sound sfxItemSplat;
    public Sound sfxFootstep;
    public Sound sfxDash;

    public Sound sfxCountdownTick;
    public Sound sfxCountdownGo;
    public Sound sfxRoadPave;
    public Sound sfxPowerUp;
    public Sound sfxTimeStop;
    public Sound sfxIceFreeze;

    public final Sound[] bgmStages = new Sound[20];
    private final Map<Sound, AudioBeatAnalyzer> bgmAnalyzers = new HashMap<>();
    private boolean captureNextPcmAnalysis = false;
    private AudioBeatAnalyzer lastGeneratedAnalyzer = null;
    public Sound bgmMenu;
    public Sound bgmCustomize;
    public Sound bgmLoop;

    public AudioBeatAnalyzer getBgmAnalyzer(Sound sound) {
        return (sound != null) ? bgmAnalyzers.get(sound) : null;
    }

    @FunctionalInterface
    private interface SoundSupplier {
        Sound get() throws Exception;
    }

    public GdxAssets() {
        fontSmall = PixelArtGenerator.loadOrCreatePixelFont("ui/pixel_font");
        fontSmall.getData().setScale(1.0f);

        fontMedium = PixelArtGenerator.loadOrCreatePixelFont("ui/pixel_font");
        fontMedium.getData().setScale(1.35f);

        fontLarge = PixelArtGenerator.loadOrCreatePixelFont("ui/pixel_font");
        fontLarge.getData().setScale(2.0f);

        whitePixel = createSolidTexture(1, 1, Color.WHITE);
        ditherCheckerTexture = createCheckerDitherTexture();
        vignetteTexture = createSmoothVignetteTexture();
        epilepsyBokehTexture = PixelArtGenerator.loadOrCreate("ui/epilepsy_bokeh.png", this::createBokehPixmap);
        epilepsyBokehTexture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        floorTileA = PixelArtGenerator.loadOrCreate("stations/floor_tile_a.png",
                () -> createTilePixmap(new Color(0.14f, 0.19f, 0.22f, 1f), new Color(0.12f, 0.16f, 0.19f, 1f)));
        floorTileB = PixelArtGenerator.loadOrCreate("stations/floor_tile_b.png",
                () -> createTilePixmap(new Color(0.17f, 0.22f, 0.26f, 1f), new Color(0.15f, 0.19f, 0.22f, 1f)));
        botTexture = PixelArtGenerator.loadOrCreate("player/cleaner_bot.png", this::createBotPixmap);
        incineratorTexture = PixelArtGenerator.loadOrCreate("stations/incinerator_v2.png", PixelArtGenerator::buildIncineratorSprite);
        forkliftTexture = PixelArtGenerator.loadOrCreate("stations/forklift_vehicle_v2.png", PixelArtGenerator::buildForkliftSprite);
        forkliftMoveFrames[0] = forkliftTexture;
        for (int i = 1; i <= 3; i++) {
            FileHandle fh = Gdx.files.local("src/assets/stations/forklift_vehicle_v2_" + i + ".png");
            if (!fh.exists()) fh = Gdx.files.local("assets/stations/forklift_vehicle_v2_" + i + ".png");
            if (fh.exists()) {
                Texture t = new Texture(fh);
                t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                forkliftMoveFrames[i] = t;
            } else {
                forkliftMoveFrames[i] = forkliftTexture;
            }
        }
        currencyIconTexture = PixelArtGenerator.loadOrCreate("ui/currency_icon.png", PixelArtGenerator::buildCurrencyIcon);
        beltHorizontalTexture = PixelArtGenerator.loadOrCreate("stations/belt_horizontal.png", PixelArtGenerator::buildBeltHorizontalSprite);
        beltVerticalTexture = PixelArtGenerator.loadOrCreate("stations/belt_vertical.png", PixelArtGenerator::buildBeltVerticalSprite);
        beltPlatformHorizontalTexture = PixelArtGenerator.loadOrCreate("stations/belt_platform_horizontal.png", PixelArtGenerator::buildBeltPlatformHorizontalSprite);
        beltPlatformVerticalTexture = PixelArtGenerator.loadOrCreate("stations/belt_platform_vertical.png", PixelArtGenerator::buildBeltPlatformVerticalSprite);
        ventPipeTexture = PixelArtGenerator.loadOrCreate("stations/vent_pipe.png", PixelArtGenerator::buildVentPipeSprite);
        intakePipeTexture = PixelArtGenerator.loadOrCreate("stations/intake_pipe.png", PixelArtGenerator::buildIntakePipeSprite);
        intakeNozzleTexture = PixelArtGenerator.loadOrCreate("stations/intake_nozzle.png", PixelArtGenerator::buildIntakeNozzleSprite);

        coinAnimTexture = PixelArtGenerator.loadOrCreate("ui/coin_anim.png", PixelArtGenerator::buildCoinAnimSprite);
        int coinCount = (coinAnimTexture.getHeight() >= coinAnimTexture.getWidth() * 2
                && coinAnimTexture.getHeight() % coinAnimTexture.getWidth() == 0)
                ? (coinAnimTexture.getHeight() / coinAnimTexture.getWidth())
                : 7;
        int coinFrameH = Math.max(1, coinAnimTexture.getHeight() / coinCount);
        coinAnimFrames = new TextureRegion[coinCount];
        for (int i = 0; i < coinCount; i++) {
            coinAnimFrames[i] = new TextureRegion(coinAnimTexture, 0, i * coinFrameH, coinAnimTexture.getWidth(), coinFrameH);
        }

        sparkParticlesTexture = PixelArtGenerator.loadOrCreate("fx/spark_particles.png", PixelArtGenerator::buildSparkParticlesSprite);
        sparkFrames = sliceVerticalStrip(sparkParticlesTexture, 4);
        burnParticlesTexture = PixelArtGenerator.loadOrCreate("fx/burn_particles.png", PixelArtGenerator::buildBurnParticlesSprite);
        burnFrames = sliceVerticalStrip(burnParticlesTexture, 4);

        splashParticlesTexture = PixelArtGenerator.loadOrCreate("fx/splash_particles.png", PixelArtGenerator::buildSplashParticlesSprite);
        splashFrames = sliceVerticalStrip(splashParticlesTexture, 4);
        greaseParticlesTexture = PixelArtGenerator.loadOrCreate("fx/grease_particles.png", PixelArtGenerator::buildGreaseParticlesSprite);
        greaseFrames = sliceVerticalStrip(greaseParticlesTexture, 4);

        dustParticlesTexture = PixelArtGenerator.loadOrCreate("fx/dust_particles.png", PixelArtGenerator::buildDustParticlesSprite);
        dustFrames = sliceVerticalStrip(dustParticlesTexture, 4);
        mapSmokeParticlesTexture = PixelArtGenerator.loadOrCreate("map/smoke_particles.png", PixelArtGenerator::buildMapSmokeParticlesSprite);
        mapSmokeFrames = sliceVerticalStrip(mapSmokeParticlesTexture, 4);
        menuBeaconTexture = PixelArtGenerator.loadOrCreate("ui/menu_beacon.png", PixelArtGenerator::buildMenuBeaconSprite);
        menuBeaconFrames = sliceVerticalStrip(menuBeaconTexture, 4);

        dashConeTexture = PixelArtGenerator.loadOrCreate("fx/dash_cone.png", PixelArtGenerator::buildDashWindConeSprite);
        dashConeFrames = sliceVerticalStrip(dashConeTexture, 4);
        dashTrailTexture = PixelArtGenerator.loadOrCreate("fx/dash_trail.png", PixelArtGenerator::buildDashWindTrailSprite);
        dashTrailFrames = sliceVerticalStrip(dashTrailTexture, 4);

        countdown3Texture  = PixelArtGenerator.loadOrCreate("ui/countdown_3.png",  () -> PixelArtGenerator.buildCountdownSprite(3));
        countdown2Texture  = PixelArtGenerator.loadOrCreate("ui/countdown_2.png",  () -> PixelArtGenerator.buildCountdownSprite(2));
        countdown1Texture  = PixelArtGenerator.loadOrCreate("ui/countdown_1.png",  () -> PixelArtGenerator.buildCountdownSprite(1));
        countdownGoTexture = PixelArtGenerator.loadOrCreate("ui/countdown_go.png", () -> PixelArtGenerator.buildCountdownSprite(0));

        stageBannerPlateTexture = PixelArtGenerator.loadOrCreate("ui/stage_banner_plate.png", PixelArtGenerator::buildStageBannerPlateSprite);

        gameoverPanelTexture  = PixelArtGenerator.loadOrCreate("ui/gameover_panel.png",  PixelArtGenerator::buildGameOverPanelSprite);
        gameoverBannerTexture = PixelArtGenerator.loadOrCreate("ui/gameover_banner.png", PixelArtGenerator::buildGameOverBannerSprite);

        victoryPanelTexture   = PixelArtGenerator.loadOrCreate("ui/victory_panel.png",   PixelArtGenerator::buildVictoryPanelSprite);
        victoryBannerTexture  = PixelArtGenerator.loadOrCreate("ui/victory_banner.png",  PixelArtGenerator::buildVictoryBannerSprite);

        gameLogoTexture = PixelArtGenerator.loadOrCreate("ui/game_logo.png", PixelArtGenerator::buildGameLogoSprite);
        uiPanelFillTexture = PixelArtGenerator.loadOrCreate("ui/panel_frame.png", PixelArtGenerator::buildUiPanelFillSprite);
        uiPanelBorderTexture = PixelArtGenerator.loadOrCreate("ui/panel_border.png", PixelArtGenerator::buildUiPanelBorderSprite);
        uiHudPanelTexture = PixelArtGenerator.loadOrCreate("ui/hud_panel.png", PixelArtGenerator::buildUiHudPanelSprite);
        uiButtonNormalTexture = PixelArtGenerator.loadOrCreate("ui/button_normal.png", () -> PixelArtGenerator.buildUiButtonSprite(false));
        uiButtonHoverTexture = PixelArtGenerator.loadOrCreate("ui/button_hover.png", () -> PixelArtGenerator.buildUiButtonSprite(true));
        uiBarFrameTexture = PixelArtGenerator.loadOrCreate("ui/bar_frame.png", PixelArtGenerator::buildUiBarFrameSprite);
        uiBarFillTexture = PixelArtGenerator.loadOrCreate("ui/bar_fill.png", PixelArtGenerator::buildUiBarFillSprite);

        uiPanelPatch = makeNinePatch(uiPanelFillTexture, 0.25f, 0.25f);
        uiPanelBorderPatch = makeNinePatch(uiPanelBorderTexture, 0.25f, 0.25f);
        uiHudPanelPatch = makeNinePatch(uiHudPanelTexture, 0.25f, 0.25f);
        uiButtonNormalPatch = makeNinePatch(uiButtonNormalTexture, 0.25f, 0.25f);
        uiButtonHoverPatch = makeNinePatch(uiButtonHoverTexture, 0.25f, 0.25f);
        uiBarFramePatch = makeNinePatch(uiBarFrameTexture, 0.22f, 0.25f);
        uiBarFillPatch = makeNinePatch(uiBarFillTexture, 0.16f, 0.25f);

        menuBgTexture = PixelArtGenerator.loadOrCreate("ui/menu_bg.png", PixelArtGenerator::buildMenuBgSprite);
        menuStageBgTexture = PixelArtGenerator.loadOrCreate("ui/menu_stage_bg.png", PixelArtGenerator::buildMenuStageBgSprite);
        shopBgTexture = PixelArtGenerator.loadOrCreate("ui/shop_bg.png", this::createShopBgPixmap);
        shopCounterDeskTexture = PixelArtGenerator.loadOrCreate("ui/shop_counter_desk.png", this::createShopDeskPixmap);
        shopDeskMugTexture = PixelArtGenerator.loadOrCreate("ui/shop_desk_mug.png", this::createShopMugPixmap);
        shopDeskClipboardTexture = PixelArtGenerator.loadOrCreate("ui/shop_desk_clipboard.png", this::createShopClipboardPixmap);
        speechTailFillTexture = PixelArtGenerator.loadOrCreate("ui/speech_tail_pixel_fill.png", this::createSpeechTailFillPixmap);
        speechTailBorderTexture = PixelArtGenerator.loadOrCreate("ui/speech_tail_pixel_border.png", this::createSpeechTailBorderPixmap);
        speechTailFillFrames = sliceHorizontalStrip(speechTailFillTexture, 3);
        speechTailBorderFrames = sliceHorizontalStrip(speechTailBorderTexture, 3);
        menuConsoleTexture = PixelArtGenerator.loadOrCreate("ui/menu_console.png", PixelArtGenerator::buildMenuConsoleSprite);
        iconPlayTexture = PixelArtGenerator.loadOrCreate("ui/icon_play.png", () -> PixelArtGenerator.buildMenuIconSprite(0));
        iconSavesTexture = PixelArtGenerator.loadOrCreate("ui/icon_saves.png", () -> PixelArtGenerator.buildMenuIconSprite(4));
        iconOptionsTexture = PixelArtGenerator.loadOrCreate("ui/icon_options.png", () -> PixelArtGenerator.buildMenuIconSprite(1));
        iconExitTexture = PixelArtGenerator.loadOrCreate("ui/icon_exit.png", () -> PixelArtGenerator.buildMenuIconSprite(2));
        iconInfoTexture = PixelArtGenerator.loadOrCreate("ui/icon_info.png", () -> PixelArtGenerator.buildMenuIconSprite(3));
        iconSpeedBootsTexture = PixelArtGenerator.loadOrCreate("ui/icon_speed_boots.png", PixelArtGenerator::buildSpeedBootsIcon);
        btnSpeedUpTexture = PixelArtGenerator.loadOrCreate("ui/btn_speedup.png", PixelArtGenerator::buildMapSpeedUpButtonSprite);
        transitionCloudTexture = PixelArtGenerator.loadOrCreate("map/transition_cloud.png", PixelArtGenerator::buildTransitionCloudSprite);

        beltHorizontalTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        beltVerticalTexture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.Repeat);
        beltPlatformHorizontalTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        beltPlatformVerticalTexture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.Repeat);
        ventPipeTexture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.Repeat);
        intakePipeTexture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.Repeat);

        shutterDoorTexture = PixelArtGenerator.loadOrCreate("ui/shutter_door.png", PixelArtGenerator::buildShutterDoorSprite);
        shutterDoorTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        mapSkyBackdropTexture = PixelArtGenerator.loadOrCreate("map/sky_backdrop.png", PixelArtGenerator::buildMapSkyBackdropSprite);
        mapSkyBackdropTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        mapHighCloudsTexture = PixelArtGenerator.loadOrCreate("map/sky_clouds_high.png", PixelArtGenerator::buildMapHighCloudsSprite);
        mapHighCloudsTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        mapOceanTexture = PixelArtGenerator.loadOrCreate("map/ocean_anim.png", PixelArtGenerator::buildMapOceanAnimSprite);
        mapOceanTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        mapBoatDockTexture = PixelArtGenerator.loadOrCreate("map/boat_dock.png", PixelArtGenerator::buildMapBoatDockSprite);
        mapPathBrushTexture = PixelArtGenerator.loadOrCreate("map/path_brush.png", PixelArtGenerator::buildMapPathBrush);
        mapHorizonCloudTexture = PixelArtGenerator.loadOrCreate("map/cloud_horizon.png", PixelArtGenerator::buildMapHorizonCloudSprite);
        mapFloatCloudTexture = PixelArtGenerator.loadOrCreate("map/cloud_float.png", PixelArtGenerator::buildMapFloatCloudSprite);

        String[] biomeKeys = { "coastal", "industrial", "harbor", "mountain", "core" };
        for (int b = 0; b < 5; b++) {
            final int biomeIdx = b;
            mapIslands[b] = PixelArtGenerator.loadOrCreate(
                    "map/island_" + b + "_" + biomeKeys[b] + ".png",
                    () -> PixelArtGenerator.buildMapIslandSprite(biomeIdx)
            );
            mapLandmarks[b] = PixelArtGenerator.loadOrCreate(
                    "map/landmark_" + b + "_" + biomeKeys[b] + ".png",
                    () -> PixelArtGenerator.buildMapLandmarkSprite(biomeIdx)
            );
            mapBiomeProps[b] = PixelArtGenerator.loadOrCreate(
                    "map/prop_" + b + "_" + biomeKeys[b] + ".png",
                    () -> PixelArtGenerator.buildMapPropSprite(biomeIdx)
            );
            mapBiomeFacilities[b] = PixelArtGenerator.loadOrCreate(
                    "map/facility_" + b + "_" + biomeKeys[b] + ".png",
                    () -> PixelArtGenerator.buildMapFacilitySprite(biomeIdx)
            );
        }

        for (model.station.StationType st : model.station.StationType.values()) {
            stationSprites.put(st, PixelArtGenerator.loadOrCreate(
                    "stations/machine_" + st.name().toLowerCase() + ".png",
                    () -> PixelArtGenerator.buildStationSprite(st)
            ));
        }
        for (model.item.BinType bt : model.item.BinType.values()) {
            Texture[] stages = new Texture[4];
            for (int s = 0; s < 4; s++) {
                final int stageIdx = s;
                stages[s] = PixelArtGenerator.loadOrCreate(
                        "stations/bin_" + bt.name().toLowerCase() + "_" + s + ".png",
                        () -> PixelArtGenerator.buildBaySprite(bt, stageIdx)
                );
            }
            baySprites.put(bt, stages);
        }

        FileHandle customPlayerFile = Gdx.files.local("src/assets/player/player_sheet.png");
        if (customPlayerFile.exists()) {
            customPlayerSheet = new Texture(customPlayerFile);
            customPlayerSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }

        buildCosmeticSprites();
        buildCustomItemSprites();
        buildAudioWithOggOverride();
    }

    // Checks src/assets/audio/<baseName>.ogg (or .wav/.mp3) first so you can drop in custom audio files anytime!
    private Sound loadCustomOrGenerate(String baseName, SoundSupplier fallback) {
        String[] folders = { "src/assets/audio/", "assets/audio/", "src/assets/", "assets/" };
        String[] exts = { ".ogg", ".wav", ".mp3" };
        for (String dir : folders) {
            for (String ext : exts) {
                FileHandle fh = Gdx.files.local(dir + baseName + ext);
                if (fh.exists()) {
                    try {
                        return Gdx.audio.newSound(fh);
                    } catch (Exception ignored) {}
                }
            }
        }
        try {
            return fallback.get();
        } catch (Exception e) {
            return null;
        }
    }

    private Sound loadBgmWithAnalysis(String baseName, SoundSupplier fallback) {
        String[] folders = { "src/assets/audio/", "assets/audio/", "src/assets/", "assets/" };
        String[] exts = { ".ogg", ".wav", ".mp3" };
        for (String dir : folders) {
            for (String ext : exts) {
                FileHandle fh = Gdx.files.local(dir + baseName + ext);
                if (fh.exists()) {
                    try {
                        Sound sound = Gdx.audio.newSound(fh);
                        AudioBeatAnalyzer analyzer = AudioBeatAnalyzer.analyzeFile(fh);
                        if (analyzer != null) {
                            bgmAnalyzers.put(sound, analyzer);
                        }
                        return sound;
                    } catch (Exception ignored) {}
                }
            }
        }
        try {
            captureNextPcmAnalysis = true;
            lastGeneratedAnalyzer = null;
            Sound sound = fallback.get();
            captureNextPcmAnalysis = false;
            if (sound != null && lastGeneratedAnalyzer != null) {
                bgmAnalyzers.put(sound, lastGeneratedAnalyzer);
            }
            return sound;
        } catch (Exception e) {
            captureNextPcmAnalysis = false;
            return null;
        }
    }

    private TextureRegion[] sliceVerticalStrip(Texture strip, int defaultCount) {
        int count;
        if (strip.getHeight() <= strip.getWidth()) {
            count = 1;
        } else if (strip.getHeight() % strip.getWidth() == 0) {
            count = strip.getHeight() / strip.getWidth();
        } else {
            count = defaultCount;
        }
        int fh = Math.max(1, strip.getHeight() / Math.max(1, count));
        TextureRegion[] regions = new TextureRegion[count];
        for (int i = 0; i < count; i++) {
            regions[i] = new TextureRegion(strip, 0, i * fh, strip.getWidth(), fh);
        }
        return regions;
    }

    private TextureRegion[] sliceHorizontalStrip(Texture strip, int count) {
        int fw = Math.max(1, strip.getWidth() / Math.max(1, count));
        TextureRegion[] regions = new TextureRegion[count];
        for (int i = 0; i < count; i++) {
            regions[i] = new TextureRegion(strip, i * fw, 0, fw, strip.getHeight());
        }
        return regions;
    }

    private NinePatch makeNinePatch(Texture tex, float splitRatioX, float splitRatioY) {
        int sx = Math.max(1, Math.min((tex.getWidth() - 1) / 2, Math.round(tex.getWidth() * splitRatioX)));
        int sy = Math.max(1, Math.min((tex.getHeight() - 1) / 2, Math.round(tex.getHeight() * splitRatioY)));
        return new NinePatch(tex, sx, sx, sy, sy);
    }

    private Texture createCheckerDitherTexture() {
        Pixmap pm = new Pixmap(2, 2, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.fill();
        pm.setColor(Color.WHITE);
        pm.drawPixel(0, 0);
        pm.drawPixel(1, 1);
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        pm.dispose();
        return tex;
    }

    private Pixmap createBokehPixmap() {
        int size = 256;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        float half = (size - 1) * 0.5f;
        for (int y = 0; y < size; y++) {
            float ny = (y - half) / half;
            for (int x = 0; x < size; x++) {
                float nx = (x - half) / half;
                float dist = (float) Math.hypot(nx, ny);
                float t = Math.max(0f, Math.min(1f, 1f - dist));
                float alpha = t * t * (3f - 2f * t);
                pm.setColor(1f, 1f, 1f, alpha);
                pm.drawPixel(x, y);
            }
        }
        return pm;
    }

    private Texture createSmoothVignetteTexture() {
        int size = 128;
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        float half = (size - 1) * 0.5f;
        for (int y = 0; y < size; y++) {
            float ny = (y - half) / half;
            for (int x = 0; x < size; x++) {
                float nx = (x - half) / half;
                float dist = (float) Math.hypot(nx, ny);
                float t = Math.max(0f, Math.min(1f, (dist - 0.38f) / 1.02f));
                float smooth = t * t * (3f - 2f * t);
                pm.setColor(1f, 1f, 1f, smooth);
                pm.drawPixel(x, y);
            }
        }
        Texture tex = new Texture(pm);
        tex.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        tex.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
        pm.dispose();
        return tex;
    }

    private Texture createSolidTexture(int w, int h, Color c) {
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        pm.setColor(c);
        pm.fill();
        Texture tex = new Texture(pm);
        pm.dispose();
        return tex;
    }

    private Pixmap createTilePixmap(Color base, Color border) {
        Pixmap pm = new Pixmap(45, 45, Pixmap.Format.RGBA8888);
        pm.setColor(base);
        pm.fill();
        pm.setColor(border);
        pm.drawRectangle(0, 0, 45, 45);
        pm.fillCircle(5, 5, 1);
        pm.fillCircle(40, 5, 1);
        pm.fillCircle(5, 40, 1);
        pm.fillCircle(40, 40, 1);
        return pm;
    }

    private Pixmap createShopBgPixmap() {
        Pixmap pm = new Pixmap(450, 260, Pixmap.Format.RGBA8888);
        Color wallBase = new Color(0.08f, 0.11f, 0.16f, 1f);
        Color wallRib  = new Color(0.10f, 0.14f, 0.20f, 1f);
        Color wallDk   = new Color(0.05f, 0.08f, 0.12f, 1f);
        Color girder   = new Color(0.16f, 0.21f, 0.28f, 1f);
        Color girderHi = new Color(0.24f, 0.31f, 0.40f, 1f);
        Color girderDk = new Color(0.09f, 0.12f, 0.17f, 1f);
        Color outline  = new Color(0.04f, 0.05f, 0.08f, 1f);
        Color shelf    = new Color(0.20f, 0.25f, 0.32f, 1f);
        Color gold     = new Color(0.95f, 0.74f, 0.18f, 1f);
        Color goldSh   = new Color(0.68f, 0.48f, 0.10f, 1f);
        Color crate    = new Color(0.62f, 0.38f, 0.18f, 1f);
        Color crateSh  = new Color(0.42f, 0.24f, 0.11f, 1f);
        Color cyanGlow = new Color(0.18f, 0.80f, 0.88f, 1f);
        Color emGlow   = new Color(0.18f, 0.76f, 0.46f, 1f);

        // 1. Corrugated dark-steel workshop wall
        pm.setColor(wallBase);
        pm.fill();
        for (int x = 0; x < 450; x += 12) {
            pm.setColor(wallRib);
            pm.fillRectangle(x, 18, 4, 218);
            pm.setColor(wallDk);
            pm.fillRectangle(x + 10, 18, 2, 218);
        }
        // Horizontal wall seams
        pm.setColor(wallDk);
        pm.fillRectangle(0, 86, 450, 2);
        pm.fillRectangle(0, 162, 450, 2);

        // 2. Left & right riveted workshop shelving bays (clearly visible in the margins)
        int[] bayX = { 4, 412 };
        for (int bx : bayX) {
            pm.setColor(wallDk);
            pm.fillRectangle(bx, 18, 34, 218);
            pm.setColor(girder);
            pm.fillRectangle(bx, 18, 4, 218);
            pm.fillRectangle(bx + 30, 18, 4, 218);
            pm.setColor(girderHi);
            pm.fillRectangle(bx + 1, 18, 1, 218);
            pm.fillRectangle(bx + 31, 18, 1, 218);

            for (int sy : new int[]{ 58, 108, 158, 208 }) {
                pm.setColor(outline);
                pm.fillRectangle(bx, sy, 34, 6);
                pm.setColor(shelf);
                pm.fillRectangle(bx + 1, sy + 1, 32, 3);
                pm.setColor(girderHi);
                pm.fillRectangle(bx + 1, sy + 1, 32, 1);
            }
        }

        // 3. Riveted overhead steel ceiling truss + 3 hanging warm lamps
        pm.setColor(girderDk);
        pm.fillRectangle(0, 0, 450, 16);
        pm.setColor(girder);
        pm.fillRectangle(0, 2, 450, 11);
        pm.setColor(girderHi);
        pm.fillRectangle(0, 2, 450, 2);
        pm.setColor(outline);
        pm.fillRectangle(0, 14, 450, 2);
        for (int rx = 12; rx < 444; rx += 24) {
            pm.setColor(girderHi);
            pm.fillRectangle(rx, 6, 2, 2);
            pm.setColor(girderDk);
            pm.fillRectangle(rx + 12, 6, 2, 2);
        }

        int[] lampXs = { 21, 225, 429 };
        for (int lx : lampXs) {
            pm.setColor(outline);
            pm.fillRectangle(lx - 11, 14, 22, 6);
            pm.setColor(girderHi);
            pm.fillRectangle(lx - 9, 15, 18, 3);
            pm.setColor(new Color(1f, 0.94f, 0.72f, 1f));
            pm.fillRectangle(lx - 7, 18, 14, 2);
        }

        // 4. Concrete floor deck + industrial hazard-stripe baseboard
        pm.setColor(outline);
        pm.fillRectangle(0, 234, 450, 2);
        for (int x = 0; x < 450; x++) {
            for (int y = 236; y < 241; y++) {
                boolean yellowStripe = ((x + y) / 6) % 2 == 0;
                pm.setColor(yellowStripe ? gold : outline);
                pm.drawPixel(x, y);
            }
        }
        pm.setColor(outline);
        pm.fillRectangle(0, 241, 450, 2);
        pm.setColor(new Color(0.11f, 0.14f, 0.18f, 1f));
        pm.fillRectangle(0, 243, 450, 17);
        pm.setColor(new Color(0.14f, 0.18f, 0.23f, 1f));
        for (int gx = 0; gx < 450; gx += 18) {
            pm.fillRectangle(gx, 244, 14, 15);
        }
        return pm;
    }

    private Pixmap createShopDeskPixmap() {
        int w = 88, h = 34;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color outline  = new Color(0.08f, 0.05f, 0.04f, 1f);
        Color topHi    = new Color(0.76f, 0.54f, 0.32f, 1f);
        Color topMid   = new Color(0.60f, 0.39f, 0.21f, 1f);
        Color topLip   = new Color(0.42f, 0.26f, 0.14f, 1f);
        Color bodyFrm  = new Color(0.36f, 0.23f, 0.13f, 1f);
        Color bodyIn   = new Color(0.25f, 0.16f, 0.09f, 1f);
        Color bodySh   = new Color(0.18f, 0.11f, 0.06f, 1f);
        Color steel    = new Color(0.28f, 0.34f, 0.42f, 1f);
        Color steelHi  = new Color(0.46f, 0.54f, 0.64f, 1f);
        Color steelDk  = new Color(0.14f, 0.18f, 0.24f, 1f);

        // 1. Overhanging wooden tabletop (y = 0..6)
        pm.setColor(outline);
        pm.fillRectangle(0, 0, w, 7);
        pm.setColor(topHi);
        pm.fillRectangle(1, 1, w - 2, 1);
        pm.setColor(topMid);
        pm.fillRectangle(1, 2, w - 2, 3);
        pm.setColor(topLip);
        pm.fillRectangle(1, 5, w - 2, 1);
        for (int gx = 10; gx < w - 10; gx += 16) {
            pm.setColor(topHi);
            pm.fillRectangle(gx, 2, 5, 1);
            pm.setColor(topLip);
            pm.fillRectangle(gx + 6, 4, 6, 1);
        }

        // 2. Main counter body & recessed vertical plank paneling (y = 7..33)
        pm.setColor(outline);
        pm.fillRectangle(2, 7, w - 4, h - 7);
        pm.setColor(bodyFrm);
        pm.fillRectangle(3, 7, w - 6, h - 9);
        pm.setColor(bodySh);
        pm.fillRectangle(3, 7, w - 6, 2); // Under-lip cast shadow
        pm.setColor(bodyIn);
        pm.fillRectangle(6, 10, w - 12, h - 15);
        for (int px = 14; px < w - 8; px += 9) {
            pm.setColor(bodySh);
            pm.fillRectangle(px, 10, 1, h - 15);
            pm.setColor(bodyFrm);
            pm.fillRectangle(px + 1, 11, 1, h - 17);
        }

        // 3. Riveted industrial corner brackets & kickplate
        pm.setColor(steelDk);
        pm.fillRectangle(3, h - 4, w - 6, 3);
        pm.setColor(steel);
        pm.fillRectangle(3, h - 4, w - 6, 1);
        int[][] corners = { {3, 8}, {w - 9, 8}, {3, h - 9}, {w - 9, h - 9} };
        for (int[] c : corners) {
            pm.setColor(steelDk);
            pm.fillRectangle(c[0], c[1], 6, 5);
            pm.setColor(steel);
            pm.fillRectangle(c[0] + 1, c[1] + 1, 4, 3);
            pm.setColor(steelHi);
            pm.drawPixel(c[0] + 1, c[1] + 1);
            pm.drawPixel(c[0] + 4, c[1] + 1);
        }
        return pm;
    }

    private Pixmap createShopMugPixmap() {
        Pixmap pm = new Pixmap(12, 12, Pixmap.Format.RGBA8888);
        Color outline = new Color(0.08f, 0.06f, 0.05f, 1f);
        Color mugBase = new Color(0.92f, 0.72f, 0.22f, 1f);
        Color mugHi   = new Color(1.0f, 0.90f, 0.52f, 1f);
        Color mugSh   = new Color(0.68f, 0.46f, 0.12f, 1f);
        Color coffee  = new Color(0.28f, 0.16f, 0.08f, 1f);
        Color steam   = new Color(0.92f, 0.96f, 1.0f, 0.70f);

        // Subtle steam wisps
        pm.setColor(steam);
        pm.drawPixel(3, 1);
        pm.drawPixel(4, 0);
        pm.drawPixel(6, 2);
        pm.drawPixel(7, 1);

        // Handle
        pm.setColor(outline);
        pm.fillRectangle(8, 5, 3, 5);
        pm.setColor(mugSh);
        pm.fillRectangle(8, 6, 2, 3);
        pm.setColor(0f, 0f, 0f, 0f);
        pm.setBlending(Pixmap.Blending.None);
        pm.drawPixel(8, 7);
        pm.setBlending(Pixmap.Blending.SourceOver);

        // Mug body
        pm.setColor(outline);
        pm.fillRectangle(1, 3, 8, 9);
        pm.setColor(mugBase);
        pm.fillRectangle(2, 4, 6, 7);
        pm.setColor(coffee);
        pm.fillRectangle(2, 4, 6, 1);
        pm.setColor(mugHi);
        pm.fillRectangle(3, 5, 1, 5);
        pm.setColor(mugSh);
        pm.fillRectangle(6, 5, 2, 6);
        pm.fillRectangle(2, 10, 6, 1);
        return pm;
    }

    private Pixmap createShopClipboardPixmap() {
        Pixmap pm = new Pixmap(16, 12, Pixmap.Format.RGBA8888);
        Color outline = new Color(0.08f, 0.06f, 0.05f, 1f);
        Color board   = new Color(0.54f, 0.34f, 0.17f, 1f);
        Color boardSh = new Color(0.36f, 0.21f, 0.10f, 1f);
        Color paper   = new Color(0.92f, 0.94f, 0.96f, 1f);
        Color paperSh = new Color(0.76f, 0.80f, 0.86f, 1f);
        Color ink     = new Color(0.24f, 0.36f, 0.52f, 1f);
        Color clip    = new Color(0.76f, 0.82f, 0.88f, 1f);

        // Flat angled clipboard resting on desk
        pm.setColor(outline);
        pm.fillRectangle(1, 4, 14, 8);
        pm.setColor(board);
        pm.fillRectangle(2, 5, 12, 6);
        pm.setColor(boardSh);
        pm.fillRectangle(2, 10, 12, 1);

        // Paper sheet + checklist lines
        pm.setColor(paper);
        pm.fillRectangle(4, 6, 9, 4);
        pm.setColor(paperSh);
        pm.fillRectangle(4, 9, 9, 1);
        pm.setColor(ink);
        pm.fillRectangle(5, 7, 5, 1);
        pm.fillRectangle(5, 8, 7, 1);

        // Metal clip on left edge
        pm.setColor(outline);
        pm.fillRectangle(2, 6, 3, 4);
        pm.setColor(clip);
        pm.fillRectangle(3, 7, 1, 2);
        return pm;
    }

    private Pixmap createSpeechTailFillPixmap() {
        // 3 frames of 14x10: [0] Straight Up, [1] Angled Left-Up, [2] Angled Right-Up
        Pixmap pm = new Pixmap(42, 10, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        int[] upL   = { 6, 5, 5, 4, 4, 3, 3, 2, 2, 1 };
        int[] upR   = { 7, 8, 8, 9, 9, 10, 10, 11, 11, 12 };
        int[] leftL = { 1, 1, 2, 2, 3, 3, 4, 4, 4, 4 };
        int[] leftR = { 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 };
        for (int y = 1; y < 10; y++) {
            int f0w = upR[y] - upL[y] - 1;
            if (f0w > 0) pm.fillRectangle(upL[y] + 1, y, f0w, 1);
            int f1w = leftR[y] - leftL[y] - 1;
            if (f1w > 0) {
                pm.fillRectangle(14 + leftL[y] + 1, y, f1w, 1);
                pm.fillRectangle(28 + (13 - leftR[y]) + 1, y, f1w, 1);
            }
        }
        return pm;
    }

    private Pixmap createSpeechTailBorderPixmap() {
        // 3 frames of 14x10: [0] Straight Up, [1] Angled Left-Up, [2] Angled Right-Up
        Pixmap pm = new Pixmap(42, 10, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        int[] upL   = { 6, 5, 5, 4, 4, 3, 3, 2, 2, 1 };
        int[] upR   = { 7, 8, 8, 9, 9, 10, 10, 11, 11, 12 };
        int[] leftL = { 1, 1, 2, 2, 3, 3, 4, 4, 4, 4 };
        int[] leftR = { 2, 3, 4, 5, 6, 7, 8, 9, 10, 11 };
        for (int y = 0; y < 10; y++) {
            pm.drawPixel(upL[y], y);
            pm.drawPixel(upR[y], y);
            pm.drawPixel(14 + leftL[y], y);
            pm.drawPixel(14 + leftR[y], y);
            pm.drawPixel(28 + (13 - leftR[y]), y);
            pm.drawPixel(28 + (13 - leftL[y]), y);
        }
        return pm;
    }

    private Pixmap createMasterCrownPixmap() {
        // 3-row (Front / Side-Right / Back) golden jeweled Master Crown (32x96 -> auto-padded to 32x120)
        Pixmap pm = new Pixmap(32, 96, Pixmap.Format.RGBA8888);
        Color outline = new Color(0.24f, 0.13f, 0.04f, 1f);
        Color gold    = new Color(0.98f, 0.78f, 0.18f, 1f);
        Color goldHi  = new Color(1.00f, 0.95f, 0.56f, 1f);
        Color goldSh  = new Color(0.76f, 0.52f, 0.08f, 1f);
        Color ruby    = new Color(0.94f, 0.22f, 0.28f, 1f);
        Color emerald = new Color(0.18f, 0.88f, 0.62f, 1f);

        for (int row = 0; row < 3; row++) {
            int y0 = row * 32;
            int x0 = (row == 1) ? 11 : 10;
            int w  = (row == 1) ? 10 : 12;

            // Outline silhouette
            pm.setColor(outline);
            pm.fillRectangle(x0, y0 + 5, w, 5);
            pm.fillRectangle(x0, y0 + 2, 3, 4);
            pm.fillRectangle(x0 + w / 2 - 1, y0 + 1, 3, 5);
            pm.fillRectangle(x0 + w - 3, y0 + 2, 3, 4);

            // Solid gold band & 3 regal spikes
            pm.setColor(gold);
            pm.fillRectangle(x0 + 1, y0 + 5, w - 2, 4);
            pm.fillRectangle(x0 + 1, y0 + 3, 1, 3);
            pm.fillRectangle(x0 + w / 2, y0 + 2, 1, 4);
            pm.fillRectangle(x0 + w - 2, y0 + 3, 1, 3);

            // Top glint & bottom shade
            pm.setColor(goldHi);
            pm.drawPixel(x0 + 1, y0 + 3);
            pm.drawPixel(x0 + w / 2, y0 + 2);
            pm.drawPixel(x0 + w - 2, y0 + 3);
            pm.fillRectangle(x0 + 1, y0 + 5, w - 2, 1);

            pm.setColor(goldSh);
            pm.fillRectangle(x0 + 1, y0 + 8, w - 2, 1);

            // Jewels on front & side views
            if (row == 0) {
                pm.setColor(ruby);
                pm.fillRectangle(x0 + 5, y0 + 6, 2, 2);
                pm.setColor(emerald);
                pm.drawPixel(x0 + 2, y0 + 6);
                pm.drawPixel(x0 + 9, y0 + 6);
            } else if (row == 1) {
                pm.setColor(ruby);
                pm.drawPixel(x0 + w - 2, y0 + 6);
                pm.setColor(emerald);
                pm.drawPixel(x0 + 4, y0 + 6);
            }
        }
        return pm;
    }

    private Pixmap createBotPixmap() {
        Pixmap pm = new Pixmap(36, 36, Pixmap.Format.RGBA8888);
        pm.setColor(new Color(0.18f, 0.8f, 0.75f, 1f));
        pm.fillCircle(18, 18, 16);
        pm.setColor(Color.BLACK);
        pm.drawCircle(18, 18, 16);
        pm.setColor(new Color(0.1f, 0.15f, 0.2f, 1f));
        pm.fillRectangle(8, 10, 20, 10);
        pm.setColor(Color.GREEN);
        pm.fillRectangle(11, 13, 5, 4);
        pm.fillRectangle(20, 13, 5, 4);
        return pm;
    }

    private void buildCustomItemSprites() {
        registerItem("Banana Peel", "items/banana_peel.png", Color.valueOf("D4AC0D"), Color.YELLOW, PixelArtGenerator.ICON_BANANA);
        registerItem("Spoiled Mango", "items/spoiled_mango.png", Color.valueOf("CA6F1E"), Color.ORANGE, PixelArtGenerator.ICON_MANGO);
        registerItem("Soda Can", "items/soda_can.png", Color.valueOf("2471A3"), Color.CYAN, PixelArtGenerator.ICON_CAN);
        registerItem("Chip Wrapper", "items/chip_wrapper.png", Color.valueOf("7D3C98"), Color.MAGENTA, PixelArtGenerator.ICON_WRAPPER);
        registerItem("Bottle (Dirty)", "items/bottle_dirty.png", Color.valueOf("616A6B"), Color.GRAY, PixelArtGenerator.ICON_BOTTLE_DIRTY);
        registerItem("Bottle (Clean)", "items/bottle_clean.png", Color.valueOf("2980B9"), Color.CYAN, PixelArtGenerator.ICON_BOTTLE_CLEAN);
        registerItem("Box (Greasy)", "items/box_greasy.png", Color.valueOf("6E5B4B"), Color.GRAY, PixelArtGenerator.ICON_BOX_GREASY);
        registerItem("Box (Clean)", "items/box_clean.png", Color.valueOf("BA681E"), Color.ORANGE, PixelArtGenerator.ICON_BOX_CLEAN);
        registerItem("Phone (Intact)", "items/phone_intact.png", Color.valueOf("D35400"), Color.RED, PixelArtGenerator.ICON_PHONE_INTACT);
        registerItem("Phone (Frame)", "items/phone_frame.png", Color.valueOf("229954"), Color.GREEN, PixelArtGenerator.ICON_PHONE_FRAME);
        registerItem("Battery (Live!)", "items/battery_live.png", Color.valueOf("C0392B"), Color.YELLOW, PixelArtGenerator.ICON_BATTERY);
        registerItem("Battery (Sealed)", "items/battery_sealed.png", Color.valueOf("1E8449"), Color.GREEN, PixelArtGenerator.ICON_BATTERY);
        registerItem("Used Syringe", "items/used_syringe.png", Color.valueOf("922B21"), Color.RED, PixelArtGenerator.ICON_SYRINGE);
        registerItem("Chem (Leaking!)", "items/chem_leaking.png", Color.valueOf("B03A2E"), Color.GREEN, PixelArtGenerator.ICON_CHEM);
        registerItem("Chem (Sealed)", "items/chem_sealed.png", Color.valueOf("196F3D"), Color.CYAN, PixelArtGenerator.ICON_CHEM);

        for (model.item.PowerUpType pt : model.item.PowerUpType.values()) {
            final model.item.PowerUpType type = pt;
            Texture tex = PixelArtGenerator.loadOrCreate(
                    "items/powerup_" + pt.name().toLowerCase() + ".png",
                    () -> createPowerUpPixmap(type));
            itemSprites.put(pt.displayTag, tex);
            powerUpOutlineMasks.put(pt, createItemGlowOutlineTexture(tex));
        }
    }

    private Texture createItemGlowOutlineTexture(Texture srcTex) {
        if (!srcTex.getTextureData().isPrepared()) {
            srcTex.getTextureData().prepare();
        }
        Pixmap src = srcTex.getTextureData().consumePixmap();
        int w = src.getWidth();
        int h = src.getHeight();
        int pad = 2;
        int ow = w + pad * 2;
        int oh = h + pad * 2;

        boolean[][] opaque = new boolean[w][h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                opaque[x][y] = (src.getPixel(x, y) & 0xFF) > 20;
            }
        }
        if (srcTex.getTextureData().disposePixmap()) {
            src.dispose();
        }

        Pixmap out = new Pixmap(ow, oh, Pixmap.Format.RGBA8888);
        out.setBlending(Pixmap.Blending.None);
        for (int oy = 0; oy < oh; oy++) {
            for (int ox = 0; ox < ow; ox++) {
                int sx = ox - pad;
                int sy = oy - pad;
                if (sx >= 0 && sx < w && sy >= 0 && sy < h && opaque[sx][sy]) continue;

                float minDist = 99f;
                for (int dy = -2; dy <= 2; dy++) {
                    int ny = sy + dy;
                    if (ny < 0 || ny >= h) continue;
                    for (int dx = -2; dx <= 2; dx++) {
                        int nx = sx + dx;
                        if (nx < 0 || nx >= w || !opaque[nx][ny]) continue;
                        float d = (float) Math.hypot(dx, dy);
                        if (d < minDist) minDist = d;
                    }
                }
                if (minDist <= 1.45f) {
                    out.setColor(1f, 1f, 1f, 1.0f); // Crisp 1px inner rim
                    out.drawPixel(ox, oy);
                } else if (minDist <= 2.35f) {
                    out.setColor(1f, 1f, 1f, 0.38f); // Soft 2px outer glow halo
                    out.drawPixel(ox, oy);
                }
            }
        }
        Texture mask = new Texture(out);
        mask.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        out.dispose();
        return mask;
    }

    public Texture getPowerUpOutlineMask(model.item.PowerUpType type) {
        return (type != null) ? powerUpOutlineMasks.get(type) : null;
    }

    private Pixmap createPowerUpPixmap(model.item.PowerUpType type) {
        Pixmap pm = new Pixmap(23, 23, Pixmap.Format.RGBA8888);
        Color out   = new Color(0.08f, 0.08f, 0.12f, 1f);
        Color gold  = new Color(1.00f, 0.84f, 0.18f, 1f);
        Color goldH = new Color(1.00f, 0.96f, 0.62f, 1f);
        Color goldS = new Color(0.72f, 0.48f, 0.08f, 1f);
        Color cyan  = new Color(0.24f, 0.90f, 1.00f, 1f);
        Color white = new Color(0.96f, 0.98f, 1.00f, 1f);

        switch (type) {
            case COFFEE -> {
                // Steaming breakroom coffee cup
                pm.setColor(new Color(0.95f, 0.98f, 1f, 0.8f));
                pm.drawPixel(8, 2); pm.drawPixel(9, 1); pm.drawPixel(13, 3); pm.drawPixel(14, 2);
                pm.setColor(out);
                pm.fillRectangle(15, 9, 4, 7);
                pm.fillRectangle(5, 6, 11, 13);
                pm.setColor(new Color(0.92f, 0.94f, 0.96f, 1f));
                pm.fillRectangle(6, 7, 9, 11);
                pm.setColor(new Color(0.76f, 0.50f, 0.24f, 1f));
                pm.fillRectangle(6, 11, 9, 4); // Sleeve
                pm.setColor(new Color(0.32f, 0.18f, 0.08f, 1f));
                pm.fillRectangle(6, 7, 9, 2); // Espresso top
                pm.setColor(new Color(0.86f, 0.88f, 0.92f, 1f));
                pm.fillRectangle(16, 10, 2, 5);
                pm.setColor(out); pm.drawPixel(16, 12);
            }
            case ENERGY_CAN -> {
                // Chrono-Can (neon violet & gold lightning bolt)
                pm.setColor(out);
                pm.fillRectangle(6, 3, 11, 17);
                pm.setColor(new Color(0.46f, 0.16f, 0.78f, 1f));
                pm.fillRectangle(7, 5, 9, 13);
                pm.setColor(new Color(0.78f, 0.84f, 0.90f, 1f));
                pm.fillRectangle(7, 4, 9, 2);
                pm.fillRectangle(7, 18, 9, 1);
                pm.setColor(gold);
                pm.fillRectangle(11, 7, 3, 2);
                pm.fillRectangle(9, 9, 4, 2);
                pm.fillRectangle(10, 11, 4, 2);
                pm.fillRectangle(9, 13, 3, 3);
                pm.setColor(goldH);
                pm.drawPixel(12, 7); pm.drawPixel(10, 10);
            }
            case SUPERCHARGER -> {
                // High-voltage gold & cyan overdrive battery
                pm.setColor(out);
                pm.fillRectangle(9, 2, 5, 3);
                pm.fillRectangle(5, 5, 13, 15);
                pm.setColor(gold);
                pm.fillRectangle(6, 6, 11, 13);
                pm.setColor(goldS);
                pm.fillRectangle(6, 16, 11, 3);
                pm.setColor(cyan);
                pm.fillRectangle(10, 3, 3, 2);
                pm.fillRectangle(8, 8, 7, 7);
                pm.setColor(white);
                pm.fillRectangle(11, 9, 1, 5);
                pm.fillRectangle(9, 11, 5, 1);
            }
            case GOLDEN_WRENCH -> {
                // Gleaming Golden Wrench
                pm.setColor(out);
                pm.fillRectangle(4, 3, 8, 7);
                pm.fillRectangle(9, 8, 5, 9);
                pm.fillRectangle(11, 15, 7, 5);
                pm.setColor(gold);
                pm.fillRectangle(5, 4, 6, 5);
                pm.fillRectangle(10, 9, 3, 7);
                pm.fillRectangle(12, 16, 5, 3);
                pm.setColor(0f, 0f, 0f, 0f);
                pm.setBlending(Pixmap.Blending.None);
                pm.fillRectangle(5, 4, 3, 3);
                pm.setBlending(Pixmap.Blending.SourceOver);
                pm.setColor(goldH);
                pm.drawPixel(9, 5); pm.drawPixel(11, 10); pm.drawPixel(15, 17);
            }
            case CRYO_EXTINGUISHER -> {
                // Frosty Cryo Tank
                pm.setColor(out);
                pm.fillRectangle(8, 2, 7, 4);
                pm.fillRectangle(6, 6, 11, 14);
                pm.setColor(new Color(0.14f, 0.66f, 0.92f, 1f));
                pm.fillRectangle(7, 7, 9, 12);
                pm.setColor(cyan);
                pm.fillRectangle(8, 8, 3, 10);
                pm.setColor(white);
                pm.fillRectangle(9, 3, 5, 2);
                pm.fillRectangle(10, 10, 3, 5);
                pm.fillRectangle(9, 12, 5, 1);
            }
            case MEDKIT -> {
                // Compliance Inspection Medkit
                pm.setColor(out);
                pm.fillRectangle(8, 4, 7, 3);
                pm.fillRectangle(3, 6, 17, 13);
                pm.setColor(white);
                pm.fillRectangle(4, 7, 15, 11);
                pm.setColor(new Color(0.86f, 0.90f, 0.94f, 1f));
                pm.fillRectangle(4, 15, 15, 3);
                pm.setColor(new Color(0.92f, 0.22f, 0.24f, 1f));
                pm.fillRectangle(10, 9, 3, 7);
                pm.fillRectangle(8, 11, 7, 3);
            }
            case GOLDEN_STAMP -> {
                // Regal 2x Golden Stamp
                pm.setColor(out);
                pm.fillRectangle(8, 3, 7, 6);
                pm.fillRectangle(9, 8, 5, 4);
                pm.fillRectangle(4, 12, 15, 7);
                pm.setColor(new Color(0.76f, 0.20f, 0.22f, 1f));
                pm.fillRectangle(9, 4, 5, 4);
                pm.setColor(gold);
                pm.fillRectangle(10, 8, 3, 4);
                pm.fillRectangle(5, 13, 13, 5);
                pm.setColor(goldH);
                pm.fillRectangle(5, 13, 13, 1);
                pm.setColor(goldS);
                pm.fillRectangle(5, 17, 13, 1);
            }
        }
        return pm;
    }

    private void registerItem(String tag, String path, Color bg, Color border, String[] grid) {
        Texture tex = PixelArtGenerator.loadOrCreate(path, () -> PixelArtGenerator.buildItemCard(bg, border, grid));
        itemSprites.put(tag, tex);
    }

    public Texture getStationSprite(model.station.StationType type) {
        return stationSprites.getOrDefault(type, whitePixel);
    }

    public Texture getBaySprite(model.item.BinType type, int fillLevel, int capacity) {
        Texture[] stages = baySprites.get(type);
        if (stages == null) return whitePixel;
        if (fillLevel <= 0) return stages[0];
        if (fillLevel >= capacity) return stages[3];
        float ratio = (float) fillLevel / Math.max(1, capacity);
        return (ratio < 0.5f) ? stages[1] : stages[2];
    }

    public Texture getItemSprite(String tag) {
        return itemSprites.getOrDefault(tag, whitePixel);
    }

    private TextureRegion[] sliceThreeRowSheet(Texture tex) {
        if (tex.getHeight() >= 3 && tex.getHeight() % 3 == 0) {
            int rowH = tex.getHeight() / 3;
            return new TextureRegion[]{
                    new TextureRegion(tex, 0, 0, tex.getWidth(), rowH),
                    new TextureRegion(tex, 0, rowH, tex.getWidth(), rowH),
                    new TextureRegion(tex, 0, rowH * 2, tex.getWidth(), rowH)
            };
        }
        TextureRegion single = new TextureRegion(tex);
        return new TextureRegion[]{ single, single, single };
    }

    private TextureRegion[] loadPlayerPartSheet(String subPath, PixelArtGenerator.PixmapBuilder builder) {
        Texture tex = PixelArtGenerator.loadOrCreate("player/parts/" + subPath, builder);
        playerPartTextures.add(tex);
        return sliceThreeRowSheet(tex);
    }

    private TextureRegion[] loadGenderedBootSheet(String subPath, String legacySubPath, PixelArtGenerator.PixmapBuilder builder) {
        FileHandle target = Gdx.files.local("src/assets/player/parts/" + subPath);
        FileHandle altTarget = Gdx.files.local("assets/player/parts/" + subPath);
        if (!target.exists() && !altTarget.exists()) {
            FileHandle legacy = Gdx.files.local("src/assets/player/parts/" + legacySubPath);
            if (!legacy.exists()) legacy = Gdx.files.local("assets/player/parts/" + legacySubPath);
            if (legacy.exists()) {
                target.parent().mkdirs();
                legacy.copyTo(target);
            }
        }
        return loadPlayerPartSheet(subPath, builder);
    }

    private TextureRegion[] loadPlayerHeadgearSheet(String subPath, PixelArtGenerator.PixmapBuilder builder) {
        // Auto-upgrades 32x96 hair/hat sheets to 32x120 (+8px headroom per row) losslessly without moving existing art
        String relPath = "player/parts/" + subPath;
        FileHandle file = Gdx.files.local("src/assets/" + relPath);
        if (!file.exists()) {
            FileHandle alt = Gdx.files.local("assets/" + relPath);
            if (alt.exists()) file = alt;
        }
        if (!file.exists()) {
            file = Gdx.files.local("src/assets/" + relPath);
            file.parent().mkdirs();
            Pixmap basePm = builder.build();
            Pixmap tallPm = padSheetHeadroom(basePm, 8);
            basePm.dispose();
            com.badlogic.gdx.graphics.PixmapIO.writePNG(file, tallPm);
            tallPm.dispose();
        } else {
            Pixmap existing = new Pixmap(file);
            if (existing.getWidth() == 32 && existing.getHeight() == 96) {
                Pixmap tallPm = padSheetHeadroom(existing, 8);
                com.badlogic.gdx.graphics.PixmapIO.writePNG(file, tallPm);
                tallPm.dispose();
            }
            existing.dispose();
        }
        Texture tex = new Texture(file);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        playerPartTextures.add(tex);
        return sliceThreeRowSheet(tex);
    }

    private TextureRegion[] loadPlayerHeadgearVariantSheet(String subPath, String seedSubPath, PixelArtGenerator.PixmapBuilder builder) {
        FileHandle target = Gdx.files.local("src/assets/player/parts/" + subPath);
        FileHandle altTarget = Gdx.files.local("assets/player/parts/" + subPath);
        if (!target.exists() && !altTarget.exists()) {
            FileHandle seed = Gdx.files.local("src/assets/player/parts/" + seedSubPath);
            if (!seed.exists()) seed = Gdx.files.local("assets/player/parts/" + seedSubPath);
            if (seed.exists()) {
                target.parent().mkdirs();
                seed.copyTo(target);
            }
        }
        return loadPlayerHeadgearSheet(subPath, builder);
    }

    private Pixmap padSheetHeadroom(Pixmap src, int extraTopPx) {
        int w = src.getWidth();
        int oldRowH = src.getHeight() / 3;
        int newRowH = oldRowH + extraTopPx;
        Pixmap dst = new Pixmap(w, newRowH * 3, Pixmap.Format.RGBA8888);
        dst.setBlending(Pixmap.Blending.None);
        for (int row = 0; row < 3; row++) {
            dst.drawPixmap(src, 0, row * newRowH + extraTopPx, 0, row * oldRowH, w, oldRowH);
        }
        return dst;
    }

    private TextureRegion[] buildDilatedMaskFromParts(String bodySubPath, String hatSubPath) {
        Pixmap bodyPm = loadPartPixmapIfExists(bodySubPath);
        Pixmap hatPm  = loadPartPixmapIfExists(hatSubPath);
        int w = 32;
        int rowH = 40; // Matches 32x120 headgear rows (+8px headroom)
        boolean[][] opaque = new boolean[w][rowH * 3];

        stampOpaqueMask(bodyPm, opaque, rowH);
        stampOpaqueMask(hatPm,  opaque, rowH);
        if (bodyPm != null) bodyPm.dispose();
        if (hatPm != null)  hatPm.dispose();

        Pixmap maskPm = new Pixmap(w, rowH * 3, Pixmap.Format.RGBA8888);
        maskPm.setColor(Color.WHITE);
        for (int row = 0; row < 3; row++) {
            int yBase = row * rowH;
            for (int ly = 0; ly < rowH; ly++) {
                for (int x = 0; x < w; x++) {
                    if (!opaque[x][yBase + ly]) continue;
                    for (int dy = -1; dy <= 1; dy++) {
                        int ny = ly + dy;
                        if (ny < 0 || ny >= rowH) continue;
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = x + dx;
                            if (nx >= 0 && nx < w) {
                                maskPm.drawPixel(nx, yBase + ny);
                            }
                        }
                    }
                }
            }
        }
        Texture tex = new Texture(maskPm);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        maskPm.dispose();
        playerPartTextures.add(tex);
        return sliceThreeRowSheet(tex);
    }

    private Pixmap loadPartPixmapIfExists(String subPath) {
        String rel = "player/parts/" + subPath;
        FileHandle fh = Gdx.files.local("src/assets/" + rel);
        if (!fh.exists()) fh = Gdx.files.local("assets/" + rel);
        return fh.exists() ? new Pixmap(fh) : null;
    }

    private void stampOpaqueMask(Pixmap src, boolean[][] dst, int dstRowH) {
        if (src == null || src.getHeight() < 3) return;
        int srcW = Math.min(32, src.getWidth());
        int srcRowH = src.getHeight() / 3;
        int yShift = Math.max(0, dstRowH - srcRowH);
        for (int row = 0; row < 3; row++) {
            for (int ly = 0; ly < srcRowH; ly++) {
                int dy = ly + yShift;
                if (dy < 0 || dy >= dstRowH) continue;
                for (int x = 0; x < srcW; x++) {
                    int rgba = src.getPixel(x, row * srcRowH + ly);
                    if ((rgba & 0xFF) > 20) {
                        dst[x][row * dstRowH + dy] = true;
                    }
                }
            }
        }
    }

    private void buildCosmeticSprites() {
        playerShadow = PixelArtGenerator.loadOrCreate("player/parts/base/shadow.png", PlayerSpriteGenerator::buildShadow);
        playerPartTextures.add(playerShadow);

        String[] bodies = { "male", "female" };
        for (int b = 0; b < 2; b++) {
            final boolean female = (b == 1);
            playerHead[b]      = loadPlayerPartSheet("base/head_" + bodies[b] + ".png", () -> PlayerSpriteGenerator.buildHead(female));
            playerBody[b]      = loadPlayerPartSheet("base/body_" + bodies[b] + ".png", () -> PlayerSpriteGenerator.buildBody(female));
            playerEyesOpen[b]  = loadPlayerPartSheet("eyes/eyes_" + bodies[b] + "_open.png",  () -> PlayerSpriteGenerator.buildEyesOpen(female));
            playerEyesBlink[b] = loadPlayerPartSheet("eyes/eyes_" + bodies[b] + "_blink.png", () -> PlayerSpriteGenerator.buildEyesBlink(female));
        }

        playerHandLeft  = loadPlayerPartSheet("base/hand_left.png",  () -> PlayerSpriteGenerator.buildHand(false));
        playerHandRight = loadPlayerPartSheet("base/hand_right.png", () -> PlayerSpriteGenerator.buildHand(true));
        for (int b = 0; b < 2; b++) {
            String g = bodies[b];
            playerBootLeft[b]        = loadGenderedBootSheet("base/boot_" + g + "_left.png",         "base/boot_left.png",         () -> PlayerSpriteGenerator.buildBoot(false));
            playerBootRight[b]       = loadGenderedBootSheet("base/boot_" + g + "_right.png",        "base/boot_right.png",        () -> PlayerSpriteGenerator.buildBoot(true));
            playerBootLeftDetail[b]  = loadGenderedBootSheet("base/boot_" + g + "_left_detail.png",  "base/boot_left_detail.png",  () -> PlayerSpriteGenerator.buildBootDetail(false));
            playerBootRightDetail[b] = loadGenderedBootSheet("base/boot_" + g + "_right_detail.png", "base/boot_right_detail.png", () -> PlayerSpriteGenerator.buildBootDetail(true));
        }

        playerEyesIris  = loadPlayerPartSheet("eyes/eyes_iris.png",  PlayerSpriteGenerator::buildEyesIris);
        playerEyesShine = loadPlayerPartSheet("eyes/eyes_shine.png", PlayerSpriteGenerator::buildEyesShine);

        String[] faceNames = { null, "blush", "freckles", "mustache", "beard", "bandage", "brows" };
        for (int f = 1; f < faceNames.length; f++) {
            final int fi = f;
            playerFaceFeatures[f] = loadPlayerPartSheet("face/face_" + faceNames[f] + ".png", () -> PlayerSpriteGenerator.buildFaceFeature(fi));
        }

        String[] hairNames = { "short", "spiky", "sweep", "ponytail", "long", "curly", "part", "bald" };
        for (int h = 0; h < hairNames.length; h++) {
            final int hi = h;
            playerHairFront[h]  = loadPlayerHeadgearSheet("hair/hair_" + hairNames[h] + ".png", () -> PlayerSpriteGenerator.buildHairFront(hi));
            playerHairDetail[h] = loadPlayerHeadgearSheet("hair/hair_" + hairNames[h] + "_detail.png", () -> PlayerSpriteGenerator.buildHairDetail(hi));
            if (h == 3 || h == 4) {
                playerHairBack[h] = loadPlayerHeadgearSheet("hair/hair_" + hairNames[h] + "_back.png", () -> PlayerSpriteGenerator.buildHairBack(hi));
            }
            playerPonytailHatFront  = loadPlayerHeadgearVariantSheet("hair/hair_ponytail_hat.png",        "hair/hair_ponytail.png",        () -> PlayerSpriteGenerator.buildHairFront(3));
            playerPonytailHatDetail = loadPlayerHeadgearVariantSheet("hair/hair_ponytail_hat_detail.png", "hair/hair_ponytail_detail.png", () -> PlayerSpriteGenerator.buildHairDetail(3));
        }

        // Andrew NPC exclusive hair sheets (auto-seeded from spiky placeholder; replace hair_andrew*.png anytime)
        andrewHairFront  = loadPlayerHeadgearVariantSheet("hair/hair_andrew.png",        "hair/hair_spiky.png",        () -> PlayerSpriteGenerator.buildHairFront(1));
        andrewHairDetail = loadPlayerHeadgearVariantSheet("hair/hair_andrew_detail.png", "hair/hair_spiky_detail.png", () -> PlayerSpriteGenerator.buildHairDetail(1));
        FileHandle andrewBackFile = Gdx.files.local("src/assets/player/parts/hair/hair_andrew_back.png");
        if (!andrewBackFile.exists()) andrewBackFile = Gdx.files.local("assets/player/parts/hair/hair_andrew_back.png");
        if (andrewBackFile.exists()) {
            andrewHairBack = loadPlayerHeadgearSheet("hair/hair_andrew_back.png", () -> PlayerSpriteGenerator.buildHairBack(3));
        }

        // CleanerBot 3-row (Front / Side-Right / Back) editable sprites
        botChassis = loadPlayerPartSheet("bot/bot_chassis.png", PlayerSpriteGenerator::buildBotChassis);
        botDetail  = loadPlayerPartSheet("bot/bot_detail.png",  PlayerSpriteGenerator::buildBotDetail);
        botEyes    = loadPlayerPartSheet("bot/bot_eyes.png",    PlayerSpriteGenerator::buildBotEyes);
        botBeacon  = loadPlayerPartSheet("bot/bot_beacon.png",  PlayerSpriteGenerator::buildBotBeacon);

        botTreadLeft  = loadPlayerPartSheet("bot/bot_tread_left.png",  () -> PlayerSpriteGenerator.buildBotTread(false));
        botTreadRight = loadPlayerPartSheet("bot/bot_tread_right.png", () -> PlayerSpriteGenerator.buildBotTread(true));
        botArmLeft    = loadPlayerPartSheet("bot/bot_arm_left.png",    () -> PlayerSpriteGenerator.buildBotArm(false));
        botArmRight   = loadPlayerPartSheet("bot/bot_arm_right.png",   () -> PlayerSpriteGenerator.buildBotArm(true));

        // Forklift Driver 3-row player-avatar format sprites + auto-built pixel outline mask
        driverBody      = loadPlayerPartSheet("driver/driver_body.png",       PlayerSpriteGenerator::buildDriverBody);
        driverEyesOpen  = loadPlayerPartSheet("driver/driver_eyes_open.png",  PlayerSpriteGenerator::buildDriverEyesOpen);
        driverEyesSleep = loadPlayerPartSheet("driver/driver_eyes_sleep.png", PlayerSpriteGenerator::buildDriverEyesSleep);
        driverHat       = loadPlayerHeadgearSheet("driver/driver_hat.png",    PlayerSpriteGenerator::buildDriverHat);
        driverHighlightMask = buildDilatedMaskFromParts("driver/driver_body.png", "driver/driver_hat.png");
        playerPonytailTie = loadPlayerHeadgearSheet("hair/hair_ponytail_tie.png", PlayerSpriteGenerator::buildHairPonytailTie);

        String[] suitNames = { "overalls", "jacket", "vest", "hoodie", "labcoat", "tshirt" };
        for (int b = 0; b < 2; b++) {
            final boolean female = (b == 1);
            for (int s = 0; s < suitNames.length; s++) {
                final int si = s;
                playerSuitBase[b][s]   = loadPlayerPartSheet("suits/suit_" + bodies[b] + "_" + suitNames[s] + ".png",
                        () -> PlayerSpriteGenerator.buildSuitBase(female, si));
                playerSuitDetail[b][s] = loadPlayerPartSheet("suits/suit_" + bodies[b] + "_" + suitNames[s] + "_detail.png",
                        () -> PlayerSpriteGenerator.buildSuitDetail(female, si));
            }
        }

        String[] eyeNames = { "shades", "goggles", "cyber", "glasses" };
        for (int e = 0; e < eyeNames.length; e++) {
            final int ei = e;
            playerEyewear[e] = loadPlayerPartSheet("eyewear/eyewear_" + eyeNames[e] + ".png", () -> PlayerSpriteGenerator.buildEyewear(ei));
        }

        String[] hatNames = { "hardhat", "cap", "beanie", "bucket", "bandana" };
        for (int h = 0; h < hatNames.length; h++) {
            final int hi = h;
            playerHats[h] = loadPlayerHeadgearSheet("hats/hat_" + hatNames[h] + ".png", () -> PlayerSpriteGenerator.buildHat(hi));
        }
        playerHats[5] = null; // "None"
        playerHats[6] = loadPlayerHeadgearSheet("hats/hat_crown.png", this::createMasterCrownPixmap);

        playerHatCapWide    = loadPlayerHeadgearSheet("hats/hat_cap_wide.png",    () -> PlayerSpriteGenerator.buildHatWide(1));
        playerHatBeanieWide = loadPlayerHeadgearSheet("hats/hat_beanie_wide.png", () -> PlayerSpriteGenerator.buildHatWide(2));
    }

    private void buildAudioWithOggOverride() {
        FileHandle audioDir = Gdx.files.local("src/assets/audio");
        FileHandle distAudioDir = Gdx.files.local("assets/audio");
        if (!audioDir.exists() && !distAudioDir.exists()) {
            (Gdx.files.local("src").exists() ? audioDir : distAudioDir).mkdirs();
        }

        sfxGrab           = loadCustomOrGenerate("sfx_grab",      () -> generateToneSound(520, 680, 0.08f));
        sfxThrow          = loadCustomOrGenerate("sfx_throw",     () -> generateToneSound(700, 280, 0.14f));
        sfxSuccess        = loadCustomOrGenerate("sfx_success",   () -> generateToneSound(440, 880, 0.18f));
        sfxError          = loadCustomOrGenerate("sfx_error",     () -> generateToneSound(220, 110, 0.28f));
        sfxClick          = loadCustomOrGenerate("sfx_click",     () -> generateToneSound(800, 900, 0.04f));
        sfxDoorSlam       = loadCustomOrGenerate("sfx_door_slam", this::generateDoorSlamSound);
        sfxVictoryFanfare = loadCustomOrGenerate("sfx_victory",     () -> generateJingle(new int[]{523, 659, 784, 1046, 784, 1046}, 0.14f));
        sfxGameOverTrack  = loadCustomOrGenerate("sfx_gameover",    () -> generateJingle(new int[]{392, 370, 349, 330, 293, 261}, 0.20f));
        sfxWasher         = loadCustomOrGenerate("sfx_washer",         this::generateWasherLoopSound);
        sfxDismantler     = loadCustomOrGenerate("sfx_dismantler",     this::generateDismantlerLoopSound);
        sfxNeutralizer    = loadCustomOrGenerate("sfx_neutralizer",    this::generateNeutralizerLoopSound);
        sfxMachineDone    = loadCustomOrGenerate("sfx_machine_done",   () -> generateJingle(new int[]{659, 880, 1175}, 0.08f));
        sfxMachineWrong   = loadCustomOrGenerate("sfx_machine_wrong",  this::generateMachineWrongSound);
        sfxMachineBreak   = loadCustomOrGenerate("sfx_machine_break",  this::generateMachineBreakSound);
        sfxForkliftStart   = loadCustomOrGenerate("sfx_forklift_start",   this::generateForkliftStartSound);
        sfxForkliftEngine  = loadCustomOrGenerate("sfx_forklift_engine",  this::generateForkliftEngineLoopSound);
        sfxForkliftPickup  = loadCustomOrGenerate("sfx_forklift_pickup",  this::generateForkliftPickupSound);
        sfxForkliftDrop    = loadCustomOrGenerate("sfx_forklift_drop",    this::generateForkliftDropSound);
        sfxForkliftStop    = loadCustomOrGenerate("sfx_forklift_stop",    this::generateForkliftStopSound);
        sfxForkliftSnore   = loadCustomOrGenerate("sfx_forklift_snore",   this::generateForkliftSnoreSound);
        sfxIncineratorBurn = loadCustomOrGenerate("sfx_incinerator_burn", this::generateIncineratorBurnSound);
        sfxBinCorrect      = loadCustomOrGenerate("sfx_bin_correct",      () -> generateJingle(new int[]{587, 880}, 0.08f));
        sfxBinWrong        = loadCustomOrGenerate("sfx_bin_wrong",        () -> generateJingle(new int[]{220, 165}, 0.12f));
        sfxIntroJump       = loadCustomOrGenerate("sfx_intro_jump",       this::generateIntroJumpSound);
        sfxIntroChime      = loadCustomOrGenerate("sfx_intro_chime",      this::generateIntroChimeSound);

        sfxCoin            = loadCustomOrGenerate("sfx_coin",             this::generateCoinSound);
        sfxCoinBounce      = loadCustomOrGenerate("sfx_coin_bounce",      this::generateCoinBounceSound);

        sfxCloudWhoosh     = loadCustomOrGenerate("sfx_cloud_whoosh",     this::generateCloudWhooshSound);

        sfxItemBounce      = loadCustomOrGenerate("sfx_item_bounce",      this::generateItemBounceSound);
        sfxItemSplash      = loadCustomOrGenerate("sfx_item_splash",      this::generateItemSplashSound);
        sfxItemZap         = loadCustomOrGenerate("sfx_item_zap",         this::generateItemZapSound);
        sfxItemSplat       = loadCustomOrGenerate("sfx_item_splat",       this::generateItemSplatSound);
        sfxFootstep        = loadCustomOrGenerate("sfx_footstep",         this::generateFootstepSound);
        sfxDash            = loadCustomOrGenerate("sfx_dash",             this::generateDashSound);

        sfxCountdownTick   = loadCustomOrGenerate("sfx_countdown_tick",   this::generateCountdownTickSound);
        sfxCountdownGo     = loadCustomOrGenerate("sfx_countdown_go",     this::generateCountdownGoSound);
        sfxRoadPave        = loadCustomOrGenerate("sfx_road_pave",        this::generateRoadPaveSound);
        sfxPowerUp         = loadCustomOrGenerate("sfx_powerup",          () -> generateJingle(new int[]{523, 659, 784, 1046}, 0.065f));
        sfxTimeStop        = loadCustomOrGenerate("sfx_time_stop",        this::generateTimeStopSound);
        sfxIceFreeze       = loadCustomOrGenerate("sfx_ice_freeze",       this::generateIceFreezeSound);

        // Dedicated Upbeat Arcade Menu & World Map BGM (bgm_menu.ogg)
        bgmMenu = loadCustomOrGenerate("bgm_menu", () -> generateStageTrack(
                new int[]{523, 659, 784, 659, 880, 784, 659, 523, 587, 698, 880, 698, 784, 659, 587, 0},
                new int[]{131, 165, 196, 165, 147, 175, 196, 131}, 6, false));

        // Chill Customize Screen BGM (bgm_customize.ogg)
        bgmCustomize = loadCustomOrGenerate("bgm_customize", () -> generateStageTrack(
                new int[]{392, 0, 494, 0, 587, 0, 494, 0, 349, 0, 440, 0, 523, 0, 440, 0},
                new int[]{98, 98, 131, 131, 87, 87, 131, 131}, 4, false));

        int[][] baseMelodies = {
                {523, 0, 659, 587, 523, 659, 784, 0, 698, 0, 659, 587, 523, 587, 659, 0},
                {440, 523, 659, 0, 587, 523, 440, 0, 392, 440, 523, 587, 659, 0, 587, 0},
                {587, 698, 880, 0, 784, 698, 659, 0, 587, 659, 698, 784, 880, 0, 784, 659},
                {659, 0, 784, 880, 987, 880, 784, 659, 587, 0, 659, 784, 659, 587, 494, 0},
                {698, 659, 587, 523, 698, 0, 880, 0, 784, 698, 659, 587, 523, 659, 587, 0}
        };
        int[][] baseBass = {
                {131, 131, 196, 196, 175, 175, 131, 196},
                {110, 110, 165, 165, 147, 147, 110, 165},
                {147, 147, 220, 220, 175, 175, 196, 196},
                {165, 165, 247, 247, 196, 196, 147, 196},
                {147, 220, 147, 220, 175, 261, 196, 147}
        };

        // Load 4 Stage Tracks (bgm_stage_1.ogg .. bgm_stage_4.ogg) with real beat/frequency analysis
        Sound[] stagePool = new Sound[4];
        for (int t = 0; t < 4; t++) {
            final int trackIdx = t;
            stagePool[t] = loadBgmWithAnalysis("bgm_stage_" + (t + 1), () -> {
                int[] mel = baseMelodies[trackIdx].clone();
                int[] bas = baseBass[trackIdx].clone();
                int tempo = 7 + trackIdx;
                return generateStageTrack(mel, bas, tempo, true);
            });
        }
        for (int i = 0; i < 20; i++) {
            // Cycles 1, 2, 3, 4 every level (change to stagePool[i / 5] for 5-level blocks instead)
            bgmStages[i] = stagePool[i % 4];
        }

        bgmLoop = bgmMenu;
    }

    private Sound generateWasherLoopSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.60f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double swirl = 0.55 + 0.45 * Math.sin(2.0 * Math.PI * (1.0 / 0.60) * t);
            double hum = Math.sin(2.0 * Math.PI * 115.0 * t) * 4200;
            double slosh = ((Math.random() - 0.5) * 6500) * swirl;
            short val = (short) Math.max(-32000, Math.min(32000, hum + slosh));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateDismantlerLoopSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.50f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double grind = 0.6 + 0.4 * Math.sin(2.0 * Math.PI * 14.0 * t);
            double saw = Math.tanh(Math.sin(2.0 * Math.PI * 190.0 * t) * 3.5) * 5200 * grind;
            double spark = ((Math.random() - 0.5) * 2400) * grind;
            short val = (short) Math.max(-32000, Math.min(32000, saw + spark));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateNeutralizerLoopSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.80f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double pulse = 0.65 + 0.35 * Math.sin(2.0 * Math.PI * 2.5 * t);
            double core = Math.sin(2.0 * Math.PI * 220.0 * t) * 4500;
            double harmonic = Math.sin(2.0 * Math.PI * 330.0 * t) * 2800;
            short val = (short) Math.max(-32000, Math.min(32000, (core + harmonic) * pulse));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateMachineWrongSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.36f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double p = (double) i / numSamples;
            double pulse = (p < 0.42 || p > 0.54) ? 1.0 : 0.15;
            double buzz = Math.tanh(Math.sin(2.0 * Math.PI * 165.0 * t) * 3.0) * 9000;
            double clash = Math.tanh(Math.sin(2.0 * Math.PI * 124.0 * t) * 2.5) * 6000;
            short val = (short) Math.max(-32000, Math.min(32000, (buzz + clash) * pulse * (1.0 - p * 0.4)));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateMachineBreakSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.65f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double freq = 420.0 * Math.pow(0.11, p);
            double powerDown = Math.tanh(Math.sin(2.0 * Math.PI * freq * t) * 2.8) * 11000 * (1.0 - p);
            double crunch = ((Math.random() - 0.5) * 18000) * Math.exp(-p * 5.0);
            short val = (short) Math.max(-32000, Math.min(32000, powerDown + crunch));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateForkliftStartSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.85f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double p = (double) i / numSamples;
            double sample;
            if (p < 0.42) {
                // Starter motor cranking 3 times before catching
                double crankEnv = Math.max(0.0, Math.sin(2.0 * Math.PI * 7.5 * t));
                double crank = Math.tanh(Math.sin(2.0 * Math.PI * (65.0 + crankEnv * 35.0) * t) * 3.0) * 10000;
                double rattle = (Math.random() - 0.5) * 3500;
                sample = (crank + rattle) * crankEnv;
            } else {
                // Diesel engine catches, revs up, then settles
                double rp = (p - 0.42) / 0.58;
                double engineFreq = (rp < 0.35) ? (70.0 + rp * 170.0) : (129.5 - (rp - 0.35) * 75.0);
                double env = Math.min(1.0, rp * 8.0) * (1.0 - rp * 0.65);
                double motor = Math.tanh(Math.sin(2.0 * Math.PI * engineFreq * t) * 3.2) * 11500;
                double sub = Math.sin(2.0 * Math.PI * (engineFreq * 0.5) * t) * 6000;
                sample = (motor + sub) * env;
            }
            short val = (short) Math.max(-32000, Math.min(32000, sample));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateForkliftEngineLoopSound() throws Exception {
        int sampleRate = 22050;
        // Exact integer cycles over 0.60s so the diesel hum loops with zero seam click
        int numSamples = (int) (sampleRate * 0.60f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double chug = 0.72 + 0.28 * Math.sin(2.0 * Math.PI * 15.0 * t);
            double core = Math.tanh(Math.sin(2.0 * Math.PI * 60.0 * t) * 2.4) * 5200.0;
            double sub  = Math.sin(2.0 * Math.PI * 30.0 * t) * 3200.0;
            double purr = Math.sin(2.0 * Math.PI * 120.0 * t) * 1800.0;
            short val = (short) Math.max(-32000, Math.min(32000, (core + sub + purr) * chug));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateForkliftPickupSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.42f);
        byte[] pcm = new byte[numSamples * 2];
        double phase = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            // Metallic fork clank at latch + rising hydraulic lift whine
            double clank = (Math.sin(2.0 * Math.PI * 220.0 * t) * 9500.0
                    + (Math.random() - 0.5) * 8000.0) * Math.exp(-p * 18.0);
            double whineFreq = 250.0 + 260.0 * Math.pow(p, 0.85);
            phase += 2.0 * Math.PI * whineFreq / sampleRate;
            double whineEnv = Math.min(1.0, p * 10.0) * (1.0 - Math.pow(p, 2.4));
            double whine = (Math.sin(phase) * 0.65 + Math.tanh(Math.sin(phase * 2.0) * 1.8) * 0.35) * 8200.0 * whineEnv;
            short val = (short) Math.max(-32000, Math.min(32000, clank + whine));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateForkliftDropSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.40f);
        byte[] pcm = new byte[numSamples * 2];
        double phase = 0.0;
        double lp = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.78 + noise * 0.22;
            double sample = 0.0;
            if (p < 0.45) {
                // Hydraulic lower + air release hiss
                double hp = p / 0.45;
                double freq = 420.0 - 210.0 * hp;
                phase += 2.0 * Math.PI * freq / sampleRate;
                double env = Math.sin(hp * Math.PI);
                sample = (Math.sin(phase) * 5800.0 + lp * 4200.0) * env;
            } else {
                // Heavy bin thud hitting the concrete floor
                double tp = (p - 0.45) / 0.55;
                double t = tp * (0.40 * 0.55);
                double thudFreq = 115.0 * Math.pow(0.38, tp);
                double thud = Math.sin(2.0 * Math.PI * thudFreq * t) * 17500.0 * Math.exp(-tp * 6.5);
                double rattle = lp * 9000.0 * Math.exp(-tp * 10.0);
                sample = thud + rattle;
            }
            short val = (short) Math.max(-32000, Math.min(32000, sample));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateForkliftStopSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.62f);
        byte[] pcm = new byte[numSamples * 2];
        double phase = 0.0;
        double lp = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double freq = 92.0 * Math.pow(0.24, p);
            phase += 2.0 * Math.PI * freq / sampleRate;
            // Sputtering deceleration pulses as cylinders wind down
            double sputter = 0.55 + 0.45 * Math.cos(2.0 * Math.PI * (12.0 - 8.5 * p) * t);
            double env = Math.pow(1.0 - p, 1.15);
            double motor = Math.tanh(Math.sin(phase) * 2.8) * 10500.0 * sputter * env;
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.85 + noise * 0.15;
            double airSigh = (p > 0.55) ? lp * 6500.0 * Math.sin(((p - 0.55) / 0.45) * Math.PI) : 0.0;
            short val = (short) Math.max(-32000, Math.min(32000, motor + airSigh));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateForkliftSnoreSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.86f);
        byte[] pcm = new byte[numSamples * 2];
        double lp = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double p = (double) i / numSamples;
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.86 + noise * 0.14;
            double sample = 0.0;
            if (p < 0.52) {
                // Raspy cartoon snore inhale ("hrrrk...")
                double ip = p / 0.52;
                double env = Math.sin(ip * Math.PI);
                double flutter = 0.55 + 0.45 * Math.sin(2.0 * Math.PI * (22.0 + 6.0 * ip) * t);
                double throat = Math.tanh(Math.sin(2.0 * Math.PI * (125.0 + 30.0 * ip) * t) * 2.0) * 6200.0;
                sample = (throat + lp * 7800.0) * flutter * env;
            } else if (p > 0.62) {
                // Soft sleepy exhale ("...pffshh")
                double ep = (p - 0.62) / 0.38;
                double env = Math.sin(ep * Math.PI);
                double sigh = Math.sin(2.0 * Math.PI * (175.0 - 55.0 * ep) * t) * 2400.0;
                sample = (lp * 6800.0 + sigh) * env;
            }
            short val = (short) Math.max(-32000, Math.min(32000, sample));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateIncineratorBurnSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.55f);
        byte[] pcm = new byte[numSamples * 2];
        double lowPass = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double env = Math.min(1.0, p * 12.0) * Math.pow(1.0 - p, 1.4);
            double noise = (Math.random() * 2.0 - 1.0);
            lowPass = lowPass * 0.84 + noise * 0.16;
            double whoosh = lowPass * 22000.0;
            double sizzle = (Math.random() > 0.94 ? noise * 11000.0 : noise * 2200.0);
            short val = (short) Math.max(-32000, Math.min(32000, (whoosh + sizzle) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateDoorSlamSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.35f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double env = Math.pow(1.0 - p, 1.8);
            double thud = Math.sin(2.0 * Math.PI * (95.0 - 55.0 * p) * i / sampleRate) * 18000;
            double clang = ((Math.random() - 0.5) * 9000) * Math.exp(-p * 6.0);
            short val = (short) Math.max(-32000, Math.min(32000, (thud + clang) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateIntroJumpSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.34f);
        byte[] pcm = new byte[numSamples * 2];
        double phase = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            // Snappy upward arcade spring sweep
            double freq = 240.0 + 660.0 * Math.pow(p, 0.72);
            phase += 2.0 * Math.PI * freq / sampleRate;
            double env = Math.min(1.0, p * 18.0) * Math.pow(1.0 - p, 1.35);
            double wave = (Math.sin(phase) * 0.72 + Math.sin(phase * 2.0) * 0.28) * 14500.0 * env;
            short val = (short) Math.max(-32000, Math.min(32000, wave));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateIntroChimeSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 1.35f);
        byte[] pcm = new byte[numSamples * 2];
        // Bright two-stage retro logo chime (G-major pickup -> shimmering C-major9 chord)
        double[] chordA = { 392.00, 493.88, 587.33 };
        double[] chordB = { 523.25, 659.25, 783.99, 1046.50, 1174.66 };
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double sample = 0.0;
            if (t < 0.16) {
                double p = t / 0.16;
                double env = Math.min(1.0, p * 12.0) * (1.0 - p * 0.45);
                for (double f : chordA) {
                    sample += Math.sin(2.0 * Math.PI * f * t) * 4200.0 * env;
                }
            } else {
                double tb = t - 0.16;
                double pb = tb / (1.35 - 0.16);
                double env = Math.min(1.0, tb * 28.0) * Math.pow(1.0 - pb, 1.65);
                for (int n = 0; n < chordB.length; n++) {
                    double f = chordB[n];
                    // Slight dual-oscillator detune gives that glossy 90s console synth shimmer
                    double osc = Math.sin(2.0 * Math.PI * f * tb) * 0.65
                            + Math.sin(2.0 * Math.PI * (f * 1.0035) * tb) * 0.35;
                    double weight = (n >= 3) ? 0.62 : 1.0;
                    sample += osc * 3400.0 * weight * env;
                }
            }
            short val = (short) Math.max(-32000, Math.min(32000, sample));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateCoinSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.22f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double freq = (t < 0.055) ? 987.77 : 1318.51; // Crisp B5 -> E6 arcade coin ping
            double env = (t < 0.055) ? Math.min(1.0, t * 80.0) : Math.pow(1.0 - (t - 0.055) / 0.165, 1.45);
            double wave = (Math.sin(2.0 * Math.PI * freq * t) * 0.72
                    + Math.sin(2.0 * Math.PI * (freq * 2.0) * t) * 0.28) * 12000.0 * env;
            short val = (short) Math.max(-32000, Math.min(32000, wave));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateCoinBounceSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.055f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double t = (double) i / sampleRate;
            double p = (double) i / numSamples;
            double env = Math.pow(1.0 - p, 2.2);
            double clink = (Math.sin(2.0 * Math.PI * 2450.0 * t) * 0.6
                    + Math.sin(2.0 * Math.PI * 3680.0 * t) * 0.4) * 9000.0 * env;
            short val = (short) Math.max(-32000, Math.min(32000, clink));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateCloudWhooshSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.42f);
        byte[] pcm = new byte[numSamples * 2];
        double lp = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double env = Math.sin(p * Math.PI); // Soft swell in & out
            double noise = Math.random() * 2.0 - 1.0;
            double cut = 0.06 + 0.16 * env;
            lp = lp * (1.0 - cut) + noise * cut;
            short val = (short) Math.max(-32000, Math.min(32000, lp * 16000.0 * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateItemBounceSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.085f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double freq = 260.0 - 150.0 * p;
            double env = Math.pow(1.0 - p, 2.0);
            double thud = Math.sin(2.0 * Math.PI * freq * t) * 14500.0;
            double tap  = ((Math.random() - 0.5) * 6000.0) * Math.exp(-p * 14.0);
            short val = (short) Math.max(-32000, Math.min(32000, (thud + tap) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateItemSplashSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.14f);
        byte[] pcm = new byte[numSamples * 2];
        double lp = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double env = Math.min(1.0, p * 22.0) * Math.pow(1.0 - p, 1.5);
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.72 + noise * 0.28;
            double bloop = Math.sin(2.0 * Math.PI * (340.0 + 480.0 * p) * t) * 5800.0 * Math.exp(-p * 6.0);
            short val = (short) Math.max(-32000, Math.min(32000, (lp * 13500.0 + bloop) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateItemZapSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.11f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double env = Math.pow(1.0 - p, 1.8);
            double buzz = Math.tanh(Math.sin(2.0 * Math.PI * (780.0 - 320.0 * p) * t) * 4.0) * 7500.0;
            double crackle = (Math.random() > 0.65 ? (Math.random() * 2.0 - 1.0) * 14000.0 : 0.0);
            short val = (short) Math.max(-32000, Math.min(32000, (buzz + crackle) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateItemSplatSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.12f);
        byte[] pcm = new byte[numSamples * 2];
        double lp = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double env = Math.min(1.0, p * 18.0) * Math.pow(1.0 - p, 1.9);
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.86 + noise * 0.14;
            double squelch = Math.sin(2.0 * Math.PI * (190.0 - 115.0 * p) * t) * 9500.0;
            short val = (short) Math.max(-32000, Math.min(32000, (squelch + lp * 13000.0) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateFootstepSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.058f);
        byte[] pcm = new byte[numSamples * 2];
        double lp = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double env = Math.min(1.0, p * 25.0) * Math.pow(1.0 - p, 2.4);
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.72 + noise * 0.28;
            double bootThud = Math.sin(2.0 * Math.PI * (145.0 - 70.0 * p) * t) * 11500.0;
            double gritTap  = lp * 6800.0 * Math.exp(-p * 9.0);
            short val = (short) Math.max(-32000, Math.min(32000, (bootThud + gritTap) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateDashSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.24f);
        byte[] pcm = new byte[numSamples * 2];
        double lpFast = 0.0;
        double lpSlow = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double noise = Math.random() * 2.0 - 1.0;
            double cutFast = 0.14 + 0.34 * Math.sin(p * Math.PI);
            lpFast = lpFast * (1.0 - cutFast) + noise * cutFast;
            lpSlow = lpSlow * 0.94 + noise * 0.06;
            // Snappy air-break pop + sweeping wind-tunnel rush
            double boomPunch = Math.sin(2.0 * Math.PI * (195.0 - 135.0 * Math.pow(p, 0.5)) * t)
                    * 13500.0 * Math.exp(-p * 10.0);
            double airWhoosh = (lpFast - lpSlow) * 24000.0
                    * Math.min(1.0, p * 16.0) * Math.pow(1.0 - p, 1.35);
            short val = (short) Math.max(-32000, Math.min(32000, boomPunch + airWhoosh));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateCountdownTickSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.28f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double env = Math.min(1.0, p * 35.0) * Math.pow(1.0 - p, 1.35);
            // Sub-bass impact slam + punchy arcade brass horn
            double slam = Math.sin(2.0 * Math.PI * (125.0 - 75.0 * Math.pow(p, 0.4)) * t) * 14000.0 * Math.exp(-p * 7.5);
            double horn = (Math.tanh(Math.sin(2.0 * Math.PI * 392.0 * t) * 2.6) * 0.65
                    + Math.tanh(Math.sin(2.0 * Math.PI * 587.33 * t) * 2.0) * 0.35) * 14500.0 * env;
            short val = (short) Math.max(-32000, Math.min(32000, slam + horn));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateCountdownGoSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.68f);
        byte[] pcm = new byte[numSamples * 2];
        double lp = 0.0;
        double[] chord = { 523.25, 659.25, 783.99, 1046.50 };
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.80 + noise * 0.20;

            // Huge opening detonation + bright victorious arcade power chord
            double boom = Math.sin(2.0 * Math.PI * (140.0 * Math.pow(0.22, p)) * t) * 16500.0 * Math.exp(-p * 5.2);
            double blastNoise = (lp * 17000.0 + noise * 5500.0) * Math.exp(-p * 6.5);
            double chordEnv = Math.min(1.0, p * 28.0) * Math.pow(1.0 - p, 1.15);
            double brass = 0.0;
            for (double f : chord) {
                brass += Math.tanh(Math.sin(2.0 * Math.PI * f * t) * 2.2) * 4600.0;
            }
            short val = (short) Math.max(-32000, Math.min(32000, boom + blastNoise + brass * chordEnv));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateIceFreezeSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.58f);
        byte[] pcm = new byte[numSamples * 2];
        double lp = 0.0;
        double[] chimes = { 1318.51, 1760.00, 2093.00, 2637.02 };
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double noise = Math.random() * 2.0 - 1.0;
            lp = lp * 0.55 + noise * 0.45;
            double frostHiss = (noise - lp) * 14500.0 * Math.min(1.0, p * 18.0) * Math.pow(1.0 - p, 1.35);
            double crystal = 0.0;
            for (int c = 0; c < chimes.length; c++) {
                double delay = c * 0.045;
                if (t >= delay) {
                    double ct = t - delay;
                    double env = Math.min(1.0, ct * 60.0) * Math.exp(-ct * 6.5);
                    crystal += Math.sin(2.0 * Math.PI * chimes[c] * ct) * 4200.0 * env;
                }
            }
            double crack = (p > 0.08 && p < 0.28 && Math.random() > 0.88) ? (noise * 12000.0) : 0.0;
            short val = (short) Math.max(-32000, Math.min(32000, frostHiss + crystal + crack));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateTimeStopSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 1.15f);
        byte[] pcm = new byte[numSamples * 2];
        double phase = 0.0;
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            // Iconic descending time-warp bass drop + slowing clock-gear ticks
            double freq = 260.0 * Math.pow(0.14, Math.pow(p, 0.72));
            phase += 2.0 * Math.PI * freq / sampleRate;
            double sub = Math.tanh(Math.sin(phase) * 3.2) * 16500.0 * Math.pow(1.0 - p, 0.65);
            double shimmer = Math.sin(2.0 * Math.PI * (880.0 - 720.0 * p) * t) * 4800.0 * Math.exp(-p * 3.2);
            double tickPhase = (t * (14.0 - 11.0 * p)) % 1.0;
            double clockTick = (tickPhase < 0.045) ? (Math.sin(2.0 * Math.PI * 1600.0 * t) * 9000.0 * (1.0 - p)) : 0.0;
            short val = (short) Math.max(-32000, Math.min(32000, sub + shimmer + clockTick));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateRoadPaveSound() throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * 0.075f);
        byte[] pcm = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            double p = (double) i / numSamples;
            double t = (double) i / sampleRate;
            double env = Math.min(1.0, p * 28.0) * Math.pow(1.0 - p, 1.85);
            // Crisp arcade tile-pop chime + subtle stone-placement thump
            double chime = (Math.sin(2.0 * Math.PI * (520.0 + 95.0 * p) * t) * 0.72
                    + Math.sin(2.0 * Math.PI * (1040.0 + 190.0 * p) * t) * 0.28) * 11500.0;
            double stone = Math.sin(2.0 * Math.PI * (180.0 - 90.0 * p) * t) * 6500.0 * Math.exp(-p * 14.0);
            short val = (short) Math.max(-32000, Math.min(32000, (chime + stone) * env));
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateJingle(int[] notes, float noteDurationSec) throws Exception {
        int sampleRate = 22050;
        int samplesPerNote = (int) (sampleRate * noteDurationSec);
        byte[] pcm = new byte[notes.length * samplesPerNote * 2];
        for (int n = 0; n < notes.length; n++) {
            int freq = notes[n];
            for (int i = 0; i < samplesPerNote; i++) {
                int idx = n * samplesPerNote + i;
                double env = Math.max(0.05, 1.0 - ((double) i / samplesPerNote));
                short val = (short) (Math.tanh(Math.sin(2.0 * Math.PI * freq * i / sampleRate) * 2.0) * 6500 * env);
                pcm[idx * 2] = (byte) (val & 0xff);
                pcm[idx * 2 + 1] = (byte) ((val >> 8) & 0xff);
            }
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateStageTrack(int[] melody, int[] bass, int stepsPerSec, boolean withHiHat) throws Exception {
        int sampleRate = 22050;
        int stepSamples = sampleRate / stepsPerSec;
        int totalSamples = melody.length * stepSamples;
        byte[] pcm = new byte[totalSamples * 2];

        for (int step = 0; step < melody.length; step++) {
            int melFreq = melody[step];
            int bassFreq = bass[(step / 2) % bass.length];
            for (int i = 0; i < stepSamples; i++) {
                int idx = step * stepSamples + i;
                double t = (double) i / sampleRate;
                double env = Math.max(0.0, 1.0 - ((double) i / stepSamples));

                double leadWave = (melFreq > 0) ? Math.tanh(Math.sin(2.0 * Math.PI * melFreq * t) * 1.8) * 2000 * env : 0;
                double bassWave = Math.sin(2.0 * Math.PI * bassFreq * t) * 2200 * Math.pow(env, 0.5);
                double hatWave = (withHiHat && step % 2 == 1 && i < stepSamples / 4) ? ((Math.random() - 0.5) * 750 * env) : 0;

                short val = (short) Math.max(-32000, Math.min(32000, leadWave + bassWave + hatWave));
                pcm[idx * 2] = (byte) (val & 0xff);
                pcm[idx * 2 + 1] = (byte) ((val >> 8) & 0xff);
            }
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound generateToneSound(double startFreq, double endFreq, float durationSec) throws Exception {
        int sampleRate = 22050;
        int numSamples = (int) (sampleRate * durationSec);
        byte[] pcm = new byte[numSamples * 2];

        double phase = 0.0;
        double attackSamples = Math.max(1.0, sampleRate * 0.003);
        for (int i = 0; i < numSamples; i++) {
            double progress = (double) i / numSamples;
            double freq = startFreq + (endFreq - startFreq) * progress;
            phase += 2.0 * Math.PI * freq / sampleRate;
            double attack = Math.min(1.0, i / attackSamples);
            double env = attack * (1.0 - progress);
            short val = (short) (Math.sin(phase) * 9000.0 * env);
            pcm[i * 2] = (byte) (val & 0xff);
            pcm[i * 2 + 1] = (byte) ((val >> 8) & 0xff);
        }
        return loadSoundFromPcm(pcm, sampleRate);
    }

    private Sound loadSoundFromPcm(byte[] pcm, int sampleRate) throws Exception {
        if (captureNextPcmAnalysis) {
            lastGeneratedAnalyzer = AudioBeatAnalyzer.analyzePcm(pcm, 1, sampleRate);
        }
        File temp = File.createTempFile("scrapyard_sfx_", ".wav");
        temp.deleteOnExit();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);

        int dataSize = pcm.length;
        dos.writeBytes("RIFF");
        dos.writeInt(Integer.reverseBytes(36 + dataSize));
        dos.writeBytes("WAVEfmt ");
        dos.writeInt(Integer.reverseBytes(16));
        dos.writeShort(Short.reverseBytes((short) 1));
        dos.writeShort(Short.reverseBytes((short) 1));
        dos.writeInt(Integer.reverseBytes(sampleRate));
        dos.writeInt(Integer.reverseBytes(sampleRate * 2));
        dos.writeShort(Short.reverseBytes((short) 2));
        dos.writeShort(Short.reverseBytes((short) 16));
        dos.writeBytes("data");
        dos.writeInt(Integer.reverseBytes(dataSize));
        dos.write(pcm);

        FileHandle fh = new FileHandle(temp);
        fh.writeBytes(baos.toByteArray(), false);
        return Gdx.audio.newSound(fh);
    }

    public void dispose() {
        fontSmall.dispose();
        fontMedium.dispose();
        fontLarge.dispose();
        whitePixel.dispose();
        ditherCheckerTexture.dispose();
        vignetteTexture.dispose();
        epilepsyBokehTexture.dispose();
        floorTileA.dispose();
        floorTileB.dispose();
        botTexture.dispose();
        incineratorTexture.dispose();
        forkliftTexture.dispose();
        for (int i = 1; i < forkliftMoveFrames.length; i++) {
            if (forkliftMoveFrames[i] != null && forkliftMoveFrames[i] != forkliftTexture) {
                forkliftMoveFrames[i].dispose();
            }
        }
        currencyIconTexture.dispose();
        beltHorizontalTexture.dispose();
        beltVerticalTexture.dispose();
        beltPlatformHorizontalTexture.dispose();
        beltPlatformVerticalTexture.dispose();
        ventPipeTexture.dispose();
        intakePipeTexture.dispose();
        intakeNozzleTexture.dispose();

        coinAnimTexture.dispose();

        sparkParticlesTexture.dispose();
        burnParticlesTexture.dispose();
        splashParticlesTexture.dispose();
        greaseParticlesTexture.dispose();
        dustParticlesTexture.dispose();
        mapSmokeParticlesTexture.dispose();
        menuBeaconTexture.dispose();
        dashConeTexture.dispose();
        dashTrailTexture.dispose();

        countdown3Texture.dispose();
        countdown2Texture.dispose();
        countdown1Texture.dispose();
        countdownGoTexture.dispose();
        stageBannerPlateTexture.dispose();

        gameoverPanelTexture.dispose();
        gameoverBannerTexture.dispose();
        victoryPanelTexture.dispose();
        victoryBannerTexture.dispose();
        gameLogoTexture.dispose();
        uiPanelFillTexture.dispose();
        uiPanelBorderTexture.dispose();
        uiHudPanelTexture.dispose();
        uiButtonNormalTexture.dispose();
        uiButtonHoverTexture.dispose();
        uiBarFrameTexture.dispose();
        uiBarFillTexture.dispose();

        menuBgTexture.dispose();
        menuStageBgTexture.dispose();
        shopBgTexture.dispose();
        shopCounterDeskTexture.dispose();
        shopDeskMugTexture.dispose();
        shopDeskClipboardTexture.dispose();
        speechTailFillTexture.dispose();
        speechTailBorderTexture.dispose();
        menuConsoleTexture.dispose();
        iconPlayTexture.dispose();
        iconSavesTexture.dispose();
        iconOptionsTexture.dispose();
        iconExitTexture.dispose();
        iconInfoTexture.dispose();
        iconSpeedBootsTexture.dispose();
        btnSpeedUpTexture.dispose();
        transitionCloudTexture.dispose();

        shutterDoorTexture.dispose();
        mapSkyBackdropTexture.dispose();
        mapHighCloudsTexture.dispose();
        mapOceanTexture.dispose();
        mapBoatDockTexture.dispose();
        mapPathBrushTexture.dispose();
        mapHorizonCloudTexture.dispose();
        mapFloatCloudTexture.dispose();
        for (int b = 0; b < 5; b++) {
            mapIslands[b].dispose();
            mapLandmarks[b].dispose();
            mapBiomeProps[b].dispose();
            mapBiomeFacilities[b].dispose();
        }
        if (customPlayerSheet != null) customPlayerSheet.dispose();
        itemSprites.values().forEach(Texture::dispose);
        powerUpOutlineMasks.values().forEach(Texture::dispose);
        stationSprites.values().forEach(Texture::dispose);
        for (Texture[] arr : baySprites.values()) {
            for (Texture t : arr) t.dispose();
        }

        for (Texture t : playerPartTextures) if (t != null) t.dispose();
    }
}