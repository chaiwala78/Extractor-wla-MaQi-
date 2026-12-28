import java.util.Properties
import java.io.FileInputStream

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
}

val appVersionCode = 7
val appVersionName = "1.6"

android {
  namespace = "com.example"
  compileSdk = 35

  defaultConfig {
    applicationId = "com.maqi.app"
    minSdk = 24
    targetSdk = 35
    versionCode = appVersionCode
    versionName = appVersionName

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    multiDexEnabled = true
    // Required by Firebase Crashlytics SDK when Crashlytics Gradle plugin is not applied
    resValue("string", "com_google_firebase_crashlytics_mapping_file_id", "maqi-v${appVersionCode}-${appVersionName.replace(".", "-")}-f2c36")

  }

  signingConfigs {
    create("release") {
      val keystorePropsFile = rootProject.file("keystore.properties")
      val keystoreProps = Properties()
      if (keystorePropsFile.exists()) {
        FileInputStream(keystorePropsFile).use { keystoreProps.load(it) }
      }
      val keystorePath = keystoreProps.getProperty("storeFile")
        ?: System.getenv("KEYSTORE_PATH")
        ?: "${rootDir}/maqi-release.jks"
      storeFile = file(keystorePath)
      storePassword = keystoreProps.getProperty("storePassword") ?: System.getenv("STORE_PASSWORD")
      keyAlias = keystoreProps.getProperty("keyAlias") ?: "maqi"
      keyPassword = keystoreProps.getProperty("keyPassword") ?: System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
      enableV1Signing = true
      enableV2Signing = true
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      isShrinkResources = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      val keystorePropsFile = rootProject.file("keystore.properties")
      if (keystorePropsFile.exists() && System.getenv("STORE_PASSWORD") != null) {
        signingConfig = signingConfigs.getByName("release")
      } else {
        signingConfig = signingConfigs.getByName("debugConfig")
      }
    }
    debug {
      applicationIdSuffix = ".test"
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
    resValues = true
  }
  lint {
    abortOnError = false
    checkReleaseBuilds = false
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.auth)
  implementation(libs.firebase.database)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.config)
  implementation(libs.firebase.messaging)
  implementation(libs.firebase.crashlytics)
  implementation(libs.firebase.analytics)
  implementation(libs.firebase.perf)
  implementation(libs.firebase.appcheck.playintegrity)
  debugImplementation(libs.firebase.appcheck.debug)
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.lottie.compose)
  implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  implementation("com.google.zxing:core:3.5.3")
  implementation(libs.play.services.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services.auth)
  implementation(libs.googleid)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.androidx.media3.exoplayer.hls)
  implementation(libs.androidx.media3.exoplayer.dash)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

val rootDirFile = project.rootDir
val projectDirFile = project.projectDir

tasks.register("copyApkOutputs") {
  val rD = rootDirFile
  val pD = projectDirFile
  doLast {
    val bOutputsDir = File(rD, ".build-outputs")
    val aDownloadDir = File(rD, "APK_DOWNLOAD")
    val sApkFile = File(pD, "build/outputs/apk/debug/app-debug.apk")
    
    bOutputsDir.mkdirs()
    aDownloadDir.mkdirs()
    
    if (sApkFile.exists()) {
      // Copy to both standardized and versioned paths for easy user discovery
      val apkDest = File(bOutputsDir, "app-debug.apk")
      val apkDest2 = File(bOutputsDir, "maqi-debug.apk")
      sApkFile.copyTo(apkDest, overwrite = true)
      sApkFile.copyTo(apkDest2, overwrite = true)
      
      val finalApk = File(aDownloadDir, "MaQi-Debug.apk")
      val versionedApk = File(aDownloadDir, "MaQi-v1.2-Debug.apk")
      val defaultApk = File(aDownloadDir, "app-debug.apk")
      val rootApk = File(rD, "MaQi-Debug.apk")
      val rootDefaultApk = File(rD, "app-debug.apk")

      sApkFile.copyTo(finalApk, overwrite = true)
      finalApk.setReadable(true, false)
      sApkFile.copyTo(versionedApk, overwrite = true)
      versionedApk.setReadable(true, false)
      sApkFile.copyTo(defaultApk, overwrite = true)
      defaultApk.setReadable(true, false)
      sApkFile.copyTo(rootApk, overwrite = true)
      rootApk.setReadable(true, false)
      sApkFile.copyTo(rootDefaultApk, overwrite = true)
      rootDefaultApk.setReadable(true, false)
      
      println("SUCCESS: Fresh Debug APK copied to APK_DOWNLOAD/MaQi-Debug.apk, app-debug.apk and root")
    }
  }
}

tasks.register("copyReleaseApkOutputs") {
  val rD = rootDirFile
  val pD = projectDirFile
  doLast {
    val bOutputsDir = File(rD, ".build-outputs")
    val aDownloadDir = File(rD, "APK_DOWNLOAD")
    val releaseDir = File(pD, "build/outputs/apk/release")
    val sApkFile = File(releaseDir, "app-release.apk").let { if (it.exists()) it else File(releaseDir, "app-release-unsigned.apk") }
    
    bOutputsDir.mkdirs()
    aDownloadDir.mkdirs()
    
    if (sApkFile.exists()) {
      val finalApkName = "MaQi-Release.apk"
      val finalDest = File(aDownloadDir, finalApkName)
      val versionedRelease = File(aDownloadDir, "MaQi-v1.2-Release.apk")
      val bOutputsDest = File(bOutputsDir, "maqi-release.apk")
      val bOutputsDest2 = File(bOutputsDir, "app-release.apk")
      
      sApkFile.copyTo(finalDest, overwrite = true)
      finalDest.setReadable(true, false)
      sApkFile.copyTo(versionedRelease, overwrite = true)
      versionedRelease.setReadable(true, false)
      sApkFile.copyTo(bOutputsDest, overwrite = true)
      sApkFile.copyTo(bOutputsDest2, overwrite = true)
      
      val sizeInBytes = finalDest.length()
      val sizeInMb = sizeInBytes.toDouble() / (1024 * 1024)
      println("SUCCESS: Fresh Release APK copied to APK_DOWNLOAD/$finalApkName and .build-outputs/maqi-release.apk")
      println("VERIFICATION: $finalApkName size is $sizeInBytes bytes (${String.format("%.2f", sizeInMb)} MB)")
    } else {
      println("Notice: No release APK found at ${sApkFile.absolutePath}")
    }
  }
}

afterEvaluate {
  tasks.named("assembleDebug") {
    finalizedBy("copyApkOutputs")
  }
  tasks.findByName("assembleRelease")?.let {
    it.finalizedBy("copyReleaseApkOutputs")
  }
}


