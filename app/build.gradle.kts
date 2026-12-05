import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// --- Fase 0: compila o programa nativo de teste (app/native/probe.c) com o NDK ---
// O resultado vai para build/generated/probe/arm64-v8a/libpdprobe.so e é empacotado no APK.
// Se o NDK não for encontrado, o APK é gerado sem o programa e o app avisa na tela.
val probeSource = file("native/probe.c")
val probeOutDir = layout.buildDirectory.dir("generated/probe").get().asFile

val buildProbe by tasks.registering {
    inputs.file(probeSource)
    outputs.dir(probeOutDir)
    doLast {
        val ndk = System.getenv("ANDROID_NDK_HOME") ?: System.getenv("ANDROID_NDK_ROOT")
        if (ndk == null) {
            logger.warn("NDK não encontrado (ANDROID_NDK_HOME/ANDROID_NDK_ROOT). Teste nativo não incluído.")
            return@doLast
        }
        val clang = File(
            ndk,
            "toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android26-clang"
        )
        if (!clang.exists()) {
            logger.warn("Compilador do NDK não encontrado em ${clang.path}. Teste nativo não incluído.")
            return@doLast
        }
        val out = File(probeOutDir, "arm64-v8a/libpdprobe.so")
        out.parentFile.mkdirs()
        val process = ProcessBuilder(
            clang.absolutePath,
            "-O2",
            "-pie",
            "-Wl,-z,max-page-size=16384",
            "-o", out.absolutePath,
            probeSource.absolutePath
        ).redirectErrorStream(true).start()
        val log = process.inputStream.bufferedReader().readText()
        if (process.waitFor() != 0) {
            throw GradleException("Falha ao compilar o programa nativo de teste:\n$log")
        }
    }
}

android {
    namespace = "com.pocketdesk.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pocketdesk.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.0.2-fase0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDir(probeOutDir)
        }
    }

    packaging {
        jniLibs {
            // Extrai as libs nativas para o disco; sem isso o programa de teste não pode ser executado.
            useLegacyPackaging = true
        }
    }
}

tasks.named("preBuild") {
    dependsOn(buildProbe)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
}
