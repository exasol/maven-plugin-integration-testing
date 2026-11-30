package com.exasol.mavenpluginintegrationtesting;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.util.RestoreSystemProperties;

@RestoreSystemProperties
class MavenDistributionInstallerTest {
    @TempDir
    Path tempDir;
    private MavenDistributionInstaller installer;
    private Path archive;
    private URI distribution;
    private String checksum;

    @BeforeEach
    void createDistribution() throws Exception {
        installer = new MavenDistributionInstaller(tempDir.resolve("maven-home"));
        archive = tempDir.resolve("maven.zip");
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            zip.putNextEntry(new ZipEntry("apache-maven/bin/mvn"));
            zip.write("#!/bin/sh\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        distribution = archive.toUri();
        checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(archive)));
    }

    @Test
    void installsVerifiedDistribution() {
        final Path home = installer.install(distribution, checksum);
        assertTrue(Files.isRegularFile(home.resolve("bin/mvn")));
    }

    @Test
    void reusesCachedDistributionWhenSourceIsUnavailable() throws IOException {
        final Path initial = installer.install(distribution, checksum);
        Files.delete(archive);
        final Path cached = installer.install(distribution, checksum);
        assertAll(() -> assertEquals(initial, cached), () -> assertTrue(Files.exists(cached.resolve("bin/mvn"))));
    }

    @Test
    void rejectsIncorrectChecksumOnDownload() {
        final String wrongChecksum = "0".repeat(64);
        final IllegalStateException exception = assertThrows(IllegalStateException.class, () -> installer.install(distribution, wrongChecksum));
        assertAll(() -> assertThat(exception.getMessage(), startsWith("E-MPIT-9: Failed to install Maven distribution")),
                () -> assertThat(exception.getCause().getMessage(), startsWith("Failed to validate Maven distribution SHA-256")));
    }

    @Test
    void rejectsIncorrectChecksumForCachedArchive() {
        installer.install(distribution, checksum);
        final String wrongChecksum = "0".repeat(64);
        final IllegalStateException exception = assertThrows(IllegalStateException.class, () -> installer.install(distribution, wrongChecksum));
        assertAll(() -> assertThat(exception.getMessage(), startsWith("E-MPIT-9: Failed to install Maven distribution")),
                () -> assertThat(exception.getCause().getMessage(), startsWith("Failed to validate Maven distribution SHA-256")));
    }

    @Test
    void reportsDownloadFailure() throws IOException {
        Files.delete(archive);
        final IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> installer.install(distribution, checksum));
        assertAll(() -> assertThat(exception.getMessage(), containsString(distribution.toString())),
                () -> assertThat(exception.getCause().getMessage(), containsString("No such file or directory")),
                () -> assertThat(exception.getCause(), instanceOf(IOException.class)));
    }

    @Test
    void usesSystemProperty(@TempDir final Path tempDir) {
        System.setProperty("maven.user.home", tempDir.toString());
        assertEquals(tempDir, MavenDistributionInstaller.mavenUserHome());
    }

    @Test
    void emptyPropertyUsesDefault() {
        System.setProperty("maven.user.home", "");
        final String environment = System.getenv("MAVEN_USER_HOME");
        final Path expected = environment == null || environment.isBlank()
                ? Path.of(System.getProperty("user.home"), ".m2")
                : Path.of(environment);
        assertEquals(expected, MavenDistributionInstaller.mavenUserHome());
    }

    @Test
    void missingPropertyUsesEnvironmentOrDefault() {
        System.clearProperty("maven.user.home");
        final String environment = System.getenv("MAVEN_USER_HOME");
        final Path expected = environment == null || environment.isBlank()
                ? Path.of(System.getProperty("user.home"), ".m2")
                : Path.of(environment);
        assertEquals(expected, MavenDistributionInstaller.mavenUserHome());
    }

    @Test
    void emptyPropertyFallsBackToEnvironment() {
        final Path expected = tempDir.resolve("environment");
        assertEquals(expected, MavenDistributionInstaller.resolveMavenUserHome("", expected.toString(), tempDir));
    }
}
