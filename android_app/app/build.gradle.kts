import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val secretsFile = rootProject.file("secrets.properties")
val secrets = Properties().apply {
    if (secretsFile.exists()) {
        secretsFile.inputStream().use { load(it) }
    }
}

fun secretStr(key: String, fallback: String = ""): String =
    secrets.getProperty(key, fallback)
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

android {
    namespace = "com.example.relaycontroller"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.relaycontroller"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    val generatedSecretsDir = layout.buildDirectory.dir("generated/source/secrets/kotlin")
    val generateSecrets by tasks.registering {
        val outDir = generatedSecretsDir.get().asFile
        outputs.dir(outDir)
        doLast {
            val pkgDir = File(outDir, "com/example/relaycontroller")
            pkgDir.mkdirs()
            val port = secrets.getProperty("MQTT_PORT", "8883").toIntOrNull() ?: 8883
            File(pkgDir, "Secrets.kt").writeText(
                """
                package com.example.relaycontroller

                internal object Secrets {
                    const val DEFAULT_IP = "${secretStr("LOCAL_IP", "192.168.1.199")}"
                    const val DEFAULT_API_KEY = "${secretStr("API_KEY")}"
                    const val DEFAULT_MQTT_HOST = "${secretStr("MQTT_HOST")}"
                    const val DEFAULT_MQTT_PORT = $port
                    const val DEFAULT_MQTT_USER = "${secretStr("MQTT_USER")}"
                    const val DEFAULT_MQTT_PASS = "${secretStr("MQTT_PASS")}"
                    const val DEFAULT_DEVICE_ID = "${secretStr("DEVICE_ID", "nodemcu-relay-01")}"
                }
                """.trimIndent() + "\n"
            )
        }
    }

    sourceSets {
        getByName("main") {
            kotlin.srcDir(generatedSecretsDir)
        }
    }

    tasks.named("preBuild") {
        dependsOn(generateSecrets)
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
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
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5")
}
