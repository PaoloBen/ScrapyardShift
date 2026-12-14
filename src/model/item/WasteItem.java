package model.item;

import model.station.StationType;
import model.contract.Movable;
import model.contract.Processable;
import model.contract.Renderable;

import java.awt.Color;
import java.awt.Graphics2D;

public abstract class WasteItem implements Movable, Processable, Renderable {
    private final String name;
    private double x;
    private double y;
    private int lane;
    private boolean preprocessed;
    private double vx;
    private double vy;
    private double z = 0;
    private double vz = 0;
    private float rotation = 0f;
    private float angularVel = 0f;
    private boolean physicsActive = false;
    private int floorBounces = 0;
    private int pickupCooldownTicks = 0;
    private boolean clickThrowLock = false;
    private double easeOffsetX = 0.0;
    private double easeOffsetY = 0.0;
    private double easeStartDist = 0.0;
    private boolean smoothNextMove = false;
    private double armedVisX = 0.0;
    private double armedVisY = 0.0;
    private double lastJumpFromX = 0.0;
    private double lastJumpFromY = 0.0;
    private boolean hasRecentJump = false;
    private int airTimer;
    private boolean playerThrown = false;
    private int spawnDropTimer = 16; // Drops from the overhead intake pipe onto the belt!

    protected WasteItem(String name, double startX, double startY, int lane) {
        this.name = name;
        this.x = startX;
        this.y = startY;
        this.lane = lane;
        this.preprocessed = false;
    }

    // Abstract contracts every subclass MUST implement
    public abstract BinType getTargetBin();
    public abstract String getExplanation();
    public abstract Color getRenderColor();

    // Default penalty (Hazardous items will override this to return 20)
    public int getPenalty() {
        return 10;
    }

    // Polymorphic hook: returns which StationType this item needs before sorting (or null if ready)
    public StationType getRequiredStation() {
        return null;
    }

    // Default station behavior (Stateful items will override this)
    @Override
    public void applyStation(StationType station) {
        // Default: no effect on basic items
    }

    @Override
    public void move(double speed) {
        this.x += speed;
    }

    public void moveVector(double vx, double vy) {
        if (spawnDropTimer > 0) {
            spawnDropTimer--;
            return; // Wait until item finishes dropping out of the overhead pipe before rolling!
        }
        this.x += vx;
        this.y += vy;
    }

    public int getSpawnDropTimer() { return spawnDropTimer; }
    public void clearSpawnDrop() { this.spawnDropTimer = 0; }

    @Override
    public void draw(Graphics2D g2d) {
        int boxWidth = 96;
        int boxHeight = 40;
        int arcLift = isAirborne() ? (int) (Math.sin((airTimer / 26.0) * Math.PI) * 28) : 0;

        if (isAirborne()) {
            g2d.setColor(new Color(0, 0, 0, 85));
            g2d.fillRoundRect((int) x + 4, (int) y + 8, boxWidth, boxHeight, 8, 8);
        }

        g2d.setColor(getRenderColor());
        g2d.fillRoundRect((int) x, (int) y - arcLift, boxWidth, boxHeight, 8, 8);
        g2d.setColor(Color.BLACK);
        g2d.drawRoundRect((int) x, (int) y - arcLift, boxWidth, boxHeight, 8, 8);
        g2d.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 11));
        g2d.drawString(getDisplayTag(), (int) x + 6, (int) y + 24 - arcLift);
    }

    // Subclasses can override to show status like "[Dirty]" or "[Clean]"
    public String getDisplayTag() {
        return name;
    }

    // Strictly encapsulated getters and setters
    public String getName() { return name; }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getLane() { return lane; }
    public void setLane(int lane, double newY) {
        this.lane = lane;
        this.y = newY;
    }

    public void setPosition(double newX, double newY) {
        if (smoothNextMove) {
            this.x = newX;
            this.y = newY;
            this.easeOffsetX = armedVisX - newX;
            this.easeOffsetY = armedVisY - newY;
            this.easeStartDist = Math.hypot(this.easeOffsetX, this.easeOffsetY);
            this.smoothNextMove = false;
            this.hasRecentJump = false;
            return;
        }
        if (!physicsActive && Math.hypot(newX - this.x, newY - this.y) > 6.0) {
            this.lastJumpFromX = getRenderX();
            this.lastJumpFromY = getRenderY() - this.z - (this.spawnDropTimer * 2.2);
            this.hasRecentJump = true;
        }
        this.x = newX;
        this.y = newY;
    }

    public double getVisualY() {
        return getRenderY() - this.z - (this.spawnDropTimer * 2.2);
    }

    public void armSmoothTransition() {
        if (!smoothNextMove) {
            this.armedVisX = getRenderX();
            this.armedVisY = getVisualY();
            this.smoothNextMove = true;
        }
    }

    public void armSmoothTransitionFrom(double fromVisX, double fromVisY) {
        this.armedVisX = fromVisX;
        this.armedVisY = fromVisY;
        this.smoothNextMove = true;
        this.hasRecentJump = false;
    }

    public void startEaseFrom(double fromVisX, double fromVisY) {
        this.easeOffsetX = fromVisX - this.x;
        this.easeOffsetY = fromVisY - this.y;
        this.easeStartDist = Math.hypot(this.easeOffsetX, this.easeOffsetY);
        this.smoothNextMove = false;
        this.hasRecentJump = false;
    }

    public void triggerEaseFromLastJump() {
        if (hasRecentJump) {
            this.easeOffsetX = this.lastJumpFromX - this.x;
            this.easeOffsetY = this.lastJumpFromY - this.y;
            this.easeStartDist = Math.hypot(this.easeOffsetX, this.easeOffsetY);
            this.hasRecentJump = false;
            this.smoothNextMove = false;
        } else {
            armSmoothTransition();
        }
    }

    public void clearVisualEase() {
        this.easeOffsetX = 0.0;
        this.easeOffsetY = 0.0;
        this.easeStartDist = 0.0;
        this.smoothNextMove = false;
        this.hasRecentJump = false;
    }

    public void updateVisualEase(float dt) {
        this.hasRecentJump = false;
        if (Math.abs(easeOffsetX) < 0.35 && Math.abs(easeOffsetY) < 0.35) {
            easeOffsetX = 0.0;
            easeOffsetY = 0.0;
            easeStartDist = 0.0;
            return;
        }
        double decay = Math.exp(-dt * 24.0); // Snappy ~0.13s ease-out
        easeOffsetX *= decay;
        easeOffsetY *= decay;
    }

    public double getRenderX() {
        return this.x + this.easeOffsetX;
    }

    public double getRenderY() {
        double lift = 0.0;
        if (easeStartDist > 8.0) {
            double rem = Math.min(1.0, Math.hypot(easeOffsetX, easeOffsetY) / easeStartDist);
            lift = Math.sin((1.0 - rem) * Math.PI) * Math.min(8.0, easeStartDist * 0.12);
        }
        return this.y + this.easeOffsetY - lift;
    }

    public void launch(double vx, double vy) {
        this.vx = vx;
        this.vy = vy;
        double spd = Math.hypot(vx, vy);
        double chargeEst = Math.max(0.0, Math.min(1.0, (spd - 8.5) / 11.0));
        this.z = 12.0;
        this.vz = 3.2 + chargeEst * 3.0;
        this.angularVel = (float) ((vx >= 0 ? -1.0 : 1.0) * (6.5 + spd * 0.85));
        this.floorBounces = 0;
        this.pickupCooldownTicks = 0;
        this.clickThrowLock = false; // Hold-throw has no extra pickup lock
        this.airTimer = 26;
        this.playerThrown = true;
        this.physicsActive = true;
        clearVisualEase();
    }

    public void launchFlat(double vx, double vy) {
        this.vx = vx;
        this.vy = vy;
        this.z = 5.0;
        this.vz = 0.0;
        this.angularVel = (float) ((vx >= 0 ? -1.0 : 1.0) * 5.0);
        this.floorBounces = 3;
        this.pickupCooldownTicks = 28; // ~0.47s cooldown AFTER landing so rapid clicks never re-grab
        this.clickThrowLock = true;
        this.airTimer = 14;
        this.playerThrown = true;
        this.physicsActive = true;
        clearVisualEase();
    }

    public void launchFromMachine(double vx, double vy) {
        this.vx = vx;
        this.vy = vy;
        this.z = 14.0;
        this.vz = 3.6;
        this.angularVel = (float) ((vx >= 0 ? -1.0 : 1.0) * 9.0);
        this.floorBounces = 0;
        this.pickupCooldownTicks = 0;
        this.clickThrowLock = false;
        this.airTimer = 12;
        this.playerThrown = false;
        this.physicsActive = true;
        clearVisualEase();
    }

    public void stopProjectile() {
        this.vx = 0;
        this.vy = 0;
        this.z = 0;
        this.vz = 0;
        this.rotation = 0f;
        this.angularVel = 0f;
        this.floorBounces = 0;
        this.airTimer = 0;
        this.playerThrown = false;
        this.physicsActive = false;
    }

    public void bounceX(double restitution) {
        this.vx = -this.vx * restitution;
        this.vy *= 0.90;
        double spd = Math.hypot(this.vx, this.vy);
        this.angularVel = (float) ((this.vx >= 0 ? -1.0 : 1.0) * Math.max(4.0, Math.abs(this.angularVel) * 0.82));
        if (this.z < 4.0 && spd > 3.2 && floorBounces < 2) {
            this.vz = Math.max(this.vz, 2.0);
        }
    }

    public void bounceY(double restitution) {
        this.vy = -this.vy * restitution;
        this.vx *= 0.90;
        double spd = Math.hypot(this.vx, this.vy);
        this.angularVel = -this.angularVel * 0.82f;
        if (this.z < 4.0 && spd > 3.2 && floorBounces < 2) {
            this.vz = Math.max(this.vz, 2.0);
        }
    }

    // Steps gravity, floor bounces, rolling friction, & sprite spin. Returns floor impact speed (>0 if bounced).
    public double stepVerticalPhysics() {
        if (!physicsActive) return 0.0;
        if (airTimer > 0) airTimer--;

        double impactSpeed = 0.0;
        if (z > 0.0 || vz > 0.0) {
            vz -= 0.50;
            z += vz;
            vx *= 0.985;
            vy *= 0.985;

            if (z <= 0.0) {
                z = 0.0;
                double hit = Math.abs(vz);
                if (hit > 1.85 && floorBounces < 3) {
                    floorBounces++;
                    vz = hit * 0.48;
                    vx *= 0.80;
                    vy *= 0.80;
                    angularVel *= 0.80f;
                    impactSpeed = hit;
                } else {
                    vz = 0.0;
                    if (hit > 1.2) impactSpeed = hit * 0.5;
                }
            }
        } else {
            // Rolling smoothly across the factory floor with friction
            vx *= 0.91;
            vy *= 0.91;
            double spd = Math.hypot(vx, vy);
            if (spd > 1.1) {
                angularVel = (float) (Math.abs(vx) >= 0.35 ? (-vx * 3.1) : (vy * 2.2));
            } else {
                angularVel = 0f;
                // Ease cleanly upright as the item rolls to a stop
                float norm = ((rotation % 360f) + 540f) % 360f - 180f;
                rotation = norm * 0.78f;
            }
            if (spd < 0.22) {
                stopProjectile();
                return 0.0;
            }
        }

        rotation = (rotation + angularVel) % 360f;
        return impactSpeed;
    }

    public boolean updateProjectile() {
        if (physicsActive) {
            this.x += vx;
            this.y += vy;
            stepVerticalPhysics();
            return !physicsActive;
        }
        return false;
    }

    public void tickPickupCooldown() {
        if (clickThrowLock) {
            if (z <= 0.0) {
                if (pickupCooldownTicks > 0) pickupCooldownTicks--;
                if (pickupCooldownTicks <= 0) clickThrowLock = false;
            }
        } else if (pickupCooldownTicks > 0) {
            pickupCooldownTicks--;
        }
    }
    public boolean canBePickedUp() {
        return !(clickThrowLock && (z > 0.0 || pickupCooldownTicks > 0));
    }
    public void clearPickupCooldown() {
        pickupCooldownTicks = 0;
        clickThrowLock = false;
    }

    public boolean isPhysicsActive() { return physicsActive; }
    public boolean isAirborne() { return physicsActive && z > 6.5; }
    public boolean isPlayerThrown() { return physicsActive && playerThrown && (z > 1.0 || Math.hypot(vx, vy) > 2.0); }
    public double getVx() { return vx; }
    public double getVy() { return vy; }
    public double getZ() { return z; }
    public float getRotation() { return rotation; }
    public double getSpeed() { return Math.hypot(vx, vy); }

    private boolean personallyProcessed = false;

    public boolean isPreprocessed() { return preprocessed; }
    protected void setPreprocessed(boolean preprocessed) {
        this.preprocessed = preprocessed;
        if (preprocessed) {
            this.personallyProcessed = true;
        }
    }

    public boolean isPersonallyProcessed() { return personallyProcessed; }
    public void markPersonallyProcessed() { this.personallyProcessed = true; }
    public boolean isPowerUp() { return false; }
    public PowerUpType getPowerUpType() { return null; }

    @Override
    public String toString() {
        return String.format("%s [Lane %d, X=%.1f, Target=%s]",
                getDisplayTag(), lane, x, getTargetBin().name());
    }
}