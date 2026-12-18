import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Local credentials are for the hackathon debug build only.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val debugKey = localProps.getProperty("ANTHROPIC_API_KEY").orEmpty().ifBlank {
    val file = rootProject.file(".env.local")
    val env = Properties().apply { if (file.exists()) file.inputStream().use { load(it) } }
    (env.getProperty("ANTHROPIC_API_KEY") ?: env.getProperty("ANTHROPIC-API-KEY")).orEmpty().trim().trim('"', '\'')
}

android {
    namespace = "com.mega.blackoutbuddy"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.mega.blackoutbuddy"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "ANTHROPIC_API_KEY", "\"\"")
        buildConfigField("String", "ANTHROPIC_MODEL", "\"${localProps.getProperty("ANTHROPIC_MODEL", "claude-opus-5-5")}\"")
    }

    buildTypes {
        debug {
            buildConfigField("String", "ANTHROPIC_API_KEY", "\"${debugKey}\"")
        }
        release {
            isMinifyEnabled = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("androidx.webkit:webkit:1.12.1")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
