plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "pl.dart.licznik"
    compileSdk = 34

    defaultConfig {
        applicationId = "pl.dart.licznik"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Stały klucz podpisu: dzięki niemu kolejne wersje instalują się
    // jako aktualizacja i nie kasują zapisanych gier i graczy.
    signingConfigs {
        create("dart") {
            storeFile = file("dart-keystore.jks")
            storePassword = "dartdart"
            keyAlias = "dart"
            keyPassword = "dartdart"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("dart")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("dart")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
