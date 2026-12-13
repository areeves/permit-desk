package io.github.areeves.permitdesk.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileStorageTest {

    @TempDir Path directory;

    @Test
    void storesAndReadsBack() throws IOException {
        LocalFileStorage storage =
                new LocalFileStorage(new StorageProperties(directory.toString()));

        String key = storage.save(new ByteArrayInputStream("hello".getBytes()));

        assertThat(storage.open(key).getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("hello");
    }

    @Test
    void deletingTwiceIsFine() {
        LocalFileStorage storage =
                new LocalFileStorage(new StorageProperties(directory.toString()));
        String key = storage.save(new ByteArrayInputStream("x".getBytes()));

        storage.delete(key);
        storage.delete(key);

        assertThat(storage.open(key).exists()).isFalse();
    }

    @Test
    void createsItsDirectory() {
        Path nested = directory.resolve("a/b");

        new LocalFileStorage(new StorageProperties(nested.toString()));

        assertThat(nested).isDirectory();
    }

    @Test
    void refusesKeysThatEscapeTheDirectory() {
        LocalFileStorage storage =
                new LocalFileStorage(new StorageProperties(directory.toString()));

        assertThatThrownBy(() -> storage.open("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.delete("..")).isInstanceOf(IllegalArgumentException.class);
    }
}
