package kg.bishkek.jolshare.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

@Service
public class DriverPhotoStorageService {
    private static final long MAX_PHOTO_BYTES = 5 * 1024 * 1024;
    private static final int MAX_IMAGE_DIMENSION = 4096;
    private static final long MAX_IMAGE_PIXELS = 8_000_000;

    private final Path driverDirectory;

    public record PreparedPhoto(byte[] bytes, String extension) {}

    public DriverPhotoStorageService(@Value("${jolshare.upload-root:uploads}") String uploadRoot) {
        driverDirectory = Path.of(uploadRoot).toAbsolutePath().normalize().resolve("drivers");
    }

    public PreparedPhoto validate(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Загружаемый файл пуст.");
        }
        if (file.getSize() > MAX_PHOTO_BYTES) {
            throw new IllegalArgumentException("Размер фотографии не должен превышать 5 МБ.");
        }

        byte[] bytes = file.getBytes();
        if (bytes.length > MAX_PHOTO_BYTES) {
            throw new IllegalArgumentException("Размер фотографии не должен превышать 5 МБ.");
        }
        String contentType = file.getContentType() == null
                ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        String extension;
        if ("image/png".equals(contentType) && isPng(bytes)) {
            extension = ".png";
        } else if ("image/jpeg".equals(contentType) && isJpeg(bytes)) {
            extension = ".jpg";
        } else {
            throw new IllegalArgumentException("Загрузите корректное изображение PNG или JPEG.");
        }

        validateImageDimensions(bytes);
        return new PreparedPhoto(bytes, extension);
    }

    public String store(PreparedPhoto photo) throws IOException {
        Files.createDirectories(driverDirectory);
        String fileName = UUID.randomUUID() + photo.extension();
        Path destination = driverDirectory.resolve(fileName).normalize();
        if (!destination.getParent().equals(driverDirectory)) {
            throw new IllegalStateException("Некорректный путь для фотографии водителя.");
        }
        Files.write(destination, photo.bytes(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        return "/uploads/drivers/" + fileName;
    }

    private void validateImageDimensions(byte[] bytes) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) throw new IllegalArgumentException("Файл не распознан как изображение.");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IllegalArgumentException("Файл не распознан как изображение.");

            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName();
                if (!"png".equalsIgnoreCase(format) && !"jpeg".equalsIgnoreCase(format)) {
                    throw new IllegalArgumentException("Поддерживаются только PNG и JPEG.");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION
                        || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new IllegalArgumentException("Размеры изображения должны быть не более 4096 × 4096 пикселей.");
                }
                if (reader.read(0) == null) {
                    throw new IllegalArgumentException("Файл не удалось прочитать как изображение.");
                }
            } finally {
                reader.dispose();
            }
        }
    }

    private boolean isPng(byte[] bytes) {
        return bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A;
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
    }
}
