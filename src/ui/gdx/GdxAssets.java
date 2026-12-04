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
    public final Texture floorTileA;
    public final Texture floorTileB;
    public final Texture botTexture;
    public final Texture incineratorTexture;
    public final Texture forkliftTexture;
    public final Texture currencyIconTexture;
    public final Texture beltHorizontalTexture;
    public final Texture beltVerticalTexture;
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
    public final Texture menuConsoleTexture;
    public final Texture iconPlayTexture;
    public final Texture iconOptionsTexture;
    public final Texture iconExitTexture;
    public final Texture iconInfoTexture;
    public final Texture iconSpeedBootsTexture;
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
    private final Map<model.station.StationType, Texture> stationSprites = new java.util.EnumMap<>(model.station.StationType.class);
    private final Map<model.item.BinType, Texture[]> baySprites = new java.util.EnumMap<>(model.item.BinType.class);
    private final Texture[] hatSprites = new Texture[5];
    private final Texture[] eyewearSprites = new Texture[4];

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
        floorTileA = PixelArtGenerator.loadOrCreate("stations/floor_tile_a.png",
                () -> createTilePixmap(new Color(0.14f, 0.19f, 0.22f, 1f), new Color(0.12f, 0.16f, 0.19f, 1f)));
        floorTileB = PixelArtGenerator.loadOrCreate("stations/floor_tile_b.png",
                () -> createTilePixmap(new Color(0.17f, 0.22f, 0.26f, 1f), new Color(0.15f, 0.19f, 0.22f, 1f)));
        botTexture = PixelArtGenerator.loadOrCreate("player/cleaner_bot.png", this::createBotPixmap);
        incineratorTexture = PixelArtGenerator.loadOrCreate("stations/incinerator_v2.png", PixelArtGenerator::buildIncineratorSprite);
        forkliftTexture = PixelArtGenerator.loadOrCreate("stations/forklift_vehicle_v2.png", PixelArtGenerator::buildForkliftSprite);
        currencyIconTexture = PixelArtGenerator.loadOrCreate("ui/currency_icon.png", PixelArtGenerator::buildCurrencyIcon);
        beltHorizontalTexture = PixelArtGenerator.loadOrCreate("stations/belt_horizontal.png", PixelArtGenerator::buildBeltHorizontalSprite);
        beltVerticalTexture = PixelArtGenerator.loadOrCreate("stations/belt_vertical.png", PixelArtGenerator::buildBeltVerticalSprite);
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
        menuConsoleTexture = PixelArtGenerator.loadOrCreate("ui/menu_console.png", PixelArtGenerator::buildMenuConsoleSprite);
        iconPlayTexture = PixelArtGenerator.loadOrCreate("ui/icon_play.png", () -> PixelArtGenerator.buildMenuIconSprite(0));
        iconOptionsTexture = PixelArtGenerator.loadOrCreate("ui/icon_options.png", () -> PixelArtGenerator.buildMenuIconSprite(1));
        iconExitTexture = PixelArtGenerator.loadOrCreate("ui/icon_exit.png", () -> PixelArtGenerator.buildMenuIconSprite(2));
        iconInfoTexture = PixelArtGenerator.loadOrCreate("ui/icon_info.png", () -> PixelArtGenerator.buildMenuIconSprite(3));
        iconSpeedBootsTexture = PixelArtGenerator.loadOrCreate("ui/icon_speed_boots.png", PixelArtGenerator::buildSpeedBootsIcon);
        transitionCloudTexture = PixelArtGenerator.loadOrCreate("map/transition_cloud.png", PixelArtGenerator::buildTransitionCloudSprite);

        beltHorizontalTexture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
        beltVerticalTexture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.Repeat);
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

    private NinePatch makeNinePatch(Texture tex, float splitRatioX, float splitRatioY) {
        int sx = Math.max(1, Math.min((tex.getWidth() - 1) / 2, Math.round(tex.getWidth() * splitRatioX)));
        int sy = Math.max(1, Math.min((tex.getHeight() - 1) / 2, Math.round(tex.getHeight() * splitRatioY)));
        return new NinePatch(tex, sx, sx, sy, sy);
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

    public Texture getHatSprite(int styleIdx) {
        return (styleIdx >= 0 && styleIdx < hatSprites.length) ? hatSprites[styleIdx] : null;
    }

    public Texture getEyewearSprite(int visorIdx) {
        return (visorIdx >= 0 && visorIdx < eyewearSprites.length) ? eyewearSprites[visorIdx] : null;
    }

    private void buildCosmeticSprites() {
        FileHandle cosDir = Gdx.files.local("src/assets/player/cosmetics");
        if (!cosDir.exists()) cosDir.mkdirs();

        hatSprites[0] = PixelArtGenerator.loadOrCreate("player/cosmetics/hat_hardhat.png", this::buildHardhatPixmap);
        hatSprites[1] = PixelArtGenerator.loadOrCreate("player/cosmetics/hat_cap.png",     this::buildCapPixmap);
        hatSprites[2] = PixelArtGenerator.loadOrCreate("player/cosmetics/hat_beanie.png",  this::buildBeaniePixmap);
        hatSprites[3] = PixelArtGenerator.loadOrCreate("player/cosmetics/hat_bucket.png",  this::buildBucketHatPixmap);
        hatSprites[4] = PixelArtGenerator.loadOrCreate("player/cosmetics/hat_bandana.png", this::buildBandanaPixmap);

        eyewearSprites[0] = PixelArtGenerator.loadOrCreate("player/cosmetics/eyewear_shades.png",  this::buildShadesPixmap);
        eyewearSprites[1] = PixelArtGenerator.loadOrCreate("player/cosmetics/eyewear_goggles.png", this::buildGogglesPixmap);
        eyewearSprites[2] = PixelArtGenerator.loadOrCreate("player/cosmetics/eyewear_cyber.png",   this::buildCyberVisorPixmap);
        eyewearSprites[3] = PixelArtGenerator.loadOrCreate("player/cosmetics/eyewear_glasses.png", this::buildRoundGlassesPixmap);
    }

    private Pixmap buildHardhatPixmap() {
        Pixmap pm = new Pixmap(40, 22, Pixmap.Format.RGBA8888);
        Color out = Color.BLACK, base = new Color(0.88f, 0.88f, 0.88f, 1f),
                hi = Color.WHITE, sh = new Color(0.68f, 0.68f, 0.68f, 1f);
        // Rounded dome outline + body
        pm.setColor(out);  pm.fillRectangle(10, 4, 20, 2); pm.fillRectangle(7, 6, 26, 9);
        pm.setColor(base); pm.fillRectangle(11, 5, 18, 2); pm.fillRectangle(8, 7, 24, 8);
        pm.setColor(sh);   pm.fillRectangle(8, 12, 24, 3);
        // Central safety crest ridge
        pm.setColor(out);  pm.fillRectangle(16, 2, 8, 12);
        pm.setColor(hi);   pm.fillRectangle(17, 3, 6, 11);
        // Wide safety brim
        pm.setColor(out);  pm.fillRectangle(3, 14, 34, 5);
        pm.setColor(hi);   pm.fillRectangle(4, 15, 32, 2);
        pm.setColor(sh);   pm.fillRectangle(4, 17, 32, 1);
        return pm;
    }

    private Pixmap buildCapPixmap() {
        Pixmap pm = new Pixmap(40, 22, Pixmap.Format.RGBA8888);
        Color out = Color.BLACK, base = new Color(0.90f, 0.90f, 0.90f, 1f),
                hi = Color.WHITE, sh = new Color(0.65f, 0.65f, 0.65f, 1f);
        // Crown + top button
        pm.setColor(out);  pm.fillRectangle(17, 4, 4, 2);
        pm.setColor(out);  pm.fillRectangle(9, 6, 20, 2); pm.fillRectangle(7, 8, 24, 8);
        pm.setColor(base); pm.fillRectangle(10, 7, 18, 2); pm.fillRectangle(8, 9, 22, 6);
        pm.setColor(hi);   pm.fillRectangle(19, 8, 9, 6); // Front panel highlight
        pm.setColor(sh);   pm.fillRectangle(8, 13, 22, 2);
        // Extended curved bill pointing right (flips automatically when facing left)
        pm.setColor(out);  pm.fillRectangle(7, 14, 31, 4); pm.fillRectangle(26, 17, 11, 2);
        pm.setColor(sh);   pm.fillRectangle(8, 15, 29, 2);
        pm.setColor(hi);   pm.fillRectangle(22, 15, 13, 1);
        return pm;
    }

    private Pixmap buildBeaniePixmap() {
        Pixmap pm = new Pixmap(40, 22, Pixmap.Format.RGBA8888);
        Color out = Color.BLACK, base = new Color(0.86f, 0.86f, 0.86f, 1f),
                hi = Color.WHITE, sh = new Color(0.62f, 0.62f, 0.62f, 1f);
        // Top pom-pom
        pm.setColor(out);  pm.fillRectangle(17, 1, 6, 5);
        pm.setColor(hi);   pm.fillRectangle(18, 2, 4, 3);
        // Knit dome
        pm.setColor(out);  pm.fillRectangle(10, 5, 20, 2); pm.fillRectangle(7, 7, 26, 7);
        pm.setColor(base); pm.fillRectangle(11, 6, 18, 2); pm.fillRectangle(8, 8, 24, 6);
        // Ribbed knit stripes
        pm.setColor(sh);
        for (int rx = 10; rx <= 28; rx += 4) pm.fillRectangle(rx, 7, 1, 7);
        // Thick folded cuff
        pm.setColor(out);  pm.fillRectangle(6, 13, 28, 6);
        pm.setColor(hi);   pm.fillRectangle(7, 14, 26, 4);
        pm.setColor(sh);
        for (int rx = 9; rx <= 30; rx += 3) pm.fillRectangle(rx, 14, 1, 4);
        return pm;
    }

    private Pixmap buildBucketHatPixmap() {
        Pixmap pm = new Pixmap(40, 22, Pixmap.Format.RGBA8888);
        Color out = Color.BLACK, base = new Color(0.88f, 0.88f, 0.88f, 1f),
                hi = Color.WHITE, sh = new Color(0.60f, 0.60f, 0.60f, 1f);
        // Flat-top tapered crown
        pm.setColor(out);  pm.fillRectangle(10, 4, 20, 10); pm.fillRectangle(8, 8, 24, 6);
        pm.setColor(base); pm.fillRectangle(11, 5, 18, 8);  pm.fillRectangle(9, 9, 22, 4);
        pm.setColor(hi);   pm.fillRectangle(11, 5, 18, 2);
        // Hatband stripe
        pm.setColor(sh);   pm.fillRectangle(9, 11, 22, 2);
        // Wide sloping brim
        pm.setColor(out);  pm.fillRectangle(4, 13, 32, 4); pm.fillRectangle(2, 16, 36, 3);
        pm.setColor(base); pm.fillRectangle(5, 14, 30, 2); pm.fillRectangle(3, 17, 34, 1);
        return pm;
    }

    private Pixmap buildBandanaPixmap() {
        Pixmap pm = new Pixmap(40, 22, Pixmap.Format.RGBA8888);
        Color out = Color.BLACK, base = new Color(0.92f, 0.92f, 0.92f, 1f),
                hi = Color.WHITE, sh = new Color(0.62f, 0.62f, 0.62f, 1f);
        // Forehead wrap strip (leaves top hair visible!)
        pm.setColor(out);  pm.fillRectangle(6, 12, 28, 7);
        pm.setColor(base); pm.fillRectangle(7, 13, 26, 5);
        pm.setColor(hi);   pm.fillRectangle(7, 13, 26, 1);
        pm.setColor(sh);   pm.fillRectangle(7, 17, 26, 1);
        // Side knot + trailing cloth tails
        pm.setColor(out);  pm.fillRectangle(33, 12, 4, 4); pm.fillRectangle(35, 15, 4, 5);
        pm.setColor(base); pm.fillRectangle(34, 13, 2, 2); pm.fillRectangle(36, 16, 2, 3);
        return pm;
    }

    private Pixmap buildShadesPixmap() {
        Pixmap pm = new Pixmap(32, 12, Pixmap.Format.RGBA8888);
        Color frame = new Color(0.14f, 0.16f, 0.20f, 1f);
        Color lens = new Color(0.05f, 0.06f, 0.09f, 0.96f);
        Color glint = new Color(0.82f, 0.94f, 1.0f, 0.85f);
        // Double aviator brow bar + bridge + side arms
        pm.setColor(frame);
        pm.fillRectangle(0, 2, 32, 2);
        pm.fillRectangle(13, 4, 6, 1);
        // Left & right teardrop frames
        pm.fillRectangle(2, 2, 12, 7); pm.fillRectangle(3, 9, 9, 2);
        pm.fillRectangle(18, 2, 12, 7); pm.fillRectangle(20, 9, 9, 2);
        // Dark tinted lenses
        pm.setColor(lens);
        pm.fillRectangle(3, 3, 10, 6); pm.fillRectangle(4, 9, 7, 1);
        pm.fillRectangle(19, 3, 10, 6); pm.fillRectangle(21, 9, 7, 1);
        // Crisp diagonal specular glints
        pm.setColor(glint);
        pm.drawPixel(5, 4); pm.drawPixel(6, 4); pm.drawPixel(4, 5); pm.drawPixel(5, 5); pm.drawPixel(4, 6);
        pm.drawPixel(21, 4); pm.drawPixel(22, 4); pm.drawPixel(20, 5); pm.drawPixel(21, 5); pm.drawPixel(20, 6);
        return pm;
    }

    private Pixmap buildGogglesPixmap() {
        Pixmap pm = new Pixmap(32, 12, Pixmap.Format.RGBA8888);
        Color strap = new Color(0.22f, 0.25f, 0.30f, 1f);
        Color rim = new Color(0.75f, 0.80f, 0.85f, 1f);
        Color glass = new Color(0.32f, 0.82f, 0.98f, 0.82f);
        // Head strap
        pm.setColor(strap); pm.fillRectangle(0, 4, 32, 4);
        // Outer metallic rings
        pm.setColor(Color.BLACK);
        pm.fillRectangle(2, 1, 13, 10); pm.fillRectangle(17, 1, 13, 10);
        pm.setColor(rim);
        pm.fillRectangle(3, 2, 11, 8); pm.fillRectangle(18, 2, 11, 8);
        // Translucent cyan safety lenses + shine
        pm.setColor(glass);
        pm.fillRectangle(5, 3, 7, 6); pm.fillRectangle(20, 3, 7, 6);
        pm.setColor(Color.WHITE);
        pm.fillRectangle(6, 4, 2, 2); pm.fillRectangle(21, 4, 2, 2);
        return pm;
    }

    private Pixmap buildCyberVisorPixmap() {
        Pixmap pm = new Pixmap(32, 12, Pixmap.Format.RGBA8888);
        Color rim = new Color(0.10f, 0.14f, 0.20f, 1f);
        Color neon = new Color(0.08f, 0.88f, 0.98f, 0.92f);
        Color core = new Color(0.78f, 1.0f, 1.0f, 1f);
        // Sleek wrap-around frame with center nose notch
        pm.setColor(rim);
        pm.fillRectangle(1, 2, 30, 6);
        pm.fillRectangle(3, 8, 10, 2);
        pm.fillRectangle(19, 8, 10, 2);
        // Glowing holographic glass + horizontal scan line
        pm.setColor(neon);
        pm.fillRectangle(2, 3, 28, 4);
        pm.fillRectangle(4, 7, 8, 2);
        pm.fillRectangle(20, 7, 8, 2);
        pm.setColor(core);
        pm.fillRectangle(3, 4, 26, 1);
        return pm;
    }

    private Pixmap buildRoundGlassesPixmap() {
        Pixmap pm = new Pixmap(32, 12, Pixmap.Format.RGBA8888);
        Color frame = new Color(0.16f, 0.14f, 0.18f, 1f);
        Color tint = new Color(0.85f, 0.95f, 1.0f, 0.22f);
        pm.setColor(frame);
        pm.fillRectangle(0, 4, 3, 2); pm.fillRectangle(29, 4, 3, 2); pm.fillRectangle(13, 5, 6, 1);
        // Left & right thin frames (centers stay clear so eye color shows!)
        pm.drawRectangle(3, 2, 11, 8);
        pm.drawRectangle(18, 2, 11, 8);
        pm.setColor(tint);
        pm.fillRectangle(4, 3, 9, 6); pm.fillRectangle(19, 3, 9, 6);
        pm.setColor(new Color(1f, 1f, 1f, 0.75f));
        pm.drawPixel(5, 4); pm.drawPixel(20, 4);
        return pm;
    }

    private void buildAudioWithOggOverride() {
        FileHandle audioDir = Gdx.files.local("src/assets/audio");
        if (!audioDir.exists()) audioDir.mkdirs();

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

        for (int i = 0; i < numSamples; i++) {
            double progress = (double) i / numSamples;
            double freq = startFreq + (endFreq - startFreq) * progress;
            double env = 1.0 - progress;
            short val = (short) (Math.sin(2.0 * Math.PI * freq * i / sampleRate) * 14000 * env);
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
        floorTileA.dispose();
        floorTileB.dispose();
        botTexture.dispose();
        incineratorTexture.dispose();
        forkliftTexture.dispose();
        currencyIconTexture.dispose();
        beltHorizontalTexture.dispose();
        beltVerticalTexture.dispose();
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
        menuConsoleTexture.dispose();
        iconPlayTexture.dispose();
        iconOptionsTexture.dispose();
        iconExitTexture.dispose();
        iconInfoTexture.dispose();
        iconSpeedBootsTexture.dispose();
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
        stationSprites.values().forEach(Texture::dispose);
        for (Texture[] arr : baySprites.values()) {
            for (Texture t : arr) t.dispose();
        }

        for (Texture t : hatSprites) if (t != null) t.dispose();
        for (Texture t : eyewearSprites) if (t != null) t.dispose();
    }
}