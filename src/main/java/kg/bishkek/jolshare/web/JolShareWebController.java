package kg.bishkek.jolshare.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import kg.bishkek.jolshare.domain.CommuterProfile;
import kg.bishkek.jolshare.domain.CommuterProfile.MemberType;
import kg.bishkek.jolshare.domain.CorridorRoute;
import kg.bishkek.jolshare.domain.SeatReservation;
import kg.bishkek.jolshare.engine.BishkekEcoAndEconomyCalculator;
import kg.bishkek.jolshare.engine.GeoCorridorMatcher;
import kg.bishkek.jolshare.repository.CommuterProfileRepository;
import kg.bishkek.jolshare.repository.CorridorRouteRepository;
import kg.bishkek.jolshare.repository.SeatReservationRepository;
import kg.bishkek.jolshare.service.DocumentVerificationService;
import kg.bishkek.jolshare.service.DriverPhotoStorageService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Controller
@Validated
public class JolShareWebController {
    private static final String AUTH_PROFILE_ID = "jolshareProfileId";
    private static final double BISHKEK_MIN_LAT = 42.74;
    private static final double BISHKEK_MAX_LAT = 42.96;
    private static final double BISHKEK_MIN_LNG = 74.45;
    private static final double BISHKEK_MAX_LNG = 74.75;

    private final CorridorRouteRepository routes;
    private final CommuterProfileRepository profiles;
    private final SeatReservationRepository reservations;
    private final GeoCorridorMatcher matcher;
    private final BishkekEcoAndEconomyCalculator calculator;
    private final DocumentVerificationService documentVerification;
    private final DriverPhotoStorageService photoStorage;
    private final PasswordEncoder passwordEncoder;

    public JolShareWebController(CorridorRouteRepository routes, CommuterProfileRepository profiles,
                                 SeatReservationRepository reservations, GeoCorridorMatcher matcher,
                                 BishkekEcoAndEconomyCalculator calculator,
                                 DocumentVerificationService documentVerification,
                                 DriverPhotoStorageService photoStorage,
                                 PasswordEncoder passwordEncoder) {
        this.routes = routes;
        this.profiles = profiles;
        this.reservations = reservations;
        this.matcher = matcher;
        this.calculator = calculator;
        this.documentVerification = documentVerification;
        this.photoStorage = photoStorage;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/")
    @Transactional(readOnly = true)
    public String home(@RequestParam(defaultValue = "") String q, HttpSession session, Model model) {
        String query = q.trim().toLowerCase();
        List<CorridorRoute> matchingRoutes = routes.findByFreeSeatsGreaterThanOrderByDepartureTimeAsc(0).stream()
                .filter(route -> query.isBlank()
                        || route.getOriginDistrict().toLowerCase().contains(query)
                        || route.getDestinationHub().toLowerCase().contains(query))
                .toList();
        CommuterProfile currentProfile = currentProfile(session);
        model.addAttribute("routes", matchingRoutes);
        model.addAttribute("reservations", reservations.findTop8ByOrderByReservedAtDesc());
        model.addAttribute("co2Kg", reservations.totalSavedCo2Grams() / 1000.0);
        model.addAttribute("platformRevenue", reservations.totalPlatformRevenueSom());
        model.addAttribute("query", q);
        model.addAttribute("currentUser", currentProfile);
        model.addAttribute("canPublishRoute", currentProfile != null
                && currentProfile.getMemberType() == MemberType.DRIVER);
        model.addAttribute("canReserve", currentProfile != null
                && currentProfile.getMemberType() == MemberType.PASSENGER);
        return "home";
    }

    @GetMapping("/register")
    public String registrationForm(Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        model.addAttribute("memberTypes", MemberType.values());
        return "register";
    }

    @PostMapping("/register")
    @Transactional
    public String register(@ModelAttribute("registrationForm") @Valid RegistrationForm form,
                           BindingResult bindingResult,
                           @RequestParam(value = "driverPhoto", required = false) MultipartFile driverPhoto,
                           HttpSession session, Model model) throws IOException {
        if (form.getMemberType() == MemberType.DRIVER) {
            if (form.getDriverLicenseNumber() == null || form.getDriverLicenseNumber().isBlank()) {
                bindingResult.rejectValue("driverLicenseNumber", "required", "Укажите номер водительского удостоверения.");
            }
            if (form.getCarDetails() == null || form.getCarDetails().isBlank()) {
                bindingResult.rejectValue("carDetails", "required", "Укажите марку и модель автомобиля.");
            }
            if (form.getPlateNumber() == null || form.getPlateNumber().isBlank()) {
                bindingResult.rejectValue("plateNumber", "required", "Укажите государственный номер автомобиля.");
            }
        }

        DocumentVerificationService.DocumentStamp idStamp = null;
        DocumentVerificationService.DocumentStamp licenseStamp = null;
        try {
            idStamp = documentVerification.verifyIdPassport(form.getIdPassportNumber());
        } catch (IllegalArgumentException exception) {
            bindingResult.rejectValue("idPassportNumber", "invalid", exception.getMessage());
        }
        if (form.getMemberType() == MemberType.DRIVER
                && form.getDriverLicenseNumber() != null
                && !form.getDriverLicenseNumber().isBlank()) {
            try {
                licenseStamp = documentVerification.verifyDriverLicense(form.getDriverLicenseNumber());
            } catch (IllegalArgumentException exception) {
                bindingResult.rejectValue("driverLicenseNumber", "invalid", exception.getMessage());
            }
        }
        if (form.getMemberType() == MemberType.DRIVER
                && form.getPlateNumber() != null
                && !form.getPlateNumber().isBlank()) {
            try {
                form.setPlateNumber(documentVerification.normalizeVehiclePlate(form.getPlateNumber()));
            } catch (IllegalArgumentException exception) {
                bindingResult.rejectValue("plateNumber", "invalid", exception.getMessage());
            }
        }

        DriverPhotoStorageService.PreparedPhoto preparedPhoto = null;
        if (form.getMemberType() == MemberType.DRIVER && driverPhoto != null && !driverPhoto.isEmpty()) {
            try {
                preparedPhoto = photoStorage.validate(driverPhoto);
            } catch (IllegalArgumentException exception) {
                bindingResult.reject("driverPhoto", exception.getMessage());
            } catch (IOException exception) {
                bindingResult.reject("driverPhoto", "Не удалось прочитать загруженное изображение.");
            }
        }

        if (form.getPhoneNumber() != null && profiles.existsByPhoneNumber(form.getPhoneNumber().trim())) {
            bindingResult.rejectValue("phoneNumber", "duplicate", "Этот номер телефона уже зарегистрирован.");
        }
        if (idStamp != null && profiles.existsByIdPassportFingerprint(idStamp.fingerprint())) {
            bindingResult.rejectValue("idPassportNumber", "duplicate", "Этот ID-паспорт уже использован для регистрации.");
        }
        if (licenseStamp != null && profiles.existsByDriverLicenseFingerprint(licenseStamp.fingerprint())) {
            bindingResult.rejectValue("driverLicenseNumber", "duplicate", "Это водительское удостоверение уже зарегистрировано.");
        }
        if (bindingResult.hasErrors()) {
            form.setPassword(null);
            model.addAttribute("memberTypes", MemberType.values());
            return "register";
        }

        CommuterProfile profile = new CommuterProfile(form.getFullName().trim(), form.getMemberType(),
                "Бишкек, городское сообщество", 92,
                form.getMemberType() == MemberType.DRIVER ? form.getCarDetails().trim() : null,
                form.getMemberType() == MemberType.DRIVER ? form.getPlateNumber() : null);
        profile.setPhoneNumber(form.getPhoneNumber().trim());
        profile.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        profile.setIdPassportFingerprint(idStamp.fingerprint());
        profile.setIdPassportLastFour(idStamp.lastFour());
        profile.setIdVerified(true);
        if (preparedPhoto != null) {
            profile.setPhotoUrl(photoStorage.store(preparedPhoto));
        }

        if (form.getMemberType() == MemberType.DRIVER) {
            profile.setDriverLicenseFingerprint(licenseStamp.fingerprint());
            profile.setDriverLicenseLastFour(licenseStamp.lastFour());
            profile.setLicenseVerified(true);
        }

        CommuterProfile savedProfile = profiles.save(profile);
        session.setAttribute(AUTH_PROFILE_ID, savedProfile.getId());
        return "redirect:/profile";
    }

    @GetMapping("/login")
    public String loginForm(@RequestParam(defaultValue = "false") boolean required, Model model) {
        model.addAttribute("loginRequired", required);
        return "login";
    }

    @PostMapping("/login")
    @Transactional(readOnly = true)
    public String login(@RequestParam String phoneNumber, @RequestParam String password,
                        HttpSession session, Model model) {
        CommuterProfile profile = profiles.findByPhoneNumber(phoneNumber.trim()).orElse(null);
        if (profile == null || profile.getPasswordHash() == null
                || !passwordEncoder.matches(password, profile.getPasswordHash())) {
            model.addAttribute("loginError", "Неверный номер телефона или пароль.");
            return "login";
        }
        session.setAttribute(AUTH_PROFILE_ID, profile.getId());
        return "redirect:/profile";
    }

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public String profile(HttpSession session, Model model) {
        CommuterProfile currentProfile = currentProfile(session);
        if (currentProfile == null) return "redirect:/login";
        model.addAttribute("profile", currentProfile);
        return "profile";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }

    @PostMapping("/reserve/{routeId}")
    @Transactional
    public String reserve(@PathVariable Long routeId,
                          @RequestParam @DecimalMin("-90") @DecimalMax("90") double pickupLat,
                          @RequestParam @DecimalMin("-180") @DecimalMax("180") double pickupLng,
                          HttpSession session, RedirectAttributes redirect) {
        CommuterProfile passenger = currentProfile(session);
        if (passenger == null) return "redirect:/login?required=true";
        if (passenger.getMemberType() != MemberType.PASSENGER) {
            redirect.addFlashAttribute("error", "Бронирование мест доступно из аккаунта пассажира.");
            return "redirect:/";
        }

        CorridorRoute route = routes.findById(routeId)
                .orElseThrow(() -> new IllegalArgumentException("Маршрут не найден"));
        if (route.getFreeSeats() < 1) {
            redirect.addFlashAttribute("error", "На этом маршруте уже нет свободных мест.");
            return "redirect:/";
        }
        var match = matcher.match(pickupLat, pickupLng, route.getOriginLat(), route.getOriginLng(),
                route.getDestLat(), route.getDestLng());
        if (!match.withinPickupCorridor()) {
            redirect.addFlashAttribute("error", "Точка посадки дальше 600 м от маршрута. Выберите точку ближе к линии.");
            return "redirect:/";
        }
        var economics = calculator.calculate(route.getSeatPriceSom(), route.getTotalDistanceKm());
        reservations.save(new SeatReservation(route, passenger, pickupLat, pickupLng, match.distanceMeters(),
                economics.platformRevenueSom(), economics.savedCo2Grams(), economics.passengerSavingSom(),
                economics.driverFuelContributionSom(), LocalDateTime.now()));
        route.setFreeSeats(route.getFreeSeats() - 1);
        routes.save(route);
        redirect.addFlashAttribute("success", "Место забронировано! Вы сэкономили "
                + economics.passengerSavingSom() + " сом.");
        return "redirect:/";
    }

    @PostMapping("/routes")
    @Transactional
    public String createRoute(@RequestParam @NotBlank String originDistrict,
                              @RequestParam @NotBlank String destinationHub,
                              @RequestParam(name = "startLat") @DecimalMin("-90") @DecimalMax("90") double originLat,
                              @RequestParam(name = "startLng") @DecimalMin("-180") @DecimalMax("180") double originLng,
                              @RequestParam(name = "endLat") @DecimalMin("-90") @DecimalMax("90") double destLat,
                              @RequestParam(name = "endLng") @DecimalMin("-180") @DecimalMax("180") double destLng,
                              @RequestParam @Min(1) @Max(7) int freeSeats,
                              @RequestParam @Min(50) @Max(500) int seatPriceSom,
                              @RequestParam @DecimalMin("-90") @DecimalMax("90") double pickupLat,
                              @RequestParam @DecimalMin("-180") @DecimalMax("180") double pickupLng,
                              @RequestParam(defaultValue = "") @Size(max = 240) String pickupHint,
                              @RequestParam String departureTime, HttpSession session,
                              RedirectAttributes redirect) {
        CommuterProfile driver = currentProfile(session);
        if (driver == null) return "redirect:/login?required=true";
        if (driver.getMemberType() != MemberType.DRIVER) {
            redirect.addFlashAttribute("error", "Публиковать поездки можно из аккаунта водителя.");
            return "redirect:/";
        }
        if (!isInBishkek(originLat, originLng) || !isInBishkek(destLat, destLng)) {
            redirect.addFlashAttribute("error", "Выберите обе точки внутри Бишкека на карте.");
            return "redirect:/";
        }
        if (!isInBishkek(pickupLat, pickupLng)) {
            redirect.addFlashAttribute("error", "Точка посадки должна находиться внутри Бишкека.");
            return "redirect:/";
        }

        double distanceKm = matcher.distanceBetweenMeters(originLat, originLng, destLat, destLng) / 1000.0;
        if (distanceKm < 0.1) {
            redirect.addFlashAttribute("error", "Точки А и Б должны находиться не менее чем в 100 м друг от друга.");
            return "redirect:/";
        }
        routes.save(new CorridorRoute(driver, originDistrict.trim(), destinationHub.trim(),
                originLat, originLng, destLat, destLng, LocalTime.parse(departureTime),
                freeSeats, seatPriceSom, distanceKm, pickupLat, pickupLng,
                pickupHint.isBlank() ? "Точка посадки рядом с маршрутом" : pickupHint.trim()));
        redirect.addFlashAttribute("success", "Маршрут добавлен: " + String.format("%.1f", distanceKm) + " км.");
        return "redirect:/";
    }

    private CommuterProfile currentProfile(HttpSession session) {
        Object profileId = session.getAttribute(AUTH_PROFILE_ID);
        if (profileId instanceof Long id) return profiles.findById(id).orElse(null);
        return null;
    }

    private boolean isInBishkek(double latitude, double longitude) {
        return latitude >= BISHKEK_MIN_LAT && latitude <= BISHKEK_MAX_LAT
                && longitude >= BISHKEK_MIN_LNG && longitude <= BISHKEK_MAX_LNG;
    }
}
