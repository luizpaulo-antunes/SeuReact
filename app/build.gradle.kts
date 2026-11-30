import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val sherpaVersion = "2.0.3"
val sherpaAarUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$sherpaVersion/sherpa-onnx-$sherpaVersion.aar"
val sherpaAarSha256 = "4c766e2e74c9d33d595338c21fe3b305c73ba45d47e96a235675c33142a2ec50"
val whisperModelName = "sherpa-onnx-whisper-base"
val whisperModelUrl = "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/$whisperModelName.tar.bz2"
val whisperModelSha256 = "911b2083efd7c0dca2ac3b358b75222660dc09fb716d64fbfc417ba6c99ff3de"
val sherpaCache = rootProject.layout.projectDirectory.dir(".gradle/sherpa-onnx")
val sherpaAar = sherpaCache.file("sherpa-onnx-$sherpaVersion.aar")
val whisperModelArchive = sherpaCache.file("$whisperModelName.tar.bz2")
val generatedWhisperAssets = layout.buildDirectory.dir("generated/whisperAssets")

fun sha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { byte ->
        (byte.toInt() and 0xff).toString(16).padStart(2, '0')
    }
}

fun downloadVerified(url: String, expectedSha256: String, destination: File, description: String) {
    if (destination.exists() && sha256(destination) == expectedSha256) return
    destination.parentFile.mkdirs()
    val temporaryFile = File(destination.parentFile, "${destination.name}.download")
    temporaryFile.delete()
    val connection = URI(url).toURL().openConnection().apply {
        connectTimeout = 30_000
        readTimeout = 180_000
        setRequestProperty("User-Agent", "SeuReact-Android-Build")
    }
    connection.getInputStream().use { input ->
        temporaryFile.outputStream().buffered().use(input::copyTo)
    }
    check(sha256(temporaryFile) == expectedSha256) {
        "Checksum inválido para $description."
    }
    destination.delete()
    check(temporaryFile.renameTo(destination)) {
        "Não foi possível armazenar $description."
    }
}

val prepareSherpaRuntime by tasks.registering {
    inputs.property("runtimeUrl", sherpaAarUrl)
    inputs.property("runtimeSha256", sherpaAarSha256)
    outputs.file(sherpaAar)

    doLast {
        downloadVerified(sherpaAarUrl, sherpaAarSha256, sherpaAar.asFile, "o runtime sherpa-onnx")
    }
}

val prepareWhisperModel by tasks.registering {
    inputs.property("modelUrl", whisperModelUrl)
    inputs.property("modelSha256", whisperModelSha256)
    outputs.dir(generatedWhisperAssets)

    doLast {
        val archive = whisperModelArchive.asFile
        downloadVerified(whisperModelUrl, whisperModelSha256, archive, "o modelo Whisper em português")
        val destination = generatedWhisperAssets.get().asFile
        destination.deleteRecursively()
        project.copy {
            from(tarTree(resources.bzip2(archive)))
            include(
                "$whisperModelName/base-encoder.int8.onnx",
                "$whisperModelName/base-decoder.int8.onnx",
                "$whisperModelName/base-tokens.txt",
            )
            into(destination)
        }
        File(destination, "$whisperModelName/uuid").writeText(whisperModelSha256)
    }
}

android {
    namespace = "com.seureact.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.seureact.app"
        minSdk = 29
        targetSdk = 36
        versionCode = 24
        versionName = "0.3.0-rc.13"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
        ndk.abiFilters += "arm64-v8a"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures.compose = true
    packaging.resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    androidResources.noCompress += "onnx"
    sourceSets["main"].assets.srcDir(generatedWhisperAssets)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    val media3Version = "1.11.1"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui:$media3Version")
    implementation("androidx.media3:media3-transformer:$media3Version")
    implementation("androidx.media3:media3-effect:$media3Version")

    val cameraVersion = "1.7.0"
    implementation("androidx.camera:camera-core:$cameraVersion")
    implementation("androidx.camera:camera-camera2:$cameraVersion")
    implementation("androidx.camera:camera-lifecycle:$cameraVersion")
    implementation("androidx.camera:camera-video:$cameraVersion")
    implementation("androidx.camera:camera-view:$cameraVersion")
    implementation("androidx.camera.media3:media3-effect:1.0.0-alpha04")

    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation(files(sherpaAar).builtBy(prepareSherpaRuntime))
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.room:room-testing:$roomVersion")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

tasks.named("preBuild").configure {
    dependsOn(prepareSherpaRuntime, prepareWhisperModel)
}
