import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.google.ksp)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.quotafit.shared"
        compileSdk = 36
        minSdk = 26

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        // Compose resources (strings) are packed as Android assets.
        androidResources { enable = true }

        // Runs commonTest on the JVM as Android host (unit) tests.
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.datetime)
            api(libs.androidx.room.runtime.kmp)
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            api(libs.androidx.datastore.preferences.core)
            api(libs.cmp.runtime)
            api(libs.cmp.foundation)
            api(libs.cmp.ui)
            api(libs.cmp.material3)
            api(libs.cmp.material.icons.extended)
            api(libs.cmp.components.resources)
            api(libs.cmp.ui.tooling.preview)
            api(libs.cmp.ui.backhandler)
            api(libs.jetbrains.navigation.compose)
            api(libs.jetbrains.lifecycle.viewmodel.compose)
            api(libs.jetbrains.lifecycle.runtime.compose)
            api(libs.jetbrains.lifecycle.viewmodel.savedstate)
            api(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.compose.viewmodel)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.appcompat)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.quotafit.shared.resources"
    generateResClass = always
}

dependencies {
    // Room code generation per target; add kspIosArm64 etc. here when iOS targets are added.
    add("kspAndroid", libs.androidx.room.compiler)
}

// Same schema folder as before the move, so the exported JSON stays byte-for-byte identical.
ksp {
    arg("room.schemaLocation", "${rootDir}/app/schemas")
}
