import java.util.Properties

    plugins {
        alias(libs.plugins.android.application)
        alias(libs.plugins.kotlin.android)
        alias(libs.plugins.compose.compiler)
        id("com.google.gms.google-services")
    }

    val localProperties = Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localProperties.load(localPropertiesFile.inputStream())
    }

    fun localBuildConfigValue(name: String): String {
        val value = localProperties.getProperty(name, "").removeSurrounding("\"")
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }
    android {
        namespace = "edu.bluejack24_2.novera"
        compileSdk = 36

        defaultConfig {
            applicationId = "edu.bluejack24_2.novera"
            minSdk = 30
            targetSdk = 36
            versionCode = 1
            versionName = "1.0"

            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

            buildConfigField("String", "SMTP_USERNAME", "\"\"")
            buildConfigField("String", "SMTP_PASSWORD", "\"\"")
            buildConfigField("String", "SECRET_KEY", "\"\"")
            listOf("CLOUDINARY_CLOUD_NAME", "CLOUDINARY_COVER_PRESET", "CLOUDINARY_PROFILE_PRESET").forEach { name ->
                buildConfigField("String", name, localBuildConfigValue(name))
            }
        }

        buildFeatures {
            compose = true
            buildConfig = true
        }

        buildTypes {
            debug {
                listOf("SMTP_USERNAME", "SMTP_PASSWORD", "SECRET_KEY").forEach { name ->
                    buildConfigField("String", name, localBuildConfigValue(name))
                }
            }
            release {
                isMinifyEnabled = true
                proguardFiles(
                    getDefaultProguardFile("proguard-android-optimize.txt"),
                    "proguard-rules.pro"
                )
            }
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_11
            targetCompatibility = JavaVersion.VERSION_11
        }

        packaging {
            resources {
                excludes += "/META-INF/{AL2.0,LGPL2.1}"
                excludes += "/META-INF/NOTICE.md"
                excludes += "/META-INF/LICENSE.md"
            }
        }

        kotlinOptions {
            jvmTarget = "11"
        }
    }

    dependencies {

        implementation(libs.androidx.core.ktx)
        implementation(libs.androidx.appcompat)
        implementation(libs.material)
        implementation(libs.androidx.activity)
        implementation(libs.androidx.constraintlayout)
        implementation(libs.firebase.database.ktx)
        implementation(libs.androidx.datastore.preferences.core.android)
        testImplementation(libs.junit)
        androidTestImplementation(libs.androidx.junit)
        androidTestImplementation(libs.androidx.espresso.core)

        val composeBom = platform("androidx.compose:compose-bom:2025.05.00")
        implementation(composeBom)
        androidTestImplementation(composeBom)

        implementation("androidx.compose.material3:material3")
        implementation("androidx.compose.ui:ui-tooling-preview")
        debugImplementation("androidx.compose.ui:ui-tooling")
        androidTestImplementation("androidx.compose.ui:ui-test-junit4")
        debugImplementation("androidx.compose.ui:ui-test-manifest")
        implementation("androidx.compose.material:material-icons-extended")
        implementation("androidx.compose.material3.adaptive:adaptive")
        implementation("androidx.activity:activity-compose:1.10.1")
        implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
        implementation("androidx.compose.runtime:runtime-livedata")
        implementation("androidx.navigation:navigation-compose:2.7.7")

        implementation("io.coil-kt:coil-compose:2.4.0")
        implementation("androidx.activity:activity-compose:1.8.0")

        implementation("com.squareup.okhttp3:okhttp:4.12.0")

        implementation(platform("com.google.firebase:firebase-bom:33.16.0"))
        implementation("com.google.firebase:firebase-auth-ktx")
        implementation("com.google.firebase:firebase-firestore-ktx")
        implementation("com.google.firebase:firebase-database-ktx")
        implementation("com.google.firebase:firebase-storage-ktx")

        implementation("com.sun.mail:android-mail:1.6.7")
        implementation("com.sun.mail:android-activation:1.6.7")

        implementation("androidx.datastore:datastore:1.1.7")
        implementation("com.squareup.okhttp3:okhttp:4.12.0")
        implementation("androidx.datastore:datastore-preferences:1.1.7")

        implementation("androidx.appcompat:appcompat:1.7.1")
    }
