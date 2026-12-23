
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val composeOptInAnnotations = listOf(
    "androidx.compose.foundation.layout.ExperimentalLayoutApi",
    "androidx.compose.material3.ExperimentalMaterial3Api",
    "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
    "androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi",
    "androidx.compose.ui.ExperimentalComposeUiApi",
    "com.mohamedrejeb.calf.core.InternalCalfApi",
    "com.mohamedrejeb.calf.permissions.ExperimentalPermissionsApi",
    "kotlin.time.ExperimentalTime",
    "kotlin.uuid.ExperimentalUuidApi",
    "kotlinx.coroutines.ExperimentalCoroutinesApi",
    "kotlinx.cinterop.ExperimentalForeignApi",
)

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

sqldelight {
    databases {
        create("SellSnapDatabase") {
            packageName.set("com.sirelon.sellsnap.db")
        }
    }
}

compose {
    resources {
        publicResClass = true
        packageOfResClass = "com.sirelon.sellsnap.generated.resources"
        generateResClass = always
    }
}

if (providers.gradleProperty("composeReports").orNull == "true") {
    composeCompiler {
        reportsDestination = layout.buildDirectory.dir("compose_compiler")
        metricsDestination = layout.buildDirectory.dir("compose_compiler")
    }
}

kotlin {
    android {
        namespace = "com.sirelon.sellsnap.composeapp"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        androidResources.enable = true
        compilerOptions {
            freeCompilerArgs.set(listOf("-Xannotation-default-target=param-property"))
            // GitLive's Firestore module ships inline functions built with a JVM 17 target.
            jvmTarget.set(JvmTarget.JVM_17)
        }

        packaging {
            resources {
                excludes += "/META-INF/{AL2.0,LGPL2.1}"
            }
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            binaryOptions["bundleId"] = "com.sirelon.sellsnap"
        }
    }

    // The GitLive modules bring firebase-ios-sdk with them (transitive SwiftPM metadata). App Check
    // has no GitLive module, so its product is declared here; keep the version equal to GitLive's:
    // https://github.com/GitLiveApp/firebase-kotlin-sdk/blob/v3.0.0/documentation/ios-firebase-linking.md
    swiftPMDependencies {
        iosMinimumDeploymentTarget.set("18.2")
        // Only Swift code calls App Check. Discovery would also run cinterop over Firestore's C++
        // modules (grpcpp, absl), which fail to parse.
        discoverClangModulesImplicitly = false
        swiftPackage(
            url = url("https://github.com/firebase/firebase-ios-sdk.git"),
            version = from("13.1.1"),
            products = listOf(product("FirebaseAppCheck")),
        )
    }
    
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    
    js {
        browser()
        binaries.executable()
    }
    
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }
    
    sourceSets {
        commonMain {
            // No need to explicitly add this, it's the default
        }
        all {
            languageSettings.apply {
                composeOptInAnnotations.forEach { optIn(it) }
            }
        }
        val dataStoreMain = create("dataStoreMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.androidx.datastore.preferences)
            }
        }
        val jsWasmMain = create("jsWasmMain") {
            dependsOn(getByName("commonMain"))
            dependencies {
                implementation(libs.ktor.client.js)
            }
        }
        // Shared by androidMain + iosMain only: GitLive's Firebase Storage/Installations modules
        // publish no jvm or wasmJs target, so this stays out of dataStoreMain (which jvm depends on).
        // Firestore does publish jvm/js targets, but stays mobile-only too: Desktop/Web never
        // initialize a Firebase app in this repo (see PhotoUploaderModule.jvm.kt/.jsWasm.kt).
        val mobileMain = create("mobileMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.gitlive.firebase.storage)
                implementation(libs.gitlive.firebase.installations)
                implementation(libs.gitlive.firebase.firestore)
                implementation(libs.gitlive.firebase.messaging)
            }
        }
        val iosMain = create("iosMain") {
            dependsOn(dataStoreMain)
            dependsOn(mobileMain)
        }

        jvmMain.get().dependsOn(dataStoreMain)
        androidMain.get().dependsOn(dataStoreMain)
        androidMain.get().dependsOn(mobileMain)
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.exifinterface)
            implementation(libs.koin.android)
            implementation(libs.sqldelight.android.driver)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.play.services.location)
            implementation(libs.play.review.ktx)
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.gitlive.firebase.analytics)
            implementation(libs.gitlive.firebase.crashlytics)
            implementation(libs.firebase.appcheck)
            // 1.10.0+ for CustomTabsIntent ephemeral browsing (SIR-83 Android force-relogin, D5) -
            // https://developer.chrome.com/docs/android/custom-tabs/guide-ephemeral-tab
            implementation("androidx.browser:browser:1.10.0")
        }
        commonMain.dependencies {
            implementation(libs.supabase.compose.auth)
            implementation(libs.supabase.compose.auth.ui)
            implementation(libs.supabase.coil3.integration)
            implementation(libs.compose.runtime)
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
            api(libs.compose.components.resources)
            implementation(libs.compose.preview)
            implementation(libs.material3)
            implementation(libs.material3.adaptive)
            implementation(libs.material3.adaptive.navigation3)
            implementation(libs.material3.adaptive.navigation.suite)
            implementation(libs.material.icons.extended)

            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodelSavedState)

            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.sqldelight.runtime)
            implementation(libs.sqldelight.coroutines)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.client.websockets)
            implementation(projects.shared)
            implementation(libs.androidx.navigation3.runtime)

            implementation(libs.navigation3.ui)
            implementation(libs.androidx.navigation3.viewmodel)

            implementation(libs.calf.filepicker)
            implementation(libs.calf.filepicker.coil)
            implementation(libs.calf.permissions)
            implementation(libs.calf.permissions.location)
            implementation("com.aallam.openai:openai-client:4.2.0")
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.ktor.client.java)
            implementation(libs.sqldelight.sqlite.driver)
            implementation(libs.kotlinx.coroutines.swing)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native.driver)
            implementation(libs.gitlive.firebase.analytics)
            implementation(libs.gitlive.firebase.crashlytics)
        }
        getByName("iosArm64Main").dependsOn(iosMain)
        getByName("iosSimulatorArm64Main").dependsOn(iosMain)
        getByName("jsMain").dependsOn(jsWasmMain)
        getByName("wasmJsMain").dependsOn(jsWasmMain)
    }
}

configurations.matching { it.name.startsWith("ios") }.configureEach {
    exclude(group = "org.jetbrains.androidx.lifecycle", module = "lifecycle-viewmodel-compose")
}

compose.desktop {
    application {
        mainClass = "com.sirelon.sellsnap.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.sirelon.sellsnap"
            packageVersion = "1.0.0"
            modules("java.net.http", "jdk.unsupported")
            macOS {
                iconFile.set(project.file("src/jvmMain/resources/icons/app-icon.icns"))
            }
            windows {
                iconFile.set(project.file("src/jvmMain/resources/icons/app-icon.ico"))
            }
            linux {
                iconFile.set(project.file("src/jvmMain/resources/icons/app-icon.png"))
            }
        }
    }
}
