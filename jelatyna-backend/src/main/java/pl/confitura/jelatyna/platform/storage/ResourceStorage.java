package pl.confitura.jelatyna.platform.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;

import com.google.common.collect.Sets;
import lombok.RequiredArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

import static com.google.common.io.Files.*;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

@RequiredArgsConstructor
public class ResourceStorage {

    private static final Set<String> PHOTO_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp");
    // SVG only for what admins upload (partner logos, news covers); a User's photo is never one.
    private static final Set<String> ALLOWED_EXTENSIONS = Sets.union(PHOTO_EXTENSIONS, Set.of("svg"));

    private final ResourceConfigurationProperties properties;

    public String store(String fileName, MultipartFile file, String... paths) throws IOException {
        return url(write(ALLOWED_EXTENSIONS, fileName, file, paths));
    }

    /** Stores a User's photo and deletes the one stored under the same name with another extension. */
    public String storePhoto(String fileName, MultipartFile file, String... paths) throws IOException {
        Path stored = write(PHOTO_EXTENSIONS, fileName, file, paths);
        for (String extension : ALLOWED_EXTENSIONS) {
            Path other = resolve(fileName + "." + extension, paths);
            if (!other.equals(stored)) {
                Files.deleteIfExists(other);
            }
        }
        return url(stored);
    }

    /**
     * Renames the stored file the URL points to after another name, keeping its extension, and answers its new URL;
     * a URL to anything else, e.g. a sign-in provider's photo, comes back as it is.
     */
    public String rename(String url, String fileName, String newName, String... paths) throws IOException {
        for (String extension : ALLOWED_EXTENSIONS) {
            Path file = resolve(fileName + "." + extension, paths);
            // Matched by file name, so a URL stored under an earlier base URL is still found.
            if (url != null && url.endsWith("/" + file.getFileName()) && Files.exists(file)) {
                return url(Files.move(file, resolve(newName + "." + extension, paths), REPLACE_EXISTING));
            }
        }
        return url;
    }

    /** Deletes the files stored under this name, whatever their extension. */
    public void delete(String fileName, String... paths) throws IOException {
        for (String extension : ALLOWED_EXTENSIONS) {
            Files.deleteIfExists(resolve(fileName + "." + extension, paths));
        }
    }

    private Path write(Set<String> allowedExtensions, String fileName, MultipartFile file, String... paths) throws IOException {
        String extension = getFileExtension(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
        if (!allowedExtensions.contains(extension)) {
            throw new IllegalArgumentException("Unsupported file extension: " + extension);
        }
        Path filePath = resolve(fileName + "." + extension, paths);
        Files.write(filePath, file.getBytes());
        return filePath;
    }

    private Path resolve(String name, String... paths) throws IOException {
        Path baseDir = Files.createDirectories(Paths.get(properties.folder(), paths)).normalize();
        Path filePath = baseDir.resolve(name).normalize();
        if (!filePath.startsWith(baseDir)) {
            throw new IllegalArgumentException("Resolved path escapes the storage directory");
        }
        return filePath;
    }

    private String url(Path filePath) {
        return properties.resourcesBaseUrl() + "/" + properties.path() + filePath.toString().replace(properties.folder(), "");
    }

}
