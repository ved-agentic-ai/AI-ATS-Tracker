package com.applicationdesk.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** F-STORE-02: the local storage choice, its JDBC URLs and how a URL is reported in the header. */
class LocalStorageTest {

    @Test
    @DisplayName("default is the permanent file; the choice is remembered; a broken settings file falls back to file")
    void rememberedChoice() throws Exception {
        Path dir = Files.createTempDirectory("appdesk-storage");
        assertEquals(LocalStorage.Mode.FILE, LocalStorage.selected(dir));
        LocalStorage.select(dir, LocalStorage.Mode.MEMORY);
        assertEquals(LocalStorage.Mode.MEMORY, LocalStorage.selected(dir));
        Files.writeString(dir.resolve("storage.properties"), "mode=floppy");
        assertEquals(LocalStorage.Mode.FILE, LocalStorage.selected(dir));
    }

    @Test
    @DisplayName("file URL points into the data folder (forward slashes, PostgreSQL mode); memory URL is in-memory")
    void urls() {
        String file = LocalStorage.jdbcUrl(LocalStorage.Mode.FILE, Path.of("some dir", "data"));
        assertTrue(file.startsWith("jdbc:h2:file:"), file);
        assertTrue(file.contains("some dir/data/appdesk;MODE=PostgreSQL"), file);
        assertTrue(!file.contains("\\"), file);
        assertEquals("file", LocalStorage.classify(file));
        assertEquals("memory", LocalStorage.classify(LocalStorage.jdbcUrl(LocalStorage.Mode.MEMORY, Path.of("x"))));
        assertEquals("external", LocalStorage.classify("jdbc:postgresql://db:5432/appdesk"));
    }

    @Test
    @DisplayName("only file and memory are accepted")
    void parse() {
        assertEquals(LocalStorage.Mode.FILE, LocalStorage.Mode.parse(" File "));
        assertThrows(IllegalArgumentException.class, () -> LocalStorage.Mode.parse("postgres"));
        assertThrows(IllegalArgumentException.class, () -> LocalStorage.Mode.parse(null));
    }
}
