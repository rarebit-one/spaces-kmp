plugins {
    id("one.rarebit.spaces.kmp-library")
    `maven-publish`
}

// The wire layer every first-party client shares: the HttpTransport seam (and, on the JVM, its
// java.net.http actual), the hand-read JSON codec (JsonScan / JsonWrite: no serialization library on
// the wire), the Credential a client presents, and BLAKE3. commonMain has NO platform API, so it
// compiles for every target; a platform need gets a seam with its actual in a platform source set.
spacesLibrary.android(namespace = "one.rarebit.spaces.core")

kotlin {
    sourceSets {
        commonMain.dependencies {
            // Credential.Device renders voidbind's `Device` header (the cert~proof wire format is
            // voidbind's, never re-derived here).
            implementation(libs.void.which.binds.client)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

// The OpenAPI contract test (src/jvmTest/…/contract) reads EVERY module's main Kotlin sources as
// text, to extract the JSON keys each hand-written parser reads (VaultSpaceClient's live in
// :vault-client). Declare them as inputs, or the build cache (org.gradle.caching=true) would
// replay a pass for a parser change made in another module.
tasks.named<Test>("jvmTest") {
    inputs.files(
        listOf("core", "vault-client").map { module ->
            rootProject.fileTree(rootDir.resolve("$module/src")) {
                include("**/*.kt")
                exclude("*[Tt]est*/**")
            }
        },
    ).withPropertyName("contractParserSources").withPathSensitivity(PathSensitivity.RELATIVE)
}
