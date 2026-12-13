package com.vladik.visuals.render;

public final class Theme {
    private Theme() {}

    public enum Style {
        GLASS,          // Класичне напівпрозоре скло
        PURPLE,         // Фіолетовий (оригінальний)
        PEPPA_PINK,     // 🐷 Свинка Пеппа - рожевий
        SMESHARIKI_BLUE, // 🔵 Смешарики - синій (Крош/Нюша)
        SPONGEBOB_YELLOW, // 🍍 Губка Боб - жовтий
        MARIO_RED,      // 🍄 Маріо - червоний
        SONIC_BLUE,     // 🦔 Сонік - яскраво-синій
        PIKACHU_YELLOW, // ⚡ Пікачу - жовто-помаранчевий
        STITCH_BLUE,    // 👽 Стіч - блакитний
        KIRBY_PINK,     // 🎈 Карбі - рожевий
        MINECRAFT_GREEN // 🟢 Майнкрафт - зелений (крипер/трава)
    }

    public static Style style = Style.GLASS;
    /** Прозорість скла: 0.2 (майже невидиме) .. 1.0 (щільне). */
    public static float opacity = 0.55f;

    // постійні кольори (спільні)
    public static final int BG = 0xF2100E18;
    public static final int CARD = 0xFF16141F;
    public static final int CARD_HOVER = 0xFF1D1A2A;
    public static final int OVERLAY = 0xFF13111B;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_MID = 0xFFA9A6BD;
    public static final int TEXT_DIM = 0xFF5F5C74;
    public static final int OFF = 0xFF2A2837;

    public static boolean isPurple() { return style == Style.PURPLE; }

    // --- акцентні кольори для кожної теми ---
    private static final int[] ACCENTS = {
        0xFF5B45F0, // GLASS - базовий фіолетовий
        0xFF5B45F0, // PURPLE
        0xFFE91E63, // PEPPA_PINK - рожевий Пеппи
        0xFF00BCD4, // SMESHARIKI_BLUE - синій смешаряків
        0xFFFFD600, // SPONGEBOB_YELLOW - жовтий Губки Боба
        0xFFE53935, // MARIO_RED - червоний Маріо
        0xFF00E5FF, // SONIC_BLUE - синій Соніка
        0xFFFFB300, // PIKACHU_YELLOW - жовтий Пікачу
        0xFF4FC3F7, // STITCH_BLUE - блакитний Стіча
        0xFFEC407A, // KIRBY_PINK - рожевий Карбі
        0xFF4CAF50  // MINECRAFT_GREEN - зелений Майнкрафту
    };

    private static final int[] ACCENTS_2 = {
        0xFF8A6CFF, // GLASS
        0xFF8A6CFF, // PURPLE
        0xFFF06292, // PEPPA_PINK - світліший рожевий
        0xFF4DD0E1, // SMESHARIKI_BLUE - світліший синій
        0xFFFFEB3B, // SPONGEBOB_YELLOW - світліший жовтий
        0xFFEF5350, // MARIO_RED - світліший червоний
        0xFF18FFFF, // SONIC_BLUE - світліший синій
        0xFFFFC107, // PIKACHU_YELLOW - світліший жовтий
        0xFF81D4FA, // STITCH_BLUE - світліший блакитний
        0xFFF48FB1, // KIRBY_PINK - світліший рожевий
        0xFF66BB6A  // MINECRAFT_GREEN - світліший зелений
    };

    private static final int[] BG_TOPS = {
        0x1B1830, // GLASS
        0x4A36B0, // PURPLE
        0x880E4F, // PEPPA_PINK - темний рожевий
        0x006064, // SMESHARIKI_BLUE - темний бірюзовий
        0xF9A825, // SPONGEBOB_YELLOW - темний жовтий
        0xB71C1C, // MARIO_RED - темний червоний
        0x006064, // SONIC_BLUE - темний синій
        0xE65100, // PIKACHU_YELLOW - темний помаранчевий
        0x01579B, // STITCH_BLUE - темний блакитний
        0x880E4F, // KIRBY_PINK - темний рожевий
        0x1B5E20  // MINECRAFT_GREEN - темний зелений
    };

    private static final int[] BG_BOTTOMS = {
        0x100E1B, // GLASS
        0x2A1D78, // PURPLE
        0x4A148C, // PEPPA_PINK
        0x004D40, // SMESHARIKI_BLUE
        0xF57F17, // SPONGEBOB_YELLOW
        0x8B0000, // MARIO_RED
        0x004D40, // SONIC_BLUE
        0xBF360C, // PIKACHU_YELLOW
        0x002B5C, // STITCH_BLUE
        0x4A148C, // KIRBY_PINK
        0x0D2B10  // MINECRAFT_GREEN
    };

    private static final int[] GLASS_TOPS = {
        0x1E1B33, // GLASS
        0x4330A6, // PURPLE
        0x7B1FA2, // PEPPA_PINK
        0x00838F, // SMESHARIKI_BLUE
        0xF57F17, // SPONGEBOB_YELLOW
        0xC62828, // MARIO_RED
        0x00838F, // SONIC_BLUE
        0xEF6C00, // PIKACHU_YELLOW
        0x0277BD, // STITCH_BLUE
        0x7B1FA2, // KIRBY_PINK
        0x2E7D32  // MINECRAFT_GREEN
    };

    private static final int[] GLASS_BOTTOMS = {
        0x0E0C1A, // GLASS
        0x241A6A, // PURPLE
        0x4A148C, // PEPPA_PINK
        0x006064, // SMESHARIKI_BLUE
        0xE65100, // SPONGEBOB_YELLOW
        0xB71C1C, // MARIO_RED
        0x006064, // SONIC_BLUE
        0xE65100, // PIKACHU_YELLOW
        0x01579B, // STITCH_BLUE
        0x4A148C, // KIRBY_PINK
        0x1B5E20  // MINECRAFT_GREEN
    };

    private static final int[] KEY_BGS = {
        0x16141F, // GLASS
        0x3A2A96, // PURPLE
        0x880E4F, // PEPPA_PINK
        0x006064, // SMESHARIKI_BLUE
        0xF57F17, // SPONGEBOB_YELLOW
        0xB71C1C, // MARIO_RED
        0x006064, // SONIC_BLUE
        0xE65100, // PIKACHU_YELLOW
        0x01579B, // STITCH_BLUE
        0x880E4F, // KIRBY_PINK
        0x1B5E20  // MINECRAFT_GREEN
    };

    private static final int[] OUTLINES = {
        0x30FFFFFF, // GLASS
        0x66C8B8FF, // PURPLE
        0x66F06292, // PEPPA_PINK
        0x664DD0E1, // SMESHARIKI_BLUE
        0x66FFEB3B, // SPONGEBOB_YELLOW
        0x66EF5350, // MARIO_RED
        0x6618FFFF, // SONIC_BLUE
        0x66FFC107, // PIKACHU_YELLOW
        0x6681D4FA, // STITCH_BLUE
        0x66F48FB1, // KIRBY_PINK
        0x6666BB6A  // MINECRAFT_GREEN
    };

    public static int accent() { return ACCENTS[style.ordinal()]; }
    public static int accent2() { return ACCENTS_2[style.ordinal()]; }

    private static int argb(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** Прозорість для теми (крім GLASS де це повна прозорість). */
    private static float themeAlpha() {
        if (style == Style.GLASS) return opacity;
        return Math.min(1f, 0.4f + opacity * 0.6f);
    }

    // ---- динамічні кольори (залежать від стилю) ----

    /** Плашки HUD: верх / низ. */
    public static int bgTop()    { return argb(BG_TOPS[style.ordinal()], themeAlpha()); }
    public static int bgBottom() { return argb(BG_BOTTOMS[style.ordinal()], themeAlpha()); }

    /** Великі панелі (ClickGUI): верх / низ. */
    public static int glassTop()    { return argb(GLASS_TOPS[style.ordinal()], themeAlpha()); }
    public static int glassBottom() { return argb(GLASS_BOTTOMS[style.ordinal()], themeAlpha()); }

    /** Фон клавіш Keystrokes. */
    public static int keyBg() { return argb(KEY_BGS[style.ordinal()], themeAlpha()); }

    /** Тонка обводка плашок. */
    public static int outline() { return OUTLINES[style.ordinal()]; }

    /** Отримати назву стилю для відображення. */
    public static String styleName() {
        return switch (style) {
            case GLASS -> "Glass";
            case PURPLE -> "Purple";
            case PEPPA_PINK -> "Peppa Pink 🐷";
            case SMESHARIKI_BLUE -> "Smeshariki Blue 🔵";
            case SPONGEBOB_YELLOW -> "SpongeBob Yellow 🍍";
            case MARIO_RED -> "Mario Red 🍄";
            case SONIC_BLUE -> "Sonic Blue 🦔";
            case PIKACHU_YELLOW -> "Pikachu Yellow ⚡";
            case STITCH_BLUE -> "Stitch Blue 👽";
            case KIRBY_PINK -> "Kirby Pink 🎈";
            case MINECRAFT_GREEN -> "Minecraft Green 🟢";
        };
    }

    /** Колір індикатора персонажа для дропдауну. */
    public static int getIndicatorColor(String modeName) {
        if (modeName.contains("Glass")) return 0xFF5B45F0;
        if (modeName.contains("Purple") && !modeName.contains("Peppa")) return 0xFF5B45F0;
        if (modeName.contains("Peppa")) return 0xFFE91E63;
        if (modeName.contains("Smeshariki") || modeName.contains("Смеш")) return 0xFF00BCD4;
        if (modeName.contains("SpongeBob") || modeName.contains("Губка")) return 0xFFFFD600;
        if (modeName.contains("Mario") || modeName.contains("Маріо")) return 0xFFE53935;
        if (modeName.contains("Sonic") || modeName.contains("Сонік")) return 0xFF00E5FF;
        if (modeName.contains("Pikachu") || modeName.contains("Пікачу")) return 0xFFFFB300;
        if (modeName.contains("Stitch") || modeName.contains("Стіч")) return 0xFF4FC3F7;
        if (modeName.contains("Kirby") || modeName.contains("Карбі")) return 0xFFEC407A;
        if (modeName.contains("Minecraft") || modeName.contains("Майнкрафт")) return 0xFF4CAF50;
        return 0xFF5B45F0;
    }
}