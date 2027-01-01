plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.androidLint)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
}

kotlin {
    androidLibrary {
        namespace = "com.kazemieh.bazaar"
        compileSdk = 36
        minSdk = 24
    }

    val xcfName = "feature:bazaar"

    iosX64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    iosArm64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    iosSimulatorArm64 {
        binaries.framework {
            baseName = xcfName
        }
    }

    js {
        browser()
    }

    jvm()

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.compose.runtime)
                implementation("io.github.alexzhirkevich:qrose:1.0.1")
                implementation(libs.image.loader)
                implementation(libs.compose.foundation)
                implementation(libs.compose.material3)
                implementation(libs.compose.ui)
                implementation(libs.compose.components.resources)
                implementation(libs.compose.material.icons.core)
                implementation(libs.androidx.lifecycle.runtimeCompose)

                implementation(libs.koin.compose)
                implementation(libs.compose.navigation)
                implementation(libs.koin.compose.viewmodel)

                implementation(project(":core:designSystem"))
                implementation(project(":core:domain"))
                implementation(project(":core:common"))

                implementation(libs.compose.material.icons.extended)
            }
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }

        jvmTest.dependencies {
            implementation(project(":feature:auth"))
            implementation(project(":feature:cart"))
            implementation(project(":feature:catalog"))
            implementation(project(":feature:orders"))
            implementation(project(":feature:profile"))
            implementation(project(":feature:settings"))
            implementation(project(":feature:support"))
            implementation(project(":feature:main"))
            implementation(project(":feature:admin:wallet"))
            implementation(compose.desktop.currentOs)
            implementation("com.google.zxing:core:3.5.3")
        }

        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
            }
        }
    }
}
