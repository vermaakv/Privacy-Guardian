plugins {
    id("com.android.application") version "9.5.3" apply false
    // AGP 9 has Kotlin built in; the Compose plugin version also sets the Kotlin version.
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    // Code-smell checker required by the Secure Coding SOP
    id("io.gitlab.arturbosch.detekt") version "1.23.8" apply false
}
