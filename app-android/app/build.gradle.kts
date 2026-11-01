import java.io.File
import org.gradle.kotlin.dsl.configure

fun publicBuildConfigValue(propertyName: String, environmentName: String, defaultValue: String = ""): String {
    val value = providers.gradleProperty(propertyName)
        .orElse(providers.environmentVariable(environmentName))
        .orElse(defaultValue)
        .get()
    return "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// A clean checkout intentionally has no Firebase project credentials. The SDK still compiles;
// local/CI environments apply Google Services only when they provide an untracked config.
// Staging uses its own client because Debug and Release have different application IDs.
val hasFirebaseConfiguration =
    file("google-services.json").isFile || file("src/staging/google-services.json").isFile
if (hasFirebaseConfiguration) {
    apply(plugin = "com.google.gms.google-services")
    extensions.configure<com.google.gms.googleservices.GoogleServicesPlugin.GoogleServicesPluginConfig> {
        // A staging-only config must not make unrelated variants fail configuration.
        missingGoogleServicesStrategy =
            com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy.WARN
    }
}

abstract class VerifyStagingSigningTask : org.gradle.api.DefaultTask() {
    @get:org.gradle.api.tasks.Input
    abstract val missingVariableNames: org.gradle.api.provider.ListProperty<String>

    @get:org.gradle.api.tasks.Input
    abstract val storeFilePath: org.gradle.api.provider.Property<String>

    @get:org.gradle.api.tasks.Input
    abstract val repositoryRootPath: org.gradle.api.provider.Property<String>

    @org.gradle.api.tasks.TaskAction
    fun verify() {
        val missing = missingVariableNames.get()
        check(missing.isEmpty()) {
            "Missing Android staging signing environment variables: ${missing.joinToString()}. " +
                "Follow the repository's docs/release/staging-distribution.md."
        }

        val configuredStore = File(storeFilePath.get())
        check(configuredStore.isAbsolute) {
            "BOOKCLUB_ANDROID_UPLOAD_STORE_FILE must be an absolute path."
        }
        check(configuredStore.isFile) {
            "Android upload keystore does not exist: $configuredStore"
        }

        val repositoryRoot = File(repositoryRootPath.get()).canonicalFile.toPath()
        val canonicalStore = configuredStore.canonicalFile.toPath()
        check(!canonicalStore.startsWith(repositoryRoot)) {
            "Keep the Android upload keystore outside the repository: $canonicalStore"
        }
    }
}

val stagingSigningEnvironment = linkedMapOf(
    "BOOKCLUB_ANDROID_UPLOAD_STORE_FILE" to
        providers.environmentVariable("BOOKCLUB_ANDROID_UPLOAD_STORE_FILE"),
    "BOOKCLUB_ANDROID_UPLOAD_STORE_PASSWORD" to
        providers.environmentVariable("BOOKCLUB_ANDROID_UPLOAD_STORE_PASSWORD"),
    "BOOKCLUB_ANDROID_UPLOAD_KEY_ALIAS" to
        providers.environmentVariable("BOOKCLUB_ANDROID_UPLOAD_KEY_ALIAS"),
    "BOOKCLUB_ANDROID_UPLOAD_KEY_PASSWORD" to
        providers.environmentVariable("BOOKCLUB_ANDROID_UPLOAD_KEY_PASSWORD")
)
val missingStagingSigningVariables = stagingSigningEnvironment
    .filterValues { it.orNull.isNullOrBlank() }
    .keys
    .sorted()
val stagingSigningConfigured = missingStagingSigningVariables.isEmpty()

// Opt-in Compose compiler reports (stability / skippability): ./gradlew assembleDebug -PcomposeMetrics=<dir>
providers.gradleProperty("composeMetrics").orNull?.let { dir ->
    extensions.configure<org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension> {
        reportsDestination.set(layout.projectDirectory.dir(dir))
        metricsDestination.set(layout.projectDirectory.dir(dir))
    }
}

android {
    namespace = "com.bookclub.app"
    compileSdk = 37
    compileSdkMinor = 0
    buildToolsVersion = "36.0.0"

    signingConfigs {
        if (stagingSigningConfigured) {
            create("stagingUpload") {
                storeFile = file(
                    stagingSigningEnvironment
                        .getValue("BOOKCLUB_ANDROID_UPLOAD_STORE_FILE")
                        .get()
                )
                storePassword = stagingSigningEnvironment
                    .getValue("BOOKCLUB_ANDROID_UPLOAD_STORE_PASSWORD")
                    .get()
                keyAlias = stagingSigningEnvironment
                    .getValue("BOOKCLUB_ANDROID_UPLOAD_KEY_ALIAS")
                    .get()
                keyPassword = stagingSigningEnvironment
                    .getValue("BOOKCLUB_ANDROID_UPLOAD_KEY_PASSWORD")
                    .get()
            }
        }
    }

    defaultConfig {
        applicationId = "com.bookclub.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 9
        versionName = "0.9.5"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        buildConfigField(
            "String",
            "API_BASE_URL",
            "\"https://bookclub-api-staging.vercel.app\""
        )
        buildConfigField(
            "String",
            "APP_LINK_BASE_URL",
            "\"https://bookclub-api-staging.vercel.app\""
        )
        buildConfigField(
            "String",
            "PRIVACY_POLICY_URL",
            publicBuildConfigValue("bookclubPrivacyPolicyUrl", "BOOKCLUB_PRIVACY_POLICY_URL")
        )
        buildConfigField(
            "String",
            "TERMS_URL",
            publicBuildConfigValue("bookclubTermsUrl", "BOOKCLUB_TERMS_URL")
        )
        buildConfigField(
            "String",
            "SUPPORT_EMAIL",
            publicBuildConfigValue("bookclubSupportEmail", "BOOKCLUB_SUPPORT_EMAIL", "bookclub.global.contact@gmail.com")
        )
        manifestPlaceholders["bookclubAppLinkHost"] = "bookclub-api-staging.vercel.app"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // The host-local Maestro fixture is available only to the debug variant.
            // Staging/release continue to use the checked-in HTTPS origin below.
            buildConfigField(
                "String",
                "API_BASE_URL",
                publicBuildConfigValue(
                    "bookclubApiBaseUrl",
                    "BOOKCLUB_DEBUG_API_BASE_URL",
                    // Debug always talks to the local API (`pnpm dev`); 10.0.2.2 is the emulator's host loopback.
                    "http://10.0.2.2:3000",
                ),
            )
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Production origin is intentionally undecided; do not distribute this build.
        }
        create("staging") {
            // Friend-testing builds exercise the same optimization/shrinking path as release,
            // but keep the staging package and API so they can coexist with production later.
            initWith(getByName("release"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            matchingFallbacks += listOf("release")
            signingConfig = signingConfigs.findByName("stagingUpload")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += setOf(
            "/META-INF/{AL2.0,LGPL2.1}",
            "/META-INF/LICENSE.md",
            "/META-INF/LICENSE-notice.md"
        )
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    sourceSets {
        getByName("main").assets.directories.add("../../fixtures")
        getByName("test").resources.directories.add("../../contracts")
        getByName("test").resources.directories.add("../../fixtures")
    }
}

val verifyStagingSigning by tasks.registering(VerifyStagingSigningTask::class) {
    group = "verification"
    description = "Refuses to package a staging artifact without the permanent upload key."
    missingVariableNames.set(missingStagingSigningVariables)
    storeFilePath.set(
        stagingSigningEnvironment
            .getValue("BOOKCLUB_ANDROID_UPLOAD_STORE_FILE")
            .orElse("")
    )
    repositoryRootPath.set(rootProject.projectDir.parentFile.absolutePath)
}

tasks.matching {
    it.name == "packageStaging" || it.name == "packageStagingBundle"
}.configureEach {
    dependsOn(verifyStagingSigning)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.ui.tooling.preview)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.play.age.signals)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)

    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.okhttp.mockwebserver)
    androidTestImplementation(libs.okhttp.tls)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // compose-ui-test pulls espresso 3.5.0, which cannot inject input on recent API levels.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    debugImplementation(libs.androidx.compose.ui.test.manifest)

}
