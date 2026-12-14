package committee.nova.mods.avaritia.common.menu;

import committee.nova.mods.avaritia.core.io.EnergyStorage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChannelEnergyActionTest {
    @Test
    void onlyPlainFeClicksAndShiftClicksCanTransfer() {
        for (int action = -1; action <= 10; action++) {
            assertEquals(action >= 0 && action <= 3, ChannelEnergyAction.supports("avaritia:forge_energy", action));
            assertFalse(ChannelEnergyAction.supports("avaritia:forge_energy#tag", action));
            assertFalse(ChannelEnergyAction.supports("legacy.RF", action));
            assertFalse(ChannelEnergyAction.supports("test:eu", action));
            assertFalse(ChannelEnergyAction.supports("minecraft:diamond", action));
        }
    }

    @Test
    void ordinaryClickHonorsTheChannelAndSingleCallLimits() {
        Cell cell = new Cell(100, Integer.MAX_VALUE);
        assertEquals(789, ChannelEnergyAction.move(cell, true, false, 789));
        assertEquals(889, cell.stored);
        assertEquals(7, ChannelEnergyAction.move(cell, false, false, 7));
        assertEquals(882, cell.stored);
        assertEquals(1_000_000, ChannelEnergyAction.move(cell, true, false, Integer.MAX_VALUE));
        assertEquals(1_000_000, ChannelEnergyAction.move(cell, false, false, Integer.MAX_VALUE));
        assertEquals(882, cell.stored);
        assertEquals(4, cell.calls);
    }

    @Test
    void shiftStopsAtCapacityOrTheAttemptLimit() {
        Cell cell = new Cell(0, 2);
        assertEquals(2048, ChannelEnergyAction.move(cell, true, true, Integer.MAX_VALUE));
        assertEquals(1024, cell.calls);
        assertEquals(2048, ChannelEnergyAction.move(cell, false, true, Integer.MAX_VALUE));
        assertEquals(2048, cell.calls);
        assertEquals(0, cell.stored);
        assertEquals(7, ChannelEnergyAction.move(cell, true, true, 7));
        assertEquals(7, ChannelEnergyAction.move(cell, false, true, 789));
        assertEquals(0, cell.stored);
    }

    @Test
    void zeroOrRefusedTransfersStopImmediately() {
        Cell cell = new Cell(100, 0);
        assertEquals(0, ChannelEnergyAction.move(cell, true, true, 789));
        assertEquals(0, ChannelEnergyAction.move(cell, false, true, 789));
        assertEquals(2, cell.calls);
        cell.enabled = false;
        assertEquals(0, ChannelEnergyAction.move(cell, true, false, 789));
        assertEquals(0, ChannelEnergyAction.move(cell, false, false, 789));
        assertEquals(2, cell.calls);
        assertEquals(100, cell.stored);
    }

    private static final class Cell implements EnergyStorage {
        private final int rate;
        private int stored;
        private int calls;
        private boolean enabled = true;

        Cell(int stored, int rate) {
            this.stored = stored;
            this.rate = rate;
        }

        public int receiveEnergy(int amount, boolean simulate) {
            calls++;
            int accepted = Math.min(amount, Math.min(rate, getMaxEnergyStored() - stored));
            if (!simulate) stored += accepted;
            return accepted;
        }

        public int extractEnergy(int amount, boolean simulate) {
            calls++;
            int extracted = Math.min(amount, Math.min(rate, stored));
            if (!simulate) stored -= extracted;
            return extracted;
        }

        public int getEnergyStored() { return stored; }
        public int getMaxEnergyStored() { return Integer.MAX_VALUE; }
        public boolean canExtract() { return enabled; }
        public boolean canReceive() { return enabled; }
    }
}
