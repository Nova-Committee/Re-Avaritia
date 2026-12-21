package committee.nova.mods.avaritia.init.data.provider;

import com.google.gson.JsonObject;

final class ModeWheelTranslations {
    private ModeWheelTranslations() { }

    static void addTo(JsonObject language, String locale) {
        switch (locale) {
            case "zh_cn" -> add(language, "模式轮盘", "普通", "主手", "副手");
            case "zh_tw" -> add(language, "模式輪盤", "普通", "主手", "副手");
            case "ja_jp" -> add(language, "モードホイール", "通常", "メインハンド", "オフハンド");
            case "uk_ua" -> add(language, "Колесо режимів", "Звичайний", "Основна рука", "Друга рука");
            default -> add(language, "Mode Wheel", "Normal", "Main Hand", "Off Hand");
        }
    }

    private static void add(JsonObject language, String key, String normal, String main, String off) {
        language.addProperty("key.avaritia.mode_wheel", key);
        language.addProperty("gui.avaritia.mode_wheel.normal", normal);
        language.addProperty("gui.avaritia.mode_wheel.main_hand", main);
        language.addProperty("gui.avaritia.mode_wheel.off_hand", off);
    }
}
