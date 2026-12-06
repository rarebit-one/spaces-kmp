# spaces-kmp

The neutral Kotlin Multiplatform library that rarebit-one's first-party clients share: the wire layer
and the trusted space plumbing that both the heyarr apps (`heyarr-kmp`) and the Mnemosyne apps
(`mnemosyne-kmp`) build on, plus the Gradle conventions both builds use. It belongs to neither app,
so neither has to depend on the other to share it.

| Artifact | What it is |
|----------|------------|
| `one.rarebit.spaces:core` | Package `one.rarebit.spaces.core`. `net/`: the `HttpTransport` seam, `JdkHttpTransport` (its `java.net.http` actual, JVM only), and the hand-read JSON codec (`JsonScan`, `JsonWrite`, `JsonEscapes`, `JsonArrays`). `auth/Credential`: what a client presents (`Device`, `Session`, `Bearer`, `Guest`, `Dynamic`). `crypto/Blake3`. JVM and Android. |
| `one.rarebit.spaces:vault-client` | Package `one.rarebit.spaces.vault`. The trusted space plumbing: `SpaceOpen` / `SpaceKeyring` (open an encrypted space with this device's wrapped key and the key history), `SnapshotEnvelope`, `PersonalStateId`, `VaultSpaceClient`, `UploadConfirmations` and `StrictJson`. Exposes `core`. JVM and Android. |
| `one.rarebit.spaces:catalog` | The shared Gradle version catalog (`gradle/libs.versions.toml`): the toolchain, the Android levels and these libraries' versions. |
| `one.rarebit.spaces.settings` (Gradle plugin) | Detects an Android SDK once and hands every project the `hasAndroidSdk` extra property. |
| `one.rarebit.spaces.lint` (Gradle plugin) | ktlint and detekt with per-module baselines. |
| `one.rarebit.spaces.kmp-library` (Gradle plugin) | A KMP library: JVM 21 always, the Android-KMP library target when an SDK is present, a `jvmAndAndroid` source set, lint. |

Everything that decrypts runs on the device that holds the key; a node only ever sees ciphertext.
Voidbind's wire formats (device credentials, the AEADs) belong to `void-which-binds-client`, and are
never re-derived here.

## Using it

The artifacts are on this repo's GitHub Packages registry. GitHub Packages needs a token with
`read:packages` even for a public package (`GITHUB_TOKEN` in Actions, or `gpr.user` / `gpr.token`
locally). `vault-client` also needs `one.rarebit.voidwhichbinds:void-which-binds-client`, from the
same org.

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
        maven("https://maven.pkg.github.com/rarebit-one/*") {
            credentials { username = …; password = … }
            content { includeGroupByRegex("one\\.rarebit\\.spaces.*") }
        }
    }
}
plugins { id("one.rarebit.spaces.settings") version "0.1.0" }

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.github.com/rarebit-one/*") {
            credentials { username = …; password = … }
            content {
                includeGroup("one.rarebit.spaces")
                includeGroup("one.rarebit.voidwhichbinds")
            }
        }
    }
    versionCatalogs { create("spaces") { from("one.rarebit.spaces:catalog:0.1.0") } }
}

// a module
dependencies { implementation("one.rarebit.spaces:vault-client:0.1.0") }
```

## Building

JDK 21. Builds resolve `void-which-binds-client` from GitHub Packages, so they need `gpr.user` /
`gpr.token` in `~/.gradle/gradle.properties` or `GITHUB_ACTOR` / `GITHUB_TOKEN`.

```sh
./gradlew build                   # every module: tests, ktlint, detekt (+ Android host tests with an SDK)
./gradlew -p build-logic test     # the convention plugins
./gradlew ktlintCheck detekt      # lint only
```

The Android SDK is optional: without one the libraries build JVM-only.

## Releasing

The version is `spaces` in `gradle/libs.versions.toml`. Bump it in a PR (any API or wire change
needs one), then push the tag `v<version>` on main. `publish.yml` checks the tag against the version,
runs the tests again, and publishes `core`, `vault-client`, `catalog` and the plugins.

## Wire compatibility

The wire labels and golden vectors are byte-identical to the ones these libraries had in heyarr-kmp,
including labels that still say "heyarr" (for example `heyarr/personalstate/snapshot-envelope/v2`).
They are protocol constants, not branding: never rename one.

## Licence

Copyright (C) 2026 Rarebit One. [Apache-2.0](LICENSE). [COPYRIGHT](COPYRIGHT) records the code
carried over from heyarr-kmp, heyarr-core and heyarr-mobile (relicensed by Rarebit One as their sole
copyright holder) and the test-only vectors that stay under heyarr-core's AGPL licence.
