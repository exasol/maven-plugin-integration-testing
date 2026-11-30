package com.exasol.mavenpluginintegrationtesting;

import java.nio.file.Path;
import java.util.Objects;

/** Configures a Maven integration test environment. */
public final class MavenIntegrationTestEnvironmentBuilder {
    private Path mavenHome;

    MavenIntegrationTestEnvironmentBuilder() {
    }

    /**
     * Select an existing Maven installation.
     *
     * @param home Maven installation directory
     * @return this builder
     */
    public MavenIntegrationTestEnvironmentBuilder mavenHome(final Path home) {
        this.mavenHome = Objects.requireNonNull(home, "Maven home must not be null");
        return this;
    }

    /** @return the configured test environment */
    public MavenIntegrationTestEnvironment build() {
        return new MavenIntegrationTestEnvironment(mavenHome);
    }
}
