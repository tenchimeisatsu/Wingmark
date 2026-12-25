import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.ksp)
    alias(libs.plugins.hilt)
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use { load(it) }
    }
}

fun debugStoreFile(): java.io.File? {
    val candidates =
        listOfNotNull(
            localProperties.getProperty("wingmark.debugStoreFile"),
            System.getenv("WINGMARK_DEBUG_STORE"),
            "/cursor/stores/bc-672339a6-4c8b-46e9-ad55-7d671964585b/internal/signing/wingmark-debug.keystore",
        )
    return candidates.map { file(it) }.firstOrNull { it.isFile }
}

android {
    namespace = "com.wingmark.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.wingmark.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.0.0"

        val catalogPackUrl =
            project.findProperty("wingmark.catalogPackUrl") as String? ?: ""
        val catalogPackSha256 =
            project.findProperty("wingmark.catalogPackSha256") as String? ?: ""
        val catalogImagesBaseUrl =
            project.findProperty("wingmark.catalogImagesBaseUrl") as String? ?: ""
        val soundIdApiBaseUrl =
            project.findProperty("wingmark.soundIdApiBaseUrl") as String? ?: ""
        buildConfigField("String", "CATALOG_PACK_URL", "\"$catalogPackUrl\"")
        buildConfigField("String", "CATALOG_PACK_SHA256", "\"$catalogPackSha256\"")
        buildConfigField("String", "CATALOG_IMAGES_BASE_URL", "\"$catalogImagesBaseUrl\"")
        buildConfigField("String", "SOUND_ID_API_BASE_URL", "\"$soundIdApiBaseUrl\"")
    }

    signingConfigs {
        getByName("debug") {
            debugStoreFile()?.let { store ->
                storeFile = store
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

hilt {
    enableAggregatingTask = true
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:database"))
    implementation(libs.androidx.room.ktx)
    implementation(project(":core:audio"))
    implementation(project(":core:birdnet"))
    implementation(project(":core:map"))
    implementation(project(":core:backup"))
    implementation(project(":core:weather"))
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.play.services.location)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.org.json)
}
