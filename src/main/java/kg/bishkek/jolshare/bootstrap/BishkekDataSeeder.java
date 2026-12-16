package kg.bishkek.jolshare.bootstrap;

import kg.bishkek.jolshare.domain.CommuterProfile;
import kg.bishkek.jolshare.domain.CommuterProfile.MemberType;
import kg.bishkek.jolshare.domain.CorridorRoute;
import kg.bishkek.jolshare.domain.SeatReservation;
import kg.bishkek.jolshare.engine.BishkekEcoAndEconomyCalculator;
import kg.bishkek.jolshare.repository.CommuterProfileRepository;
import kg.bishkek.jolshare.repository.CorridorRouteRepository;
import kg.bishkek.jolshare.repository.SeatReservationRepository;
import kg.bishkek.jolshare.service.DocumentVerificationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
public class BishkekDataSeeder implements CommandLineRunner {
    private final CommuterProfileRepository profiles;
    private final CorridorRouteRepository routes;
    private final SeatReservationRepository reservations;
    private final BishkekEcoAndEconomyCalculator calculator;
    private final DocumentVerificationService documentVerification;

    public BishkekDataSeeder(CommuterProfileRepository profiles, CorridorRouteRepository routes,
                             SeatReservationRepository reservations,
                             BishkekEcoAndEconomyCalculator calculator,
                             DocumentVerificationService documentVerification) {
        this.profiles = profiles;
        this.routes = routes;
        this.reservations = reservations;
        this.calculator = calculator;
        this.documentVerification = documentVerification;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (routes.count() > 0) return;

        List<CommuterProfile> drivers = profiles.saveAll(List.of(
                demoDriver("Айбек Садыков", "Бишкек, Арча-Бешик", 96, "Toyota Prius", "01 KG 555 BSH", "AN0000001", "KG00000001", "/images/driver-aibek.svg"),
                demoDriver("Айдана Осмонова", "Бишкек, жилмассив Джал", 94, "Honda Fit", "01 KG 284 ABC", "AN0000002", "KG00000002", "/images/driver-aidana.svg"),
                demoDriver("Бакыт Токтогулов", "Бишкек, Восток-5", 95, "Hyundai Sonata", "01 KG 713 DCE", "AN0000003", "KG00000003", "/images/driver-bakyt.svg"),
                demoDriver("Нурзат Ибраимова", "Бишкек, мкр. Асанбай", 99, "Toyota Aqua", "01 KG 421 FGH", "AN0000004", "KG00000004", "/images/driver-nurzat.svg"),
                demoDriver("Эрмек Жумабеков", "Бишкек, Ак-Орго", 92, "Kia Rio", "01 KG 806 JKL", "AN0000005", "KG00000005", "/images/driver-ermek.svg")
        ));
        CommuterProfile passenger = profiles.save(demoPassenger());

        List<CorridorRoute> seededRoutes = routes.saveAll(List.of(
                route(drivers.get(0), "Арча-Бешик", "ЦУМ", 42.8358, 74.5244, 42.8755, 74.6075, "08:10", 2, 110, 9.2),
                route(drivers.get(1), "мкр. Джал", "ТРЦ Дордой Плаза", 42.8176, 74.5636, 42.8834, 74.6144, "08:25", 3, 120, 9.1),
                route(drivers.get(2), "Восток-5", "Филармония", 42.8592, 74.6370, 42.8732, 74.5963, "08:40", 2, 100, 4.7),
                route(drivers.get(3), "Асанбай", "Ошский рынок", 42.8307, 74.6201, 42.8620, 74.5796, "08:55", 1, 130, 5.4),
                route(drivers.get(4), "Ак-Орго", "Моссовет", 42.8355, 74.4775, 42.8705, 74.6108, "09:05", 3, 90, 11.4)
        ));

        CorridorRoute demoRoute = seededRoutes.get(0);
        var economics = calculator.calculate(demoRoute.getSeatPriceSom(), demoRoute.getTotalDistanceKm());
        demoRoute.setFreeSeats(demoRoute.getFreeSeats() - 1);
        routes.save(demoRoute);
        reservations.save(new SeatReservation(demoRoute, passenger, 42.8320, 74.6090, 0,
                economics.platformRevenueSom(), economics.savedCo2Grams(), economics.passengerSavingSom(),
                economics.driverFuelContributionSom(), LocalDateTime.now().minusMinutes(18)));
    }

    private CorridorRoute route(CommuterProfile driver, String district, String hub,
                                double originLat, double originLng, double destLat, double destLng,
                                String departure, int seats, int price, double distanceKm) {
        return new CorridorRoute(driver, district, hub, originLat, originLng, destLat, destLng,
                LocalTime.parse(departure), seats, price, distanceKm);
    }

    private CommuterProfile demoDriver(String name, String neighborhood, int trustScore, String car,
                                       String plate, String fakePassportNumber, String fakeLicenseNumber,
                                       String photoUrl) {
        CommuterProfile profile = new CommuterProfile(name, MemberType.DRIVER, neighborhood,
                trustScore, car, plate);
        var idStamp = documentVerification.verifyIdPassport(fakePassportNumber);
        var licenseStamp = documentVerification.verifyDriverLicense(fakeLicenseNumber);
        profile.setIdPassportFingerprint(idStamp.fingerprint());
        profile.setIdPassportLastFour(idStamp.lastFour());
        profile.setIdVerified(true);
        profile.setDriverLicenseFingerprint(licenseStamp.fingerprint());
        profile.setDriverLicenseLastFour(licenseStamp.lastFour());
        profile.setLicenseVerified(true);
        profile.setPhotoUrl(photoUrl);
        return profile;
    }

    private CommuterProfile demoPassenger() {
        CommuterProfile profile = new CommuterProfile("Элдияр Маматкулов", MemberType.PASSENGER,
                "Бишкек, центр", 93, null, null);
        var idStamp = documentVerification.verifyIdPassport("AN0000006");
        profile.setIdPassportFingerprint(idStamp.fingerprint());
        profile.setIdPassportLastFour(idStamp.lastFour());
        profile.setIdVerified(true);
        return profile;
    }
}
