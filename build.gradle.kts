// Root build. The module conventions live in build-logic (one.rarebit.spaces.*); every version lives
// in gradle/libs.versions.toml.
plugins {
    // Loaded here (apply false) so the Kotlin, Android, ktlint and detekt plugins it brings sit in the
    // root classloader once, shared by every module, rather than once per module.
    id("one.rarebit.spaces.kmp-library") apply false
    // Lints the root build scripts; each module gets the same through kmp-library.
    id("one.rarebit.spaces.lint")
}

// ── Published: one.rarebit.spaces:{core,vault-client,catalog} ─────────────────────────────────
// All at the catalog's `spaces` version, to this repo's GitHub Packages registry, cut by a
// `v<version>` tag (.github/workflows/publish.yml refuses a tag that does not match). build-logic
// publishes its plugins at the same version (build-logic/build.gradle.kts).
//
// 0.1.0: first cut. core and vault-client moved from heyarr-kmp (published there as
// one.rarebit.heyarr:core and :vault-client, last at 0.4.1) under new coordinates and packages
// (one.rarebit.spaces.core.*, one.rarebit.spaces.vault). The API is 0.4.1's, less what was
// heyarr's own (it stays in heyarr-kmp's :core), plus:
//   - JsonWrite moves from the `mcp` package to `core.net`, beside JsonScan;
//   - JdkHttpTransport (jvm only), the java.net.http actual both apps carried a copy of, with the
//     union of the two copies' behaviour: gzip, and the last response's Retry-After per thread.
// Every wire label and golden vector is unchanged, byte for byte, including the ones that say
// "heyarr" (e.g. "heyarr/personalstate/snapshot-envelope/v2").
val spacesVersion = libs.versions.spaces.get()

subprojects {
    group = "one.rarebit.spaces"
    version = spacesVersion
    plugins.withId("maven-publish") {
        configure<PublishingExtension> {
            publications.withType<MavenPublication>().configureEach {
                pom {
                    name.set(project.name)
                    description.set(
                        when (project.name) {
                            "vault-client" ->
                                "Trusted space plumbing for first-party clients: open an encrypted space with " +
                                    "this device's key, snapshot envelopes, personal-state ids and the space API."

                            "catalog" -> "The shared Gradle version catalog of the rarebit-one Kotlin clients."

                            else -> "The shared client wire layer: an HTTP seam, hand-read JSON, credentials, BLAKE3."
                        },
                    )
                    url.set("https://github.com/rarebit-one/spaces-kmp")
                    licenses {
                        license {
                            name.set("The Apache Software License, Version 2.0")
                            url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                        }
                    }
                }
            }
            repositories {
                maven {
                    name = "GitHubPackages"
                    url = uri("https://maven.pkg.github.com/rarebit-one/spaces-kmp")
                    credentials {
                        // CI: the publish workflow's GITHUB_TOKEN (packages: write). Locally:
                        // gpr.user / gpr.token, as for resolving void-which-binds-client.
                        username = System.getenv("GITHUB_ACTOR") ?: findProperty("gpr.user") as String?
                        password = System.getenv("GITHUB_TOKEN") ?: findProperty("gpr.token") as String?
                    }
                }
            }
        }
    }
}
