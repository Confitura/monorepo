package pl.confitura.jelatyna.platform.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

class ResourceStorageTest {

    @TempDir
    Path folder;

    private ResourceStorage storage() {
        ResourceConfigurationProperties properties =
                new ResourceConfigurationProperties("resources", folder.toString(), "https://res.example");
        return new ResourceStorage(properties);
    }

    private MultipartFile file(String originalFilename) throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn(originalFilename);
        when(file.getBytes()).thenReturn(new byte[]{1, 2, 3});
        return file;
    }

    @Test
    void storesAllowedImageWithinStorageDirectory() throws IOException {
        String url = storage().store("p1", file("logo.PNG"), "photos");

        assertThat(Files.exists(folder.resolve("photos").resolve("p1.png"))).isTrue();
        assertThat(url).isEqualTo("https://res.example/resources/photos/p1.png");
    }

    @Test
    void rejectsPathTraversalInFileName() throws IOException {
        assertThatThrownBy(() -> storage().store("../../evil", file("logo.png"), "photos"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(Files.exists(folder.getParent().getParent().resolve("evil.png"))).isFalse();
    }

    @Test
    void rejectsDisallowedExtension() throws IOException {
        assertThatThrownBy(() -> storage().store("p1", file("evil.php"), "photos"))
                .isInstanceOf(ResponseStatusException.class).extracting("statusCode").isEqualTo(BAD_REQUEST);
    }

    @Test
    void aPhotoIsNeverAnSvgThoughALogoMayBe() throws IOException {
        assertThatThrownBy(() -> storage().storePhoto("u1", file("me.svg"), "photos"))
                .isInstanceOf(ResponseStatusException.class).extracting("statusCode").isEqualTo(BAD_REQUEST);
        assertThat(folder.resolve("photos").resolve("u1.svg")).doesNotExist();

        storage().store("p1", file("logo.svg"), "photos");
        assertThat(folder.resolve("photos").resolve("p1.svg")).exists();
    }

    @Test
    void aNewPhotoDeletesTheOneStoredUnderAnotherExtension() throws IOException {
        storage().storePhoto("u1", file("me.png"), "photos");

        String url = storage().storePhoto("u1", file("me.JPG"), "photos");

        assertThat(url).isEqualTo("https://res.example/resources/photos/u1.jpg");
        assertThat(folder.resolve("photos").resolve("u1.jpg")).exists();
        assertThat(folder.resolve("photos").resolve("u1.png")).doesNotExist();
    }

    @Test
    void copiesTheFileStoredUnderANameToAnotherWhateverItsExtension() throws IOException {
        storage().storePhoto("u1", file("me.webp"), "photos");

        assertThat(storage().copy("u1", "u2", "photos")).contains("https://res.example/resources/photos/u2.webp");
        assertThat(folder.resolve("photos").resolve("u1.webp")).exists();
        assertThat(folder.resolve("photos").resolve("u2.webp")).exists();

        assertThat(storage().copy("nobody", "u3", "photos")).isEmpty();
    }

    @Test
    void deletesTheFilesStoredUnderANameWhateverTheirExtension() throws IOException {
        storage().store("u1", file("me.png"), "photos");
        storage().store("u1", file("me.svg"), "photos");
        storage().store("u2", file("other.png"), "photos");

        storage().delete("u1", "photos");

        assertThat(folder.resolve("photos").resolve("u1.png")).doesNotExist();
        assertThat(folder.resolve("photos").resolve("u1.svg")).doesNotExist();
        assertThat(folder.resolve("photos").resolve("u2.png")).exists();
    }
}
