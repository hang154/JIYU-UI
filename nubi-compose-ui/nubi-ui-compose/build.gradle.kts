plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

group = "ai.decisionos.nubi"
version = "2.0.0-compose-alpha.10"

android {
    namespace = "ai.decisionos.nubi.ui.compose"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
        buildConfigField("String", "UI_VERSION", "\"${project.version}\"")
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
    // Same parser and GFM extension as the app’s ChatMarkdownHtml.
    implementation("com.atlassian.commonmark:commonmark-ext-gfm-tables:0.13.0")
    val composeBom = platform("androidx.compose:compose-bom:2025.05.00")
    api(composeBom)
    api("androidx.compose.ui:ui")
    api("androidx.compose.ui:ui-graphics")
    api("androidx.compose.foundation:foundation")
    api("androidx.compose.animation:animation")
    api("androidx.compose.material3:material3")
    api("androidx.activity:activity-compose:1.10.1")
    api("androidx.lifecycle:lifecycle-runtime-compose:2.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    api("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
