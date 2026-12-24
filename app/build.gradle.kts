plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.gastitos"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.gastitos"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        compose = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.legacy.support.v4)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.material)
    implementation(libs.material3)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.ui.test.junit4)
    debugImplementation(libs.ui.test.manifest)
    debugImplementation(libs.ui.tooling)

    // Repositorio para usar MPAndroidChart: Librería de gráficos
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    // Cliente HTTP para consumir servicios web REST (pedir / enviar datos a un servidor web por URLs, devuelve JSON) por HTTPS en segundo plano
    implementation("com.squareup.retrofit2:retrofit:2.11.0")

    // Conversor JSON para transformar respuestas de la API en objetos Java
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    // Lectura de metadatos EXIF que normaliza la orientación de fotos de la cámara
    implementation("androidx.exifinterface:exifinterface:1.3.7")
}