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
        // Keep each compact wheel name next to its translations. Existing item and tooltip names stay intact.
        int index = switch (locale) {
            case "zh_cn" -> 1;
            case "zh_tw" -> 2;
            case "ja_jp" -> 3;
            case "uk_ua" -> 4;
            default -> 0;
        };
        label(language, index, "blade_slash", "Slash", "剑气", "劍氣", "斬撃", "Змах");
        label(language, index, "blaze_bow_burning", "Burn", "范围灼烧", "範圍灼燒", "範囲燃焼", "Підпал");
        label(language, index, "blaze_shovel_trans", "Convert", "物质转换", "物質轉換", "素材変換", "Заміна");
        label(language, index, "crystal_shatter", "Shatter", "晶爆", "晶爆", "結晶破砕", "Розкол");
        label(language, index, "crystal_spear_sevenfold", "Sevenfold", "七进七出", "七進七出", "七進七退", "Сім атак");
        label(language, index, "fire_ball", "Fireball", "火球", "火球", "火球", "Вогнекуля");
        label(language, index, "fortune", "Fortune", "时运", "時運", "幸運", "Удача");
        label(language, index, "group.collection", "Drops", "采集", "採集", "採取", "Збір");
        label(language, index, "group.mining", "Mining", "挖掘", "挖掘", "採掘", "Копання");
        label(language, index, "group.speed", "Rate", "倍率", "倍率", "倍率", "Множник");
        label(language, index, "infinity_axe_range", "Fell", "范围砍伐", "範圍砍伐", "範囲伐採", "Зруб");
        label(language, index, "infinity_bow_tracer", "Homing", "追踪射击", "追蹤射擊", "追尾射撃", "Самонавід");
        label(language, index, "infinity_clock_normal", "Time", "时序", "時序", "時刻", "Час");
        label(language, index, "infinity_clock_up", "Boost", "超频", "超頻", "加速", "Розгін");
        label(language, index, "infinity_crossbow_multi", "Volley", "多重射击", "多重射擊", "連射", "Залп");
        label(language, index, "infinity_hoe_sow", "Farming", "范围耕作", "範圍耕作", "範囲農耕", "Обробка");
        label(language, index, "infinity_pickaxe_fortune", "Fortune X", "时运 X", "時運 X", "幸運 X", "Удача X");
        label(language, index, "infinity_pickaxe_hammer", "Hammer", "范围挖掘", "範圍挖掘", "範囲掘削", "Молот");
        label(language, index, "infinity_pickaxe_normal", "Single", "单格", "單格", "単体", "Один");
        label(language, index, "infinity_shield_defending", "Defend", "防御", "防禦", "防御", "Захист");
        label(language, index, "infinity_shield_definite_defending", "Ultimate", "终极防御", "終極防禦", "究極防御", "Абсолют");
        label(language, index, "infinity_shovel_destroyer", "Destroy", "范围破坏", "範圍破壞", "範囲破壊", "Знищення");
        label(language, index, "infinity_spear_long_range", "Long Jab", "远距突刺", "遠距突刺", "遠距突き", "Дальній");
        label(language, index, "silk_touch", "Silk Touch", "精准采集", "絲綢之觸", "シルクタッチ", "Шовк");
    }

    private static void label(JsonObject language, int index, String mode, String... translations) {
        language.addProperty("gui.avaritia.mode_wheel." + mode, translations[index]);
    }

    private static void add(JsonObject language, String key, String normal, String main, String off) {
        language.addProperty("key.avaritia.mode_wheel", key);
        language.addProperty("gui.avaritia.mode_wheel.normal", normal);
        language.addProperty("gui.avaritia.mode_wheel.main_hand", main);
        language.addProperty("gui.avaritia.mode_wheel.off_hand", off);
    }
}
