package kg.bishkek.jolshare.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DriverPhotoStorageServiceTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void validatesAndStoresAnImageUnderGeneratedDriverPath() throws IOException {
        DriverPhotoStorageService storage = new DriverPhotoStorageService(temporaryDirectory.toString());
        MockMultipartFile upload = new MockMultipartFile("driverPhoto", "avatar.png",
                "image/png", onePixelPng());

        var prepared = storage.validate(upload);
        String photoUrl = storage.store(prepared);

        assertTrue(photoUrl.matches("/uploads/drivers/[0-9a-f-]{36}\\.png"));
        assertTrue(Files.isRegularFile(temporaryDirectory.resolve(photoUrl.substring("/uploads/".length()))));
    }

    @Test
    void rejectsSpoofedImageTypeAndOversizedUpload() {
        DriverPhotoStorageService storage = new DriverPhotoStorageService(temporaryDirectory.toString());
        MockMultipartFile spoofed = new MockMultipartFile("driverPhoto", "avatar.png",
                "image/png", "not an image".getBytes());
        MockMultipartFile oversized = new MockMultipartFile("driverPhoto", "large.png",
                "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(IllegalArgumentException.class, () -> storage.validate(spoofed));
        assertThrows(IllegalArgumentException.class, () -> storage.validate(oversized));
    }

    private byte[] onePixelPng() throws IOException {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
