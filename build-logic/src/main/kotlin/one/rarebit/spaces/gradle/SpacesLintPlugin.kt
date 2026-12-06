package one.rarebit.spaces.gradle

import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/** Overrides for [SpacesLintPlugin]; both default to the shared catalog's versions. */
interface SpacesLintExtension {
    /** The ktlint engine version (not the Gradle plugin's). */
    val ktlintVersion: Property<String>

    /** The Kotlin compiler detekt runs on; detekt 1.23.x refuses any newer one. */
    val detektKotlinVersion: Property<String>
}

/**
 * `one.rarebit.spaces.lint`: ktlint (`intellij_idea` style, from `.editorconfig`) and detekt, as
 * every rarebit-one Kotlin repo runs them. Findings that predate the linters are frozen in each
 * module's `config/ktlint/baseline.xml` and `config/detekt/baseline.xml`, so only NEW violations
 * fail; fix code rather than growing them. Both hook into `check`, so `:module:build` lints too.
 */
class SpacesLintPlugin : Plugin<Project> {
    override fun apply(project: Project): Unit = with(project) {
        val settings = extensions.create<SpacesLintExtension>("spacesLint")
        settings.ktlintVersion.convention(SpacesDefaults.KTLINT)
        settings.detektKotlinVersion.convention(SpacesDefaults.DETEKT_KOTLIN)

        pluginManager.apply("org.jlleitschuh.gradle.ktlint")
        pluginManager.apply("io.gitlab.arturbosch.detekt")

        extensions.configure<KtlintExtension> {
            version.set(settings.ktlintVersion)
            baseline.set(file("config/ktlint/baseline.xml"))
            filter {
                exclude { it.file.path.contains("/build/") }
            }
        }

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig = true
            // detekt's default source set misses the KMP layout (src/commonMain, src/jvmMain, …)
            // and Android's Kotlin under src/*/java, so scan all of src/.
            source.setFrom("src")
            baseline = file("config/detekt/baseline.xml")
        }

        // detekt 1.23.8 embeds the Kotlin 2.0.21 compiler and refuses to run against a newer one;
        // keep its (isolated) tool classpath on the version it was built with.
        configurations.matching { it.name == "detekt" }.configureEach {
            resolutionStrategy.eachDependency {
                if (requested.group == "org.jetbrains.kotlin") {
                    useVersion(settings.detektKotlinVersion.get())
                }
            }
        }
    }
}
