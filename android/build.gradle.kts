plugins {
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10" apply false
    id("com.google.devtools.ksp") version "2.3.15" apply false
    id("androidx.room") version "2.8.5" apply false
    id("org.cyclonedx.bom") version "3.6.1"
}


allprojects {
    // Keep generated Android SBOM component versions aligned with the app version.
    version = "0.1.0"
}
