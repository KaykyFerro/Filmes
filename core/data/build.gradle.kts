plugins {
    alias(libs.plugins.kotlin.multiplatform)
}
kotlin {
    jvm()
    sourceSets {
        commonMain.dependencies { implementation(project(":core:domain")) }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}
