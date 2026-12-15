import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")
}

val localProperties = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) {
        archivo.inputStream().use { load(it) }
    }
}

// Firma del APK release. Las credenciales están en keystore.properties
// (llave de demostración del proyecto, no reutilizar fuera de este trabajo).
val keystoreProperties = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) {
        archivo.inputStream().use { load(it) }
    }
}

// 10.0.2.2 es el host del PC visto desde el emulador de Android.
// Para un celular físico, cambiar API_HOST en local.properties por la IP LAN del PC.
val apiHost = localProperties.getProperty("API_HOST") ?: "10.0.2.2"
val apiMedPort = localProperties.getProperty("API_MED_PORT") ?: "6767"
val apiOpsPort = localProperties.getProperty("API_OPS_PORT") ?: "8082"

android {
    namespace = "com.example.cloromonitoreo" // mantén tu namespace original si es distinto
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.cloromonitoreo"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_MEDICIONES_BASE_URL", "\"http://$apiHost:$apiMedPort/\"")
        buildConfigField("String", "API_OPERACIONES_BASE_URL", "\"http://$apiHost:$apiOpsPort/\"")
    }

    signingConfigs {
        if (keystoreProperties.getProperty("storeFile") != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Genera el reporte de cobertura de las pruebas unitarias con JaCoCo.
            enableUnitTestCoverage = true
        }
        release {
            if (keystoreProperties.getProperty("storeFile") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // AndroidX & Compose base
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Navigation & Material Icons (Guías 10 y 11)
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.material:material-icons-extended")

    // Lifecycle & Corrutinas (Guías 9, 10 y 11)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Room SQLite local (Guía CRUD / Persistencia local)
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore Preferences (Guía DataStore)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Coil para imágenes (Guía Cámara y Galería)
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Retrofit + OkHttp para consumir ms-mediciones y ms-operaciones
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Pruebas unitarias y de UI
    testImplementation(libs.junit)
    // Mocks y corrutinas para pruebas de ViewModels y repositorios
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}