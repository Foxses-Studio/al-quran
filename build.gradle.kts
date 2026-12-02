plugins {
    // AGP 8.12 + Kotlin 2.0: needed for compileSdk / targetSdk 36 (Google Play, from 31 Aug 2026).
    id("com.android.application") version "8.12.0" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
}
