package committee.nova.mods.avaritia.common.mode;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModeWheelMathTest {
    @Test
    void mapsCardinalDirectionsToStableSectors() {
        assertEquals(0, ModeWheelMath.sector(0.0D, -100.0D, 0.0D, 0.0D, 4, 10.0D));
        assertEquals(1, ModeWheelMath.sector(100.0D, 0.0D, 0.0D, 0.0D, 4, 10.0D));
        assertEquals(2, ModeWheelMath.sector(0.0D, 100.0D, 0.0D, 0.0D, 4, 10.0D));
        assertEquals(3, ModeWheelMath.sector(-100.0D, 0.0D, 0.0D, 0.0D, 4, 10.0D));
    }

    @Test
    void deadZoneAndEmptyWheelCancel() {
        assertEquals(-1, ModeWheelMath.sector(5.0D, 5.0D, 0.0D, 0.0D, 8, 10.0D));
        assertEquals(-1, ModeWheelMath.sector(100.0D, 0.0D, 0.0D, 0.0D, 0, 10.0D));
    }

    @Test
    void radialRingSharesInnerOuterAndGapBoundaries() {
        assertEquals(0, ModeWheelMath.sector(0.0D, -100.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.0D));
        assertEquals(-1, ModeWheelMath.sector(0.0D, -20.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.0D));
        assertEquals(-1, ModeWheelMath.sector(0.0D, -200.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.0D));
        assertEquals(-1, ModeWheelMath.sector(100.0D, 0.0D, 0.0D, 0.0D, 4, 50.0D, 150.0D, 0.1D));
    }

    @Test
    void layoutFollowsLogicalHudSizeAndCrowding() {
        ModeWheelMath.Layout normal = ModeWheelMath.layout(854, 480, 4);
        ModeWheelMath.Layout scaled = ModeWheelMath.layout(427, 240, 4);
        ModeWheelMath.Layout crowded = ModeWheelMath.layout(854, 480, 12);

        assertTrue(scaled.outerRadius() < normal.outerRadius());
        assertTrue(scaled.innerRadius() < normal.innerRadius());
        assertTrue(crowded.outerRadius() < normal.outerRadius());
        assertEquals(normal.outerRadius() * 0.36D, normal.innerRadius(), 0.0001D);
        assertEquals(normal.outerRadius() + Math.max(5.0D, normal.outerRadius() * 0.045D), normal.backdropRadius(), 0.0001D);
    }

    @Test
    void layoutKeepsHitGeometryInsideRenderedRingAcrossCounts() {
        for (int count : new int[]{2, 3, 4, 6, 12}) {
            ModeWheelMath.Layout layout = ModeWheelMath.layout(854, 480, count);
            for (int index = 0; index < count; index++) {
                double angle = ModeWheelMath.sectorCenterAngle(index, count);
                double x = layout.centerX() + Math.cos(angle) * layout.nodeRadius();
                double y = layout.centerY() + Math.sin(angle) * layout.nodeRadius();
                assertEquals(index, ModeWheelMath.sector(x, y, layout.centerX(), layout.centerY(), count,
                        layout.innerRadius(), layout.outerRadius(), layout.gapRadians()));
            }
        }
    }

    @Test
    void longLabelsRespectTheWidthBudgetEvenAtSmallHudSizes() {
        for (int height : new int[]{240, 480, 720}) {
            var layout = ModeWheelMath.layout(854, height, 8);
            double width = layout.nodeRadius() * 0.76D;
            for (double textWidth : new double[]{20, 90, 300}) {
                double scale = ModeWheelMath.fitTextScale(textWidth, layout.textScale(), width);
                assertTrue(scale > 0 && scale <= layout.textScale());
                assertTrue(scale * textWidth <= width + 0.0001);
            }
        }
    }

    @Test
    void theEmptyHandNoticeStaysAboveTheBadgeWheelAndSurvivalHudThroughoutThePulse() {
        for (int height = 240; height <= 1080; height++) {
            var layout = ModeWheelMath.layout(height * 16 / 9, height, 4);
            var header = ModeWheelMath.header(layout);
            int top = header.badgeY() - header.halfHeight();
            int bottom = header.badgeY() + header.halfHeight() + 1;
            assertTrue(header.noticeTop() >= 0);
            assertTrue(header.noticeTextY() > header.noticeTop());
            assertTrue(header.noticeTextY() + 10 * layout.textScale() <= header.noticeBottom());
            assertTrue(header.noticeBottom() < layout.centerY() + (top - layout.centerY()) * 1.025);
            assertTrue(bottom < layout.centerY() - layout.backdropRadius());
            assertTrue(header.noticeBottom() < height - 64);
        }
    }

    @Test
    void bothGuiScalesKeepFullSizeTextAndCheckMarksAt854By480() {
        for (int gui : new int[]{1, 2}) {
            var layout = ModeWheelMath.layout(854 / gui, 480 / gui, 2);
            var node = ModeWheelMath.node(layout, 2, 1, true, true);
            assertEquals(2.0, layout.textScale() * gui, 0.001);
            assertEquals(10, node.checkRadius() * gui);
            assertTrue(ModeWheelMath.fitTextScale(36, layout.textScale(), node.labelWidth()) * gui >= 1.99);
            assertTrue(ModeWheelMath.fitTextScale(50, layout.textScale(), node.labelWidth()) * gui >= 1.45);
            assertTrue(node.labelY() + 9 * layout.textScale() < node.valueY());
            assertTrue(node.iconY() + 8 * layout.iconScale() * 1.03 < node.labelY());
        }
    }

    @Test
    void shortLabelsStayPutAndAnOddAdvanceCanMoveWithoutShrinking() {
        for (int gui : new int[]{1, 2}) {
            var layout = ModeWheelMath.layout(854 / gui, 480 / gui, 2);
            var node = ModeWheelMath.node(layout, 2, 0, false, true);
            var shortLine = ModeWheelMath.label(layout, node, false, node.labelY(), 29);
            assertEquals(node.labelX(), shortLine.anchorX());
            assertEquals(layout.textScale(), shortLine.scaleX());
            assertEquals(layout.textScale(), shortLine.scaleY());
            // Integer -33 / 2 leaves 17 units on the right. Repositioning alone is enough.
            var oddLine = ModeWheelMath.label(layout, node, false, node.labelY(), 33);
            assertTrue(oddLine.anchorX() < node.labelX());
            assertEquals(layout.textScale(), oddLine.scaleX());
            assertEquals(layout.textScale(), oddLine.scaleY());
        }
    }

    @Test
    void longLabelsClearThePaintedArcAndHighlightAfterPixelRounding() {
        for (int gui : new int[]{1, 2}) {
            var layout = ModeWheelMath.layout(854 / gui, 480 / gui, 2);
            for (int index = 0; index < 2; index++) {
                for (boolean group : new boolean[]{false, true}) {
                    var node = ModeWheelMath.node(layout, 2, index, group, true);
                    var unchecked = ModeWheelMath.node(layout, 2, index, group, false);
                    for (int y : group ? new int[]{node.labelY(), node.valueY()} : new int[]{node.labelY()}) {
                        for (int length : new int[]{29, 33, 36, 49, 50, 51, 80}) {
                            var line = ModeWheelMath.label(layout, node, group, y, length);
                            assertEquals(line, ModeWheelMath.label(layout, unchecked, group, y, length));
                            assertEquals(ModeWheelMath.fitTextScale(length, layout.textScale(), node.labelWidth()), line.scaleY());
                            assertTrue(line.scaleX() <= line.scaleY() && line.scaleX() >= .88 * line.scaleY());
                            double start = line.anchorX() - (length / 2) * line.scaleX();
                            double left = Math.round(start * gui) - layout.centerX() * gui;
                            double right = Math.round((start + length * line.scaleX()) * gui) - layout.centerX() * gui;
                            double top = Math.round((y - line.scaleY() - layout.centerY()) * gui);
                            double bottom = Math.round((y + 9 * line.scaleY() - layout.centerY()) * gui);
                            double minY = Math.max(0, Math.max(top, -bottom));
                            double maxY = Math.max(Math.abs(top), Math.abs(bottom));
                            double inner = layout.outerRadius() * gui * (group ? .367 : .388);
                            double outer = layout.outerRadius() * gui * .963;
                            assertTrue(Math.hypot(Math.min(Math.abs(left), Math.abs(right)), minY) >= inner + 1.5);
                            assertTrue(Math.hypot(Math.max(Math.abs(left), Math.abs(right)), maxY) <= outer - 1.5);
                        }
                    }
                }
            }
        }
    }

    @Test
    void entryContentsStayInTheHitSectorAndClearTheHubEvenAtFullHover() {
        for (int height : new int[]{240, 241, 270, 320, 360, 479, 480, 540, 720, 1080}) {
            for (int count : new int[]{2, 3, 4, 6}) {
                var layout = ModeWheelMath.layout(height * 16 / 9, height, count);
                for (int index = 0; index < count; index++) {
                    for (boolean group : new boolean[]{false, true}) {
                        if (group && !(count == 2 || count == 3 && index == 2)) continue;
                        for (boolean checked : new boolean[]{false, true}) {
                            var node = ModeWheelMath.node(layout, count, index, group, checked);
                            double halfIcon = 8 * layout.iconScale() * 1.03;
                            if (checked) {
                                assertTrue(node.iconX() + halfIcon < node.checkX() - node.checkRadius());
                                for (int a = 0; a < 360; a += 10) {
                                    inside(layout, count, index, node.checkX() + node.checkRadius() * Math.cos(Math.toRadians(a)),
                                            node.iconY() + node.checkRadius() * Math.sin(Math.toRadians(a)));
                                }
                            }
                            for (int side : new int[]{-1, 1}) {
                                double edge = node.labelX() + side * node.labelWidth() / 2;
                                inside(layout, count, index, edge, node.labelY());
                                inside(layout, count, index, edge, (group ? node.valueY() : node.labelY()) + Math.ceil(10 * layout.textScale()));
                                inside(layout, count, index, node.iconX() + side * halfIcon, node.iconY() - halfIcon);
                                inside(layout, count, index, node.iconX() + side * halfIcon, node.iconY() + halfIcon);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void inside(ModeWheelMath.Layout layout, int count, int index, double x, double y) {
        assertEquals(index, ModeWheelMath.sector(x, y, layout.centerX(), layout.centerY(), count,
                layout.innerRadius(), layout.outerRadius(), layout.gapRadians()));
    }

    @Test
    void catalogueKeepsPickaxeGroupsIndependent() {
        ModeWheelCatalog.ItemSpec pickaxe = ModeWheelCatalog.item("infinity_pickaxe").orElseThrow();
        assertEquals(2, pickaxe.groups().size());
        assertEquals(2, pickaxe.group("mining").orElseThrow().modes().size());
        assertEquals(2, pickaxe.group("collection").orElseThrow().modes().size());
        assertEquals(true, pickaxe.contains("mining", "infinity_pickaxe_hammer"));
        assertEquals(false, pickaxe.contains("mining", "infinity_pickaxe_silk_touch"));
    }
}
