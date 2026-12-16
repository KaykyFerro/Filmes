plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
    jvm()
    sourceSets {
        val jvmMain by getting {
            dependencies {
                implementation(project(":core:domain"))
                implementation(project(":core:data"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(compose.desktop.currentOs)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation(compose.foundation)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.cart3r.desktop.MainKt"

        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi)
            packageName = "CART3R"
            packageVersion = "0.2.1"

            windows {
                // Explicitly create both Start Menu and desktop entries.
                shortcut = true
                menuGroup = "CART3R"
                // Keep this UUID unchanged in future releases so MSI upgrades
                // recognize and replace the existing installation.
                upgradeUuid = "95385dfc-2e7a-4043-b537-92772f2d5d17"
            }
        }
    }
}
