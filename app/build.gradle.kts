import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

/** Depodaki gizli olmayan istemci ayarları (bkz. config/istemci.properties). */
val clientProps = Properties().apply {
    val f = rootProject.file("config/istemci.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

/** Ayar sırası: -P gradle property -> ortam değişkeni -> local.properties -> config/istemci.properties -> varsayılan. */
fun cfg(name: String, default: String = ""): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: localProps.getProperty(name)?.takeIf { it.isNotBlank() }
        ?: clientProps.getProperty(name)?.trim()?.takeIf { it.isNotBlank() }
        ?: default

fun quoted(v: String) = "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.rasto.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.rasto.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0-asama1"

        buildConfigField("String", "NAKAMA_HOST", quoted(cfg("RASTO_NAKAMA_HOST")))
        buildConfigField("int", "NAKAMA_PORT", cfg("RASTO_NAKAMA_PORT", "7350").toIntOrNull()?.toString() ?: "7350")
        buildConfigField("boolean", "NAKAMA_SSL", (cfg("RASTO_NAKAMA_SSL", "false") == "true").toString())
        buildConfigField("String", "NAKAMA_SERVER_KEY", quoted(cfg("RASTO_NAKAMA_SERVER_KEY")))
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", quoted(cfg("RASTO_GOOGLE_WEB_CLIENT_ID")))
    }

    signingConfigs {
        getByName("debug") {
            // Projeye özel debug anahtarı: Google Cloud'daki Android OAuth istemcisinin
            // SHA-1 parmak izi her derlemede aynı kalsın diye. Sadece debug içindir.
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        val releaseStore = cfg("RASTO_RELEASE_STORE_FILE")
        if (releaseStore.isNotBlank()) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = cfg("RASTO_RELEASE_STORE_PASSWORD")
                keyAlias = cfg("RASTO_RELEASE_KEY_ALIAS")
                keyPassword = cfg("RASTO_RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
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
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(project(":networking"))
    implementation(project(":authentication"))
    implementation(project(":profile"))
    implementation(project(":games"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
}
