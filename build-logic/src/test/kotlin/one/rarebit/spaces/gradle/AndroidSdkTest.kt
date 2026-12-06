package one.rarebit.spaces.gradle

import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AndroidSdkTest {
    private val noEnv: (String) -> String? = { null }

    @Test
    fun eitherEnvironmentVariableMeansAnSdk() {
        val dir = Files.createTempDirectory("sdk").toFile()
        assertTrue(AndroidSdk.detect(dir) { if (it == "ANDROID_HOME") "/sdk" else null })
        assertTrue(AndroidSdk.detect(dir) { if (it == "ANDROID_SDK_ROOT") "/sdk" else null })
    }

    @Test
    fun anSdkDirInLocalPropertiesMeansAnSdk() {
        val dir = Files.createTempDirectory("sdk").toFile()
        dir.resolve("local.properties").writeText("sdk.dir=/opt/android\n")
        assertTrue(AndroidSdk.detect(dir, noEnv))
    }

    @Test
    fun nothingMeansNoSdk() {
        val dir = Files.createTempDirectory("sdk").toFile()
        assertFalse(AndroidSdk.detect(dir, noEnv))
        dir.resolve("local.properties").writeText("org.gradle.jvmargs=-Xmx1g\n")
        assertFalse(AndroidSdk.detect(dir, noEnv))
    }
}
