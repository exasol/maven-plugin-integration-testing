package com.exasol.mavenpluginintegrationtesting;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.maven.wrapper.*;

/** Installs Maven distributions using the Maven Wrapper cache. */
final class MavenDistributionInstaller {
    private final Path userHome;

    MavenDistributionInstaller() {
        this(mavenUserHome());
    }

    MavenDistributionInstaller(final Path userHome) {
        this.userHome = userHome;
    }

    Path install(final URI distribution, final String checksum) {
        final WrapperConfiguration config = new WrapperConfiguration();
        config.setDistribution(distribution);
        config.setDistributionSha256Sum(checksum);
        final PathAssembler assembler = new PathAssembler(userHome);
        final HashAlgorithmVerifier verifier = new HashAlgorithmVerifier();
        try {
            final Path zip = assembler.getDistribution(config).getZipFile();
            if (Files.exists(zip)) {
                verifier.verify(zip, "distributionSha256Sum", "SHA-256", checksum);
            }
            final DefaultDownloader downloader = new DefaultDownloader("maven-plugin-integration-testing", "1");
            return new Installer(downloader, verifier, assembler).createDist(config);
        } catch (final Exception exception) {
            throw new IllegalStateException("Failed to install Maven distribution " + distribution, exception);
        }
    }

    static Path mavenUserHome() {
        final String configuredHome = System.getProperty("maven.user.home", System.getenv("MAVEN_USER_HOME"));
        return configuredHome == null || configuredHome.isEmpty()
                ? Path.of(System.getProperty("user.home"), ".m2")
                : Path.of(configuredHome);
    }
}
