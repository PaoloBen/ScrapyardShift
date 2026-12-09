package ui.gdx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;

/**
 * Generates unified 32x96 (3 stacked 32x32 native frames, drawn 2x = 64x64) Soul Knight-style
 * paper-doll sheets:
 *   Row 0 (y =  0..31): Front (DOWN)
 *   Row 1 (y = 32..63): Side-Right (RIGHT; automatically flipped horizontally for LEFT)
 *   Row 2 (y = 64..95): Back (UP)
 * Tintable layers use a 4-stop grayscale ramp (HI / MID / SH / DK) so in-game color pickers
 * preserve shading depth. Fixed-color accents live in untinted *_detail.png sheets.
 */
public class PlayerSpriteGenerator {
    private static final Color OUT = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
    private static final Color HI  = new Color(1.00f, 1.00f, 1.00f, 1f);
    private static final Color MID = new Color(0.86f, 0.86f, 0.86f, 1f);
    private static final Color SH  = new Color(0.64f, 0.64f, 0.64f, 1f);
    private static final Color DK  = new Color(0.44f, 0.44f, 0.44f, 1f);

    private static Pixmap newSheet() {
        return new Pixmap(32, 96, Pixmap.Format.RGBA8888);
    }

    private static void r(Pixmap pm, int row, int x, int y, int w, int h, Color c) {
        if (w <= 0 || h <= 0) return;
        pm.setColor(c);
        pm.fillRectangle(x, row * 32 + y, w, h);
    }

    private static void p(Pixmap pm, int row, int x, int y, Color c) {
        pm.setColor(c);
        pm.drawPixel(x, row * 32 + y);
    }

    private static void chamferBox(Pixmap pm, int row, int x, int y, int w, int h, Color c) {
        r(pm, row, x + 1, y, w - 2, h, c);
        r(pm, row, x, y + 1, w, h - 2, c);
    }

    // ==================== 1. BASE SHADOW, HEAD, BODY, HANDS, BOOTS ====================

    public static Pixmap buildShadow() {
        Pixmap pm = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        r(pm, 0, 8, 28, 16, 3, new Color(0f, 0f, 0f, 0.34f));
        r(pm, 0, 6, 29, 20, 2, new Color(0f, 0f, 0f, 0.24f));
        r(pm, 0, 10, 29, 12, 2, new Color(0f, 0f, 0f, 0.28f));
        return pm;
    }

    public static Pixmap buildHead(boolean female) {
        Pixmap pm = newSheet();
        for (int row = 0; row < 3; row++) {
            // Subtle shaded neck
            r(pm, row, 13, 17, 6, 3, OUT);
            r(pm, row, 14, 18, 4, 2, SH);

            // Ears (Front/Back show both; Side-Right shows back-left ear cleanly)
            if (row != 1) {
                r(pm, row, 6, 12, 3, 4, OUT);
                r(pm, row, 7, 13, 2, 2, MID);
                p(pm, row, 7, 14, SH);
                r(pm, row, 23, 12, 3, 4, OUT);
                r(pm, row, 23, 13, 2, 2, MID);
                p(pm, row, 24, 14, SH);
            } else {
                r(pm, row, 6, 12, 4, 4, OUT);
                r(pm, row, 7, 13, 2, 2, MID);
                p(pm, row, 8, 14, SH);
            }

            // Soul Knight rounded chibi head (x=8..23, y=6..18)
            r(pm, row, 10, 6, 12, 13, OUT);
            r(pm, row, 9, 7, 14, 11, OUT);
            r(pm, row, 8, 8, 16, 9, OUT);

            // Inner skin volume
            r(pm, row, 10, 7, 12, 11, MID);
            r(pm, row, 9, 8, 14, 9, MID);

            // Soft directional lighting & jawline shading
            r(pm, row, 11, 7, 10, 2, HI);
            r(pm, row, 10, 17, 12, 1, SH);
            r(pm, row, 9, 15, 1, 2, SH);
            r(pm, row, 22, 15, 1, 2, SH);

            if (female) {
                // Slightly softer tapered chibi chin
                p(pm, row, 9, 17, OUT);
                p(pm, row, 22, 17, OUT);
                p(pm, row, 10, 17, SH);
                p(pm, row, 21, 17, SH);
            }
            if (row == 1) {
                // 3/4 side highlight toward the front cheek, warm shade toward the back
                r(pm, row, 19, 8, 3, 8, HI);
                r(pm, row, 9, 8, 2, 9, SH);
                p(pm, row, 22, 16, SH);
            }
        }
        return pm;
    }

    public static Pixmap buildBody(boolean female) {
        // Base skin torso underneath clothes (tucked neatly inside outfit bounds)
        Pixmap pm = newSheet();
        for (int row = 0; row < 3; row++) {
            int x0 = (row == 1) ? 11 : (female ? 10 : 9);
            int w  = (row == 1) ? 10 : (female ? 12 : 14);
            r(pm, row, x0, 18, w, 8, OUT);
            r(pm, row, x0 + 1, 19, w - 2, 6, MID);
            r(pm, row, x0 + 1, 23, w - 2, 2, SH);
        }
        return pm;
    }

    public static Pixmap buildHand(boolean isRight) {
        Pixmap pm = newSheet();
        // Row 0 (Front): cute rounded 4x4 chibi hands at the sides
        int fx = isRight ? 23 : 5;
        chamferBox(pm, 0, fx, 20, 4, 4, OUT);
        r(pm, 0, fx + 1, 21, 2, 2, MID);
        p(pm, 0, fx + 1, 21, HI);
        p(pm, 0, fx + 2, 22, SH);

        // Row 1 (Side-Right): left = far hand forward, right = near hand at hip
        int sx = isRight ? 12 : 20;
        int sy = isRight ? 21 : 20;
        chamferBox(pm, 1, sx, sy, 4, 4, OUT);
        r(pm, 1, sx + 1, sy + 1, 2, 2, isRight ? MID : SH);
        if (isRight) p(pm, 1, sx + 1, sy + 1, HI);

        // Row 2 (Back): tucked behind shoulders
        int bx = isRight ? 23 : 5;
        chamferBox(pm, 2, bx, 19, 4, 4, OUT);
        r(pm, 2, bx + 1, 20, 2, 2, SH);
        p(pm, 2, bx + 1, 20, MID);
        return pm;
    }

    public static Pixmap buildBoot(boolean isRight) {
        Pixmap pm = newSheet();
        Color cuff  = Color.valueOf("667485");
        Color body  = Color.valueOf("3A4352");
        Color shade = Color.valueOf("242A33");
        Color sole  = Color.valueOf("1A1E24");

        // Row 0 (Front) & Row 2 (Back)
        int bx = isRight ? 17 : 9;
        for (int row : new int[]{ 0, 2 }) {
            chamferBox(pm, row, bx, 25, 6, 5, OUT);
            r(pm, row, bx + 1, 26, 4, 3, body);
            r(pm, row, bx + 1, 26, 4, 1, row == 0 ? cuff : shade);
            r(pm, row, bx + 1, 28, 4, 1, sole);
            if (row == 0) {
                // Steel toe cap highlight
                p(pm, row, isRight ? bx + 2 : bx + 3, 27, cuff);
            }
        }

        // Row 1 (Side-Right): near foot (bright, drawn on top) at x=11, far foot (dark, behind) at x=15
        int sx = isRight ? 11 : 15;
        chamferBox(pm, 1, sx, 25, 7, 5, OUT);
        r(pm, 1, sx + 1, 26, 5, 3, isRight ? body : shade);
        r(pm, 1, sx + 4, 26, 2, 2, isRight ? cuff : body);
        r(pm, 1, sx + 1, 28, 5, 1, sole);
        return pm;
    }

    public static Pixmap buildBootDetail(boolean isRight) {
        // Untinted 32x96 overlay for boot accents (rubber soles, buckles, laces, metallic toe glints)
        Pixmap pm = newSheet();
        Color sole = Color.valueOf("1A1E24");
        Color glint = Color.valueOf("DCE8F2");

        // Row 0 (Front) & Row 2 (Back)
        int bx = isRight ? 17 : 9;
        for (int row : new int[]{ 0, 2 }) {
            r(pm, row, bx + 1, 28, 4, 1, sole);
            if (row == 0) {
                p(pm, row, isRight ? bx + 2 : bx + 3, 27, glint);
            }
        }

        // Row 1 (Side-Right)
        int sx = isRight ? 15 : 11;
        r(pm, 1, sx + 1, 28, 5, 1, sole);
        if (isRight) {
            p(pm, 1, sx + 4, 26, glint);
        }
        return pm;
    }

    // ==================== 2. SOUL KNIGHT EXPRESSIVE EYES ====================

    public static Pixmap buildEyesOpen(boolean female) {
        Pixmap pm = newSheet();
        Color lash = OUT;
        Color lidSh = new Color(0.84f, 0.88f, 0.94f, 1f);

        // Row 0 (Front): Left (x=11..13), Right (x=18..20), y=11..14
        r(pm, 0, 11, 11, 3, 1, lash);
        r(pm, 0, 18, 11, 3, 1, lash);
        r(pm, 0, 11, 12, 3, 3, Color.WHITE);
        r(pm, 0, 18, 12, 3, 3, Color.WHITE);
        p(pm, 0, 11, 12, lidSh);
        p(pm, 0, 20, 12, lidSh);
        if (female) {
            // Soul Knight winged outer lashes + delicate lower lash
            p(pm, 0, 10, 11, lash); p(pm, 0, 10, 12, lash);
            p(pm, 0, 21, 11, lash); p(pm, 0, 21, 12, lash);
            p(pm, 0, 11, 14, lidSh); p(pm, 0, 20, 14, lidSh);
        }

        // Row 1 (Side-Right): Near eye (x=13..15), Far eye (x=19..20)
        r(pm, 1, 13, 11, 3, 1, lash);
        r(pm, 1, 19, 11, 2, 1, lash);
        r(pm, 1, 13, 12, 3, 3, Color.WHITE);
        r(pm, 1, 19, 12, 2, 3, Color.WHITE);
        p(pm, 1, 13, 12, lidSh);
        if (female) {
            p(pm, 1, 12, 11, lash); p(pm, 1, 12, 12, lash);
        }
        return pm;
    }

    public static Pixmap buildEyesIris() {
        Pixmap pm = newSheet();
        // Rich Soul Knight vertical iris gradient (dark under lash -> vivid mid -> bright lower catch)
        // Row 0 (Front)
        r(pm, 0, 12, 12, 2, 1, SH);  r(pm, 0, 12, 13, 2, 1, MID); r(pm, 0, 12, 14, 2, 1, HI);
        r(pm, 0, 18, 12, 2, 1, SH);  r(pm, 0, 18, 13, 2, 1, MID); r(pm, 0, 18, 14, 2, 1, HI);
        // Row 1 (Side-Right)
        r(pm, 1, 14, 12, 2, 1, SH);  r(pm, 1, 14, 13, 2, 1, MID); r(pm, 1, 14, 14, 2, 1, HI);
        r(pm, 1, 19, 12, 2, 1, SH);  r(pm, 1, 19, 13, 2, 1, MID); r(pm, 1, 19, 14, 2, 1, HI);
        return pm;
    }

    public static Pixmap buildEyesShine() {
        Pixmap pm = newSheet();
        // Crisp dark pupil core + glossy top-inner catchlight pixel
        // Row 0 (Front)
        p(pm, 0, 13, 13, OUT); p(pm, 0, 12, 12, Color.WHITE);
        p(pm, 0, 18, 13, OUT); p(pm, 0, 19, 12, Color.WHITE);
        // Row 1 (Side-Right)
        p(pm, 1, 15, 13, OUT); p(pm, 1, 14, 12, Color.WHITE);
        p(pm, 1, 20, 13, OUT); p(pm, 1, 19, 12, Color.WHITE);
        return pm;
    }

    public static Pixmap buildEyesBlink(boolean female) {
        Pixmap pm = newSheet();
        // Row 0 (Front)
        r(pm, 0, 11, 13, 3, 1, OUT);
        r(pm, 0, 18, 13, 3, 1, OUT);
        if (female) {
            p(pm, 0, 10, 12, OUT);
            p(pm, 0, 21, 12, OUT);
        }
        // Row 1 (Side-Right)
        r(pm, 1, 13, 13, 3, 1, OUT);
        r(pm, 1, 19, 13, 2, 1, OUT);
        if (female) {
            p(pm, 1, 12, 12, OUT);
        }
        return pm;
    }

    // ==================== 3. FACE FEATURES (1..6) ====================

    public static Pixmap buildFaceFeature(int idx) {
        Pixmap pm = newSheet();
        switch (idx) {
            case 1 -> { // Rosy Soul Knight Chibi Blush (untinted)
                Color soft = new Color(0.98f, 0.48f, 0.56f, 0.60f);
                Color core = new Color(0.96f, 0.38f, 0.48f, 0.85f);
                r(pm, 0, 9, 15, 3, 2, soft);  p(pm, 0, 10, 15, core);
                r(pm, 0, 20, 15, 3, 2, soft); p(pm, 0, 21, 15, core);
                r(pm, 1, 12, 15, 3, 2, soft); p(pm, 1, 13, 15, core);
                r(pm, 1, 20, 15, 2, 2, soft);
            }
            case 2 -> { // Delicate Cheek Freckles (tinted with shaded skin)
                Color dot = new Color(0.82f, 0.82f, 0.82f, 0.88f);
                p(pm, 0, 10, 15, dot); p(pm, 0, 12, 16, dot); p(pm, 0, 11, 15, dot);
                p(pm, 0, 20, 15, dot); p(pm, 0, 19, 16, dot); p(pm, 0, 21, 15, dot);
                p(pm, 1, 12, 15, dot); p(pm, 1, 14, 16, dot); p(pm, 1, 13, 15, dot);
            }
            case 3 -> { // Classic Handlebar Mustache (tinted with hair)
                r(pm, 0, 12, 15, 8, 2, OUT);
                r(pm, 0, 13, 15, 6, 1, MID);
                r(pm, 0, 14, 15, 4, 1, HI);
                p(pm, 0, 12, 16, SH); p(pm, 0, 19, 16, SH);
                r(pm, 1, 15, 15, 7, 2, OUT);
                r(pm, 1, 16, 15, 5, 1, MID);
                p(pm, 1, 21, 16, SH);
            }
            case 4 -> { // Sculpted Full Beard (tinted with hair)
                r(pm, 0, 9, 15, 14, 4, OUT);
                r(pm, 0, 10, 15, 12, 3, SH);
                r(pm, 0, 11, 16, 10, 2, MID);
                r(pm, 0, 13, 16, 6, 1, HI);
                r(pm, 0, 14, 15, 4, 1, DK); // Subtle mouth recess
                r(pm, 1, 11, 15, 11, 4, OUT);
                r(pm, 1, 12, 15, 9, 3, SH);
                r(pm, 1, 14, 16, 7, 2, MID);
                r(pm, 1, 17, 15, 3, 1, DK);
            }
            case 5 -> { // Anime Cheek Bandage (untinted)
                Color tape = Color.valueOf("F0D8AC");
                Color tapeSh = Color.valueOf("CFAF7E");
                r(pm, 0, 18, 15, 4, 2, tape);
                r(pm, 0, 18, 16, 4, 1, tapeSh);
                r(pm, 0, 19, 15, 2, 2, Color.WHITE);
                r(pm, 1, 12, 15, 4, 2, tape);
                r(pm, 1, 12, 16, 4, 1, tapeSh);
                r(pm, 1, 13, 15, 2, 2, Color.WHITE);
            }
            case 6 -> { // Expressive Soul Knight Eyebrows (tinted with hair)
                r(pm, 0, 10, 10, 4, 1, SH); p(pm, 0, 11, 10, MID);
                r(pm, 0, 18, 10, 4, 1, SH); p(pm, 0, 20, 10, MID);
                r(pm, 1, 12, 10, 4, 1, SH); p(pm, 1, 14, 10, MID);
                r(pm, 1, 19, 10, 3, 1, SH);
            }
        }
        return pm;
    }

    // ==================== 4. HAIR (0..6, MULTI-TONE SOUL KNIGHT STYLE) ====================

    public static Pixmap buildHairFront(int style) {
        Pixmap pm = newSheet();

        // Shared Row 2 (Back) base scalp with glossy Soul Knight highlight band
        r(pm, 2, 10, 4, 12, 13, OUT);
        r(pm, 2, 8, 6, 16, 11, OUT);
        r(pm, 2, 7, 8, 18, 8, OUT);
        r(pm, 2, 9, 5, 14, 11, MID);
        r(pm, 2, 8, 7, 16, 8, MID);
        // Glossy horizontal anime highlight ribbon across back crown
        r(pm, 2, 10, 7, 4, 2, HI); r(pm, 2, 15, 7, 3, 2, HI); r(pm, 2, 19, 7, 3, 2, HI);
        // Lower nape shadow
        r(pm, 2, 9, 14, 14, 2, SH);
        r(pm, 2, 11, 15, 10, 1, DK);

        switch (style) {
            case 0 -> { // Short Layered Crop
                // Front
                r(pm, 0, 9, 4, 14, 6, OUT);
                r(pm, 0, 7, 6, 18, 6, OUT);
                r(pm, 0, 10, 5, 12, 4, MID);
                r(pm, 0, 8, 7, 16, 3, MID);
                r(pm, 0, 10, 6, 5, 1, HI); r(pm, 0, 17, 6, 4, 1, HI);
                // Layered wispy forehead bangs
                r(pm, 0, 9, 9, 3, 2, MID); r(pm, 0, 14, 9, 3, 2, MID); r(pm, 0, 19, 9, 3, 2, MID);
                p(pm, 0, 10, 10, SH); p(pm, 0, 15, 10, SH); p(pm, 0, 20, 10, SH);
                // Short temples framing ears
                r(pm, 0, 8, 9, 2, 3, SH); r(pm, 0, 22, 9, 2, 3, SH);
                // Side-Right
                r(pm, 1, 8, 4, 15, 6, OUT);
                r(pm, 1, 7, 6, 17, 6, OUT);
                r(pm, 1, 9, 5, 13, 4, MID);
                r(pm, 1, 8, 7, 15, 3, MID);
                r(pm, 1, 12, 6, 6, 1, HI);
                r(pm, 1, 8, 9, 5, 4, SH); // Clean tapered side/back above ear
                r(pm, 1, 16, 9, 5, 2, MID); p(pm, 1, 20, 10, SH);
            }
            case 1 -> { // Soul Knight Spiky Anime Hair (fits neatly under full hats at y>=4)
                // Front spiky silhouette
                r(pm, 0, 9, 4, 14, 6, OUT);
                r(pm, 0, 7, 5, 18, 7, OUT);
                r(pm, 0, 6, 7, 20, 4, OUT);
                r(pm, 0, 10, 5, 12, 4, MID);
                r(pm, 0, 8, 6, 16, 4, MID);
                // Spiky crown highlights
                r(pm, 0, 9, 6, 4, 1, HI); r(pm, 0, 15, 5, 4, 2, HI); r(pm, 0, 20, 6, 3, 1, HI);
                // Sharp jagged front bangs
                r(pm, 0, 8, 9, 3, 3, SH);  p(pm, 0, 9, 12, OUT);
                r(pm, 0, 12, 9, 3, 2, MID); p(pm, 0, 13, 11, SH);
                r(pm, 0, 16, 9, 3, 3, MID); p(pm, 0, 17, 12, SH);
                r(pm, 0, 21, 9, 3, 3, SH);  p(pm, 0, 22, 12, OUT);
                // Side-Right spiky swept tips
                r(pm, 1, 7, 4, 16, 6, OUT);
                r(pm, 1, 6, 6, 18, 6, OUT);
                r(pm, 1, 8, 5, 14, 4, MID);
                r(pm, 1, 7, 7, 16, 3, MID);
                r(pm, 1, 11, 6, 6, 1, HI);
                r(pm, 1, 7, 9, 5, 4, SH);
                r(pm, 1, 15, 9, 3, 3, MID); r(pm, 1, 19, 9, 4, 2, MID);
                // Back spiky nape tufts
                r(pm, 2, 8, 16, 3, 2, OUT);  r(pm, 2, 9, 15, 2, 2, SH);
                r(pm, 2, 14, 16, 4, 2, OUT); r(pm, 2, 15, 15, 2, 2, SH);
                r(pm, 2, 21, 16, 3, 2, OUT); r(pm, 2, 21, 15, 2, 2, SH);
            }
            case 2 -> { // Side Sweep (dramatic diagonal fringe)
                // Front
                r(pm, 0, 9, 4, 14, 6, OUT);
                r(pm, 0, 7, 6, 18, 6, OUT);
                r(pm, 0, 10, 5, 12, 4, MID);
                r(pm, 0, 8, 7, 16, 3, MID);
                r(pm, 0, 11, 6, 7, 1, HI);
                // Swept diagonal fringe covering left temple down toward brow
                r(pm, 0, 8, 9, 12, 2, MID);
                r(pm, 0, 8, 11, 7, 1, SH);
                r(pm, 0, 8, 12, 4, 1, DK);
                r(pm, 0, 21, 9, 3, 3, SH);
                // Side-Right
                r(pm, 1, 8, 4, 15, 6, OUT);
                r(pm, 1, 7, 6, 17, 6, OUT);
                r(pm, 1, 9, 5, 13, 4, MID);
                r(pm, 1, 8, 7, 15, 3, MID);
                r(pm, 1, 12, 6, 6, 1, HI);
                r(pm, 1, 8, 9, 5, 4, SH);
                r(pm, 1, 14, 9, 9, 2, MID);
                r(pm, 1, 18, 11, 5, 1, SH);
            }
            case 3 -> { // Ponytail (Miner/Elf-style bangs + side locks + back ponytail)
                // Front
                r(pm, 0, 9, 4, 14, 6, OUT);
                r(pm, 0, 7, 6, 18, 6, OUT);
                r(pm, 0, 10, 5, 12, 4, MID);
                r(pm, 0, 8, 7, 16, 3, MID);
                r(pm, 0, 10, 6, 4, 1, HI); r(pm, 0, 16, 6, 5, 1, HI);
                r(pm, 0, 12, 9, 3, 2, MID); r(pm, 0, 17, 9, 3, 2, MID);
                // Side cheek locks
                r(pm, 0, 7, 9, 3, 7, OUT);  r(pm, 0, 8, 9, 2, 6, MID); p(pm, 0, 8, 14, SH);
                r(pm, 0, 22, 9, 3, 7, OUT); r(pm, 0, 22, 9, 2, 6, MID); p(pm, 0, 23, 14, SH);
                // Side-Right
                r(pm, 1, 8, 4, 15, 6, OUT);
                r(pm, 1, 7, 6, 17, 6, OUT);
                r(pm, 1, 9, 5, 13, 4, MID);
                r(pm, 1, 8, 7, 15, 3, MID);
                r(pm, 1, 12, 6, 6, 1, HI);
                r(pm, 1, 8, 9, 5, 7, SH);
                r(pm, 1, 19, 9, 4, 3, MID);
            }
            case 4 -> { // Long Flowing Hair (Wizard/Priest-style lush locks)
                // Front
                r(pm, 0, 9, 4, 14, 6, OUT);
                r(pm, 0, 6, 6, 20, 7, OUT);
                r(pm, 0, 10, 5, 12, 4, MID);
                r(pm, 0, 8, 7, 16, 3, MID);
                r(pm, 0, 10, 6, 4, 1, HI); r(pm, 0, 16, 6, 5, 1, HI);
                r(pm, 0, 11, 9, 4, 2, MID); r(pm, 0, 17, 9, 4, 2, MID);
                // Long front-framing shoulder locks
                r(pm, 0, 6, 9, 4, 14, OUT);  r(pm, 0, 7, 9, 3, 12, MID);  r(pm, 0, 7, 17, 2, 4, SH); p(pm, 0, 8, 12, HI);
                r(pm, 0, 22, 9, 4, 14, OUT); r(pm, 0, 22, 9, 3, 12, MID); r(pm, 0, 23, 17, 2, 4, SH); p(pm, 0, 23, 12, HI);
                // Side-Right
                r(pm, 1, 8, 4, 15, 6, OUT);
                r(pm, 1, 6, 6, 18, 6, OUT);
                r(pm, 1, 9, 5, 13, 4, MID);
                r(pm, 1, 8, 7, 15, 3, MID);
                r(pm, 1, 12, 6, 6, 1, HI);
                r(pm, 1, 6, 9, 6, 14, OUT); r(pm, 1, 7, 9, 4, 12, MID); r(pm, 1, 7, 16, 3, 5, SH);
                r(pm, 1, 19, 9, 4, 5, MID); p(pm, 1, 21, 13, SH);
            }
            case 5 -> { // Volumetric Curly / Afro Puffs
                // Front
                chamferBox(pm, 0, 6, 4, 20, 7, OUT);
                r(pm, 0, 5, 7, 22, 7, OUT);
                r(pm, 0, 7, 5, 18, 5, MID);
                r(pm, 0, 6, 8, 20, 2, MID);
                // Clustered curl highlights
                r(pm, 0, 9, 5, 3, 2, HI); r(pm, 0, 15, 5, 3, 2, HI); r(pm, 0, 20, 6, 3, 2, HI);
                r(pm, 0, 6, 9, 3, 5, SH); r(pm, 0, 23, 9, 3, 5, SH);
                p(pm, 0, 7, 10, MID); p(pm, 0, 24, 10, MID);
                // Side-Right
                chamferBox(pm, 1, 5, 4, 19, 7, OUT);
                r(pm, 1, 5, 7, 19, 7, OUT);
                r(pm, 1, 6, 5, 17, 5, MID);
                r(pm, 1, 10, 5, 4, 2, HI); r(pm, 1, 17, 6, 3, 2, HI);
                r(pm, 1, 6, 9, 6, 6, SH); p(pm, 1, 8, 11, MID);
                // Back wide afro puffs
                chamferBox(pm, 2, 5, 4, 22, 13, OUT);
                r(pm, 2, 6, 5, 20, 11, MID);
                r(pm, 2, 9, 6, 4, 2, HI); r(pm, 2, 16, 6, 5, 2, HI);
                r(pm, 2, 7, 13, 18, 3, SH);
            }
            case 6 -> { // Middle Part Curtain Bangs
                // Front
                r(pm, 0, 9, 4, 14, 6, OUT);
                r(pm, 0, 7, 6, 18, 6, OUT);
                r(pm, 0, 10, 5, 12, 4, MID);
                r(pm, 0, 8, 7, 16, 3, MID);
                r(pm, 0, 10, 6, 4, 1, HI); r(pm, 0, 18, 6, 4, 1, HI);
                // Clean center part + symmetric framing curtains
                r(pm, 0, 15, 5, 2, 4, DK);
                r(pm, 0, 8, 9, 5, 3, MID);  r(pm, 0, 8, 12, 3, 2, SH);
                r(pm, 0, 19, 9, 5, 3, MID); r(pm, 0, 21, 12, 3, 2, SH);
                // Side-Right
                r(pm, 1, 8, 4, 15, 6, OUT);
                r(pm, 1, 7, 6, 17, 6, OUT);
                r(pm, 1, 9, 5, 13, 4, MID);
                r(pm, 1, 8, 7, 15, 3, MID);
                r(pm, 1, 12, 6, 6, 1, HI);
                r(pm, 1, 8, 9, 5, 4, SH);
                r(pm, 1, 17, 9, 6, 3, MID); r(pm, 1, 20, 12, 3, 1, SH);
                // Back center part crease
                r(pm, 2, 15, 5, 2, 5, DK);
            }
            case 7 -> { // Smooth Bald Scalp Cap (tinted with skinColor instead of hairColor!)
                // Clear default Row 2 hair cap so back view uses a clean bald dome
                pm.setBlending(Pixmap.Blending.None);
                r(pm, 2, 0, 0, 32, 32, new Color(0, 0, 0, 0));
                pm.setBlending(Pixmap.Blending.SourceOver);

                for (int row = 0; row < 3; row++) {
                    // Clean dome crown matching head contour
                    r(pm, row, 10, 5, 12, 4, OUT);
                    r(pm, row, 9, 6, 14, 3, OUT);
                    r(pm, row, 10, 6, 12, 3, MID);
                    r(pm, row, 9, 7, 14, 2, MID);
                    // Crisp glossy bald specular shine
                    if (row == 1) {
                        r(pm, row, 15, 6, 5, 1, HI);
                        r(pm, row, 17, 7, 4, 1, HI);
                        r(pm, row, 9, 7, 2, 2, SH);
                    } else {
                        r(pm, row, 11, 6, 5, 1, HI);
                        r(pm, row, 12, 7, 3, 1, HI);
                        if (row == 2) {
                            r(pm, row, 10, 15, 12, 2, SH);
                        }
                    }
                }
            }
        }
        return pm;
    }

    public static Pixmap buildHairBack(int style) {
        Pixmap pm = newSheet();
        if (style == 3) { // Bouncy ponytail trailing behind head
            // Front view peek on right side
            r(pm, 0, 21, 10, 6, 10, OUT);
            r(pm, 0, 22, 11, 4, 8, SH);
            r(pm, 0, 23, 12, 2, 5, MID);
            // Side-Right full trailing tail to the left
            r(pm, 1, 2, 9, 7, 11, OUT);
            r(pm, 1, 3, 10, 5, 9, SH);
            r(pm, 1, 4, 11, 3, 6, MID);
            p(pm, 1, 5, 12, HI);
            // Back full cascading ponytail (renders beneath stationary hair tie)
            r(pm, 2, 12, 12, 8, 11, OUT);
            r(pm, 2, 11, 14, 10, 8, OUT);
            r(pm, 2, 13, 13, 6, 9, MID);
            r(pm, 2, 12, 15, 8, 6, MID);
            r(pm, 2, 14, 14, 3, 5, HI);
            r(pm, 2, 12, 20, 8, 2, SH);
        } else if (style == 4) { // Long flowing back hair behind torso
            r(pm, 0, 6, 10, 20, 14, OUT);
            r(pm, 0, 7, 11, 18, 12, SH);
            r(pm, 0, 8, 19, 16, 4, DK);
            r(pm, 1, 3, 10, 8, 14, OUT);
            r(pm, 1, 4, 11, 6, 12, SH);
            r(pm, 1, 5, 18, 4, 5, DK);
            // Back lush flowing curtain with scalloped hem
            r(pm, 2, 6, 9, 20, 15, OUT);
            r(pm, 2, 7, 9, 18, 13, MID);
            r(pm, 2, 8, 18, 16, 4, SH);
            r(pm, 2, 10, 20, 4, 2, DK);
            r(pm, 2, 18, 20, 4, 2, DK);
        }
        return pm;
    }

    public static Pixmap buildHairDetail(int style) {
        // Grayscale shadow mask rendered over the head using skinShade (HI = soft shadow, MID = deep hairline crease)
        Pixmap pm = newSheet();
        switch (style) {
            case 0 -> { // Short Layered Crop
                // Front
                r(pm, 0, 12, 10, 2, 1, HI);  r(pm, 0, 17, 10, 2, 1, HI);
                r(pm, 0, 9, 11, 3, 1, HI);   r(pm, 0, 14, 11, 3, 1, HI);  r(pm, 0, 19, 11, 3, 1, HI);
                p(pm, 0, 9, 12, HI);         p(pm, 0, 22, 12, HI);
                // Side-Right
                r(pm, 1, 13, 9, 1, 4, HI);   r(pm, 1, 11, 13, 2, 1, HI);
                r(pm, 1, 16, 11, 4, 1, HI);  p(pm, 1, 20, 11, MID);
            }
            case 1 -> { // Spiky Anime Hair
                // Front
                r(pm, 0, 11, 11, 2, 1, HI);  r(pm, 0, 15, 11, 1, 2, HI);  r(pm, 0, 19, 11, 2, 1, HI);
                r(pm, 0, 12, 12, 3, 1, HI);
                r(pm, 0, 9, 13, 2, 1, MID);  r(pm, 0, 16, 13, 3, 1, HI);  r(pm, 0, 21, 13, 2, 1, MID);
                // Side-Right
                r(pm, 1, 12, 9, 1, 4, HI);
                r(pm, 1, 15, 12, 3, 1, MID);
                r(pm, 1, 19, 11, 3, 1, HI);
            }
            case 2 -> { // Side Sweep
                // Front
                r(pm, 0, 9, 13, 3, 1, MID);  r(pm, 0, 12, 12, 3, 1, MID); r(pm, 0, 15, 11, 5, 1, HI);
                r(pm, 0, 9, 14, 2, 1, HI);   r(pm, 0, 12, 13, 2, 1, HI);
                p(pm, 0, 22, 12, HI);
                // Side-Right
                r(pm, 1, 13, 9, 1, 4, HI);
                r(pm, 1, 14, 11, 4, 1, HI);  r(pm, 1, 18, 12, 4, 1, MID);
            }
            case 3 -> { // Ponytail
                // Front
                r(pm, 0, 10, 10, 2, 1, HI);  r(pm, 0, 15, 10, 2, 1, HI);  r(pm, 0, 20, 10, 2, 1, HI);
                r(pm, 0, 12, 11, 3, 1, MID); r(pm, 0, 17, 11, 3, 1, MID);
                r(pm, 0, 10, 11, 1, 5, HI);  r(pm, 0, 21, 11, 1, 5, HI);
                // Side-Right
                r(pm, 1, 13, 9, 1, 6, HI);   r(pm, 1, 10, 16, 3, 1, HI);
                r(pm, 1, 19, 12, 3, 1, MID);
            }
            case 4 -> { // Long Flowing Hair
                // Front
                p(pm, 0, 10, 10, HI);        r(pm, 0, 15, 10, 2, 1, HI);  p(pm, 0, 21, 10, HI);
                r(pm, 0, 11, 11, 4, 1, MID); r(pm, 0, 17, 11, 4, 1, MID);
                r(pm, 0, 10, 11, 1, 6, MID); r(pm, 0, 21, 11, 1, 6, MID);
                // Side-Right
                r(pm, 1, 12, 9, 1, 8, MID);  r(pm, 1, 13, 10, 1, 6, HI);
                r(pm, 1, 18, 10, 1, 4, HI);  r(pm, 1, 19, 14, 3, 1, MID);
            }
            case 5 -> { // Volumetric Curly / Afro Puffs
                // Front
                r(pm, 0, 9, 10, 14, 1, MID);
                r(pm, 0, 10, 11, 3, 1, HI);  r(pm, 0, 14, 11, 4, 1, HI);  r(pm, 0, 19, 11, 3, 1, HI);
                r(pm, 0, 9, 11, 1, 3, HI);   r(pm, 0, 22, 11, 1, 3, HI);
                // Side-Right
                r(pm, 1, 13, 10, 9, 1, MID); r(pm, 1, 15, 11, 6, 1, HI);
                r(pm, 1, 12, 10, 1, 5, HI);
            }
            case 6 -> { // Middle Part Curtain Bangs
                // Front
                r(pm, 0, 13, 9, 6, 1, HI);
                r(pm, 0, 11, 12, 2, 1, MID); r(pm, 0, 19, 12, 2, 1, MID);
                r(pm, 0, 11, 13, 1, 2, HI);  r(pm, 0, 20, 13, 1, 2, HI);
                r(pm, 0, 9, 14, 2, 1, MID);  r(pm, 0, 21, 14, 2, 1, MID);
                // Side-Right
                r(pm, 1, 13, 9, 1, 4, HI);
                r(pm, 1, 17, 12, 3, 1, HI);  r(pm, 1, 20, 13, 2, 1, MID);
            }
        }
        return pm;
    }

    public static Pixmap buildHairPonytailTie() {
        Pixmap pm = newSheet();
        Color band = Color.valueOf("E84118");
        Color hi   = Color.valueOf("FF8A75");
        // Side-Right tie knot
        r(pm, 1, 6, 10, 3, 4, OUT);
        r(pm, 1, 7, 11, 2, 2, band);
        p(pm, 1, 7, 11, hi);
        // Back tie bar
        r(pm, 2, 12, 12, 8, 3, OUT);
        r(pm, 2, 13, 13, 6, 1, band);
        r(pm, 2, 14, 13, 3, 1, hi);
        return pm;
    }

    // ==================== 5. SOUL KNIGHT LAYERED OUTFITS (6 STYLES x 2 BODY TYPES) ====================

    private static void drawSoulTorso(Pixmap pm, int row, boolean female, Color main, Color hi, Color sh, Color dk) {
        if (row == 1) {
            // Side-Right profile torso
            int x0 = 10;
            int w  = female ? 11 : 12;
            chamferBox(pm, row, x0, 18, w, 9, OUT);
            r(pm, row, x0 + 1, 19, w - 2, 7, main);
            r(pm, row, x0 + 1, 19, w - 2, 1, hi);
            r(pm, row, x0 + 1, 20, 2, 6, sh);
            r(pm, row, x0 + 1, 25, w - 2, 1, dk);
            return;
        }
        if (female) {
            // Female: fitted shoulders, trim waist, subtle flared tunic hem
            r(pm, row, 9, 18, 14, 4, OUT);
            r(pm, row, 10, 21, 12, 3, OUT);
            r(pm, row, 9, 23, 14, 4, OUT);

            r(pm, row, 10, 19, 12, 2, main);
            r(pm, row, 11, 21, 10, 3, main);
            r(pm, row, 10, 24, 12, 2, main);
            r(pm, row, 10, 19, 12, 1, hi);
            r(pm, row, 10, 24, 12, 1, sh);
            r(pm, row, 10, 25, 12, 1, dk);
        } else {
            // Male: crisp V-taper shoulders -> trim work waist
            r(pm, row, 8, 18, 16, 5, OUT);
            r(pm, row, 9, 22, 14, 5, OUT);

            r(pm, row, 9, 19, 14, 3, main);
            r(pm, row, 10, 22, 12, 4, main);
            r(pm, row, 9, 19, 14, 1, hi);
            r(pm, row, 9, 21, 2, 1, sh);
            r(pm, row, 21, 21, 2, 1, sh);
            r(pm, row, 10, 24, 12, 1, sh);
            r(pm, row, 10, 25, 12, 1, dk);
        }
    }

    public static Pixmap buildSuitBase(boolean female, int style) {
        Pixmap pm = newSheet();
        for (int row = 0; row < 3; row++) {
            if (style == 2) {
                // Safety Vest: only the fitted sleeveless vest body is tinted
                int x0 = (row == 1) ? 11 : (female ? 10 : 9);
                int w  = (row == 1) ? (female ? 9 : 10) : (female ? 12 : 14);
                r(pm, row, x0, 18, w, 8, OUT);
                r(pm, row, x0 + 1, 19, w - 2, 6, MID);
                r(pm, row, x0 + 1, 19, w - 2, 1, HI);
                r(pm, row, x0 + 1, 24, w - 2, 1, SH);
            } else if (style == 5) {
                // T-Shirt: upper shirt tinted; denim pants live in untinted detail
                int x0 = (row == 1) ? 10 : (female ? 9 : 8);
                int w  = (row == 1) ? (female ? 11 : 12) : (female ? 14 : 16);
                r(pm, row, x0, 18, w, 6, OUT);
                r(pm, row, x0 + 1, 19, w - 2, 4, MID);
                r(pm, row, x0 + 1, 19, w - 2, 1, HI);
                r(pm, row, x0 + 1, 22, w - 2, 1, SH);
            } else {
                drawSoulTorso(pm, row, female, MID, HI, SH, DK);
                if (style == 1 && row != 2) {
                    // Work jacket collar lapels
                    int lx = (row == 1) ? 15 : 12;
                    r(pm, row, lx, 19, 3, 2, HI);
                    if (row == 0) r(pm, row, 17, 19, 3, 2, HI);
                } else if (style == 3) {
                    // Streetwear hoodie neck cowl + front kangaroo pocket / back folded hood
                    if (row == 2) {
                        r(pm, row, 10, 18, 12, 5, OUT);
                        r(pm, row, 11, 19, 10, 3, HI);
                        r(pm, row, 12, 21, 8, 1, SH);
                    } else {
                        int px = (row == 1) ? 14 : 12;
                        int pw = (row == 1) ? 6 : 8;
                        r(pm, row, px, 22, pw, 3, SH);
                        r(pm, row, px + 1, 22, pw - 2, 1, DK);
                    }
                }
            }
        }
        return pm;
    }

    public static Pixmap buildSuitDetail(boolean female, int style) {
        Pixmap pm = newSheet();
        Color hiVis   = Color.valueOf("FBC531");
        Color hiVisSh = Color.valueOf("C98E0C");
        Color gold    = Color.valueOf("FFE066");
        Color silver  = Color.valueOf("E2EDF7");
        Color silSh   = Color.valueOf("8FA2B5");
        Color dkCloth = Color.valueOf("2A313D");
        Color dkSh    = Color.valueOf("1B2029");
        Color denim   = Color.valueOf("2E435C");
        Color denimSh = Color.valueOf("1E2D40");

        for (int row = 0; row < 3; row++) {
            boolean front = (row == 0);
            boolean side  = (row == 1);
            switch (style) {
                case 0 -> { // Overalls: hi-vis suspender straps, utility belt & gold buckle
                    if (side) {
                        r(pm, row, 14, 19, 2, 5, hiVis);
                        p(pm, row, 14, 23, hiVisSh);
                        r(pm, row, 11, 24, 9, 1, dkCloth);
                        r(pm, row, 17, 23, 3, 2, OUT);
                        r(pm, row, 18, 24, 2, 1, gold);
                    } else {
                        int sL = female ? 11 : 10;
                        int sR = 32 - sL - 2;
                        r(pm, row, sL, 19, 2, 5, hiVis); p(pm, row, sL, 23, hiVisSh);
                        r(pm, row, sR, 19, 2, 5, hiVis); p(pm, row, sR + 1, 23, hiVisSh);
                        r(pm, row, 10, 24, 12, 1, dkCloth);
                        if (front) {
                            r(pm, row, 14, 23, 4, 2, OUT);
                            r(pm, row, 15, 24, 2, 1, gold);
                        }
                    }
                }
                case 1 -> { // Work Jacket: dark inner tee, silver zip, chest pocket & ribbed hem
                    r(pm, row, 10, 25, 12, 1, dkCloth);
                    if (front) {
                        r(pm, row, 14, 19, 4, 2, dkCloth);
                        r(pm, row, 15, 20, 2, 5, silver);
                        r(pm, row, 16, 20, 1, 5, silSh);
                        r(pm, row, 18, 21, 3, 2, dkCloth);
                        r(pm, row, 18, 21, 3, 1, silSh);
                    } else if (side) {
                        r(pm, row, 18, 19, 2, 6, silver);
                        r(pm, row, 19, 19, 1, 6, silSh);
                    }
                }
                case 2 -> { // Safety Vest: dark shirt sleeves + dark pants + bright silver H-harness
                    if (side) {
                        r(pm, row, 11, 24, 9, 2, dkCloth);
                        r(pm, row, 12, 23, 8, 1, silver);
                        r(pm, row, 15, 19, 2, 4, silver);
                        r(pm, row, 19, 19, 1, 5, dkCloth);
                    } else {
                        // Sleeves peeking neatly past the vest shoulders
                        int slL = female ? 9 : 8;
                        int slR = 32 - slL - 2;
                        r(pm, row, slL, 19, 2, 4, OUT); r(pm, row, slL + 1, 20, 1, 2, dkCloth);
                        r(pm, row, slR, 19, 2, 4, OUT); r(pm, row, slR, 20, 1, 2, dkCloth);
                        // Dark work pants under vest hem
                        r(pm, row, 10, 24, 12, 2, dkCloth);
                        r(pm, row, 10, 25, 12, 1, dkSh);
                        // Reflective waist band
                        r(pm, row, 10, 23, 12, 1, silver);
                        // Shoulder harness strips
                        r(pm, row, 11, 19, 2, 4, silver);
                        r(pm, row, 19, 19, 2, 4, silver);
                        if (front) {
                            r(pm, row, 14, 19, 4, 2, dkCloth);
                            r(pm, row, 15, 19, 2, 5, dkSh);
                        } else {
                            // Back reflective H crossbar
                            r(pm, row, 11, 21, 10, 1, silver);
                        }
                    }
                }
                case 3 -> { // Streetwear Hoodie: crisp white drawstrings with metal tips
                    if (front) {
                        r(pm, row, 13, 19, 1, 4, Color.WHITE); p(pm, row, 13, 22, silSh);
                        r(pm, row, 18, 19, 1, 4, Color.WHITE); p(pm, row, 18, 22, silSh);
                    } else if (side) {
                        r(pm, row, 18, 19, 1, 4, Color.WHITE); p(pm, row, 18, 22, silSh);
                    }
                }
                case 4 -> { // Lab / Engineer Coat: dark inner shirt, red tie/lanyard & buttons
                    Color tie = Color.valueOf("E84118");
                    if (front) {
                        r(pm, row, 14, 19, 4, 4, dkCloth);
                        r(pm, row, 15, 19, 2, 3, tie);
                        p(pm, row, 15, 24, dkCloth); p(pm, row, 15, 25, dkCloth);
                    } else if (side) {
                        r(pm, row, 17, 19, 3, 4, dkCloth);
                        r(pm, row, 18, 19, 1, 3, tie);
                        p(pm, row, 18, 24, dkCloth);
                    } else {
                        r(pm, row, 12, 23, 8, 1, dkCloth);
                        r(pm, row, 15, 24, 2, 2, dkSh);
                    }
                }
                case 5 -> { // T-Shirt: grayscale pants + belt so Pants Color tints cleanly
                    int bx = side ? 10 : 9;
                    int bw = side ? (female ? 11 : 12) : 14;
                    r(pm, row, bx, 23, bw, 4, OUT);
                    r(pm, row, bx + 1, 24, bw - 2, 2, MID);
                    r(pm, row, bx + 1, 25, bw - 2, 1, SH);
                    r(pm, row, bx + 1, 23, bw - 2, 1, DK);
                    if (front) r(pm, row, 15, 23, 2, 1, HI);
                    else if (side) r(pm, row, 18, 23, 2, 1, HI);
                }
            }
        }
        return pm;
    }

    // ==================== 6. EYEWEAR (0..3) ====================

    public static Pixmap buildEyewear(int visor) {
        Pixmap pm = newSheet();
        Color frame = Color.valueOf("1F2530");
        Color lens  = new Color(0.06f, 0.08f, 0.12f, 0.96f);
        Color glint = new Color(0.84f, 0.96f, 1.0f, 0.92f);
        Color cyan  = Color.valueOf("26DCFF");
        Color rim   = Color.valueOf("B8C6D6");

        switch (visor) {
            case 0 -> { // Aviator Shades
                // Front
                r(pm, 0, 8, 11, 16, 1, frame);
                r(pm, 0, 9, 11, 6, 4, frame);  r(pm, 0, 17, 11, 6, 4, frame);
                r(pm, 0, 10, 12, 4, 2, lens);  r(pm, 0, 18, 12, 4, 2, lens);
                r(pm, 0, 11, 14, 2, 1, lens);  r(pm, 0, 19, 14, 2, 1, lens);
                p(pm, 0, 10, 12, glint); p(pm, 0, 11, 12, glint); p(pm, 0, 10, 13, glint);
                p(pm, 0, 18, 12, glint); p(pm, 0, 19, 12, glint); p(pm, 0, 18, 13, glint);
                // Side-Right
                r(pm, 1, 8, 11, 15, 1, frame);
                r(pm, 1, 12, 11, 5, 4, frame); r(pm, 1, 18, 11, 5, 4, frame);
                r(pm, 1, 13, 12, 3, 2, lens);  r(pm, 1, 19, 12, 3, 2, lens);
                p(pm, 1, 13, 12, glint); p(pm, 1, 19, 12, glint);
            }
            case 1 -> { // Industrial Safety Goggles (with wraparound strap)
                // Front
                r(pm, 0, 8, 12, 16, 2, frame);
                r(pm, 0, 9, 10, 6, 5, OUT);   r(pm, 0, 17, 10, 6, 5, OUT);
                r(pm, 0, 10, 11, 4, 3, rim);  r(pm, 0, 18, 11, 4, 3, rim);
                r(pm, 0, 10, 11, 4, 3, cyan); r(pm, 0, 18, 11, 4, 3, cyan);
                p(pm, 0, 11, 11, Color.WHITE); p(pm, 0, 19, 11, Color.WHITE);
                // Side-Right
                r(pm, 1, 8, 12, 15, 2, frame);
                r(pm, 1, 12, 10, 5, 5, OUT);  r(pm, 1, 18, 10, 5, 5, OUT);
                r(pm, 1, 13, 11, 3, 3, cyan); r(pm, 1, 19, 11, 3, 3, cyan);
                p(pm, 1, 13, 11, Color.WHITE); p(pm, 1, 19, 11, Color.WHITE);
                // Back strap
                r(pm, 2, 8, 12, 16, 2, frame);
            }
            case 2 -> { // Glowing Cyber Visor
                Color holo = new Color(0.10f, 0.90f, 1.0f, 0.94f);
                // Front
                r(pm, 0, 8, 11, 16, 4, OUT);
                r(pm, 0, 9, 12, 14, 2, holo);
                r(pm, 0, 10, 12, 12, 1, Color.WHITE);
                // Side-Right
                r(pm, 1, 8, 12, 15, 2, frame);
                r(pm, 1, 12, 11, 11, 4, OUT);
                r(pm, 1, 13, 12, 9, 2, holo);
                r(pm, 1, 14, 12, 7, 1, Color.WHITE);
                // Back band
                r(pm, 2, 8, 12, 16, 2, frame);
            }
            case 3 -> { // Crisp Round Glasses (transparent lenses so eyes shine!)
                Color tint = new Color(0.84f, 0.95f, 1.0f, 0.25f);
                // Front
                r(pm, 0, 8, 12, 2, 1, frame); r(pm, 0, 15, 12, 2, 1, frame); r(pm, 0, 22, 12, 2, 1, frame);
                r(pm, 0, 10, 10, 5, 1, frame); r(pm, 0, 10, 15, 5, 1, frame);
                r(pm, 0, 10, 11, 1, 4, frame); r(pm, 0, 14, 11, 1, 4, frame);
                r(pm, 0, 17, 10, 5, 1, frame); r(pm, 0, 17, 15, 5, 1, frame);
                r(pm, 0, 17, 11, 1, 4, frame); r(pm, 0, 21, 11, 1, 4, frame);
                r(pm, 0, 11, 11, 3, 4, tint);  r(pm, 0, 18, 11, 3, 4, tint);
                // Side-Right
                r(pm, 1, 8, 12, 4, 1, frame);
                r(pm, 1, 12, 10, 5, 1, frame); r(pm, 1, 12, 15, 5, 1, frame);
                r(pm, 1, 12, 11, 1, 4, frame); r(pm, 1, 16, 11, 1, 4, frame);
                r(pm, 1, 18, 10, 4, 1, frame); r(pm, 1, 18, 15, 4, 1, frame);
                r(pm, 1, 18, 11, 1, 4, frame); r(pm, 1, 21, 11, 1, 4, frame);
                r(pm, 1, 13, 11, 3, 4, tint);  r(pm, 1, 19, 11, 2, 4, tint);
            }
        }
        return pm;
    }

    // ==================== 7. SOUL KNIGHT HATS (0..4, TINTABLE) ====================

    public static Pixmap buildHat(int style) {
        Pixmap pm = newSheet();
        for (int row = 0; row < 3; row++) {
            switch (style) {
                case 0 -> { // Soul Knight Miner-Style Hardhat (sculpted dome, ridge, & wide brim)
                    r(pm, row, 9, 2, 14, 7, OUT);
                    r(pm, row, 7, 4, 18, 5, OUT);
                    r(pm, row, 10, 3, 12, 5, MID);
                    r(pm, row, 8, 5, 16, 3, MID);
                    r(pm, row, 8, 7, 16, 1, SH);
                    // Top raised safety crest + front badge/lamp housing
                    r(pm, row, 13, 1, 6, 7, OUT);
                    r(pm, row, 14, 2, 4, 6, HI);
                    if (row == 0) {
                        r(pm, row, 14, 5, 4, 3, OUT);
                        r(pm, row, 15, 6, 2, 2, HI);
                    } else if (row == 1) {
                        r(pm, row, 21, 5, 3, 3, OUT);
                        r(pm, row, 22, 6, 2, 2, HI);
                    }
                    // Wide contoured safety brim
                    int bx = (row == 1) ? 5 : 4;
                    int bw = (row == 1) ? 23 : 24;
                    r(pm, row, bx, 8, bw, 3, OUT);
                    r(pm, row, bx + 1, 9, bw - 2, 1, HI);
                    r(pm, row, bx + 2, 10, bw - 4, 1, SH);
                }
                case 1 -> { // Stitched 6-Panel Baseball Cap
                    r(pm, row, 15, 2, 2, 1, OUT); // Top crown button
                    r(pm, row, 9, 3, 14, 6, OUT);
                    r(pm, row, 7, 5, 18, 4, OUT);
                    r(pm, row, 10, 4, 12, 4, MID);
                    r(pm, row, 8, 6, 16, 2, MID);
                    r(pm, row, 11, 4, 10, 1, HI);
                    r(pm, row, 8, 7, 16, 1, SH);
                    if (row == 0) {
                        r(pm, row, 6, 8, 20, 3, OUT);
                        r(pm, row, 7, 9, 18, 1, SH);
                        r(pm, row, 10, 9, 12, 1, HI);
                    } else if (row == 1) {
                        r(pm, row, 7, 8, 22, 3, OUT);
                        r(pm, row, 8, 9, 20, 1, SH);
                        r(pm, row, 20, 9, 8, 1, HI);
                    } else {
                        r(pm, row, 13, 6, 6, 3, OUT);
                        r(pm, row, 14, 7, 4, 1, DK);
                    }
                }
                case 2 -> { // Chunky Ribbed Knit Beanie + Pom-Pom
                    chamferBox(pm, row, 13, 1, 6, 3, OUT);
                    r(pm, row, 14, 2, 4, 1, HI);
                    r(pm, row, 9, 3, 14, 6, OUT);
                    r(pm, row, 7, 5, 18, 4, OUT);
                    r(pm, row, 10, 4, 12, 4, MID);
                    r(pm, row, 8, 6, 16, 2, MID);
                    for (int kx = 10; kx <= 21; kx += 3) r(pm, row, kx, 4, 1, 4, SH);
                    // Thick folded knit cuff
                    r(pm, row, 6, 7, 20, 4, OUT);
                    r(pm, row, 7, 8, 18, 2, HI);
                    for (int kx = 8; kx <= 23; kx += 3) r(pm, row, kx, 8, 1, 2, SH);
                    r(pm, row, 7, 9, 18, 1, MID);
                }
                case 3 -> { // Bucket Hat with Hatband
                    r(pm, row, 8, 2, 16, 7, OUT);
                    r(pm, row, 9, 3, 14, 5, MID);
                    r(pm, row, 9, 3, 14, 1, HI);
                    r(pm, row, 9, 6, 14, 2, DK); // Hatband
                    r(pm, row, 4, 8, 24, 3, OUT);
                    r(pm, row, 5, 9, 22, 1, MID);
                    r(pm, row, 6, 9, 20, 1, HI);
                }
                case 4 -> { // Forehead Bandana + Fluttering Tails (keeps top hair visible!)
                    r(pm, row, 7, 7, 18, 3, OUT);
                    r(pm, row, 8, 8, 16, 1, HI);
                    r(pm, row, 8, 9, 16, 1, SH);
                    if (row == 0) {
                        r(pm, row, 24, 8, 4, 4, OUT);
                        r(pm, row, 25, 9, 2, 2, MID);
                    } else if (row == 1) {
                        r(pm, row, 2, 7, 6, 5, OUT);
                        r(pm, row, 3, 8, 4, 3, MID);
                        r(pm, row, 3, 10, 3, 1, SH);
                    } else {
                        r(pm, row, 13, 8, 6, 5, OUT);
                        r(pm, row, 14, 9, 4, 3, MID);
                        r(pm, row, 14, 11, 4, 1, SH);
                    }
                }
            }
        }
        return pm;
    }

    public static Pixmap buildHatWide(int style) {
        Pixmap pm = newSheet();
        for (int row = 0; row < 3; row++) {
            if (style == 1) {
                r(pm, row, 15, 1, 2, 1, OUT);
                r(pm, row, 7, 2, 18, 7, OUT);
                r(pm, row, 5, 4, 22, 5, OUT);
                r(pm, row, 8, 3, 16, 5, MID);
                r(pm, row, 6, 5, 20, 3, MID);
                r(pm, row, 10, 3, 12, 1, HI);
                r(pm, row, 6, 7, 20, 1, SH);
                r(pm, row, 11, 4, 1, 3, SH);
                r(pm, row, 20, 4, 1, 3, SH);
                if (row == 0) {
                    r(pm, row, 4, 8, 24, 3, OUT);
                    r(pm, row, 5, 9, 22, 1, SH);
                    r(pm, row, 9, 9, 14, 1, HI);
                } else if (row == 1) {
                    r(pm, row, 5, 8, 25, 3, OUT);
                    r(pm, row, 6, 9, 23, 1, SH);
                    r(pm, row, 20, 9, 9, 1, HI);
                } else {
                    r(pm, row, 4, 7, 24, 4, OUT);
                    r(pm, row, 5, 8, 22, 2, MID);
                    r(pm, row, 5, 9, 22, 1, SH);
                    r(pm, row, 12, 7, 8, 4, OUT);
                    r(pm, row, 13, 8, 6, 2, DK);
                    r(pm, row, 14, 8, 4, 1, SH);
                }
            } else if (style == 2) {
                chamferBox(pm, row, 13, 0, 6, 3, OUT);
                r(pm, row, 14, 1, 4, 1, HI);
                r(pm, row, 7, 2, 18, 6, OUT);
                r(pm, row, 5, 4, 22, 5, OUT);
                r(pm, row, 8, 3, 16, 4, MID);
                r(pm, row, 6, 5, 20, 3, MID);
                r(pm, row, 9, 3, 14, 1, HI);
                for (int kx = 8; kx <= 23; kx += 3) r(pm, row, kx, 4, 1, 3, SH);
                r(pm, row, 4, 7, 24, 4, OUT);
                r(pm, row, 5, 8, 22, 2, HI);
                for (int kx = 7; kx <= 25; kx += 3) r(pm, row, kx, 8, 1, 2, SH);
                r(pm, row, 5, 9, 22, 1, MID);
            }
        }
        return pm;
    }

    // ==================== 8. CLEANERBOT (32x96 3-ROW: FRONT / SIDE-RIGHT / BACK) ====================

    public static Pixmap buildBotChassis() {
        // Grayscale tintable shell (auto-tinted Blue Lv.1-2 / Teal Lv.3-6 / Gold Lv.7+)
        Pixmap pm = newSheet();
        for (int row = 0; row < 3; row++) {
            boolean side = (row == 1);
            // Head housing
            int hx = side ? 10 : 9;
            int hw = side ? 12 : 14;
            chamferBox(pm, row, hx, 7, hw, 10, OUT);
            r(pm, row, hx + 1, 8, hw - 2, 8, MID);
            r(pm, row, hx + 2, 8, hw - 4, 2, HI);
            r(pm, row, hx + 1, 14, hw - 2, 2, SH);

            // Torso chassis
            int bx = side ? 9 : 8;
            int bw = side ? 14 : 16;
            chamferBox(pm, row, bx, 16, bw, 11, OUT);
            r(pm, row, bx + 1, 17, bw - 2, 9, MID);
            r(pm, row, bx + 2, 17, bw - 4, 2, HI);
            r(pm, row, bx + 1, 24, bw - 2, 2, SH);
            if (side) {
                r(pm, row, bx + 1, 18, 2, 7, SH);
                r(pm, row, bx + bw - 3, 18, 2, 6, HI);
            }
        }
        return pm;
    }

    public static Pixmap buildBotDetail() {
        // Untinted torso/head details only (treads & mechanical arms live in separate limb sheets)
        Pixmap pm = newSheet();
        Color steelHi  = Color.valueOf("B2C2D4");
        Color steelMid = Color.valueOf("687687");
        Color steelDk  = Color.valueOf("323A45");
        Color visorBg  = Color.valueOf("0D1620");
        Color caution  = Color.valueOf("FBC531");
        Color cautSh   = Color.valueOf("C98A0C");

        for (int row = 0; row < 3; row++) {
            boolean side = (row == 1);
            // Antenna mast + base collar (bulb lives in buildBotEyes / buildBotBeacon)
            r(pm, row, 15, 3, 2, 5, OUT);
            r(pm, row, 15, 4, 1, 3, steelHi);
            r(pm, row, 13, 6, 6, 2, OUT);
            r(pm, row, 14, 6, 4, 1, steelMid);

            if (row == 0) {
                r(pm, row, 10, 9, 12, 6, OUT);
                r(pm, row, 11, 10, 10, 4, visorBg);
                r(pm, row, 12, 19, 8, 5, OUT);
                r(pm, row, 13, 20, 6, 3, caution);
                r(pm, row, 13, 22, 6, 1, cautSh);
            } else if (side) {
                r(pm, row, 14, 9, 8, 6, OUT);
                r(pm, row, 15, 10, 6, 4, visorBg);
                r(pm, row, 11, 19, 5, 4, OUT);
                r(pm, row, 12, 20, 3, 2, steelDk);
                r(pm, row, 17, 19, 4, 4, OUT);
                r(pm, row, 18, 20, 2, 2, caution);
            } else {
                r(pm, row, 11, 10, 10, 4, OUT);
                r(pm, row, 12, 11, 8, 2, steelDk);
                r(pm, row, 11, 18, 10, 6, OUT);
                r(pm, row, 12, 19, 8, 4, steelMid);
                r(pm, row, 13, 20, 6, 1, steelDk);
                r(pm, row, 13, 22, 6, 1, steelDk);
            }
        }
        return pm;
    }

    public static Pixmap buildBotTread(boolean isRight) {
        Pixmap pm = newSheet();
        Color steelHi  = Color.valueOf("9DB0C4");
        Color steelMid = Color.valueOf("5B6778");
        Color steelDk  = Color.valueOf("323A45");
        Color tread    = Color.valueOf("222730");
        Color treadDk  = Color.valueOf("171B22");

        // Row 0 (Front) & Row 2 (Back)
        int bx = isRight ? 19 : 7;
        for (int row : new int[]{ 0, 2 }) {
            chamferBox(pm, row, bx, 25, 6, 5, OUT);
            r(pm, row, bx + 1, 26, 4, 3, row == 0 ? tread : treadDk);
            r(pm, row, bx + 1, 26, 4, 1, row == 0 ? steelMid : steelDk);
            if (row == 0) {
                p(pm, row, bx + 2, 27, steelHi);
                p(pm, row, bx + 4, 27, steelHi);
            }
        }

        // Row 1 (Side-Right): near tread (brighter, front) & far tread (darker, behind)
        int sx = isRight ? 10 : 14;
        chamferBox(pm, 1, sx, 25, 9, 5, OUT);
        r(pm, 1, sx + 1, 26, 7, 3, isRight ? tread : treadDk);
        r(pm, 1, sx + 1, 26, 7, 1, isRight ? steelDk : treadDk);
        r(pm, 1, sx + 2, 27, 2, 2, isRight ? steelHi : steelMid);
        r(pm, 1, sx + 5, 27, 2, 2, isRight ? steelHi : steelMid);
        return pm;
    }

    public static Pixmap buildBotArm(boolean isRight) {
        Pixmap pm = newSheet();
        Color steelHi  = Color.valueOf("C4D4E4");
        Color steelMid = Color.valueOf("768596");
        Color steelDk  = Color.valueOf("434E5C");
        Color joint    = Color.valueOf("FBC531");

        // Row 0 (Front): articulated shoulder + mechanical pincer claw
        int fx = isRight ? 23 : 4;
        r(pm, 0, isRight ? 22 : 7, 18, 3, 3, OUT);
        p(pm, 0, isRight ? 23 : 8, 19, joint);
        chamferBox(pm, 0, fx, 19, 5, 5, OUT);
        r(pm, 0, fx + 1, 20, 3, 3, steelMid);
        p(pm, 0, isRight ? fx + 2 : fx + 1, 20, steelHi);
        p(pm, 0, fx + 2, 23, OUT); // Pincer notch

        // Row 1 (Side-Right): far arm reaches ahead (behind body); near arm hinges at chassis side
        if (isRight) {
            r(pm, 1, 12, 19, 4, 4, OUT);
            r(pm, 1, 13, 20, 2, 2, joint);
            r(pm, 1, 15, 20, 6, 4, OUT);
            r(pm, 1, 16, 21, 4, 2, steelMid);
            r(pm, 1, 16, 21, 3, 1, steelHi);
            p(pm, 1, 20, 21, steelHi);
            p(pm, 1, 20, 23, steelDk);
        } else {
            r(pm, 1, 20, 19, 7, 4, OUT);
            r(pm, 1, 21, 20, 5, 2, steelDk);
            p(pm, 1, 24, 20, steelMid);
            p(pm, 1, 26, 21, OUT);
        }

        // Row 2 (Back): shaded side pincers
        int bx = isRight ? 23 : 4;
        chamferBox(pm, 2, bx, 18, 5, 5, OUT);
        r(pm, 2, bx + 1, 19, 3, 3, steelDk);
        p(pm, 2, bx + 1, 19, steelMid);
        return pm;
    }

    public static Pixmap buildBotEyes() {
        // Grayscale LED eyes (tinted cyan/green live)
        Pixmap pm = newSheet();
        // Front glowing eyes
        r(pm, 0, 12, 11, 3, 2, MID); p(pm, 0, 12, 11, HI);
        r(pm, 0, 17, 11, 3, 2, MID); p(pm, 0, 17, 11, HI);
        // Side-Right glowing eyes
        r(pm, 1, 16, 11, 2, 2, MID); p(pm, 1, 16, 11, HI);
        r(pm, 1, 19, 11, 2, 2, MID); p(pm, 1, 19, 11, HI);
        return pm;
    }

    public static Pixmap buildBotBeacon() {
        // Grayscale top antenna bulb (tinted pulsing red/yellow live)
        Pixmap pm = newSheet();
        for (int row = 0; row < 3; row++) {
            chamferBox(pm, row, 14, 1, 4, 3, OUT);
            r(pm, row, 15, 2, 2, 1, HI);
        }
        return pm;
    }

    // ==================== 9. FORKLIFT DRIVER (PLAYER-AVATAR 3-ROW FORMAT) ====================

    public static Pixmap buildDriverBody() {
        // Matches player avatar 32x96 layout: chibi head + blue operator overalls + hi-vis straps + steering hand
        Pixmap pm = newSheet();
        Color skinHi  = Color.valueOf("FAD4B4");
        Color skinMid = Color.valueOf("EAB78B");
        Color skinSh  = Color.valueOf("C48A5E");
        Color shirtHi = Color.valueOf("4FA3E0");
        Color shirtMd = Color.valueOf("2C7CC4");
        Color shirtSh = Color.valueOf("1B4E85");
        Color strap   = Color.valueOf("FBC531");
        Color strapSh = Color.valueOf("C98A0C");
        Color belt    = Color.valueOf("2A313D");

        for (int row = 0; row < 3; row++) {
            // 1. Torso & hi-vis overalls (same coordinates as male player avatar)
            drawSoulTorso(pm, row, false, shirtMd, shirtHi, shirtSh, belt);
            if (row == 1) {
                r(pm, row, 14, 19, 2, 5, strap);
                p(pm, row, 14, 23, strapSh);
                // Steering hand reaching forward
                chamferBox(pm, row, 20, 20, 4, 4, OUT);
                r(pm, row, 21, 21, 2, 2, skinMid);
                p(pm, row, 21, 21, skinHi);
            } else {
                r(pm, row, 10, 19, 2, 5, strap); p(pm, row, 10, 23, strapSh);
                r(pm, row, 20, 19, 2, 5, strap); p(pm, row, 21, 23, strapSh);
                chamferBox(pm, row, 5, 20, 4, 4, OUT);  r(pm, row, 6, 21, 2, 2, skinMid);
                chamferBox(pm, row, 23, 20, 4, 4, OUT); r(pm, row, 24, 21, 2, 2, skinMid);
            }

            // 2. Neck, ears, & Soul Knight chibi head
            r(pm, row, 13, 17, 6, 3, OUT);
            r(pm, row, 14, 18, 4, 2, skinSh);
            if (row != 1) {
                r(pm, row, 6, 12, 3, 4, OUT);  r(pm, row, 7, 13, 2, 2, skinMid);
                r(pm, row, 23, 12, 3, 4, OUT); r(pm, row, 23, 13, 2, 2, skinMid);
            } else {
                r(pm, row, 6, 12, 4, 4, OUT);  r(pm, row, 7, 13, 2, 2, skinMid);
            }
            r(pm, row, 10, 6, 12, 13, OUT);
            r(pm, row, 9, 7, 14, 11, OUT);
            r(pm, row, 8, 8, 16, 9, OUT);
            r(pm, row, 10, 7, 12, 11, skinMid);
            r(pm, row, 9, 8, 14, 9, skinMid);
            r(pm, row, 11, 7, 10, 2, skinHi);
            r(pm, row, 10, 17, 12, 1, skinSh);
            if (row == 1) {
                r(pm, row, 19, 8, 3, 8, skinHi);
                r(pm, row, 9, 8, 2, 9, skinSh);
                // Short dark hair peeking under the back of the hardhat
                r(pm, row, 8, 9, 4, 3, Color.valueOf("3A2A20"));
            } else if (row == 2) {
                r(pm, row, 9, 9, 14, 6, Color.valueOf("3A2A20"));
                r(pm, row, 10, 14, 12, 2, Color.valueOf("241812"));
            }
        }
        return pm;
    }

    public static Pixmap buildDriverEyesOpen() {
        Pixmap pm = newSheet();
        Color iris = Color.valueOf("2B1E16");
        // Row 0 (Front)
        r(pm, 0, 11, 11, 3, 1, OUT); r(pm, 0, 18, 11, 3, 1, OUT);
        r(pm, 0, 11, 12, 3, 3, Color.WHITE); r(pm, 0, 18, 12, 3, 3, Color.WHITE);
        r(pm, 0, 12, 12, 2, 3, iris); r(pm, 0, 18, 12, 2, 3, iris);
        p(pm, 0, 12, 12, Color.WHITE); p(pm, 0, 19, 12, Color.WHITE);
        // Row 1 (Side-Right)
        r(pm, 1, 13, 11, 3, 1, OUT); r(pm, 1, 19, 11, 2, 1, OUT);
        r(pm, 1, 13, 12, 3, 3, Color.WHITE); r(pm, 1, 19, 12, 2, 3, Color.WHITE);
        r(pm, 1, 14, 12, 2, 3, iris); r(pm, 1, 19, 12, 2, 3, iris);
        p(pm, 1, 14, 12, Color.WHITE); p(pm, 1, 19, 12, Color.WHITE);
        return pm;
    }

    public static Pixmap buildDriverEyesSleep() {
        Pixmap pm = newSheet();
        // Closed sleepy eyelids
        r(pm, 0, 11, 13, 3, 1, OUT); r(pm, 0, 18, 13, 3, 1, OUT);
        r(pm, 1, 13, 13, 3, 1, OUT); r(pm, 1, 19, 13, 2, 1, OUT);
        return pm;
    }

    public static Pixmap buildDriverHat() {
        // Classic safety-yellow hardhat matching player hat proportions
        Pixmap pm = newSheet();
        Color hi  = Color.valueOf("FFF08A");
        Color mid = Color.valueOf("FBC531");
        Color sh  = Color.valueOf("C98A0C");
        for (int row = 0; row < 3; row++) {
            r(pm, row, 9, 2, 14, 7, OUT);
            r(pm, row, 7, 4, 18, 5, OUT);
            r(pm, row, 10, 3, 12, 5, mid);
            r(pm, row, 8, 5, 16, 3, mid);
            r(pm, row, 8, 7, 16, 1, sh);
            r(pm, row, 13, 1, 6, 7, OUT);
            r(pm, row, 14, 2, 4, 6, hi);
            if (row == 0) {
                r(pm, row, 14, 5, 4, 3, OUT);
                r(pm, row, 15, 6, 2, 2, hi);
            } else if (row == 1) {
                r(pm, row, 21, 5, 3, 3, OUT);
                r(pm, row, 22, 6, 2, 2, hi);
            }
            int bx = (row == 1) ? 5 : 4;
            int bw = (row == 1) ? 23 : 24;
            r(pm, row, bx, 8, bw, 3, OUT);
            r(pm, row, bx + 1, 9, bw - 2, 1, hi);
            r(pm, row, bx + 2, 10, bw - 4, 1, sh);
        }
        return pm;
    }
}