import org.gradle.api.tasks.testing.logging.TestExceptionFormat

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// La clave de firma no está en el repositorio: CI la crea desde el secreto FIRMA_BASE64.
val clave = file("farmacia.keystore")
val numeroDeBuild = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

android {
    namespace = "farmacia.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "farmacia.app"
        minSdk = 26
        targetSdk = 36
        versionCode = numeroDeBuild
        versionName = "1.$numeroDeBuild"
    }

    signingConfigs {
        getByName("debug") {
            if (clave.exists()) {
                storeFile = clave
                storePassword = "farmacia"
                keyAlias = "farmacia"
                keyPassword = "farmacia"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Sin esto el informe de CI no muestra por qué falló una prueba.
                // Robolectric baja el Android de prueba de Maven Central, que da 429 a los runners de GitHub: usa el espejo de Google.
                it.systemProperty("robolectric.dependency.repo.id", "espejo-central")
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2/")
                it.testLogging {
                    events("failed")
                    exceptionFormat = TestExceptionFormat.FULL
                }
            }
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.work.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
