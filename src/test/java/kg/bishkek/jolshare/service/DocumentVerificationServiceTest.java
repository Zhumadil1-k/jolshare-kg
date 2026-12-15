package kg.bishkek.jolshare.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentVerificationServiceTest {
    private final DocumentVerificationService verification = new DocumentVerificationService();

    @Test
    void acceptsKyrgyzIdCardAndFourteenDigitPersonalNumber() {
        assertEquals("0001", verification.verifyIdPassport("AN0000001").lastFour());
        assertEquals("4321", verification.verifyIdPassport("12345678904321").lastFour());
    }

    @Test
    void rejectsMalformedDocumentsAndVehiclePlates() {
        assertThrows(IllegalArgumentException.class, () -> verification.verifyIdPassport("wrong"));
        assertThrows(IllegalArgumentException.class, () -> verification.verifyDriverLicense("!"));
        assertThrows(IllegalArgumentException.class, () -> verification.normalizeVehiclePlate("XX 12 ABC"));
    }

    @Test
    void normalizesPlateAndNeverReturnsRawDocumentNumber() {
        String normalizedPlate = verification.normalizeVehiclePlate("01 kg 555 bsh");
        var stamp = verification.verifyIdPassport("an0000001");

        assertEquals("01 KG 555 BSH", normalizedPlate);
        assertEquals(64, stamp.fingerprint().length());
        assertEquals("0001", stamp.lastFour());
        assertFalse(stamp.fingerprint().contains("AN0000001"));
    }
}
