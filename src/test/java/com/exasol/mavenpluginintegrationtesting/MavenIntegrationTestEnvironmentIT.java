package com.exasol.mavenpluginintegrationtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.Objects;

import org.apache.maven.it.VerificationException;
import org.apache.maven.it.Verifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.exasol.errorreporting.ExaError;

class MavenIntegrationTestEnvironmentIT {
    private static final String MAVEN_3_9_9_SHA256 = "4ec3f26fb1a692473aea0235c300bd20f0f9fe741947c82c1234cefd76ac3a3c";

    @Test
    void downloadsAndRunsSelectedVersion(@TempDir final Path tempDir) throws Exception {
        final var environment = MavenIntegrationTestEnvironment.builder()
                .mavenVersion("3.9.9", MAVEN_3_9_9_SHA256).build();
        final Verifier verifier = environment.getVerifier(tempDir);
        assertEquals("3.9.9", verifier.getMavenVersion());
        final var cached = MavenIntegrationTestEnvironment.builder()
                .mavenVersion("3.9.9", MAVEN_3_9_9_SHA256).build();
        assertEquals(verifier.getExecutable(), cached.getVerifier(tempDir).getExecutable());
        assertThrows(IllegalStateException.class, () -> MavenIntegrationTestEnvironment.builder()
                .mavenVersion("3.9.9", "0".repeat(64)).build());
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
        verifier.executeGoal("com.example:dummy-plugin:hello");
        verifier.verifyTextInLog("Hello World!");
    }

    private void writePomFile(final Path tempDir) throws IOException {
        Files.copy(
                Objects.requireNonNull(
                        getClass().getClassLoader().getResourceAsStream("project-using-dummy-plugin/pom.xml")),
                tempDir.resolve("pom.xml"), StandardCopyOption.REPLACE_EXISTING);
    }
}
