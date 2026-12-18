plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

val interchangeOutputDir = layout.buildDirectory.dir("interchange")
val desktopInterchangeDir = rootProject.file("../build/interchange")

android {
    namespace = "com.cinebeat.android"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.cinebeat.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    room {
        schemaDirectory("$projectDir/schemas")
    }

    testOptions {
        unitTests.all {
            it.systemProperty(
                "cinebeat.interchange.dir",
                desktopInterchangeDir.absolutePath,
            )
            it.systemProperty(
                "cinebeat.android.interchange.output.dir",
                interchangeOutputDir.get().asFile.absolutePath,
            )
        }
    }

    sourceSets {
        getByName("main") {
            assets.srcDir("../../core/publishing-contract/v1")
        }
        getByName("test") {
            resources.srcDir("../../core/publishing-contract/v1")
            resources.srcDir("../../tests/fixtures")
        }
    }
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    if (name == "testDebugUnitTest") {
        // The JVM test consumes Desktop's generated project and writes the Android
        // result. Declare both sides so cache keys include the input and cache restore
        // recreates the output consumed by the next CI job.
        inputs.file(desktopInterchangeDir.resolve("desktop-generated-v1.json"))
        outputs.file(interchangeOutputDir.map { it.file("android-generated-v1.json") })
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("com.google.code.gson:gson:2.15.0")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
