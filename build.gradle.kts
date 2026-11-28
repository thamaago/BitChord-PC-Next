// Build plugins for the desktop application and its shared JVM modules.
plugins {
    id("org.jetbrains.kotlin.multiplatform") version "2.3.20" apply false
    id("org.jetbrains.kotlin.jvm") version "2.3.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.20" apply false
    id("org.jetbrains.compose") version "1.10.3" apply false
}

tasks.register("verifyDesktopTarget") {
    group = "verification"
    description = "Checks that this fork configures desktop JVM projects without Android tooling."
    doLast {
        check(rootProject.subprojects.map { it.path }.toSet() == setOf(":desktopApp", ":shared", ":sharedUi")) {
            "The desktop build must contain desktopApp, shared and sharedUi only"
        }
        check(project(":desktopApp").plugins.hasPlugin("org.jetbrains.kotlin.jvm")) {
            "desktopApp must be a JVM application"
        }
        check(rootProject.allprojects.none {
            it.plugins.hasPlugin("com.android.application") || it.plugins.hasPlugin("com.android.library")
        }) { "Android plugins must not be loaded in the desktop build" }
    }
}
