package kg.bishkek.jolshare.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Проверяет формат документов для MVP и хранит только HMAC-SHA-256 отпечаток номера
 * с последними четырьмя символами для безопасного отображения в профиле.
 * Ключ в этом MVP эфемерен, поскольку H2 работает в памяти; при переходе на
 * постоянную БД ключ нужно хранить отдельно от базы в управляемом хранилище секретов.
 * Проверка формата не подтверждает подлинность документа или его владельца.
 */
@Service
public class DocumentVerificationService {
    private static final Pattern ID_PASSPORT_PATTERN =
            Pattern.compile("^(?:\\d{14}|[A-Z]{2}\\d{7})$");
    private static final Pattern DRIVER_LICENSE_PATTERN =
            Pattern.compile("^[A-Z0-9-]{6,16}$");
    private static final Pattern VEHICLE_PLATE_PATTERN =
            Pattern.compile("^\\d{2}\\sKG\\s\\d{3}\\s[A-Z]{3}$");
    private final SecretKeySpec fingerprintKey;

    public DocumentVerificationService() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        fingerprintKey = new SecretKeySpec(key, "HmacSHA256");
    }

    public record DocumentStamp(String fingerprint, String lastFour) {}

    public DocumentStamp verifyIdPassport(String rawNumber) {
        String number = normalize(rawNumber);
        if (!ID_PASSPORT_PATTERN.matcher(number).matches()) {
            throw new IllegalArgumentException("Введите 14 цифр или номер ID-карты в формате AN1234567.");
        }
        return stamp(number);
    }

    public DocumentStamp verifyDriverLicense(String rawNumber) {
        String number = normalize(rawNumber);
        if (!DRIVER_LICENSE_PATTERN.matcher(number).matches()) {
            throw new IllegalArgumentException("Номер водительского удостоверения: 6–16 латинских букв, цифр или дефисов.");
        }
        return stamp(number);
    }

    public String normalizeVehiclePlate(String rawPlate) {
        String plate = rawPlate == null ? "" : rawPlate.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (!VEHICLE_PLATE_PATTERN.matcher(plate).matches()) {
            throw new IllegalArgumentException("Госномер должен иметь формат 01 KG 555 BSH.");
        }
        return plate;
    }

    private DocumentStamp stamp(String normalizedNumber) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(fingerprintKey);
            byte[] digest = mac.doFinal(normalizedNumber.getBytes(StandardCharsets.UTF_8));
            return new DocumentStamp(HexFormat.of().formatHex(digest),
                    normalizedNumber.substring(Math.max(0, normalizedNumber.length() - 4)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA-256 недоступен в текущей JVM", exception);
        }
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }
}
