import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// ---------- Entorno de ejecución local (ver "Entorno de ejecución" del documento) ----------
val apiUrl: String = providers.gradleProperty("ezbox.apiUrl").getOrElse("http://10.0.2.2:8080/")
val hostLan: String = providers.gradleProperty("ezbox.hostLan").getOrElse("192.168.0.10")
// HTTP permitido solo hacia el entorno local: emulador (10.0.2.2), el propio equipo y la IP de la red local.
// Un servidor desplegado (https) no se agrega: queda solo con HTTPS.
val hostsHttp = (listOf("10.0.2.2", "localhost", "127.0.0.1", hostLan) +
    listOfNotNull(URI(apiUrl).takeIf { it.scheme == "http" }?.host)).distinct()

// Firma del APK de release. Los datos van fuera del repositorio (~/.gradle/gradle.properties o -P):
//   ezbox.firma.archivo=/ruta/ezbox-release.jks   ezbox.firma.clave=...   ezbox.firma.alias=ezbox
val firmaArchivo: String? = providers.gradleProperty("ezbox.firma.archivo").orNull


val generarConfiguracionRed = tasks.register("generarConfiguracionRed") {
    val salida = layout.buildDirectory.dir("generated/ezbox-red/res/xml")
    val hosts = hostsHttp
    inputs.property("hosts", hosts)
    outputs.dir(salida)
    doLast {
        val archivo = salida.get().file("network_security_config.xml").asFile
        archivo.parentFile.mkdirs()
        archivo.writeText(
            buildString {
                appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
                appendLine("<!-- Generado por Gradle. En un despliegue real (HTTPS) se retira esta excepción. -->")
                appendLine("<network-security-config>")
                appendLine("""    <base-config cleartextTrafficPermitted="false" />""")
                appendLine("""    <domain-config cleartextTrafficPermitted="true">""")
                hosts.forEach { appendLine("""        <domain includeSubdomains="false">$it</domain>""") }
                appendLine("    </domain-config>")
                appendLine("</network-security-config>")
            },
        )
    }
}

android {
    namespace = "com.boxco.ezbox"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.boxco.ezbox"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Servidor central. Emulador: http://10.0.2.2:8080/ (equipo anfitrión).
        // Dispositivo físico: ezbox.apiUrl=http://<IP de la red local>:8080/ en gradle.properties.
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        buildConfigField("String", "HOSTS_HTTP_PERMITIDOS", "\"${hostsHttp.joinToString(",")}\"")
    }

    signingConfigs {
        if (firmaArchivo != null) {
            create("release") {
                storeFile = file(firmaArchivo)
                storePassword = providers.gradleProperty("ezbox.firma.clave").get()
                keyAlias = providers.gradleProperty("ezbox.firma.alias").getOrElse("ezbox")
                keyPassword = providers.gradleProperty("ezbox.firma.clave").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // Prueba de punta a punta: solo corre si se indica el servidor (ver README).
                it.systemProperty("ezbox.e2e", System.getProperty("ezbox.e2e") ?: "")
                it.systemProperty("roborazzi.test.record", "true")
                it.systemProperty("ezbox.e2e.proxy", System.getProperty("ezbox.e2e.proxy") ?: "")
                it.systemProperty("ezbox.e2e.vigenciaSegundos", System.getProperty("ezbox.e2e.vigenciaSegundos") ?: "")
                System.getProperty("javax.net.ssl.trustStore")?.let { ts -> it.systemProperty("javax.net.ssl.trustStore", ts) }
                it.maxHeapSize = "3g"
            }
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

android.sourceSets["main"].res.srcDir(layout.buildDirectory.dir("generated/ezbox-red/res"))
// Mediciones compartidas: corren en el emulador (androidTest) y en la JVM con Robolectric (test).
android.sourceSets["test"].java.srcDir("src/sharedTest/java")
android.sourceSets["androidTest"].java.srcDir("src/sharedTest/java")
tasks.named("preBuild") { dependsOn(generarConfiguracionRed) }

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.work.runtime.ktx)
    implementation(libs.datastore.preferences)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    // Prueba de punta a punta contra el servidor real (opcional, ver README).
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)

    testImplementation(libs.androidx.test.rules)
    testImplementation(libs.work.testing)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(libs.zxing.core)
}
