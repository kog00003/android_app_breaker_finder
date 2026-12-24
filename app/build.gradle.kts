import java.text.SimpleDateFormat
import java.util.Date

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

fun getDate(): String = SimpleDateFormat("yy.MM.dd.HHmm").format(Date())
fun getDateInt(): Int = SimpleDateFormat("yyMMdd").format(Date()).toInt()


android {
    namespace = "com.bxv.breakerfinder"
    compileSdk = 34

    signingConfigs {
        create("release") {
            storeFile = file("/media/vapp/androidstudioKey.jks")
            storePassword = providers.gradleProperty("RELEASE_KEY_PASSWORD").get()
            keyAlias = "key0"
            keyPassword = providers.gradleProperty("RELEASE_KEY_PASSWORD").get()
        }
    }
    defaultConfig {
        applicationId = "com.bxv.breakerfinder"
        minSdk = 26
        targetSdk = 34
        versionCode = getDateInt()
        versionName = getDate()
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("release")
          // versionNameSuffix = ".release"
        }
        create("releaseTest") {
            initWith(getByName("release"))
            isMinifyEnabled = false
            matchingFallbacks += "release"
        }
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            versionNameSuffix = ".debug"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
