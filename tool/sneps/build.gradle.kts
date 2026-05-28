plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinxSerialization)
}

kotlin {
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.koin.core)
        }
        val desktopMain by getting {
            dependencies {
                implementation(libs.graphviz.java)
                implementation(libs.graalvm.js.scriptengine)
                implementation(libs.graalvm.polyglot.js)
            }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
