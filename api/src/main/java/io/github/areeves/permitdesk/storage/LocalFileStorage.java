package io.github.areeves.permitdesk.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** Keeps files in one directory, under generated names. Uploaded names never reach the disk. */
@Component
class LocalFileStorage implements FileStorage {

    private final Path root;

    LocalFileStorage(StorageProperties properties) {
        this.root = Path.of(properties.directory()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create storage directory " + root, e);
        }
    }

    @Override
    public String save(InputStream content) {
        String key = UUID.randomUUID().toString();
        try {
            Files.copy(content, resolve(key));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot store file", e);
        }
        return key;
    }

    @Override
    public Resource open(String key) {
        return new FileSystemResource(resolve(key));
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot delete file", e);
        }
    }

    private Path resolve(String key) {
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root) || path.equals(root)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return path;
    }
}
