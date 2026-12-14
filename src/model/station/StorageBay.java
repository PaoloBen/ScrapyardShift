package model.station;

import model.contract.Renderable;
import model.exception.BinFullException;
import model.item.BinType;
import model.item.WasteItem;

import java.awt.Color;
import java.awt.Graphics2D;

public class StorageBay implements Renderable {
    private final BinType type;
    private final int baseCapacity;
    private int capacity;
    private int fillLevel;
    private int validHaulUnits;
    private int wrongItemCount;
    private int x, y;
    private boolean beingHauled = false;
    private boolean doubleHaulStamped = false;

    public boolean isBeingHauled() { return beingHauled; }
    public void setBeingHauled(boolean hauled) { this.beingHauled = hauled; }
    public boolean isDoubleHaulStamped() { return doubleHaulStamped; }
    public void applyDoubleHaulStamp() { this.doubleHaulStamped = true; }
    public void clearDoubleHaulStamp() { this.doubleHaulStamped = false; }

    public void setPosition(int newX, int newY) {
        this.x = newX;
        this.y = newY;
    }

    public StorageBay(BinType type, int capacity, int x, int y) {
        this.type = type;
        this.baseCapacity = capacity;
        this.capacity = capacity;
        this.fillLevel = 0;
        this.validHaulUnits = 0;
        this.wrongItemCount = 0;
        this.x = x;
        this.y = y;
    }

    public void accept(WasteItem item) throws BinFullException {
        if (isFull()) {
            throw new BinFullException(this.type);
        }
        // Always takes up 1 physical slot in the bin (even if it's the wrong bin!)
        this.fillLevel++;

        // Only count toward Forklift Haul if placed in the CORRECT bin
        if (item.getTargetBin() == this.type) {
            // Personally processed items yield 4x the haul value of default unprocessed items!
            this.validHaulUnits += item.isPersonallyProcessed() ? 4 : 1;
        } else {
            this.wrongItemCount++;
        }
    }

    public void empty() {
        this.fillLevel = 0;
        this.validHaulUnits = 0;
        this.wrongItemCount = 0;
        this.doubleHaulStamped = false;
    }

    public boolean isFull() {
        return fillLevel >= capacity;
    }

    public boolean isReadyToHaul() {
        return fillLevel >= baseCapacity;
    }

    public int getBaseCapacity() { return baseCapacity; }
    public BinType getType() { return type; }
    public int getFillLevel() { return fillLevel; }
    public int getValidHaulUnits() { return validHaulUnits; }
    public int getWrongItemCount() { return wrongItemCount; }
    public int getCapacity() { return capacity; }
    public void increaseCapacity(int extra) {
        this.capacity += extra;
    }

    public void resetCapacity() {
        this.capacity = this.baseCapacity;
        this.fillLevel = 0;
        this.validHaulUnits = 0;
        this.wrongItemCount = 0;
        this.doubleHaulStamped = false;
    }

    public int getX() { return x; }
    public int getY() { return y; }

    @Override
    public void draw(Graphics2D g2d) {
        g2d.setColor(Color.DARK_GRAY);
        g2d.fillRect(x, y, 120, 60);
        g2d.setColor(Color.WHITE);
        g2d.drawRect(x, y, 120, 60);
        g2d.drawString(type.name(), x + 10, y + 25);
        g2d.drawString("Fill: " + fillLevel + "/" + capacity, x + 10, y + 45);
    }
}