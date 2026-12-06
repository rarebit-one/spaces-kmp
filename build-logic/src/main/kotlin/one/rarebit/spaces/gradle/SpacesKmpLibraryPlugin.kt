package one.rarebit.spaces.gradle

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Action
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import javax.inject.Inject

/**
 * What a module tells [SpacesKmpLibraryPlugin] about itself. [hasAndroidSdk] is the build's
 * answer (see [AndroidSdk]), for a module that wires android-only source sets.
 */
open class SpacesLibraryExtension @Inject constructor(
    private val kotlin: KotlinMultiplatformExtension,
    val hasAndroidSdk: Boolean,
) {
    /**
     * Adds the Android-KMP library target (AGP 9), when an SDK is present, at the levels both
     * apps build at. Its single variant is what gets published. [configure] runs last, so a module
     * can turn on host tests (`withHostTest {}`) or override anything set here.
     */
    fun android(namespace: String, configure: Action<KotlinMultiplatformAndroidLibraryTarget> = Action { }) {
        if (!hasAndroidSdk) return
        // Configured by type: the plugin is applied conditionally, so no `android { }` accessor.
        (kotlin as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
            this.namespace = namespace
            compileSdk = SpacesDefaults.COMPILE_SDK
            minSdk = SpacesDefaults.MIN_SDK
            // AGP 9 would otherwise stamp the published AAR with minCompileSdk = compileSdk,
            // forcing every consumer onto the same compileSdk. Keep the floor at 1.
            aarMetadata { minCompileSdk = 1 }
            // Android artifacts keep the bytecode level the apps' minSdk supports.
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
            configure.execute(this)
        }
    }
}

/**
 * `one.rarebit.spaces.kmp-library`: a Kotlin Multiplatform library as both apps' shared modules are
 * built. JVM (desktop, JDK 21 bytecode) always; Android through `spacesLibrary.android(…)`, and only
 * when an SDK is present (applying an Android plugin without one breaks configuration, see
 * [AndroidSdk]). A `jvmAndAndroid` source set sits between `commonMain` and the two JVM-based targets
 * for java.* code they share. Also applies [SpacesLintPlugin] and prints full test failures to the
 * build log, so a CI failure is diagnosable without the HTML report.
 */
class SpacesKmpLibraryPlugin : Plugin<Project> {
    override fun apply(project: Project): Unit = with(project) {
        val hasAndroidSdk = AndroidSdk.of(this)
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply(SpacesLintPlugin::class.java)
        if (hasAndroidSdk) {
            apply(mapOf("plugin" to "com.android.kotlin.multiplatform.library"))
            // Android Lint over the android variant, which the Android-KMP plugin leaves to this one.
            apply(mapOf("plugin" to "com.android.lint"))
        }

        val kotlin = extensions.getByType<KotlinMultiplatformExtension>()
        kotlin.jvm { compilerOptions.jvmTarget.set(JvmTarget.JVM_21) }
        kotlin.jvmToolchain(JDK)
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        kotlin.applyDefaultHierarchyTemplate {
            common {
                group("jvmAndAndroid") {
                    withJvm()
                    // withAndroidTarget() matches only the legacy com.android.library target; the
                    // Android-KMP plugin's target is picked out by its platform type instead.
                    withCompilations { it.target.platformType == KotlinPlatformType.androidJvm }
                }
            }
        }
        extensions.create<SpacesLibraryExtension>("spacesLibrary", kotlin, hasAndroidSdk)

        tasks.withType<Test>().configureEach {
            testLogging {
                exceptionFormat = TestExceptionFormat.FULL
                showStandardStreams = true
                events("failed")
            }
        }
    }

    private companion object {
        const val JDK = 21
    }
}
