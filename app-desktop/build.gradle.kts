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
                implementation("io.coil-kt:coil-compose:2.7.0")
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
            packageVersion = "0.3.0"

            windows {
                shortcut = true
                menuGroup = "CART3R"
                upgradeUuid = "95385dfc-2e7a-4043-b537-92772f2d5d17"
            }
        }
    }
}
