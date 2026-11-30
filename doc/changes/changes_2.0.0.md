# Maven Plugin Integration Testing 2.0.0, released 2026-11-30

Code name: Maven of Your Choice

## Summary

Integration tests can now run with a selected Maven installation or downloaded distribution. A builder configures the Maven source and verifies downloaded archives with SHA-256.

## Breaking Changes

* Java 17 or later is now required.

## Features

* #19: Allow selecting a Maven home, version, or distribution URL for integration tests.

## Dependency Updates

### Compile Dependency Updates

* Updated `commons-io:commons-io:2.21.0` to `2.22.0`
* Added `org.apache.maven.wrapper:maven-wrapper:3.3.4`
* Updated `org.apache.maven:maven-model:3.9.14` to `3.10.2`

### Runtime Dependency Updates

* Updated `org.jacoco:org.jacoco.agent:0.8.14` to `0.8.16`

### Test Dependency Updates

* Removed `org.junit.jupiter:junit-jupiter-params:5.14.3`
* Added `org.junit.jupiter:junit-jupiter:6.1.3`

### Plugin Dependency Updates

* Updated `com.exasol:error-code-crawler-maven-plugin:2.0.6` to `2.1.3`
* Updated `com.exasol:project-keeper-maven-plugin:5.4.6` to `5.8.2`
* Removed `com.exasol:quality-summarizer-maven-plugin:0.2.1`
* Updated `io.github.git-commit-id:git-commit-id-maven-plugin:9.0.2` to `10.0.1`
* Updated `org.apache.maven.plugins:maven-artifact-plugin:3.6.1` to `3.7.0`
* Updated `org.apache.maven.plugins:maven-compiler-plugin:3.15.0` to `3.16.0`
* Updated `org.apache.maven.plugins:maven-dependency-plugin:null` to `3.11.0`
* Updated `org.apache.maven.plugins:maven-deploy-plugin:3.1.4` to `3.2.0`
* Updated `org.apache.maven.plugins:maven-enforcer-plugin:3.6.2` to `3.6.3`
* Updated `org.apache.maven.plugins:maven-failsafe-plugin:3.5.4` to `3.6.1`
* Updated `org.apache.maven.plugins:maven-install-plugin:3.1.4` to `3.2.0`
* Updated `org.apache.maven.plugins:maven-resources-plugin:3.4.0` to `3.5.0`
* Updated `org.apache.maven.plugins:maven-site-plugin:3.21.0` to `3.22.0`
* Updated `org.apache.maven.plugins:maven-surefire-plugin:3.5.4` to `3.6.1`
* Updated `org.apache.maven.plugins:maven-toolchains-plugin:3.2.0` to `3.3.0`
* Added `org.codehaus.mojo:build-helper-maven-plugin:3.6.2`
* Updated `org.codehaus.mojo:exec-maven-plugin:3.6.3` to `3.8.0`
* Updated `org.codehaus.mojo:flatten-maven-plugin:1.7.3` to `1.8.0`
* Updated `org.codehaus.mojo:versions-maven-plugin:2.21.0` to `2.23.0`
* Updated `org.jacoco:jacoco-maven-plugin:0.8.14` to `0.8.16`
* Updated `org.sonarsource.scanner.maven:sonar-maven-plugin:5.5.0.6356` to `5.8.0.7211`
* Updated `org.sonatype.central:central-publishing-maven-plugin:0.10.0` to `0.12.0`
* Added `org.spdx:spdx-maven-plugin:1.0.4`
