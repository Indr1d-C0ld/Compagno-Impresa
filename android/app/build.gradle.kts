import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import javax.inject.Inject

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "army.dns.timrouter.compagno"
  // la piattaforma si chiama android-37.0: "compileSdk = 37" non si risolve
  compileSdk { version = release(37) { minorApiLevel = 0 } }
  defaultConfig {
    applicationId = "it.melchior.impresa" // lo stesso del prototipo 0.1.0: la nuova si installa sopra
    minSdk = 28
    targetSdk = 36
    versionCode = 2
    versionName = "1.0.0"
  }
  buildTypes {
    debug { applicationIdSuffix = ".prova" }
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  androidResources { localeFilters += "it" }
  packaging { resources { excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/**", "DebugProbesKt.bin", "kotlin-tooling-metadata.json") } }
}

kotlin { jvmToolchain(21) }

/** La pixel art è quella della versione web (public/arte): si copia negli asset a ogni compilazione. */
abstract class CopiaArte : DefaultTask() {
  @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val arte: ConfigurableFileCollection
  @get:OutputDirectory abstract val fuori: DirectoryProperty
  @get:Inject abstract val file: FileSystemOperations
  @TaskAction fun copia() { file.sync { from(arte) { into("arte") }; into(fuori) } }
}
val copiaArte = tasks.register<CopiaArte>("copiaArte") {
  arte.from(fileTree(rootDir.resolve("../public/arte")) { include("**/*.png"); exclude("icona-*.png", "cursore.png", "fondi/incavo-gelo.png", "fondi/incavo-rosso.png") })
}

androidComponents {
  onVariants { v -> v.sources.assets?.addGeneratedSourceDirectory(copiaArte, CopiaArte::fuori) }
}

dependencies {
  implementation(project(":motore"))
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.foundation)
}
