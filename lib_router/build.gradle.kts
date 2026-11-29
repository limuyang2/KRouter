import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
    signing
}

kotlin {
    jvmToolchain(21)

    android {
        namespace = "io.github.limuyang2.router"
        compileSdk = 37
        minSdk = 26

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    jvm()

    js {
        browser {
            testTask { useKarma { useChromeHeadless() } }
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            testTask { useKarma { useChromeHeadless() } }
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "routerKit"
            isStatic = true
            freeCompilerArgs += listOf(
                "-Xbinary=bundleId=io.github.limuyang2.router"
            )
        }
    }

    macosArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.androidx.navigation3.runtime)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            // 真实 Koin 容器验证 interceptorResolver 的 Koin 接法；仅测试作用域，运行时不依赖 Koin。
            implementation(libs.koin.core)
        }

        androidMain.dependencies {
        }

        appleMain.dependencies {
        }

        jvmMain.dependencies {
        }
    }
}

val mGroupId = "io.github.limuyang2"
val mArtifactId = "router"
val mVersion = property("ROUTER_VERSION") as String

group = mGroupId
version = mVersion

apply(from = rootProject.file("gradle/maven-central.gradle.kts"))

publishing {
    publications.withType<MavenPublication>().configureEach {
        groupId = mGroupId
        version = mVersion

        artifactId = when (name) {
            "kotlinMultiplatform" -> mArtifactId
            "android" -> "$mArtifactId-android"
            "jvm" -> "$mArtifactId-jvm"
            "js" -> "$mArtifactId-js"
            "wasmJs" -> "$mArtifactId-wasm-js"
            "iosArm64" -> "$mArtifactId-ios-arm64"
            "iosSimulatorArm64" -> "$mArtifactId-ios-simulator-arm64"
            "macosArm64" -> "$mArtifactId-macos-arm64"
            else -> artifactId
        }
    }
}
