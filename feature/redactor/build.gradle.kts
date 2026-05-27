plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            api(projects.core.navigation)
            api(projects.tool.sneps)

            implementation(projects.domain)
            implementation(projects.tool.sneps)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
            implementation(libs.koin.core)
        }
    }
}
