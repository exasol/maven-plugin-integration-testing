package com.exasol.mavenpluginintegrationtesting;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

import com.exasol.errorreporting.ExaError;

/**
 * Configures a Maven integration test environment.
 * Use {@link MavenIntegrationTestEnvironment#builder()} to create a new builder.
 */
public final class MavenIntegrationTestEnvironmentBuilder {
    private Path mavenHome;
    private URI distribution;
    private String checksum;

    MavenIntegrationTestEnvironmentBuilder() {
    }

    /**
     * Select an existing Maven installation.
     *
     * @param home Maven installation directory
     * @return this builder
     */
    public MavenIntegrationTestEnvironmentBuilder mavenHome(final Path home) {
        Objects.requireNonNull(home, ExaError.messageBuilder("E-MPIT-15").message("Maven home must not be null.").toString());
        assertNoSourceConfigured();
        this.mavenHome = home;
        return this;
    }

    /**
     * Select an Apache Maven version and its distribution SHA-256 checksum.
     *
     * @param version Maven version
     * @param sha256  SHA-256 checksum in hexadecimal
     * @return this builder
     */
    public MavenIntegrationTestEnvironmentBuilder mavenVersion(final String version, final String sha256) {
        assertNoSourceConfigured();
        if (version == null || !version.matches("\\d++(?:\\.\\d++)++(?:-[A-Za-z0-9.-]++)?")) {
            throw new IllegalArgumentException(ExaError.messageBuilder("E-MPIT-11")
                    .message("Invalid Maven version: {{version}}.", version).toString());
        }
        return mavenDownload(URI.create("https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/"
                + version + "/apache-maven-" + version + "-bin.zip"), sha256);
    }

    /**
     * Select a Maven distribution URL and its SHA-256 checksum.
     *
     * @param url    distribution ZIP URL
     * @param sha256 SHA-256 checksum in hexadecimal
     * @return this builder
     */
    public MavenIntegrationTestEnvironmentBuilder mavenDownload(final URI url, final String sha256) {
        Objects.requireNonNull(url, ExaError.messageBuilder("E-MPIT-16").message("Distribution URL must not be null.").toString());
        assertNoSourceConfigured();
        if (!url.isAbsolute()) {
            throw new IllegalArgumentException(ExaError.messageBuilder("E-MPIT-12")
                    .message("Maven distribution URL must be absolute: {{url}}.", url).toString());
        }
        if (sha256 == null) {
            throw new IllegalArgumentException(ExaError.messageBuilder("E-MPIT-13")
                    .message("Maven distribution SHA-256 checksum must not be null.").toString());
        }
        if (!sha256.matches("[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException(ExaError.messageBuilder("E-MPIT-17")
                    .message("Maven distribution SHA-256 checksum must contain exactly 64 hexadecimal characters.").toString());
        }
        this.distribution = url;
        this.checksum = sha256.toLowerCase(Locale.ROOT);
        return this;
    }

    /**
     * Create the configured Maven integration test environment.
     *
     * @return the configured test environment
     */
    public MavenIntegrationTestEnvironment build() {
        if (mavenHome != null && !Files.isDirectory(mavenHome.resolve("bin"))) {
            throw new IllegalArgumentException(ExaError.messageBuilder("E-MPIT-14")
                    .message("Maven home {{home}} does not contain a bin directory.", mavenHome).toString());
        }
        final Path home = distribution == null ? mavenHome : new MavenDistributionInstaller().install(distribution, checksum);
        return new MavenIntegrationTestEnvironment(home);
    }

    private void assertNoSourceConfigured() {
        if (mavenHome != null || distribution != null) {
            throw new IllegalStateException(ExaError.messageBuilder("E-MPIT-10")
                    .message("Only one Maven source may be configured.")
                    .mitigation("Call only one of mavenHome(), mavenVersion() or mavenDownload().").toString());
        }
    }
}
