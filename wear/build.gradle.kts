import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.maez.qubitexplorer.wear"
    compileSdk = 36

    defaultConfig {
        // Mismo applicationId que la app de teléfono: en Play se publica como APK de Wear OS
        // dentro de la misma ficha.
        applicationId = "com.maez.qubitexplorer"
        minSdk = 30
        targetSdk = 36
        // Rango propio (1000+) para no chocar con los versionCode de la app del teléfono
        versionCode = 1002
        versionName = "1.1.1"
    }

    // Misma clave de subida que la app del teléfono (keystore.properties, fuera de git)
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
    }

    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    // Protocolo compartido con la app del teléfono
    sourceSets.getByName("main").java.srcDir("../wearlink/src/main/java")

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    buildFeatures { compose = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    // Wear Compose trae un Fragment viejo; 1.3+ es necesario para pedir permisos con ActivityResult
    implementation(libs.fragment)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.wear.compose.material)
    implementation(libs.wear.compose.foundation)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.wearable)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.junit)

    debugImplementation(libs.androidx.ui.tooling)
}
