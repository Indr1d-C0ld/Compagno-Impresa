import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.kotlin.serialization)
}

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
  jvmToolchain(21)
  compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

// Regole, carte e tavolozza sono quelle della versione web: una copia sola, nella cartella madre.
val radice = rootDir.parentFile
val risorse = layout.buildDirectory.dir("risorse")
val copiaDati = tasks.register<Sync>("copiaDati") {
  from(radice.resolve("dati")) { into("dati"); include("**/*.json") }
  from(radice.resolve("src/ui/tavolozza.json")) { into("dati") }
  into(risorse)
}
sourceSets.main { resources.srcDir(files(risorse).builtBy(copiaDati)) }

dependencies {
  api(libs.serialization.json)
  testImplementation(libs.junit)
}

tasks.test {
  // Le partite giocate dal motore web, da rifare mossa per mossa (vedi prove/registra.mjs).
  val tracce = rootDir.resolve("prove/tracce")
  inputs.dir(tracce).optional()
  systemProperty("tracce", tracce.path)
  maxHeapSize = "1g"
}
