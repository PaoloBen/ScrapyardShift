package model.item;

public enum PowerUpType {
    COFFEE(
            "Hot Coffee", "Coffee Cup", 350, 45 * 60,
            "Give to the Forklift Driver to auto-haul 4+ bins for 45s!"
    ),
    ENERGY_CAN(
            "Chrono-Can", "Energy Can", 500, 10 * 60,
            "Drink to slow time & music while you move at full speed!"
    ),
    SUPERCHARGER(
            "Supercharger", "Supercharger", 450, 25 * 60,
            "Give to CleanerBot for 2x speed & instant reboot for 25s!"
    ),
    GOLDEN_WRENCH(
            "Golden Wrench", "Golden Wrench", 400, 20 * 60,
            "Instant-fix a broken machine, or pop for 3x machine speed!"
    ),
    CRYO_EXTINGUISHER(
            "Cryo Extinguisher", "Cryo Tank", 400, 18 * 60,
            "Freeze the incinerator for 18s so belt scrap can't burn HP!"
    ),
    MEDKIT(
            "Inspection Medkit", "Medkit", 350, 0,
            "Use while holding to restore +20% Compliance HP instantly!"
    ),
    GOLDEN_STAMP(
            "Golden Stamp", "Golden Stamp", 450, 0,
            "Apply to any bin so its next forklift haul counts for 2x!"
    );

    public final String label;
    public final String displayTag;
    public final int shopCost;
    public final int durationTicks;
    public final String description;

    PowerUpType(String label, String displayTag, int shopCost, int durationTicks, String description) {
        this.label = label;
        this.displayTag = displayTag;
        this.shopCost = shopCost;
        this.durationTicks = durationTicks;
        this.description = description;
    }
}