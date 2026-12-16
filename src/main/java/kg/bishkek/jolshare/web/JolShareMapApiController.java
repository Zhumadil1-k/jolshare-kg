package kg.bishkek.jolshare.web;

import kg.bishkek.jolshare.repository.CorridorRouteRepository;
import kg.bishkek.jolshare.repository.SeatReservationRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api")
public class JolShareMapApiController {
    private final CorridorRouteRepository routes;
    private final SeatReservationRepository reservations;

    public JolShareMapApiController(CorridorRouteRepository routes, SeatReservationRepository reservations) {
        this.routes = routes;
        this.reservations = reservations;
    }

    @GetMapping("/routes")
    @Transactional(readOnly = true)
    public List<RouteMapItem> routes() {
        return routes.findAll().stream().map(route -> new RouteMapItem(
                route.getId(), route.getOriginDistrict(), route.getDestinationHub(),
                route.getOriginLat(), route.getOriginLng(), route.getDestLat(), route.getDestLng(),
                route.getPickupLat(), route.getPickupLng(), route.getPickupHint(),
                route.getDepartureTime(), route.getFreeSeats(), route.getSeatPriceSom(),
                route.getDriver().getFullName(), route.getDriver().getCommunityArea(),
                route.getDriver().getTrustScore(), route.getDriver().isIdVerified(),
                route.getDriver().isLicenseVerified(), route.getDriver().getPhotoUrl())).toList();
    }

    @GetMapping("/reservations")
    @Transactional(readOnly = true)
    public List<ReservationMapItem> reservations() {
        return reservations.findAll().stream().map(item -> new ReservationMapItem(
                item.getId(), item.getRoute().getId(), item.getPickupLat(), item.getPickupLng(),
                item.getSavedCo2Grams(), item.getPassengerSavingSom(), item.getReservedAt())).toList();
    }

    public record RouteMapItem(Long id, String originDistrict, String destinationHub,
                               double originLat, double originLng, double destLat, double destLng,
                               Double pickupLat, Double pickupLng, String pickupHint,
                               LocalTime departureTime, int freeSeats, int seatPriceSom,
                               String driverName, String communityArea, int trustScore,
                               boolean idVerified, boolean licenseVerified, String driverPhotoUrl) {}

    public record ReservationMapItem(Long id, Long routeId, double pickupLat, double pickupLng,
                                     int savedCo2Grams, int passengerSavingSom, LocalDateTime reservedAt) {}
}
