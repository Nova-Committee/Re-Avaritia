package committee.nova.mods.avaritia.client;

import committee.nova.mods.avaritia.common.mode.ModeWheelCatalog;
import committee.nova.mods.avaritia.common.mode.ModeWheelMath;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import static committee.nova.mods.avaritia.client.ModeWheelSurface.*;
import static org.junit.jupiter.api.Assertions.*;

class ModeWheelSurfaceTest {
    private static final int[] COUNTS = {2, 3, 4, 6};
    private static final long MS = 1_000_000L;

    private static BufferedImage atlas(int count) throws IOException {
        String file = "/assets/avaritia/textures/gui/mode_wheel_" + count + ".png";
        try (var stream = ModeWheelSurfaceTest.class.getResourceAsStream(file);
             var metadata = ModeWheelSurfaceTest.class.getResourceAsStream(file + ".mcmeta")) {
            assertNotNull(stream, file);
            assertNotNull(metadata, file);
            assertTrue(new String(metadata.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).contains("\"blur\": true"));
            var texture = ImageIO.read(stream);
            assertEquals(WIDTH, texture.getWidth());
            assertEquals(HEIGHT, texture.getHeight());
            return texture;
        }
    }

    @Test
    void everyReachablePageHasAnAtlas() {
        var counts = new HashSet<Integer>();
        for (var item : ModeWheelCatalog.items().values()) {
            var menu = new ModeWheelMenu(item);
            counts.add(menu.size());
            for (int i = 0; i < menu.size(); i++) {
                if (menu.entry(i).submenu()) counts.add(menu.entry(i).source().modes().size());
            }
        }
        assertEquals(Set.of(2, 3, 4, 6), counts);
    }

    @Test
    void diskHasContinuousCoverageSmoothEdgesAndDistinctRimHues() throws IOException {
        for (int count : COUNTS) {
            var texture = atlas(count);
            var alpha = new HashSet<Integer>();
            var rim = new HashSet<Integer>();
            for (int y = -HALF; y < HALF; y++) for (int x = -HALF; x < HALF; x++) {
                int color = texture.getRGB(HALF + x, HALF + y);
                double radius = Math.hypot(x + .5, y + .5);
                if (radius < RADIUS - .71) assertEquals(255, color >>> 24);
                if (radius > RADIUS + .71) assertEquals(0, color);
                if (Math.abs(radius - RADIUS) < 1) alpha.add(color >>> 24);
                if (Math.abs(radius - RADIUS * .985) < .45) rim.add(color);
            }
            assertTrue(alpha.size() >= 8);
            assertTrue(rim.size() > 256);
            assertEquals(0xff0b1627, texture.getRGB(HALF, HALF - RADIUS / 2));
            assertTrue((texture.getRGB(HALF, HALF) & 255) > 220);
        }
    }

    @Test
    void projectedFramesKeepTheHingeAndNeighborsFixedWhileTheTipRises() throws IOException {
        for (int count : COUNTS) {
            var texture = atlas(count);
            var layout = ModeWheelMath.layout(854, 480, count);
            int lastTip = RADIUS - 1;
            for (int frame = 1; frame <= STEPS; frame++) {
                int cell = 1 + frame;
                int u = cell % 8 * HALF, v = cell / 8 * HALF * 2 + HALF;
                int hinge = HALF, tip = -1;
                for (int y = -HALF; y < HALF; y++) for (int x = 0; x < HALF; x++) {
                    int color = texture.getRGB(u + x, v + y);
                    if (color >>> 24 == 0) continue;
                    double radius = Math.hypot(x + .5, y + .5);
                    assertTrue(radius >= RADIUS * .36 - .71);
                    assertTrue(Math.abs(Math.atan2(y + .5, x + .5)) < Math.PI / count);
                    if (y == 0 && color >>> 24 >= 200) {
                        hinge = Math.min(hinge, x);
                        tip = x;
                    }
                }
                assertEquals(.36 * RADIUS, hinge, 1);
                assertTrue(tip >= lastTip);
                lastTip = tip;
                double angle = Math.toRadians(7.5 * frame / STEPS);
                double expected = (.36 + .64 * Math.cos(angle)) / (1 - .64 * Math.sin(angle) / (410.0 / 224));
                assertEquals(expected * RADIUS, tip + 1, 1);
            }
            assertTrue(lastTip >= RADIUS + 5);
            for (int i = 0; i < count; i++) {
                double angle = ModeWheelMath.sectorCenterAngle(i, count);
                for (double r : new double[]{layout.nodeRadius(), layout.outerRadius() * 1.02}) {
                    assertEquals(r > layout.outerRadius() ? -1 : i, ModeWheelMath.sector(r * Math.cos(angle),
                            r * Math.sin(angle), 0, 0, count, layout.innerRadius(), layout.outerRadius(), layout.gapRadians()));
                }
            }
        }
    }

    @Test
    void animationReversesAtItsActualHeightAndStopsOnTime() {
        var surface = new ModeWheelSurface(3);
        surface.advance(1, 0);
        surface.advance(2, 35 * MS);
        assertEquals(1 - 8 / 27.0, surface.lift(1), 1e-10);
        assertEquals(0, surface.lift(2));
        surface.advance(1, 54 * MS);
        double reversed = surface.lift(1);
        assertEquals((1 - 8 / 27.0) * .512, reversed, 1e-10);
        assertTrue(surface.lift(2) > 0);
        surface.advance(1, 54 * MS);
        assertEquals(reversed, surface.lift(1));
        surface.advance(1, 158 * MS);
        assertTrue(surface.lift(1) < 1);
        surface.advance(1, 159 * MS);
        assertEquals(1, surface.lift(1));
        assertEquals(0, surface.lift(2));
        surface.advance(-1, 160 * MS);
        surface.advance(-1, 254 * MS);
        assertTrue(surface.lift(1) > 0);
        surface.advance(-1, 255 * MS);
        assertEquals(0, surface.lift(1));
    }

    @Test
    void fastSweepSettlesOnOneSliceAndSavedArcAlwaysRendersLast() throws IOException {
        for (int count : COUNTS) {
            var texture = atlas(count);
            var surface = new ModeWheelSurface(count);
            boolean[] saved = new boolean[count];
            saved[count - 1] = true;
            var before = saved.clone();
            for (int step = 0; step < 60; step++) surface.advance(step % count, step * 12 * MS);
            surface.advance(count - 1, 900 * MS);
            var layers = new ArrayList<Integer>();
            surface.draw((angle, x, y, u, v, w, h) -> {
                assertTrue(u >= 0 && v >= 0 && u + w <= WIDTH && v + h <= HEIGHT);
                if (x == 0) assertEquals(ModeWheelMath.sectorCenterAngle(count - 1, count), angle, .00001);
                layers.add(v / (2 * HALF) * 8 + u / HALF);
                if (w == HALF / 2) assertEquals(0xff00b9b6, texture.getRGB(u + 65, v - y));
            }, saved);
            assertEquals(java.util.List.of(0, 1 + STEPS, ARC), layers);
            for (int i = 0; i < count; i++) assertEquals(i == count - 1 ? 1 : 0, surface.lift(i));
            var a = ModeWheelMath.layout(854, 480, count);
            var b = ModeWheelMath.layout(427, 240, count);
            assertEquals(surface.offset(a, count - 1), 2 * surface.offset(b, count - 1), .00001);
            assertTrue(surface.offset(a, count - 1) > 1);
            assertArrayEquals(before, saved);
        }
    }

    @Test
    void sameSizeSubmenuBackHandReplacementAndReopeningBeginFlat() {
        var spec = ModeWheelCatalog.item("infinity_pickaxe").orElseThrow();
        var menu = new ModeWheelMenu(spec);
        for (int i = 0; i < 2; i++) {
            var original = menu.surface();
            original.advance(0, 0);
            original.advance(0, 200 * MS);
            assertEquals(1, original.lift(0));
            menu.point(i == 0 ? 257 : 213, 120, ModeWheelMath.layout(427, 240, 2));
            menu.press();
            assertEquals(ModeWheelMenu.Action.PAGE, menu.activate(true));
            assertNotSame(original, menu.surface());
            assertEquals(0, menu.surface().lift(0));
            assertEquals(-1, menu.selected());
        }
        menu.surface().advance(0, 0);
        menu.surface().advance(0, 200 * MS);
        assertEquals(0, new ModeWheelMenu(spec).surface().lift(0));
    }
}
