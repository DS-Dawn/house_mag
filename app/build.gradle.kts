plugins {
    alias(libs.plugins.android.application)
}

android {
    // 保持你的原有配置不变
    namespace = "com.example.house_mag"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.house_mag"
        minSdk = 28
        targetSdk = 35
        versionCode = 10
        versionName = "2.0"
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
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // 核心 AndroidX �?    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)

    // Lifecycle �?Navigation
    implementation(libs.lifecycle.livedata.ktx)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.activity)

    // 使用 annotation-jvm 替代旧版 annotation
    implementation(libs.annotation.jvm)  // 确保这是 1.9.1

    // 测试依赖
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // 排除其他库可能引入的旧版 annotation
    configurations.all {
        exclude(group = "androidx.annotation", module = "annotation")
    }
}