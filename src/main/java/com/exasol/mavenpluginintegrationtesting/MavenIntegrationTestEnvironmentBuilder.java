package com.exasol.mavenpluginintegrationtesting;

import java.net.URI;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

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
        if (distribution != null) {
            throw new IllegalStateException("Only one Maven source may be configured");
        }
        this.mavenHome = Objects.requireNonNull(home, "Maven home must not be null");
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
        if (version == null || !version.matches("\\d++(?:\\.\\d++)++(?:-[A-Za-z0-9.-]++)?")) {
            throw new IllegalArgumentException("Invalid Maven version: " + version);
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
        if (mavenHome != null || distribution != null) {
            throw new IllegalStateException("Only one Maven source may be configured");
        }
        Objects.requireNonNull(url, "Distribution URL must not be null");
        if (!url.isAbsolute()) {
            throw new IllegalArgumentException("Maven distribution URL must be absolute: " + url);
        }
        if (sha256 == null) {
            throw new IllegalArgumentException("Maven distribution SHA-256 checksum must not be null");
        }
        if (!sha256.matches("[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException("Maven distribution SHA-256 checksum must contain exactly 64 hexadecimal characters");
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
        final Path home = distribution == null ? mavenHome : new MavenDistributionInstaller().install(distribution, checksum);
        return new MavenIntegrationTestEnvironment(home);
    }
}
