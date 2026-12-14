package model.item;

import java.awt.Color;

public class PowerUpItem extends WasteItem {
    private final PowerUpType powerUpType;

    public PowerUpItem(PowerUpType type, double startX, double startY) {
        super(type.label, startX, startY, 1);
        this.powerUpType = type;
        clearSpawnDrop();
    }

    @Override
    public boolean isPowerUp() { return true; }

    @Override
    public PowerUpType getPowerUpType() { return powerUpType; }

    @Override
    public String getDisplayTag() { return powerUpType.displayTag; }

    @Override
    public BinType getTargetBin() { return BinType.RECYCLABLE; }

    @Override
    public String getExplanation() { return powerUpType.description; }

    @Override
    public Color getRenderColor() { return Color.YELLOW; }
}