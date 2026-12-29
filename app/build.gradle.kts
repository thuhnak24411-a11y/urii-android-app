import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun configProp(key: String, defaultValue: String): String {
    val fromGradle = providers.gradleProperty(key).orNull
    val fromLocal = localProps.getProperty(key)
    val value = (fromGradle ?: fromLocal ?: defaultValue).trim()
    return value
}

fun asBuildConfigString(value: String): String {
    val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
    return "\"$escaped\""
}

fun normalizeBaseUrl(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
}

val defaultProductionApiUrl = "https://urii-android-app-production.up.railway.app/"
val debugApiBaseUrl = normalizeBaseUrl(configProp("URII_DEBUG_API_BASE_URL", defaultProductionApiUrl))
val stagingApiBaseUrl = normalizeBaseUrl(configProp("URII_STAGING_API_BASE_URL", defaultProductionApiUrl))
val releaseApiBaseUrl = normalizeBaseUrl(configProp("URII_RELEASE_API_BASE_URL", defaultProductionApiUrl))
val googleWebClientId = configProp("URII_GOOGLE_WEB_CLIENT_ID", "")

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

val releaseStoreFilePath = (System.getenv("URII_KEYSTORE_PATH") ?: keystoreProps.getProperty("storeFile"))?.trim().orEmpty()
val releaseStorePassword = (System.getenv("URII_KEYSTORE_PASSWORD") ?: keystoreProps.getProperty("storePassword")).orEmpty()
val releaseKeyAlias = (System.getenv("URII_KEY_ALIAS") ?: keystoreProps.getProperty("keyAlias")).orEmpty()
val releaseKeyPassword = (System.getenv("URII_KEY_PASSWORD") ?: keystoreProps.getProperty("keyPassword")).orEmpty()
val hasReleaseSigning = releaseStoreFilePath.isNotEmpty() &&
    rootProject.file(releaseStoreFilePath).exists() &&
    releaseStorePassword.isNotEmpty() &&
    releaseKeyAlias.isNotEmpty() &&
    releaseKeyPassword.isNotEmpty()

base {
    archivesName.set("UriiShopping")
}

android {
    namespace = "com.urii.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.urii.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", asBuildConfigString(googleWebClientId))
        buildConfigField("Boolean", "ENABLE_FACEBOOK_LOGIN", "true")
        buildConfigField("Boolean", "ENABLE_MOMO_PAYMENT", "false")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFilePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            buildConfigField("String", "API_BASE_URL", asBuildConfigString(debugApiBaseUrl))
            buildConfigField("String", "ENV_NAME", asBuildConfigString("debug"))
        }
        create("staging") {
            initWith(getByName("release"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("String", "API_BASE_URL", asBuildConfigString(stagingApiBaseUrl))
            buildConfigField("String", "ENV_NAME", asBuildConfigString("staging"))
            matchingFallbacks += listOf("release")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "API_BASE_URL", asBuildConfigString(releaseApiBaseUrl))
            buildConfigField("String", "ENV_NAME", asBuildConfigString("release"))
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.socket.io.client) {
        exclude(group = "org.json", module = "json")
    }

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
