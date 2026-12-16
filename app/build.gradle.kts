import java.util.Properties
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("jacoco")
}

jacoco {
    toolVersion = "0.8.14"
}

val keystoreProperties = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.exists()) {
        propsFile.inputStream().use { load(it) }
    }
}

fun signingProp(propKey: String, envKey: String): String? =
    keystoreProperties.getProperty(propKey)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envKey)?.takeIf { it.isNotBlank() }

val releaseStoreFilePath = signingProp("storeFile", "RELEASE_STORE_FILE")
val releaseStorePassword = signingProp("storePassword", "RELEASE_STORE_PASSWORD")
val releaseKeyAlias = signingProp("keyAlias", "RELEASE_KEY_ALIAS")
val releaseKeyPassword = signingProp("keyPassword", "RELEASE_KEY_PASSWORD")
val releaseStoreFile = releaseStoreFilePath?.let { file(it) }
val releaseSigningConfigured = listOf(
    releaseStoreFilePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { !it.isNullOrBlank() } && (releaseStoreFile?.exists() == true)

android {
    namespace = "cl.duoc.tutorvirtual"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "cl.duoc.tutorvirtual"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (releaseSigningConfigured) {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.all { test ->
            test.extensions.configure(JacocoTaskExtension::class.java) {
                isIncludeNoLocationClasses = true
                excludes = listOf("jdk.internal.*")
            }
        }
    }
}

dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.13.17")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
}

// Cobertura JaCoCo sobre toda la lógica de negocio, seguridad de sesión y política de navegación
// (excluye pantallas @Composable y adaptadores de hardware SQLite/AndroidKeyStore que requieren emulador)
val jacocoLogicIncludes = listOf(
    "cl/duoc/tutorvirtual/domain/**",
    "cl/duoc/tutorvirtual/util/**",
    "cl/duoc/tutorvirtual/data/model/**",
    "cl/duoc/tutorvirtual/data/remote/**",
    "cl/duoc/tutorvirtual/data/repository/**",
    "cl/duoc/tutorvirtual/data/local/AesGcmTokenCrypto*",
    "cl/duoc/tutorvirtual/data/local/SesionLocalDataSource*",
    "cl/duoc/tutorvirtual/ui/navigation/**",
    "cl/duoc/tutorvirtual/ui/viewmodel/**"
)

val jacocoExcludes = listOf(
    "**/R.class",
    "**/R$*.class",
    "**/BuildConfig.*",
    "**/Manifest*.*",
    "**/*Test*.*",
    "**/ComposableSingletons*",
    "**/*\$DefaultImpls*"
)

val debugLogicClasses = files(
    fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
        include(jacocoLogicIncludes)
        exclude(jacocoExcludes)
    },
    fileTree(layout.buildDirectory.dir("tmp/kotlin-classes/debug")) {
        include(jacocoLogicIncludes)
        exclude(jacocoExcludes)
    }
)

val debugExecutionData = fileTree(layout.buildDirectory) {
    include(
        "jacoco/testDebugUnitTest.exec",
        "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"
    )
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    group = "verification"
    description = "Genera el reporte de cobertura JaCoCo (HTML y XML) para la lógica de negocio."

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    sourceDirectories.setFrom(files("src/main/java"))
    classDirectories.setFrom(debugLogicClasses)
    executionData.setFrom(debugExecutionData)
}

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn("jacocoTestReport")
    group = "verification"
    description = "Exige al menos un 80% de cobertura de líneas sobre la lógica de negocio."

    sourceDirectories.setFrom(files("src/main/java"))
    classDirectories.setFrom(debugLogicClasses)
    executionData.setFrom(debugExecutionData)

    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.80".toBigDecimal()
            }
        }
    }
}

val verifyReleaseSigningConfig = tasks.register("verifyReleaseSigningConfig") {
    group = "verification"
    description = "Detiene el build de release si faltan el keystore local, el alias o las contraseñas."

    val hasStorePath = !releaseStoreFilePath.isNullOrBlank()
    val hasStorePass = !releaseStorePassword.isNullOrBlank()
    val hasKeyAlias = !releaseKeyAlias.isNullOrBlank()
    val hasKeyPass = !releaseKeyPassword.isNullOrBlank()
    val storePathResolved = releaseStoreFile?.absolutePath ?: "(no definido)"
    val storeExists = releaseStoreFile?.exists() == true

    doLast {
        val faltantes = mutableListOf<String>()
        if (!hasStorePath) faltantes += "storeFile (o RELEASE_STORE_FILE)"
        if (!hasStorePass) faltantes += "storePassword (o RELEASE_STORE_PASSWORD)"
        if (!hasKeyAlias) faltantes += "keyAlias (o RELEASE_KEY_ALIAS)"
        if (!hasKeyPass) faltantes += "keyPassword (o RELEASE_KEY_PASSWORD)"
        if (hasStorePath && !storeExists) {
            faltantes += "archivo keystore inexistente en '$storePathResolved'"
        }
        if (faltantes.isNotEmpty()) {
            throw GradleException(
                "No se puede generar un APK/AAB de release sin firma válida. " +
                    "Faltan: ${faltantes.joinToString(", ")}. " +
                    "Crea keystore.properties a partir de keystore.properties.example " +
                    "(o define las variables de entorno RELEASE_*) apuntando a tu .jks local."
            )
        }
    }
}

tasks.matching {
    it.name in setOf(
        "assembleRelease",
        "packageRelease",
        "bundleRelease",
        "validateSigningRelease"
    )
}.configureEach {
    dependsOn(verifyReleaseSigningConfig)
}