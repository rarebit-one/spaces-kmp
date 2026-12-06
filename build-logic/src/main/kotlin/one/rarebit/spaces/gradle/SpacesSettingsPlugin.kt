package one.rarebit.spaces.gradle

import org.gradle.api.Plugin
import org.gradle.api.initialization.Settings

/**
 * `one.rarebit.spaces.settings`: detects the Android SDK once (see [AndroidSdk]) and publishes the
 * answer as the `hasAndroidSdk` extra property, on the settings (so the settings script can gate
 * `include(":androidApp")` on it) and on every project.
 *
 * ```
 * plugins { id("one.rarebit.spaces.settings") }
 * if (extra["hasAndroidSdk"] as Boolean) include(":androidApp")
 * ```
 */
class SpacesSettingsPlugin : Plugin<Settings> {
    override fun apply(settings: Settings) {
        val hasAndroidSdk = AndroidSdk.detect(settings.rootDir)
        settings.extensions.extraProperties[AndroidSdk.EXTRA] = hasAndroidSdk
        settings.gradle.beforeProject { extensions.extraProperties[AndroidSdk.EXTRA] = hasAndroidSdk }
    }
}
