rootProject.name = "spaces-kmp"

pluginManagement {
    // The convention plugins (one.rarebit.spaces.*), built from source for this repo and published
    // with the libraries for the apps.
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

plugins {
    // Detects the Android SDK once; every project reads the answer as the `hasAndroidSdk` extra.
    id("one.rarebit.spaces.settings")
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()

        // ── `void-which-binds-client` from void-which-binds-kmp (GitHub Packages) ──────────────
        // The Voidbind device credential (`Credential.Device`) and the space/change/frame AEADs
        // (`VoidbindEncryption`). GitHub Packages requires a token with `read:packages` even for a
        // public package:
        //   - CI: `GITHUB_ACTOR` / `GITHUB_TOKEN` (the workflow token, with `packages: read`).
        //   - Locally: `gpr.user` / `gpr.token` in ~/.gradle/gradle.properties, or the env vars.
        // The owner-wide `rarebit-one/*` path resolves packages from any repo in the org. Scoped to
        // the void-which-binds group so no other dependency ever probes it.
        maven {
            name = "GitHubPackagesRarebitOne"
            url = uri("https://maven.pkg.github.com/rarebit-one/*")
            credentials {
                username = providers.gradleProperty("gpr.user").orNull
                    ?: System.getenv("GITHUB_ACTOR")
                password = providers.gradleProperty("gpr.token").orNull
                    ?: System.getenv("GITHUB_TOKEN")
            }
            content { includeGroup("one.rarebit.voidwhichbinds") }
        }
    }
}

// The wire layer: HttpTransport (+ the JDK actual), JsonScan / JsonWrite, Credential, Blake3.
include(":core")
// The trusted space plumbing: SpaceOpen / SpaceKeyring, SnapshotEnvelope, PersonalStateId,
// VaultSpaceClient, StrictJson. `api(:core)`.
include(":vault-client")
// gradle/libs.versions.toml, published as one.rarebit.spaces:catalog.
include(":catalog")
