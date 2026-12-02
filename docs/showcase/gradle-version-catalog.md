# Gradle version catalog

## Overview

Dependencies and plugins are declared in a Gradle version catalog instead of being hardcoded in the build script. The catalog is the single place where coordinates and versions live, which keeps builds consistent and makes upgrades a one-line change.

## Where it is used

- [order-service/gradle/libs.versions.toml](../../order-service/gradle/libs.versions.toml): versions, libraries and plugins.
- [order-service/build.gradle](../../order-service/build.gradle): consumes the catalog through type-safe accessors such as `libs.spring.boot.starter.webmvc`.

## How it is used

- Plugin versions are declared once in `[versions]` and referenced with `version.ref`.
- Library versions are intentionally omitted when they are managed by the Spring Boot BOM, so the catalog never contradicts the versions Spring Boot has tested together.
- The build script references dependencies with `libs.*` accessors, which are checked at build time; a typo fails the build instead of silently resolving the wrong artifact.

## How to verify

1. Inspect the catalog and the build script:

   ```bash
   cat order-service/gradle/libs.versions.toml
   grep -n "libs\." order-service/build.gradle
   ```

2. Print the resolved dependency versions:

   ```bash
   cd order-service
   ./gradlew dependencies --configuration runtimeClasspath
   ```

   The output shows the versions resolved from the catalog and the Spring Boot BOM.

## Related ADRs

- None yet.
