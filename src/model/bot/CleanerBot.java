package model.bot;

import model.contract.Movable;
import model.item.BinType;
import model.item.WasteItem;
import model.station.StationType;
import model.station.StorageBay;
import model.station.WorkStation;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public class CleanerBot implements Movable {

    @FunctionalInterface
    public interface CollisionSensor {
        boolean isBlocked(double x, double y);
    }

    private static final int CELL_SIZE = 20;
    private static final int GRID_COLS = 45; // Full 900px width
    private static final int GRID_ROWS = 26; // Full 520px height

    private double x;
    private double y;
    private final double homeX;
    private final double homeY;
    private double facingDx = 0;
    private double facingDy = 1;
    private boolean moving = false;
    private WasteItem heldItem;
    private int level;
    private double animTick;

    private double lastX = -1;
    private double lastY = -1;
    private int stuckTicks = 0;
    private double escapeAngle = 0;
    private int escapeTicks = 0;
    private int actionCooldown = 0; // 30 ticks (0.5s at 60 FPS) between grabs and placements
    private int overdriveTicks = 0;
    private static final int OVERDRIVE_MAX_TICKS = 25 * 60;

    public enum BotPriority {
        BALANCED("BALANCED"),
        BINS_FIRST("BINS"),
        MACHINES_FIRST("MACHINES"),
        FORKLIFT_FIRST("FORKLIFT");

        private final String label;
        BotPriority(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    private BotPriority priority = BotPriority.BALANCED;
    private boolean sortBinsEnabled = true;
    private boolean processMachinesEnabled = true;
    private boolean wakeForkliftEnabled = true;

    public boolean canUseMachines() { return level >= 4; }
    public boolean canUseForklift() { return level >= 7; }
    public boolean isMachineTaskActive() { return canUseMachines() && processMachinesEnabled; }
    public boolean isForkliftTaskActive() { return canUseForklift() && wakeForkliftEnabled; }
    public boolean isSortBinsEnabled() { return sortBinsEnabled; }
    public boolean isProcessMachinesEnabled() { return processMachinesEnabled; }
    public boolean isWakeForkliftEnabled() { return wakeForkliftEnabled; }
    public BotPriority getPriority() { return priority; }

    public void toggleSortBins() { sortBinsEnabled = !sortBinsEnabled; }
    public void toggleProcessMachines() {
        if (canUseMachines()) processMachinesEnabled = !processMachinesEnabled;
    }
    public void toggleWakeForklift() {
        if (canUseForklift()) wakeForkliftEnabled = !wakeForkliftEnabled;
    }

    public void setPriority(BotPriority p) {
        if (p == null) {
            this.priority = BotPriority.BALANCED;
            return;
        }
        if ((p == BotPriority.MACHINES_FIRST && !canUseMachines())
                || (p == BotPriority.FORKLIFT_FIRST && !canUseForklift())) {
            this.priority = BotPriority.BALANCED;
        } else {
            this.priority = p;
        }
    }
    public void setSortBinsEnabled(boolean enabled) { this.sortBinsEnabled = enabled; }
    public void setProcessMachinesEnabled(boolean enabled) { this.processMachinesEnabled = enabled; }
    public void setWakeForkliftEnabled(boolean enabled) { this.wakeForkliftEnabled = enabled; }

    public void cyclePriority() {
        BotPriority[] all = BotPriority.values();
        for (int step = 1; step <= all.length; step++) {
            BotPriority next = all[(priority.ordinal() + step) % all.length];
            if (next == BotPriority.MACHINES_FIRST && !canUseMachines()) continue;
            if (next == BotPriority.FORKLIFT_FIRST && !canUseForklift()) continue;
            priority = next;
            return;
        }
    }

    public CleanerBot(double startX, double startY) {
        this.x = startX;
        this.y = startY;
        this.homeX = startX;
        this.homeY = startY;
        this.heldItem = null;
        this.level = 0;
        this.animTick = 0;
    }

    @Override
    public void move(double speed) {
        this.animTick += 0.25;
    }

    public WasteItem updateAI(List<WasteItem> floorItems, List<WasteItem> beltItems,
                              List<WorkStation> stations, Map<BinType, StorageBay> bays,
                              boolean horizontalBelt, int forkliftX, int forkliftY,
                              CollisionSensor sensor) {
        return updateAI(floorItems, beltItems, stations, bays, horizontalBelt, forkliftX, forkliftY, sensor, 1.0, true);
    }

    public WasteItem updateAI(List<WasteItem> floorItems, List<WasteItem> beltItems,
                              List<WorkStation> stations, Map<BinType, StorageBay> bays,
                              boolean horizontalBelt, int forkliftX, int forkliftY,
                              CollisionSensor sensor, double timeScale, boolean advanceTimers) {
        if (level <= 0) return null;
        if (advanceTimers && overdriveTicks > 0) {
            overdriveTicks--;
        }
        boolean overcharged = overdriveTicks > 0;
        int interactionCd = overcharged ? 2 : 30;
        // Lv.1 starts super slow (0.73 px/tick) and scales up to 3.25 px/tick at Lv.10 (2x while Supercharged!)
        double speed = (0.45 + (level * 0.28)) * (overcharged ? 2.0 : 1.0) * timeScale;
        this.animTick += (0.08 + (level * 0.025)) * (overcharged ? 1.85 : 1.0) * timeScale;
        this.moving = false;

        if (advanceTimers && actionCooldown > 0) {
            actionCooldown--;
        }

        if (sensor != null && sensor.isBlocked(this.x, this.y)) {
            nudgeOutOfObstacle(sensor);
        }

        // STATE 1: Carrying an item
        if (heldItem != null) {
            StationType neededStation = heldItem.getRequiredStation();

            // Lv.4+ & Machine module enabled required to load items into processing machines
            if (neededStation != null && isMachineTaskActive()) {
                WorkStation targetStation = findEmptyStation(stations, neededStation);
                if (targetStation != null) {
                    double sx = targetStation.getX() + 42;
                    double sy = targetStation.getY() + 36;
                    double[] stand = getBestApproachPoint(sx, sy, 56, sensor);
                    boolean arrived = navigateTowards(stand[0], stand[1], speed, sensor);
                    if ((arrived || Math.hypot(sx - x, sy - y) <= 92) && actionCooldown <= 0) {
                        targetStation.placeItem(heldItem);
                        heldItem = null;
                        actionCooldown = interactionCd;
                    } else if (heldItem != null) {
                        syncHeldPosition();
                    }
                    return null;
                }
            }

            BinType targetBin = heldItem.getTargetBin();
            StorageBay bay = bays.get(targetBin);
            if (!isBinAvailable(bays, targetBin)) {
                // Target bin is full or being hauled: drop item on the floor and move on to other tasks
                heldItem.setPosition(
                        Math.max(24, Math.min(835, this.x - 23)),
                        Math.max(56, Math.min(440, this.y - 23))
                );
                heldItem.clearSpawnDrop();
                floorItems.add(heldItem);
                heldItem = null;
                actionCooldown = overcharged ? 2 : 15;
                return null;
            }

            double bx = bay.getX() + 44;
            double by = bay.getY() + 36;
            double[] binStand = getBestApproachPoint(bx, by, 58, sensor);
            boolean arrived = navigateTowards(binStand[0], binStand[1], speed, sensor);
            if ((arrived || Math.hypot(bx - x, by - y) <= 94) && actionCooldown <= 0) {
                WasteItem delivered = heldItem;
                heldItem = null;
                actionCooldown = interactionCd;
                return delivered;
            }
            syncHeldPosition();
            return null;
        }

        // STATE 2: Hands empty -> Forklift-First override (Lv.7+ & enabled)
        if (priority == BotPriority.FORKLIFT_FIRST && isForkliftTaskActive()) {
            for (StorageBay bay : bays.values()) {
                if (bay.isFull() && !bay.isBeingHauled()) {
                    double[] fkStand = getBestApproachPoint(forkliftX + 46, forkliftY + 36, 60, sensor);
                    navigateTowards(fkStand[0], fkStand[1], speed, sensor);
                    return null;
                }
            }
        }

        // Pick up the CLOSEST finished item waiting on a WorkStation (even if PROC is off)
        if (sortBinsEnabled) {
            WorkStation closestFinishedWs = null;
            double bestWsDist = Double.MAX_VALUE;
            for (WorkStation ws : stations) {
                if (ws.isFinished() && !ws.isBroken()) {
                    WasteItem stored = ws.getStoredItem();
                    if (stored == null || !isBinAvailable(bays, stored.getTargetBin())) continue;
                    double d = Math.hypot((ws.getX() + 42) - x, (ws.getY() + 36) - y);
                    if (d < bestWsDist) {
                        bestWsDist = d;
                        closestFinishedWs = ws;
                    }
                }
            }
            if (closestFinishedWs != null) {
                double sx = closestFinishedWs.getX() + 42;
                double sy = closestFinishedWs.getY() + 36;
                double[] stand = getBestApproachPoint(sx, sy, 56, sensor);
                boolean arrived = navigateTowards(stand[0], stand[1], speed, sensor);
                if ((arrived || bestWsDist <= 92 || Math.hypot(sx - x, sy - y) <= 96) && actionCooldown <= 0) {
                    this.heldItem = closestFinishedWs.removeItem();
                    if (this.heldItem != null) {
                        this.heldItem.clearSpawnDrop();
                        syncHeldPosition();
                        actionCooldown = interactionCd;
                    }
                }
                return null;
            }
        }

        // Find best eligible trash across Floor & Belt respecting active toggles and priority mode
        WasteItem closestTrash = null;
        boolean targetIsOnFloor = false;
        double bestTrashScore = Double.MAX_VALUE;
        double bestTrashDist = Double.MAX_VALUE;

        for (int pass = 0; pass < 2; pass++) {
            List<WasteItem> pool = (pass == 0) ? floorItems : beltItems;
            for (WasteItem item : pool) {
                if (item.isPowerUp()) continue;
                if (pass == 0 && item.isAirborne()) continue;
                if (pass == 1 && item.getSpawnDropTimer() > 0) continue;

                boolean needsMachine = (item.getRequiredStation() != null);
                boolean binAvailable = isBinAvailable(bays, item.getTargetBin());
                if (needsMachine) {
                    boolean hasOpenMachine = isMachineTaskActive()
                            && findEmptyStation(stations, item.getRequiredStation()) != null;
                    boolean canBinRaw = canUseMachines() && sortBinsEnabled && binAvailable;
                    if (!hasOpenMachine && !canBinRaw) continue;
                } else if (!sortBinsEnabled || !binAvailable) {
                    continue;
                }

                double d = Math.hypot((item.getX() + 23) - x, (item.getY() + 23) - y);
                double score = d;
                if (priority == BotPriority.BINS_FIRST && needsMachine) {
                    score += 5000.0; // Strictly prioritize ready-to-sort bin trash first
                } else if (priority == BotPriority.MACHINES_FIRST) {
                    if (!needsMachine) {
                        score += 5000.0; // Strictly prioritize processable trash first
                    } else if (findEmptyStation(stations, item.getRequiredStation()) == null) {
                        score += 2500.0; // Deprioritize if its matching machine is currently busy/broken
                    }
                }

                if (score < bestTrashScore) {
                    bestTrashScore = score;
                    bestTrashDist = d;
                    closestTrash = item;
                    targetIsOnFloor = (pass == 0);
                }
            }
        }

        if (closestTrash != null) {
            double ix = closestTrash.getX() + 23;
            double iy = closestTrash.getY() + 23;
            double standRadius = targetIsOnFloor ? 28 : 52;
            double[] stand = getBestApproachPoint(ix, iy, standRadius, sensor);

            boolean arrived = (bestTrashDist <= 86) || navigateTowards(stand[0], stand[1], speed, sensor);
            if ((arrived || Math.hypot(ix - x, iy - y) <= 90) && actionCooldown <= 0) {
                if (targetIsOnFloor) {
                    floorItems.remove(closestTrash);
                } else {
                    beltItems.remove(closestTrash);
                }
                this.heldItem = closestTrash;
                this.heldItem.clearSpawnDrop();
                syncHeldPosition();
                actionCooldown = interactionCd;
            }
            return null;
        }

        // Wake the Forklift driver when idle if any bin is full (Lv.7+ & enabled)
        if (isForkliftTaskActive()) {
            for (StorageBay bay : bays.values()) {
                if (bay.isFull() && !bay.isBeingHauled()) {
                    double[] fkStand = getBestApproachPoint(forkliftX + 46, forkliftY + 36, 60, sensor);
                    navigateTowards(fkStand[0], fkStand[1], speed, sensor);
                    return null;
                }
            }
        }

        navigateTowards(homeX, homeY, speed * 0.6, sensor);
        return null;
    }

    private double[] getBestApproachPoint(double centerX, double centerY, double standRadius, CollisionSensor sensor) {
        if (sensor == null) return new double[]{ centerX, centerY };

        int[][] distMap = computeBfsDistanceMap(sensor);
        double bestX = centerX;
        double bestY = centerY;
        double bestScore = Double.MAX_VALUE;

        double[] radii = { standRadius, standRadius + 14, standRadius + 26, 0 };
        double[] angles = {
                0, Math.PI, Math.PI / 2, -Math.PI / 2,
                Math.PI / 4, -Math.PI / 4, 3 * Math.PI / 4, -3 * Math.PI / 4
        };

        for (double r : radii) {
            for (double ang : angles) {
                double candX = Math.max(22, Math.min(878, centerX + Math.cos(ang) * r));
                double candY = Math.max(52, Math.min(495, centerY + Math.sin(ang) * r));
                if (!sensor.isBlocked(candX, candY)) {
                    int col = Math.max(0, Math.min(GRID_COLS - 1, (int) (candX / CELL_SIZE)));
                    int row = Math.max(2, Math.min(GRID_ROWS - 1, (int) (candY / CELL_SIZE)));
                    int bfsSteps = distMap[row][col];
                    double score = (bfsSteps < Integer.MAX_VALUE)
                            ? (bfsSteps * CELL_SIZE) + (Math.hypot(candX - x, candY - y) * 0.25)
                            : 100000 + Math.hypot(candX - x, candY - y);
                    if (score < bestScore) {
                        bestScore = score;
                        bestX = candX;
                        bestY = candY;
                    }
                }
            }
        }
        return new double[]{ bestX, bestY };
    }

    private int[][] computeBfsDistanceMap(CollisionSensor sensor) {
        int[][] dist = new int[GRID_ROWS][GRID_COLS];
        for (int r = 0; r < GRID_ROWS; r++) {
            for (int c = 0; c < GRID_COLS; c++) dist[r][c] = Integer.MAX_VALUE;
        }
        int startCol = Math.max(0, Math.min(GRID_COLS - 1, (int) (this.x / CELL_SIZE)));
        int startRow = Math.max(2, Math.min(GRID_ROWS - 1, (int) (this.y / CELL_SIZE)));

        Queue<int[]> q = new ArrayDeque<>();
        q.add(new int[]{ startRow, startCol });
        dist[startRow][startCol] = 0;

        int[] dR = { -1, 1, 0, 0 };
        int[] dC = { 0, 0, -1, 1 };

        while (!q.isEmpty()) {
            int[] curr = q.poll();
            int r = curr[0], c = curr[1];
            for (int i = 0; i < 4; i++) {
                int nr = r + dR[i], nc = c + dC[i];
                if (nr < 2 || nr >= GRID_ROWS || nc < 0 || nc >= GRID_COLS) continue;
                if (dist[nr][nc] != Integer.MAX_VALUE) continue;
                double wx = nc * CELL_SIZE + 10.0;
                double wy = nr * CELL_SIZE + 10.0;
                if (sensor != null && sensor.isBlocked(wx, wy)) continue;
                dist[nr][nc] = dist[r][c] + 1;
                q.add(new int[]{ nr, nc });
            }
        }
        return dist;
    }

    private boolean navigateTowards(double tx, double ty, double speed, CollisionSensor sensor) {
        double directDist = Math.hypot(tx - this.x, ty - this.y);
        if (directDist <= speed + 8) {
            stuckTicks = 0;
            return true;
        }

        if (Math.hypot(this.x - lastX, this.y - lastY) < speed * 0.35) {
            stuckTicks++;
            if (stuckTicks >= 5 && escapeTicks <= 0 && sensor != null) {
                escapeAngle = findMostOpenDirection(sensor);
                escapeTicks = 14;
                stuckTicks = 0;
            }
        } else {
            stuckTicks = 0;
        }
        lastX = this.x;
        lastY = this.y;

        if (escapeTicks > 0) {
            escapeTicks--;
            double ex = Math.max(22, Math.min(878, this.x + Math.cos(escapeAngle) * speed));
            double ey = Math.max(52, Math.min(495, this.y + Math.sin(escapeAngle) * speed));
            if (sensor == null || !sensor.isBlocked(ex, ey)) {
                this.facingDx = Math.cos(escapeAngle);
                this.facingDy = Math.sin(escapeAngle);
                this.x = ex;
                this.y = ey;
                this.moving = true;
                return false;
            }
            escapeTicks = 0;
        }

        double waypointX = tx;
        double waypointY = ty;

        if (sensor != null && isLineBlocked(this.x, this.y, tx, ty, sensor)) {
            double[] bfsNext = computeNextBfsWaypoint(tx, ty, sensor);
            if (bfsNext != null) {
                waypointX = bfsNext[0];
                waypointY = bfsNext[1];
            }
        }

        double baseAngle = Math.atan2(waypointY - this.y, waypointX - this.x);
        double[] slideAngles = {
                0, 0.35, -0.35, 0.70, -0.70, 1.05, -1.05,
                1.40, -1.40, 1.75, -1.75, 2.15, -2.15
        };

        for (double offset : slideAngles) {
            double ang = baseAngle + offset;
            double vx = Math.cos(ang);
            double vy = Math.sin(ang);
            double nextX = Math.max(22, Math.min(878, this.x + vx * speed));
            double nextY = Math.max(52, Math.min(495, this.y + vy * speed));
            if (sensor == null || !sensor.isBlocked(nextX, nextY)) {
                this.facingDx = this.facingDx * 0.65 + vx * 0.35;
                this.facingDy = this.facingDy * 0.65 + vy * 0.35;
                this.x = nextX;
                this.y = nextY;
                this.moving = true;
                return false;
            }
        }

        return false;
    }

    private double findMostOpenDirection(CollisionSensor sensor) {
        double bestAngle = 0;
        double bestScore = -1;
        for (int a = 0; a < 16; a++) {
            double ang = a * (Math.PI / 8.0);
            double score = 0;
            for (int dist = 12; dist <= 72; dist += 12) {
                double tx = Math.max(22, Math.min(878, this.x + Math.cos(ang) * dist));
                double ty = Math.max(52, Math.min(495, this.y + Math.sin(ang) * dist));
                if (!sensor.isBlocked(tx, ty)) {
                    score += dist;
                } else {
                    break;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                bestAngle = ang;
            }
        }
        return bestAngle;
    }

    private boolean isLineBlocked(double x1, double y1, double x2, double y2, CollisionSensor sensor) {
        double dist = Math.hypot(x2 - x1, y2 - y1);
        int steps = Math.max(2, (int) (dist / 12.0));
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double sx = x1 + (x2 - x1) * t;
            double sy = y1 + (y2 - y1) * t;
            if (sensor.isBlocked(sx, sy)) return true;
        }
        return false;
    }

    private double[] computeNextBfsWaypoint(double targetX, double targetY, CollisionSensor sensor) {
        int startCol = Math.max(0, Math.min(GRID_COLS - 1, (int) (this.x / CELL_SIZE)));
        int startRow = Math.max(2, Math.min(GRID_ROWS - 1, (int) (this.y / CELL_SIZE)));
        int goalCol  = Math.max(0, Math.min(GRID_COLS - 1, (int) (targetX / CELL_SIZE)));
        int goalRow  = Math.max(2, Math.min(GRID_ROWS - 1, (int) (targetY / CELL_SIZE)));

        if (startCol == goalCol && startRow == goalRow) return null;

        boolean[][] visited = new boolean[GRID_ROWS][GRID_COLS];
        int[][] parentCol = new int[GRID_ROWS][GRID_COLS];
        int[][] parentRow = new int[GRID_ROWS][GRID_COLS];

        Queue<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{ startRow, startCol });
        visited[startRow][startCol] = true;

        int[] dRow = { -1, 1, 0, 0 };
        int[] dCol = { 0, 0, -1, 1 };

        int bestRow = startRow;
        int bestCol = startCol;
        double bestGoalDist = Double.MAX_VALUE;
        boolean reachedGoal = false;

        while (!queue.isEmpty()) {
            int[] curr = queue.poll();
            int r = curr[0];
            int c = curr[1];

            if (r == goalRow && c == goalCol) {
                bestRow = r;
                bestCol = c;
                reachedGoal = true;
                break;
            }

            double dToGoal = Math.hypot(c - goalCol, r - goalRow);
            if (!(r == startRow && c == startCol) && dToGoal < bestGoalDist) {
                bestGoalDist = dToGoal;
                bestRow = r;
                bestCol = c;
            }

            for (int dir = 0; dir < 4; dir++) {
                int nr = r + dRow[dir];
                int nc = c + dCol[dir];
                if (nr < 2 || nr >= GRID_ROWS || nc < 0 || nc >= GRID_COLS) continue;
                if (visited[nr][nc]) continue;

                double worldX = nc * CELL_SIZE + (CELL_SIZE / 2.0);
                double worldY = nr * CELL_SIZE + (CELL_SIZE / 2.0);
                if (sensor.isBlocked(worldX, worldY)) continue;

                visited[nr][nc] = true;
                parentRow[nr][nc] = r;
                parentCol[nr][nc] = c;
                queue.add(new int[]{ nr, nc });
            }
        }

        if (!reachedGoal && bestRow == startRow && bestCol == startCol) return null;

        int traceR = bestRow;
        int traceC = bestCol;
        int step2R = traceR, step2C = traceC;

        while (!(traceR == startRow && traceC == startCol)) {
            int pr = parentRow[traceR][traceC];
            int pc = parentCol[traceR][traceC];
            if (pr == startRow && pc == startCol) {
                break;
            }
            step2R = traceR;
            step2C = traceC;
            traceR = pr;
            traceC = pc;
        }

        return new double[]{
                step2C * CELL_SIZE + (CELL_SIZE / 2.0),
                step2R * CELL_SIZE + (CELL_SIZE / 2.0)
        };
    }

    private boolean isBinAvailable(Map<BinType, StorageBay> bays, BinType type) {
        StorageBay bay = bays.get(type);
        return bay != null && !bay.isFull() && !bay.isBeingHauled();
    }

    private WorkStation findEmptyStation(List<WorkStation> stations, StationType type) {
        for (WorkStation ws : stations) {
            if (ws.getType() == type && ws.isEmpty() && !ws.isBroken()) return ws;
        }
        return null;
    }

    private void syncHeldPosition() {
        if (heldItem != null) {
            heldItem.setPosition(this.x + (facingDx * 18) - 22, this.y + (facingDy * 14) - 24);
        }
    }

    private void nudgeOutOfObstacle(CollisionSensor sensor) {
        for (int r = 12; r <= 140; r += 12) {
            for (int a = 0; a < 8; a++) {
                double ang = a * (Math.PI / 4.0);
                double nx = Math.max(25, Math.min(875, this.x + Math.cos(ang) * r));
                double ny = Math.max(55, Math.min(490, this.y + Math.sin(ang) * r));
                if (!sensor.isBlocked(nx, ny)) {
                    this.x = nx;
                    this.y = ny;
                    return;
                }
            }
        }
    }

    public void activateOverdrive(int ticks) {
        this.overdriveTicks = Math.max(this.overdriveTicks, ticks);
        this.stuckTicks = 0;
        this.escapeTicks = 0;
        this.actionCooldown = 0;
    }

    public void addOverdrive(int extraTicks) {
        this.overdriveTicks += Math.max(0, extraTicks);
        this.stuckTicks = 0;
        this.escapeTicks = 0;
        this.actionCooldown = 0;
    }

    public boolean isOvercharged() { return overdriveTicks > 0; }
    public int getOverdriveTicks() { return overdriveTicks; }
    public float getOverdriveRatio() { return Math.min(1f, overdriveTicks / (float) OVERDRIVE_MAX_TICKS); }

    public void reset() {
        this.x = homeX;
        this.y = homeY;
        this.heldItem = null;
        this.moving = false;
        this.stuckTicks = 0;
        this.escapeTicks = 0;
        this.actionCooldown = 0;
        this.overdriveTicks = 0;
    }

    public int getLevel() { return level; }
    public void setLevel(int level) {
        this.level = Math.max(0, Math.min(10, level));
        if ((priority == BotPriority.MACHINES_FIRST && !canUseMachines())
                || (priority == BotPriority.FORKLIFT_FIRST && !canUseForklift())) {
            priority = BotPriority.BALANCED;
        }
    }
    public void upgrade() { if (level < 10) level++; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getFacingDx() { return facingDx; }
    public double getFacingDy() { return facingDy; }
    public boolean isMoving() { return moving; }
    public double getAnimTick() { return animTick; }
    public WasteItem getHeldItem() { return heldItem; }
}