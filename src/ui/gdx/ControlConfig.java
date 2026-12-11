package ui.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.Properties;

public class ControlConfig {
    private static final String CONFIG_FILE = new File(
            System.getProperty("user.dir"), "scrapyard_controls.properties").getAbsolutePath();

    public enum Action {
        P1_UP("P1 Move Up", 0),
        P1_DOWN("P1 Move Down", 0),
        P1_LEFT("P1 Move Left", 0),
        P1_RIGHT("P1 Move Right", 0),
        P1_ACTION("P1 Grab / Throw", 0),
        P1_DASH("P1 Dash", 0),
        P2_UP("P2 Move Up", 1),
        P2_DOWN("P2 Move Down", 1),
        P2_LEFT("P2 Move Left", 1),
        P2_RIGHT("P2 Move Right", 1),
        P2_ACTION("P2 Grab / Throw", 1),
        P2_DASH("P2 Dash", 1);

        public final String label;
        public final int playerIdx;
        Action(String label, int playerIdx) {
            this.label = label;
            this.playerIdx = playerIdx;
        }
    }

    public enum PadAssign {
        AUTO("AUTO (1 Pad: P2 | 2 Pads: BOTH)"),
        PLAYER_1("C1 -> P1  |  C2 -> P2"),
        PLAYER_2("C1 -> P2  |  C2 -> P1"),
        OFF("CONTROLLERS: OFF");

        public final String label;
        PadAssign(String label) { this.label = label; }
    }

    private final int[] bindings = new int[Action.values().length];
    private PadAssign padAssign = PadAssign.AUTO;
    private float bgmVolume = 0.35f;
    private float sfxVolume = 0.65f;

    // Native LWJGL3 GLFW Gamepad Polling (Supports PS5 DualSense USB & Bluetooth with zero extra JARs!)
    private final GLFWGamepadState[] padStates = { GLFWGamepadState.create(), GLFWGamepadState.create() };
    private final int[] connectedJids = { -1, -1 };
    private final String[] connectedNames = { null, null };

    private final double[] padMoveX = { 0, 0 };
    private final double[] padMoveY = { 0, 0 };
    private final double[] stickStrongX = { 0, 0 };
    private final double[] stickStrongY = { 0, 0 };
    private final double[] stickGraceTimer = { 0, 0 };
    private final double[] stickSnapbackGuard = { 0, 0 };
    private final double[] stickOppositeHold = { 0, 0 };
    private static final double SNAPBACK_STRONG_MAG = 0.50;
    private static final double SNAPBACK_GRACE_SEC  = 0.095;
    private static final double SNAPBACK_GUARD_SEC  = 0.115;
    private static final double SNAPBACK_HOLD_SEC   = 0.075;
    private static final double SNAPBACK_FORCE_MAG  = 0.80;
    private final double[] kbMoveX = { 0, 0 };
    private final double[] kbMoveY = { 0, 0 };
    private static final double KB_ACCEL_RATE = 7.5;  // ~0.13s ramp to full speed
    private static final double KB_DECEL_RATE = 18.0; // ~0.055s crisp stop (no ice-skating)
    private final double[] padAimX = { 0, 0 };
    private final double[] padAimY = { 0, 0 };
    private final boolean[] padActionHeld = { false, false };
    private final boolean[] prevPadActionHeld = { false, false };
    private final boolean[] padDashHeld = { false, false };
    private final boolean[] prevPadDashHeld = { false, false };
    private boolean padPauseHeld = false;
    private boolean prevPadPauseHeld = false;

    // Controller takeover tracking + Roblox-style D-pad UI/HUD navigation state
    private final boolean[] padActiveControl = { false, false };
    private final boolean[] padUiDpad = { false, false, false, false };     // 0:UP, 1:DOWN, 2:LEFT, 3:RIGHT
    private final boolean[] prevPadUiDpad = { false, false, false, false };
    private boolean padUiConfirmHeld = false, prevPadUiConfirmHeld = false;
    private boolean padUiCancelHeld = false, prevPadUiCancelHeld = false;
    private boolean padUiToggleHeld = false, prevPadUiToggleHeld = false;
    private double menuStickX = 0;

    public ControlConfig() {
        resetDefaults();
        load();
    }

    public void resetDefaults() {
        bindings[Action.P1_UP.ordinal()]     = Input.Keys.W;
        bindings[Action.P1_DOWN.ordinal()]   = Input.Keys.S;
        bindings[Action.P1_LEFT.ordinal()]   = Input.Keys.A;
        bindings[Action.P1_RIGHT.ordinal()]  = Input.Keys.D;
        bindings[Action.P1_ACTION.ordinal()] = Input.Keys.SPACE;
        bindings[Action.P1_DASH.ordinal()]   = Input.Keys.SHIFT_LEFT;

        bindings[Action.P2_UP.ordinal()]     = Input.Keys.UP;
        bindings[Action.P2_DOWN.ordinal()]   = Input.Keys.DOWN;
        bindings[Action.P2_LEFT.ordinal()]   = Input.Keys.LEFT;
        bindings[Action.P2_RIGHT.ordinal()]  = Input.Keys.RIGHT;
        bindings[Action.P2_ACTION.ordinal()] = Input.Keys.ENTER;
        bindings[Action.P2_DASH.ordinal()]   = Input.Keys.SHIFT_RIGHT;
        padAssign = PadAssign.AUTO;
    }

    public int getKey(Action action) {
        return bindings[action.ordinal()];
    }

    public void setKey(Action action, int keycode) {
        bindings[action.ordinal()] = keycode;
        save();
    }

    public String getKeyName(Action action) {
        return formatKeyShort(bindings[action.ordinal()]);
    }

    public static String formatKeyShort(int keycode) {
        return switch (keycode) {
            case Input.Keys.SHIFT_LEFT -> "L-SHIFT";
            case Input.Keys.SHIFT_RIGHT -> "R-SHIFT";
            case Input.Keys.CONTROL_LEFT -> "L-CTRL";
            case Input.Keys.CONTROL_RIGHT -> "R-CTRL";
            case Input.Keys.ALT_LEFT -> "L-ALT";
            case Input.Keys.ALT_RIGHT -> "R-ALT";
            case Input.Keys.SPACE -> "SPACE";
            case Input.Keys.ENTER -> "ENTER";
            case Input.Keys.BACKSPACE -> "BKSP";
            case Input.Keys.UP -> "UP";
            case Input.Keys.DOWN -> "DOWN";
            case Input.Keys.LEFT -> "LEFT";
            case Input.Keys.RIGHT -> "RIGHT";
            default -> Input.Keys.toString(keycode).toUpperCase();
        };
    }

    public Action findActionForKey(int keycode) {
        for (Action a : Action.values()) {
            if (bindings[a.ordinal()] == keycode) return a;
        }
        return null;
    }

    public PadAssign getPadAssign() { return padAssign; }

    public void cyclePadAssign() {
        PadAssign[] all = PadAssign.values();
        padAssign = all[(padAssign.ordinal() + 1) % all.length];
        save();
    }

    public float getBgmVolume() { return bgmVolume; }
    public float getSfxVolume() { return sfxVolume; }

    public void setAudioVolumes(float bgm, float sfx) {
        this.bgmVolume = Math.max(0f, Math.min(1f, bgm));
        this.sfxVolume = Math.max(0f, Math.min(1f, sfx));
    }

    public void save() {
        Properties props = new Properties();
        for (Action a : Action.values()) {
            props.setProperty(a.name(), String.valueOf(bindings[a.ordinal()]));
        }
        props.setProperty("padAssign", padAssign.name());
        props.setProperty("bgmVolume", String.format(java.util.Locale.US, "%.3f", bgmVolume));
        props.setProperty("sfxVolume", String.format(java.util.Locale.US, "%.3f", sfxVolume));
        try (FileOutputStream out = new FileOutputStream(CONFIG_FILE)) {
            props.store(out, "Scrapyard Shift Control & Keybind Settings");
        } catch (Exception ignored) {}
    }

    public void load() {
        File f = new File(CONFIG_FILE);
        if (!f.exists()) return;
        Properties props = new Properties();
        try (FileInputStream in = new FileInputStream(f)) {
            props.load(in);
            for (Action a : Action.values()) {
                String raw = props.getProperty(a.name());
                if (raw != null) {
                    bindings[a.ordinal()] = Integer.parseInt(raw);
                }
            }
            String pa = props.getProperty("padAssign");
            if (pa != null) {
                padAssign = PadAssign.valueOf(pa);
            }
            String bgm = props.getProperty("bgmVolume");
            if (bgm != null) {
                bgmVolume = Math.max(0f, Math.min(1f, Float.parseFloat(bgm)));
            }
            String sfx = props.getProperty("sfxVolume");
            if (sfx != null) {
                sfxVolume = Math.max(0f, Math.min(1f, Float.parseFloat(sfx)));
            }
        } catch (Exception ignored) {}
    }

    public void pollControllers(boolean coopMode) {
        prevPadActionHeld[0] = padActionHeld[0];
        prevPadActionHeld[1] = padActionHeld[1];
        prevPadDashHeld[0]   = padDashHeld[0];
        prevPadDashHeld[1]   = padDashHeld[1];
        prevPadPauseHeld     = padPauseHeld;
        prevPadUiConfirmHeld = padUiConfirmHeld;
        prevPadUiCancelHeld  = padUiCancelHeld;
        prevPadUiToggleHeld  = padUiToggleHeld;
        System.arraycopy(padUiDpad, 0, prevPadUiDpad, 0, 4);

        padMoveX[0] = padMoveY[0] = padAimX[0] = padAimY[0] = 0;
        padMoveX[1] = padMoveY[1] = padAimX[1] = padAimY[1] = 0;
        padActionHeld[0] = padActionHeld[1] = false;
        padDashHeld[0]   = padDashHeld[1]   = false;
        padPauseHeld = padUiConfirmHeld = padUiCancelHeld = padUiToggleHeld = false;
        padUiDpad[0] = padUiDpad[1] = padUiDpad[2] = padUiDpad[3] = false;
        menuStickX = 0;

        double dtSnap = Math.min(0.05, Gdx.graphics.getDeltaTime());
        for (int p = 0; p < 2; p++) {
            if (stickGraceTimer[p] > 0.0) stickGraceTimer[p] = Math.max(0.0, stickGraceTimer[p] - dtSnap);
            if (stickSnapbackGuard[p] > 0.0) stickSnapbackGuard[p] = Math.max(0.0, stickSnapbackGuard[p] - dtSnap);
        }

        updateKeyboardSmoothing(coopMode);

        connectedJids[0] = connectedJids[1] = -1;
        connectedNames[0] = connectedNames[1] = null;

        try {
            int found = 0;
            for (int jid = GLFW.GLFW_JOYSTICK_1; jid <= GLFW.GLFW_JOYSTICK_LAST && found < 2; jid++) {
                if (GLFW.glfwJoystickPresent(jid)) {
                    connectedJids[found] = jid;
                    String gName = GLFW.glfwJoystickIsGamepad(jid) ? GLFW.glfwGetGamepadName(jid) : GLFW.glfwGetJoystickName(jid);
                    connectedNames[found] = (gName != null && !gName.isEmpty()) ? gName : ("Controller " + (jid + 1));
                    found++;
                }
            }

            if (padAssign == PadAssign.OFF || found == 0) {
                padActiveControl[0] = false;
                padActiveControl[1] = false;
                return;
            }

            boolean p1HasPad;
            boolean p2HasPad;
            if (found >= 2 && coopMode) {
                if (padAssign == PadAssign.PLAYER_2) {
                    readGamepadIntoPlayer(0, 1);
                    readGamepadIntoPlayer(1, 0);
                } else {
                    readGamepadIntoPlayer(0, 0);
                    readGamepadIntoPlayer(1, 1);
                }
                p1HasPad = true;
                p2HasPad = true;
            } else {
                int targetPlayer = switch (padAssign) {
                    case PLAYER_1 -> 0;
                    case PLAYER_2 -> coopMode ? 1 : 0;
                    default -> coopMode ? 1 : 0;
                };
                readGamepadIntoPlayer(0, targetPlayer);
                p1HasPad = (targetPlayer == 0);
                p2HasPad = (targetPlayer == 1);
            }
            if (!p1HasPad) padActiveControl[0] = false;
            if (!p2HasPad) padActiveControl[1] = false;
        } catch (Throwable ignored) {}
    }

    private boolean isRawBtn(ByteBuffer btns, int index) {
        return btns != null && btns.limit() > index && btns.get(index) == GLFW.GLFW_PRESS;
    }

    private void applyLeftStick(int playerIdx, float lx, float ly, float deadzone) {
        double dt = Math.min(0.05, Gdx.graphics.getDeltaTime());
        double mag = Math.hypot(lx, ly);

        if (mag <= deadzone) {
            stickOppositeHold[playerIdx] = 0.0;
            if (stickGraceTimer[playerIdx] > 0.0) {
                stickSnapbackGuard[playerIdx] = SNAPBACK_GUARD_SEC;
                stickGraceTimer[playerIdx] = 0.0;
            }
            return;
        }

        double dirX = lx / mag;
        double dirY = ly / mag;
        double dot = dirX * stickStrongX[playerIdx] + dirY * stickStrongY[playerIdx];

        // Catch single-frame snapback jumps that cross center between 60Hz polls
        if (stickGraceTimer[playerIdx] > 0.0 && dot < -0.25) {
            stickSnapbackGuard[playerIdx] = SNAPBACK_GUARD_SEC;
            stickGraceTimer[playerIdx] = 0.0;
        }

        if (stickSnapbackGuard[playerIdx] > 0.0) {
            if (dot < -0.25) {
                stickOppositeHold[playerIdx] += dt;
                if (mag < SNAPBACK_FORCE_MAG && stickOppositeHold[playerIdx] < SNAPBACK_HOLD_SEC) {
                    return; // Suppress thumbstick spring-back recoil
                }
                stickSnapbackGuard[playerIdx] = 0.0;
                stickOppositeHold[playerIdx] = 0.0;
            } else {
                stickSnapbackGuard[playerIdx] = 0.0;
                stickOppositeHold[playerIdx] = 0.0;
            }
        }

        if (mag >= SNAPBACK_STRONG_MAG) {
            stickStrongX[playerIdx] = dirX;
            stickStrongY[playerIdx] = dirY;
            stickGraceTimer[playerIdx] = SNAPBACK_GRACE_SEC;
        }

        double scaled = Math.min(1.0, (mag - deadzone) / (0.95 - deadzone));
        padMoveX[playerIdx] = dirX * scaled;
        padMoveY[playerIdx] = dirY * scaled;
        kbMoveX[playerIdx] = 0;
        kbMoveY[playerIdx] = 0;
        if (Math.abs(padMoveX[playerIdx]) > Math.abs(menuStickX)) {
            menuStickX = padMoveX[playerIdx];
        }
    }

    private void readGamepadIntoPlayer(int padSlot, int playerIdx) {
        int jid = connectedJids[padSlot];
        if (jid < 0) return;

        final float deadzone = 0.18f;
        ByteBuffer rawBtns = GLFW.glfwGetJoystickButtons(jid);
        ByteBuffer rawHats = GLFW.glfwGetJoystickHats(jid);
        // Windows DirectInput DualSense Touchpad click is raw button index 13 (when D-Pad uses hat)
        boolean rawTouchpad = (rawHats != null && rawHats.limit() > 0) && isRawBtn(rawBtns, 13);

        if (GLFW.glfwJoystickIsGamepad(jid) && GLFW.glfwGetGamepadState(jid, padStates[padSlot])) {
            GLFWGamepadState st = padStates[padSlot];
            applyLeftStick(playerIdx,
                    st.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X),
                    st.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y),
                    deadzone);

            // D-Pad moves selection while UI Navigation mode is active
            if (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP) == GLFW.GLFW_PRESS)    padUiDpad[0] = true;
            if (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN) == GLFW.GLFW_PRESS)  padUiDpad[1] = true;
            if (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT) == GLFW.GLFW_PRESS)  padUiDpad[2] = true;
            if (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT) == GLFW.GLFW_PRESS) padUiDpad[3] = true;

            float rx = st.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X);
            float ry = st.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y);
            if (Math.hypot(rx, ry) > 0.30f) {
                padAimX[playerIdx] = rx;
                padAimY[playerIdx] = ry;
            }

            boolean cross    = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_A) == GLFW.GLFW_PRESS);
            boolean circle   = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_B) == GLFW.GLFW_PRESS);
            boolean square   = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_X) == GLFW.GLFW_PRESS);
            boolean triangle = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_Y) == GLFW.GLFW_PRESS);
            boolean l1       = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER) == GLFW.GLFW_PRESS);
            boolean r1       = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER) == GLFW.GLFW_PRESS);
            boolean l2       = st.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER) > 0.35f;
            boolean r2       = st.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER) > 0.35f;
            boolean l3       = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB) == GLFW.GLFW_PRESS);
            boolean r3       = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB) == GLFW.GLFW_PRESS);
            boolean back     = (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_BACK) == GLFW.GLFW_PRESS);

            if (cross) padUiConfirmHeld = true;
            if (circle) padUiCancelHeld = true;
            if (rawTouchpad || back) padUiToggleHeld = true;

            // Interact: X (Cross), Square, R1, R2, R3
            padActionHeld[playerIdx] = cross || square || r1 || r2 || r3;
            // Dash: Triangle, O (Circle), L1, L2, L3
            padDashHeld[playerIdx]   = triangle || circle || l1 || l2 || l3;

            if (st.buttons(GLFW.GLFW_GAMEPAD_BUTTON_START) == GLFW.GLFW_PRESS) {
                padPauseHeld = true;
            }
        } else {
            // Raw HID DualSense fallback (0:Sq, 1:X, 2:O, 3:Tri, 4:L1, 5:R1, 6:L2, 7:R2, 8:Create, 9:Opt, 10:L3, 11:R3, 13:Touchpad)
            FloatBuffer axes = GLFW.glfwGetJoystickAxes(jid);
            if (axes != null && axes.limit() >= 2) {
                applyLeftStick(playerIdx, axes.get(0), axes.get(1), deadzone);
                if (axes.limit() >= 4) {
                    float rx = axes.get(2);
                    float ry = axes.get(3);
                    if (Math.hypot(rx, ry) > 0.30f) {
                        padAimX[playerIdx] = rx;
                        padAimY[playerIdx] = ry;
                    }
                }
            }
            if (rawHats != null && rawHats.limit() >= 1) {
                int hat = rawHats.get(0);
                if ((hat & GLFW.GLFW_HAT_UP) != 0)    padUiDpad[0] = true;
                if ((hat & GLFW.GLFW_HAT_DOWN) != 0)  padUiDpad[1] = true;
                if ((hat & GLFW.GLFW_HAT_LEFT) != 0)  padUiDpad[2] = true;
                if ((hat & GLFW.GLFW_HAT_RIGHT) != 0) padUiDpad[3] = true;
            }
            if (rawBtns != null && rawBtns.limit() >= 6) {
                boolean square   = isRawBtn(rawBtns, 0);
                boolean cross    = isRawBtn(rawBtns, 1);
                boolean circle   = isRawBtn(rawBtns, 2);
                boolean triangle = isRawBtn(rawBtns, 3);
                boolean l1       = isRawBtn(rawBtns, 4);
                boolean r1       = isRawBtn(rawBtns, 5);
                boolean l2       = isRawBtn(rawBtns, 6);
                boolean r2       = isRawBtn(rawBtns, 7);
                boolean create   = isRawBtn(rawBtns, 8);
                boolean options  = isRawBtn(rawBtns, 9);
                boolean l3       = isRawBtn(rawBtns, 10);
                boolean r3       = isRawBtn(rawBtns, 11);

                if (cross) padUiConfirmHeld = true;
                if (circle) padUiCancelHeld = true;
                if (rawTouchpad || create) padUiToggleHeld = true;

                padActionHeld[playerIdx] = cross || square || r1 || r2 || r3;
                padDashHeld[playerIdx]   = triangle || circle || l1 || l2 || l3;
                if (options) padPauseHeld = true;
            }
        }

        if (Math.abs(padMoveX[playerIdx]) > 0 || Math.abs(padMoveY[playerIdx]) > 0
                || hasPadAim(playerIdx) || padActionHeld[playerIdx] || padDashHeld[playerIdx]) {
            padActiveControl[playerIdx] = true;
        }
    }

    private void updateKeyboardSmoothing(boolean coopMode) {
        double dt = Math.min(0.05, Gdx.graphics.getDeltaTime());
        for (int p = 0; p < 2; p++) {
            double tx = 0;
            double ty = 0;
            if (p == 0) {
                if (Gdx.input.isKeyPressed(getKey(Action.P1_LEFT)) || (!coopMode && Gdx.input.isKeyPressed(Input.Keys.LEFT))) tx -= 1;
                if (Gdx.input.isKeyPressed(getKey(Action.P1_RIGHT)) || (!coopMode && Gdx.input.isKeyPressed(Input.Keys.RIGHT))) tx += 1;
                if (Gdx.input.isKeyPressed(getKey(Action.P1_UP)) || (!coopMode && Gdx.input.isKeyPressed(Input.Keys.UP))) ty -= 1;
                if (Gdx.input.isKeyPressed(getKey(Action.P1_DOWN)) || (!coopMode && Gdx.input.isKeyPressed(Input.Keys.DOWN))) ty += 1;
            } else if (coopMode) {
                if (Gdx.input.isKeyPressed(getKey(Action.P2_LEFT))) tx -= 1;
                if (Gdx.input.isKeyPressed(getKey(Action.P2_RIGHT))) tx += 1;
                if (Gdx.input.isKeyPressed(getKey(Action.P2_UP))) ty -= 1;
                if (Gdx.input.isKeyPressed(getKey(Action.P2_DOWN))) ty += 1;
            }

            if (tx != 0 || ty != 0) {
                padActiveControl[p] = false;
                double len = Math.hypot(tx, ty);
                tx /= len;
                ty /= len;
            }

            kbMoveX[p] = approachAxis(kbMoveX[p], tx, dt);
            kbMoveY[p] = approachAxis(kbMoveY[p], ty, dt);
        }
    }

    private double approachAxis(double cur, double target, double dt) {
        boolean braking = (target == 0.0) || (cur * target < 0.0);
        double step = (braking ? KB_DECEL_RATE : KB_ACCEL_RATE) * dt;
        if (Math.abs(target - cur) <= step) {
            return target;
        }
        return cur + Math.signum(target - cur) * step;
    }

    public double getMoveX(int playerIdx, boolean coopMode) {
        if (Math.abs(padMoveX[playerIdx]) > 0.0 || Math.abs(padMoveY[playerIdx]) > 0.0) {
            return padMoveX[playerIdx];
        }
        return kbMoveX[playerIdx];
    }

    public double getMoveY(int playerIdx, boolean coopMode) {
        if (Math.abs(padMoveX[playerIdx]) > 0.0 || Math.abs(padMoveY[playerIdx]) > 0.0) {
            return padMoveY[playerIdx];
        }
        return kbMoveY[playerIdx];
    }

    public void notifyKeyboardMouseInput(int playerIdx) { padActiveControl[playerIdx] = false; }
    public boolean isControllerControlling(int playerIdx) { return padActiveControl[playerIdx]; }
    public boolean isPadUiUpJustPressed()      { return padUiDpad[0] && !prevPadUiDpad[0]; }
    public boolean isPadUiDownJustPressed()    { return padUiDpad[1] && !prevPadUiDpad[1]; }
    public boolean isPadUiLeftJustPressed()    { return padUiDpad[2] && !prevPadUiDpad[2]; }
    public boolean isPadUiRightJustPressed()   { return padUiDpad[3] && !prevPadUiDpad[3]; }
    public boolean isPadUiConfirmJustPressed() { return padUiConfirmHeld && !prevPadUiConfirmHeld; }
    public boolean isPadUiCancelJustPressed()  { return padUiCancelHeld && !prevPadUiCancelHeld; }
    public boolean isPadUiToggleJustPressed()  { return padUiToggleHeld && !prevPadUiToggleHeld; }
    public double getMenuStickX()              { return menuStickX; }

    public boolean hasPadAim(int playerIdx) {
        return Math.hypot(padAimX[playerIdx], padAimY[playerIdx]) > 0.30;
    }
    public double getPadAimX(int playerIdx) { return padAimX[playerIdx]; }
    public double getPadAimY(int playerIdx) { return padAimY[playerIdx]; }

    public boolean isPadActionJustPressed(int playerIdx)  { return padActionHeld[playerIdx] && !prevPadActionHeld[playerIdx]; }
    public boolean isPadActionJustReleased(int playerIdx) { return !padActionHeld[playerIdx] && prevPadActionHeld[playerIdx]; }
    public boolean isPadDashJustPressed(int playerIdx)    { return padDashHeld[playerIdx] && !prevPadDashHeld[playerIdx]; }
    public boolean isPadPauseJustPressed()                { return padPauseHeld && !prevPadPauseHeld; }

    public String getControllerStatusText() {
        if (connectedJids[0] < 0) return "NO CONTROLLER DETECTED (Plug in PS5 DualSense via USB/BT)";
        if (connectedJids[1] >= 0) return "2 CONTROLLERS: " + connectedNames[0] + " & " + connectedNames[1];
        return "CONNECTED: " + connectedNames[0] + " (X/Sq/R1-R3: Act | Tri/O/L1-L3: Dash | Touchpad: UI)";
    }

    public void dispose() {
        for (GLFWGamepadState st : padStates) {
            if (st != null) st.free();
        }
    }
}