import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.konan.target.HostManager

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

val cliVersion = layout.projectDirectory.file("version.txt").asFile.readText().trim()
version = cliVersion

val generatedVersionDir = layout.buildDirectory.dir("generated/cliVersion/kotlin")
val generateCliVersion = tasks.register("generateCliVersion") {
    val versionFile = layout.projectDirectory.file("version.txt")
    val outputDir = generatedVersionDir
    inputs.file(versionFile)
    outputs.dir(outputDir)
    doLast {
        val version = versionFile.asFile.readText().trim()
        val target = outputDir.get()
            .file("work/socialhub/kxweb/cli/CliVersion.kt")
            .asFile
        target.parentFile.mkdirs()
        target.writeText(
            "package work.socialhub.kxweb.cli\n\n" +
                "internal const val CLI_VERSION: String = \"$version\"\n"
        )
    }
}

tasks.register("printCliVersion") {
    doLast {
        println(cliVersion)
    }
}

tasks.configureEach {
    if (name.startsWith("compile") && name.contains("Kotlin", ignoreCase = true)) {
        dependsOn(generateCliVersion)
    }
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    fun configureExecutable(target: KotlinNativeTarget) {
        target.binaries {
            executable {
                entryPoint = "work.socialhub.kxweb.cli.main"
                baseName = "xweb"
            }
        }
    }

    configureExecutable(linuxX64())
    configureExecutable(mingwX64())
    if (HostManager.hostIsMac) {
        configureExecutable(macosArm64())
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generatedVersionDir)
            dependencies {
                implementation(project(":core"))
                implementation(libs.clikt)
                implementation(libs.kotlinx.io.core)
                implementation(libs.serialization.json)
            }
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
