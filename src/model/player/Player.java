package model.player;

import model.contract.Renderable;
import model.item.WasteItem;
import model.meter.ComplianceMeter;
import model.meter.StreakMeter;

import java.awt.*;

public class Player implements Renderable {
    private String name;
    private int score;
    private int credits = 0;
    private int pendingCredits = 0;
    private double speedMultiplier = 1.0;
    private final ComplianceMeter complianceMeter;
    private final StreakMeter streakMeter;
    private final OperatorCosmetics cosmetics;

    // 2D Top-Down Avatar State
    private double x;
    private double y;
    private Direction facing;
    private WasteItem heldItem;
    public static final int DASH_COOLDOWN_MAX = 45;
    private int dashTimer;
    private int dashCooldown;
    private double walkCycle;
    private double idleCycle;
    private boolean moving;
    private double throwDx = 0;
    private double throwDy = 1;

    public Player(String name) {
        this.name = name;
        this.score = 0;
        this.complianceMeter = new ComplianceMeter();
        this.streakMeter = new StreakMeter();
        this.cosmetics = new OperatorCosmetics();
        resetPosition(420, 280);
    }

    public void resetPosition(double startX, double startY) {
        this.x = startX;
        this.y = startY;
        this.facing = Direction.DOWN; // Face camera in Locker Room!
        this.throwDx = 0;
        this.throwDy = 1;
        this.heldItem = null;
        this.dashTimer = 0;
        this.dashCooldown = 0;
        this.walkCycle = 0;
    }

    public void move(double dx, double dy, int minX, int maxX, int minY, int maxY) {
        if (dashCooldown > 0) dashCooldown--;
        if (dashTimer > 0) dashTimer--;

        if (dx == 0 && dy == 0) {
            this.moving = false;
            this.walkCycle = 0;
            this.idleCycle += 0.08; // Smooth breathing & hand bob while standing still!
            syncHeldItemPosition();
            return;
        }
        this.moving = true;

        if (Math.abs(dx) >= Math.abs(dy)) {
            facing = dx > 0 ? Direction.RIGHT : Direction.LEFT;
        } else {
            facing = dy > 0 ? Direction.DOWN : Direction.UP;
        }

        double length = Math.hypot(dx, dy);
        double moveUnitX = dx / length;
        double moveUnitY = dy / length;
        if (keyboardAimMode) {
            this.throwDx = moveUnitX;
            this.throwDy = moveUnitY;
        }

        // Scale walk speed by analog stick tilt (0..1); keyboard diagonals & dashes still hit full 1.0
        double throttle = (dashTimer > 0) ? 1.0 : Math.min(1.0, length);
        double speed = ((dashTimer > 0) ? 8.5 : 4.2 * throttle) * speedMultiplier;
        double nextX = Math.max(minX, Math.min(maxX, this.x + moveUnitX * speed));
        double nextY = Math.max(minY, Math.min(maxY, this.y + moveUnitY * speed));

        // Full 360-degree floor mobility for dynamic stage layouts

        this.x = nextX;
        this.y = nextY;
        this.walkCycle += 0.12 + (0.23 * throttle);

        syncHeldItemPosition();
    }

    public void triggerDash() {
        if (dashCooldown == 0) {
            dashTimer = 10;
            dashCooldown = DASH_COOLDOWN_MAX;
        }
    }

    public void syncHeldItemPosition() {
        if (heldItem != null) {
            double offsetX = facing.getDx() * 24 - 20;
            double offsetY = (facing == Direction.UP) ? -48 : (facing.getDy() * 22 - 14);
            heldItem.setPosition(this.x + offsetX, this.y + offsetY);
        }
    }

    @Override
    public void draw(Graphics2D g2d) {
        int px = (int) x;
        int py = (int) y;
        int bob = (int) (Math.sin(walkCycle) * 3);

        // If facing UP, draw held item behind the avatar so it doesn't block the body
        if (heldItem != null && facing == Direction.UP) {
            heldItem.draw(g2d);
        }

        // Drop shadow
        g2d.setColor(new Color(0, 0, 0, 90));
        g2d.fillOval(px - 20, py + 12, 40, 14);

        // Dash aura
        if (dashTimer > 0) {
            g2d.setColor(new Color(0, 255, 255, 100));
            g2d.fillOval(px - 26, py - 26, 52, 52);
        }

        // Hazmat / Jumpsuit Shoulders & Torso
        g2d.setColor(cosmetics.getSuitColor());
        g2d.fillRoundRect(px - 18, py - 10 + bob, 36, 26, 12, 12);
        g2d.setColor(new Color(241, 196, 15));
        g2d.fillRect(px - 12, py - 10 + bob, 5, 26);
        g2d.fillRect(px + 7, py - 10 + bob, 5, 26);
        g2d.setColor(Color.BLACK);
        g2d.drawRoundRect(px - 18, py - 10 + bob, 36, 26, 12, 12);

        // Hands
        g2d.setColor(cosmetics.getSkinColor());
        int handOffsetX = facing.getDx() * 14;
        int handOffsetY = facing.getDy() * 12;
        g2d.fillOval(px - 16 + handOffsetX, py - 4 + handOffsetY + bob, 10, 10);
        g2d.fillOval(px + 6 + handOffsetX, py - 4 + handOffsetY + bob, 10, 10);

        // Head
        g2d.setColor(cosmetics.getSkinColor());
        g2d.fillOval(px - 14, py - 24 + bob, 28, 26);
        g2d.setColor(Color.BLACK);
        g2d.drawOval(px - 14, py - 24 + bob, 28, 26);

        // Hardhat Dome & Brim (drawn BEFORE visor and raised by 3px so it never blocks the visor)
        g2d.setColor(cosmetics.getHardhatColor());
        g2d.fillArc(px - 16, py - 31 + bob, 32, 22, 0, 180);
        g2d.fillRoundRect(px - 18, py - 22 + bob, 36, 5, 4, 4);
        g2d.setColor(Color.BLACK);
        g2d.drawArc(px - 16, py - 31 + bob, 32, 22, 0, 180);
        g2d.drawRoundRect(px - 18, py - 22 + bob, 36, 5, 4, 4);

        // Visor / Goggles (drawn on top of face when not facing away)
        if (facing != Direction.UP) {
            int eyeX = px + (facing.getDx() * 5);
            int eyeY = py - 12 + (facing.getDy() * 2) + bob;
            switch (cosmetics.getVisorIndex()) {
                case 0 -> {
                    g2d.setColor(new Color(52, 152, 219));
                    g2d.fillRoundRect(eyeX - 10, eyeY - 3, 20, 7, 4, 4);
                    g2d.setColor(Color.WHITE);
                    g2d.drawRoundRect(eyeX - 10, eyeY - 3, 20, 7, 4, 4);
                }
                case 1 -> {
                    g2d.setColor(new Color(0, 255, 200));
                    g2d.fillRect(eyeX - 11, eyeY - 3, 22, 5);
                }
                case 2 -> {
                    g2d.setColor(Color.BLACK);
                    g2d.fillRect(eyeX - 10, eyeY - 3, 20, 6);
                }
                default -> {
                    g2d.setColor(Color.BLACK);
                    g2d.fillOval(eyeX - 6, eyeY - 2, 4, 4);
                    g2d.fillOval(eyeX + 2, eyeY - 2, 4, 4);
                }
            }
        }

        // Draw Held WasteItem in front if not facing UP
        if (heldItem != null && facing != Direction.UP) {
            heldItem.draw(g2d);
        }
    }

    private boolean keyboardAimMode = false;
    public boolean isKeyboardAimMode() { return keyboardAimMode; }
    public void setKeyboardAimMode(boolean kbAim) { this.keyboardAimMode = kbAim; }
    public double getThrowDx() { return throwDx; }
    public double getThrowDy() { return throwDy; }

    public boolean isFacingTarget(double targetX, double targetY, double minDot) {
        double dx = targetX - this.x;
        double dy = targetY - this.y;
        double dist = Math.hypot(dx, dy);
        if (dist < 14.0) return true; // Directly under the player's feet
        double lookX = this.throwDx;
        double lookY = this.throwDy;
        double lookLen = Math.hypot(lookX, lookY);
        if (lookLen < 0.001) {
            lookX = this.facing.getDx();
            lookY = this.facing.getDy();
            lookLen = Math.max(1.0, Math.hypot(lookX, lookY));
        }
        double dot = ((dx / dist) * (lookX / lookLen)) + ((dy / dist) * (lookY / lookLen));
        return dot >= minDot;
    }

    // Score & Meter logic
    public void addScore(int basePoints) {
        this.score += basePoints + streakMeter.getBonus();
        this.pendingCredits += 15 + streakMeter.getBonus();
        this.streakMeter.change(1);
    }

    public void addScore(int basePoints, int preprocessBonus) {
        this.score += basePoints + preprocessBonus + streakMeter.getBonus();
        this.pendingCredits += 30 + streakMeter.getBonus();
        this.streakMeter.change(1);
    }

    public void addPendingCredits(int amount) {
        this.pendingCredits += Math.max(0, amount);
    }

    public int getPendingCredits() {
        return pendingCredits;
    }

    public int bankPendingCredits() {
        int earned = this.pendingCredits;
        this.credits += earned;
        this.pendingCredits = 0;
        return earned;
    }

    public void clearPendingCredits() {
        this.pendingCredits = 0;
    }

    public void applyPenalty(int penaltyAmount) {
        this.complianceMeter.change(-penaltyAmount);
        this.streakMeter.reset(0);
    }

    public void resetScore() { this.score = 0; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getScore() { return score; }
    public ComplianceMeter getComplianceMeter() { return complianceMeter; }
    public StreakMeter getStreakMeter() { return streakMeter; }
    public OperatorCosmetics getCosmetics() { return cosmetics; }

    public double getX() { return x; }
    public double getY() { return y; }
    public Direction getFacing() { return facing; }
    public boolean isDashing() { return dashTimer > 0; }
    public int getDashCooldown() { return dashCooldown; }
    public boolean isDashReady() { return dashCooldown <= 0; }
    public float getDashCooldownRatio() {
        return 1.0f - (Math.max(0, dashCooldown) / (float) DASH_COOLDOWN_MAX);
    }
    public WasteItem getHeldItem() { return heldItem; }
    public void setHeldItem(WasteItem item) {
        if (item != null && item != this.heldItem) {
            item.armSmoothTransition();
        }
        this.heldItem = item;
        syncHeldItemPosition();
    }

    // Aims throw trajectory toward the mouse cursor / touch point
    public void aimAt(double targetX, double targetY) {
        double dx = targetX - this.x;
        double dy = targetY - this.y;
        double len = Math.hypot(dx, dy);
        if (len > 1.0) {
            this.throwDx = dx / len;
            this.throwDy = dy / len;
            if (Math.abs(dx) >= Math.abs(dy)) {
                this.facing = dx > 0 ? Direction.RIGHT : Direction.LEFT;
            } else {
                this.facing = dy > 0 ? Direction.DOWN : Direction.UP;
            }
            syncHeldItemPosition();
        }
    }

    public int getCredits() { return credits; }
    public void setCredits(int credits) { this.credits = Math.max(0, credits); }
    public void addCredits(int amount) { this.credits += amount; }
    public double getWalkCycle() { return walkCycle; }
    public double getIdleCycle() { return idleCycle; }
    public boolean isMoving() { return moving; }
    public double getSpeedMultiplier() { return speedMultiplier; }
    public void setCoordinates(double newX, double newY) {
        this.x = newX;
        this.y = newY;
        syncHeldItemPosition();
    }
    public boolean spendCredits(int cost) {
        if (this.credits >= cost) {
            this.credits -= cost;
            return true;
        }
        return false;
    }
    public void setSpeedMultiplier(double mult) { this.speedMultiplier = mult; }
    public void resetUpgrades() {
        this.credits = 0;
        this.speedMultiplier = 1.0;
    }
}