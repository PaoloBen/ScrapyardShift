package model.save;

import game.GameController;
import model.bot.CleanerBot;
import model.player.OperatorCosmetics;
import model.player.Player;
import model.shop.UpgradeShop;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

public class SaveManager {
    private static final File SAVE_DIR = new File(System.getProperty("user.dir")).getAbsoluteFile();
    private static final String LAST_SLOT_FILE = new File(SAVE_DIR, "scrapyard_last_slot.properties").getAbsolutePath();
    private static int activeSlot = 1;

    private static final String LINKED_FILE_KEY = "linkedExportFile";

    private static String getSlotFilename(int slot) {
        int s = Math.max(1, Math.min(5, slot));
        return new File(SAVE_DIR, "scrapyard_slot_" + s + ".properties").getAbsolutePath();
    }

    private static int readLastSlot() {
        File file = new File(LAST_SLOT_FILE);
        if (!file.exists()) return 1;
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            props.load(in);
            int s = Integer.parseInt(props.getProperty("lastSlot", "1"));
            return Math.max(1, Math.min(5, s));
        } catch (Exception e) {
            return 1;
        }
    }

    private static void writeLastSlot(int slot) {
        int s = Math.max(1, Math.min(5, slot));
        Properties props = new Properties();
        props.setProperty("lastSlot", String.valueOf(s));
        try (FileOutputStream out = new FileOutputStream(LAST_SLOT_FILE)) {
            props.store(out, "Scrapyard Shift Last Active Slot");
        } catch (Exception ignored) {}
    }

    public static int getActiveSlot() { return activeSlot; }
    public static void setActiveSlot(int slot) {
        activeSlot = Math.max(1, Math.min(5, slot));
        writeLastSlot(activeSlot);
    }

    public static boolean slotExists(int slot) {
        return new File(getSlotFilename(slot)).exists();
    }

    public static void createNewSlot(int slot, GameController controller) {
        activeSlot = Math.max(1, Math.min(5, slot));
        controller.resetToBrandNewSave();
        saveSlot(activeSlot, controller);
    }

    public static void deleteSlot(int slot) {
        File file = new File(getSlotFilename(slot));
        if (file.exists()) {
            file.delete();
        }
    }

    public static void save(GameController controller) {
        saveSlot(activeSlot, controller);
    }

    public static void saveSlot(int slot, GameController controller) {
        activeSlot = Math.max(1, Math.min(5, slot));
        Properties props = new Properties();
        Player p = controller.getPlayer();
        OperatorCosmetics cos = p.getCosmetics();
        UpgradeShop shop = controller.getShop();
        CleanerBot bot = controller.getCleanerBot();

        props.setProperty("levelIndex", String.valueOf(controller.getCurrentLevelIndex()));
        props.setProperty("maxUnlockedLevel", String.valueOf(controller.getMaxUnlockedLevel()));
        props.setProperty("hasActiveRun", String.valueOf(controller.hasActiveRun()));
        props.setProperty("transportedTrash", String.valueOf(controller.getTransportedTrash()));
        props.setProperty("score", String.valueOf(p.getScore()));
        props.setProperty("credits", String.valueOf(p.getCredits()));
        props.setProperty("botLevel", String.valueOf(Math.max(bot.getLevel(), shop.getPurchasedBotLevel())));
        props.setProperty("bootsLevel", String.valueOf(Math.max(shop.getBootsLevel(), shop.getPurchasedBootsLevel())));
        props.setProperty("stationLevel", String.valueOf(Math.max(shop.getStationLevel(), shop.getPurchasedStationLevel())));
        props.setProperty("hopperLevel", String.valueOf(Math.max(shop.getHopperLevel(), shop.getPurchasedHopperLevel())));
        StringBuilder loadoutCsv = new StringBuilder();
        for (model.item.PowerUpType pt : shop.getQueuedLoadoutPowerUps()) {
            if (loadoutCsv.length() > 0) loadoutCsv.append(",");
            loadoutCsv.append(pt.name());
        }
        props.setProperty("queuedLoadoutPowerUp", loadoutCsv.toString());

        saveCosmeticsProps(props, "", cos);

        OperatorCosmetics cos2 = controller.getPlayer2().getCosmetics();
        props.setProperty("p1Customized", String.valueOf(controller.isP1Customized()));
        props.setProperty("p2Customized", String.valueOf(controller.isP2Customized()));
        saveCosmeticsProps(props, "p2_", cos2);

        props.setProperty("botPriority", bot.getPriority().name());
        props.setProperty("botSortBins", String.valueOf(bot.isSortBinsEnabled()));
        props.setProperty("botProcessMachines", String.valueOf(bot.isProcessMachinesEnabled()));
        props.setProperty("botWakeForklift", String.valueOf(bot.isWakeForkliftEnabled()));
        props.setProperty("tutSortingDone",     String.valueOf(controller.isTutSortingDone()));
        props.setProperty("tutDismantlerDone",  String.valueOf(controller.isTutDismantlerDone()));
        props.setProperty("tutWasherDone",      String.valueOf(controller.isTutWasherDone()));
        props.setProperty("tutNeutralizerDone", String.valueOf(controller.isTutNeutralizerDone()));
        props.setProperty("tutSpeedUpDone",     String.valueOf(controller.isTutSpeedUpDone()));
        props.setProperty("tutShopDone",        String.valueOf(controller.isTutShopDone()));
        props.setProperty("tutShopPowerUpDone", String.valueOf(controller.isTutShopPowerUpDone()));
        props.setProperty("tutEndlessDone",     String.valueOf(controller.isTutEndlessDone()));
        props.setProperty("campaignCompleted",  String.valueOf(controller.isCampaignCompleted()));
        props.setProperty("bestEndlessScore",   String.valueOf(controller.getBestEndlessScore()));
        props.setProperty("bestEndlessHaul",    String.valueOf(controller.getBestEndlessHaul()));
        props.setProperty("bestEndlessWave",    String.valueOf(controller.getBestEndlessWave()));

        String existingLink = readLinkedFilePath(activeSlot);
        if (existingLink != null && !existingLink.isEmpty()) {
            props.setProperty(LINKED_FILE_KEY, existingLink);
        }

        try (FileOutputStream out = new FileOutputStream(getSlotFilename(activeSlot))) {
            props.store(out, "Scrapyard Shift Save Slot " + activeSlot);
            writeLastSlot(activeSlot);
        } catch (Exception ignored) {}
    }

    public static void load(GameController controller) {
        File legacy = new File(SAVE_DIR, "scrapyard_save.properties");
        File slot1 = new File(getSlotFilename(1));
        if (legacy.exists() && !slot1.exists()) {
            legacy.renameTo(slot1);
        }
        activeSlot = readLastSlot();
        if (slotExists(activeSlot)) {
            loadSlot(activeSlot, controller);
            return;
        }
        // Fallback to the first existing slot if the last-used slot was deleted
        for (int s = 1; s <= 5; s++) {
            if (slotExists(s)) {
                loadSlot(s, controller);
                return;
            }
        }
        activeSlot = 1;
        controller.resetToBrandNewSave();
    }

    public static boolean loadSlot(int slot, GameController controller) {
        activeSlot = Math.max(1, Math.min(5, slot));
        File file = new File(getSlotFilename(activeSlot));
        if (!file.exists()) return false;

        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            props.load(in);

            Player p = controller.getPlayer();
            OperatorCosmetics cos = p.getCosmetics();
            UpgradeShop shop = controller.getShop();
            CleanerBot bot = controller.getCleanerBot();

            int savedLvl = Integer.parseInt(props.getProperty("levelIndex", "0"));
            int savedMaxLvl = Integer.parseInt(props.getProperty("maxUnlockedLevel", String.valueOf(savedLvl)));
            boolean activeRun = Boolean.parseBoolean(props.getProperty("hasActiveRun", "false"));
            int savedScore = Integer.parseInt(props.getProperty("score", "0"));
            int savedHaul = Integer.parseInt(props.getProperty("transportedTrash", "0"));

            controller.loadSavedProgress(savedLvl, savedScore);
            controller.setMaxUnlockedLevel(Math.max(savedLvl, savedMaxLvl));
            controller.setHasActiveRun(activeRun || savedMaxLvl > 0 || savedScore > 0 || savedHaul > 0);
            controller.setTransportedTrash(savedHaul);

            p.setCredits(Integer.parseInt(props.getProperty("credits", "0")));
            int savedBotLv = Integer.parseInt(props.getProperty("botLevel", "0"));
            bot.setLevel(savedBotLv);
            shop.syncBotSavedLevel(savedBotLv);

            bot.setSortBinsEnabled(Boolean.parseBoolean(props.getProperty("botSortBins", "true")));
            bot.setProcessMachinesEnabled(Boolean.parseBoolean(props.getProperty("botProcessMachines", "true")));
            bot.setWakeForkliftEnabled(Boolean.parseBoolean(props.getProperty("botWakeForklift", "true")));
            try {
                bot.setPriority(CleanerBot.BotPriority.valueOf(props.getProperty("botPriority", "BALANCED")));
            } catch (IllegalArgumentException ignored) {
                bot.setPriority(CleanerBot.BotPriority.BALANCED);
            }

            int boots = Integer.parseInt(props.getProperty("bootsLevel", "0"));
            int station = Integer.parseInt(props.getProperty("stationLevel", "0"));
            int hopper = Integer.parseInt(props.getProperty("hopperLevel", "0"));
            shop.applySavedLevels(boots, station, hopper, p, controller.getBays());
            String savedLoadout = props.getProperty("queuedLoadoutPowerUp", "").trim();
            java.util.List<model.item.PowerUpType> loadedPowerUps = new java.util.ArrayList<>();
            if (!savedLoadout.isEmpty()) {
                for (String token : savedLoadout.split(",")) {
                    String clean = token.trim();
                    if (clean.isEmpty()) continue;
                    try {
                        loadedPowerUps.add(model.item.PowerUpType.valueOf(clean));
                    } catch (IllegalArgumentException ignored) {}
                }
            }
            shop.setQueuedLoadoutPowerUps(loadedPowerUps);

            loadCosmeticsProps(props, "", cos, 0, 0, 2, 4, 0, 0);
            loadCosmeticsProps(props, "p2_", controller.getPlayer2().getCosmetics(), 1, 1, 2, 4, 1, 3);
            boolean defaultP1Done = controller.hasActiveRun();
            controller.setP1Customized(Boolean.parseBoolean(props.getProperty("p1Customized", String.valueOf(defaultP1Done))));
            controller.setP2Customized(Boolean.parseBoolean(props.getProperty("p2Customized", "false")));

            int effMax = Math.max(savedLvl, savedMaxLvl);
            controller.setTutSortingDone(Boolean.parseBoolean(props.getProperty("tutSortingDone", String.valueOf(effMax >= 1))));
            controller.setTutDismantlerDone(Boolean.parseBoolean(props.getProperty("tutDismantlerDone", String.valueOf(effMax >= model.level.FacilityLevel.DISMANTLER_UNLOCK_LEVEL))));
            controller.setTutWasherDone(Boolean.parseBoolean(props.getProperty("tutWasherDone", String.valueOf(effMax >= model.level.FacilityLevel.WASHER_UNLOCK_LEVEL))));
            controller.setTutNeutralizerDone(Boolean.parseBoolean(props.getProperty("tutNeutralizerDone", String.valueOf(effMax >= model.level.FacilityLevel.NEUTRALIZER_UNLOCK_LEVEL))));
            controller.setTutSpeedUpDone(Boolean.parseBoolean(props.getProperty("tutSpeedUpDone", String.valueOf(effMax >= 1))));
            controller.setTutShopDone(Boolean.parseBoolean(props.getProperty("tutShopDone", String.valueOf(effMax >= 2))));
            controller.setTutShopPowerUpDone(Boolean.parseBoolean(props.getProperty("tutShopPowerUpDone", "false")));
            controller.setTutEndlessDone(Boolean.parseBoolean(props.getProperty("tutEndlessDone", "false")));
            controller.setCampaignCompleted(Boolean.parseBoolean(props.getProperty("campaignCompleted", "false")));
            controller.setBestEndlessScore(Integer.parseInt(props.getProperty("bestEndlessScore", "0")));
            controller.setBestEndlessHaul(Integer.parseInt(props.getProperty("bestEndlessHaul", "0")));
            controller.setBestEndlessWave(Integer.parseInt(props.getProperty("bestEndlessWave", "0")));
            writeLastSlot(activeSlot);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static File getDocumentsSavesDir() {
        File docsDir = null;
        try {
            docsDir = javax.swing.filechooser.FileSystemView.getFileSystemView().getDefaultDirectory();
        } catch (Throwable ignored) {}
        if (docsDir == null || !docsDir.exists()) {
            docsDir = new File(System.getProperty("user.home"), "Documents");
        }
        File savesDir = new File(new File(docsDir, "ScrapyardShift"), "Saves");
        if (!savesDir.exists()) {
            savesDir.mkdirs();
        }
        return savesDir;
    }

    private static String readLinkedFilePath(int slot) {
        File file = new File(getSlotFilename(slot));
        if (!file.exists()) return null;
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            props.load(in);
            String path = props.getProperty(LINKED_FILE_KEY, "").trim();
            return path.isEmpty() ? null : path;
        } catch (Exception e) {
            return null;
        }
    }

    private static void writeLinkedFilePath(int slot, File externalFile) {
        if (externalFile == null) return;
        File slotFile = new File(getSlotFilename(slot));
        if (!slotFile.exists()) return;
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(slotFile)) {
            props.load(in);
        } catch (Exception e) {
            return;
        }
        props.setProperty(LINKED_FILE_KEY, externalFile.getAbsolutePath());
        try (FileOutputStream out = new FileOutputStream(slotFile)) {
            props.store(out, "Scrapyard Shift Save Slot " + Math.max(1, Math.min(5, slot)));
        } catch (Exception ignored) {}
    }

    public static File getDefaultExportFile(int slot) {
        int s = Math.max(1, Math.min(5, slot));
        return new File(getDocumentsSavesDir(), "scrapyard_slot_" + s + ".scysave");
    }

    public static File getLinkedExportFile(int slot) {
        String savedPath = readLinkedFilePath(slot);
        if (savedPath != null) {
            File f = new File(savedPath);
            if (f.getParentFile() != null && f.getParentFile().exists()) {
                return f;
            }
        }
        File fallback = getDefaultExportFile(slot);
        return fallback.exists() ? fallback : null;
    }

    public static File saveSlotAndSyncExport(int slot, GameController controller) {
        saveSlot(slot, controller);
        File target = getLinkedExportFile(slot);
        if (target == null) {
            target = getDefaultExportFile(slot);
        }
        return exportSlotToFile(slot, target) ? target : null;
    }

    public static boolean exportSlotToFile(int slot, File destFile) {
        if (destFile == null) return false;
        File src = new File(getSlotFilename(slot));
        if (!src.exists()) return false;
        try {
            File parent = destFile.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            java.nio.file.Files.copy(src.toPath(), destFile.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            writeLinkedFilePath(slot, destFile);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean importSlotFromFile(int targetSlot, File srcFile, GameController controller) {
        if (srcFile == null || !srcFile.exists() || !srcFile.isFile()) return false;
        Properties check = new Properties();
        try (FileInputStream in = new FileInputStream(srcFile)) {
            check.load(in);
            if (!check.containsKey("levelIndex") && !check.containsKey("credits") && !check.containsKey("score")) {
                return false;
            }
            File dest = new File(getSlotFilename(targetSlot));
            java.nio.file.Files.copy(srcFile.toPath(), dest.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            writeLinkedFilePath(targetSlot, srcFile);
            return loadSlot(targetSlot, controller);
        } catch (Exception e) {
            return false;
        }
    }

    public static String getSlotSummary(int slot) {
        File file = new File(getSlotFilename(slot));
        if (!file.exists()) {
            return "SAVE " + slot + "  --  [ EMPTY SLOT ]";
        }
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            props.load(in);
            int unlocked = Integer.parseInt(props.getProperty("maxUnlockedLevel",
                    props.getProperty("levelIndex", "0"))) + 1;
            int score = Integer.parseInt(props.getProperty("score", "0"));
            int credits = Integer.parseInt(props.getProperty("credits", "0"));
            int botLv = Integer.parseInt(props.getProperty("botLevel", "0"));
            boolean cleared = Boolean.parseBoolean(props.getProperty("campaignCompleted", "false"));
            int bestEndless = Integer.parseInt(props.getProperty("bestEndlessScore", "0"));
            String clearTag = cleared ? " [MASTER]" : "";
            String extraPart = (bestEndless > 0)
                    ? String.format(java.util.Locale.US, "  |  Endless: %,d", bestEndless)
                    : ((botLv > 0) ? ("  |  Bot Lv." + botLv) : "");
            return String.format(java.util.Locale.US, "SAVE %d%s  --  Facility %d/20  |  Score: %,d  |  $%,d%s",
                    slot, clearTag, unlocked, score, credits, extraPart);
        } catch (Exception e) {
            return "SAVE " + slot + "  --  [ CORRUPTED ]";
        }
    }

    private static void saveCosmeticsProps(Properties props, String prefix, OperatorCosmetics c) {
        props.setProperty(prefix + "hardhatIndex",     String.valueOf(c.getHardhatIndex()));
        props.setProperty(prefix + "suitIndex",        String.valueOf(c.getSuitIndex()));
        props.setProperty(prefix + "skinIndex",        String.valueOf(c.getSkinIndex()));
        props.setProperty(prefix + "bootColorIndex",   String.valueOf(c.getBootColorIndex()));
        props.setProperty(prefix + "visorIndex",       String.valueOf(c.getVisorIndex()));
        props.setProperty(prefix + "bodyTypeIndex",    String.valueOf(c.getBodyTypeIndex()));
        props.setProperty(prefix + "hatStyleIndex",    String.valueOf(c.getHatStyleIndex()));
        props.setProperty(prefix + "hairStyleIndex",   String.valueOf(c.getHairStyleIndex()));
        props.setProperty(prefix + "hairColorIndex",   String.valueOf(c.getHairColorIndex()));
        props.setProperty(prefix + "eyeColorIndex",    String.valueOf(c.getEyeColorIndex()));
        props.setProperty(prefix + "faceFeatureIndex", String.valueOf(c.getFaceFeatureIndex()));
        props.setProperty(prefix + "suitStyleIndex",   String.valueOf(c.getSuitStyleIndex()));

        for (OperatorCosmetics.ColorSlot slot : OperatorCosmetics.ColorSlot.values()) {
            java.awt.Color custom = c.getCustomColor(slot);
            if (custom != null) {
                props.setProperty(prefix + "customHex_" + slot.name(), OperatorCosmetics.toHexString(custom));
            }
        }
    }

    private static void loadCosmeticsProps(Properties props, String prefix, OperatorCosmetics c,
                                           int defHatCol, int defSuit, int defSkin, int defVisor,
                                           int defBody, int defHairStyle) {
        // Fallback to legacy p2HardhatIndex keys if upgrading an older save slot
        String legHat  = prefix.equals("p2_") ? props.getProperty("p2HardhatIndex", String.valueOf(defHatCol)) : String.valueOf(defHatCol);
        String legSuit = prefix.equals("p2_") ? props.getProperty("p2SuitIndex",    String.valueOf(defSuit))   : String.valueOf(defSuit);
        String legSkin = prefix.equals("p2_") ? props.getProperty("p2SkinIndex",    String.valueOf(defSkin))   : String.valueOf(defSkin);
        String legVis  = prefix.equals("p2_") ? props.getProperty("p2VisorIndex",   String.valueOf(defVisor))  : String.valueOf(defVisor);

        c.setSavedIndices(
                Integer.parseInt(props.getProperty(prefix + "hardhatIndex", legHat)),
                Integer.parseInt(props.getProperty(prefix + "suitIndex",    legSuit)),
                Integer.parseInt(props.getProperty(prefix + "skinIndex",    legSkin)),
                Integer.parseInt(props.getProperty(prefix + "visorIndex",   legVis))
        );
        c.setExtendedIndices(
                Integer.parseInt(props.getProperty(prefix + "bodyTypeIndex",    String.valueOf(defBody))),
                Integer.parseInt(props.getProperty(prefix + "hatStyleIndex",    "0")),
                Integer.parseInt(props.getProperty(prefix + "hairStyleIndex",   String.valueOf(defHairStyle))),
                Integer.parseInt(props.getProperty(prefix + "hairColorIndex",   "0")),
                Integer.parseInt(props.getProperty(prefix + "eyeColorIndex",    "0")),
                Integer.parseInt(props.getProperty(prefix + "faceFeatureIndex", "0"))
        );
        c.setSuitStyleIndex(Integer.parseInt(props.getProperty(prefix + "suitStyleIndex", "0")));
        c.setBootColorIndex(Integer.parseInt(props.getProperty(prefix + "bootColorIndex", "7")));

        c.clearCustomColors();
        for (OperatorCosmetics.ColorSlot slot : OperatorCosmetics.ColorSlot.values()) {
            String hex = props.getProperty(prefix + "customHex_" + slot.name(), "");
            if (!hex.isEmpty()) {
                java.awt.Color parsed = OperatorCosmetics.parseHexColor(hex);
                if (parsed != null) {
                    c.setCustomColor(slot, parsed);
                }
            }
        }
    }
}