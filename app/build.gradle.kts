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

fun localOrEnv(propertyName: String, envName: String): String? {
    val fromLocal = localProperties.getProperty(propertyName)?.trim()?.takeIf { it.isNotEmpty() }
    val fromGradle = (project.findProperty(propertyName) as String?)?.trim()?.takeIf { it.isNotEmpty() }
    val fromEnv = System.getenv(envName)?.trim()?.takeIf { it.isNotEmpty() }
    return fromLocal ?: fromGradle ?: fromEnv
}

fun existingFile(path: String?): java.io.File? =
    path?.let { file(it) }?.takeIf { it.isFile }

fun debugStoreFile(): java.io.File? =
    existingFile(localOrEnv("wingmark.debugStoreFile", "WINGMARK_DEBUG_STORE"))

fun releaseSigningReady(): Boolean {
    val store = existingFile(localOrEnv("wingmark.releaseStoreFile", "WINGMARK_RELEASE_STORE_FILE"))
    val storePassword = localOrEnv("wingmark.releaseStorePassword", "WINGMARK_RELEASE_STORE_PASSWORD")
    val keyAlias = localOrEnv("wingmark.releaseKeyAlias", "WINGMARK_RELEASE_KEY_ALIAS")
    val keyPassword = localOrEnv("wingmark.releaseKeyPassword", "WINGMARK_RELEASE_KEY_PASSWORD")
    return store != null && storePassword != null && keyAlias != null && keyPassword != null
}

android {
    namespace = "com.wingmark.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.wingmark.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 13
        versionName = "1.1.1"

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
                storePassword =
                    localOrEnv("wingmark.debugStorePassword", "WINGMARK_DEBUG_STORE_PASSWORD")
                        ?: "android"
                keyAlias =
                    localOrEnv("wingmark.debugKeyAlias", "WINGMARK_DEBUG_KEY_ALIAS")
                        ?: "androiddebugkey"
                keyPassword =
                    localOrEnv("wingmark.debugKeyPassword", "WINGMARK_DEBUG_KEY_PASSWORD")
                        ?: "android"
            }
        }
        create("release") {
            if (releaseSigningReady()) {
                storeFile =
                    existingFile(localOrEnv("wingmark.releaseStoreFile", "WINGMARK_RELEASE_STORE_FILE"))
                storePassword =
                    localOrEnv("wingmark.releaseStorePassword", "WINGMARK_RELEASE_STORE_PASSWORD")
                keyAlias = localOrEnv("wingmark.releaseKeyAlias", "WINGMARK_RELEASE_KEY_ALIAS")
                keyPassword =
                    localOrEnv("wingmark.releaseKeyPassword", "WINGMARK_RELEASE_KEY_PASSWORD")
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
            if (releaseSigningReady()) {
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
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.org.json)
    testImplementation(libs.okhttp.mockwebserver)
}
