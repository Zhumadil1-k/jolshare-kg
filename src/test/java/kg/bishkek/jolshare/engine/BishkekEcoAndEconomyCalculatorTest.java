package kg.bishkek.jolshare.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BishkekEcoAndEconomyCalculatorTest {
    @Test
    void calculatesSavingsCommissionFuelContributionAndAvoidedEmissions() {
        var result = new BishkekEcoAndEconomyCalculator().calculate(110, 7.2);
        assertEquals(190, result.passengerSavingSom());
        assertEquals(17, result.platformRevenueSom());
        assertEquals(94, result.driverFuelContributionSom());
        assertEquals(864, result.savedCo2Grams());
    }
}
