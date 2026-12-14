package model.player;

import java.awt.Color;
import java.util.Random;

public class OperatorCosmetics {
    public static final String[] BODY_TYPES = { "Male", "Female" };

    public static final String[] HAT_STYLES = {
            "Hardhat", "Cap", "Beanie", "Bucket Hat", "Bandana", "None", "Master Crown"
    };
    public static final int CROWN_HAT_INDEX = 6;

    public static final Color[] HARDHAT_COLORS = {
            new Color(241, 196, 15), // Classic Safety Yellow
            new Color(231, 76, 60),  // Fire Chief Red
            new Color(52, 152, 219), // Engineer Blue
            new Color(46, 204, 113), // Eco Green
            new Color(155, 89, 182), // Cyber Purple
            new Color(236, 240, 241),// Inspector White
            new Color(52, 58, 64),   // Stealth Charcoal
            new Color(232, 93, 146)  // Coral Pink
    };

    public static final String[] HAIR_STYLES = {
            "Short", "Spiky", "Side Sweep", "Ponytail", "Long", "Curly", "Middle Part", "Bald"
    };

    public static final Color[] HAIR_COLORS = {
            new Color(28, 28, 34),   // Jet Black
            new Color(74, 46, 30),   // Espresso Brown
            new Color(138, 82, 46),  // Chestnut
            new Color(224, 184, 82), // Golden Blonde
            new Color(196, 74, 38),  // Ginger Red
            new Color(186, 194, 204),// Silver Gray
            new Color(48, 148, 232), // Electric Blue
            new Color(224, 88, 162)  // Neon Pink
    };

    public static final Color[] EYE_COLORS = {
            new Color(56, 36, 24),   // Dark Brown
            new Color(46, 134, 222), // Ocean Blue
            new Color(39, 174, 96),  // Emerald Green
            new Color(132, 112, 54), // Hazel
            new Color(214, 146, 34), // Amber Gold
            new Color(142, 68, 173), // Violet
            new Color(32, 36, 42)    // Charcoal
    };
    public static final String[] EYE_COLOR_NAMES = {
            "Brown", "Blue", "Green", "Hazel", "Amber", "Violet", "Charcoal"
    };

    public static final String[] FACE_FEATURES = {
            "Clean", "Rosy Blush", "Freckles", "Mustache", "Full Beard", "Bandage", "Brows"
    };

    public static final String[] SUIT_STYLES = {
            "Overalls", "Work Jacket", "Safety Vest", "Hoodie", "Lab Coat", "T-Shirt"
    };

    public static final Color[] SUIT_COLORS = {
            new Color(230, 126, 34), // Hi-Vis Orange
            new Color(52, 73, 94),   // Navy Mechanics
            new Color(39, 174, 96),  // Biohazard Green
            new Color(192, 57, 43),  // Heavy Crimson
            new Color(41, 128, 185), // Cobalt Tech
            new Color(125, 60, 152), // Plum Utility
            new Color(22, 160, 133), // Teal MRF
            new Color(56, 62, 70),   // Stealth Charcoal
            new Color(236, 240, 244),// Crisp White
            new Color(212, 172, 13), // Mustard Gold
            new Color(102, 128, 68), // Forest Olive
            new Color(228, 92, 138)  // Coral Rose
    };

    public static final Color[] SKIN_TONES = {
            new Color(255, 228, 200),
            new Color(242, 202, 162),
            new Color(224, 172, 114),
            new Color(198, 134, 72),
            new Color(148, 92, 46),
            new Color(98, 58, 32)
    };

    public static final Color[] BOOT_COLORS = SUIT_COLORS;

    public enum ColorSlot {
        SKIN("Skin Tone"),
        HAIR("Hair Color"),
        EYE("Eye Color"),
        HAT("Hat Color"),
        SUIT("Suit Color"),
        PANTS("Pants Color");

        public final String label;
        ColorSlot(String label) { this.label = label; }
    }

    public static final String[] VISOR_STYLES = {
            "Aviator Shades",
            "Safety Goggles",
            "Cyber Visor",
            "Round Glasses",
            "None"
    };

    private int bodyTypeIndex = 0;
    private int hatStyleIndex = 0;
    private int hardhatIndex = 0;
    private int hairStyleIndex = 0;
    private int hairColorIndex = 0;
    private int eyeColorIndex = 0;
    private int faceFeatureIndex = 0;
    private int suitStyleIndex = 0;
    private int suitIndex = 0;
    private int skinIndex = 2;
    private int bootColorIndex = 7; // Stealth Charcoal from SUIT_COLORS
    private int visorIndex = 4; // Default bare eyes so eye color & face features show immediately

    private Color customSkinColor = null;
    private Color customHairColor = null;
    private Color customEyeColor = null;
    private Color customHardhatColor = null;
    private Color customSuitColor = null;
    private Color customBootColor = null;
    private boolean andrewHairOverride = false;

    public void cycleBodyType()    { bodyTypeIndex = (bodyTypeIndex + 1) % BODY_TYPES.length; }
    public void cycleHatStyle()    { cycleHatStyle(false); }
    public void cycleHatStyle(boolean crownUnlocked) {
        int limit = crownUnlocked ? HAT_STYLES.length : CROWN_HAT_INDEX;
        hatStyleIndex = (hatStyleIndex + 1) % limit;
    }
    public void cycleHardhat()     { customHardhatColor = null; hardhatIndex = (hardhatIndex + 1) % HARDHAT_COLORS.length; }
    public void cycleHairStyle()   { hairStyleIndex = (hairStyleIndex + 1) % HAIR_STYLES.length; }
    public void cycleHairColor()   { customHairColor = null; hairColorIndex = (hairColorIndex + 1) % HAIR_COLORS.length; }
    public void cycleEyeColor()    { customEyeColor = null; eyeColorIndex = (eyeColorIndex + 1) % EYE_COLORS.length; }
    public void cycleFaceFeature() { faceFeatureIndex = (faceFeatureIndex + 1) % FACE_FEATURES.length; }
    public void cycleSuitStyle()   { suitStyleIndex = (suitStyleIndex + 1) % SUIT_STYLES.length; }
    public void cycleSuit()        { customSuitColor = null; suitIndex = (suitIndex + 1) % SUIT_COLORS.length; }
    public void cycleSkin()        { customSkinColor = null; skinIndex = (skinIndex + 1) % SKIN_TONES.length; }
    public void cycleBootColor()   { customBootColor = null; bootColorIndex = (bootColorIndex + 1) % BOOT_COLORS.length; }
    public void cycleVisor()       { visorIndex = (visorIndex + 1) % VISOR_STYLES.length; }

    public void randomize() {
        randomize(false);
    }

    public void randomize(boolean crownUnlocked) {
        Random r = new Random();
        bodyTypeIndex    = r.nextInt(BODY_TYPES.length);
        hatStyleIndex    = r.nextInt(crownUnlocked ? HAT_STYLES.length : CROWN_HAT_INDEX);
        hardhatIndex     = r.nextInt(HARDHAT_COLORS.length);
        hairStyleIndex   = r.nextInt(HAIR_STYLES.length);
        hairColorIndex   = r.nextInt(HAIR_COLORS.length);
        eyeColorIndex    = r.nextInt(EYE_COLORS.length);
        faceFeatureIndex = r.nextInt(FACE_FEATURES.length);
        suitStyleIndex   = r.nextInt(SUIT_STYLES.length);
        suitIndex        = r.nextInt(SUIT_COLORS.length);
        skinIndex        = r.nextInt(SKIN_TONES.length);
        bootColorIndex   = r.nextInt(BOOT_COLORS.length);
        visorIndex       = r.nextInt(VISOR_STYLES.length);
        clearCustomColors();
        andrewHairOverride = false;
    }

    public void resetDefaults() {
        applyDefaultP1();
    }

    public void applyDefaultP1() {
        this.bodyTypeIndex = 0;
        this.hatStyleIndex = 2;
        this.hardhatIndex = 1;
        this.hairStyleIndex = 2;
        this.hairColorIndex = 2;
        this.eyeColorIndex = 0;
        this.faceFeatureIndex = 6;
        this.suitStyleIndex = 2;
        this.suitIndex = 0;
        this.skinIndex = 1;
        this.bootColorIndex = 7;
        this.visorIndex = 4;
        clearCustomColors();
        andrewHairOverride = false;
    }

    public void applyDefaultP2() {
        this.bodyTypeIndex = 1;
        this.hatStyleIndex = 5;
        this.hardhatIndex = 0;
        this.hairStyleIndex = 3;
        this.hairColorIndex = 3;
        this.eyeColorIndex = 1;
        this.faceFeatureIndex = 1;
        this.suitStyleIndex = 2;
        this.suitIndex = 0;
        this.skinIndex = 0;
        this.bootColorIndex = 7;
        this.visorIndex = 4;
        clearCustomColors();
        andrewHairOverride = false;
    }

    public void applyGuideAndrew() {
        this.bodyTypeIndex = 0;
        this.hatStyleIndex = 5;
        this.hardhatIndex = 0;
        this.hairStyleIndex = 1;
        this.hairColorIndex = 4;
        this.eyeColorIndex = 0;
        this.faceFeatureIndex = 6;
        this.suitStyleIndex = 5;
        this.suitIndex = 8;
        this.skinIndex = 1;
        this.bootColorIndex = 4;
        this.visorIndex = 4;
        clearCustomColors();
        this.customEyeColor  = parseHexColor("524030");
        this.customHairColor = parseHexColor("D98B2E");
        this.customBootColor = parseHexColor("5F7597");
        this.customSkinColor = parseHexColor("EF845A");
        this.customSuitColor = parseHexColor("BAB88B");
        this.andrewHairOverride = true;
    }

    public boolean isAndrewHairOverride() { return andrewHairOverride; }

    public void clearCustomColors() {
        customSkinColor = null;
        customHairColor = null;
        customEyeColor = null;
        customHardhatColor = null;
        customSuitColor = null;
        customBootColor = null;
    }

    public String getBodyTypeLabel()    { return BODY_TYPES[bodyTypeIndex]; }
    public boolean isFemale()           { return bodyTypeIndex == 1; }
    public String getHatStyleLabel()    { return HAT_STYLES[hatStyleIndex]; }
    public Color getHardhatColor()      { return customHardhatColor != null ? customHardhatColor : HARDHAT_COLORS[hardhatIndex]; }
    public String getHairStyleLabel()   { return HAIR_STYLES[hairStyleIndex]; }
    public Color getHairColor()         { return customHairColor != null ? customHairColor : HAIR_COLORS[hairColorIndex]; }
    public Color getEyeColor()          { return customEyeColor != null ? customEyeColor : EYE_COLORS[eyeColorIndex]; }
    public String getEyeColorName()     { return EYE_COLOR_NAMES[eyeColorIndex]; }
    public String getFaceFeatureLabel() { return FACE_FEATURES[faceFeatureIndex]; }
    public String getSuitStyleLabel()   { return SUIT_STYLES[suitStyleIndex]; }
    public Color getSuitColor()         { return customSuitColor != null ? customSuitColor : SUIT_COLORS[suitIndex]; }
    public Color getSkinColor()         { return customSkinColor != null ? customSkinColor : SKIN_TONES[skinIndex]; }
    public Color getBootColor()         { return customBootColor != null ? customBootColor : BOOT_COLORS[bootColorIndex]; }

    public Color getColor(ColorSlot slot) {
        return switch (slot) {
            case SKIN  -> getSkinColor();
            case HAIR  -> getHairColor();
            case EYE   -> getEyeColor();
            case HAT   -> getHardhatColor();
            case SUIT  -> getSuitColor();
            case PANTS -> getBootColor();
        };
    }

    public Color getCustomColor(ColorSlot slot) {
        return switch (slot) {
            case SKIN  -> customSkinColor;
            case HAIR  -> customHairColor;
            case EYE   -> customEyeColor;
            case HAT   -> customHardhatColor;
            case SUIT  -> customSuitColor;
            case PANTS -> customBootColor;
        };
    }

    public void setCustomColor(ColorSlot slot, Color color) {
        switch (slot) {
            case SKIN  -> customSkinColor = color;
            case HAIR  -> customHairColor = color;
            case EYE   -> customEyeColor = color;
            case HAT   -> customHardhatColor = color;
            case SUIT  -> customSuitColor = color;
            case PANTS -> customBootColor = color;
        }
    }

    public static Color parseHexColor(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.startsWith("#")) s = s.substring(1);
        if (s.length() == 3) {
            s = "" + s.charAt(0) + s.charAt(0)
                    + s.charAt(1) + s.charAt(1)
                    + s.charAt(2) + s.charAt(2);
        }
        if (s.length() != 6) return null;
        try {
            int rgb = Integer.parseInt(s, 16);
            return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String toHexString(Color c) {
        if (c == null) return "FFFFFF";
        return String.format(java.util.Locale.US, "%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }
    public String getVisorStyle()       { return VISOR_STYLES[visorIndex]; }

    public int getBodyTypeIndex()    { return bodyTypeIndex; }
    public int getHatStyleIndex()    { return hatStyleIndex; }
    public int getHardhatIndex()     { return hardhatIndex; }
    public int getHairStyleIndex()   { return hairStyleIndex; }
    public int getHairColorIndex()   { return hairColorIndex; }
    public int getEyeColorIndex()    { return eyeColorIndex; }
    public int getFaceFeatureIndex() { return faceFeatureIndex; }
    public int getSuitStyleIndex()   { return suitStyleIndex; }
    public void setSuitStyleIndex(int idx) { this.suitStyleIndex = Math.max(0, idx % SUIT_STYLES.length); }
    public int getSuitIndex()        { return suitIndex; }
    public int getSkinIndex()        { return skinIndex; }
    public int getBootColorIndex()   { return bootColorIndex; }
    public void setBootColorIndex(int idx) { this.bootColorIndex = Math.max(0, idx % BOOT_COLORS.length); }
    public int getVisorIndex()       { return visorIndex; }

    public void setSavedIndices(int hardhat, int suit, int skin, int visor) {
        this.hardhatIndex = Math.max(0, hardhat % HARDHAT_COLORS.length);
        this.suitIndex    = Math.max(0, suit % SUIT_COLORS.length);
        this.skinIndex    = Math.max(0, skin % SKIN_TONES.length);
        this.visorIndex   = Math.max(0, visor % VISOR_STYLES.length);
    }

    public void setExtendedIndices(int bodyType, int hatStyle, int hairStyle, int hairColor, int eyeColor, int faceFeature) {
        this.bodyTypeIndex    = Math.max(0, bodyType % BODY_TYPES.length);
        this.hatStyleIndex    = Math.max(0, hatStyle % HAT_STYLES.length);
        this.hairStyleIndex   = Math.max(0, hairStyle % HAIR_STYLES.length);
        this.hairColorIndex   = Math.max(0, hairColor % HAIR_COLORS.length);
        this.eyeColorIndex    = Math.max(0, eyeColor % EYE_COLORS.length);
        this.faceFeatureIndex = Math.max(0, faceFeature % FACE_FEATURES.length);
    }

    public void copyFrom(OperatorCosmetics other) {
        if (other == null) return;
        this.bodyTypeIndex    = other.bodyTypeIndex;
        this.hatStyleIndex    = other.hatStyleIndex;
        this.hardhatIndex     = other.hardhatIndex;
        this.hairStyleIndex   = other.hairStyleIndex;
        this.hairColorIndex   = other.hairColorIndex;
        this.eyeColorIndex    = other.eyeColorIndex;
        this.faceFeatureIndex = other.faceFeatureIndex;
        this.suitStyleIndex   = other.suitStyleIndex;
        this.suitIndex        = other.suitIndex;
        this.skinIndex        = other.skinIndex;
        this.bootColorIndex   = other.bootColorIndex;
        this.visorIndex       = other.visorIndex;
        this.customSkinColor    = other.customSkinColor;
        this.customHairColor    = other.customHairColor;
        this.customEyeColor     = other.customEyeColor;
        this.customHardhatColor = other.customHardhatColor;
        this.customSuitColor    = other.customSuitColor;
        this.customBootColor    = other.customBootColor;
        this.andrewHairOverride = other.andrewHairOverride;
    }
}