plugins {
    `version-catalog`
    `maven-publish`
}

// gradle/libs.versions.toml, published as one.rarebit.spaces:catalog: the toolchain, the Android
// levels and the matching spaces library versions, for the apps to import as a catalog.
catalog {
    versionCatalog {
        from(files("../gradle/libs.versions.toml"))
    }
}

publishing {
    publications {
        create<MavenPublication>("catalog") {
            from(components["versionCatalog"])
        }
    }
}
