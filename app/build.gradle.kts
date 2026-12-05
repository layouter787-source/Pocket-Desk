import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

fun runCommand(workDir: File, vararg command: String): Pair<Int, String> {
    val process = ProcessBuilder(command.toList())
        .directory(workDir)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().readText()
    return process.waitFor() to output
}

val buildDirFile = layout.buildDirectory.get().asFile

// --- Fase 0: compila o programa nativo de teste (app/native/probe.c) com o NDK ---
// O resultado vai para build/generated/probe/arm64-v8a/libpdprobe.so e é empacotado no APK.
// Se o NDK não for encontrado, o APK é gerado sem o programa e o app avisa na tela.
val probeSource = file("native/probe.c")
val probeOutDir = File(buildDirFile, "generated/probe")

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
        val (code, log) = runCommand(
            buildDirFile,
            clang.absolutePath,
            "-O2",
            "-pie",
            "-Wl,-z,max-page-size=16384",
            "-o", out.absolutePath,
            probeSource.absolutePath
        )
        if (code != 0) {
            throw GradleException("Falha ao compilar o programa nativo de teste:\n$log")
        }
    }
}

// --- Fase 0: carregador glibc para o teste do caminho Box64/Wine ---
// Baixa o pacote libc6-arm64-cross do repositório Ubuntu (o apt confere as assinaturas),
// extrai com dpkg-deb e separa:
//  - ld-linux-aarch64.so.1 -> vai como biblioteca nativa do APK (libglibcld.so), onde pode ser executado;
//  - libc.so.6 -> vai como asset e é copiado para a pasta de dados só durante o teste.
// Se algo falhar, o APK é gerado sem esses arquivos e o app avisa na tela.
val glibcOutDir = File(buildDirFile, "generated/glibc")

val prepareGlibc by tasks.registering {
    outputs.dir(glibcOutDir)
    doLast {
        val work = File(buildDirFile, "glibc-work")
        work.deleteRecursively()
        work.mkdirs()
        glibcOutDir.deleteRecursively()

        try {
            runCommand(work, "sudo", "-n", "apt-get", "update", "-qq")
        } catch (e: Exception) {
            logger.warn("apt-get update não executado: ${e.message}")
        }

        val download = try {
            runCommand(work, "apt-get", "download", "libc6-arm64-cross")
        } catch (e: Exception) {
            -1 to (e.message ?: "")
        }
        val deb = work.listFiles { f: File -> f.name.endsWith(".deb") }?.firstOrNull()
        if (download.first != 0 || deb == null) {
            logger.warn(
                "Não foi possível baixar libc6-arm64-cross (código ${download.first}). " +
                    "Teste glibc não incluído.\n${download.second}"
            )
            return@doLast
        }

        val extracted = File(work, "extracted")
        extracted.mkdirs()
        val (code, log) = runCommand(work, "dpkg-deb", "-x", deb.absolutePath, extracted.absolutePath)
        if (code != 0) {
            logger.warn("Falha ao extrair ${deb.name}:\n$log\nTeste glibc não incluído.")
            return@doLast
        }
        val version = runCommand(work, "dpkg-deb", "-f", deb.absolutePath, "Version").second.trim()

        val loader = extracted.walkTopDown().firstOrNull { it.name == "ld-linux-aarch64.so.1" && it.exists() }
        val libc = extracted.walkTopDown().firstOrNull { it.name == "libc.so.6" && it.exists() }
        if (loader == null || libc == null) {
            logger.warn("ld-linux-aarch64.so.1 ou libc.so.6 não encontrados em ${deb.name}. Teste glibc não incluído.")
            return@doLast
        }

        val jniDir = File(glibcOutDir, "jni/arm64-v8a")
        val assetsDir = File(glibcOutDir, "assets/glibc")
        jniDir.mkdirs()
        assetsDir.mkdirs()
        Files.copy(loader.toPath(), File(jniDir, "libglibcld.so").toPath(), StandardCopyOption.REPLACE_EXISTING)
        Files.copy(libc.toPath(), File(assetsDir, "libc.so.6").toPath(), StandardCopyOption.REPLACE_EXISTING)
        File(assetsDir, "glibc_version.txt")
            .writeText("libc6-arm64-cross $version (pacote do repositório Ubuntu usado no build)")
        logger.lifecycle("glibc incluído: libc6-arm64-cross $version")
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
        versionName = "0.0.4-fase1"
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
            jniLibs.srcDir(File(glibcOutDir, "jni"))
            assets.srcDir(File(glibcOutDir, "assets"))
        }
    }

    packaging {
        jniLibs {
            // Extrai as libs nativas para o disco; sem isso os programas de teste não podem ser executados.
            useLegacyPackaging = true
        }
    }
}

tasks.named("preBuild") {
    dependsOn(buildProbe, prepareGlibc)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
}
