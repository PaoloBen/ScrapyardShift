package model.station;

import model.contract.Renderable;
import model.item.WasteItem;

import java.awt.*;

public class WorkStation implements Renderable {
    private final StationType type;
    private double x;
    private double y;
    private WasteItem storedItem;
    private double progress;
    private int upgradeLevel = 0;
    private int maxHealth = 100;
    private int health = 100;
    private boolean wrongItemProcessing = false;
    private boolean justBrokeFromWrongItem = false;
    private static final double MAX_PROGRESS = 90.0;

    public WorkStation(StationType type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.storedItem = null;
        this.progress = 0;
        this.health = 100;
    }

    public void setPosition(double newX, double newY) {
        this.x = newX;
        this.y = newY;
        if (this.storedItem != null) {
            this.storedItem.setPosition(this.x + 19, this.y + 16);
        }
    }

    public void setUpgradeLevel(int level) {
        int clamped = Math.max(0, Math.min(10, level));
        int newMax = 100 + (clamped * 25);
        if (this.maxHealth != newMax) {
            if (this.health >= this.maxHealth) {
                this.health = newMax;
            } else if (this.health > 0) {
                this.health = Math.min(newMax, (int) Math.round(((double) this.health / Math.max(1, this.maxHealth)) * newMax));
            }
            this.maxHealth = newMax;
        }
        this.upgradeLevel = clamped;
    }

    public boolean updateTick() {
        if (health <= 0) return false;
        if (storedItem != null && progress < MAX_PROGRESS) {
            double healthFactor = Math.max(0.25, (double) health / Math.max(1, maxHealth));
            progress += healthFactor;
            if (progress >= MAX_PROGRESS) {
                progress = MAX_PROGRESS;
                if (wrongItemProcessing) {
                    damageMachine(50);
                    justBrokeFromWrongItem = true;
                } else {
                    storedItem.applyStation(this.type);
                }
                return true;
            }
        }
        return false;
    }

    public void boostProcess() {
        if (health <= 0 || wrongItemProcessing) return;
        if (storedItem != null && progress < MAX_PROGRESS) {
            double healthFactor = Math.max(0.25, (double) health / Math.max(1, maxHealth));
            progress = Math.min(MAX_PROGRESS, progress + (18.0 * healthFactor));
            if (progress >= MAX_PROGRESS) {
                storedItem.applyStation(this.type);
            }
        }
    }

    public void damageMachine(int amount) {
        this.health = Math.max(0, this.health - amount);
    }

    public void repairFull() {
        this.health = this.maxHealth;
        this.wrongItemProcessing = false;
        this.justBrokeFromWrongItem = false;
    }

    public int getUpgradeLevel() { return upgradeLevel; }
    public int getHealth() { return health; }
    public int getMaxHealth() { return maxHealth; }
    public float getHealthRatio() { return Math.max(0f, Math.min(1f, (float) health / Math.max(1, maxHealth))); }
    public boolean isBroken() { return health <= 0; }
    public boolean isWrongItemProcessing() { return wrongItemProcessing; }

    public boolean consumeWrongItemFinished() {
        if (justBrokeFromWrongItem) {
            justBrokeFromWrongItem = false;
            return true;
        }
        return false;
    }

    public boolean isNear(double px, double py) {
        return Math.hypot((x + 42) - px, (y + 36) - py) <= 84;
    }

    public boolean isEmpty() {
        return storedItem == null;
    }

    public boolean isFinished() {
        return storedItem != null && progress >= MAX_PROGRESS;
    }
    public boolean isReadyToSwap() {
        return isFinished() && !isBroken() && !wrongItemProcessing;
    }

    public boolean placeItem(WasteItem item) {
        if (storedItem != null || isBroken()) return false;
        item.stopProjectile();
        this.storedItem = item;
        this.storedItem.setPosition(this.x + 19, this.y + 16);
        this.progress = 0;
        this.wrongItemProcessing = false;
        this.justBrokeFromWrongItem = false;
        return true;
    }

    public boolean placeWrongItem(WasteItem item) {
        if (storedItem != null || isBroken()) return false;
        item.stopProjectile();
        this.storedItem = item;
        this.storedItem.setPosition(this.x + 19, this.y + 16);
        this.progress = 0;
        this.wrongItemProcessing = true;
        this.justBrokeFromWrongItem = false;
        return true;
    }

    public WasteItem removeItem() {
        WasteItem item = this.storedItem;
        this.storedItem = null;
        this.progress = 0;
        this.wrongItemProcessing = false;
        this.justBrokeFromWrongItem = false;
        return item;
    }

    public void clear() {
        this.storedItem = null;
        this.progress = 0;
        this.wrongItemProcessing = false;
        this.justBrokeFromWrongItem = false;
    }

    @Override
    public void draw(Graphics2D g2d) {}

    public StationType getType() { return type; }
    public double getX() { return x; }
    public double getY() { return y; }
    public WasteItem getStoredItem() { return storedItem; }
    public float getProgressRatio() { return (float) (progress / MAX_PROGRESS); }
}