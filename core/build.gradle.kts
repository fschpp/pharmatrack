// Núcleo en Kotlin puro. Sus pruebas se corren con scripts/verificar.sh (no con Gradle).
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(kotlin("test"))
}
