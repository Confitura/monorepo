package pl.confitura.jelatyna.webpage.archive.domain;

import lombok.SneakyThrows;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// The folder one dump run writes to: it keeps every write inside the folder and remembers what the run wrote.
public final class DumpFolder {

    private final Path root;
    private final Set<Path> written = new HashSet<>();

    public DumpFolder(Path root) {
        this.root = root.normalize();
    }

    @SneakyThrows
    void write(String targetPath, String json) {
        Path filePath = Path.of(root.toString(), targetPath).normalize();
        if (!filePath.startsWith(root)) {
            throw new IllegalArgumentException("Dump path leaves the folder " + root + ": " + targetPath);
        }
        if (Files.notExists(filePath)) {
            Files.createDirectories(filePath.getParent());
            Files.createFile(filePath);
        }
        Files.writeString(filePath, json);
        written.add(filePath);
    }

    // Removes what an earlier run published and this one did not, e.g. a speaker whose talk is no longer accepted.
    @SneakyThrows
    void removeUnwritten(String... dirs) {
        for (String name : dirs) {
            Path dir = root.resolve(name);
            if (Files.notExists(dir)) {
                continue;
            }
            List<Path> files;
            try (var walk = Files.walk(dir)) {
                files = walk.filter(Files::isRegularFile).filter(file -> !written.contains(file)).toList();
            }
            for (Path file : files) {
                Files.delete(file);
            }
        }
    }
}
