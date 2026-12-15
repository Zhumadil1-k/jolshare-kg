package kg.bishkek.jolshare.engine;

import org.springframework.stereotype.Component;

/**
 * Переводит одну общую поездку в понятные участникам и жюри экономические
 * показатели. Все коэффициенты вынесены сюда, чтобы допущения можно было
 * прозрачно объяснить и откалибровать для реального тарифа и автопарка.
 */
@Component
public class BishkekEcoAndEconomyCalculator {
    private static final double PLATFORM_COMMISSION_RATE = 0.15;
    private static final int BISHKEK_PEAK_TAXI_REFERENCE_SOM = 300;
    private static final double SHARED_TRIP_CO2_AVOIDANCE_GRAMS_PER_KM = 120.0;
    private static final double DRIVER_FUEL_SHARE = 0.85;

    public record TripEconomics(int passengerSavingSom, int platformRevenueSom,
                                int driverFuelContributionSom, int savedCo2Grams) {}

    public TripEconomics calculate(int seatPriceSom, double routeDistanceKm) {
        if (seatPriceSom < 0 || !Double.isFinite(routeDistanceKm) || routeDistanceKm < 0) {
            throw new IllegalArgumentException("Цена и расстояние должны быть неотрицательными");
        }
        int commission = (int) Math.round(seatPriceSom * PLATFORM_COMMISSION_RATE);
        int passengerSaving = Math.max(0, BISHKEK_PEAK_TAXI_REFERENCE_SOM - seatPriceSom);
        int co2Avoided = (int) Math.round(routeDistanceKm * SHARED_TRIP_CO2_AVOIDANCE_GRAMS_PER_KM);
        return new TripEconomics(passengerSaving, commission,
                (int) Math.round(seatPriceSom * DRIVER_FUEL_SHARE), co2Avoided);
    }
}
