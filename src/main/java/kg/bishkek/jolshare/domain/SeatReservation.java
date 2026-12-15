package kg.bishkek.jolshare.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "seat_reservations")
@Getter
@Setter
@NoArgsConstructor
public class SeatReservation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private CorridorRoute route;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private CommuterProfile passenger;

    @Column(nullable = false)
    private double pickupLat;
    @Column(nullable = false)
    private double pickupLng;
    @Column(nullable = false)
    private double detourDistanceMeters;
    @Column(nullable = false)
    private int platformRevenueSom;
    @Column(nullable = false)
    private int savedCo2Grams;
    @Column(nullable = false)
    private int passengerSavingSom;
    @Column(nullable = false)
    private int driverFuelContributionSom;
    @Column(nullable = false)
    private LocalDateTime reservedAt;

    public SeatReservation(CorridorRoute route, CommuterProfile passenger, double pickupLat, double pickupLng,
                          double detourDistanceMeters, int platformRevenueSom, int savedCo2Grams,
                          int passengerSavingSom, int driverFuelContributionSom, LocalDateTime reservedAt) {
        this.route = route;
        this.passenger = passenger;
        this.pickupLat = pickupLat;
        this.pickupLng = pickupLng;
        this.detourDistanceMeters = detourDistanceMeters;
        this.platformRevenueSom = platformRevenueSom;
        this.savedCo2Grams = savedCo2Grams;
        this.passengerSavingSom = passengerSavingSom;
        this.driverFuelContributionSom = driverFuelContributionSom;
        this.reservedAt = reservedAt;
    }
}
