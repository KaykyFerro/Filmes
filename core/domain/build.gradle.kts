plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

sourceSets {
    main { kotlin.srcDir("src/commonMain/kotlin") }
    test { kotlin.srcDir("src/commonTest/kotlin") }
}

dependencies {
    testImplementation(kotlin("test"))
}
