package committee.nova.mods.avaritia.client.screen;

import net.minecraft.ChatFormatting;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InfinityBucketTooltipTest {
    @Test
    void resizeReflowsTheWholeHintAndKeepsStyledRows() {
        StringSplitter metrics = new StringSplitter((code, style) -> code < 128 ? 6 : 9);
        Font font = new Font(null, false) {
            @Override
            public List<FormattedCharSequence> split(FormattedText text, int width) {
                return Language.getInstance().getVisualOrder(metrics.splitLines(text, width, Style.EMPTY));
            }
        };
        String hint = "Store a creature. ".repeat(8) + "流体容器在流体页右键取放。";
        List<Component> tooltip = List.of(Component.literal("Water"), Component.literal("minecraft:water"),
                Component.literal("2,000 mB"), Component.literal("Selected").withStyle(ChatFormatting.YELLOW),
                Component.literal(hint).withStyle(ChatFormatting.GRAY));
        int wide = InfinityBucketScreen.tooltipLines(font, tooltip, 640).size();
        for (int width : new int[]{427, 320, 640}) {
            var lines = InfinityBucketScreen.tooltipLines(font, tooltip, width);
            assertTrue(width == 640 ? lines.size() == wide : lines.size() > wide);
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < lines.size(); i++) {
                int row = i;
                assertTrue(metrics.stringWidth(lines.get(i)) + 16 <= width / 2);
                lines.get(i).accept((index, style, code) -> {
                    if (row >= 3) {
                        assertEquals(row == 3 ? ChatFormatting.YELLOW.getColor() : ChatFormatting.GRAY.getColor(),
                                style.getColor().getValue());
                    }
                    text.appendCodePoint(code);
                    return true;
                });
            }
            assertEquals("Waterminecraft:water2,000mBSelected" + hint.replace(" ", ""), text.toString().replace(" ", ""));
        }
    }
}
