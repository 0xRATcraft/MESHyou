import java.io.File
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

// Версия приложения для проверки обновлений: берётся из versionName ниже,
// чтобы не держать её вручную в коде на каждой платформе.
val pluginsEnabled: Boolean = (findProperty("pluginsEnabled") ?: "true").toString().toBoolean()
val appVersionName: String = Regex("""versionName\s*=\s*"([^"]+)"""")
    .find(project.file("build.gradle.kts").readText())
    ?.groupValues?.get(1)
    ?: "0.0.0"

val generateAppVersion = tasks.register("generateAppVersion") {
    val outDir = layout.buildDirectory.dir("generated/appVersion")
    val version = appVersionName
    val pluginsFlag = pluginsEnabled
    outputs.dir(outDir)
    doLast {
        val dir = outDir.get().asFile.resolve("ru/ratcraft/meshyou/generated")
        dir.mkdirs()
        dir.resolve("AppVersion.kt").writeText(
            """
            package ru.ratcraft.meshyou.generated

            /** Сгенерировано из versionName в composeApp/build.gradle.kts. */
            const val APP_VERSION_NAME: String = "$version"
            const val PLUGINS_ENABLED: Boolean = $pluginsFlag
            """.trimIndent() + "\n"
        )
    }
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        val desktopMain by getting

        commonMain {
            // Сгенерированный APP_VERSION_NAME — единая версия для всех платформ.
            kotlin.srcDir(generateAppVersion)
        }

        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.glance.appwidget)
            implementation(libs.androidx.glance.material3)
            implementation(libs.androidx.work.runtime.ktx)
        }

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.animation)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.multiplatform.settings)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }

        desktopMain.dependencies {
            val isWindowsBuild = findProperty("windowsBuild")?.toString()?.toBoolean() == true
            if (isWindowsBuild) {
                implementation(compose.desktop.windows_x64)
            } else {
                implementation(compose.desktop.currentOs)
            }
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.okhttp)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

android {
    namespace = "ru.ratcraft.meshyou"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "ru.ratcraft.meshyou"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 53
        versionName = "2.11.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    val releaseKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
        ?.takeIf { it.isNotBlank() }
        ?.takeIf { File(it).exists() }
    val releaseStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
    val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS")?.takeIf { it.isNotBlank() }
    val hasReleaseSigning = releaseKeystorePath != null &&
        releaseStorePassword != null &&
        releaseKeyAlias != null

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = File(releaseKeystorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
                    ?.takeIf { it.isNotBlank() }
                    ?: releaseStorePassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    debugImplementation(compose.uiTooling)
}

compose.resources {
    packageOfResClass = "ru.ratcraft.meshyou.generated.resources"
}
compose.desktop {
    application {
        mainClass = "ru.ratcraft.meshyou.MainKt"
        jvmArgs += listOf(
            "-Dsun.awt.noerasebackground=true",
            "-Dskiko.vsync.enabled=false"
        )

        buildTypes.release.proguard {
            isEnabled.set(false)
        }

        nativeDistributions {
            val hostOs = System.getProperty("os.name").lowercase()
            val formats = when {
                hostOs.contains("mac") -> listOf(TargetFormat.Dmg)
                hostOs.contains("win") -> listOf(TargetFormat.Msi, TargetFormat.Exe)
                else -> listOf(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.AppImage)
            }
            targetFormats(*formats.toTypedArray())
            packageName = "MESHyou"
            packageVersion = "2.11.0"
            description = "MESHyou - Mesh diary client"
            vendor = "RATcraft"

            linux {
                packageName = "meshyou"
                debMaintainer = "RATcraft <ratcraft@internet.ru>"
                appCategory = "Education"
                appRelease = "1"
                menuGroup = "MESHyou"
                iconFile.set(project.file("src/desktopMain/resources/icon.png"))
            }
            windows {
                menuGroup = "MESHyou"
                upgradeUuid = "8f4b2c1a-3d6e-4a9b-9c2d-1e5f7a8b9c0d"
                iconFile.set(project.file("src/desktopMain/resources/icon.ico"))
            }
            macOS {
                bundleID = "ru.ratcraft.meshyou.desktop"
                iconFile.set(project.file("src/desktopMain/resources/icon.icns"))
            }
        }
    }
}

tasks.withType<JavaExec>().configureEach {
    environment("_JAVA_AWT_WM_NONREPARENTING", "1")
}

// Компиляция должна видеть сгенерированный AppVersion.kt.
tasks.matching { it.name.startsWith("compile") && it.name.contains("Kotlin") }.configureEach {
    dependsOn(generateAppVersion)
}

if (System.getProperty("os.name").lowercase().contains("linux")) {
    tasks.configureEach {
        if (name == "createDistributable" || name == "createReleaseDistributable") {
            doLast {
                val binariesDir = layout.buildDirectory.dir("compose/binaries").get().asFile
                binariesDir.walkTopDown()
                    .filter { it.isFile && (it.name == "MESHyou" || it.name == "meshyou") && it.parentFile?.name == "bin" }
                    .forEach { launcher ->
                        val appRoot = launcher.parentFile.parentFile
                        val appLibDir = File(appRoot, "lib/app")
                        if (appLibDir.exists()) {
                            launcher.writeText(
                                """
                                #!/usr/bin/env sh
                                set -eu
                                SCRIPT_DIR="${'$'}(CDPATH= cd -- "${'$'}(dirname -- "${'$'}0")" && pwd)"
                                APP_ROOT="${'$'}(dirname -- "${'$'}SCRIPT_DIR")"
                                JAVA_BIN="${'$'}APP_ROOT/lib/runtime/bin/java"
                                if [ ! -x "${'$'}JAVA_BIN" ] || ! "${'$'}JAVA_BIN" -version >/dev/null 2>&1; then
                                  JAVA_BIN="${'$'}(command -v java || true)"
                                fi
                                if [ -z "${'$'}JAVA_BIN" ] || [ ! -x "${'$'}JAVA_BIN" ]; then
                                  for cand in /usr/lib/jvm/default-runtime/bin/java /usr/lib/jvm/default/bin/java /usr/lib/jvm/java-21-openjdk/bin/java; do
                                    if [ -x "${'$'}cand" ]; then
                                      JAVA_BIN="${'$'}cand"
                                      break
                                    fi
                                  done
                                fi
                                export _JAVA_AWT_WM_NONREPARENTING=1
                                exec "${'$'}JAVA_BIN" \
                                  -Djava.library.path="${'$'}APP_ROOT/lib/app" \
                                  -Dcompose.application.resources.dir="${'$'}APP_ROOT/lib/app/resources" \
                                  -Dsun.awt.noerasebackground=true \
                                  -Dskiko.vsync.enabled=false \
                                  -cp "${'$'}APP_ROOT/lib/app/*" \
                                  ru.ratcraft.meshyou.MainKt "${'$'}@"
                                """.trimIndent() + "\n"
                            )
                            launcher.setExecutable(true, false)
                        }
                    }
            }
        }
    }
}
