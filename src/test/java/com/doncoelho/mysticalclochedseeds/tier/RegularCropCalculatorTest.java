package com.doncoelho.mysticalclochedseeds.tier;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RegularCropCalculatorTest {
    @Test
    void defaultWheatCurve() {
        int[] times = {640, 1164, 1600, 1969, 2286, 2560, 2800};
        for (int tier = 0; tier <= 6; tier++) {
            int batch = RegularCropCalculator.batchMultiplier(tier, 1);
            assertEquals(tier + 1, batch);
            assertEquals(times[tier], RegularCropCalculator.growthTime(640, tier, 1, 0.10));
            assertEquals(new RegularCropCalculator.Output(2 * batch, 0),
                    RegularCropCalculator.expectedOutput(2, 1, batch));
        }
    }

    @Test
    void secondarySeedExpectation() {
        for (int batch = 1; batch <= 7; batch++) {
            var wheat = RegularCropCalculator.expectedOutput(1, .25f, batch);
            var hemp = RegularCropCalculator.expectedOutput(1, .50f, batch);
            assertEquals(batch * .25, wheat.guaranteed() + wheat.extraChance(), 0.000001);
            assertEquals(batch * .50, hemp.guaranteed() + hemp.extraChance(), 0.000001);
        }
        assertEquals(new RegularCropCalculator.Output(1, .75f),
                RegularCropCalculator.expectedOutput(1, .25f, 7));
        assertEquals(new RegularCropCalculator.Output(3, .50f),
                RegularCropCalculator.expectedOutput(1, .50f, 7));
    }

    @Test
    void zeroEfficiencyKeepsOriginalThroughput() {
        assertEquals(4480, RegularCropCalculator.growthTime(640, 6, 1, 0));
    }
}
