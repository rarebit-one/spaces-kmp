rootProject.name = "build-logic"

dependencyResolutionManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
    // The same catalog as the main build: the plugins this build depends on, and the defaults it
    // bakes into SpacesDefaults (see build.gradle.kts), come from one file.
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}
