import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

// Datos de firma opcionales (archivo keystore.properties en la raíz, fuera de git)
val keystoreProps = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "cl.aquacheck"
    compileSdk = 37

    defaultConfig {
        applicationId = "cl.aquacheck"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "2.0"
        val apiUrl = providers.gradleProperty("AQUACHECK_API_URL").orElse("https://localhost:8080/").get()
        require(apiUrl.startsWith("https://") || apiUrl.startsWith("http://"))
        require(apiUrl.endsWith("/"))
        buildConfigField("String", "API_URL", "\"$apiUrl\"")
        val catalogoUrl = providers.gradleProperty("AQUACHECK_CATALOGO_URL").orElse(apiUrl).get()
        buildConfigField("String", "CATALOGO_URL", "\"$catalogoUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            val debugUrl = providers.gradleProperty("AQUACHECK_API_URL").orElse("http://10.0.2.2:8080/").get()
            buildConfigField("String", "API_URL", "\"$debugUrl\"")
            val debugCatalogo = providers.gradleProperty("AQUACHECK_CATALOGO_URL").orElse(debugUrl).get()
            buildConfigField("String", "CATALOGO_URL", "\"$debugCatalogo\"")
        }
        release {
            isMinifyEnabled = false
            if (keystoreProps.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.coil.compose)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    testImplementation("io.mockk:mockk:1.14.2")

    // Testing unitario (src/test)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    // Testing funcional/instrumentado (src/androidTest)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}


val logicClasses = fileTree(layout.buildDirectory) {
    include("**/classes/**/cl/aquacheck/viewmodel/**/*.class", "**/classes/**/cl/aquacheck/data/repository/**/*.class",
        "**/classes/**/cl/aquacheck/data/remote/*Repository*.class", "**/classes/**/cl/aquacheck/util/Reglas*.class")
    include("tmp/kotlin-classes/debug/cl/aquacheck/viewmodel/**/*.class", "tmp/kotlin-classes/debug/cl/aquacheck/data/repository/**/*.class",
        "tmp/kotlin-classes/debug/cl/aquacheck/data/remote/*Repository*.class", "tmp/kotlin-classes/debug/cl/aquacheck/util/Reglas*.class")
    exclude("**/release/**", "**/test/**", "**/androidTest/**")
}
val logicExec = fileTree(layout.buildDirectory) {
    include("**/testDebugUnitTest.exec", "**/testDebugUnitTest.ec")
}
tasks.register<JacocoReport>("logicCoverage") {
    dependsOn("testDebugUnitTest")
    sourceDirectories.setFrom("src/main/java")
    classDirectories.setFrom(logicClasses)
    executionData.setFrom(logicExec)
    reports {
        html.required.set(true);
        xml.required.set(true)
    }
}
tasks.register<JacocoCoverageVerification>("logicCoverageCheck") {
    dependsOn("logicCoverage")
    classDirectories.setFrom(logicClasses)
    executionData.setFrom(logicExec)
    doFirst {
        check(!logicClasses.isEmpty && !logicExec.isEmpty) { "No se encontraron clases o datos de cobertura" }
    }
    violationRules {
        rule {
            limit {
                counter = "LINE";
                value = "COVEREDRATIO";
                minimum = "0.9001".toBigDecimal()
            }
        }
    }
}
