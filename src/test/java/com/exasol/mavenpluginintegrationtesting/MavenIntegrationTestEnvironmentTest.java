package com.exasol.mavenpluginintegrationtesting;

import static com.exasol.mavenpluginintegrationtesting.MavenIntegrationTestEnvironment.COVERAGE_KEY;
import static com.exasol.mavenpluginintegrationtesting.MavenIntegrationTestEnvironment.DEBUG_KEY;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MavenIntegrationTestEnvironmentTest {

    private static final Path dummyPlugin = Path.of("src", "test", "resources", "dummy-plugin");
    private static File emptyJarFile;
    private static File dummyPluginPom;
    private static MavenIntegrationTestEnvironment testEnvironment;

    @BeforeAll
    static void beforeAll() throws IOException {
        emptyJarFile = Files.createTempFile("emptyJarFile", "jar").toFile();
        dummyPluginPom = dummyPlugin.resolve("pom.xml").toFile();
        testEnvironment = MavenIntegrationTestEnvironment.builder().build();
    }

    @AfterAll
    static void afterAll() throws IOException {
        MavenIntegrationTestEnvironment.deleteDirectory(emptyJarFile.toPath());
    }

    @BeforeEach
    void beforeEach() {
        System.clearProperty(COVERAGE_KEY);
        System.clearProperty(DEBUG_KEY);
    }

    @Test
    void testMissingPom(@TempDir final Path tempDir) {
        final File nonExistingPom = tempDir.resolve("nonExistingPom.xml").toFile();
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> testEnvironment.installPlugin(emptyJarFile, nonExistingPom));
        assertThat(exception.getMessage(), startsWith("E-MPIT-6: Could not find plugins pom "));
    }

    @Test
    void testInvalidPom(@TempDir final Path tempDir) throws IOException {
        final File invalidPom = tempDir.resolve("invalidPom.xml").toFile();
        Files.writeString(invalidPom.toPath(), "invalid content");
        final IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> testEnvironment.installPlugin(emptyJarFile, invalidPom));
        assertThat(exception.getMessage(), startsWith("E-MPIT-4: Failed to plugins pom file "));
    }

    @Test
    void testMissingJar(@TempDir final Path tempDir) {
        final File nonExistingJar = tempDir.resolve("nonExistingJar.jar").toFile();
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> testEnvironment.installPlugin(nonExistingJar, dummyPluginPom));
        assertThat(exception.getMessage(), startsWith("E-MPIT-5: Could not find plugins jar"));
    }

    @Test
    void testInstallPlugin() throws IOException {
        final Path pluginInLocalRepo = testEnvironment.getLocalMavenRepository()
                .resolve(Path.of("com", "example", "dummy-plugin"));
        MavenIntegrationTestEnvironment.deleteDirectory(pluginInLocalRepo);
        testEnvironment.installPlugin(emptyJarFile, dummyPluginPom);
        assertPluginIsInstalled(pluginInLocalRepo);
    }

    @Test
    void testInstallPluginWithoutJar() throws IOException {
        final Path pluginInLocalRepo = testEnvironment.getLocalMavenRepository()
                .resolve(Path.of("com", "example", "dummy-plugin"));
        MavenIntegrationTestEnvironment.deleteDirectory(pluginInLocalRepo);
        testEnvironment.installWithoutJar(dummyPluginPom);
        final Path pluginVersionInRepo = pluginInLocalRepo.resolve("0.1.0");
        assertThat(Files.readString(pluginVersionInRepo.resolve("dummy-plugin-0.1.0.pom")),
                equalTo(Files.readString(dummyPluginPom.toPath())));
    }

    @Test
    void testCoverageEnabled(@TempDir final Path tempDir) {
        System.setProperty(COVERAGE_KEY, "true");
        final Map<String, String> mavenEnvironmentVars = testEnvironment.getVerifier(tempDir).getEnvironmentVariables();
        assertThat(mavenEnvironmentVars.get("MAVEN_OPTS"), matchesPattern(
                "\\Q-javaagent:\\E.*\\Qtarget/jacoco-agent/org.jacoco.agent-runtime.jar=output=file,destfile=\\E.*\\Qtarget/jacoco-mvn-0.exec\\E"));
    }

    @Test
    void testCoverageDisabled(@TempDir final Path tempDir) {
        final Map<String, String> mavenEnvironmentVars = testEnvironment.getVerifier(tempDir).getEnvironmentVariables();
        assertFalse(mavenEnvironmentVars.containsKey("MAVEN_OPTS"));
    }

    @Test
    void testDebugEnabled(@TempDir final Path tempDir) {
        System.setProperty(DEBUG_KEY, "true");
        assertTrue(testEnvironment.getVerifier(tempDir).isDebugJvm());
    }

    @Test
    void testDebugDisabled(@TempDir final Path tempDir) {
        assertFalse(testEnvironment.getVerifier(tempDir).isDebugJvm());
    }

    @Test
    void testReInstallPlugin(@TempDir final Path tempDir) throws IOException {
        final Path brokenJar = tempDir.resolve("broken.jar");
        Files.writeString(brokenJar, "some string content");
        testEnvironment.installPlugin(brokenJar.toFile(), dummyPluginPom);
        testEnvironment.installPlugin(emptyJarFile, dummyPluginPom);
        final Path pluginInLocalRepo = testEnvironment.getLocalMavenRepository()
                .resolve(Path.of("com", "example", "dummy-plugin"));
        assertPluginIsInstalled(pluginInLocalRepo);
    }

    @ParameterizedTest
    @ValueSource(strings = { "4.0.0-rc-7", "4.0.0-beta-5", "4.0.0-alpha-13" })
    void acceptsPrereleaseMavenVersions(final String version) {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        assertSame(builder, builder.mavenVersion(version, "0".repeat(64)));
    }

    @Test
    void rejectsInvalidDownloadChecksum() {
        final URI url = URI.create("https://example.org/maven.zip");
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> builder.mavenDownload(url, "invalid"));
        assertThat(exception.getMessage(), startsWith("E-MPIT-17: Maven distribution SHA-256 checksum"));
    }

    @Test
    void rejectsNullDownloadChecksum() {
        final URI url = URI.create("https://example.org/maven.zip");
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> builder.mavenDownload(url, null));
        assertThat(exception.getMessage(), startsWith("E-MPIT-13: Maven distribution SHA-256 checksum"));
    }

    @Test
    void rejectsRelativeDownloadUrl() {
        final URI url = URI.create("maven.zip");
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        final String checksum = "0".repeat(64);
        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> builder.mavenDownload(url, checksum));
        assertThat(exception.getMessage(), startsWith("E-MPIT-12: Maven distribution URL must be absolute"));
    }

    @Test
    void rejectsNullDownloadUrl() {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        final String checksum = "0".repeat(64);
        final NullPointerException exception = assertThrows(NullPointerException.class, () -> builder.mavenDownload(null, checksum));
        assertThat(exception.getMessage(), startsWith("E-MPIT-16: Distribution URL must not be null"));
    }

    @Test
    void rejectsDownloadWhenMavenHomeIsConfigured(@TempDir final Path tempDir) {
        final URI url = URI.create("https://example.org/maven.zip");
        final MavenIntegrationTestEnvironmentBuilder homeBuilder = MavenIntegrationTestEnvironment.builder().mavenHome(tempDir);
        final String checksum = "0".repeat(64);
        assertThrows(IllegalStateException.class, () -> homeBuilder.mavenDownload(url, checksum));
    }

    @Test
    void rejectsMavenHomeWhenDownloadIsConfigured(@TempDir final Path tempDir) {
        final URI url = URI.create("https://example.org/maven.zip");
        final MavenIntegrationTestEnvironmentBuilder downloadBuilder = MavenIntegrationTestEnvironment.builder().mavenDownload(url, "0".repeat(64));
        assertThrows(IllegalStateException.class, () -> downloadBuilder.mavenHome(tempDir));
    }

    @Test
    void rejectsInvalidLongMavenVersion() {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        final String version = "1.".repeat(10000) + "invalid";
        final String checksum = "0".repeat(64);
        assertThrows(IllegalArgumentException.class, () -> builder.mavenVersion(version, checksum));
    }

    @Test
    void usesConfiguredMavenHome(@TempDir final Path tempDir) throws IOException {
        final Path home = tempDir.resolve("maven");
        Files.createDirectories(home.resolve("bin"));
        final MavenIntegrationTestEnvironment environment = MavenIntegrationTestEnvironment.builder().mavenHome(home).build();
        assertThat(environment.getVerifier(tempDir).getExecutable(), startsWith(home.toAbsolutePath().toString()));
    }

    @Test
    void rejectsSecondDownload() {
        final URI url = URI.create("https://example.org/maven.zip");
        final String checksum = "0".repeat(64);
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder().mavenDownload(url, checksum);
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> builder.mavenDownload(url, checksum));
        assertThat(error.getMessage(), startsWith("E-MPIT-10: Only one Maven source may be configured."));
    }

    @Test
    void rejectsSecondHome(@TempDir final Path tempDir) {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder().mavenHome(tempDir);
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> builder.mavenHome(tempDir));
        assertThat(error.getMessage(), startsWith("E-MPIT-10: Only one Maven source may be configured."));
    }

    @Test
    void rejectsNullMavenHome() {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        final NullPointerException error = assertThrows(NullPointerException.class, () -> builder.mavenHome(null));
        assertThat(error.getMessage(), startsWith("E-MPIT-15: Maven home must not be null."));
    }

    @Test
    void rejectsInvalidMavenVersion() {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder();
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> builder.mavenVersion("invalid", "0"));
        assertThat(error.getMessage(), startsWith("E-MPIT-11: Invalid Maven version:"));
    }

    @Test
    void reportsConflictBeforeInvalidVersion(@TempDir final Path tempDir) {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder().mavenHome(tempDir);
        final IllegalStateException error = assertThrows(IllegalStateException.class, () -> builder.mavenVersion("bad", "bad"));
        assertThat(error.getMessage(), startsWith("E-MPIT-10: Only one Maven source may be configured."));
    }

    @Test
    void rejectsMavenHomeWithoutBin(@TempDir final Path tempDir) {
        final MavenIntegrationTestEnvironmentBuilder builder = MavenIntegrationTestEnvironment.builder().mavenHome(tempDir);
        final IllegalArgumentException error = assertThrows(IllegalArgumentException.class, builder::build);
        assertThat(error.getMessage(), startsWith("E-MPIT-14: Maven home "));
    }

    private void assertPluginIsInstalled(final Path pluginInLocalRepo) {
        final Path pluginVersionInRepo = pluginInLocalRepo.resolve("0.1.0");
        assertAll(//
                () -> assertThat(Files.readAllBytes(pluginVersionInRepo.resolve("dummy-plugin-0.1.0.jar")),
                        equalTo(Files.readAllBytes(emptyJarFile.toPath()))),
                () -> assertThat(Files.readString(pluginVersionInRepo.resolve("dummy-plugin-0.1.0.pom")),
                        equalTo(Files.readString(dummyPluginPom.toPath())))//
        );
    }
}
