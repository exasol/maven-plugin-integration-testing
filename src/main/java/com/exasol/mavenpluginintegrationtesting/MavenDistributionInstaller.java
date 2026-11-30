package com.exasol.mavenpluginintegrationtesting;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import org.apache.maven.wrapper.*;

import com.exasol.errorreporting.ExaError;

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
                verifier.verify(zip, "distributionSha256Sum", Verifier.SHA_256_ALGORITHM, checksum);
            }
            final String version = Objects.requireNonNullElse(MavenDistributionInstaller.class.getPackage().getImplementationVersion(), "dev");
            final DefaultDownloader downloader = new DefaultDownloader("maven-plugin-integration-testing", version);
            return new Installer(downloader, verifier, assembler).createDist(config);
        } catch (final Exception exception) {
            throw new IllegalStateException(ExaError.messageBuilder("E-MPIT-9")
                    .message("Failed to install Maven distribution {{distribution}}.", distribution).toString(), exception);
        }
    }

    static Path mavenUserHome() {
        return resolveMavenUserHome(System.getProperty("maven.user.home"), System.getenv("MAVEN_USER_HOME"),
                Path.of(System.getProperty("user.home")));
    }

    static Path resolveMavenUserHome(final String property, final String environment, final Path userHome) {
        if (property != null && !property.isBlank()) {
            return Path.of(property);
        }
        return environment == null || environment.isBlank() ? userHome.resolve(".m2") : Path.of(environment);
    }
}
