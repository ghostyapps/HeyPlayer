// 1. BU IMPORTLAR GEREKLİ (Çünkü android bloğu içinde "java" kelimesi karışıyor)
import java.text.SimpleDateFormat
import java.util.Date

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.ghostyapps.heyplayer"

    // Kütüphanelerin çalışması için SDK 36 gerekiyor
    compileSdk = 36

    // APK çıktısını isimlendirme kodu
    applicationVariants.all {
        val variant = this
        variant.outputs
            .map { it as com.android.build.gradle.internal.api.BaseVariantOutputImpl }
            .forEach { output ->
                // 1. Uygulama Adı
                val appName = "HeyPlayer"

                // 2. Tarih ve Saat (Import ettiğimiz sınıfları direkt kullanıyoruz)
                val date = SimpleDateFormat("yyyy-MM-dd_HH-mm").format(Date())

                // 3. Yeni Dosya İsmi
                val newName = "${appName}_v${variant.versionName}_${date}.apk"

                output.outputFileName = newName
            }
    } // <-- EKSİK OLAN PARANTEZ BUYDU, EKLENDİ.

    defaultConfig {
        applicationId = "com.ghostyapps.heyplayer"
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "1.21"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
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
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")

    // Eksik olan kütüphaneler:
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("androidx.documentfile:documentfile:1.0.1")

    // ViewBinding kullanıyorsak (Gerekli)
    implementation("androidx.databinding:viewbinding:8.2.2")

    // ViewModel delegeleri (activityViewModels vb.) için gerekli
    implementation("androidx.fragment:fragment-ktx:1.6.2")

    // Coroutines için gerekli
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")

    // Medya oynatmanın kalbi (Media3 ExoPlayer)
    implementation("androidx.media3:media3-exoplayer:1.2.0")
    implementation("androidx.media3:media3-common:1.2.0")
    implementation("androidx.media3:media3-session:1.2.0")
    implementation("com.airbnb.android:lottie:6.1.0")
}