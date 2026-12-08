plugins {
    // AGP 9 起内置 Kotlin 支持，不再需要 org.jetbrains.kotlin.android 插件
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.eama.english"
    compileSdk = 37

    defaultConfig {
    applicationId = "com.eama.english"
        // 23 = Android 6.0。再低的话 TTS/音频相关 API 与部分第三方
        // 库的最低要求会把可用设备砍掉更多，收益不大。
        minSdk = 23
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    // AGP 9 用 localeFilters 取代已废弃的 resourceConfigurations
    androidResources {
        localeFilters += listOf("zh", "en")
    }

    defaultConfig {
        ndk {
            // 内置离线 TTS 带来 4 个 ABI 的 ONNX Runtime + sherpa 原生库，
            // 合计约 120MB，其中 x86 / x86_64 占 71MB——只有模拟器用得上，
            // 真机一台都用不到，却让安装包白白大一倍。
            // 所以默认只打 ARM 两个 ABI。
            // 需要在 x86 模拟器上调试时用 -Peama.includeX86=true 打开。
            val includeX86 =
                (project.findProperty("eama.includeX86") as String?)?.toBoolean() ?: false
            abiFilters += if (includeX86) {
                listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            } else {
                listOf("arm64-v8a", "armeabi-v7a")
            }
        }
    }

    signingConfigs {
        // 发布签名从 gradle.properties / 环境变量读取，仓库里不存放任何密钥。
        // 未提供时 release 仍可构建，但产物未签名、无法安装——这是有意为之，
        // 避免「以为签好了其实没签」。
        create("release") {
            val storePath = (project.findProperty("EAMA_KEYSTORE") as String?)
                ?: System.getenv("EAMA_KEYSTORE")
            if (storePath != null && file(storePath).exists()) {
                storeFile = file(storePath)
                storePassword = (project.findProperty("EAMA_STORE_PASSWORD") as String?)
                    ?: System.getenv("EAMA_STORE_PASSWORD")
                keyAlias = (project.findProperty("EAMA_KEY_ALIAS") as String?)
                    ?: System.getenv("EAMA_KEY_ALIAS")
                keyPassword = (project.findProperty("EAMA_KEY_PASSWORD") as String?)
                    ?: System.getenv("EAMA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // 开启代码压缩：去掉未使用的类与方法，减小体积、减少可被静态分析的攻击面
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val storePath = (project.findProperty("EAMA_KEYSTORE") as String?)
                ?: System.getenv("EAMA_KEYSTORE")
            if (storePath != null && file(storePath).exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // AGP 9 内置 Kotlin，jvmTarget 通过 kotlin 顶层块配置
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    // 高质量离线 TTS 模块（sherpa-onnx）。gradle 运行时需要能访问 jitpack。
    implementation("com.github.k2-fsa.sherpa-onnx:sherpa-onnx:v1.13.5")
    implementation("androidx.core:core-ktx")
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    debugImplementation(libs.androidx.ui.tooling)
}