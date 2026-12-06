plugins {
    id("one.rarebit.spaces.kmp-library")
    `maven-publish`
}

// The TRUSTED space plumbing for first-party clients: open an encrypted space with this device's
// wrapped copy and the key history (ADR-0049, ADR-0103), the snapshot envelope, personal-state ids
// and VaultSpaceClient. Everything here runs on the device that holds the key; the node and every
// other service only ever see ciphertext (Invariant 6). The vault codec built on it (the drive CRDT,
// VaultFrame, VaultObjects) is mnemosyne-kmp's :vault-codec.
spacesLibrary.android(namespace = "one.rarebit.spaces.vault") {
    // The golden vectors also run as Android host (unit) tests, which this plugin leaves off
    // unless asked for.
    withHostTest {}
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // JsonScan / JsonWrite, the HttpTransport seam, Credential and Blake3 are :core's, and
            // appear in this module's API (VaultSpaceClient takes a transport and a credential).
            api(project(":core"))
            // VoidbindEncryption: the space-key, change and frame AEADs (never re-derived here).
            implementation(libs.void.which.binds.client)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            // voidbind's crypto needs a registered cryptography-kotlin provider at RUNTIME;
            // voidbind-client declares it `implementation`, so the tests bring their own.
            implementation(libs.cryptography.provider.optimal)
        }
        // The golden-vector tests read their vectors as classpath resources (java.*), so they live in
        // jvmTest, and are compiled with those resources into the Android host tests too, so the
        // vectors are proven on the android variant consumers ship, not only the JVM. (They stay
        // under src/jvmTest so detekt and ktlint treat them as the tests they are.)
        if (spacesLibrary.hasAndroidSdk) {
            named("androidHostTest") {
                kotlin.srcDir("src/jvmTest/kotlin")
                resources.srcDir("src/jvmTest/resources")
            }
        }
    }
}
