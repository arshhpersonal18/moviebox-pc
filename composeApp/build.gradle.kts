import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    sourceSets {
        jvmMain.dependencies {
            implementation(project(":core:model"))
            implementation(project(":core:network"))
            implementation(project(":core:database"))
            implementation(project(":core:playback"))
            implementation(project(":core:designsystem"))
            implementation(project(":data"))

            implementation(compose.desktop.currentOs)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons)
            implementation(libs.compose.ui)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)

            implementation("me.friwi:jcefmaven:152.0.6")
            implementation("me.friwi:jcef-natives-windows-amd64:jcef-17e805a+cef-152.0.6+g708dc14+chromium-152.0.7977.83")
        }

        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.junit.jupiter)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.moviebox.desktop.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.AppImage)
            packageName = "Moviebox"
            packageVersion = "2.1.0"
            description = "Moviebox PC v2.1.0 — Desktop Cinema Client"
            vendor = "Arshit Gautam (@arshhispro)"

            windows {
                iconFile.set(project.file("src/jvmMain/resources/Moviebox.ico"))
                menuGroup = "Moviebox"
                perUserInstall = true
                upgradeUuid = "8B2C4E10-7F3A-4C9E-9A2D-1E5F7A9C2000"
            }

            modules(
                "java.sql",
                "java.naming",
                "java.desktop",
                "java.net.http",
                "java.logging",
                "java.xml",
                "jdk.unsupported"
            )
        }
    }
}
