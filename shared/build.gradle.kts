import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

// ---------------------------------------------------------------------------
// Config: lee claves de local.properties (no versionado) y genera el objeto
// com.example.andari.config.Config en commonMain. Sin plugins externos.
// ---------------------------------------------------------------------------
val generarConfig = tasks.register("generarConfig") {
    group = "build"
    description = "Genera Config.kt en commonMain a partir de local.properties"

    // Todo se declara dentro del bloque para que la tarea sea compatible con configuration cache.
    val claves = listOf("SUPABASE_URL", "SUPABASE_ANON_KEY", "GOOGLE_WEB_CLIENT_ID")
    // Opcionales: si no están en local.properties se usa el valor de aquí.
    // COPOMEX_TOKEN = "pruebas" responde datos inventados y no gasta consultas.
    val opcionales = mapOf("COPOMEX_TOKEN" to "pruebas")
    val todas = claves + opcionales.keys
    val valores = providers
        .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText
        .map { texto ->
            val props = Properties().apply { load(texto.reader()) }
            todas.mapNotNull { clave -> props.getProperty(clave)?.trim()?.let { clave to it } }.toMap()
        }
        .orElse(emptyMap())
    val salida = layout.buildDirectory.dir("generated/config/commonMain/kotlin")

    inputs.property("valores", valores)
    outputs.dir(salida)

    doLast {
        val leidos = valores.get()
        val faltantes = claves.filter { leidos[it].isNullOrBlank() }
        if (faltantes.isNotEmpty()) {
            throw GradleException(
                "Faltan claves en local.properties: ${faltantes.joinToString(", ")}.\n" +
                    "Copia local.properties.example a local.properties (en la raiz del proyecto) " +
                    "y llena esos valores. local.properties nunca se sube a git."
            )
        }

        fun literal(valor: String) = "\"" + valor
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
            .replace("\n", "\\n") + "\""

        val propiedades = todas.joinToString("\n") { clave ->
            val valor = leidos[clave]?.takeIf { it.isNotBlank() } ?: opcionales.getValue(clave)
            "    const val $clave: String = ${literal(valor)}"
        }
        val archivo = salida.get().file("com/example/andari/config/Config.kt").asFile
        archivo.parentFile.mkdirs()
        archivo.writeText(
            "// Archivo generado por la tarea :shared:generarConfig. No editar ni versionar.\n" +
                "package com.example.andari.config\n\n" +
                "object Config {\n$propiedades\n}\n"
        )
    }
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    
    android {
       namespace = "com.example.andari.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
    
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }
    
    sourceSets {
        commonMain {
            kotlin.srcDir(generarConfig)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            // Continuar con Google: selector de cuentas del sistema (Credential Manager)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentialsPlayServicesAuth)
            implementation(libs.googleid)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            //librerias para trabajo con la libreria precompose
            api(compose.foundation)
            api(compose.animation)
            api(compose.materialIconsExtended)
            //----
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            //libreria de tlaster
            api("moe.tlaster:precompose:1.6.2")
            api("moe.tlaster:precompose-viewmodel:1.6.2")
            // Supabase: versiones alineadas con el BOM
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.postgrest)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.multiplatform.settings.no.arg)
            // Cliente HTTP para la API de COPOMEX (código postal)
            implementation(libs.ktor.client.core)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "andari.shared.generated.resources"
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}
