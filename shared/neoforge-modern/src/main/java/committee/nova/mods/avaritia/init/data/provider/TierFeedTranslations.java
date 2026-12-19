package committee.nova.mods.avaritia.init.data.provider;

import com.google.gson.JsonObject;

final class TierFeedTranslations {
    private TierFeedTranslations() { }

    static void addTo(JsonObject language, String locale) {
        boolean chinese = locale.equals("zh_cn");
        if (!chinese && !locale.equals("en_us")) return;
        String prefix = "gui.avaritia.tier_feed.";
        language.addProperty(prefix + "all_one", chinese ? "可用格各限 1 件" : "1 per open slot");
        language.addProperty(prefix + "all_one.hint", chinese ? "开启规则。所有未禁入的格子各限 1 件，保留物品过滤。"
                : "Enable rules and limit each unblocked slot to one item. Keep its item filter.");
        language.addProperty(prefix + "any", chinese ? "任意物品" : "Any item");
        language.addProperty(prefix + "back", chinese ? "返回工作台" : "Back to table");
        language.addProperty(prefix + "block", chinese ? "禁入" : "Block");
        language.addProperty(prefix + "block.hint", chinese ? "禁止向此格进料，保留物品过滤。"
                : "Stop input to this slot. Keep its item filter.");
        language.addProperty(prefix + "blocked", chinese ? "禁止进料" : "Input blocked");
        language.addProperty(prefix + "clear", chinese ? "清除设置" : "Clear settings");
        language.addProperty(prefix + "clear.hint", chinese ? "清除所有规则，恢复原有进料方式。保留工作台升级和全部材料。"
                : "Clear all rules and restore default input. Keep the upgrade and all materials.");
        language.addProperty(prefix + "free", chinese ? "自由" : "Free");
        language.addProperty(prefix + "free.hint", chinese ? "移除此格的物品过滤和数量上限。"
                : "Remove the item filter and limit from this slot.");
        language.addProperty(prefix + "limit", chinese ? "上限 %s 件" : "Limit of %s");
        language.addProperty(prefix + "off", chinese ? "自动进料规则  关" : "Auto-feed rules OFF");
        language.addProperty(prefix + "on", chinese ? "自动进料规则  开" : "Auto-feed rules ON");
        language.addProperty(prefix + "one", chinese ? "限 1" : "Set 1");
        language.addProperty(prefix + "one.hint", chinese ? "允许此格进料 1 件，保留物品过滤。"
                : "Allow one item in this slot. Keep its item filter.");
        language.addProperty(prefix + "position", chinese ? "第 %s 行  第 %s 列" : "Row %s, column %s");
        language.addProperty(prefix + "remember", chinese ? "记住布局" : "Remember layout");
        language.addProperty(prefix + "remember.hint", chinese ? "记住工作台上各格的物品种类，禁止向空格进料。替换并开启规则。"
                : "Remember item types in the grid and block empty slots. Replace and enable all rules.");
        language.addProperty(prefix + "select", chinese ? "点击格子或用方向键选择" : "Click or use the arrow keys");
        language.addProperty(prefix + "title", chinese ? "自动进料设置" : "Auto-feed settings");
        language.addProperty(prefix + "toggle.hint", chinese ? "关闭时沿用工作台原有的进料方式，保留规则。手动合成不受影响。"
                : "Switch off to restore default input and keep these rules. Manual crafting is unaffected.");
        language.addProperty(prefix + "unlimited", chinese ? "数量不限" : "No added limit");
    }
}
