import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm("desktop")

    sourceSets {
        val desktopMain by getting {
            dependencies {
                implementation(projects.shared)
                implementation(compose.desktop.currentOs)
                implementation(libs.decompose)
                implementation(libs.essenty.lifecycle)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "ru.mephi.schweppes.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Exe, TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "Schweppes"
            packageVersion = "1.0.0"
            includeAllModules = true
            modules(
                "java.management",
                "java.naming",
                "java.net.http",
                "java.scripting",
                "java.security.jgss",
                "java.sql",
                "java.xml",
                "jdk.security.auth",
                "jdk.unsupported",
            )
        }
    }
}
