package com.exasol.mavenpluginintegrationtesting;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.Objects;

import org.apache.maven.it.VerificationException;
import org.apache.maven.it.Verifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.exasol.errorreporting.ExaError;

class MavenIntegrationTestEnvironmentIT {
    private static final String MAVEN_3_9_9_SHA256 = "4ec3f26fb1a692473aea0235c300bd20f0f9fe741947c82c1234cefd76ac3a3c";
    private static final String MAVEN_4_RC7_SHA256 = "6ef648cbd5d06c4669fb43256b2fd03954019d97ab4f42fdfaa0a2d46ede9f2e";

    @ParameterizedTest
    @CsvSource({
            "3.9.9, " + MAVEN_3_9_9_SHA256,
            "4.0.0-rc-7, " + MAVEN_4_RC7_SHA256
    })
    void runsPluginWithSelectedMavenVersion(final String version, final String checksum, @TempDir final Path tempDir)
            throws IOException, VerificationException {
        final MavenIntegrationTestEnvironment environment = MavenIntegrationTestEnvironment.builder()
                .mavenVersion(version, checksum).build();
        environment.installPlugin(dummyPluginJar, dummyPluginPom);
        writePomFile(tempDir);
        final Verifier verifier = environment.getVerifier(tempDir);
        verifier.executeGoal("com.example:dummy-plugin:hello");
        verifier.verifyTextInLog("Maven version: " + version);
    }

    @Test
    void reusesDownloadedDistribution(@TempDir final Path tempDir) {
        final MavenIntegrationTestEnvironment initial = MavenIntegrationTestEnvironment.builder()
                .mavenVersion("3.9.9", MAVEN_3_9_9_SHA256).build();
        final String executable = initial.getVerifier(tempDir).getExecutable();
        final MavenIntegrationTestEnvironment cached = MavenIntegrationTestEnvironment.builder()
                .mavenVersion("3.9.9", MAVEN_3_9_9_SHA256).build();
        assertEquals(executable, cached.getVerifier(tempDir).getExecutable());
    }

    @Test
    void rejectsIncorrectChecksumForCachedDistribution() {
        MavenIntegrationTestEnvironment.builder().mavenVersion("3.9.9", MAVEN_3_9_9_SHA256).build();
        final MavenIntegrationTestEnvironmentBuilder invalidChecksum = MavenIntegrationTestEnvironment.builder().mavenVersion("3.9.9", "0".repeat(64));
        final IllegalStateException exception = assertThrows(IllegalStateException.class, invalidChecksum::build);
        assertAll(
                () -> assertThat(exception.getMessage(), startsWith("E-MPIT-9: Failed to install Maven distribution ")),
                () -> assertThat(exception.getCause().getMessage(), startsWith("Failed to validate Maven distribution SHA-256")));
    }

    private static final Path dummyPlugin = Path.of("src", "test", "resources", "dummy-plugin");
    private static File dummyPluginJar;
    private static File dummyPluginPom;
    private static MavenIntegrationTestEnvironment testEnvironment;

    @BeforeAll
    static void beforeAll() {
        dummyPluginJar = dummyPlugin.resolve(Path.of("target", "dummy-plugin-0.1.0.jar")).toFile();
        if (!dummyPluginJar.exists()) {
            throw new IllegalStateException(ExaError.messageBuilder("E-MPIT-7")
                    .message("Could not find dummy project jar {{jar}}.", dummyPluginJar)
                    .mitigation("Run mvn verify to build it.").toString());
        }
        dummyPluginPom = dummyPlugin.resolve("pom.xml").toFile();
        testEnvironment = MavenIntegrationTestEnvironment.builder().build();
    }

    @Test
    void testInstallAndRunPlugin(@TempDir final Path tempDir) throws IOException, VerificationException {
        testEnvironment.installPlugin(dummyPluginJar, dummyPluginPom);
        writePomFile(tempDir);
        final Verifier verifier = testEnvironment.getVerifier(tempDir);
        final String mavenVersion = verifier.getMavenVersion();
        verifier.executeGoal("com.example:dummy-plugin:hello");
        verifier.verifyTextInLog("Hello World!");
        verifier.verifyTextInLog("Maven version: " + mavenVersion);
    }

    private void writePomFile(final Path tempDir) throws IOException {
        Files.copy(
                Objects.requireNonNull(
                        getClass().getClassLoader().getResourceAsStream("project-using-dummy-plugin/pom.xml")),
                tempDir.resolve("pom.xml"), StandardCopyOption.REPLACE_EXISTING);
    }
}
