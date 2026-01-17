plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.led_control"

    // Nếu bạn đang dùng bản Preview SDK 36 thì giữ nguyên.
    // Nếu gặp lỗi build, hãy đổi thành compileSdk = 34 (Android 14) hoặc 35.
    compileSdkPreview = "Baklava" // Hoặc giữ nguyên cấu hình cũ của bạn nếu nó chạy ổn
    // compileSdk = 34

    defaultConfig {
        applicationId = "com.example.led_control"
        minSdk = 24
        targetSdk = 34 // Khuyến nghị dùng bản Stable (34 hoặc 35) thay vì 36 (Preview) để tránh lỗi thư viện
        versionCode = 1
        versionName = "1.0"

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
    }
}

dependencies {
    // --- CÁC THƯ VIỆN CẦN THIẾT CHO DỰ ÁN SMART HOME ---

    // 1. Điều hướng giữa các màn hình (Home <-> Stats)
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // 2. Icon mở rộng (Cho các icon Tầng, Thiết bị...)
    implementation("androidx.compose.material:material-icons-extended:1.6.0")

    // 3. MQTT Paho (Giao thức kết nối IoT)
    implementation("org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5")

    // 4. GSON (QUAN TRỌNG: Để xử lý bản tin JSON "Send/Recv")
    implementation("com.google.code.gson:gson:2.10.1")

    // 5. Coroutines (Xử lý chạy nền cho MQTT)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // --- CÁC THƯ VIỆN MẶC ĐỊNH CỦA ANDROID ---
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}