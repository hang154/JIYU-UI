plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val secure = rootProject.file("../jiyu-secure")
android {
    namespace = "com.jiyu.agent"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.jiyu.agent"
        minSdk = 28
        targetSdk = 36
        versionCode = 3
        versionName = "1.0.2"
    }
    buildTypes { debug { applicationIdSuffix = ".dev" } }
    sourceSets["main"].java.srcDirs(secure.resolve("core"), secure.resolve("android"))
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
val prepareCrypto by tasks.registering(Exec::class) {
    workingDir(secure)
    commandLine("./watch", "./build.sh", "android")
    inputs.files(secure.resolve("build.sh"), secure.resolve("prepare.py"), fileTree(secure.resolve("core")), secure.resolve("pc/Bridge.java"))
    outputs.files(secure.resolve("build/signal/client.jar"),secure.resolve("build/signal/android.aar"))
}
dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
    implementation(project(":nubi-ui-compose"))
    implementation(files(secure.resolve("build/signal/client.jar"),secure.resolve("build/signal/android.aar")).builtBy(prepareCrypto))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    testImplementation("junit:junit:4.13.2")
}
val signalNotices by tasks.registering(Sync::class) {
    from(secure.resolve("LIBSIGNAL-LICENSE.txt"))
    from(secure.resolve("LIBSIGNAL-NOTICE.txt"))
    into(layout.buildDirectory.dir("generated/signalNotices"))
}
android.sourceSets["main"].assets.srcDir(signalNotices)
tasks.named("preBuild") { dependsOn(signalNotices) }
