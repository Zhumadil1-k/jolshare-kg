package kg.bishkek.jolshare.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Entity
@Table(name = "corridor_routes")
@Getter
@Setter
@NoArgsConstructor
public class CorridorRoute {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private CommuterProfile driver;

    @NotBlank
    private String originDistrict;

    @NotBlank
    private String destinationHub;

    @Column(nullable = false)
    private double originLat;
    @Column(nullable = false)
    private double originLng;
    @Column(nullable = false)
    private double destLat;
    @Column(nullable = false)
    private double destLng;

    @Column(nullable = false)
    private LocalTime departureTime;

    @Min(0)
    @Max(7)
    private int freeSeats;

    @Min(50)
    @Max(500)
    private int seatPriceSom;

    @Positive
    private double totalDistanceKm;

    private Double pickupLat;
    private Double pickupLng;
    @Column(length = 240)
    private String pickupHint;

    public CorridorRoute(CommuterProfile driver, String originDistrict, String destinationHub,
                         double originLat, double originLng, double destLat, double destLng,
                         LocalTime departureTime, int freeSeats, int seatPriceSom, double totalDistanceKm) {
        this(driver, originDistrict, destinationHub, originLat, originLng, destLat, destLng,
                departureTime, freeSeats, seatPriceSom, totalDistanceKm,
                originLat, originLng, "у начальной точки маршрута");
    }

    public CorridorRoute(CommuterProfile driver, String originDistrict, String destinationHub,
                         double originLat, double originLng, double destLat, double destLng,
                         LocalTime departureTime, int freeSeats, int seatPriceSom, double totalDistanceKm,
                         double pickupLat, double pickupLng, String pickupHint) {
        this.driver = driver;
        this.originDistrict = originDistrict;
        this.destinationHub = destinationHub;
        this.originLat = originLat;
        this.originLng = originLng;
        this.destLat = destLat;
        this.destLng = destLng;
        this.departureTime = departureTime;
        this.freeSeats = freeSeats;
        this.seatPriceSom = seatPriceSom;
        this.totalDistanceKm = totalDistanceKm;
        this.pickupLat = pickupLat;
        this.pickupLng = pickupLng;
        this.pickupHint = pickupHint;
    }
}
