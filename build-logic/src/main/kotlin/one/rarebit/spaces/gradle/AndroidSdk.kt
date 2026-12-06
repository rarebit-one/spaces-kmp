package one.rarebit.spaces.gradle

import org.gradle.api.Project
import java.io.File

/**
 * Whether an Android SDK is available to this build.
 *
 * Applying an Android plugin makes AGP demand an SDK at CONFIGURATION time, so a desktop dev box
 * without one could not run any Gradle task at all. The android targets and modules therefore join
 * the build only when an SDK is present: `ANDROID_HOME` or `ANDROID_SDK_ROOT` in the environment,
 * or an `sdk.dir` line in the root `local.properties`. CI installs (or ships) one, so it builds
 * the android variants; SDK-less builds simply skip them.
 *
 * The settings plugin detects this ONCE and hands every project the result as the `hasAndroidSdk`
 * extra property, so the guards cannot drift. [of] reads that property and only probes again when a
 * build has not applied the settings plugin.
 */
object AndroidSdk {
    const val EXTRA = "hasAndroidSdk"

    fun detect(rootDir: File, env: (String) -> String? = System::getenv): Boolean =
        env("ANDROID_HOME") != null ||
            env("ANDROID_SDK_ROOT") != null ||
            rootDir.resolve("local.properties").takeIf { it.exists() }?.readText()?.contains("sdk.dir") == true

    fun of(project: Project): Boolean {
        val extra = project.extensions.extraProperties
        return if (extra.has(EXTRA)) extra.get(EXTRA) as Boolean else detect(project.rootDir)
    }
}
