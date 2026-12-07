package ui.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import model.item.BinType;
import model.station.StationType;

import java.util.Map;

public class PixelArtGenerator {

    private static final Map<Character, Color> PALETTE = Map.ofEntries(
            Map.entry('.', new Color(0, 0, 0, 0)),
            Map.entry('K', Color.valueOf("181C20")),
            Map.entry('W', Color.valueOf("F5F6FA")),
            Map.entry('G', Color.valueOf("7F8FA6")),
            Map.entry('D', Color.valueOf("353B48")),
            Map.entry('Y', Color.valueOf("FBC531")),
            Map.entry('O', Color.valueOf("E1B12C")),
            Map.entry('R', Color.valueOf("E84118")),
            Map.entry('B', Color.valueOf("00A8FF")),
            Map.entry('C', Color.valueOf("00FFCC")),
            Map.entry('E', Color.valueOf("4CD137")),
            Map.entry('P', Color.valueOf("9C88FF")),
            Map.entry('M', Color.valueOf("8C7AE6")),
            Map.entry('N', Color.valueOf("71583E")),
            Map.entry('T', Color.valueOf("C29B61"))
    );

    public static Texture loadOrCreate(String relativePath, PixmapBuilder builder) {
        FileHandle file = Gdx.files.local("src/assets/" + relativePath);
        if (!file.exists()) {
            file = Gdx.files.local("assets/" + relativePath);
        }
        boolean needsCreate = !file.exists();
        if (!needsCreate && (relativePath.startsWith("items/") || relativePath.contains("forklift"))) {
            Texture check = new Texture(file);
            if ((check.getWidth() == 96 && check.getHeight() == 40) || check.getWidth() == 92) {
                needsCreate = true;
            }
            check.dispose();
        }
        if (needsCreate) {
            file = Gdx.files.local("src/assets/" + relativePath);
            file.parent().mkdirs();
            Pixmap pm = builder.build();
            PixmapIO.writePNG(file, pm);
            pm.dispose();
        }
        Texture tex = new Texture(file);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return tex;
    }

    @FunctionalInterface
    public interface PixmapBuilder {
        Pixmap build();
    }

    public static Pixmap buildItemCard(Color cardBg, Color badgeTint, String[] grid16) {
        Pixmap pm = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        drawGrid(pm, grid16, 0, 0, 3);
        return pm;
    }

    public static Pixmap buildStationSprite(StationType type) {
        Pixmap pm = new Pixmap(84, 72, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20"));
        pm.fillRectangle(0, 0, 84, 72);

        switch (type) {
            case WASHER -> {
                pm.setColor(Color.valueOf("DCE1E7"));
                pm.fillRectangle(2, 2, 80, 68);
                pm.setColor(Color.valueOf("0097E6"));
                pm.fillRectangle(2, 2, 80, 16);
                pm.setColor(Color.valueOf("F5F6FA"));
                pm.fillRectangle(6, 5, 22, 10);
                pm.setColor(Color.valueOf("FBC531"));
                pm.fillCircle(62, 10, 4);
                pm.setColor(Color.valueOf("4CD137"));
                pm.fillCircle(73, 10, 4);
                pm.setColor(Color.valueOf("2F3640"));
                pm.fillCircle(42, 43, 22);
                pm.setColor(Color.valueOf("7F8FA6"));
                pm.fillCircle(42, 43, 19);
                pm.setColor(Color.valueOf("00A8FF"));
                pm.fillCircle(42, 43, 15);
                pm.setColor(Color.valueOf("7ED6DF"));
                pm.fillCircle(37, 47, 6);
                pm.fillCircle(48, 45, 5);
                pm.setColor(Color.WHITE);
                pm.fillCircle(36, 36, 3);
                pm.fillCircle(47, 39, 2);
            }
            case DISMANTLER -> {
                pm.setColor(Color.valueOf("353B48"));
                pm.fillRectangle(2, 2, 80, 68);
                pm.setColor(Color.valueOf("E17055"));
                pm.fillRectangle(2, 2, 80, 12);
                pm.setColor(Color.valueOf("1E272E"));
                pm.fillRectangle(8, 18, 68, 44);
                pm.setColor(Color.valueOf("FBC531"));
                pm.fillRectangle(8, 28, 10, 24);
                pm.fillRectangle(66, 28, 10, 24);
                pm.setColor(Color.valueOf("BDC3C7"));
                pm.fillCircle(33, 40, 13);
                pm.fillCircle(51, 40, 13);
                pm.setColor(Color.valueOf("E84118"));
                pm.fillCircle(33, 40, 4);
                pm.fillCircle(51, 40, 4);
            }
            case NEUTRALIZER -> {
                pm.setColor(Color.valueOf("2F3640"));
                pm.fillRectangle(2, 2, 80, 68);
                pm.setColor(Color.valueOf("00B894"));
                pm.fillRectangle(6, 2, 72, 12);
                pm.fillRectangle(6, 58, 72, 12);
                pm.setColor(Color.valueOf("102A24"));
                pm.fillRectangle(16, 14, 52, 44);
                pm.setColor(Color.valueOf("00FFCC"));
                pm.drawRectangle(16, 14, 52, 44);
                pm.fillCircle(34, 38, 6);
                pm.fillCircle(48, 30, 8);
                pm.setColor(Color.valueOf("FBC531"));
                for (int y = 20; y <= 48; y += 9) {
                    pm.fillRectangle(8, y, 8, 5);
                    pm.fillRectangle(68, y, 8, 5);
                }
            }
        }
        return pm;
    }

    public static Pixmap buildBaySprite(BinType type, int fillStage) {
        Pixmap pm = new Pixmap(88, 72, Pixmap.Format.RGBA8888);
        Color bodyCol = switch (type) {
            case BIODEGRADABLE -> Color.valueOf("2ECC71");
            case RECYCLABLE    -> Color.valueOf("0984E3");
            case RESIDUAL      -> Color.valueOf("636E72");
            case HAZARDOUS     -> Color.valueOf("D63031");
        };
        Color rimCol = switch (type) {
            case BIODEGRADABLE -> Color.valueOf("27AE60");
            case RECYCLABLE    -> Color.valueOf("74B9FF");
            case RESIDUAL      -> Color.valueOf("B2BEC3");
            case HAZARDOUS     -> Color.valueOf("FBC531");
        };

        pm.setColor(Color.valueOf("181C20"));
        pm.fillRectangle(4, 8, 80, 62);
        pm.setColor(bodyCol);
        pm.fillRectangle(6, 10, 76, 58);

        pm.setColor(Color.valueOf("1E272E"));
        pm.fillRectangle(8, 10, 72, 22);

        if (fillStage >= 1) {
            pm.setColor(Color.valueOf("C29B61"));
            pm.fillCircle(26, 26, 8);
            pm.setColor(Color.valueOf("00A8FF"));
            pm.fillRectangle(42, 20, 14, 10);
        }
        if (fillStage >= 2) {
            pm.setColor(Color.valueOf("FBC531"));
            pm.fillCircle(36, 20, 9);
            pm.setColor(Color.valueOf("9C88FF"));
            pm.fillCircle(58, 22, 8);
        }
        if (fillStage >= 3) {
            pm.setColor(Color.valueOf("E84118"));
            pm.fillCircle(28, 13, 9);
            pm.setColor(Color.valueOf("4CD137"));
            pm.fillCircle(46, 11, 10);
            pm.setColor(Color.valueOf("F5F6FA"));
            pm.fillCircle(62, 14, 8);
        }

        pm.setColor(fillStage >= 3 ? Color.RED : rimCol);
        pm.fillRectangle(2, 28, 84, 6);
        pm.setColor(new Color(0f, 0f, 0f, 0.22f));
        pm.fillRectangle(18, 36, 6, 28);
        pm.fillRectangle(64, 36, 6, 28);

        pm.setColor(Color.WHITE);
        switch (type) {
            case BIODEGRADABLE -> {
                pm.fillCircle(44, 50, 9);
                pm.setColor(bodyCol);
                pm.drawLine(44, 42, 44, 58);
            }
            case RECYCLABLE -> {
                pm.drawCircle(44, 50, 10);
                pm.drawCircle(44, 50, 9);
                pm.fillCircle(44, 40, 3);
                pm.fillCircle(35, 55, 3);
                pm.fillCircle(53, 55, 3);
            }
            case RESIDUAL -> {
                pm.fillRectangle(36, 44, 16, 14);
                pm.fillCircle(44, 42, 5);
            }
            case HAZARDOUS -> {
                pm.setColor(Color.valueOf("FBC531"));
                pm.fillCircle(44, 50, 11);
                pm.setColor(Color.BLACK);
                pm.fillCircle(40, 48, 3);
                pm.fillCircle(48, 48, 3);
                pm.fillCircle(44, 55, 3);
            }
        }
        return pm;
    }

    public static Pixmap buildIncineratorSprite() {
        Pixmap pm = new Pixmap(76, 68, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20"));
        pm.fillRectangle(0, 0, 76, 68);
        pm.setColor(Color.valueOf("8B1E0F"));
        pm.fillRectangle(2, 2, 72, 64);

        pm.setColor(Color.valueOf("FBC531"));
        for (int x = 4; x < 70; x += 12) {
            pm.fillRectangle(x, 4, 6, 5);
            pm.fillRectangle(x, 59, 6, 5);
        }

        pm.setColor(Color.valueOf("14171A"));
        pm.fillRectangle(10, 14, 56, 40);
        pm.fillCircle(38, 24, 20);
        return pm;
    }

    public static Pixmap buildSpeedBootsIcon() {
        // 48x48 (24x24 logical grid scaled 2x) Pneumatic Speed Boots shop icon
        Pixmap pm = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        Map<Character, Color> bootPal = Map.ofEntries(
                Map.entry('O', new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f)), // Warm charcoal outline
                Map.entry('G', Color.valueOf("1EBE78")), // Emerald boot mid
                Map.entry('H', Color.valueOf("6CF2A8")), // Mint highlight
                Map.entry('S', Color.valueOf("0F5E4D")), // Hue-shifted deep teal shade
                Map.entry('M', Color.valueOf("8FA0B5")), // Steel toe / collar mid
                Map.entry('L', Color.valueOf("DCE4EC")), // Steel specular highlight
                Map.entry('D', Color.valueOf("2C323D")), // Treaded rubber sole
                Map.entry('Y', Color.valueOf("FBC531")), // Golden wing mid
                Map.entry('W', Color.valueOf("FFF5B8")), // Wing tip highlight
                Map.entry('A', Color.valueOf("D97B12")), // Wing warm amber shade
                Map.entry('C', Color.valueOf("28E0FF"))  // Cyan pneumatic piston core
        );
        String[] grid = {
                "........................",
                "........................",
                "........OOOOOOOOO.......",
                ".......OLLLLMMMMMO......",
                "..OOOOOOOHGGGGGGSO......",
                ".OWWWYYOOHGGGGGGSO......",
                ".OYYYYAAOHGGGGGGSO......",
                "..OOYAAAOHGGGCCGSO......",
                ".OWWWYYOOHGGGCCGSO......",
                "..OYYYAAOHGGGGGGSO......",
                "...OOAAAOHGGGGGGSO......",
                ".....OOOOHGGGGGGSOO.....",
                ".......OOHGGGGGGGOOO....",
                ".......OOHGGGGGGGLLMO...",
                ".......OOHGGGGGGLLMMMO..",
                ".......OOGGGGGGGMMMMMO..",
                ".......OOSGGGGGSSSSSMO..",
                ".......OOCSSSSSSSSSSSO..",
                ".......OOCODDDDDDDDDDO..",
                ".......OODDDDDDDDDDDDO..",
                ".......OODDOODDOODDDDO..",
                "........OOOOOOOOOOOOO...",
                "........................",
                "........................"
        };
        for (int r = 0; r < grid.length; r++) {
            String row = grid[r];
            for (int c = 0; c < row.length(); c++) {
                Color col = bootPal.get(row.charAt(c));
                if (col != null) {
                    pm.setColor(col);
                    pm.fillRectangle(c * 2, r * 2, 2, 2);
                }
            }
        }
        return pm;
    }

    public static Pixmap buildCurrencyIcon() {
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        // Gold pixel coin with crisp outline & embossed credit bar
        pm.setColor(Color.valueOf("181C20"));
        pm.fillCircle(8, 8, 7);
        pm.setColor(Color.valueOf("E1B12C"));
        pm.fillCircle(8, 8, 6);
        pm.setColor(Color.valueOf("FBC531"));
        pm.fillCircle(7, 7, 5);
        pm.setColor(Color.valueOf("FFF2A6"));
        pm.fillRectangle(5, 4, 3, 2);
        // Inner "$" / credit emblem
        pm.setColor(Color.valueOf("8E6208"));
        pm.fillRectangle(7, 4, 2, 8);
        pm.fillRectangle(5, 5, 6, 2);
        pm.fillRectangle(5, 9, 6, 2);
        pm.fillRectangle(5, 7, 6, 1);
        return pm;
    }

    public static Pixmap buildBeltHorizontalSprite() {
        // 24x54 seamless horizontal tile (points RIGHT; auto-flips when belt runs LEFT)
        Pixmap pm = new Pixmap(24, 54, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20")); pm.fill();
        // Top & bottom metallic rails
        pm.setColor(Color.valueOf("485460")); pm.fillRectangle(0, 1, 24, 3); pm.fillRectangle(0, 50, 24, 3);
        pm.setColor(Color.valueOf("7F8FA6")); pm.fillRectangle(0, 1, 24, 1);
        // Dark rubber track
        pm.setColor(Color.valueOf("22272E")); pm.fillRectangle(0, 5, 24, 44);
        pm.setColor(Color.valueOf("1B2026")); pm.fillRectangle(0, 5, 24, 3); pm.fillRectangle(0, 46, 24, 3);
        // Repeating roller slat
        pm.setColor(Color.valueOf("3B4450")); pm.fillRectangle(2, 6, 4, 42);
        pm.setColor(Color.valueOf("576574")); pm.fillRectangle(3, 6, 2, 42);
        // Subtle directional chevron pointing RIGHT
        pm.setColor(Color.valueOf("2E3640"));
        pm.fillRectangle(12, 22, 3, 2); pm.fillRectangle(14, 24, 3, 2);
        pm.fillRectangle(16, 26, 3, 2);
        pm.fillRectangle(14, 28, 3, 2); pm.fillRectangle(12, 30, 3, 2);
        return pm;
    }

    public static Pixmap buildBeltVerticalSprite() {
        // 54x24 seamless vertical tile (points DOWN; auto-flips when belt runs UP)
        Pixmap pm = new Pixmap(54, 24, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20")); pm.fill();
        // Left & right metallic rails
        pm.setColor(Color.valueOf("485460")); pm.fillRectangle(1, 0, 3, 24); pm.fillRectangle(50, 0, 3, 24);
        pm.setColor(Color.valueOf("7F8FA6")); pm.fillRectangle(1, 0, 1, 24);
        // Dark rubber track
        pm.setColor(Color.valueOf("22272E")); pm.fillRectangle(5, 0, 44, 24);
        pm.setColor(Color.valueOf("1B2026")); pm.fillRectangle(5, 0, 3, 24); pm.fillRectangle(46, 0, 3, 24);
        // Repeating roller slat
        pm.setColor(Color.valueOf("3B4450")); pm.fillRectangle(6, 2, 42, 4);
        pm.setColor(Color.valueOf("576574")); pm.fillRectangle(6, 3, 42, 2);
        // Subtle directional chevron pointing DOWN
        pm.setColor(Color.valueOf("2E3640"));
        pm.fillRectangle(22, 12, 2, 3); pm.fillRectangle(24, 14, 2, 3);
        pm.fillRectangle(26, 16, 2, 3);
        pm.fillRectangle(28, 14, 2, 3); pm.fillRectangle(30, 12, 2, 3);
        return pm;
    }

    public static Pixmap buildBeltPlatformHorizontalSprite() {
        // 128x22 3-slice (32px rounded left cap | 64px tileable mid | 32px rounded right cap) in 2x2 pixel blocks
        Pixmap pm = new Pixmap(128, 22, Pixmap.Format.RGBA8888);
        Color out      = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        Color steelHi  = Color.valueOf("7D8FA3");
        Color steelMid = Color.valueOf("4B5766");
        Color steelDk  = Color.valueOf("29323D");
        Color brace    = Color.valueOf("36414F");

        // 1. Soft rounded floor cast shadow (steps inward at left & right caps)
        pm.setColor(0f, 0f, 0f, 0.36f);
        pm.fillRectangle(8, 12, 112, 8);
        pm.fillRectangle(12, 20, 104, 2);
        pm.setColor(0f, 0f, 0f, 0.22f);
        pm.fillRectangle(6, 14, 2, 4);
        pm.fillRectangle(120, 14, 2, 4);

        // 2. Recessed underside overhang shadow & horizontal steel cross-beam (inset inside rounded caps)
        pm.setColor(0f, 0f, 0f, 0.50f);
        pm.fillRectangle(10, 8, 108, 4);
        pm.setColor(out);   pm.fillRectangle(10, 12, 108, 4);
        pm.setColor(brace); pm.fillRectangle(12, 13, 104, 2);

        // 3. Rounded beveled steel skirt directly beneath the conveyor panel (top 4px tucks behind panel)
        pm.setColor(out);
        pm.fillRectangle(6, 0, 116, 10);
        pm.fillRectangle(4, 2, 120, 6);
        pm.setColor(steelMid);
        pm.fillRectangle(6, 2, 116, 6);
        pm.setColor(steelHi);
        pm.fillRectangle(8, 2, 112, 2);
        pm.setColor(steelDk);
        pm.fillRectangle(8, 6, 112, 2);
        // Subtle 2x2 steel skirt rivets
        for (int rx : new int[]{ 24, 48, 80, 102 }) {
            pm.setColor(out);     pm.fillRectangle(rx, 4, 2, 2);
            pm.setColor(steelHi); pm.drawPixel(rx, 4);
        }

        // 4. Three sturdy bolted legs (left cap x=10, mid tile x=60, right cap x=108) -> spaced cleanly 64px apart
        for (int lx : new int[]{ 10, 60, 108 }) {
            pm.setColor(out);      pm.fillRectangle(lx, 6, 10, 14);
            pm.setColor(steelMid); pm.fillRectangle(lx + 2, 8, 6, 10);
            pm.setColor(steelHi);  pm.fillRectangle(lx + 2, 8, 2, 10);
            pm.setColor(steelDk);  pm.fillRectangle(lx + 6, 8, 2, 10);
            // Rounded bolted footpad
            pm.setColor(out);      pm.fillRectangle(lx - 2, 16, 14, 4);
            pm.setColor(steelHi);  pm.fillRectangle(lx, 17, 10, 1);
            pm.setColor(steelDk);  pm.fillRectangle(lx, 18, 10, 1);
        }
        return pm;
    }

    public static Pixmap buildBeltPlatformVerticalSprite() {
        // 76x96 3-slice (24px rounded top cap | 48px tileable mid | 24px rounded bottom pedestal) in 2x2 pixel blocks
        Pixmap pm = new Pixmap(76, 96, Pixmap.Format.RGBA8888);
        Color out      = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        Color steelHi  = Color.valueOf("7D8FA3");
        Color steelMid = Color.valueOf("4B5766");
        Color steelDk  = Color.valueOf("29323D");

        // 1. Soft rounded side & bottom floor cast shadow (starts at y=10 so nothing pokes above rounded top corners)
        pm.setColor(0f, 0f, 0f, 0.34f);
        pm.fillRectangle(6, 10, 64, 78);
        pm.fillRectangle(4, 14, 68, 70);
        pm.fillRectangle(10, 88, 56, 6);
        pm.fillRectangle(14, 94, 48, 2);

        // 2. Recessed outer steel chassis tucked behind the conveyor panel (y=12..82, rounded top & bottom)
        pm.setColor(out);
        pm.fillRectangle(10, 12, 56, 70);
        pm.fillRectangle(8, 16, 60, 62);
        pm.setColor(steelDk);
        pm.fillRectangle(10, 14, 56, 66);
        pm.setColor(steelMid);
        pm.fillRectangle(10, 16, 4, 60);
        pm.fillRectangle(62, 16, 4, 60);

        // 3. Rounded bolted side-support brackets in the middle slice (y=40..56 -> clean 48px spacing)
        for (int sx : new int[]{ 2, 64 }) {
            boolean isLeft = (sx == 2);
            pm.setColor(out);
            pm.fillRectangle(sx + (isLeft ? 2 : 0), 40, 8, 16);
            pm.fillRectangle(sx, 42, 10, 12);
            pm.setColor(steelMid);
            pm.fillRectangle(sx + 2, 42, 6, 12);
            pm.setColor(steelHi);
            pm.fillRectangle(sx + 2, 42, 6, 2);
            pm.setColor(steelDk);
            pm.fillRectangle(sx + 2, 52, 6, 2);
            pm.setColor(out);     pm.fillRectangle(sx + 4, 46, 2, 2);
            pm.setColor(steelHi); pm.drawPixel(sx + 4, 46);
        }

        // 4. Rounded bottom-front steel skirt & twin bolted legs (bottom cap y=72..95)
        pm.setColor(out);
        pm.fillRectangle(12, 74, 52, 10);
        pm.fillRectangle(10, 76, 56, 6);
        pm.setColor(steelMid); pm.fillRectangle(12, 76, 52, 6);
        pm.setColor(steelHi);  pm.fillRectangle(14, 76, 48, 2);
        pm.setColor(steelDk);  pm.fillRectangle(14, 80, 48, 2);

        for (int lx : new int[]{ 16, 50 }) {
            pm.setColor(out);      pm.fillRectangle(lx, 80, 10, 12);
            pm.setColor(steelMid); pm.fillRectangle(lx + 2, 82, 6, 8);
            pm.setColor(steelHi);  pm.fillRectangle(lx + 2, 82, 2, 8);
            pm.setColor(steelDk);  pm.fillRectangle(lx + 6, 82, 2, 8);
            pm.setColor(out);      pm.fillRectangle(lx - 2, 88, 14, 4);
            pm.setColor(steelHi);  pm.fillRectangle(lx, 89, 10, 1);
            pm.setColor(steelDk);  pm.fillRectangle(lx, 90, 10, 1);
        }
        return pm;
    }

    public static Pixmap buildVentPipeSprite() {
        // 24x22 seamless vertical incinerator exhaust vent segment
        Pixmap pm = new Pixmap(24, 22, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(2, 0, 20, 22);
        pm.setColor(Color.valueOf("3F4954")); pm.fillRectangle(3, 0, 18, 22);
        pm.setColor(Color.valueOf("596675")); pm.fillRectangle(5, 0, 5, 22);
        pm.setColor(Color.valueOf("2B323A")); pm.fillRectangle(16, 0, 5, 22);
        // Raised steel flange collar
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(0, 8, 24, 7);
        pm.setColor(Color.valueOf("6B7A8C")); pm.fillRectangle(1, 9, 22, 5);
        pm.setColor(Color.valueOf("8FA0B5")); pm.fillRectangle(2, 9, 20, 1);
        pm.setColor(Color.valueOf("353D47")); pm.fillRectangle(1, 13, 22, 1);
        return pm;
    }

    public static Pixmap buildIntakePipeSprite() {
        // 40x20 seamless vertical trash-chute pipe segment
        Pixmap pm = new Pixmap(40, 20, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(3, 0, 34, 20);
        pm.setColor(Color.valueOf("384F61")); pm.fillRectangle(4, 0, 32, 20);
        pm.setColor(Color.valueOf("527087")); pm.fillRectangle(8, 0, 9, 20);
        pm.setColor(Color.valueOf("253642")); pm.fillRectangle(27, 0, 9, 20);
        // Bolted steel ring collar
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(0, 7, 40, 7);
        pm.setColor(Color.valueOf("738B9E")); pm.fillRectangle(1, 8, 38, 5);
        pm.setColor(Color.valueOf("9BB3C7")); pm.fillRectangle(2, 8, 36, 1);
        pm.setColor(Color.valueOf("2F404D")); pm.fillRectangle(1, 12, 38, 1);
        return pm;
    }

    public static Pixmap buildIntakeNozzleSprite() {
        // 52x20 intake chute mouth with hazard trim & drop opening
        Pixmap pm = new Pixmap(52, 20, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(0, 0, 52, 20);
        pm.setColor(Color.valueOf("F2C21E")); pm.fillRectangle(2, 2, 48, 16);
        pm.setColor(Color.valueOf("2E3D4D")); pm.fillRectangle(4, 4, 44, 12);
        pm.setColor(Color.valueOf("4C637A")); pm.fillRectangle(6, 4, 40, 2);
        // Dark chute opening at bottom
        pm.setColor(Color.valueOf("0F141A")); pm.fillRectangle(8, 11, 36, 7);
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(6, 11, 40, 2);
        return pm;
    }

    public static Pixmap buildCoinAnimSprite() {
        // 16x112 vertical strip (7 frames of 16x16, matching Minecraft animated texture strips)
        Pixmap pm = new Pixmap(16, 112, Pixmap.Format.RGBA8888);
        int[] widths = { 4, 8, 12, 14, 12, 8, 4 };
        Color out   = Color.valueOf("3B1725");
        Color dark  = Color.valueOf("C43E1C");
        Color mid   = Color.valueOf("F39C12");
        Color gold  = Color.valueOf("FBC531");
        Color shine = Color.valueOf("FFF5B8");

        for (int f = 0; f < 7; f++) {
            int oy = f * 16;
            int w = widths[f];
            int x0 = (16 - w) / 2;

            // Outer silhouette (rounded corners on wider frames)
            pm.setColor(out);
            pm.fillRectangle(x0, oy + 3, w, 10);
            pm.fillRectangle(x0 + 1, oy + 2, Math.max(2, w - 2), 12);
            if (w >= 10) {
                pm.fillRectangle(x0 + 2, oy + 1, w - 4, 14);
            }

            // Inner metallic body
            int iw = Math.max(2, w - 2);
            int ix = x0 + 1;
            pm.setColor(mid);
            pm.fillRectangle(ix, oy + 3, iw, 10);
            if (w >= 10) {
                pm.fillRectangle(ix + 1, oy + 2, Math.max(1, iw - 2), 12);
            }

            // Shading & highlight sweep based on rotation angle
            if (w <= 4) {
                pm.setColor(dark);  pm.fillRectangle(ix, oy + 4, 1, 8);
                pm.setColor(gold);  pm.fillRectangle(ix + 1, oy + 3, 1, 9);
                pm.setColor(shine); pm.fillRectangle(ix + 1, oy + 4, 1, 3);
            } else if (w <= 8) {
                pm.setColor(f < 3 ? dark : gold); pm.fillRectangle(ix, oy + 3, 2, 10);
                pm.setColor(gold);                pm.fillRectangle(ix + 2, oy + 3, iw - 4, 10);
                pm.setColor(f < 3 ? shine : dark); pm.fillRectangle(ix + iw - 2, oy + 3, 2, 10);
                pm.setColor(shine);               pm.fillRectangle(ix + 2, oy + 4, 2, 3);
            } else {
                // Wide/full face with embossed center bar + specular glint
                pm.setColor(gold);
                pm.fillRectangle(ix + 1, oy + 3, iw - 2, 10);
                pm.setColor(dark);
                pm.fillRectangle(ix + iw - 3, oy + 8, 2, 4);
                pm.fillRectangle(ix + 2, oy + 11, iw - 4, 2);
                pm.setColor(shine);
                pm.fillRectangle(ix + 2, oy + 3, 3, 2);
                pm.fillRectangle(ix + 1, oy + 4, 2, 3);
                // Embossed coin groove
                pm.setColor(mid);
                pm.fillRectangle(7, oy + 5, 2, 6);
                pm.setColor(shine);
                pm.fillRectangle(6, oy + 5, 1, 5);
            }
        }
        return pm;
    }

    public static Pixmap buildShutterDoorSprite() {
        // 180x260 seamless horizontal tile: corrugated steel panels + integrated hazard stripe at bottom edge
        Pixmap pm = new Pixmap(180, 260, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("2C343D")); pm.fill();

        // Horizontal corrugated steel ribs
        for (int y = 0; y < 236; y += 16) {
            pm.setColor(Color.valueOf("3A4450")); pm.fillRectangle(0, y, 180, 4);
            pm.setColor(Color.valueOf("222830")); pm.fillRectangle(0, y + 12, 180, 4);
        }

        // Vertical heavy blast-door seam & recessed plate dividers
        pm.setColor(Color.valueOf("181C20"));
        pm.fillRectangle(0, 0, 3, 236);
        pm.fillRectangle(89, 0, 2, 236);
        pm.fillRectangle(177, 0, 3, 236);

        // Reinforced horizontal steel crossbeam with rivets
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(0, 106, 180, 24);
        pm.setColor(Color.valueOf("4B5766")); pm.fillRectangle(0, 108, 180, 20);
        pm.setColor(Color.valueOf("667587")); pm.fillRectangle(0, 108, 180, 3);
        pm.setColor(Color.valueOf("2A313B")); pm.fillRectangle(0, 125, 180, 3);
        for (int rx = 12; rx < 180; rx += 30) {
            pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(rx, 115, 6, 6);
            pm.setColor(Color.valueOf("8FA0B5")); pm.fillRectangle(rx + 1, 116, 3, 3);
            // Upper & lower panel corner rivets
            pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(rx, 24, 4, 4); pm.fillRectangle(rx, 204, 4, 4);
            pm.setColor(Color.valueOf("6E7D8F")); pm.fillRectangle(rx, 24, 2, 2); pm.fillRectangle(rx, 204, 2, 2);
        }

        // Integrated diagonal yellow/black hazard bumper strip along the bottom 24px leading edge
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(0, 236, 180, 24);
        for (int y = 239; y < 257; y++) {
            for (int x = 0; x < 180; x++) {
                int band = ((x + (y - 239)) / 18) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1E2329"));
                pm.drawPixel(x, y);
            }
        }
        pm.setColor(Color.valueOf("FFE57F")); pm.fillRectangle(0, 239, 180, 2);
        pm.setColor(Color.valueOf("101418")); pm.fillRectangle(0, 257, 180, 3);
        return pm;
    }

    public static Pixmap buildMapOceanTile() {
        // 64x64 clean deep ocean tile with subtle staggered wave glints (no harsh horizontal bands)
        Pixmap pm = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("103C66")); pm.fill();
        pm.setColor(Color.valueOf("174D80"));
        pm.fillRectangle(8, 14, 10, 2);  pm.fillRectangle(40, 24, 12, 2);
        pm.fillRectangle(18, 44, 12, 2); pm.fillRectangle(48, 54, 10, 2);
        pm.setColor(Color.valueOf("2A6CA3"));
        pm.fillRectangle(10, 14, 5, 1);  pm.fillRectangle(43, 24, 6, 1);
        pm.fillRectangle(21, 44, 5, 1);  pm.fillRectangle(50, 54, 4, 1);
        return pm;
    }

    public static Pixmap buildMapBiomeTile(int biomeIdx) {
        // 64x64 seamless terrain tile tailored to each of the 5 biomes
        Pixmap pm = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        switch (biomeIdx) {
            case 0 -> { // Coastal Lush Grass
                pm.setColor(Color.valueOf("2F7D4C")); pm.fill();
                pm.setColor(Color.valueOf("286E42"));
                for (int y = 0; y < 64; y += 16) {
                    for (int x = ((y / 16) % 2) * 16; x < 64; x += 32) {
                        pm.fillRectangle(x, y, 16, 16);
                    }
                }
                pm.setColor(Color.valueOf("44A665"));
                pm.fillRectangle(8, 10, 4, 2); pm.fillRectangle(42, 26, 4, 2);
                pm.fillRectangle(18, 48, 4, 2); pm.fillRectangle(52, 54, 4, 2);
                pm.setColor(Color.valueOf("FBC531")); pm.fillRectangle(10, 9, 2, 2);
                pm.setColor(Color.valueOf("F5F6FA")); pm.fillRectangle(44, 25, 2, 2);
            }
            case 1 -> { // Mandaue Industrial Arid Yard
                pm.setColor(Color.valueOf("7A6A47")); pm.fill();
                pm.setColor(Color.valueOf("6B5C3D"));
                pm.fillRectangle(0, 0, 64, 2); pm.fillRectangle(0, 32, 64, 2);
                pm.fillRectangle(0, 0, 2, 64); pm.fillRectangle(32, 0, 2, 64);
                pm.setColor(Color.valueOf("8F7D56"));
                pm.fillRectangle(6, 8, 10, 3); pm.fillRectangle(38, 40, 12, 3);
                pm.setColor(Color.valueOf("574B32"));
                pm.fillRectangle(18, 22, 6, 4); pm.fillRectangle(48, 14, 5, 4);
            }
            case 2 -> { // Harbor Pier Deck
                pm.setColor(Color.valueOf("2A5A6B")); pm.fill();
                for (int y = 0; y < 64; y += 16) {
                    pm.setColor(Color.valueOf("1F4552")); pm.fillRectangle(0, y, 64, 2);
                    pm.setColor(Color.valueOf("367185")); pm.fillRectangle(0, y + 2, 64, 2);
                    int seam = ((y / 16) % 2 == 0) ? 20 : 44;
                    pm.setColor(Color.valueOf("1F4552")); pm.fillRectangle(seam, y, 2, 16);
                    pm.setColor(Color.valueOf("7F8FA6"));
                    pm.fillRectangle(seam - 4, y + 6, 2, 2);
                    pm.fillRectangle(seam + 4, y + 6, 2, 2);
                }
            }
            case 3 -> { // Highland Mountain Moss & Stone
                pm.setColor(Color.valueOf("3C6B3B")); pm.fill();
                pm.setColor(Color.valueOf("325931"));
                pm.fillRectangle(4, 6, 20, 14); pm.fillRectangle(36, 36, 22, 16);
                pm.setColor(Color.valueOf("5B6E63"));
                pm.fillRectangle(10, 44, 12, 8); pm.fillRectangle(44, 10, 10, 8);
                pm.setColor(Color.valueOf("7A8F82"));
                pm.fillRectangle(11, 45, 8, 3); pm.fillRectangle(45, 11, 6, 3);
            }
            default -> { // Mega-Nexus Core Steel Grid
                pm.setColor(Color.valueOf("4A262D")); pm.fill();
                pm.setColor(Color.valueOf("361A20"));
                pm.drawRectangle(0, 0, 32, 32); pm.drawRectangle(32, 0, 32, 32);
                pm.drawRectangle(0, 32, 32, 32); pm.drawRectangle(32, 32, 32, 32);
                pm.setColor(Color.valueOf("693640"));
                pm.fillRectangle(4, 4, 24, 2); pm.fillRectangle(36, 36, 24, 2);
                pm.setColor(Color.valueOf("E84118"));
                pm.fillRectangle(14, 14, 4, 4); pm.fillRectangle(46, 46, 4, 4);
            }
        }
        return pm;
    }

    public static Pixmap buildMapPropSprite(int biomeIdx) {
        // 32x32 distinct scenic prop per biome
        Pixmap pm = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("181C20");
        switch (biomeIdx) {
            case 0 -> { // Coastal Palm Tree
                pm.setColor(new Color(0f, 0f, 0f, 0.30f)); pm.fillRectangle(8, 27, 16, 4);
                pm.setColor(out); pm.fillRectangle(13, 14, 6, 15);
                pm.setColor(Color.valueOf("A36A3B")); pm.fillRectangle(14, 15, 4, 13);
                pm.setColor(Color.valueOf("7A4C27")); pm.fillRectangle(14, 19, 4, 2); pm.fillRectangle(14, 24, 4, 2);
                // Fronds
                pm.setColor(out);
                pm.fillRectangle(4, 9, 24, 7); pm.fillRectangle(8, 5, 16, 11);
                pm.setColor(Color.valueOf("2ECC71"));
                pm.fillRectangle(5, 10, 22, 5); pm.fillRectangle(9, 6, 14, 9);
                pm.setColor(Color.valueOf("58E08E")); pm.fillRectangle(10, 7, 12, 3);
                pm.setColor(Color.valueOf("71583E")); pm.fillRectangle(13, 13, 3, 3); pm.fillRectangle(17, 13, 3, 3);
            }
            case 1 -> { // Industrial Storage Silo & Smokestack
                pm.setColor(new Color(0f, 0f, 0f, 0.30f)); pm.fillRectangle(4, 27, 24, 4);
                pm.setColor(out); pm.fillRectangle(20, 4, 7, 24); pm.fillRectangle(5, 12, 16, 16);
                pm.setColor(Color.valueOf("7F8FA6")); pm.fillRectangle(21, 5, 5, 22);
                pm.setColor(Color.valueOf("E84118")); pm.fillRectangle(21, 8, 5, 3);
                pm.setColor(Color.valueOf("B8A476")); pm.fillRectangle(6, 13, 14, 14);
                pm.setColor(Color.valueOf("D6C496")); pm.fillRectangle(8, 13, 4, 14);
                pm.setColor(Color.valueOf("FBC531")); pm.fillRectangle(6, 19, 14, 3);
            }
            case 2 -> { // Harbor Shipping Container
                pm.setColor(new Color(0f, 0f, 0f, 0.30f)); pm.fillRectangle(3, 25, 26, 5);
                pm.setColor(out); pm.fillRectangle(3, 10, 26, 17);
                pm.setColor(Color.valueOf("0984E3")); pm.fillRectangle(4, 11, 24, 15);
                pm.setColor(Color.valueOf("74B9FF")); pm.fillRectangle(4, 11, 24, 3);
                pm.setColor(Color.valueOf("065FA3"));
                for (int cx = 8; cx <= 24; cx += 4) pm.fillRectangle(cx, 14, 2, 11);
            }
            case 3 -> { // Mountain Pine & Rock
                pm.setColor(new Color(0f, 0f, 0f, 0.30f)); pm.fillRectangle(6, 27, 20, 4);
                pm.setColor(out); pm.fillRectangle(13, 22, 6, 7);
                pm.setColor(Color.valueOf("6B472B")); pm.fillRectangle(14, 23, 4, 5);
                pm.setColor(out);
                pm.fillRectangle(12, 4, 8, 6); pm.fillRectangle(8, 9, 16, 7); pm.fillRectangle(5, 15, 22, 9);
                pm.setColor(Color.valueOf("216B3E"));
                pm.fillRectangle(13, 5, 6, 5); pm.fillRectangle(9, 10, 14, 6); pm.fillRectangle(6, 16, 20, 7);
                pm.setColor(Color.valueOf("329659"));
                pm.fillRectangle(13, 5, 4, 3); pm.fillRectangle(10, 10, 9, 3); pm.fillRectangle(8, 16, 12, 3);
            }
            default -> { // Core Energy Pylon
                pm.setColor(new Color(0f, 0f, 0f, 0.35f)); pm.fillRectangle(7, 27, 18, 4);
                pm.setColor(out); pm.fillRectangle(8, 20, 16, 9); pm.fillRectangle(11, 8, 10, 13); pm.fillRectangle(13, 3, 6, 6);
                pm.setColor(Color.valueOf("353B48")); pm.fillRectangle(9, 21, 14, 7); pm.fillRectangle(12, 9, 8, 12);
                pm.setColor(Color.valueOf("E84118")); pm.fillRectangle(14, 4, 4, 4); pm.fillRectangle(13, 12, 6, 3);
                pm.setColor(Color.valueOf("FBC531")); pm.fillRectangle(15, 5, 2, 2); pm.fillRectangle(14, 17, 4, 2);
            }
        }
        return pm;
    }

    public static Pixmap buildMapFacilitySprite(int biomeIdx) {
        // 48x48 distinct MRF facility building icon per biome
        Pixmap pm = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("181C20");
        Color roof = switch (biomeIdx) {
            case 0 -> Color.valueOf("2ECC71"); // Eco Green
            case 1 -> Color.valueOf("E67E22"); // Foundry Orange
            case 2 -> Color.valueOf("00A8FF"); // Harbor Cyan-Blue
            case 3 -> Color.valueOf("27AE60"); // Highland Pine
            default -> Color.valueOf("E84118"); // Mega-Core Crimson
        };
        Color wall = switch (biomeIdx) {
            case 0 -> Color.valueOf("DCE4EC");
            case 1 -> Color.valueOf("BFA988");
            case 2 -> Color.valueOf("8FA8B8");
            case 3 -> Color.valueOf("9AA89B");
            default -> Color.valueOf("3A3F4B");
        };
        Color trim = switch (biomeIdx) {
            case 4 -> Color.valueOf("00FFCC");
            default -> Color.valueOf("FBC531");
        };

        // Ground shadow
        pm.setColor(new Color(0f, 0f, 0f, 0.35f)); pm.fillRectangle(4, 41, 40, 6);
        // Smokestack / Antenna tower
        pm.setColor(out); pm.fillRectangle(32, 4, 9, 18);
        pm.setColor(Color.valueOf("576574")); pm.fillRectangle(33, 5, 7, 16);
        pm.setColor(trim); pm.fillRectangle(33, 8, 7, 3);
        // Main factory body
        pm.setColor(out); pm.fillRectangle(6, 18, 36, 26);
        pm.setColor(wall); pm.fillRectangle(8, 20, 32, 22);
        // Sloped roof
        pm.setColor(out); pm.fillRectangle(4, 13, 40, 9);
        pm.setColor(roof); pm.fillRectangle(6, 15, 36, 5);
        pm.setColor(new Color(1f, 1f, 1f, 0.30f)); pm.fillRectangle(6, 15, 36, 2);
        // Loading bay door + illuminated windows
        pm.setColor(out); pm.fillRectangle(17, 30, 14, 12);
        pm.setColor(Color.valueOf("2C343D")); pm.fillRectangle(18, 31, 12, 11);
        pm.setColor(trim); pm.fillRectangle(18, 31, 12, 2);
        pm.setColor(out); pm.fillRectangle(10, 24, 6, 5); pm.fillRectangle(32, 24, 6, 5);
        pm.setColor(trim); pm.fillRectangle(11, 25, 4, 3); pm.fillRectangle(33, 25, 4, 3);
        return pm;
    }

    public static Pixmap buildMapRoadTile(boolean unlocked) {
        // 16x16 cobblestone highway node tile
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(1, 1, 14, 14);
        pm.setColor(unlocked ? Color.valueOf("F2C21E") : Color.valueOf("404B57"));
        pm.fillRectangle(2, 2, 12, 12);
        pm.setColor(unlocked ? Color.valueOf("FFE57F") : Color.valueOf("596775"));
        pm.fillRectangle(3, 3, 10, 3);
        pm.setColor(unlocked ? Color.valueOf("B8860B") : Color.valueOf("2C343D"));
        pm.fillRectangle(3, 11, 10, 2);
        pm.fillRectangle(7, 3, 2, 10);
        return pm;
    }

    public static Pixmap buildMapIslandSprite(int biomeIdx) {
        // 250x130 organic sculpted island with curved bays, 3D south cliff, white surf, & turquoise halo
        int w = 250, h = 130;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        Color landMain = switch (biomeIdx) {
            case 0 -> Color.valueOf("2E8C4D"); // Coastal Lush Grass
            case 1 -> Color.valueOf("9C865A"); // Industrial Arid Yard
            case 2 -> Color.valueOf("3A6E7D"); // Harbor Slate-Teal
            case 3 -> Color.valueOf("3E7A48"); // Highland Alpine Moss
            default -> Color.valueOf("572B34"); // Mega-Core Volcanic Plate
        };
        Color landHi = switch (biomeIdx) {
            case 0 -> Color.valueOf("48B862");
            case 1 -> Color.valueOf("B8A070");
            case 2 -> Color.valueOf("4E8C9E");
            case 3 -> Color.valueOf("589E5E");
            default -> Color.valueOf("753A46");
        };
        Color landSh = switch (biomeIdx) {
            case 0 -> Color.valueOf("216B3A");
            case 1 -> Color.valueOf("7D6A46");
            case 2 -> Color.valueOf("2A525E");
            case 3 -> Color.valueOf("2C5935");
            default -> Color.valueOf("3D1D24");
        };
        Color shoreCol = switch (biomeIdx) {
            case 0 -> Color.valueOf("F0D992"); // Golden Sand Beach
            case 1 -> Color.valueOf("C4B08B"); // Dusty Bank
            case 2 -> Color.valueOf("95A5B3"); // Pier Concrete Rim
            case 3 -> Color.valueOf("C9BE9C"); // Rocky Gravel Shore
            default -> Color.valueOf("7A4C48"); // Scorched Basalt Rim
        };
        Color cliffCol = switch (biomeIdx) {
            case 0 -> Color.valueOf("A87943");
            case 1 -> Color.valueOf("6E583B");
            case 2 -> Color.valueOf("4B5A66");
            case 3 -> Color.valueOf("616E66");
            default -> Color.valueOf("2B191E");
        };
        Color cliffDark = Color.valueOf("231F26");
        Color shallow   = new Color(0.16f, 0.72f, 0.88f, 0.72f);
        Color shallowOut = new Color(0.10f, 0.50f, 0.76f, 0.35f);
        Color foam      = Color.valueOf("EBF9FF");
        Color outline   = Color.valueOf("18222B");

        double seed = biomeIdx * 1.65 + 0.7;
        boolean[][] landMask = new boolean[w][h];
        double[][] distMap = new double[w][h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double nx = (x - 125.0) / 104.0;
                double ny = (y - 63.0) / 43.0;
                double ang = Math.atan2(ny, nx);
                double rEdge = 1.0
                        + 0.085 * Math.sin(3.0 * ang + seed)
                        + 0.055 * Math.cos(5.0 * ang - seed * 1.4)
                        + 0.038 * Math.sin(7.0 * ang + seed * 2.1)
                        + 0.022 * Math.cos(11.0 * ang + seed * 0.8);
                double d = Math.hypot(nx, ny) / rEdge;
                distMap[x][y] = d;
                landMask[x][y] = (d <= 0.965);
            }
        }

        // Pass 1: Shallow turquoise halo, choppy white foam rim, & 3D south cliff embankment
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double d = distMap[x][y];
                double ang = Math.atan2((y - 63.0) / 43.0, (x - 125.0) / 104.0);
                double ripple = 0.015 * Math.sin(ang * 22.0 + seed * 3.0);

                if (d > 0.965) {
                    // Check if directly beneath southern land edge -> draw 3D vertical cliff face
                    boolean underCliff = false;
                    int cliffDepth = 0;
                    for (int cy = 1; cy <= 7; cy++) {
                        if (y - cy >= 0 && landMask[x][y - cy]) {
                            underCliff = true;
                            cliffDepth = cy;
                            break;
                        }
                    }
                    if (underCliff) {
                        pm.setColor(cliffDepth == 7 ? outline : (cliffDepth >= 5 ? cliffDark : cliffCol));
                        pm.drawPixel(x, y);
                    } else if (d <= 1.018 + ripple * 0.5) {
                        pm.setColor(foam);
                        pm.drawPixel(x, y);
                    } else if (d <= 1.058) {
                        pm.setColor(shallow);
                        pm.drawPixel(x, y);
                    } else if (d <= 1.095) {
                        pm.setColor(shallowOut);
                        pm.drawPixel(x, y);
                    }
                }
            }
        }

        // Pass 2: Sculpted shoreline + textured inner biome ground
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!landMask[x][y]) continue;
                double d = distMap[x][y];

                boolean edge = (x == 0 || y == 0 || x == w - 1 || y == h - 1
                        || !landMask[x - 1][y] || !landMask[x + 1][y]
                        || !landMask[x][y - 1] || !landMask[x][y + 1]);
                if (edge) {
                    pm.setColor(outline);
                    pm.drawPixel(x, y);
                    continue;
                }

                if (d > 0.895) {
                    pm.setColor(((x + y) % 5 == 0) ? cliffCol : shoreCol);
                    pm.drawPixel(x, y);
                } else {
                    // Organic elevation hills & biome surface textures
                    double hill = Math.sin(x * 0.085 + seed) * Math.cos(y * 0.11 - seed);
                    Color c = landMain;
                    if (biomeIdx == 2) {
                        // Harbor pier planks & steel deck lines
                        c = (y % 7 == 0) ? landSh : ((y % 7 == 1) ? landHi : landMain);
                    } else if (biomeIdx == 4) {
                        // Mega-Core armored steel panels with subtle crimson cracks
                        c = (x % 16 == 0 || y % 16 == 0) ? landSh : (hill > 0.35 ? landHi : landMain);
                        if (hill > 0.78 && (x + y) % 3 == 0) c = Color.valueOf("E84118");
                    } else {
                        if (hill > 0.28) c = landHi;
                        else if (hill < -0.32) c = landSh;
                    }
                    pm.setColor(c);
                    pm.drawPixel(x, y);
                }
            }
        }
        return pm;
    }

    public static Pixmap buildMapLandmarkSprite(int biomeIdx) {
        // 140x100 distinct biome landmarks: coastal hills/lighthouse, industrial skyline, harbor, alpine peaks, citadel
        Pixmap pm = new Pixmap(140, 100, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("181C20");

        switch (biomeIdx) {
            case 0 -> { // Coastal Green Rolling Hills + Striped Lighthouse + Eco Wind Turbines
                drawCoastalHill(pm, 38, 94, 34, 36, Color.valueOf("329452"), Color.valueOf("226E3B"), Color.valueOf("52C46E"), out);
                drawCoastalHill(pm, 102, 94, 34, 32, Color.valueOf("329452"), Color.valueOf("226E3B"), Color.valueOf("52C46E"), out);
                drawCoastalHill(pm, 70, 95, 42, 46, Color.valueOf("3BA85D"), Color.valueOf("277D44"), Color.valueOf("68D67E"), out);

                // Coastal Red-and-White Striped Lighthouse on left ridge
                pm.setColor(out); pm.fillRectangle(27, 36, 16, 56);
                pm.setColor(Color.valueOf("F2F5F8")); pm.fillRectangle(28, 37, 14, 54);
                pm.setColor(Color.valueOf("D63031"));
                pm.fillRectangle(28, 46, 14, 8);
                pm.fillRectangle(28, 64, 14, 8);
                pm.fillRectangle(28, 82, 14, 9);
                pm.setColor(Color.valueOf("B8C2CC")); pm.fillRectangle(38, 37, 4, 54);
                // Lighthouse gallery, glowing lantern room, & cap
                pm.setColor(out); pm.fillRectangle(24, 33, 22, 4); pm.fillRectangle(29, 23, 12, 11);
                pm.fillRectangle(27, 19, 16, 5); pm.fillRectangle(31, 15, 8, 5);
                pm.setColor(Color.valueOf("FBC531")); pm.fillRectangle(30, 24, 10, 9);
                pm.setColor(Color.WHITE); pm.fillRectangle(32, 25, 4, 7);
                pm.setColor(Color.valueOf("D63031")); pm.fillRectangle(28, 20, 14, 3); pm.fillRectangle(32, 16, 6, 4);

                // Two crisp white eco wind turbines on the right hills
                drawWindTurbine(pm, 94, 66, 32, out);
                drawWindTurbine(pm, 118, 72, 26, out);
            }
            case 1 -> { // Industrial Skyline: Skyrises, Brick Foundry, & Smokestacks (smoke animated live!)
                drawSkyrise(pm, 48, 22, 28, 72, Color.valueOf("637382"), Color.valueOf("45515C"), Color.valueOf("FFE57F"), out);
                drawSkyrise(pm, 74, 34, 24, 60, Color.valueOf("7D6A52"), Color.valueOf("5C4D3B"), Color.valueOf("FBC531"), out);
                for (int sx : new int[]{ 24, 104, 116 }) {
                    int top = (sx == 104) ? 18 : 30;
                    pm.setColor(out); pm.fillRectangle(sx, top, 10, 94 - top);
                    pm.setColor(Color.valueOf("95A5A6")); pm.fillRectangle(sx + 1, top + 1, 8, 92 - top);
                    pm.setColor(Color.valueOf("E84118"));
                    pm.fillRectangle(sx + 1, top + 5, 8, 4);
                    pm.fillRectangle(sx + 1, top + 14, 8, 4);
                }
                pm.setColor(out); pm.fillRectangle(16, 66, 46, 28);
                pm.setColor(Color.valueOf("B5543B")); pm.fillRectangle(17, 67, 44, 26);
                pm.setColor(Color.valueOf("8C3C27")); pm.fillRectangle(17, 67, 44, 5);
                pm.setColor(Color.valueOf("FBC531"));
                for (int wx = 22; wx <= 52; wx += 10) pm.fillRectangle(wx, 77, 6, 7);
            }
            case 2 -> { // Harbor Port Skyline: Glass Skyrises + Giant Gantry Cargo Crane
                drawSkyrise(pm, 22, 34, 24, 60, Color.valueOf("3B7A9E"), Color.valueOf("265570"), Color.valueOf("8CE8FF"), out);
                drawSkyrise(pm, 44, 14, 30, 80, Color.valueOf("4C9AC2"), Color.valueOf("326F91"), Color.valueOf("C7F7FF"), out);
                drawSkyrise(pm, 72, 28, 22, 66, Color.valueOf("356C8C"), Color.valueOf("224A61"), Color.valueOf("FFE57F"), out);
                pm.setColor(out); pm.fillRectangle(58, 4, 3, 12);
                pm.setColor(Color.valueOf("E84118")); pm.fillRectangle(58, 3, 3, 3);
                pm.setColor(out);
                pm.fillRectangle(104, 36, 7, 58); pm.fillRectangle(122, 36, 7, 58);
                pm.fillRectangle(94, 34, 42, 7);
                pm.setColor(Color.valueOf("E84118"));
                pm.fillRectangle(105, 37, 5, 56); pm.fillRectangle(123, 37, 5, 56);
                pm.fillRectangle(95, 35, 40, 5);
                pm.setColor(Color.WHITE);
                pm.fillRectangle(105, 48, 5, 5); pm.fillRectangle(123, 48, 5, 5);
                pm.fillRectangle(105, 68, 5, 5); pm.fillRectangle(123, 68, 5, 5);
            }
            case 3 -> { // Clean Jagged Snow-Capped Alpine Peaks (no summit dome!)
                drawJaggedPeak(pm, 36, 94, 34, 58, Color.valueOf("6C7A89"), Color.valueOf("465362"), Color.valueOf("EDF6FF"), out);
                drawJaggedPeak(pm, 102, 94, 32, 54, Color.valueOf("6C7A89"), Color.valueOf("465362"), Color.valueOf("EDF6FF"), out);
                drawJaggedPeak(pm, 70, 95, 40, 80, Color.valueOf("7F8FA6"), Color.valueOf("526070"), Color.WHITE, out);
            }
            default -> { // Clean Mega-Nexus Citadel Skyline (no blast circle!)
                drawSkyrise(pm, 18, 36, 24, 58, Color.valueOf("353B48"), Color.valueOf("21252E"), Color.valueOf("E84118"), out);
                drawSkyrise(pm, 98, 36, 24, 58, Color.valueOf("353B48"), Color.valueOf("21252E"), Color.valueOf("E84118"), out);
                drawSkyrise(pm, 44, 22, 52, 72, Color.valueOf("2A2F3A"), Color.valueOf("1B1F26"), Color.valueOf("00FFCC"), out);
                // Central Reactor Spire & Clean Illuminated Core Column
                pm.setColor(out); pm.fillRectangle(62, 6, 16, 20);
                pm.setColor(Color.valueOf("485460")); pm.fillRectangle(63, 7, 14, 18);
                pm.setColor(Color.valueOf("00FFCC")); pm.fillRectangle(65, 10, 10, 4); pm.fillRectangle(65, 17, 10, 3);
                // Ground-level armored entrance bay
                pm.setColor(out); pm.fillRectangle(60, 74, 20, 20);
                pm.setColor(Color.valueOf("181C20")); pm.fillRectangle(62, 76, 16, 18);
                pm.setColor(Color.valueOf("00FFCC")); pm.fillRectangle(62, 76, 16, 2);
            }
        }
        return pm;
    }

    private static void drawCoastalHill(Pixmap pm, int cx, int baseY, int rx, int peakH,
                                        Color body, Color shade, Color highlight, Color out) {
        for (int dy = 0; dy <= peakH; dy++) {
            double t = (double) dy / peakH;
            int halfW = (int) Math.round(rx * Math.pow(Math.sin(t * Math.PI * 0.5), 0.72));
            int y = baseY - peakH + dy;
            if (y < 0 || y >= pm.getHeight()) continue;
            for (int dx = -halfW; dx <= halfW; dx++) {
                int x = cx + dx;
                if (x < 0 || x >= pm.getWidth()) continue;
                if (dy == 0 || dx <= -halfW + 1 || dx >= halfW - 1) {
                    pm.setColor(out);
                } else if (t < 0.24 && dx < halfW * 0.2) {
                    pm.setColor(highlight);
                } else {
                    pm.setColor(dx > halfW * 0.25 ? shade : body);
                }
                pm.drawPixel(x, y);
            }
        }
    }

    private static void drawWindTurbine(Pixmap pm, int cx, int baseY, int mastH, Color out) {
        int hubY = baseY - mastH;
        pm.setColor(out); pm.fillRectangle(cx - 2, hubY, 5, mastH);
        pm.setColor(Color.valueOf("EBF2F7")); pm.fillRectangle(cx - 1, hubY + 1, 3, mastH - 1);
        // 3 crisp turbine blades
        pm.setColor(out);
        pm.fillRectangle(cx - 1, hubY - 12, 3, 12);
        pm.drawLine(cx, hubY, cx + 10, hubY + 7); pm.drawLine(cx, hubY + 1, cx + 10, hubY + 8);
        pm.drawLine(cx, hubY, cx - 10, hubY + 6); pm.drawLine(cx, hubY + 1, cx - 10, hubY + 7);
        pm.setColor(Color.WHITE);
        pm.fillRectangle(cx, hubY - 11, 1, 10);
        pm.drawLine(cx + 1, hubY + 1, cx + 9, hubY + 7);
        pm.drawLine(cx - 1, hubY + 1, cx - 9, hubY + 6);
        pm.setColor(out); pm.fillCircle(cx, hubY, 2);
        pm.setColor(Color.valueOf("00A8FF")); pm.drawPixel(cx, hubY);
    }

    private static void drawRoundedPeak(Pixmap pm, int cx, int baseY, int rx, int peakH,
                                        Color body, Color shade, Color snow, Color out) {
        for (int dy = 0; dy <= peakH; dy++) {
            double t = (double) dy / peakH; // 0 at top, 1 at base
            int halfW = (int) Math.round(rx * Math.pow(Math.sin(t * Math.PI * 0.5), 0.58));
            int y = baseY - peakH + dy;
            if (y < 0 || y >= pm.getHeight()) continue;
            for (int dx = -halfW; dx <= halfW; dx++) {
                int x = cx + dx;
                if (x < 0 || x >= pm.getWidth()) continue;
                boolean border = (dy == 0 || dx <= -halfW + 1 || dx >= halfW - 1);
                if (border) {
                    pm.setColor(out);
                } else {
                    double snowLine = 0.36 + 0.07 * Math.sin(dx * 0.35);
                    if (t < snowLine) {
                        pm.setColor(dx > halfW * 0.35 ? Color.valueOf("D8F2FF") : snow);
                    } else {
                        pm.setColor(dx > halfW * 0.25 ? shade : body);
                    }
                }
                pm.drawPixel(x, y);
            }
        }
    }

    private static void drawJaggedPeak(Pixmap pm, int cx, int baseY, int rx, int peakH,
                                       Color body, Color shade, Color snow, Color out) {
        for (int dy = 0; dy <= peakH; dy++) {
            double t = (double) dy / peakH;
            int halfW = (int) Math.round(rx * t);
            int y = baseY - peakH + dy;
            if (y < 0 || y >= pm.getHeight()) continue;
            for (int dx = -halfW; dx <= halfW; dx++) {
                int x = cx + dx;
                if (x < 0 || x >= pm.getWidth()) continue;
                if (dy == 0 || dx <= -halfW + 1 || dx >= halfW - 1) {
                    pm.setColor(out);
                } else {
                    double snowLine = 0.38 + 0.08 * Math.cos(dx * 0.45);
                    if (t < snowLine) {
                        pm.setColor(dx > 2 ? Color.valueOf("CFE6F5") : snow);
                    } else {
                        pm.setColor(dx > 2 ? shade : body);
                    }
                }
                pm.drawPixel(x, y);
            }
        }
    }

    private static void drawSkyrise(Pixmap pm, int x, int y, int w, int h,
                                    Color wall, Color shade, Color winCol, Color out) {
        pm.setColor(out); pm.fillRectangle(x, y, w, h);
        pm.setColor(wall); pm.fillRectangle(x + 1, y + 1, w - 2, h - 2);
        pm.setColor(shade); pm.fillRectangle(x + w - Math.max(4, w / 3), y + 1, Math.max(3, w / 3 - 1), h - 2);
        pm.setColor(new Color(1f, 1f, 1f, 0.28f)); pm.fillRectangle(x + 1, y + 1, w - 2, 2);
        for (int wy = y + 6; wy < y + h - 8; wy += 7) {
            for (int wx = x + 4; wx < x + w - 6; wx += 6) {
                pm.setColor(((wx + wy) % 5 == 0) ? shade : winCol);
                pm.fillRectangle(wx, wy, 3, 4);
            }
        }
    }

    public static Pixmap buildMapHorizonCloudSprite() {
        // 160x88 billowing Yoshi's Island horizon cumulus cloud (bright white + mint-cyan lower shade)
        Pixmap pm = new Pixmap(160, 88, Pixmap.Format.RGBA8888);
        Color white = Color.valueOf("FFFFFF");
        Color mint  = Color.valueOf("D8F6F2");
        int[][] lobes = {
                { 28, 76, 22 }, { 54, 62, 26 }, { 84, 48, 30 }, { 104, 24, 18 },
                { 118, 56, 26 }, { 138, 74, 20 }, { 78, 74, 28 }
        };
        pm.setColor(mint);
        for (int[] l : lobes) pm.fillCircle(l[0] + 4, l[1] + 4, l[2]);
        pm.setColor(white);
        for (int[] l : lobes) pm.fillCircle(l[0], l[1], l[2] - 2);
        pm.fillRectangle(12, 74, 136, 14);
        return pm;
    }

    public static Pixmap buildMapFloatCloudSprite() {
        // 64x36 crisp-outlined puffy foreground cloud (drifts over mountains & skyrises)
        Pixmap pm = new Pixmap(64, 36, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("18222B");
        Color white = Color.WHITE;
        Color belly = Color.valueOf("B8EEFF");
        int[][] lobes = { { 16, 21, 10 }, { 30, 15, 13 }, { 46, 20, 11 }, { 32, 22, 11 } };
        pm.setColor(out);
        for (int[] l : lobes) pm.fillCircle(l[0], l[1], l[2] + 2);
        pm.setColor(belly);
        for (int[] l : lobes) pm.fillCircle(l[0], l[1], l[2]);
        pm.setColor(white);
        for (int[] l : lobes) pm.fillCircle(l[0], l[1] - 2, Math.max(4, l[2] - 2));
        return pm;
    }

    public static Pixmap buildMapPathBrush() {
        // 16x16 smooth pixel disc for rendering continuous curved spline roads
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fillCircle(8, 8, 7);
        return pm;
    }

    public static Pixmap buildMapOceanAnimSprite() {
        // 128x744 vertical strip: 4 seamless 128x186 frames of Sonic 3-style vibrant perspective ocean!
        int w = 128, fh = 186, frames = 4;
        Pixmap pm = new Pixmap(w, fh * frames, Pixmap.Format.RGBA8888);

        Color deepTop   = Color.valueOf("0A2FC4");
        Color deepBot   = Color.valueOf("051A8F");
        Color swellBlue = Color.valueOf("1B5CFF");
        Color cyanGlint = Color.valueOf("4AC0FF");
        Color whitePeak = Color.valueOf("EDFCFF");

        // Perspective-spaced wave rows: tight near horizon (y=0), wide in foreground (y=185)
        int numRows = 20;
        for (int f = 0; f < frames; f++) {
            int oy = f * fh;

            // 1. Vibrant royal-to-cobalt water gradient
            for (int y = 0; y < fh; y++) {
                float grad = y / (float) (fh - 1);
                float r = deepTop.r + (deepBot.r - deepTop.r) * grad;
                float g = deepTop.g + (deepBot.g - deepTop.g) * grad;
                float b = deepTop.b + (deepBot.b - deepTop.b) * grad;
                pm.setColor(r, g, b, 1f);
                pm.drawLine(0, oy + y, w - 1, oy + y);
            }

            // 2. Crisp shimmering Sonic 3 horizon surf line (top 3px of frame)
            pm.setColor(cyanGlint);
            pm.fillRectangle(0, oy, w, 2);
            for (int x = 0; x < w; x++) {
                int sx = (x + f * 4) % w;
                if ((sx % 16) < 9 || (sx % 23) < 4) {
                    pm.setColor(whitePeak);
                    pm.drawPixel(x, oy);
                }
                if (((sx + 7) % 14) < 4) {
                    pm.setColor(whitePeak);
                    pm.drawPixel(x, oy + 1);
                }
            }

            // 3. Perspective-scaled animated shimmer bands (seamless wrap on X!)
            for (int row = 0; row < numRows; row++) {
                float t = (row + 0.65f) / numRows;
                float persp = (float) Math.pow(t, 1.68); // Bunches tightly at horizon, spreads near camera
                int y = 4 + Math.min(fh - 6, (int) (persp * (fh - 10)));
                int thick = (persp > 0.68f) ? 3 : (persp > 0.28f ? 2 : 1);
                int streakCount = (persp < 0.25f) ? 4 : (persp < 0.65f ? 3 : 2);
                int baseLen = (int) (4 + persp * 26);

                // Subtle alternating wave ripple per frame (alive without scrolling across the map)
                int dir = (row % 2 == 0) ? 1 : -1;
                int waveShift = (int) Math.round(Math.sin((f * Math.PI * 0.5) + row * 1.1) * (2.0 + persp * 3.0)) * dir;

                for (int k = 0; k < streakCount; k++) {
                    int baseX = ((row * 37 + k * (w / streakCount) + (k * 13)) % w);
                    int startX = baseX + waveShift;
                    int len = baseLen + ((row + k) % 3) * (int) (2 + persp * 4);
                    int twinklePhase = (f + row + k) % 4;

                    // Outer bright royal-blue wave swell
                    drawWrappedHBar(pm, w, startX - 2, oy + y, len + 4, thick, swellBlue);

                    // Mid electric cyan reflection core
                    int cyanLen = Math.max(2, (int) (len * (twinklePhase == 1 || twinklePhase == 2 ? 0.68f : 0.45f)));
                    int cyanOff = (len - cyanLen) / 2;
                    drawWrappedHBar(pm, w, startX + cyanOff, oy + y, cyanLen, Math.max(1, thick - 1), cyanGlint);

                    // Sparkling white highlight fleck that twinkles across frames
                    if (twinklePhase == 0 || twinklePhase == 2) {
                        int whiteLen = Math.max(1, (int) (cyanLen * (twinklePhase == 0 ? 0.48f : 0.28f)));
                        int whiteOff = (len - whiteLen) / 2 + (twinklePhase == 2 ? 1 : 0);
                        drawWrappedHBar(pm, w, startX + whiteOff, oy + y, whiteLen, 1, whitePeak);
                    }
                }
            }
        }
        return pm;
    }

    private static void drawWrappedHBar(Pixmap pm, int texW, int x, int y, int len, int h, Color col) {
        pm.setColor(col);
        for (int dy = 0; dy < h; dy++) {
            int py = y + dy;
            if (py < 0 || py >= pm.getHeight()) continue;
            for (int dx = 0; dx < len; dx++) {
                int px = ((x + dx) % texW + texW) % texW;
                pm.drawPixel(px, py);
            }
        }
    }

    public static Pixmap buildMapBoatDockSprite() {
        // 54x28 wooden harbor pier extending left off Island 1's western beach
        Pixmap pm = new Pixmap(54, 28, Pixmap.Format.RGBA8888);
        Color out      = Color.valueOf("181C20");
        Color woodTop  = Color.valueOf("C48A4E");
        Color woodHi   = Color.valueOf("DFA768");
        Color woodMid  = Color.valueOf("9C6836");
        Color woodDark = Color.valueOf("6E4622");
        Color foam     = Color.valueOf("EBF9FF");
        Color cyan     = Color.valueOf("4AC0FF");

        // 4 timber support pilings descending into the water with splash foam rings
        int[] pilings = { 7, 19, 31, 43 };
        for (int px : pilings) {
            pm.setColor(out);      pm.fillRectangle(px, 14, 5, 11);
            pm.setColor(woodDark); pm.fillRectangle(px + 1, 15, 3, 9);
            pm.setColor(woodMid);  pm.fillRectangle(px + 1, 15, 1, 8);
            // Waterline foam around each piling base
            pm.setColor(cyan); pm.fillRectangle(px - 2, 24, 9, 2);
            pm.setColor(foam); pm.fillRectangle(px - 1, 24, 7, 1);
        }

        // Main horizontal pier deck (right end x=48..53 anchors onto Island 1's beach)
        pm.setColor(out);      pm.fillRectangle(3, 7, 50, 10);
        pm.setColor(woodTop);  pm.fillRectangle(4, 8, 48, 6);
        pm.setColor(woodHi);   pm.fillRectangle(4, 8, 48, 2);
        pm.setColor(woodDark); pm.fillRectangle(4, 14, 48, 2);

        // Individual vertical wooden deck planks
        for (int x = 8; x < 51; x += 4) {
            pm.setColor(woodMid);  pm.fillRectangle(x, 8, 1, 6);
            pm.setColor(out);      pm.drawPixel(x, 14);
        }

        // Mooring bollards along pier + warm harbor lantern on the outer left tip
        int[] posts = { 18, 34 };
        for (int bx : posts) {
            pm.setColor(out);      pm.fillRectangle(bx, 4, 5, 6);
            pm.setColor(woodMid);  pm.fillRectangle(bx + 1, 5, 3, 4);
            pm.setColor(woodHi);   pm.fillRectangle(bx + 1, 5, 3, 1);
        }
        // Coiled mooring rope resting beside the middle bollard
        pm.setColor(out); pm.fillRectangle(24, 9, 6, 4);
        pm.setColor(Color.valueOf("E6C88A")); pm.fillRectangle(25, 10, 4, 2);

        // Harbor lantern post on the far-left tip of the dock
        pm.setColor(out); pm.fillRectangle(5, 2, 5, 9);
        pm.setColor(woodDark); pm.fillRectangle(6, 6, 3, 4);
        pm.setColor(Color.valueOf("FBC531")); pm.fillRectangle(6, 3, 3, 3);
        pm.setColor(Color.WHITE); pm.drawPixel(7, 4);
        pm.setColor(Color.valueOf("D63031")); pm.fillRectangle(5, 1, 5, 2);
        return pm;
    }

    public static Pixmap buildMapSkyBackdropSprite() {
        // 128x148 seamless horizontal Sonic 3-style 16-bit dithered sky gradient
        int w = 128, h = 148;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        Color[] bands = {
                Color.valueOf("1B46DF"), // Deep Sonic 3 royal blue zenith
                Color.valueOf("2459EB"), // Upper azure
                Color.valueOf("3373F5"), // Mid sky blue
                Color.valueOf("4C93FA"), // Lower bright sky
                Color.valueOf("77BCFF")  // Horizon atmospheric glow
        };
        int[] splits = { 0, 34, 68, 102, 128, h };

        for (int y = 0; y < h; y++) {
            int bandIdx = bands.length - 1;
            for (int b = 0; b < bands.length; b++) {
                if (y < splits[b + 1]) {
                    bandIdx = b;
                    break;
                }
            }
            Color cur = bands[bandIdx];
            Color next = bands[Math.min(bands.length - 1, bandIdx + 1)];
            int distToSplit = splits[bandIdx + 1] - y;

            for (int x = 0; x < w; x++) {
                boolean dither = false;
                if (bandIdx < bands.length - 1) {
                    if (distToSplit <= 2) {
                        dither = ((x + y) % 2 == 0);
                    } else if (distToSplit <= 4) {
                        dither = ((x % 2 == 0) && (y % 2 == 0));
                    } else if (distToSplit <= 6) {
                        dither = (((x + (y * 2)) % 4) == 0);
                    }
                }
                pm.setColor(dither ? next : cur);
                pm.drawPixel(x, y);
            }
        }
        return pm;
    }

    public static Pixmap buildMapHighCloudsSprite() {
        // 256x80 transparent layer of Sonic 3-style flat-bottomed high-altitude pixel clouds
        int w = 256, h = 80;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

        // Varied high, mid, and distant tiny flat-bottomed clouds (stays clear of top HUD bar)
        drawFlatCloud(pm, 28,  26, 22, 8);
        drawFlatCloud(pm, 118, 18, 36, 13);
        drawFlatCloud(pm, 212, 30, 26, 9);
        drawFlatCloud(pm, 72,  48, 30, 11);
        drawFlatCloud(pm, 174, 54, 42, 14);
        drawFlatCloud(pm, 14,  62, 18, 6);
        drawFlatCloud(pm, 238, 66, 20, 6);
        return pm;
    }

    private static void drawFlatCloud(Pixmap pm, int cx, int baseY, int halfW, int peakH) {
        Color white = Color.valueOf("FFFFFF");
        Color pale  = Color.valueOf("D8F6FF");
        Color shade = Color.valueOf("98D6FF");

        // Flat stepped base + sculpted pixel puffs (pure Sonic 3 style, no harsh black outline)
        int x0 = Math.max(0, cx - halfW);
        int x1 = Math.min(pm.getWidth() - 1, cx + halfW);

        // Soft cyan-blue underside strip
        pm.setColor(shade);
        pm.fillRectangle(x0 + 2, baseY - 2, Math.max(2, (x1 - x0) - 3), 2);
        pm.fillRectangle(x0, baseY - 1, Math.max(2, x1 - x0 + 1), 1);

        // Layered cloud domes
        int[][] puffs = {
                { cx - (int) (halfW * 0.48f), baseY - (int) (peakH * 0.35f), Math.max(3, (int) (peakH * 0.45f)) },
                { cx + (int) (halfW * 0.45f), baseY - (int) (peakH * 0.32f), Math.max(3, (int) (peakH * 0.42f)) },
                { cx - (int) (halfW * 0.16f), baseY - (int) (peakH * 0.58f), Math.max(4, (int) (peakH * 0.56f)) },
                { cx + (int) (halfW * 0.14f), baseY - (int) (peakH * 0.52f), Math.max(4, (int) (peakH * 0.52f)) },
                { cx,                         baseY - (int) (peakH * 0.68f), Math.max(4, (int) (peakH * 0.58f)) }
        };

        pm.setColor(pale);
        for (int[] p : puffs) {
            pm.fillCircle(p[0], p[1] + 1, p[2]);
        }
        pm.fillRectangle(x0 + 3, baseY - 4, Math.max(2, (x1 - x0) - 5), 2);

        pm.setColor(white);
        for (int[] p : puffs) {
            pm.fillCircle(p[0], p[1] - 1, Math.max(2, p[2] - 1));
        }

        // Cleanly slice flat bottom underneath baseY so puffs never hang below the cloud floor
        pm.setBlending(Pixmap.Blending.None);
        pm.setColor(0, 0, 0, 0);
        pm.fillRectangle(0, baseY, pm.getWidth(), Math.max(0, Math.min(pm.getHeight() - baseY, peakH + 4)));
        pm.setBlending(Pixmap.Blending.SourceOver);
    }

    public static Pixmap buildSparkParticlesSprite() {
        // 16x64 vertical strip: 4 stacked 16x16 Dismantler metallic spark frames
        Pixmap pm = new Pixmap(16, 64, Pixmap.Format.RGBA8888);
        Color white  = Color.WHITE;
        Color yellow = Color.valueOf("FFF066");
        Color gold   = Color.valueOf("FFA801");
        Color orange = Color.valueOf("E84118");

        // Frame 0: Bright white-hot star burst
        pm.setColor(gold);   pm.fillRectangle(7, 2, 2, 12); pm.fillRectangle(2, 7, 12, 2);
        pm.setColor(yellow); pm.fillRectangle(5, 5, 6, 6);
        pm.setColor(white);  pm.fillRectangle(6, 6, 4, 4); pm.fillRectangle(7, 4, 2, 8); pm.fillRectangle(4, 7, 8, 2);

        // Frame 1: Diagonal golden X-spark
        int f1 = 16;
        pm.setColor(orange);
        pm.drawLine(3, f1 + 3, 12, f1 + 12); pm.drawLine(12, f1 + 3, 3, f1 + 12);
        pm.setColor(yellow);
        pm.fillRectangle(5, f1 + 5, 6, 6);
        pm.fillRectangle(4, f1 + 4, 2, 2); pm.fillRectangle(10, f1 + 4, 2, 2);
        pm.fillRectangle(4, f1 + 10, 2, 2); pm.fillRectangle(10, f1 + 10, 2, 2);
        pm.setColor(white); pm.fillRectangle(7, f1 + 7, 2, 2);

        // Frame 2: Hot orange flying streak
        int f2 = 32;
        pm.setColor(orange); pm.fillRectangle(4, f2 + 6, 8, 4); pm.fillRectangle(6, f2 + 4, 4, 8);
        pm.setColor(gold);   pm.fillRectangle(5, f2 + 6, 6, 4);
        pm.setColor(yellow); pm.fillRectangle(6, f2 + 7, 4, 2);

        // Frame 3: Fading ember dot
        int f3 = 48;
        pm.setColor(orange); pm.fillRectangle(6, f3 + 6, 4, 4);
        pm.setColor(gold);   pm.fillRectangle(7, f3 + 7, 2, 2);
        return pm;
    }

    public static Pixmap buildBurnParticlesSprite() {
        // 16x64 vertical strip: 4 stacked 16x16 Incinerator fire & ash particle frames
        Pixmap pm = new Pixmap(16, 64, Pixmap.Format.RGBA8888);
        Color white  = Color.valueOf("FFF9C4");
        Color yellow = Color.valueOf("FBC531");
        Color orange = Color.valueOf("FF6B1A");
        Color red    = Color.valueOf("C23616");
        Color smoke  = Color.valueOf("485460");
        Color ash    = Color.valueOf("2F3640");

        // Frame 0: Bright flame tongue
        pm.setColor(red);    pm.fillCircle(8, 9, 5); pm.fillRectangle(6, 3, 4, 5);
        pm.setColor(orange); pm.fillCircle(8, 9, 4); pm.fillRectangle(7, 4, 2, 5);
        pm.setColor(yellow); pm.fillCircle(8, 10, 3);
        pm.setColor(white);  pm.fillRectangle(7, 9, 2, 2);

        // Frame 1: Billowing orange fireball
        int f1 = 16;
        pm.setColor(red);    pm.fillCircle(8, f1 + 8, 6);
        pm.setColor(orange); pm.fillCircle(8, f1 + 8, 4);
        pm.setColor(yellow); pm.fillCircle(7, f1 + 8, 2);

        // Frame 2: Cooling crimson ember
        int f2 = 32;
        pm.setColor(ash);    pm.fillCircle(8, f2 + 8, 5);
        pm.setColor(red);    pm.fillCircle(8, f2 + 8, 3);
        pm.setColor(orange); pm.fillRectangle(7, f2 + 7, 2, 2);

        // Frame 3: Rising charcoal smoke/ash puff
        int f3 = 48;
        pm.setColor(ash);   pm.fillCircle(7, f3 + 8, 4); pm.fillCircle(10, f3 + 7, 3);
        pm.setColor(smoke); pm.fillCircle(7, f3 + 7, 3); pm.fillRectangle(9, f3 + 6, 2, 2);
        return pm;
    }

    public static Pixmap buildSplashParticlesSprite() {
        // 16x64 vertical strip: 4 stacked 16x16 aqua-blue splash frames (Chem Leaking + Washer)
        Pixmap pm = new Pixmap(16, 64, Pixmap.Format.RGBA8888);
        Color deep  = Color.valueOf("0A6E9C");
        Color aqua  = Color.valueOf("18D6F0");
        Color light = Color.valueOf("8CF7FF");
        Color foam  = Color.valueOf("EDFEFF");

        // Frame 0: Crisp bursting splash droplet cluster
        pm.setColor(deep);  pm.fillRectangle(4, 4, 8, 8);
        pm.setColor(aqua);  pm.fillRectangle(4, 4, 8, 6); pm.fillRectangle(2, 6, 2, 4); pm.fillRectangle(12, 6, 2, 4);
        pm.setColor(light); pm.fillRectangle(6, 4, 4, 4);
        pm.setColor(foam);  pm.fillRectangle(6, 4, 2, 2);

        // Frame 1: Expanding water splash ring
        int f1 = 16;
        pm.setColor(deep);  pm.fillRectangle(2, f1 + 6, 12, 6); pm.fillRectangle(6, f1 + 2, 4, 12);
        pm.setColor(aqua);  pm.fillRectangle(2, f1 + 6, 12, 4); pm.fillRectangle(6, f1 + 2, 4, 10);
        pm.setColor(light); pm.fillRectangle(4, f1 + 4, 2, 2); pm.fillRectangle(10, f1 + 4, 2, 2);
        pm.setColor(foam);  pm.fillRectangle(6, f1 + 6, 4, 2);

        // Frame 2: Scattered droplets
        int f2 = 32;
        pm.setColor(aqua);
        pm.fillRectangle(2, f2 + 4, 4, 4); pm.fillRectangle(10, f2 + 2, 4, 4);
        pm.fillRectangle(6, f2 + 10, 4, 4);
        pm.setColor(foam);
        pm.fillRectangle(2, f2 + 4, 2, 2); pm.fillRectangle(10, f2 + 2, 2, 2);

        // Frame 3: Tiny fading mist bead
        int f3 = 48;
        pm.setColor(aqua); pm.fillRectangle(6, f3 + 6, 4, 4);
        pm.setColor(foam); pm.fillRectangle(6, f3 + 6, 2, 2);
        return pm;
    }

    public static Pixmap buildGreaseParticlesSprite() {
        // 16x64 vertical strip: 4 stacked 16x16 brown grease/dirt splatter frames (Dirty Bottle + Greasy Box)
        Pixmap pm = new Pixmap(16, 64, Pixmap.Format.RGBA8888);
        Color dark  = Color.valueOf("2E1C0F");
        Color brown = Color.valueOf("6E4524");
        Color mud   = Color.valueOf("9C6A3C");
        Color glint = Color.valueOf("C99B63");

        // Frame 0: Thick glossy grease glob
        pm.setColor(dark);  pm.fillRectangle(4, 4, 8, 8); pm.fillRectangle(2, 6, 12, 4);
        pm.setColor(brown); pm.fillRectangle(4, 4, 8, 6);
        pm.setColor(mud);   pm.fillRectangle(6, 4, 4, 4);
        pm.setColor(glint); pm.fillRectangle(6, 4, 2, 2);

        // Frame 1: Splattered dirt clod
        int f1 = 16;
        pm.setColor(dark);  pm.fillRectangle(2, f1 + 6, 10, 6); pm.fillRectangle(6, f1 + 2, 6, 10);
        pm.setColor(brown); pm.fillRectangle(4, f1 + 6, 8, 4); pm.fillRectangle(6, f1 + 4, 4, 6);
        pm.setColor(mud);   pm.fillRectangle(6, f1 + 4, 2, 2); pm.fillRectangle(10, f1 + 8, 2, 2);

        // Frame 2: Breaking crumbs & oil drops
        int f2 = 32;
        pm.setColor(dark);  pm.fillRectangle(2, f2 + 4, 4, 4); pm.fillRectangle(10, f2 + 8, 4, 4);
        pm.setColor(brown); pm.fillRectangle(2, f2 + 4, 2, 2); pm.fillRectangle(10, f2 + 8, 2, 2);
        pm.setColor(mud);   pm.fillRectangle(6, f2 + 2, 4, 4);

        // Frame 3: Fading dirt speck
        int f3 = 48;
        pm.setColor(dark);  pm.fillRectangle(6, f3 + 6, 4, 4);
        pm.setColor(brown); pm.fillRectangle(6, f3 + 6, 2, 2);
        return pm;
    }

    public static Pixmap buildDustParticlesSprite() {
        // 16x64 vertical strip: 4 stacked 16x16 item bounce/roll dust puff frames (2x2 pixel blocks)
        Pixmap pm = new Pixmap(16, 64, Pixmap.Format.RGBA8888);
        Color dark  = Color.valueOf("596270");
        Color mid   = Color.valueOf("9AA4B2");
        Color light = Color.valueOf("DCE2EA");
        Color bright = Color.valueOf("F2F5F8");

        // Frame 0: Compact impact dust burst
        pm.setColor(dark);   pm.fillRectangle(4, 6, 8, 6);  pm.fillRectangle(6, 4, 4, 10);
        pm.setColor(mid);    pm.fillRectangle(4, 4, 8, 6);
        pm.setColor(light);  pm.fillRectangle(6, 4, 4, 4);
        pm.setColor(bright); pm.fillRectangle(6, 4, 2, 2);

        // Frame 1: Expanding cloud puff
        int f1 = 16;
        pm.setColor(dark);   pm.fillRectangle(2, f1 + 6, 12, 6); pm.fillRectangle(4, f1 + 4, 8, 10);
        pm.setColor(mid);    pm.fillRectangle(2, f1 + 4, 10, 6); pm.fillRectangle(4, f1 + 2, 6, 8);
        pm.setColor(light);  pm.fillRectangle(4, f1 + 4, 6, 4);

        // Frame 2: Breaking wisps
        int f2 = 32;
        pm.setColor(mid);
        pm.fillRectangle(2, f2 + 6, 4, 4); pm.fillRectangle(10, f2 + 4, 4, 4); pm.fillRectangle(6, f2 + 10, 4, 4);
        pm.setColor(light);
        pm.fillRectangle(2, f2 + 6, 2, 2); pm.fillRectangle(10, f2 + 4, 2, 2);

        // Frame 3: Tiny fading dust speck
        int f3 = 48;
        pm.setColor(mid);   pm.fillRectangle(6, f3 + 6, 4, 4);
        pm.setColor(light); pm.fillRectangle(6, f3 + 6, 2, 2);
        return pm;
    }

    public static Pixmap buildMapSmokeParticlesSprite() {
        // 16x64 vertical strip: 4 stacked 16x16 Island 2 industrial smokestack puffs (2x2 pixel blocks)
        Pixmap pm = new Pixmap(16, 64, Pixmap.Format.RGBA8888);
        Color out   = Color.valueOf("141018");
        Color dark  = Color.valueOf("57606F");
        Color mid   = Color.valueOf("8A94A3");
        Color light = Color.valueOf("CFD6DF");

        // Frame 0: Dense fresh soot puff
        pm.setColor(out);   pm.fillRectangle(4, 4, 8, 10); pm.fillRectangle(2, 6, 12, 6);
        pm.setColor(dark);  pm.fillRectangle(4, 6, 8, 6);
        pm.setColor(mid);   pm.fillRectangle(4, 6, 6, 4);
        pm.setColor(light); pm.fillRectangle(6, 6, 2, 2);

        // Frame 1: Billowing mid-rise smoke
        int f1 = 16;
        pm.setColor(out);   pm.fillRectangle(2, f1 + 4, 12, 8); pm.fillRectangle(4, f1 + 2, 8, 12);
        pm.setColor(dark);  pm.fillRectangle(4, f1 + 6, 8, 6);
        pm.setColor(mid);   pm.fillRectangle(4, f1 + 4, 8, 6);
        pm.setColor(light); pm.fillRectangle(4, f1 + 4, 4, 4);

        // Frame 2: Thinning lighter plume
        int f2 = 32;
        pm.setColor(dark);  pm.fillRectangle(2, f2 + 6, 12, 6); pm.fillRectangle(4, f2 + 4, 8, 8);
        pm.setColor(mid);   pm.fillRectangle(4, f2 + 4, 8, 6);
        pm.setColor(light); pm.fillRectangle(4, f2 + 4, 6, 4);

        // Frame 3: Dispersing wisp
        int f3 = 48;
        pm.setColor(mid);
        pm.fillRectangle(2, f3 + 6, 4, 4); pm.fillRectangle(8, f3 + 4, 6, 4); pm.fillRectangle(6, f3 + 10, 4, 2);
        pm.setColor(light);
        pm.fillRectangle(8, f3 + 4, 4, 2);
        return pm;
    }

    public static Pixmap buildMenuBeaconSprite() {
        // 24x96 vertical strip: 4 stacked 24x24 frames for the flashing industrial console beacon
        Pixmap pm = new Pixmap(24, 96, Pixmap.Format.RGBA8888);
        Color out   = Color.valueOf("141018");
        Color steel = Color.valueOf("4C5766");
        Color hiStl = Color.valueOf("7F8FA6");
        Color[] domeCols = {
                Color.valueOf("9C3612"), // Frame 0: Dim
                Color.valueOf("E66A14"), // Frame 1: Rising amber
                Color.valueOf("FF9F1A"), // Frame 2: Peak flash
                Color.valueOf("E66A14")  // Frame 3: Cooling amber
        };
        Color[] coreCols = {
                Color.valueOf("C9541C"),
                Color.valueOf("FFD166"),
                Color.valueOf("FFFCE0"),
                Color.valueOf("FFD166")
        };

        for (int f = 0; f < 4; f++) {
            int oy = f * 24;
            // Subtle warm halo on peak frames
            if (f == 2) {
                pm.setColor(1f, 0.72f, 0.16f, 0.38f);
                pm.fillRectangle(2, oy + 2, 20, 14);
                pm.fillRectangle(4, oy, 16, 16);
            } else if (f == 1 || f == 3) {
                pm.setColor(1f, 0.56f, 0.12f, 0.20f);
                pm.fillRectangle(4, oy + 4, 16, 12);
            }
            // Glass dome outline + colored body + inner filament glint
            pm.setColor(out);
            pm.fillRectangle(6, oy + 4, 12, 14);
            pm.fillRectangle(4, oy + 6, 16, 12);
            pm.setColor(domeCols[f]);
            pm.fillRectangle(6, oy + 6, 12, 10);
            pm.setColor(coreCols[f]);
            pm.fillRectangle(8, oy + 8, 6, 6);
            if (f == 2) {
                pm.setColor(Color.WHITE);
                pm.fillRectangle(10, oy + 8, 4, 4);
            }
            // Steel mounting collar anchored cleanly at the bottom (y=16..23)
            pm.setColor(out);   pm.fillRectangle(2, oy + 16, 20, 8);
            pm.setColor(steel); pm.fillRectangle(4, oy + 18, 16, 4);
            pm.setColor(hiStl); pm.fillRectangle(4, oy + 18, 16, 2);
        }
        return pm;
    }

    public static Pixmap buildDashWindConeSprite() {
        // 48x192 vertical strip: 4 stacked 48x48 frames (2x2 pixel blocks, facing RIGHT; auto-rotates to dash angle)
        Pixmap pm = new Pixmap(48, 192, Pixmap.Format.RGBA8888);
        Color coreWhite = new Color(0.96f, 0.99f, 1.00f, 0.90f);
        Color iceCyan   = new Color(0.72f, 0.94f, 1.00f, 0.72f);
        Color mistBlue  = new Color(0.45f, 0.82f, 0.98f, 0.42f);

        for (int f = 0; f < 4; f++) {
            int oy = f * 48;
            int noseShift = (f == 1 || f == 2) ? 1 : 0; // Subtle forward pressure ripple
            int ringX = 11 - (f % 2);                   // Secondary compression wave ripple

            for (int ly = 2; ly < 22; ly++) {
                float dy = (ly - 11.5f) / 9.5f;         // -1..1 from center axis
                float ady = Math.abs(dy);
                if (ady > 1.0f) continue;

                // Parabolic Mach-cone nose curving smoothly back from the leading edge
                int frontX = Math.round(21f + noseShift - (ady * ady) * 15f);
                int thick = (ady < 0.35f) ? 3 : 2;

                // Soft outer slipstream mist behind the cone rim
                for (int dx = 0; dx < thick + 2; dx++) {
                    int lx = frontX - dx;
                    if (lx < 1 || lx > 22) continue;
                    Color c;
                    if (dx == 0) {
                        c = (ady < 0.58f) ? coreWhite : iceCyan;
                    } else if (dx == 1) {
                        c = (ady < 0.45f) ? iceCyan : mistBlue;
                    } else {
                        if ((ly + f) % 2 != 0 && dx >= 3) continue; // Airy trailing wisp break
                        c = mistBlue;
                    }
                    pm.setColor(c);
                    pm.fillRectangle(lx * 2, oy + ly * 2, 2, 2);
                }

                // Subtle secondary shockwave ring nested inside the cone
                if (ady < 0.72f) {
                    int rx = Math.round(ringX - (ady * ady) * 6f);
                    if (rx >= 2 && rx < frontX - 2 && (ly + f) % 2 == 0) {
                        pm.setColor(ady < 0.35f ? iceCyan : mistBlue);
                        pm.fillRectangle(rx * 2, oy + ly * 2, 2, 2);
                    }
                }
            }

            // Crisp horizontal speed-shear wisps peeling off top & bottom cone tips
            int wispOff = (f * 2) % 4;
            pm.setColor(iceCyan);
            pm.fillRectangle((4 - (wispOff / 2)) * 2, oy + 4 * 2, 6, 2);
            pm.fillRectangle((4 - (wispOff / 2)) * 2, oy + 19 * 2, 6, 2);
            pm.setColor(mistBlue);
            pm.fillRectangle((1 + (wispOff / 2)) * 2, oy + 6 * 2, 4, 2);
            pm.fillRectangle((1 + (wispOff / 2)) * 2, oy + 17 * 2, 4, 2);
        }
        return pm;
    }

    public static Pixmap buildDashWindTrailSprite() {
        // 24x96 vertical strip: 4 stacked 24x24 frames (2x2 pixel blocks, wind-gust & dust streak)
        Pixmap pm = new Pixmap(24, 96, Pixmap.Format.RGBA8888);
        Color bright = new Color(0.95f, 0.99f, 1.00f, 0.88f);
        Color cyan   = new Color(0.68f, 0.91f, 1.00f, 0.65f);
        Color mist   = new Color(0.76f, 0.86f, 0.94f, 0.42f);

        // Frame 0: Sharp fresh gust ribbon + curled air swirl
        pm.setColor(cyan);   pm.fillRectangle(4, 6, 16, 2); pm.fillRectangle(2, 12, 18, 2); pm.fillRectangle(6, 16, 12, 2);
        pm.setColor(bright); pm.fillRectangle(8, 6, 10, 2); pm.fillRectangle(6, 12, 10, 2);
        pm.setColor(mist);   pm.fillRectangle(4, 8, 4, 2);  pm.fillRectangle(16, 14, 4, 2);

        // Frame 1: Stretched aerodynamic slipstream streaks
        int f1 = 24;
        pm.setColor(mist);   pm.fillRectangle(2, f1 + 6, 18, 2); pm.fillRectangle(4, f1 + 16, 16, 2);
        pm.setColor(cyan);   pm.fillRectangle(4, f1 + 10, 16, 2); pm.fillRectangle(6, f1 + 6, 10, 2);
        pm.setColor(bright); pm.fillRectangle(8, f1 + 10, 8, 2);

        // Frame 2: Breaking air-shear wisps
        int f2 = 48;
        pm.setColor(cyan); pm.fillRectangle(2, f2 + 8, 8, 2);  pm.fillRectangle(12, f2 + 12, 8, 2);
        pm.setColor(mist); pm.fillRectangle(6, f2 + 16, 6, 2); pm.fillRectangle(14, f2 + 6, 6, 2);

        // Frame 3: Faint dissipating wind specks
        int f3 = 72;
        pm.setColor(mist); pm.fillRectangle(4, f3 + 10, 4, 2); pm.fillRectangle(14, f3 + 12, 4, 2);
        return pm;
    }

    public static Pixmap buildGameOverPanelSprite() {
        // 330x240 logical industrial shutdown console (drawn 2x = 660x480 with strict 2x2 pixel blocks)
        int w = 330, h = 240;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out      = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        Color steelHi  = Color.valueOf("95A5BA");
        Color steelMid = Color.valueOf("505C6E");
        Color steelDk  = Color.valueOf("2A3240");
        Color bayBg    = Color.valueOf("0E1520");
        Color logBg    = Color.valueOf("0B111A");
        Color amberHi  = Color.valueOf("FFF2A6");
        Color amberMid = Color.valueOf("FFA818");
        Color redHi    = Color.valueOf("FF9E8A");
        Color redMid   = Color.valueOf("E8321C");
        Color redDk    = Color.valueOf("8F140A");

        // 1. Twin top emergency beacons (left x=34, right x=296)
        for (int bx : new int[]{ 34, 296 }) {
            pm.setColor(out);      pm.fillRectangle(bx - 10, 14, 20, 7); pm.fillRectangle(bx - 7, 6, 14, 12); pm.fillRectangle(bx - 5, 4, 10, 4);
            pm.setColor(redDk);    pm.fillRectangle(bx - 6, 8, 12, 7);
            pm.setColor(redMid);   pm.fillRectangle(bx - 5, 6, 10, 8);
            pm.setColor(redHi);    pm.fillRectangle(bx - 3, 7, 4, 4);
            pm.setColor(Color.WHITE); pm.fillRectangle(bx - 2, 7, 2, 2);
            pm.setColor(steelMid); pm.fillRectangle(bx - 9, 15, 18, 4);
            pm.setColor(steelHi);  pm.fillRectangle(bx - 9, 15, 18, 1);
        }

        // 2. Main chamfered heavy steel chassis (x=4..326, y=18..236)
        int px = 4, py = 18, pw = 322, ph = 218;
        pm.setColor(out);
        pm.fillRectangle(px + 8, py, pw - 16, ph);
        pm.fillRectangle(px, py + 8, pw, ph - 16);
        pm.fillRectangle(px + 4, py + 4, pw - 8, ph - 8);

        pm.setColor(steelMid);
        pm.fillRectangle(px + 8, py + 2, pw - 16, ph - 4);
        pm.fillRectangle(px + 2, py + 8, pw - 4, ph - 16);
        pm.fillRectangle(px + 4, py + 4, pw - 8, ph - 8);

        // Beveled frame ridges
        pm.setColor(steelHi);
        pm.fillRectangle(px + 10, py + 2, pw - 20, 2);
        pm.fillRectangle(px + 2, py + 10, 2, ph - 20);
        pm.setColor(steelDk);
        pm.fillRectangle(px + 10, py + ph - 4, pw - 20, 2);
        pm.fillRectangle(px + pw - 4, py + 10, 2, ph - 20);

        // 3. Top flanking hazard strips + dark FACILITY SHUTDOWN header bay
        pm.setColor(out);
        pm.fillRectangle(18, 22, 294, 14);
        for (int y = 23; y < 35; y++) {
            for (int x = 19; x < 311; x++) {
                if (x < 68 || x > 262) {
                    int band = ((x + y) / 7) % 2;
                    pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                    pm.drawPixel(x, y);
                } else {
                    pm.setColor(bayBg);
                    pm.drawPixel(x, y);
                }
            }
        }
        pm.setColor(out);
        pm.fillRectangle(68, 22, 2, 14);
        pm.fillRectangle(260, 22, 2, 14);

        // 4. Recessed GAME OVER display bay + cyan stats strip
        pm.setColor(out);   pm.fillRectangle(16, 37, 298, 44);
        pm.setColor(bayBg); pm.fillRectangle(18, 39, 294, 29);
        pm.setColor(new Color(0.90f, 0.16f, 0.12f, 0.14f));
        pm.fillRectangle(18, 39, 294, 29);
        pm.setColor(out);   pm.fillRectangle(16, 68, 298, 2);
        pm.setColor(Color.valueOf("0A1724")); pm.fillRectangle(18, 70, 294, 9);

        // 5. Recessed Incident & Violation Log terminal
        pm.setColor(out);   pm.fillRectangle(16, 84, 298, 108);
        pm.setColor(logBg); pm.fillRectangle(18, 95, 294, 95);
        // Hazard rail across top of log terminal
        for (int y = 85; y < 94; y++) {
            for (int x = 18; x < 312; x++) {
                int band = ((x + y) / 7) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                pm.drawPixel(x, y);
            }
        }
        // Angled metallic plaque in center of log hazard rail
        pm.setColor(out);      pm.fillRectangle(86, 82, 158, 15);
        pm.setColor(steelHi);  pm.fillRectangle(88, 83, 154, 13);
        pm.setColor(bayBg);    pm.fillRectangle(90, 84, 150, 11);

        // 6. Recessed bottom steel deck for the 3 action buttons + bottom hazard bumper
        pm.setColor(out);     pm.fillRectangle(16, 195, 298, 30);
        pm.setColor(steelDk); pm.fillRectangle(18, 197, 294, 26);
        pm.setColor(out);     pm.fillRectangle(22, 226, 286, 8);
        for (int y = 227; y < 233; y++) {
            for (int x = 23; x < 307; x++) {
                int band = ((x + y) / 7) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                pm.drawPixel(x, y);
            }
        }

        // 7. 4 glowing amber corner pods + steel frame bolts
        for (int[] pod : new int[][]{{10, 22}, {310, 22}, {10, 226}, {310, 226}}) {
            pm.setColor(out);      pm.fillRectangle(pod[0] - 1, pod[1] - 1, 12, 6);
            pm.setColor(amberMid); pm.fillRectangle(pod[0], pod[1], 10, 4);
            pm.setColor(amberHi);  pm.fillRectangle(pod[0] + 1, pod[1], 6, 2);
        }
        for (int[] rv : new int[][]{{10, 58}, {316, 58}, {10, 134}, {316, 134}, {10, 206}, {316, 206}}) {
            pm.setColor(out);     pm.fillRectangle(rv[0], rv[1], 4, 4);
            pm.setColor(steelHi); pm.fillRectangle(rv[0], rv[1], 2, 2);
        }

        // 8. Top-center industrial gear + pixel skull emblem with red X eyes
        int cx = 165, cy = 14;
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0);
            int tx = cx + (int) Math.round(Math.cos(ang) * 12.0);
            int ty = cy + (int) Math.round(Math.sin(ang) * 12.0);
            pm.setColor(out);      pm.fillRectangle(tx - 3, ty - 3, 6, 6);
            pm.setColor(steelMid); pm.fillRectangle(tx - 2, ty - 2, 4, 4);
        }
        pm.setColor(out);      pm.fillCircle(cx, cy, 12);
        pm.setColor(steelHi);  pm.fillCircle(cx, cy, 10);
        pm.setColor(steelDk);  pm.fillCircle(cx, cy, 9);
        // Pixel skull dome + jaw
        pm.setColor(Color.valueOf("EAEFF5"));
        pm.fillRectangle(cx - 6, cy - 6, 12, 9);
        pm.fillRectangle(cx - 4, cy + 3, 8, 4);
        pm.setColor(out);
        pm.fillRectangle(cx - 5, cy - 3, 4, 4);
        pm.fillRectangle(cx + 1, cy - 3, 4, 4);
        pm.fillRectangle(cx - 1, cy + 1, 2, 2);
        pm.fillRectangle(cx - 2, cy + 5, 1, 2);
        pm.fillRectangle(cx + 1, cy + 5, 1, 2);
        // Glowing crimson X-eyes
        pm.setColor(redMid);
        pm.drawPixel(cx - 4, cy - 2); pm.drawPixel(cx - 2, cy - 2); pm.drawPixel(cx - 3, cy - 1);
        pm.drawPixel(cx - 4, cy);     pm.drawPixel(cx - 2, cy);
        pm.drawPixel(cx + 2, cy - 2); pm.drawPixel(cx + 4, cy - 2); pm.drawPixel(cx + 3, cy - 1);
        pm.drawPixel(cx + 2, cy);     pm.drawPixel(cx + 4, cy);
        return pm;
    }

    public static Pixmap buildGameOverBannerSprite() {
        // 280x44 chunky crimson GAME OVER text flanked by twin glowing warning triangles
        int w = 280, h = 44;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);

        // Twin red warning triangles on left (x=22) & right (x=258)
        for (int tx : new int[]{ 24, 256 }) {
            pm.setColor(out);
            pm.fillTriangle(tx, 5, tx - 18, 38, tx + 18, 38);
            pm.setColor(Color.valueOf("E8321C"));
            pm.fillTriangle(tx, 9, tx - 14, 35, tx + 14, 35);
            pm.setColor(Color.valueOf("2E0D10"));
            pm.fillTriangle(tx, 14, tx - 9, 32, tx + 9, 32);
            pm.setColor(Color.valueOf("FF6B52"));
            pm.fillRectangle(tx - 1, 18, 3, 8);
            pm.fillRectangle(tx - 1, 28, 3, 3);
        }

        // Chunky 3D crimson GAME OVER lettering
        drawCountdownText(pm, "GAME OVER", 3, false,
                Color.valueOf("FF8A75"), Color.valueOf("E8321C"), Color.valueOf("B81D13"),
                Color.valueOf("590C0C"), out);
        return pm;
    }

    public static Pixmap buildDebriefIconSprite(int iconType) {
        // 16x16 crisp pixel icons (0: Restart Loop Arrow, 1: Upgrade Shop Cart)
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        Color out = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        if (iconType == 0) {
            // Circular restart arrow
            pm.setColor(out);
            pm.fillCircle(8, 8, 7);
            pm.setColor(Color.WHITE);
            pm.fillCircle(8, 8, 5);
            pm.setColor(out);
            pm.fillCircle(8, 8, 3);
            // Break ring on top-right & stamp arrowhead
            pm.setBlending(Pixmap.Blending.None);
            pm.setColor(0, 0, 0, 0);
            pm.fillRectangle(9, 1, 6, 6);
            pm.setBlending(Pixmap.Blending.SourceOver);
            pm.setColor(out);
            pm.fillTriangle(8, 1, 15, 4, 9, 8);
            pm.setColor(Color.WHITE);
            pm.fillTriangle(9, 2, 13, 4, 9, 6);
        } else {
            // Industrial shopping cart
            pm.setColor(out);
            pm.fillRectangle(1, 2, 4, 3);
            pm.fillRectangle(3, 4, 12, 7);
            pm.fillRectangle(5, 11, 8, 4);
            pm.setColor(Color.valueOf("FFF5B8"));
            pm.fillRectangle(2, 3, 2, 1);
            pm.fillRectangle(4, 5, 10, 5);
            pm.setColor(Color.valueOf("D98212"));
            pm.fillRectangle(6, 6, 2, 3); pm.fillRectangle(10, 6, 2, 3);
            pm.setColor(Color.WHITE);
            pm.fillRectangle(5, 12, 2, 2); pm.fillRectangle(11, 12, 2, 2);
        }
        return pm;
    }

    public static Pixmap buildVictoryPanelSprite() {
        // 330x240 logical industrial victory console (drawn 2x = 660x480 with strict 2x2 pixel blocks)
        int w = 330, h = 240;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out      = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        Color steelHi  = Color.valueOf("95A5BA");
        Color steelMid = Color.valueOf("505C6E");
        Color steelDk  = Color.valueOf("2A3240");
        Color bayBg    = Color.valueOf("0E1520");
        Color deckBg   = Color.valueOf("0B111A");
        Color amberHi  = Color.valueOf("FFF5B8");
        Color amberMid = Color.valueOf("FFA818");
        Color amberDk  = Color.valueOf("C4540A");
        Color goldHi   = Color.valueOf("FFF6B0");
        Color goldMid  = Color.valueOf("FBC531");
        Color goldDk   = Color.valueOf("B86E08");

        // 1. Twin top golden celebration beacons (left x=34, right x=296)
        for (int bx : new int[]{ 34, 296 }) {
            pm.setColor(out);      pm.fillRectangle(bx - 10, 14, 20, 7); pm.fillRectangle(bx - 7, 6, 14, 12); pm.fillRectangle(bx - 5, 4, 10, 4);
            pm.setColor(amberDk);  pm.fillRectangle(bx - 6, 8, 12, 7);
            pm.setColor(amberMid); pm.fillRectangle(bx - 5, 6, 10, 8);
            pm.setColor(amberHi);  pm.fillRectangle(bx - 3, 7, 4, 4);
            pm.setColor(Color.WHITE); pm.fillRectangle(bx - 2, 7, 2, 2);
            pm.setColor(steelMid); pm.fillRectangle(bx - 9, 15, 18, 4);
            pm.setColor(steelHi);  pm.fillRectangle(bx - 9, 15, 18, 1);
        }

        // 2. Main chamfered heavy steel chassis (x=4..326, y=18..236)
        int px = 4, py = 18, pw = 322, ph = 218;
        pm.setColor(out);
        pm.fillRectangle(px + 8, py, pw - 16, ph);
        pm.fillRectangle(px, py + 8, pw, ph - 16);
        pm.fillRectangle(px + 4, py + 4, pw - 8, ph - 8);

        pm.setColor(steelMid);
        pm.fillRectangle(px + 8, py + 2, pw - 16, ph - 4);
        pm.fillRectangle(px + 2, py + 8, pw - 4, ph - 16);
        pm.fillRectangle(px + 4, py + 4, pw - 8, ph - 8);

        // Beveled frame ridges
        pm.setColor(steelHi);
        pm.fillRectangle(px + 10, py + 2, pw - 20, 2);
        pm.fillRectangle(px + 2, py + 10, 2, ph - 20);
        pm.setColor(steelDk);
        pm.fillRectangle(px + 10, py + ph - 4, pw - 20, 2);
        pm.fillRectangle(px + pw - 4, py + 10, 2, ph - 20);

        // Side vertical amber accent ribs flanking the middle chassis
        for (int sx : new int[]{ 6, 320 }) {
            pm.setColor(out);      pm.fillRectangle(sx, 50, 4, 42);
            pm.setColor(amberMid); pm.fillRectangle(sx + 1, 51, 2, 40);
            pm.setColor(amberHi);  pm.fillRectangle(sx + 1, 52, 1, 14);
        }

        // 3. Top flanking hazard strips + dark Facility Name header bay
        pm.setColor(out);
        pm.fillRectangle(18, 22, 294, 14);
        for (int y = 23; y < 35; y++) {
            for (int x = 19; x < 311; x++) {
                if (x < 62 || x > 268) {
                    int band = ((x + y) / 7) % 2;
                    pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                    pm.drawPixel(x, y);
                } else {
                    pm.setColor(bayBg);
                    pm.drawPixel(x, y);
                }
            }
        }
        pm.setColor(out);
        pm.fillRectangle(62, 22, 2, 14);
        pm.fillRectangle(266, 22, 2, 14);

        // 4. Recessed COMPLETE! display bay with subtle emerald victory wash
        pm.setColor(out);   pm.fillRectangle(16, 37, 298, 33);
        pm.setColor(bayBg); pm.fillRectangle(18, 39, 294, 29);
        pm.setColor(new Color(0.12f, 0.86f, 0.44f, 0.12f));
        pm.fillRectangle(18, 39, 294, 29);

        // 5. Recessed 4-Column Shift Stats Deck (x=16..314, y=73..107)
        pm.setColor(out);    pm.fillRectangle(16, 73, 298, 34);
        pm.setColor(deckBg); pm.fillRectangle(18, 75, 294, 30);
        pm.setColor(Color.valueOf("1E2D3D"));
        pm.fillRectangle(18, 75, 294, 1);
        for (int divX : new int[]{ 91, 165, 239 }) {
            pm.setColor(Color.valueOf("2A3B4D"));
            pm.fillRectangle(divX, 79, 1, 22);
            pm.setColor(Color.valueOf("506982"));
            pm.fillRectangle(divX, 82, 1, 16);
        }

        // 6. Recessed Cyan-Trimmed Upgrade Status Banner (x=16..314, y=110..133)
        pm.setColor(out);                     pm.fillRectangle(16, 110, 298, 23);
        pm.setColor(Color.valueOf("1A5E63")); pm.fillRectangle(17, 111, 296, 21);
        pm.setColor(Color.valueOf("0A1A24")); pm.fillRectangle(18, 112, 294, 19);
        pm.setColor(Color.valueOf("2AD4C8")); pm.fillRectangle(20, 112, 290, 1);

        // 7. Recessed 2x3 Action Button Deck + Bottom Hazard Bumper
        pm.setColor(out);     pm.fillRectangle(16, 137, 298, 86);
        pm.setColor(steelDk); pm.fillRectangle(18, 139, 294, 82);
        pm.setColor(out);     pm.fillRectangle(22, 226, 286, 8);
        for (int y = 227; y < 233; y++) {
            for (int x = 23; x < 307; x++) {
                int band = ((x + y) / 7) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                pm.drawPixel(x, y);
            }
        }

        // 8. 4 Glowing Amber Corner Pods + Steel Frame Rivets
        for (int[] pod : new int[][]{{10, 22}, {310, 22}, {10, 226}, {310, 226}}) {
            pm.setColor(out);      pm.fillRectangle(pod[0] - 1, pod[1] - 1, 12, 6);
            pm.setColor(amberMid); pm.fillRectangle(pod[0], pod[1], 10, 4);
            pm.setColor(amberHi);  pm.fillRectangle(pod[0] + 1, pod[1], 6, 2);
        }
        for (int[] rv : new int[][]{{10, 108}, {316, 108}, {10, 152}, {316, 152}, {10, 206}, {316, 206}}) {
            pm.setColor(out);     pm.fillRectangle(rv[0], rv[1], 4, 4);
            pm.setColor(steelHi); pm.fillRectangle(rv[0], rv[1], 2, 2);
        }

        // 9. Top-Center Industrial Gear + Golden Trophy Medallion
        int cx = 165, cy = 14;
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0);
            int tx = cx + (int) Math.round(Math.cos(ang) * 12.0);
            int ty = cy + (int) Math.round(Math.sin(ang) * 12.0);
            pm.setColor(out);      pm.fillRectangle(tx - 3, ty - 3, 6, 6);
            pm.setColor(steelMid); pm.fillRectangle(tx - 2, ty - 2, 4, 4);
        }
        pm.setColor(out);      pm.fillCircle(cx, cy, 12);
        pm.setColor(steelHi);  pm.fillCircle(cx, cy, 10);
        pm.setColor(steelDk);  pm.fillCircle(cx, cy, 9);

        // Golden trophy cup handles, bowl, stem & pedestal
        pm.setColor(out);
        pm.fillRectangle(cx - 8, cy - 6, 16, 6);
        pm.fillRectangle(cx - 6, cy - 8, 12, 11);
        pm.fillRectangle(cx - 3, cy + 2, 6, 4);
        pm.fillRectangle(cx - 5, cy + 5, 10, 4);
        // Handles
        pm.setColor(goldDk);
        pm.fillRectangle(cx - 7, cy - 5, 2, 4); pm.fillRectangle(cx + 5, cy - 5, 2, 4);
        // Cup bowl + highlight
        pm.setColor(goldMid);
        pm.fillRectangle(cx - 5, cy - 7, 10, 7);
        pm.fillRectangle(cx - 4, cy, 8, 2);
        pm.setColor(goldHi);
        pm.fillRectangle(cx - 5, cy - 7, 10, 2);
        pm.fillRectangle(cx - 4, cy - 5, 3, 5);
        pm.setColor(goldDk);
        pm.fillRectangle(cx + 2, cy - 5, 3, 5);
        // Stem & pedestal
        pm.setColor(goldMid); pm.fillRectangle(cx - 2, cy + 2, 4, 4);
        pm.setColor(goldDk);  pm.fillRectangle(cx - 4, cy + 6, 8, 2);
        pm.setColor(goldHi);  pm.fillRectangle(cx - 4, cy + 6, 8, 1);
        return pm;
    }

    public static Pixmap buildVictoryBannerSprite() {
        // 280x44 chunky emerald COMPLETE! banner flanked by twin golden stars
        int w = 280, h = 44;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out     = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        Color starHi  = Color.valueOf("FFF6B0");
        Color starMid = Color.valueOf("FBC531");
        Color starDk  = Color.valueOf("D97B12");

        // Twin golden 5-point pixel stars on left (x=24) & right (x=256)
        for (int sx : new int[]{ 24, 256 }) {
            int sy = 22;
            pm.setColor(out);
            pm.fillTriangle(sx, sy - 13, sx - 5, sy + 2, sx + 5, sy + 2);
            pm.fillTriangle(sx - 13, sy - 3, sx + 13, sy - 3, sx, sy + 7);
            pm.fillTriangle(sx - 9, sy + 12, sx, sy - 2, sx + 4, sy + 5);
            pm.fillTriangle(sx + 9, sy + 12, sx, sy - 2, sx - 4, sy + 5);

            pm.setColor(starMid);
            pm.fillTriangle(sx, sy - 10, sx - 3, sy + 1, sx + 3, sy + 1);
            pm.fillTriangle(sx - 10, sy - 2, sx + 10, sy - 2, sx, sy + 5);
            pm.fillTriangle(sx - 7, sy + 9, sx, sy - 1, sx + 2, sy + 4);
            pm.fillTriangle(sx + 7, sy + 9, sx, sy - 1, sx - 2, sy + 4);

            pm.setColor(starHi); pm.fillRectangle(sx - 2, sy - 5, 3, 4);
            pm.setColor(starDk); pm.fillRectangle(sx, sy + 2, 3, 2);
        }

        // Chunky 3D emerald-green COMPLETE! lettering
        drawCountdownText(pm, "COMPLETE!", 3, false,
                Color.valueOf("C4FFBA"), Color.valueOf("38E868"), Color.valueOf("15A847"),
                Color.valueOf("0A4F26"), out);
        return pm;
    }

    public static Pixmap buildStageBannerPlateSprite() {
        // 270x84 logical industrial steel hatch nameplate (drawn 2x = 540x168 with crisp nearest-neighbor pixels)
        int w = 270, h = 84;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out      = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        Color steelHi  = Color.valueOf("8D9CB0");
        Color steelMid = Color.valueOf("505C6E");
        Color steelDk  = Color.valueOf("2C3442");
        Color bayBg    = Color.valueOf("131B26");
        Color amberHi  = Color.valueOf("FFF2A6");
        Color amberMid = Color.valueOf("FFA818");
        Color amberDk  = Color.valueOf("C4540A");

        // 1. Industrial gear peeking out behind the top center
        int gCx = 135, gCy = 18;
        for (int i = 0; i < 9; i++) {
            double ang = Math.toRadians(-168.0 + i * 19.5);
            int tx = gCx + (int) Math.round(Math.cos(ang) * 15.5);
            int ty = gCy + (int) Math.round(Math.sin(ang) * 15.5);
            pm.setColor(out);      pm.fillRectangle(tx - 3, ty - 3, 6, 6);
            pm.setColor(steelMid); pm.fillRectangle(tx - 2, ty - 2, 4, 4);
            pm.setColor(steelHi);  pm.fillRectangle(tx - 2, ty - 2, 4, 1);
        }
        pm.setColor(out);      pm.fillCircle(gCx, gCy, 14);
        pm.setColor(steelMid); pm.fillCircle(gCx, gCy, 12);
        pm.setColor(steelHi);  pm.fillCircle(gCx, gCy - 1, 10);
        pm.setColor(steelDk);  pm.fillCircle(gCx, gCy + 1, 9);
        pm.setColor(out);      pm.fillCircle(gCx, gCy, 5);

        // 2. Twin top warning lamp domes mounted on left & right of top rail
        for (int lx : new int[]{ 57, 213 }) {
            pm.setColor(out);      pm.fillRectangle(lx - 8, 9, 16, 7);  pm.fillRectangle(lx - 6, 7, 12, 9);
            pm.setColor(amberDk);  pm.fillRectangle(lx - 6, 10, 12, 4);
            pm.setColor(amberMid); pm.fillRectangle(lx - 5, 8, 10, 5);
            pm.setColor(amberHi);  pm.fillRectangle(lx - 3, 9, 6, 2);
            pm.setColor(steelDk);  pm.fillRectangle(lx - 7, 13, 14, 2);
        }

        // 3. Heavy left & right side hatch clamps gripping the shutter seam
        for (int cx : new int[]{ 4, 254 }) {
            pm.setColor(out);      pm.fillRectangle(cx, 28, 12, 34);
            pm.setColor(steelMid); pm.fillRectangle(cx + 1, 29, 10, 32);
            pm.setColor(steelHi);  pm.fillRectangle(cx + 1, 29, 10, 3);
            pm.setColor(steelDk);  pm.fillRectangle(cx + 1, 57, 10, 4);
            // Clamp bolts
            pm.setColor(out);     pm.fillRectangle(cx + 4, 34, 4, 4); pm.fillRectangle(cx + 4, 52, 4, 4);
            pm.setColor(steelHi); pm.fillRectangle(cx + 4, 34, 2, 2); pm.fillRectangle(cx + 4, 52, 2, 2);
        }

        // 4. Main chamfered heavy steel plate chassis (x=12..258, y=14..78)
        int bx = 12, by = 14, bw = 246, bh = 64;
        pm.setColor(out);
        pm.fillRectangle(bx + 6, by, bw - 12, bh);
        pm.fillRectangle(bx, by + 6, bw, bh - 12);
        pm.fillRectangle(bx + 3, by + 3, bw - 6, bh - 6);

        pm.setColor(steelMid);
        pm.fillRectangle(bx + 6, by + 2, bw - 12, bh - 4);
        pm.fillRectangle(bx + 2, by + 6, bw - 4, bh - 12);
        pm.fillRectangle(bx + 4, by + 4, bw - 8, bh - 8);

        // Top & bottom metallic bevel ridges
        pm.setColor(steelHi);
        pm.fillRectangle(bx + 8, by + 2, bw - 16, 2);
        pm.fillRectangle(bx + 2, by + 8, 2, bh - 16);
        pm.setColor(steelDk);
        pm.fillRectangle(bx + 8, by + bh - 4, bw - 16, 2);
        pm.fillRectangle(bx + bw - 4, by + 8, 2, bh - 16);

        // 4 glowing amber corner status pods
        for (int[] pod : new int[][]{{18, 17}, {244, 17}, {18, 70}, {244, 70}}) {
            pm.setColor(out);      pm.fillRectangle(pod[0] - 1, pod[1] - 1, 10, 6);
            pm.setColor(amberMid); pm.fillRectangle(pod[0], pod[1], 8, 4);
            pm.setColor(amberHi);  pm.fillRectangle(pod[0] + 1, pod[1], 6, 2);
        }

        // 5. Recessed dark display bay for the facility title (x=26..244, y=22..53)
        pm.setColor(out);   pm.fillRectangle(25, 21, 220, 33);
        pm.setColor(bayBg); pm.fillRectangle(27, 23, 216, 29);
        // Subtle brushed diagonal sheen panels inside display bay
        pm.setColor(new Color(1f, 1f, 1f, 0.045f));
        for (int sx = 34; sx < 228; sx += 34) {
            pm.fillRectangle(sx, 24, 12, 27);
        }
        pm.setColor(Color.valueOf("233042"));
        pm.fillRectangle(27, 23, 216, 1);

        // 6. Lower flanking hazard stripes beside the bolted subtitle plate
        pm.setColor(out);
        pm.fillRectangle(25, 56, 25, 16);
        pm.fillRectangle(220, 56, 25, 16);
        for (int y = 57; y < 71; y++) {
            for (int x = 26; x < 49; x++) {
                int band = ((x + y) / 6) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                pm.drawPixel(x, y);
            }
            for (int x = 221; x < 244; x++) {
                int band = ((x + y) / 6) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                pm.drawPixel(x, y);
            }
        }

        // 7. Bolted metallic subtitle nameplate for Quota & Time Limit (x=51..219, y=55..73)
        pm.setColor(out);      pm.fillRectangle(51, 55, 168, 19);
        pm.setColor(steelHi);  pm.fillRectangle(52, 56, 166, 17);
        pm.setColor(steelDk);  pm.fillRectangle(53, 57, 164, 15);
        pm.setColor(bayBg);    pm.fillRectangle(54, 58, 162, 13);
        for (int[] rv : new int[][]{{55, 59}, {213, 59}, {55, 68}, {213, 68}}) {
            pm.setColor(steelHi); pm.fillRectangle(rv[0], rv[1], 2, 2);
        }
        return pm;
    }

    public static Pixmap buildCountdownSprite(int step) {
        // Strict 2x2 pixel-art banners inspired by Classic (3), Neon Cyan (2), Kinetic Red (1), & Explosion (GO!)
        Color out = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        if (step == 0) {
            // 260x140 Explosive GO! (Starburst rays + cartoon explosion cloud + speed streaks + tilted chunky GO!)
            int w = 260, h = 140;
            Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);

            // 1. Outermost jagged golden starburst spikes
            int[][] spikes = {
                    {130, 4}, {182, 12}, {234, 24}, {254, 68}, {238, 114},
                    {184, 132}, {130, 136}, {76, 132}, {22, 114}, {6, 68}, {26, 24}, {78, 12}
            };
            for (int i = 0; i < spikes.length; i++) {
                int[] p = spikes[i];
                int ox = (i % 2 == 0) ? 18 : 12;
                int oy = (i % 2 == 0) ? 14 : 10;
                pm.setColor(out);
                pm.fillTriangle(130 - ox, 70, 130 + ox, 70, p[0], p[1]);
                pm.fillTriangle(130, 70 - oy, 130, 70 + oy, p[0], p[1]);
                pm.setColor(Color.valueOf("FF7B00"));
                pm.fillTriangle(130 - ox + 4, 70, 130 + ox - 4, 70, (p[0] * 9 + 130) / 10, (p[1] * 9 + 70) / 10);
                pm.setColor(Color.valueOf("FFD633"));
                pm.fillTriangle(130 - 6, 70, 130 + 6, 70, (p[0] * 7 + 390) / 10, (p[1] * 7 + 210) / 10);
            }

            // 2. Billowing cartoon smoke & fiery blast cloud lobes
            int[][] puffs = {
                    {68, 52, 30}, {112, 36, 32}, {158, 38, 30}, {196, 56, 28},
                    {190, 92, 28}, {148, 104, 30}, {102, 102, 30}, {64, 88, 28}
            };
            pm.setColor(out);
            for (int[] c : puffs) pm.fillCircle(c[0], c[1], c[2] + 4);
            pm.setColor(Color.valueOf("5C5366"));
            for (int[] c : puffs) pm.fillCircle(c[0], c[1], c[2]);
            pm.setColor(Color.valueOf("8A8296"));
            for (int[] c : puffs) pm.fillCircle(c[0] - 2, c[1] - 4, Math.max(8, c[2] - 6));

            // Hot orange-yellow blast core
            pm.setColor(Color.valueOf("E84118")); pm.fillCircle(130, 70, 44); pm.fillCircle(86, 72, 28); pm.fillCircle(174, 72, 28);
            pm.setColor(Color.valueOf("FF9F1A")); pm.fillCircle(130, 70, 34); pm.fillCircle(94, 70, 22); pm.fillCircle(166, 70, 22);
            pm.setColor(Color.valueOf("FFF3A1")); pm.fillCircle(130, 70, 22);

            // 3. Punchy horizontal speed-streak flashes flanking GO!
            pm.setColor(Color.valueOf("FFF9C4"));
            pm.fillRectangle(10, 56, 36, 4); pm.fillRectangle(214, 54, 38, 4);
            pm.fillRectangle(16, 82, 30, 4); pm.fillRectangle(216, 80, 34, 4);
            pm.setColor(Color.valueOf("38FF9C"));
            pm.fillRectangle(22, 68, 28, 4); pm.fillRectangle(210, 66, 32, 4);

            // 4. Massive slanted gold-white 3D GO!
            drawCountdownText(pm, "GO!", 8, true,
                    Color.valueOf("FFFCE0"), Color.valueOf("FFD426"), Color.valueOf("F07B16"),
                    Color.valueOf("8A260C"), out);
            return pm;
        }

        // 220x120 Escalating Steel Industrial Plates for 3, 2, 1
        int w = 220, h = 120;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        int bx = 26, by = 14, bw = 168, bh = 92;

        // Style-specific outer energy/accent flair
        if (step == 3) {
            // Classic yellow punch ticks popping off both sides
            for (int side = -1; side <= 1; side += 2) {
                int sx = (side < 0) ? 14 : (w - 14);
                for (int k = -1; k <= 1; k++) {
                    int y0 = 60 + k * 20;
                    int xOut = sx + side * (k == 0 ? 10 : 8);
                    int yOut = y0 + k * 8;
                    pm.setColor(out);
                    pm.fillTriangle(sx, y0 - 5, sx, y0 + 5, xOut, yOut);
                    pm.setColor(Color.valueOf("FFD426"));
                    pm.fillTriangle(sx, y0 - 3, sx, y0 + 3, xOut - side * 2, yOut);
                }
            }
        } else if (step == 2) {
            // Glowing electric cyan outer aura
            pm.setColor(new Color(0.10f, 0.85f, 1.0f, 0.34f));
            pm.fillRectangle(bx - 10, by - 8, bw + 20, bh + 16);
            pm.setColor(new Color(0.35f, 0.96f, 1.0f, 0.62f));
            pm.fillRectangle(bx - 6, by - 4, bw + 12, bh + 8);
        } else {
            // Crimson urgency halo
            pm.setColor(new Color(1.0f, 0.22f, 0.10f, 0.32f));
            pm.fillRectangle(bx - 8, by - 6, bw + 16, bh + 12);
        }

        // Chamfered heavy steel plate chassis
        pm.setColor(out);
        pm.fillRectangle(bx + 8, by, bw - 16, bh);
        pm.fillRectangle(bx, by + 8, bw, bh - 16);
        pm.fillRectangle(bx + 4, by + 4, bw - 8, bh - 8);

        Color frameCol = (step == 2) ? Color.valueOf("3A7CA5") : Color.valueOf("505C6E");
        Color frameHi  = (step == 2) ? Color.valueOf("66F0FF") : Color.valueOf("8292A6");
        Color innerBg  = (step == 2) ? Color.valueOf("14293D") : (step == 1 ? Color.valueOf("261820") : Color.valueOf("1D2432"));

        pm.setColor(frameCol);
        pm.fillRectangle(bx + 8, by + 4, bw - 16, bh - 8);
        pm.fillRectangle(bx + 4, by + 8, bw - 8, bh - 16);
        pm.setColor(frameHi);
        pm.fillRectangle(bx + 10, by + 4, bw - 20, 4);

        // Recessed inner screen bay
        pm.setColor(out);      pm.fillRectangle(bx + 12, by + 12, bw - 24, bh - 24);
        pm.setColor(innerBg);  pm.fillRectangle(bx + 14, by + 14, bw - 28, bh - 28);

        // Diagonal subtle panel scan sheen inside bay
        pm.setColor(new Color(1f, 1f, 1f, 0.06f));
        for (int s = 0; s < 5; s++) {
            int sx = bx + 20 + s * 30;
            pm.fillRectangle(sx, by + 16, 10, bh - 32);
        }

        if (step == 3) {
            // Top & bottom yellow/black hazard stripes
            for (int x = bx + 14; x < bx + bw - 14; x += 2) {
                for (int y = by + 4; y < by + 12; y += 2) {
                    int band = ((x + y) / 10) % 2;
                    pm.setColor(band == 0 ? Color.valueOf("F5C21B") : Color.valueOf("1B2028"));
                    pm.fillRectangle(x, y, 2, 2);
                    pm.fillRectangle(x, by + bh - 12 + (y - (by + 4)), 2, 2);
                }
            }
            drawCountdownText(pm, "3", 8, false,
                    Color.valueOf("FFF5A8"), Color.valueOf("FBC531"), Color.valueOf("E67E22"),
                    Color.valueOf("7A2E08"), out);
        } else if (step == 2) {
            // Glowing neon cyan side capacitor bars & inner ring
            pm.setColor(Color.valueOf("24E8FF"));
            pm.fillRectangle(bx + 4, by + 24, 6, bh - 48);
            pm.fillRectangle(bx + bw - 10, by + 24, 6, bh - 48);
            pm.drawRectangle(bx + 14, by + 14, bw - 28, bh - 28);
            pm.setColor(Color.valueOf("C7FFFF"));
            pm.fillRectangle(bx + 6, by + 28, 2, bh - 56);
            pm.fillRectangle(bx + bw - 8, by + 28, 2, bh - 56);
            drawCountdownText(pm, "2", 8, false,
                    Color.valueOf("E8FFFF"), Color.valueOf("4CF2FF"), Color.valueOf("00A8FF"),
                    Color.valueOf("0D4C8A"), out);
        } else {
            // Fiery crimson corner trim & hot diagonal speed-slash streaks
            pm.setColor(Color.valueOf("E84118"));
            pm.fillRectangle(bx + 12, by + 4, 38, 6);  pm.fillRectangle(bx + bw - 50, by + 4, 38, 6);
            pm.fillRectangle(bx + 12, by + bh - 10, 38, 6); pm.fillRectangle(bx + bw - 50, by + bh - 10, 38, 6);
            // Kinetic flame slash lines across left & right corners
            for (int d = 0; d < 46; d += 2) {
                pm.setColor(Color.valueOf("FF4D1A"));
                pm.fillRectangle(bx - 4 + d, by + bh - 18 - d, 10, 6);
                pm.fillRectangle(bx + bw - 48 + d, by + 56 - d, 10, 6);
                pm.setColor(Color.valueOf("FFE066"));
                pm.fillRectangle(bx - 2 + d, by + bh - 16 - d, 4, 2);
                pm.fillRectangle(bx + bw - 46 + d, by + 58 - d, 4, 2);
            }
            drawCountdownText(pm, "1", 8, false,
                    Color.valueOf("FFF0A6"), Color.valueOf("FF9F1A"), Color.valueOf("E84118"),
                    Color.valueOf("6B120C"), out);
        }

        // Corner industrial rivets
        for (int[] rv : new int[][]{{bx + 8, by + 14}, {bx + bw - 12, by + 14}, {bx + 8, by + bh - 18}, {bx + bw - 12, by + bh - 18}}) {
            pm.setColor(out); pm.fillRectangle(rv[0], rv[1], 4, 4);
            pm.setColor(Color.valueOf("DCE4EC")); pm.fillRectangle(rv[0], rv[1], 2, 2);
        }
        return pm;
    }

    private static void drawCountdownText(Pixmap pm, String text, int scale, boolean italic,
                                          Color topCol, Color midCol, Color botCol, Color depthCol, Color outCol) {
        int totalW = 0;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            totalW += (g[0].length() + 1) * scale;
        }
        totalW -= scale;
        int startX = (pm.getWidth() - totalW) / 2;
        int topY = (pm.getHeight() - 8 * scale) / 2 - 2;

        // Pass 1: Heavy warm-charcoal outline & drop shadow
        int cx = startX;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            for (int r = 0; r < g.length; r++) {
                int slant = italic ? ((7 - r) * 2) : 0;
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        pm.setColor(outCol);
                        pm.fillRectangle(cx + c * scale + slant - 4, topY + r * scale - 4, scale + 8, scale + 12);
                    }
                }
            }
            cx += (g[0].length() + 1) * scale;
        }
        // Pass 2: Chunky 3D metallic depth
        cx = startX;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            for (int r = 0; r < g.length; r++) {
                int slant = italic ? ((7 - r) * 2) : 0;
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        pm.setColor(depthCol);
                        pm.fillRectangle(cx + c * scale + slant, topY + r * scale + 6, scale, scale);
                    }
                }
            }
            cx += (g[0].length() + 1) * scale;
        }
        // Pass 3: 3-band vibrant beveled face
        cx = startX;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            for (int r = 0; r < g.length; r++) {
                int slant = italic ? ((7 - r) * 2) : 0;
                Color col = (r <= 1) ? topCol : (r <= 4 ? midCol : botCol);
                pm.setColor(col);
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        pm.fillRectangle(cx + c * scale + slant, topY + r * scale, scale, scale);
                    }
                }
            }
            cx += (g[0].length() + 1) * scale;
        }
    }

    public static Pixmap buildUiPanelFillSprite() {
        // 48x48 9-patch (2x2 pixel blocks, 12px split) clean beveled panel interior
        Pixmap pm = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        pm.setColor(new Color(0.86f, 0.86f, 0.86f, 1f));
        pm.fillRectangle(6, 2, 36, 44);
        pm.fillRectangle(2, 6, 44, 36);
        pm.fillRectangle(4, 4, 40, 40);
        // Clean 2px top highlight & bottom bevel
        pm.setColor(Color.WHITE);
        pm.fillRectangle(6, 2, 36, 2);
        pm.setColor(new Color(0.68f, 0.68f, 0.68f, 1f));
        pm.fillRectangle(6, 44, 36, 2);
        return pm;
    }

    public static Pixmap buildUiPanelBorderSprite() {
        // 48x48 9-patch (2x2 pixel blocks, 12px split) crisp stepped pixel border
        Pixmap pm = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        Color dark = new Color(0.08f, 0.06f, 0.09f, 0.95f);
        // Outer 2x2 pixel contour
        pm.setColor(dark);
        pm.fillRectangle(6, 0, 36, 2);  pm.fillRectangle(6, 46, 36, 2);
        pm.fillRectangle(0, 6, 2, 36);  pm.fillRectangle(46, 6, 2, 36);
        pm.fillRectangle(2, 4, 2, 2);   pm.fillRectangle(4, 2, 2, 2);
        pm.fillRectangle(42, 2, 2, 2);  pm.fillRectangle(44, 4, 2, 2);
        pm.fillRectangle(2, 42, 2, 2);  pm.fillRectangle(4, 44, 2, 2);
        pm.fillRectangle(42, 44, 2, 2); pm.fillRectangle(44, 42, 2, 2);

        // Tintable crisp 2x2 inner pixel border
        pm.setColor(Color.WHITE);
        pm.fillRectangle(6, 2, 36, 2);  pm.fillRectangle(6, 44, 36, 2);
        pm.fillRectangle(2, 6, 2, 36);  pm.fillRectangle(44, 6, 2, 36);
        pm.fillRectangle(4, 4, 2, 2);   pm.fillRectangle(42, 4, 2, 2);
        pm.fillRectangle(4, 42, 2, 2);  pm.fillRectangle(42, 42, 2, 2);
        return pm;
    }

    public static Pixmap buildUiHudPanelSprite() {
        // 48x48 9-patch (2x2 pixel blocks, 12px split) clean metallic HUD plate
        Pixmap pm = buildUiPanelFillSprite();
        pm.setColor(new Color(0.96f, 0.96f, 0.98f, 1f));
        pm.fillRectangle(6, 2, 36, 2);
        pm.fillRectangle(2, 6, 2, 36);
        pm.setColor(new Color(0.62f, 0.62f, 0.66f, 1f));
        pm.fillRectangle(6, 44, 36, 2);
        pm.fillRectangle(44, 6, 2, 36);
        return pm;
    }

    public static Pixmap buildUiButtonSprite(boolean hovered) {
        // 48x48 9-patch (2x2 pixel blocks, 12px split) chunky 16-bit arcade button
        Pixmap pm = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        Color out = new Color(0.08f, 0.06f, 0.09f, 1f);
        Color hi  = hovered ? Color.WHITE : new Color(0.98f, 0.98f, 0.98f, 1f);
        Color mid = hovered ? new Color(0.95f, 0.95f, 0.95f, 1f) : new Color(0.84f, 0.84f, 0.84f, 1f);
        Color sh  = hovered ? new Color(0.72f, 0.72f, 0.72f, 1f) : new Color(0.56f, 0.56f, 0.56f, 1f);

        pm.setColor(out);
        pm.fillRectangle(4, 0, 40, 48);
        pm.fillRectangle(0, 4, 48, 40);
        pm.fillRectangle(2, 2, 44, 44);

        pm.setColor(mid);
        pm.fillRectangle(4, 4, 40, 38);

        pm.setColor(hi);
        pm.fillRectangle(4, 4, 40, 4);
        pm.fillRectangle(4, 4, 4, 36);

        pm.setColor(sh);
        pm.fillRectangle(4, hovered ? 40 : 38, 40, hovered ? 4 : 6);
        pm.fillRectangle(40, 6, 4, 36);
        return pm;
    }

    public static Pixmap buildUiBarFrameSprite() {
        // 18x12 9-patch (split 4,4,3,3) recessed pixel progress/health bar slot
        Pixmap pm = new Pixmap(18, 12, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("101418")); pm.fill();
        pm.setColor(Color.valueOf("576574")); pm.drawRectangle(1, 1, 16, 10);
        pm.setColor(Color.valueOf("1B2229")); pm.fillRectangle(2, 2, 14, 8);
        pm.setColor(Color.valueOf("12171C")); pm.fillRectangle(2, 2, 14, 2);
        return pm;
    }

    public static Pixmap buildUiBarFillSprite() {
        // 12x8 9-patch (split 2,2,2,2) glossy white-tintable pixel bar fill
        Pixmap pm = new Pixmap(12, 8, Pixmap.Format.RGBA8888);
        pm.setColor(new Color(0.86f, 0.86f, 0.86f, 1f)); pm.fill();
        pm.setColor(Color.WHITE); pm.fillRectangle(0, 0, 12, 2);
        pm.setColor(new Color(0.62f, 0.62f, 0.62f, 1f)); pm.fillRectangle(0, 6, 12, 2);
        return pm;
    }

    public static Pixmap buildGameLogoSprite() {
        // 256x92 chunky 16-bit industrial arcade game logo (transparent BG, readable on light & dark screens!)
        int w = 256, h = 92;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("14181F");

        // Backing industrial steel emblem plate with hazard corner stripes
        pm.setColor(out);
        pm.fillRectangle(12, 8, 232, 76);
        pm.fillRectangle(8, 12, 240, 68);
        pm.setColor(Color.valueOf("1D2B3E"));
        pm.fillRectangle(14, 10, 228, 72);
        pm.fillRectangle(10, 14, 236, 64);
        // Inner golden steel trim
        pm.setColor(Color.valueOf("F2B818"));
        pm.drawRectangle(14, 12, 228, 68);
        pm.setColor(Color.valueOf("2C425E"));
        pm.fillRectangle(16, 14, 224, 34);
        // Corner rivets
        for (int[] rv : new int[][]{{18,16},{234,16},{18,72},{234,72}}) {
            pm.setColor(out); pm.fillRectangle(rv[0], rv[1], 4, 4);
            pm.setColor(Color.valueOf("9BB3C7")); pm.fillRectangle(rv[0], rv[1], 2, 2);
        }
        // Subtle hazard flank bars beside "SHIFT"
        for (int i = 0; i < 4; i++) {
            Color c = (i % 2 == 0) ? Color.valueOf("F5C21B") : Color.valueOf("181C20");
            pm.setColor(c);
            pm.fillRectangle(22 + i * 8, 57, 7, 10);
            pm.fillRectangle(202 + i * 8, 57, 7, 10);
        }

        // Stamp "SCRAPYARD" (gold metallic bevel, 3x pixel scale)
        drawLogoWord(pm, "SCRAPYARD", 20, 3,
                Color.valueOf("FFF6B0"), Color.valueOf("FBC531"), Color.valueOf("E67E22"),
                Color.valueOf("7A3408"), out);

        // Stamp "SHIFT" (crisp white-cyan chrome bevel, 3x pixel scale)
        drawLogoWord(pm, "SHIFT", 50, 3,
                Color.WHITE, Color.valueOf("DFF9FB"), Color.valueOf("4AC0FF"),
                Color.valueOf("154673"), out);
        return pm;
    }

    private static void drawLogoWord(Pixmap pm, String text, int topY, int scale,
                                     Color topCol, Color midCol, Color botCol, Color depthCol, Color outCol) {
        int totalW = 0;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            totalW += (g[0].length() + 1) * scale;
        }
        totalW -= scale;
        int startX = (pm.getWidth() - totalW) / 2;

        // Pass 1: Heavy pixel outline + 3D extrusion shadow
        int cx = startX;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            for (int r = 0; r < g.length; r++) {
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        int px = cx + c * scale;
                        int py = topY + r * scale;
                        pm.setColor(outCol);
                        pm.fillRectangle(px - 2, py - 2, scale + 4, scale + 7);
                    }
                }
            }
            cx += (g[0].length() + 1) * scale;
        }
        // Pass 2: 3D metallic drop depth
        cx = startX;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            for (int r = 0; r < g.length; r++) {
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        pm.setColor(depthCol);
                        pm.fillRectangle(cx + c * scale, topY + r * scale + 3, scale, scale);
                    }
                }
            }
            cx += (g[0].length() + 1) * scale;
        }
        // Pass 3: 3-band beveled metallic face
        cx = startX;
        for (int i = 0; i < text.length(); i++) {
            String[] g = getBedrockGlyph(text.charAt(i));
            for (int r = 0; r < g.length; r++) {
                Color col = (r <= 1) ? topCol : (r <= 4 ? midCol : botCol);
                pm.setColor(col);
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        pm.fillRectangle(cx + c * scale, topY + r * scale, scale, scale);
                    }
                }
            }
            cx += (g[0].length() + 1) * scale;
        }
    }

    public static BitmapFont loadOrCreatePixelFont(String relativeBase) {
        FileHandle fntFile = Gdx.files.local("src/assets/" + relativeBase + ".fnt");
        FileHandle pngFile = Gdx.files.local("src/assets/" + relativeBase + ".png");
        if (!fntFile.exists() || !pngFile.exists()) {
            FileHandle altFnt = Gdx.files.local("assets/" + relativeBase + ".fnt");
            FileHandle altPng = Gdx.files.local("assets/" + relativeBase + ".png");
            if (altFnt.exists() && altPng.exists()) {
                fntFile = altFnt;
            } else {
                fntFile.parent().mkdirs();
                generateBedrockPixelFontFiles(fntFile, pngFile);
            }
        }
        BitmapFont font = new BitmapFont(fntFile);
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        font.setUseIntegerPositions(true);
        return font;
    }

    private static void generateBedrockPixelFontFiles(FileHandle fntFile, FileHandle pngFile) {
        int atlasW = 256, atlasH = 128, cell = 16;
        Pixmap pm = new Pixmap(atlasW, atlasH, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);

        int[] codepoints = new int[96];
        for (int i = 0; i < 95; i++) codepoints[i] = 32 + i;
        codepoints[95] = 8212; // Em-dash fallback

        StringBuilder sb = new StringBuilder();
        sb.append("info face=\"ScrapyardBedrock\" size=12 bold=0 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=0 aa=1 padding=0,0,0,0 spacing=1,1 outline=0\n");
        sb.append("common lineHeight=13 base=9 scaleW=").append(atlasW).append(" scaleH=").append(atlasH).append(" pages=1 packed=0\n");
        sb.append("page id=0 file=\"").append(pngFile.name()).append("\"\n");
        sb.append("chars count=").append(codepoints.length).append("\n");

        for (int idx = 0; idx < codepoints.length; idx++) {
            int cp = codepoints[idx];
            if (cp == 32) {
                sb.append("char id=32 x=0 y=0 width=0 height=0 xoffset=0 yoffset=0 xadvance=4 page=0 chnl=15\n");
                continue;
            }
            String[] g = getBedrockGlyph((char) cp);
            int col = idx % (atlasW / cell);
            int row = idx / (atlasW / cell);
            int ax = col * cell + 1;
            int ay = row * cell + 1;

            int minR = g.length, maxR = -1, maxW = 0;
            for (int r = 0; r < g.length; r++) {
                maxW = Math.max(maxW, g[r].length());
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        if (r < minR) minR = r;
                        if (r > maxR) maxR = r;
                    }
                }
            }
            if (maxR < minR) {
                sb.append("char id=").append(cp).append(" x=0 y=0 width=0 height=0 xoffset=0 yoffset=0 xadvance=4 page=0 chnl=15\n");
                continue;
            }
            int gh = (maxR - minR) + 1;
            for (int r = minR; r <= maxR; r++) {
                for (int c = 0; c < g[r].length(); c++) {
                    if (g[r].charAt(c) == '#') {
                        pm.drawPixel(ax + c, ay + (r - minR));
                    }
                }
            }
            int yOff = 1 + minR;
            int xAdv = maxW + 1;
            sb.append("char id=").append(cp)
                    .append(" x=").append(ax).append(" y=").append(ay)
                    .append(" width=").append(maxW).append(" height=").append(gh)
                    .append(" xoffset=0 yoffset=").append(yOff)
                    .append(" xadvance=").append(xAdv).append(" page=0 chnl=15\n");
        }

        PixmapIO.writePNG(pngFile, pm);
        pm.dispose();
        fntFile.writeString(sb.toString(), false, "UTF-8");
    }

    private static String[] getBedrockGlyph(char ch) {
        return switch (ch) {
            case 'A' -> new String[]{ ".####.","##..##","##..##","##..##","######","##..##","##..##","##..##" };
            case 'B' -> new String[]{ "#####.","##..##","##..##","#####.","##..##","##..##","##..##","#####." };
            case 'C' -> new String[]{ ".####.","##..##","##....","##....","##....","##....","##..##",".####." };
            case 'D' -> new String[]{ "####..","##.##.","##..##","##..##","##..##","##..##","##.##.","####.." };
            case 'E' -> new String[]{ "######","##....","##....","#####.","##....","##....","##....","######" };
            case 'F' -> new String[]{ "######","##....","##....","#####.","##....","##....","##....","##...." };
            case 'G' -> new String[]{ ".####.","##..##","##....","##....","##.###","##..##","##..##",".####." };
            case 'H' -> new String[]{ "##..##","##..##","##..##","######","##..##","##..##","##..##","##..##" };
            case 'I' -> new String[]{ "####",".##.",".##.",".##.",".##.",".##.",".##.","####" };
            case 'J' -> new String[]{ "..####","....##","....##","....##","....##","##..##","##..##",".####." };
            case 'K' -> new String[]{ "##..##","##..##","##.##.","####..","##.##.","##..##","##..##","##..##" };
            case 'L' -> new String[]{ "##....","##....","##....","##....","##....","##....","##....","######" };
            case 'M' -> new String[]{ "##...##","###.###","#######","##.#.##","##...##","##...##","##...##","##...##" };
            case 'N' -> new String[]{ "##..##","###.##","######","######","##.###","##..##","##..##","##..##" };
            case 'O' -> new String[]{ ".####.","##..##","##..##","##..##","##..##","##..##","##..##",".####." };
            case 'P' -> new String[]{ "#####.","##..##","##..##","##..##","#####.","##....","##....","##...." };
            case 'Q' -> new String[]{ ".####.","##..##","##..##","##..##","##..##","##.###",".####.","....##" };
            case 'R' -> new String[]{ "#####.","##..##","##..##","##..##","#####.","##.##.","##..##","##..##" };
            case 'S' -> new String[]{ ".#####","##....","##....",".####.","....##","....##","##..##",".####." };
            case 'T' -> new String[]{ "######","..##..","..##..","..##..","..##..","..##..","..##..","..##.." };
            case 'U' -> new String[]{ "##..##","##..##","##..##","##..##","##..##","##..##","##..##",".####." };
            case 'V' -> new String[]{ "##..##","##..##","##..##","##..##","##..##",".####.","..##..","..##.." };
            case 'W' -> new String[]{ "##...##","##...##","##...##","##.#.##","#######","###.###","##...##","##...##" };
            case 'X' -> new String[]{ "##..##","##..##",".####.","..##..",".####.","##..##","##..##","##..##" };
            case 'Y' -> new String[]{ "##..##","##..##","##..##",".####.","..##..","..##..","..##..","..##.." };
            case 'Z' -> new String[]{ "######","....##","...##.","..##..",".##...","##....","##....","######" };

            case 'a' -> new String[]{ "......","......",".####.","....##",".#####","##..##","##..##",".#####" };
            case 'b' -> new String[]{ "##....","##....","#####.","##..##","##..##","##..##","##..##","#####." };
            case 'c' -> new String[]{ "......","......",".####.","##..##","##....","##....","##..##",".####." };
            case 'd' -> new String[]{ "....##","....##",".#####","##..##","##..##","##..##","##..##",".#####" };
            case 'e' -> new String[]{ "......","......",".####.","##..##","######","##....","##..##",".####." };
            case 'f' -> new String[]{ "..###.",".##...","#####.",".##...",".##...",".##...",".##...",".##..." };
            case 'g' -> new String[]{ "......","......",".#####","##..##","##..##","##..##",".#####","....##","##..##",".####." };
            case 'h' -> new String[]{ "##....","##....","#####.","##..##","##..##","##..##","##..##","##..##" };
            case 'i' -> new String[]{ "##","..","##","##","##","##","##","##" };
            case 'j' -> new String[]{ "..##","....","..##","..##","..##","..##","..##","..##","####",".###" };
            case 'k' -> new String[]{ "##...","##...","##.##","####.","###..","####.","##.##","##.##" };
            case 'l' -> new String[]{ "##","##","##","##","##","##","##","##" };
            case 'm' -> new String[]{ ".......",".......","###.##.","#######","##.#.##","##.#.##","##.#.##","##...##" };
            case 'n' -> new String[]{ "......","......","#####.","##..##","##..##","##..##","##..##","##..##" };
            case 'o' -> new String[]{ "......","......",".####.","##..##","##..##","##..##","##..##",".####." };
            case 'p' -> new String[]{ "......","......","#####.","##..##","##..##","##..##","#####.","##....","##....","##...." };
            case 'q' -> new String[]{ "......","......",".#####","##..##","##..##","##..##",".#####","....##","....##","....##" };
            case 'r' -> new String[]{ ".....",".....","##.##","###..","##...","##...","##...","##..." };
            case 's' -> new String[]{ "......","......",".#####","##....",".####.","....##","....##","#####." };
            case 't' -> new String[]{ ".##..",".##..","#####",".##..",".##..",".##..",".##..","..###" };
            case 'u' -> new String[]{ "......","......","##..##","##..##","##..##","##..##","##..##",".#####" };
            case 'v' -> new String[]{ "......","......","##..##","##..##","##..##",".####.","..##..","..##.." };
            case 'w' -> new String[]{ ".......",".......","##...##","##...##","##.#.##","##.#.##","#######",".#####." };
            case 'x' -> new String[]{ "......","......","##..##",".####.","..##..",".####.","##..##","##..##" };
            case 'y' -> new String[]{ "......","......","##..##","##..##","##..##","##..##",".#####","....##","##..##",".####." };
            case 'z' -> new String[]{ "......","......","######","...##.","..##..",".##...","##....","######" };

            case '0' -> new String[]{ ".####.","##..##","##..##","##.###","###.##","##..##","##..##",".####." };
            case '1' -> new String[]{ "..##..",".###..","..##..","..##..","..##..","..##..","..##..","######" };
            case '2' -> new String[]{ ".####.","##..##","....##","...##.","..##..",".##...","##....","######" };
            case '3' -> new String[]{ ".####.","##..##","....##","..###.","....##","....##","##..##",".####." };
            case '4' -> new String[]{ "...##.","..###.",".####.","##.##.","######","...##.","...##.","...##." };
            case '5' -> new String[]{ "######","##....","#####.","....##","....##","....##","##..##",".####." };
            case '6' -> new String[]{ ".####.","##....","##....","#####.","##..##","##..##","##..##",".####." };
            case '7' -> new String[]{ "######","....##","...##.","..##..","..##..","..##..","..##..","..##.." };
            case '8' -> new String[]{ ".####.","##..##","##..##",".####.","##..##","##..##","##..##",".####." };
            case '9' -> new String[]{ ".####.","##..##","##..##",".#####","....##","....##","##..##",".####." };

            case '!' -> new String[]{ "##","##","##","##","##","..","##","##" };
            case '?' -> new String[]{ ".####.","##..##","....##","..###.","..##..","......","..##..","..##.." };
            case '.' -> new String[]{ "..","..","..","..","..","..","##","##" };
            case ',' -> new String[]{ "..","..","..","..","..","..","##","##","#." };
            case ':' -> new String[]{ "..","..","##","##","..","##","##",".." };
            case ';' -> new String[]{ "..","..","##","##","..","##","##","#." };
            case '-' -> new String[]{ ".....",".....",".....","#####","#####",".....",".....","....." };
            case '\u2014' -> new String[]{ "........","........","........","########","########","........","........","........" };
            case '_' -> new String[]{ "......","......","......","......","......","......","......","######" };
            case '+' -> new String[]{ ".....",".....","..#..","..#..","#####","..#..","..#..","....." };
            case '=' -> new String[]{ ".....",".....","#####",".....",".....","#####",".....","....." };
            case '/' -> new String[]{ "....##","...##.","...##.","..##..",".##...",".##...","##....","##...." };
            case '\\'-> new String[]{ "##....","##....",".##...",".##...","..##..","...##.","...##.","....##" };
            case '|' -> new String[]{ "##","##","##","##","##","##","##","##" };
            case '$' -> new String[]{ "..##..",".#####","##.##.",".####.","..##.#","#####.","..##..","..##.." };
            case '%' -> new String[]{ "##..##","##.##.","..##..",".##...",".##.##","##..##","......","......" };
            case '&' -> new String[]{ ".###..","##.##.",".###..","####.#","##.##.","##..##",".####." };
            case '(' -> new String[]{ "..##",".##.","##..","##..","##..","##..",".##.","..##" };
            case ')' -> new String[]{ "##..",".##.","..##","..##","..##","..##",".##.","##.." };
            case '[' -> new String[]{ "####","##..","##..","##..","##..","##..","##..","####" };
            case ']' -> new String[]{ "####","..##","..##","..##","..##","..##","..##","####" };
            case '<' -> new String[]{ "...##","..##.",".##..","##...",".##..","..##.","...##","....." };
            case '>' -> new String[]{ "##...",".##..","..##.","...##","..##.",".##..","##...","....." };
            case '\''-> new String[]{ "##","##","##","..","..","..","..",".." };
            case '"' -> new String[]{ "##.##","##.##","##.##",".....",".....",".....",".....","....." };
            case '#' -> new String[]{ ".#.#.","#####",".#.#.",".#.#.","#####",".#.#.",".....","....." };
            case '*' -> new String[]{ ".....","##.##",".###.","#####",".###.","##.##",".....","....." };
            case '@' -> new String[]{ ".####.","##..##","##.###","##.#.#","##.###","##....",".####.","......" };
            case '^' -> new String[]{ "..##..",".####.","##..##","......","......","......","......","......" };
            case '~' -> new String[]{ "......","......",".###.#","##.###","......","......","......","......" };
            default  -> new String[]{ "#####","#...#","#...#","#...#","#...#","#...#","#####","....." };
        };
    }

    public static Pixmap buildTransitionCloudSprite() {
        // 192x128 lush Clash of Clans-style billowing cloud puff for World Map transitions
        Pixmap pm = new Pixmap(192, 128, Pixmap.Format.RGBA8888);
        Color deepShade = Color.valueOf("B6DCF2");
        Color midShade  = Color.valueOf("DCF2FF");
        Color pureWhite = Color.WHITE;

        int[][] puffs = {
                { 40, 82, 32 }, { 76, 52, 40 }, { 118, 48, 38 },
                { 152, 80, 32 }, { 96, 86, 40 }, { 58, 92, 28 }, { 136, 92, 28 }
        };
        // Soft sky-blue lower volume
        pm.setColor(deepShade);
        for (int[] p : puffs) pm.fillCircle(p[0], p[1] + 5, p[2]);
        // Pale mist mid-layer
        pm.setColor(midShade);
        for (int[] p : puffs) pm.fillCircle(p[0], p[1] + 1, Math.max(8, p[2] - 2));
        // Bright sunlit cloud crown
        pm.setColor(pureWhite);
        for (int[] p : puffs) pm.fillCircle(p[0] - 2, p[1] - 5, Math.max(8, p[2] - 6));
        return pm;
    }

    public static Pixmap buildMenuBgSprite() {
        // 450x260 crisp 16-bit scrapyard exterior backdrop (scales 2x to 900x520)
        int w = 450, h = 260;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("151921");

        // 1. Bright retro sky gradient + flat clouds
        Color[] sky = { Color.valueOf("2C78E4"), Color.valueOf("4A9BF5"), Color.valueOf("79C2FF"), Color.valueOf("B2E0FF") };
        for (int y = 0; y < 145; y++) {
            int band = Math.min(sky.length - 1, y / 36);
            pm.setColor(sky[band]);
            pm.drawLine(0, y, w - 1, y);
        }
        drawFlatCloud(pm, 64, 42, 34, 14);
        drawFlatCloud(pm, 204, 34, 40, 16);
        drawFlatCloud(pm, 376, 46, 36, 14);

        // 2. Diagonal overhead scrapyard gantry crane & hanging hooks
        pm.setColor(out);
        for (int i = 0; i < 120; i++) {
            int cx = 230 + i;
            int cy = 44 - (i * 34 / 120);
            pm.fillRectangle(cx, cy, 16, 16);
        }
        pm.setColor(Color.valueOf("506478"));
        for (int i = 2; i < 118; i++) {
            int cx = 230 + i;
            int cy = 44 - (i * 34 / 120);
            pm.fillRectangle(cx + 2, cy + 2, 12, 12);
        }
        // Hanging crane cables & dual hooks
        pm.setColor(out);
        pm.fillRectangle(314, 18, 2, 26); pm.fillRectangle(328, 14, 2, 28);
        pm.fillRectangle(311, 42, 8, 9);  pm.fillRectangle(325, 40, 8, 9);
        pm.setColor(Color.valueOf("8FA3B8"));
        pm.fillRectangle(313, 44, 4, 5);  pm.fillRectangle(327, 42, 4, 5);

        // 3. Distant industrial city & warehouse silhouettes
        int[][] bldgs = {
                {0,82,42,90}, {40,68,54,104}, {110,92,48,80}, {162,74,60,98},
                {226,88,52,84}, {284,70,58,102}, {348,84,48,88}, {396,60,54,112}
        };
        for (int[] b : bldgs) {
            pm.setColor(out); pm.fillRectangle(b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2);
            pm.setColor(Color.valueOf("324256")); pm.fillRectangle(b[0], b[1], b[2], b[3]);
            pm.setColor(Color.valueOf("243040")); pm.fillRectangle(b[0] + b[2] - 10, b[1], 10, b[3]);
        }

        // 4. Chain-link perimeter fence + concrete yard ground
        pm.setColor(Color.valueOf("222A34")); pm.fillRectangle(0, 152, w, 108);
        pm.setColor(Color.valueOf("3B4654")); pm.fillRectangle(0, 152, w, 4);
        pm.setColor(Color.valueOf("536273"));
        for (int x = 0; x < w; x += 8) {
            pm.drawLine(x, 124, x + 16, 152);
            pm.drawLine(x + 16, 124, x, 152);
        }
        pm.setColor(Color.valueOf("3A434E")); pm.fillRectangle(0, 196, w, 64);
        pm.setColor(Color.valueOf("4C5766")); pm.fillRectangle(0, 196, w, 4);

        // 5. Foreground scrapyard details: stacked tires, traffic cone, scrap piles & grass tufts
        for (int[] tire : new int[][]{{66,222}, {88,236}, {108,228}}) {
            pm.setColor(out); pm.fillCircle(tire[0], tire[1], 16);
            pm.setColor(Color.valueOf("2B303A")); pm.fillCircle(tire[0], tire[1], 14);
            pm.setColor(Color.valueOf("495261")); pm.fillCircle(tire[0] - 2, tire[1] - 2, 11);
            pm.setColor(out); pm.fillCircle(tire[0], tire[1], 6);
        }
        // Orange & white safety cone at bottom-left
        pm.setColor(out); pm.fillRectangle(110, 244, 24, 7);
        pm.fillTriangle(122, 214, 113, 245, 131, 245);
        pm.setColor(Color.valueOf("E8521A"));
        pm.fillTriangle(122, 217, 115, 244, 129, 244);
        pm.setColor(Color.WHITE); pm.fillRectangle(118, 229, 8, 5);

        // Grass tufts & scrap crates along bottom edge
        int[] grassX = { 8, 28, 48, 146, 174, 296, 336, 404, 428 };
        for (int gx : grassX) {
            pm.setColor(out); pm.fillTriangle(gx, 258, gx + 7, 236, gx + 14, 258);
            pm.setColor(Color.valueOf("3A8C3F")); pm.fillTriangle(gx + 2, 258, gx + 7, 239, gx + 12, 258);
            pm.setColor(Color.valueOf("66C44D")); pm.fillTriangle(gx + 4, 258, gx + 7, 242, gx + 9, 258);
        }
        return pm;
    }

    public static Pixmap buildMenuStageBgSprite() {
        // 255x172 lit industrial warehouse interior with overhead lamps, spotlight beams, & hazard floor
        int w = 255, h = 172;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("12161D");

        // Dark warehouse back wall & vertical steel support columns
        pm.setColor(Color.valueOf("1A222E")); pm.fill();
        for (int cx = 18; cx < w; cx += 56) {
            pm.setColor(Color.valueOf("243040")); pm.fillRectangle(cx, 0, 14, 128);
            pm.setColor(Color.valueOf("141A24")); pm.fillRectangle(cx + 12, 0, 2, 128);
        }
        // Horizontal rafters & mid-wall machinery shelves
        pm.setColor(Color.valueOf("222C3B")); pm.fillRectangle(0, 18, w, 10);
        pm.setColor(Color.valueOf("2C384A")); pm.fillRectangle(0, 92, w, 34);
        pm.setColor(Color.valueOf("1C2532"));
        for (int bx = 8; bx < w - 12; bx += 22) {
            pm.fillRectangle(bx, 98, 16, 18);
        }

        // Warehouse concrete stage deck + bottom hazard bumper strip
        pm.setColor(Color.valueOf("4A5463")); pm.fillRectangle(0, 124, w, 34);
        pm.setColor(Color.valueOf("637082")); pm.fillRectangle(0, 124, w, 3);
        pm.setColor(Color.valueOf("3A4350")); pm.fillRectangle(0, 144, w, 2);
        pm.setColor(out); pm.fillRectangle(0, 158, w, 14);
        for (int y = 160; y < 170; y++) {
            for (int x = 0; x < w; x++) {
                int band = ((x + (y - 160)) / 10) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F2BC1B") : Color.valueOf("1B2028"));
                pm.drawPixel(x, y);
            }
        }

        // 3 overhead industrial pendant lamps casting soft translucent spotlight cones
        int[] lamps = { 56, 128, 200 };
        for (int lx : lamps) {
            // Volumetric light cone
            for (int y = 26; y < 152; y++) {
                float t = (y - 26f) / 126f;
                int half = (int) (10 + t * 38);
                float alpha = 0.22f * (1f - t * 0.65f);
                pm.setColor(1f, 0.96f, 0.80f, alpha);
                pm.drawLine(Math.max(0, lx - half), y, Math.min(w - 1, lx + half), y);
            }
            // Lamp cord, steel shade, & glowing bulb
            pm.setColor(out); pm.fillRectangle(lx - 1, 0, 3, 18);
            pm.fillRectangle(lx - 11, 18, 23, 7);
            pm.setColor(Color.valueOf("576574")); pm.fillRectangle(lx - 10, 19, 21, 5);
            pm.setColor(Color.valueOf("FFF6B0")); pm.fillRectangle(lx - 7, 24, 15, 3);
        }
        return pm;
    }

    public static Pixmap buildMenuConsoleSprite() {
        // 148x222 riveted dark steel industrial left console panel (scales 2x to 296x444)
        int w = 148, h = 222;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out = Color.valueOf("12161C");

        // Outer beveled chassis
        pm.setColor(out);
        pm.fillRectangle(4, 0, w - 8, h);
        pm.fillRectangle(0, 4, w, h - 8);
        pm.fillRectangle(2, 2, w - 4, h - 4);

        // Main steel frame + recessed dark button bay
        pm.setColor(Color.valueOf("4C5766"));
        pm.fillRectangle(4, 4, w - 8, h - 8);
        pm.setColor(Color.valueOf("6C7A8C"));
        pm.fillRectangle(5, 4, w - 10, 3);
        pm.setColor(Color.valueOf("2E3642"));
        pm.fillRectangle(8, 72, w - 16, h - 82);
        pm.setColor(out);
        pm.drawRectangle(8, 72, w - 16, h - 82);

        // Top hazard accent strip behind the game logo
        for (int y = 6; y < 14; y++) {
            for (int x = 10; x < w - 10; x++) {
                int band = ((x + y) / 7) % 2;
                pm.setColor(band == 0 ? Color.valueOf("F2BC1B") : Color.valueOf("1E242C"));
                pm.drawPixel(x, y);
            }
        }
        // Bottom metallic plate + bolts
        for (int[] rv : new int[][]{{8,66},{w-12,66},{8,h-12},{w-12,h-12},{8,136},{w-12,136}}) {
            pm.setColor(out); pm.fillRectangle(rv[0], rv[1], 4, 4);
            pm.setColor(Color.valueOf("95A5B8")); pm.fillRectangle(rv[0], rv[1], 2, 2);
        }
        return pm;
    }

    public static Pixmap buildMenuIconSprite(int iconIdx) {
        // 16x16 crisp pixel UI icons (0:Play, 1:Options Gear, 2:Exit Door, 3:Info [i])
        Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
        Color dark = Color.valueOf("181C20");
        switch (iconIdx) {
            case 0 -> { // Play Triangle
                pm.setColor(dark);
                pm.fillTriangle(3, 2, 3, 14, 14, 8);
                pm.setColor(Color.WHITE);
                pm.fillTriangle(4, 4, 4, 12, 12, 8);
            }
            case 1 -> { // Options Gear
                pm.setColor(dark);
                pm.fillCircle(8, 8, 5);
                pm.fillRectangle(6, 1, 4, 14); pm.fillRectangle(1, 6, 14, 4);
                pm.fillRectangle(3, 3, 10, 10);
                pm.setColor(Color.WHITE);
                pm.fillCircle(8, 8, 4);
                pm.fillRectangle(7, 2, 2, 12); pm.fillRectangle(2, 7, 12, 2);
                pm.setColor(dark);
                pm.fillCircle(8, 8, 2);
            }
            case 2 -> { // Exit Door + Arrow
                pm.setColor(dark);
                pm.fillRectangle(1, 1, 9, 14);
                pm.fillRectangle(7, 6, 8, 4);
                pm.fillTriangle(11, 3, 11, 13, 15, 8);
                pm.setColor(Color.WHITE);
                pm.fillRectangle(2, 2, 7, 12);
                pm.setColor(dark);
                pm.fillRectangle(4, 4, 5, 8);
                pm.setColor(Color.WHITE);
                pm.fillRectangle(7, 7, 6, 2);
                pm.fillTriangle(11, 4, 11, 12, 14, 8);
            }
            case 3 -> { // Info [i] Gold Badge
                pm.setColor(dark); pm.fillCircle(8, 8, 7);
                pm.setColor(Color.valueOf("FBC531")); pm.fillCircle(8, 8, 6);
                pm.setColor(Color.valueOf("FFF5B8")); pm.fillRectangle(5, 3, 4, 2);
                pm.setColor(dark);
                pm.fillRectangle(7, 4, 2, 2);
                pm.fillRectangle(7, 7, 2, 5);
            }
            default -> { // Saves Floppy Disk (iconIdx == 4)
                pm.setColor(dark);
                pm.fillRectangle(2, 1, 10, 14);
                pm.fillRectangle(12, 3, 2, 12);
                pm.drawPixel(12, 2);
                pm.setColor(Color.WHITE);
                pm.fillRectangle(3, 2, 8, 12);
                pm.fillRectangle(11, 4, 2, 10);
                pm.drawPixel(11, 3);
                // Top metal shutter recess + sliding notch
                pm.setColor(dark);
                pm.fillRectangle(4, 2, 6, 4);
                pm.setColor(Color.WHITE);
                pm.fillRectangle(5, 2, 4, 3);
                pm.setColor(dark);
                pm.fillRectangle(7, 3, 1, 2);
                // Bottom write-on label window
                pm.setColor(dark);
                pm.fillRectangle(4, 8, 8, 6);
                pm.setColor(Color.WHITE);
                pm.fillRectangle(5, 9, 6, 4);
                pm.setColor(dark);
                pm.fillRectangle(6, 10, 4, 1);
                pm.fillRectangle(6, 12, 3, 1);
            }
        }
        return pm;
    }

    public static Pixmap buildMapSpeedUpButtonSprite() {
        // 72x22 logical industrial Speed-Up button (drawn 2x = 144x44)
        int w = 72, h = 22;
        Pixmap pm = new Pixmap(w, h, Pixmap.Format.RGBA8888);
        Color out     = new Color(20 / 255f, 16 / 255f, 24 / 255f, 1f);
        Color goldHi  = Color.valueOf("FFF2A6");
        Color goldMid = Color.valueOf("F5A623");
        Color goldDk  = Color.valueOf("B85E0A");
        Color wellBg  = Color.valueOf("131C28");
        Color wellRim = Color.valueOf("2C3E52");

        // Chamfered outer silhouette
        pm.setColor(out);
        pm.fillRectangle(3, 0, w - 6, h);
        pm.fillRectangle(0, 3, w, h - 6);
        pm.fillRectangle(1, 1, w - 2, h - 2);

        // Golden industrial shell + top/bottom bevels
        pm.setColor(goldMid);
        pm.fillRectangle(3, 2, w - 6, h - 4);
        pm.fillRectangle(2, 3, w - 4, h - 6);
        pm.setColor(goldHi);
        pm.fillRectangle(4, 2, w - 8, 2);
        pm.fillRectangle(2, 4, 2, h - 8);
        pm.setColor(goldDk);
        pm.fillRectangle(4, h - 4, w - 8, 2);
        pm.fillRectangle(w - 4, 4, 2, h - 8);

        // Left recessed fast-forward (>>) icon bay
        pm.setColor(out);     pm.fillRectangle(4, 4, 20, 14);
        pm.setColor(wellBg);  pm.fillRectangle(5, 5, 18, 12);
        pm.setColor(wellRim); pm.fillRectangle(5, 5, 18, 1);

        // Crisp double fast-forward chevrons (>>)
        for (int ax : new int[]{ 8, 15 }) {
            pm.setColor(goldDk);
            pm.fillTriangle(ax, 7, ax, 16, ax + 6, 11);
            pm.setColor(goldHi);
            pm.fillTriangle(ax, 6, ax, 15, ax + 6, 10);
            pm.setColor(Color.WHITE);
            pm.fillRectangle(ax + 1, 8, 2, 3);
        }

        // Right recessed label bay for "SPEED UP" / "FAST 3X!"
        pm.setColor(out);     pm.fillRectangle(25, 4, 43, 14);
        pm.setColor(wellBg);  pm.fillRectangle(26, 5, 41, 12);
        pm.setColor(wellRim); pm.fillRectangle(26, 5, 41, 1);

        // Corner rivets
        for (int[] rv : new int[][]{{3,3},{w-5,3},{3,h-5},{w-5,h-5}}) {
            pm.setColor(out);    pm.fillRectangle(rv[0], rv[1], 2, 2);
            pm.setColor(goldHi); pm.drawPixel(rv[0], rv[1]);
        }
        return pm;
    }

    public static Pixmap buildAppIcon() {
        Pixmap pm = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        pm.setColor(Color.valueOf("181C20"));
        pm.fillCircle(16, 16, 15);
        pm.setColor(Color.valueOf("0984E3"));
        pm.fillCircle(16, 16, 13);
        pm.setColor(Color.valueOf("FBC531"));
        pm.fillRectangle(7, 10, 18, 9);
        pm.fillRectangle(5, 17, 22, 4);
        pm.setColor(Color.valueOf("00FFCC"));
        pm.fillRectangle(9, 22, 14, 4);
        return pm;
    }

    public static Pixmap buildForkliftSprite() {
        // 138x102 Proportional Side-Profile Pixel-Art Forklift (46x34 grid scaled 3x)
        Pixmap pm = new Pixmap(138, 102, Pixmap.Format.RGBA8888);
        String[] fkGrid = {
                "..............................................",
                ".............................KKKKKK...........",
                ".............................KGGGGK...........",
                ".............KKKKKKKKKKKKK...KGGGGK...........",
                "............KGGGGGGGGGGGGGK..KGGGGK...........",
                "............KGKKKKKKKKKKKGK..KGGDGK...........",
                "...........KGGK.........KGGK.KGGDGK...........",
                "...........KGGK.........KGGK.KGGDGK...........",
                "..........KGGK...........KGGKKGGDGK...........",
                "..........KGGK...........KGGKKGGDGK...........",
                ".........KGGK............KGGKKGGDGK...........",
                ".........KGGK.........KKKKGGKKGGDGK...........",
                "........KGGK.........KGGGGGGKKGGDGK...........",
                "........KGGK..........KGGKGGKKGGDGK...........",
                ".......KGGK............KK.KGGKGGDGK...........",
                "....KKKKGGKKKK............KGGKGGDGK...........",
                "...KYYYYYYYYYYK...........KGGKGGDGKKKK........",
                "..KYYYYYYYYYYYYK.........KOOOKGGDGKGGGK.......",
                "..KOOOOOOOOOOOOKDDDDDDDDDKYYYYGGDGKGGGK.......",
                "..KNNNNNNNNNNNNKDDDDDDDDDKOOOOYGDGKGGGK.......",
                "..KOOOOOOOOOOOOKKKKKKKKKKKOOOOOGDGKGGGK.......",
                "..KOOOOOOOOOOOOYYYYYYYYYYOOOOOOGDGKGGGK.......",
                "..KOOOOOOOOOOOOOOOOOOOOOKKKKKKKGDGKGGGK.......",
                "..KOOOONNNNNNNNOOOOOOOOKKKKKKKKGDGKGGGK.......",
                "..KOOONKKKKKKKKNOOOOOOKKKYYYYKKKDGKGGGK.......",
                "..KOOOKKKKKKKKKKOOOOOOKKYYNNYYKKDGKGGGK.......",
                "..KNNNKKKYYYYKKKOOOOOOKKYNKKNYKKDGKGGGK.......",
                "...KKKKKYYNNYYKKOOOOOOKKYNKKNYKKDGKGGGKKKKKKKK",
                "......KKYNKKNYKKKKKKKKKKYYNNYYKKDGKGGGGGGGGGGK",
                "......KKYYNNYYK........KKYYYYKKKDGKGGGGGGGGGGK",
                ".......KKKKKKKK.........KKKKKKKKKKKKKKK.......",
                "........KKKKKK...........KKKKKK...............",
                "..............................................",
                ".............................................."
        };
        drawGrid(pm, fkGrid, 0, 0, 3);
        return pm;
    }

    private static void drawGrid(Pixmap pm, String[] rows, int startX, int startY, int scale) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                Color col = PALETTE.get(row.charAt(c));
                if (col != null && col.a > 0) {
                    pm.setColor(col);
                    pm.fillRectangle(startX + c * scale, startY + r * scale, scale, scale);
                }
            }
        }
    }

    public static final String[] ICON_BANANA = {
            ".......KK.......", "......KYYK......", ".....KYYYYK.....", ".....KYYYYK.....",
            "....KYYYYK......", "....KYYYYK......", "...KYYYYYYK.....", "..KYYYYYYYYK....",
            ".KYYYKKKKYYYK...", ".KYYK....KYYK...", "KYYK......KYYK..", "KNNK......KNNK..",
            ".KK........KK...", "................", "................", "................"
    };

    public static final String[] ICON_MANGO = {
            ".......KEE......", "......KEEEK.....", ".....KKKKKK.....", "...KKOOOOOOKK...",
            "..KOOOOOOOOOOK..", ".KOOOWWOOOOOOOK.", ".KOOOWOOOOOOOOK.", ".KOOOOOOOOYONOK.",
            ".KOOOOOOONNNNOK.", "..KOOOOOONNNOK..", "...KOOOOOOOOOK..", "....KKOOOOOOK...",
            "......KKKKKK....", "................", "................", "................"
    };

    public static final String[] ICON_CAN = {
            "....KKKKKKKK....", "...KGGGGGGGGK...", "...KDDDDDDDDK...", "...KBBBBBBBBK...",
            "...KBWWBBBBBK...", "...KBWBBBBBBK...", "...KBBBBWWWWK...", "...KBBBBWBBBK...",
            "...KBBBBWWWWK...", "...KBBBBBBBBK...", "...KBBBBBBBBK...", "...KGGGGGGGGK...",
            "....KKKKKKKK....", "................", "................", "................"
    };

    public static final String[] ICON_WRAPPER = {
            "..KKKKKKKKKKKK..", "...KPPPPPPPPK...", "..KPPPPPPPPPPK..", "..KPPYYYYYYPPK..",
            "..KPPYWWWWYPPK..", "..KPPYYYYYYPPK..", "..KPPPPPPPPPPK..", "..KPMMMMMMMMPK..",
            "..KPPPPPPPPPPK..", "...KPPPPPPPPK...", "..KKKKKKKKKKKK..", "................",
            "................", "................", "................", "................"
    };

    public static final String[] ICON_BOTTLE_DIRTY = {
            "......KKKK......", "......KRRK......", "......KKKK......", ".....KGGGGK.....",
            "....KGGGGGGK....", "....KNNNNNNGK...", "....KNNNNNNGK...", "....KGGNNNNGK...",
            "....KGGGGGGGK...", "....KNNGGGGGK...", "....KNNNNNNGK...", "....KGGGGGGGK...",
            ".....KKKKKKK....", "................", "................", "................"
    };

    public static final String[] ICON_BOTTLE_CLEAN = {
            "......KKKK......", "......KBBK......", "......KKKK......", ".....KBBBBK.....",
            "....KBBBBBBK....", "....KBWWBBBBK...", "....KBWBBBBBK...", "....KBBBBBBBK...",
            "....KWWWWWWWK...", "....KBBBBBBBK...", "....KBWWBBBBK...", "....KBBBBBBBK...",
            ".....KKKKKKK....", "................", "................", "................"
    };

    public static final String[] ICON_BOX_GREASY = {
            "..KKKKKKKKKKKK..", ".KTTTTTTTTTTTTK.", ".KTNNNTTTTTTNTK.", ".KTNNNNTTTTNNTK.",
            ".KTTTTTTTTTTTTK.", ".KKKKKKKKKKKKKK.", ".KTTTTTTTTTTTTK.", ".KTTNNNNNNNNTTK.",
            ".KTTNNNNNNNNTTK.", ".KTTTTNNNNTTTTK.", ".KTTTTTTTTTTTTK.", "..KKKKKKKKKKKK..",
            "................", "................", "................", "................"
    };

    public static final String[] ICON_BOX_CLEAN = {
            "..KKKKKKKKKKKK..", ".KTTTTTTTTTTTTK.", ".KTWWTTTTTTTTTK.", ".KTTTTTTTTTTTTK.",
            ".KTTTTTTTTTTTTK.", ".KKKKKKKKKKKKKK.", ".KTTTTTTTTTTTTK.", ".KTTTTWWWWTTTTK.",
            ".KTTTTTTTTTTTTK.", ".KTTTTTTTTTTTTK.", ".KTTTTTTTTTTTTK.", "..KKKKKKKKKKKK..",
            "................", "................", "................", "................"
    };

    public static final String[] ICON_PHONE_INTACT = {
            "....KKKKKKKK....", "...KDDDDDDDDK...", "...KDDRRRRDDK...", "...KDRRRRRRDK...",
            "...KDRRYYRRDK...", "...KDDRRRRDDK...", "...KDDDDDDDDK...", "...KDDWWWWDDK...",
            "...KDDDDDDDDK...", "...KDDDDDDDDK...", "...KDDGGGGDDK...", "....KKKKKKKK....",
            "................", "................", "................", "................"
    };

    public static final String[] ICON_PHONE_FRAME = {
            "....KKKKKKKK....", "...KEEEEEEEEK...", "...KEDDDDDDEK...", "...KED....DEK...",
            "...KED....DEK...", "...KED....DEK...", "...KED....DEK...", "...KED....DEK...",
            "...KEDDDDDDEK...", "...KEEEEEEEEK...", "...KEEGGGGEEK...", "....KKKKKKKK....",
            "................", "................", "................", "................"
    };

    public static final String[] ICON_BATTERY = {
            ".....KKKKKK.....", "....KGGGGGGK....", "...KKKKKKKKKK...", "...KRRRRRRRRK...",
            "...KRRYYYYRRK...", "...KRRYWWYRRK...", "...KRRYYYYRRK...", "...KRRRRRRRRK...",
            "...KDDDDDDDDK...", "...KDDDDDDDDK...", "...KDDDDDDDDK...", "...KKKKKKKKKK...",
            "................", "................", "................", "................"
    };

    public static final String[] ICON_SYRINGE = {
            ".......KKK......", ".......KGK......", ".....KKKKKKK....", ".....KWWWWWK....",
            ".....KWWRWWK....", ".....KWRRRWK....", ".....KWRRRWK....", ".....KWRRRWK....",
            ".....KKKKKKK....", ".......KGK......", ".......KGK......", ".......K.K......",
            "................", "................", "................", "................"
    };

    public static final String[] ICON_CHEM = {
            ".....KKKK.......", ".....KGGK.......", "....KKKKKKK.....", "...KRRRRRRRK....",
            "..KRRRRRRRRRK...", "..KRRCCCCCRRK...", "..KRRCCCCCRRK...", "..KRRRRCCCCRK...",
            "..KRRRRRRCCRK...", "..KRRRRRRRRRK...", "...KKKKKKKKK....", "......CCC.......",
            ".....CCCCC......", "................", "................", "................"
    };
}