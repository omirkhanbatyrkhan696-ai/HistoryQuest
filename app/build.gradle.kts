import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val secrets = Properties().apply {
    rootProject.file("signing.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun secret(name: String) = System.getenv(name) ?: secrets.getProperty(name)
val signed = listOf("KEYSTORE_PATH", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").all { !secret(it).isNullOrBlank() }

android {
    namespace = "com.example.historyquest"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.historyquest"
        minSdk = 24
        targetSdk = 36
        versionCode = providers.gradleProperty("releaseCode").orElse("10000").get().toInt()
        versionName = providers.gradleProperty("releaseName").orElse("1.0.0").get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signed) create("production") {
            storeFile = rootProject.file(secret("KEYSTORE_PATH")!!)
            storePassword = secret("KEYSTORE_PASSWORD")
            keyAlias = secret("KEY_ALIAS")
            keyPassword = secret("KEY_PASSWORD")
        }
    }
    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        create("staging") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
        }
        release {
            if (signed) signingConfig = signingConfigs.getByName("production")
            optimization {
                enable = !providers.gradleProperty("noOptimize").isPresent
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}