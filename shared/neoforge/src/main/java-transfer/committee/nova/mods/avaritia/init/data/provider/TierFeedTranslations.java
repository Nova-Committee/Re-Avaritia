package committee.nova.mods.avaritia.init.data.provider;

import com.google.gson.JsonObject;

final class TierFeedTranslations {
    private TierFeedTranslations() { }

    static void addTo(JsonObject language, String locale) {
        boolean chinese = locale.equals("zh_cn");
        if (!chinese && !locale.equals("en_us")) return;
        String prefix = "gui.avaritia.tier_feed.";
        language.addProperty(prefix + "all_one", chinese ? "可用格 ×1" : "Each ×1");
        language.addProperty(prefix + "all_one.hint", chinese ? "可用格各限 1" : "1 per open slot");
        language.addProperty(prefix + "apply", chinese ? "套用摆法 ×1" : "Apply pattern ×1");
        language.addProperty(prefix + "back", chinese ? "返回工作台" : "Back to table");
        language.addProperty(prefix + "block", chinese ? "禁入" : "Block");
        language.addProperty(prefix + "cancel", chinese ? "取消" : "Cancel");
        language.addProperty(prefix + "changed", chinese ? "布局已变" : "Layout changed");
        language.addProperty(prefix + "clear", chinese ? "清除…" : "Clear…");
        language.addProperty(prefix + "clear.hint", chinese ? "清除规则" : "Clear rules");
        language.addProperty(prefix + "close", chinese ? "收起" : "Close tools");
        language.addProperty(prefix + "confirm.apply", chinese ? "覆盖为 ×1？" : "Overwrite ×1?");
        language.addProperty(prefix + "confirm.clear", chinese ? "清除规则？" : "Clear rules?");
        language.addProperty(prefix + "confirm.remember", chinese ? "覆盖为不限量？" : "Set no limit?");
        language.addProperty(prefix + "disable", chinese ? "关闭进料规则" : "Disable rules");
        language.addProperty(prefix + "empty", chinese ? "没有材料" : "Empty grid");
        language.addProperty(prefix + "enable", chinese ? "开启进料规则" : "Enable rules");
        language.addProperty(prefix + "free", chinese ? "自由" : "Free");
        language.addProperty(prefix + "limit", chinese ? "上限 %s" : "Limit %s");
        language.addProperty(prefix + "minus", "−1 · Shift −8");
        language.addProperty(prefix + "more", chinese ? "更多" : "More");
        language.addProperty(prefix + "off", chinese ? "关" : "OFF");
        language.addProperty(prefix + "on", chinese ? "开" : "ON");
        language.addProperty(prefix + "one", chinese ? "限1" : "×1");
        language.addProperty(prefix + "plus", "+1 · Shift +8");
        language.addProperty(prefix + "preview", chinese ? "预览" : "Preview");
        language.addProperty(prefix + "remember", chinese ? "套用不限量" : "No limit");
        language.addProperty(prefix + "remember.hint", chinese ? "套用摆法 · 不限量" : "Apply pattern · No limit");
        language.addProperty(prefix + "tab.off", chinese ? "自动进料 · 关" : "Auto-feed · OFF");
        language.addProperty(prefix + "tab.on", chinese ? "自动进料 · 开" : "Auto-feed · ON");
        language.addProperty(prefix + "title", chinese ? "自动进料" : "Auto-feed");
        language.addProperty(prefix + "unlimited", chinese ? "不限量" : "No limit");
    }
}
