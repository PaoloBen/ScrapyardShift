package model.item;

import model.level.FacilityLevel;
import model.station.StationType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class WasteFactory {
    private static final Random RANDOM = new Random();

    private WasteFactory() {
    }

    public static WasteItem createItemForLevel(int levelNumber, double startX, double startY, int lane) {
        List<StationType> unlocked = new ArrayList<>(3);
        if (FacilityLevel.isStationUnlockedForLevel(StationType.DISMANTLER, levelNumber)) {
            unlocked.add(StationType.DISMANTLER);
        }
        if (FacilityLevel.isStationUnlockedForLevel(StationType.WASHER, levelNumber)) {
            unlocked.add(StationType.WASHER);
        }
        if (FacilityLevel.isStationUnlockedForLevel(StationType.NEUTRALIZER, levelNumber)) {
            unlocked.add(StationType.NEUTRALIZER);
        }

        double processableChance = switch (unlocked.size()) {
            case 0 -> 0.0;
            case 1 -> 0.28;
            case 2 -> 0.40;
            default -> 0.51;
        };

        if (!unlocked.isEmpty() && RANDOM.nextDouble() < processableChance) {
            StationType chosen = unlocked.get(RANDOM.nextInt(unlocked.size()));
            return createItemForStation(chosen, startX, startY, lane);
        }

        BinType[] bins = BinType.values();
        return createReadyItemForBin(bins[RANDOM.nextInt(bins.length)], startX, startY, lane);
    }

    public static WasteItem createReadyItemForBin(BinType bin, double startX, double startY, int lane) {
        return switch (bin) {
            case BIODEGRADABLE -> RANDOM.nextBoolean()
                    ? new BananaPeel(startX, startY, lane)
                    : new SpoiledMango(startX, startY, lane);
            case RECYCLABLE -> RANDOM.nextBoolean()
                    ? new AluminumCan(startX, startY, lane)
                    : new PlasticBottle(startX, startY, lane, true);
            case RESIDUAL -> new SachetWrapper(startX, startY, lane);
            case HAZARDOUS -> new MedicalSyringe(startX, startY, lane);
        };
    }

    public static WasteItem createItemForStation(StationType station, double startX, double startY, int lane) {
        return switch (station) {
            case DISMANTLER -> new BrokenPhone(startX, startY, lane, false);
            case WASHER -> RANDOM.nextBoolean()
                    ? new PlasticBottle(startX, startY, lane, false)
                    : new GreasyPizzaBox(startX, startY, lane, false);
            case NEUTRALIZER -> RANDOM.nextBoolean()
                    ? new LithiumBattery(startX, startY, lane)
                    : new LeakingChemicalJug(startX, startY, lane, false);
        };
    }

    public static WasteItem createItemForTier(int tier, double startX, double startY, int lane) {
        int lvl = switch (tier) {
            case 1 -> 1;
            case 2 -> FacilityLevel.DISMANTLER_UNLOCK_LEVEL;
            default -> FacilityLevel.NEUTRALIZER_UNLOCK_LEVEL;
        };
        return createItemForLevel(lvl, startX, startY, lane);
    }
}