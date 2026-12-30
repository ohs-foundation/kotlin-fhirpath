import com.android.build.api.dsl.androidLibrary
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.vanniktech.maven.publish")
    id("maven-publish")
}

// Derive FHIR version label from module name: "fhir-path-r4" -> "r4"
val fhirVersionSuffix = name.substringAfter("fhir-path-")
val fhirVersionLabel = fhirVersionSuffix.uppercase()

val mavenGroupId: String by project
val mavenVersion: String by project
val androidNamespace: String by project

// Access version catalog
val libs = extensions.getByType(VersionCatalogsExtension::class.java).named("libs")

configure<org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension> {
    jvmToolchain(21)

    // Require explicit visibility and return types on public API.
    explicitApi()

    // Public API meant only for sharing between fhir-path-core and sibling modules is annotated
    // with @InternalFhirPathApi to prevent external use without opt-in. Sibling modules opt in
    // here to use it directly, and ABI validation (tracked in api/) excludes it from the public
    // API.
    compilerOptions { optIn.add("dev.ohs.fhir.fhirpath.InternalFhirPathApi") }
    @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
    abiValidation {
        enabled.set(true)
        filters { exclude { annotatedWith.add("dev.ohs.fhir.fhirpath.InternalFhirPathApi") } }
    }

    jvm()
    wasmJs {
        browser {
            val rootDirPath = project.rootDir.path
            val projectDirPath = project.projectDir.path
            commonWebpackConfig {
                devServer = (devServer ?: KotlinWebpackConfig.DevServer()).apply {
                    static = (static ?: mutableListOf()).apply {
                        // Serve sources to debug inside browser
                        add(rootDirPath)
                        add(projectDirPath)
                    }
                }
            }
        }
    }
    wasmWasi {
        nodejs()
        binaries.library()
    }
    js {
        browser()
        binaries.library()
    }
    androidLibrary {
        namespace = "$androidNamespace.$fhirVersionSuffix"
        compileSdk = libs.findVersion("android-compileSdk").get().requiredVersion.toInt()
        minSdk = libs.findVersion("android-minSdk").get().requiredVersion.toInt()
    }

    listOf(
        iosSimulatorArm64(),
        iosArm64(),
    ).forEach {
        it.binaries.framework {
            baseName = "KotlinFhirPath" + fhirVersionLabel
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                api(project(":fhir-path-core"))
                // Dynamically fetch the matching dev.ohs.fhir:fhir-model-<version> dependency
                api(libs.findLibrary("kotlin-fhir-$fhirVersionSuffix").get())
            }
        }
        commonTest {
            dependencies {
                implementation(libs.findLibrary("kotlin-test").get())
                implementation(libs.findLibrary("kotlinx-serialization-json").get())
            }
        }
    }
}

// Configure Maven Central publishing base extension
configure<MavenPublishBaseExtension> {
    publishToMavenCentral()
    signAllPublications()
    coordinates(mavenGroupId, project.name, mavenVersion)

    pom {
        name.set("Kotlin FHIRPath $fhirVersionLabel")
        description.set("A Kotlin Multiplatform library for FHIRPath evaluation on FHIR $fhirVersionLabel")
        inceptionYear.set("2026")
        url.set("https://github.com/ohs-foundation/kotlin-fhirpath")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("ohs-foundation")
                name.set("Open Health Stack Foundation")
                url.set("https://ohs.dev/")
            }
        }
        scm {
            url.set("https://github.com/ohs-foundation/kotlin-fhirpath/")
            connection.set("scm:git:git://github.com/ohs-foundation/kotlin-fhirpath.git")
            developerConnection.set("scm:git:ssh://git@github.com/ohs-foundation/kotlin-fhirpath.git")
        }
    }
}
