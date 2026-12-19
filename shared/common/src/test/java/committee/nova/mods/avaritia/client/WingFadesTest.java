package committee.nova.mods.avaritia.client;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WingFadesTest {
    @Test
    void advancesAtClientTickRateAndReversesFromCurrentAlpha() {
        WingFades<Object> fades = new WingFades<>();
        Object world = new Object();
        Object player = new Object();

        fades.tick(world, 1, List.of(player), ignored -> true, ignored -> true);
        assertEquals(0.0F, fades.alpha(player, 0.0F), 0.0001F);
        assertEquals(1.0F / 6.0F, fades.alpha(player, 1.0F), 0.0001F);

        fades.tick(world, 2, List.of(player), ignored -> true, ignored -> true);
        fades.tick(world, 3, List.of(player), ignored -> true, ignored -> false);
        assertEquals(2.0F / 6.0F, fades.alpha(player, 0.0F), 0.0001F);
        assertEquals(1.0F / 6.0F, fades.alpha(player, 1.0F), 0.0001F);

        fades.tick(world, 4, List.of(player), ignored -> true, ignored -> true);
        assertEquals(1.0F / 6.0F, fades.alpha(player, 0.0F), 0.0001F);
        assertEquals(2.0F / 6.0F, fades.alpha(player, 1.0F), 0.0001F);
    }

    @Test
    void clearsWhenWorldChangesAndWhenEquipmentIsRemoved() {
        WingFades<Object> fades = new WingFades<>();
        Object world = new Object();
        Object nextWorld = new Object();
        Object player = new Object();

        fades.tick(world, 1, List.of(player), ignored -> true, ignored -> true);
        fades.tick(world, 2, List.of(player), ignored -> false, ignored -> true);
        assertEquals(0.0F, fades.alpha(player, 0.0F), 0.0001F);

        fades.tick(world, 3, List.of(player), ignored -> true, ignored -> true);
        fades.tick(nextWorld, 1, List.of(player), ignored -> true, ignored -> false);
        assertEquals(0.0F, fades.alpha(player, 0.0F), 0.0001F);
    }
}
