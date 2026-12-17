
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Đọc cấu hình Supabase từ local.properties
val config = Properties()

val localFile = rootProject.file("local.properties")

if (localFile.exists()) {
    localFile.inputStream().use { input ->
        config.load(input)
    }
}

// Chuyển giá trị thành chuỗi hợp lệ cho BuildConfig
fun escaped(name: String): String {
    val value = config.getProperty(name, "")

    return "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"") + "\""
}

android {
    namespace = "com.example.ungdungbanthoitrang"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.ungdungbanthoitrang"

        minSdk = 24
        targetSdk = 37

        versionCode = 2
        versionName = "2.0-supabase"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        // Cấu hình kết nối Supabase
        buildConfigField(
            "String",
            "SUPABASE_URL",
            escaped("SUPABASE_URL")
        )

        buildConfigField(
            "String",
            "SUPABASE_PUBLISHABLE_KEY",
            escaped("SUPABASE_PUBLISHABLE_KEY")
        )
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    // AndroidX
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.okhttp)

    // Google Tasks API (không phải Firebase)
    implementation(
        "com.google.android.gms:play-services-tasks:18.2.0"
    )

    // Tải và hiển thị hình ảnh
    implementation(
        "com.github.bumptech.glide:glide:4.16.0"
    )

    // Unit Test
    testImplementation(libs.junit)

    // Android Test
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
