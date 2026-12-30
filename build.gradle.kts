import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask

plugins {
    kotlin("jvm") version "2.4.20"
    kotlin("plugin.serialization") version "2.4.20"
    id("org.jetbrains.compose") version "1.12.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20"
}

fun sqliteNativePrefixes(osName: String, architecture: String): Set<String>? {
    val os = osName.lowercase()
    val arch = architecture.lowercase()
    return when {
        os.startsWith("windows") -> setOf("org/sqlite/native/Windows/")
        os.startsWith("mac") || os.startsWith("darwin") -> setOf("org/sqlite/native/Mac/")
        os.startsWith("linux") -> {
            val nativeArch = when (arch) {
                "amd64", "x86_64" -> "x86_64"
                "aarch64", "arm64" -> "aarch64"
                else -> null
            }
            nativeArch?.let {
                setOf("org/sqlite/native/Linux/$it/", "org/sqlite/native/Linux-Musl/$it/")
            }
        }
        else -> null
    }
}

fun filterSqliteNativeJar(jar: File, prefixes: Set<String>?) {
    if (prefixes == null) return
    val temporaryJar = File(jar.parentFile, "${jar.name}.filtered")
    try {
        ZipFile(jar).use { source ->
            val entries = source.entries().asSequence().toList()
            check(entries.any { entry -> !entry.isDirectory && prefixes.any(entry.name::startsWith) }) {
                "No SQLite native library found for $prefixes in $jar"
            }
            check(entries.none { it.name.matches(Regex("META-INF/[^/]+\\.(SF|RSA|DSA|EC)", RegexOption.IGNORE_CASE)) }) {
                "Cannot filter signed SQLite JAR: $jar"
            }
            ZipOutputStream(temporaryJar.outputStream().buffered()).use { target ->
                for (entry in entries) {
                    if (!entry.isDirectory && entry.name.startsWith("org/sqlite/native/") &&
                        prefixes.none(entry.name::startsWith)
                    ) continue
                    val copy = ZipEntry(entry.name)
                    copy.time = entry.time
                    target.putNextEntry(copy)
                    if (!entry.isDirectory) source.getInputStream(entry).use { it.copyTo(target) }
                    target.closeEntry()
                }
            }
        }
        Files.move(temporaryJar.toPath(), jar.toPath(), StandardCopyOption.REPLACE_EXISTING)
    } finally {
        temporaryJar.delete()
    }
}

val appVersionName: String = providers.gradleProperty("APP_VERSION_NAME").getOrElse("0.1.0")
val appVersionCode: Int = providers.gradleProperty("APP_VERSION_CODE").map { it.toIntOrNull() ?: 1 }.getOrElse(1)
val windowsUpgradeUuid = "d7bfb9d0-6243-4f9e-a81d-e4b5efc4e723"

// Compose Desktop strictly enforces "MAJOR.MINOR.BUILD" numeric format (max 3 parts)
val windowsVersion: String = run {
    val base = appVersionName.substringBefore("-").trim()
    val parts = base.split(".").mapNotNull { it.toIntOrNull() }
    val major = parts.getOrElse(0) { 1 }
    val minor = parts.getOrElse(1) { 0 }
    val patch = parts.getOrElse(2) { 0 }
    "$major.$minor.$patch"
}

// Debian: Pre-releases use tilde notation (e.g. 0.1.0~alpha.1) per Debian Policy Manual §5.6.12
val debianPackageVersion: String = appVersionName.replace("-", "~")

// RPM: Base version is strictly numeric; pre-release tags are placed in the Release field
val rpmVersion: String = windowsVersion
val rpmRelease: String = run {
    if (appVersionName.contains("-")) {
        val suffix = appVersionName.substringAfter("-").replace("-", ".")
        "0.$appVersionCode.$suffix"
    } else {
        "1"
    }
}

group = "com.kayoi.pixelplayerdesktop"
version = appVersionName

repositories {
    google()
    mavenCentral()
    maven("https://jitpack.io")
    maven("https://mvn.mchv.eu/repository/mchv/")
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.material3:material3:1.9.0")
    implementation("org.jetbrains.compose.components:components-resources:1.12.1")
    implementation("androidx.navigationevent:navigationevent-compose:1.1.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.1")

    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("org.yaml:snakeyaml:2.4")

    // HTTP Client (OkHttp)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // DI (Koin)
    implementation("io.insert-koin:koin-core:4.0.2")
    implementation("io.insert-koin:koin-compose:4.0.2")

    // Database (SQLite JDBC)
    implementation("org.xerial:sqlite-jdbc:3.47.2.0")

    // Audio Tag Reader & libmpv Audio Engine
    implementation("net.jthink:jaudiotagger:3.0.1")
    implementation("org.gagravarr:vorbis-java-core:0.8")
    implementation("net.java.dev.jna:jna:5.16.0")
    implementation("net.java.dev.jna:jna-platform:5.16.0")
    implementation("io.methvin:directory-watcher:0.19.1")

    // Reorderable LazyList
    implementation("sh.calvin.reorderable:reorderable:2.4.3")

    // MaterialKolor (M3 Dynamic Colors & Quantizer)
    implementation("com.materialkolor:material-kolor:2.0.2")

    // Lyrics Romanization
    implementation("com.atilika.kuromoji:kuromoji-ipadic:0.9.0")
    implementation("com.belerweb:pinyin4j:2.5.1")
    implementation("com.ibm.icu:icu4j:76.1")

    // FileKit (Native File & Directory Picker)
    implementation("io.github.vinceglb:filekit-dialogs:0.16.0")

    // Linux D-Bus & MPRIS
    implementation("com.github.hypfvieh:dbus-java-core:5.1.0")
    implementation("com.github.hypfvieh:dbus-java-transport-native-unixsocket:5.1.0")

    // Telegram (TDLib)
    implementation(platform("it.tdlight:tdlight-java-bom:3.4.0+td.1.8.26"))
    implementation("it.tdlight:tdlight-java")
    val osName = System.getProperty("os.name").lowercase()
    val osArch = System.getProperty("os.arch").lowercase()
    val tdlightClassifier = when {
        osName.contains("linux") && (osArch.contains("aarch64") || osArch.contains("arm64")) -> "linux_arm64_gnu_ssl3"
        osName.contains("linux") -> "linux_amd64_gnu_ssl3"
        osName.contains("win") -> "windows_amd64"
        osName.contains("mac") && (osArch.contains("aarch64") || osArch.contains("arm64")) -> "macos_arm64"
        osName.contains("mac") -> "macos_amd64"
        else -> null
    }
    if (tdlightClassifier != null) {
        runtimeOnly("it.tdlight", "tdlight-natives", classifier = tdlightClassifier)
    }

    // Testing
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
}

configurations.all {
    resolutionStrategy.dependencySubstitution {
        substitute(module("net.java.dev.jna:jna-jpms"))
            .using(module("net.java.dev.jna:jna:5.19.1"))
        substitute(module("net.java.dev.jna:jna-platform-jpms"))
            .using(module("net.java.dev.jna:jna-platform:5.19.1"))
        substitute(module("org.jetbrains.androidx.navigationevent:navigationevent-compose"))
            .using(module("androidx.navigationevent:navigationevent-compose:1.1.1"))
        substitute(module("org.jetbrains.androidx.navigationevent:navigationevent-compose-desktop"))
            .using(module("androidx.navigationevent:navigationevent-compose-desktop:1.1.1"))
    }
}

val generateBuildConfig = tasks.register("generateBuildConfig") {
    val outputDir = layout.buildDirectory.dir("generated/sources/buildConfig/main")
    val vName = appVersionName
    val vCode = appVersionCode
    val localPropsFile = rootProject.file("local.properties")
    val localProps = Properties().apply {
        if (localPropsFile.exists()) localPropsFile.inputStream().use { load(it) }
    }
    val tgApiId = (localProps.getProperty("TELEGRAM_API_ID") ?: System.getenv("TELEGRAM_API_ID"))?.toIntOrNull() ?: 0
    val tgApiHash = localProps.getProperty("TELEGRAM_API_HASH") ?: System.getenv("TELEGRAM_API_HASH") ?: ""

    inputs.property("versionName", vName)
    inputs.property("versionCode", vCode)
    inputs.property("telegramApiId", tgApiId)
    inputs.property("telegramApiHash", tgApiHash)
    outputs.dir(outputDir)

    doLast {
        val dir = outputDir.get().asFile
        val file = File(dir, "com/kayoi/pixelplayerdesktop/BuildConfig.kt")
        file.parentFile.mkdirs()
        file.writeText(
            """
            package com.kayoi.pixelplayerdesktop

            object BuildConfig {
                const val APP_NAME: String = "PixelPlayerDesktop"
                const val APP_VERSION_NAME: String = "$vName"
                const val APP_VERSION_CODE: Int = $vCode
                const val APPLICATION_ID: String = "com.kayoi.pixelplayerdesktop"
                const val TELEGRAM_API_ID: Int = $tgApiId
                const val TELEGRAM_API_HASH: String = "$tgApiHash"
            }
            """.trimIndent() + "\n"
        )
    }
}

kotlin {
    jvmToolchain(21)
    sourceSets.getByName("main").kotlin.srcDir(generateBuildConfig)
}

tasks.test {
    useJUnitPlatform()
}

tasks.register<JavaExec>("runCli") {
    group = "application"
    description = "Runs the CLI debug verification runner"
    mainClass.set("com.kayoi.pixelplayerdesktop.cli.CliRunnerKt")
    classpath = sourceSets["main"].runtimeClasspath
    standardInput = System.`in`
}

// --- MALLOC_ARENA_MAX=2 (glibc per-thread arena capping) ---
// Caps glibc malloc arenas to 2 to prevent per-thread 64 MB arena retention
// that causes RSS to climb to ~1 GB on Linux. See MEMORY_LEAK_FINDINGS.md.
// Applied to ./gradlew run (dev) and to all Linux packaging tasks (prod):
// createDistributable, packageDeb, packageRpm (see .github/workflows/release.yml).
tasks.withType<JavaExec>().matching { it.name == "run" }.configureEach {
    environment("MALLOC_ARENA_MAX", "2")
}

// deb/rpm tasks build their own app image when appImage is unset, so point them
// at the wrapped createDistributable image to include the launcher wrapper.
afterEvaluate {
    if (!System.getProperty("os.name").startsWith("Linux")) return@afterEvaluate

    for (release in listOf(false, true)) {
        val createDistributable = tasks.named<AbstractJPackageTask>(if (release) "createReleaseDistributable" else "createDistributable")
        val appImageDir = createDistributable.flatMap { it.destinationDir.dir("PixelPlayer") }

        for (taskName in if (release) listOf("packageReleaseDeb", "packageReleaseRpm") else listOf("packageDeb", "packageRpm")) {
            tasks.named<AbstractJPackageTask>(taskName) {
                dependsOn(createDistributable)
                appImage.set(appImageDir)
                freeArgs.addAll("--icon", project.file("src/main/resources/icons/icon.png").absolutePath)
            }
        }

        createDistributable.configure {
            doLast {
                val appDir = appImageDir.get().asFile
                val binDir = File(appDir, "bin")
                val launcher = File(binDir, "PixelPlayer")
                val realLauncher = File(binDir, "PixelPlayer.real")

                if (!launcher.exists()) {
                    println("WARNING: PixelPlayer launcher not found at ${launcher.absolutePath}; skipping MALLOC_ARENA_MAX wrapper")
                    return@doLast
                }

                // If already wrapped (PixelPlayer is a shell script with MALLOC_ARENA_MAX), skip
                if (realLauncher.exists()) {
                    try {
                        if (launcher.readText().contains("MALLOC_ARENA_MAX")) {
                            println("MALLOC_ARENA_MAX wrapper already in place; skipping")
                            return@doLast
                        }
                    } catch (_: Exception) {
                        // Binary file, not yet wrapped — proceed below
                    }
                }

                realLauncher.delete()
                // Rename the real jpackage ELF launcher aside
                launcher.renameTo(realLauncher)
                // Copy the .cfg file so the renamed launcher finds its config
                val cfgFile = File(appDir, "lib/app/PixelPlayer.cfg")
                val realCfgFile = File(appDir, "lib/app/PixelPlayer.real.cfg")
                if (cfgFile.exists() && !realCfgFile.exists()) {
                    cfgFile.copyTo(realCfgFile, overwrite = true)
                }
                // Create wrapper script that exports MALLOC_ARENA_MAX=2 before exec'ing the real binary
                File(binDir, "PixelPlayer").writeText(
                    """
                    #!/bin/sh
                    export MALLOC_ARENA_MAX=2
                    exec "$(dirname "$0")/PixelPlayer.real" "$@"
                    """.trimIndent() + "\n"
                )
                File(binDir, "PixelPlayer").setExecutable(true, false)
                println("Created MALLOC_ARENA_MAX=2 wrapper at ${File(binDir, "PixelPlayer").absolutePath}")
            }
        }
    }
}


compose.desktop {
    application {
        mainClass = "MainKt"

        jvmArgs(
            "-Dfile.encoding=UTF-8",
            "-Dsun.jnu.encoding=UTF-8",
            "-Djna.encoding=UTF-8",
            "-Xms48m",
            "-Xmx384m",
            "-XX:+UseG1GC",
            "-XX:G1HeapRegionSize=4m",
            "-XX:MinHeapFreeRatio=20",
            "-XX:MaxHeapFreeRatio=40",
            "-XX:G1PeriodicGCInterval=3000",
            "-XX:+UseStringDeduplication"
        )
        // LinuxWindowMove.kt releases AWT's X11 pointer grab to hand a title-bar drag to the
        // window manager, which needs access to the desktop module's AWT internals.
        if (System.getProperty("os.name").startsWith("Linux")) {
            jvmArgs(
                "--add-opens=java.desktop/java.awt=ALL-UNNAMED",
                "--add-opens=java.desktop/sun.awt=ALL-UNNAMED",
                "--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED"
            )
        }

        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
        }

        nativeDistributions {
            modules(
                "java.sql",
                "java.naming",
                "java.desktop",
                "jdk.unsupported",
                "jdk.security.auth",
                "jdk.crypto.ec",
                "jdk.net",
                "java.instrument",
                "jdk.httpserver"
            )
            appResourcesRootDir.set(project.layout.projectDirectory.dir("src/main/resources-packaged"))

            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Rpm,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg
            )

            packageName = "PixelPlayer"
            packageVersion = windowsVersion
            description = "PixelPlayer Desktop - Modern Material 3 Music Player"
            vendor = "PixelPlayer"
            copyright = "Copyright (C) 2026 Theo Vilardo"

            linux {
                shortcut = true
                packageName = "pixelplayer"
                iconFile.set(project.file("src/main/resources/icons/icon.png"))
                debPackageVersion = debianPackageVersion
                rpmPackageVersion = rpmVersion
                appRelease = rpmRelease
                debMaintainer = "adlifarizi <adlifarizi@users.noreply.github.com>"
                menuGroup = "AudioVideo;Player;Audio;"
                appCategory = "AudioVideo"
                rpmLicenseType = "GPL-3.0"
            }

            windows {
                iconFile.set(project.file("src/main/resources/icons/icon.ico"))
                packageVersion = windowsVersion
                exePackageVersion = windowsVersion
                menuGroup = "PixelPlayer"
                upgradeUuid = windowsUpgradeUuid
            }

            macOS {
                iconFile.set(project.file("src/main/resources/icons/icon.icns"))
                packageVersion = windowsVersion
                dmgPackageVersion = windowsVersion
                bundleID = "com.kayoi.pixelplayerdesktop"
                packageName = "PixelPlayer"
                appCategory = "public.app-category.music"
                minimumSystemVersion = "12.0"
            }
        }
    }
}

fun sha256(file: File): String =
    MessageDigest.getInstance("SHA-256")
        .digest(file.readBytes())
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }

fun downloadIfMissing(url: String, file: File, expectedSha256: String) {
    if (file.exists()) {
        if (sha256(file).equals(expectedSha256, ignoreCase = true)) return
        file.delete()
    }
    println("Downloading ${file.name} from $url...")
    val tempFile = file.resolveSibling("${file.name}.part")
    tempFile.delete()
    URI(url).toURL().openStream().use { input ->
        tempFile.outputStream().use { output -> input.copyTo(output) }
    }
    if (!sha256(tempFile).equals(expectedSha256, ignoreCase = true)) {
        tempFile.delete()
        throw GradleException("SHA-256 mismatch for ${file.name}")
    }
    if (!tempFile.renameTo(file)) {
        tempFile.copyTo(file, overwrite = true)
        tempFile.delete()
    }
}

val innoVersion = "6.7.3"
val innoArchive = layout.projectDirectory.file(".gradle/downloads/tools.innosetup.$innoVersion.nupkg").asFile
val innoDirectory = layout.buildDirectory.dir("tools/innosetup")
val isccOverride = providers.environmentVariable("ISCC").orNull?.takeIf { it.isNotBlank() }

val downloadInnoSetup by tasks.registering {
    val url = "https://api.nuget.org/v3-flatcontainer/tools.innosetup/$innoVersion/${innoArchive.name}"
    val checksum = "F780898E402FF80612CC8D9FCB8C6E02932BD1CB4C900FFDAA31F9341CFB49F4"
    inputs.property("sha256", checksum)
    outputs.file(innoArchive)
    doLast {
        innoArchive.parentFile.mkdirs()
        downloadIfMissing(url, innoArchive, checksum)
    }
}

val setupInnoSetup by tasks.registering(Sync::class) {
    dependsOn(downloadInnoSetup)
    from(zipTree(innoArchive)) {
        include("tools/**")
    }
    into(innoDirectory)
}

tasks.register<Exec>("packageInnoSetup") {
    group = "distribution"
    description = "Builds the Windows x64 installer with Inno Setup"
    dependsOn("createReleaseDistributable")
    if (isccOverride == null) dependsOn(setupInnoSetup)
    commandLine(
        isccOverride ?: innoDirectory.get().file("tools/ISCC.exe").asFile.absolutePath,
        "/DAppVersion=$appVersionName",
        "/DNumericVersion=$windowsVersion",
        "/DLegacyUpgradeCode={$windowsUpgradeUuid}",
        "packaging/windows/PixelPlayer.iss"
    )
}

tasks.register("setupMpvWindows") {
    group = "mpv"
    description = "Downloads and bundles libmpv and Vulkan loader for Windows x64"
    val targetDir = layout.projectDirectory.dir("src/main/resources-packaged/windows/mpv").asFile
    val mpvRelease = "20261210"
    val mpvUrl = "https://github.com/shinchiro/mpv-winbuild-cmake/releases/download/$mpvRelease/mpv-dev-x86_64-$mpvRelease-git-afd386480c.7z"
    val mpvSha256 = "9F7CB0C52E4E1297AA5AB2E33FE59273B81646A8D93B9361042D8D4C875D3AF5"
    val vulkanVersion = "1.4.363.0"
    val vulkanUrl = "https://sdk.lunarg.com/sdk/download/$vulkanVersion/windows/VulkanRT-X64-$vulkanVersion-Components.zip"
    val vulkanSha256 = "A25A927AA8B9F0371048F1861CF88AC3B9BC9B1FB332C42D897C8AB32695769A"
    val downloadDir = layout.buildDirectory.dir("downloads").get().asFile
    val mpvArchiveFile = downloadDir.resolve("mpv-dev-x86_64-$mpvRelease.7z")
    val vulkanArchiveFile = downloadDir.resolve("VulkanRT-X64-$vulkanVersion-Components.zip")
    val expectedBundleVersion = "$mpvRelease+$vulkanVersion"
    val bundleMarker = targetDir.resolve("bundle-version.txt")

    outputs.dir(targetDir)
    onlyIf {
        !targetDir.resolve("libmpv-2.dll").exists() ||
            !targetDir.resolve("vulkan-1.dll").exists() ||
            !bundleMarker.exists() ||
            bundleMarker.readText().trim() != expectedBundleVersion
    }

    doLast {
        downloadDir.mkdirs()
        targetDir.mkdirs()

        downloadIfMissing(mpvUrl, mpvArchiveFile, mpvSha256)
        downloadIfMissing(vulkanUrl, vulkanArchiveFile, vulkanSha256)

        val candidates = listOf(
            "7z",
            "C:\\Program Files\\7-Zip\\7z.exe",
            "C:\\Program Files (x86)\\7-Zip\\7z.exe"
        )
        val sevenZip = candidates.firstOrNull { bin ->
            try {
                ProcessBuilder(bin).redirectErrorStream(true).start().waitFor()
                true
            } catch (_: Exception) {
                false
            }
        } ?: throw GradleException("7-Zip (7z) not found. Please install 7-Zip (e.g. 'winget install 7zip.7zip' or https://www.7-zip.org/)")

        fun extract(archive: File, vararg entries: String) {
            println("Extracting ${entries.joinToString()} from ${archive.name} to $targetDir...")
            val cmd = listOf(sevenZip, "e", "-y", archive.absolutePath, "-o${targetDir.absolutePath}", *entries)
            val process = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            if (exitCode != 0) {
                archive.delete()
                throw GradleException("Failed to extract ${archive.name} with 7z (exit code $exitCode):\n$output")
            }
        }

        extract(mpvArchiveFile, "libmpv-2.dll")
        extract(vulkanArchiveFile, "VulkanRT-X64-$vulkanVersion-Components/x64/vulkan-1.dll")
        bundleMarker.writeText("$expectedBundleVersion\n")
        println("libmpv and Vulkan loader Windows bundled successfully.")
    }
}

tasks.register("setupMpvLinux") {
    group = "mpv"
    description = "Bundles libmpv for Linux from host system"
    val targetDir = layout.projectDirectory.dir("src/main/resources-packaged/linux/mpv").asFile
    outputs.dir(targetDir)
    onlyIf {
        !targetDir.resolve("libmpv.so.2").exists() && !targetDir.resolve("libmpv.so").exists()
    }

    doLast {
        val searchDirs = listOf(
            file("/usr/lib/x86_64-linux-gnu"),
            file("/usr/lib64"),
            file("/usr/lib")
        )
        val mpvLibDir = searchDirs.firstOrNull { dir ->
            dir.resolve("libmpv.so.2").exists() || dir.resolve("libmpv.so").exists()
        }

        if (mpvLibDir == null) {
            println("WARNING: libmpv not found on host Linux system. Install with: sudo apt install -y libmpv-dev mpv")
            return@doLast
        }

        println("Bundling libmpv from $mpvLibDir to $targetDir...")
        targetDir.mkdirs()

        val source = listOf("libmpv.so.2", "libmpv.so")
            .map(mpvLibDir::resolve)
            .first { it.isFile }
        source.copyTo(targetDir.resolve(source.name), overwrite = true)

        println("libmpv Linux bundled successfully.")
    }
}

tasks.register("setupMpvMacos") {
    group = "mpv"
    description = "Bundles libmpv for macOS from host system"
    val targetDir = layout.projectDirectory.dir("src/main/resources-packaged/macos/mpv").asFile
    outputs.dir(targetDir)
    onlyIf {
        !targetDir.resolve("libmpv.2.dylib").exists() && !targetDir.resolve("libmpv.dylib").exists()
    }

    doLast {
        val searchDirs = listOf(
            file("/opt/homebrew/lib"),
            file("/usr/local/lib"),
            file("/usr/lib")
        )
        val mpvLibDir = searchDirs.firstOrNull { dir ->
            dir.resolve("libmpv.2.dylib").exists() || dir.resolve("libmpv.dylib").exists()
        }

        if (mpvLibDir == null) {
            println("WARNING: libmpv not found on host macOS system. Install with: brew install mpv")
            return@doLast
        }

        println("Bundling libmpv from $mpvLibDir to $targetDir...")
        targetDir.mkdirs()

        val dylibFiles = mpvLibDir.listFiles { _, name -> name.startsWith("libmpv") && name.endsWith(".dylib") } ?: emptyArray()
        for (file in dylibFiles) {
            val realFile = file.canonicalFile
            val dest = targetDir.resolve(file.name)
            realFile.copyTo(dest, overwrite = true)
        }

        val bundlerCandidates = listOf("dylibbundler", "/opt/homebrew/bin/dylibbundler", "/usr/local/bin/dylibbundler")
        val dylibbundler = bundlerCandidates.firstOrNull { bin ->
            try {
                ProcessBuilder(bin, "-h").redirectErrorStream(true).start().waitFor() == 0
            } catch (_: Exception) {
                false
            }
        }

        if (dylibbundler != null) {
            println("Resolving and bundling dylib dependencies with dylibbundler...")
            val copiedDylibs = targetDir.listFiles { _, name -> name.startsWith("libmpv") && name.endsWith(".dylib") } ?: emptyArray()
            val cmd = mutableListOf(dylibbundler, "-b", "-d", targetDir.absolutePath, "-p", "@loader_path/", "-cd", "-of")
            for (lib in copiedDylibs) {
                cmd.add("-x")
                cmd.add(lib.absolutePath)
            }
            val process = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            if (exitCode != 0) {
                println("WARNING: dylibbundler failed with exit code $exitCode:\n$output")
            } else {
                println("Dependencies bundled successfully with dylibbundler.")
            }

            val allBundledDylibs = targetDir.listFiles { _, name -> name.endsWith(".dylib") } ?: emptyArray()
            for (dylib in allBundledDylibs) {
                var attempts = 0
                while (attempts < 10) {
                    attempts++
                    val otoolProc = ProcessBuilder("otool", "-l", dylib.absolutePath).start()
                    val otoolOutput = otoolProc.inputStream.bufferedReader().readText()
                    otoolProc.waitFor()

                    val rpaths = mutableListOf<String>()
                    val lines = otoolOutput.lines()
                    for (i in lines.indices) {
                        val line = lines[i].trim()
                        if (line.endsWith("LC_RPATH")) {
                            for (j in (i + 1)..minOf(i + 4, lines.size - 1)) {
                                val cand = lines[j].trim()
                                if (cand.startsWith("path ")) {
                                    val rpath = cand.removePrefix("path ").replace(Regex("\\s*\\(offset.*"), "").trim()
                                    rpaths.add(rpath)
                                    break
                                }
                            }
                        }
                    }

                    val duplicates = rpaths.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
                    if (duplicates.isEmpty()) {
                        break
                    }

                    var deletedAny = false
                    for (dup in duplicates) {
                        println("Removing duplicate LC_RPATH '$dup' from ${dylib.name}...")
                        val proc = ProcessBuilder("install_name_tool", "-delete_rpath", dup, dylib.absolutePath)
                            .redirectErrorStream(true)
                            .start()
                        proc.inputStream.bufferedReader().readText()
                        if (proc.waitFor() == 0) {
                            deletedAny = true
                        }
                    }
                    if (!deletedAny) {
                        break
                    }
                }
            }

            for (dylib in allBundledDylibs) {
                try {
                    ProcessBuilder("codesign", "-f", "-s", "-", dylib.absolutePath)
                        .redirectErrorStream(true)
                        .start()
                        .waitFor()
                } catch (_: Exception) {
                }
            }
        } else {
            println("WARNING: dylibbundler not found. Dependent dylibs may not be bundled. Install with: brew install dylibbundler")
        }

        println("libmpv macOS bundled successfully.")
    }
}

tasks.register("buildMacPanelDylib") {
    val srcFile = project.file("native/macos/PixelPlayerPanel.m")
    val outFile = project.file("src/main/resources-packaged/macos/libPixelPlayerPanel.dylib")
    inputs.file(srcFile)
    outputs.file(outFile)
    onlyIf {
        org.gradle.internal.os.OperatingSystem.current().isMacOsX && srcFile.exists()
    }
    doLast {
        outFile.parentFile.mkdirs()
        val process = ProcessBuilder(
            "clang",
            "-framework", "Cocoa",
            "-framework", "QuartzCore",
            "-shared",
            "-fPIC",
            "-arch", "arm64",
            "-arch", "x86_64",
            "-o", outFile.absolutePath,
            srcFile.absolutePath
        ).inheritIO().start()
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            throw GradleException("clang failed to build libPixelPlayerPanel.dylib (exit code $exitCode)")
        }
        println("Built universal libPixelPlayerPanel.dylib -> ${outFile.absolutePath}")
    }
}

tasks.matching {
    it.name.contains("Resource", ignoreCase = true) ||
    it.name.startsWith("package") ||
    it.name == "createDistributable"
}.configureEach {
    if (name != "setupMpvWindows" && name != "setupMpvLinux" && name != "setupMpvMacos" && name != "buildMacPanelDylib") {
        val os = org.gradle.internal.os.OperatingSystem.current()
        if (os.isWindows) {
            dependsOn("setupMpvWindows")
        } else if (os.isLinux) {
            dependsOn("setupMpvLinux")
        } else if (os.isMacOsX) {
            dependsOn("setupMpvMacos")
            dependsOn("buildMacPanelDylib")
        }
    }
}

val sqlitePackagingTarget = sqliteNativePrefixes(System.getProperty("os.name"), System.getProperty("os.arch"))

afterEvaluate {
    tasks.named("proguardReleaseJars") {
        inputs.property("sqliteNativePrefixes", sqlitePackagingTarget?.sorted()?.joinToString(",") ?: "all")
        inputs.property("sqlitePackagingRevision", 1)
        doLast {
            val outputDir = layout.buildDirectory.dir("compose/tmp/main-release/proguard").get().asFile
            val sqliteJar = outputDir.listFiles { file ->
                file.name.startsWith("sqlite-jdbc-") && file.extension == "jar"
            }?.singleOrNull() ?: error("Expected one processed SQLite JDBC JAR in $outputDir")
            filterSqliteNativeJar(sqliteJar, sqlitePackagingTarget)
        }
    }
}

tasks.register("verifySqliteNativePackaging") {
    doLast {
        val sqliteJar = configurations.runtimeClasspath.get().files.single { it.name == "sqlite-jdbc-3.47.2.0.jar" }
        val cases = listOf("Linux" to "amd64", "Linux" to "aarch64", "Windows 11" to "amd64", "Mac OS X" to "aarch64", "Linux" to "arm", "Unknown OS" to "unknown")
        for ((os, arch) in cases) {
            val prefixes = sqliteNativePrefixes(os, arch)
            val candidate = temporaryDir.resolve("sqlite-${os.replace(' ', '-')}-${arch}.jar")
            sqliteJar.copyTo(candidate, overwrite = true)
            filterSqliteNativeJar(candidate, prefixes)
            ZipFile(sqliteJar).use { original ->
                ZipFile(candidate).use { filtered ->
                    val expected = original.entries().asSequence().filter { entry ->
                        !entry.isDirectory && (prefixes == null || !entry.name.startsWith("org/sqlite/native/") ||
                            prefixes.any(entry.name::startsWith))
                    }.map { it.name }.toSet()
                    val actual = filtered.entries().asSequence().filterNot { it.isDirectory }.map { it.name }.toSet()
                    check(expected == actual) { "SQLite contents do not match target $os $arch" }
                    for (name in expected) {
                        check(original.getEntry(name).crc == filtered.getEntry(name).crc) {
                            "SQLite entry changed for target $os $arch: $name"
                        }
                    }
                }
            }
            candidate.delete()
        }
    }
}

compose.resources {
    packageOfResClass = "com.kayoi.pixelplayerdesktop.generated.resources"
    generateResClass = always
}


