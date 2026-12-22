import com.vanniktech.maven.publish.DeploymentValidation
import org.jetbrains.dokka.gradle.engine.parameters.KotlinPlatform

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.dokka)
    alias(libs.plugins.maven.publish)
}

group = "io.github.reverienook"
version = providers.gradleProperty("revoVersion").get()

kotlin {
    jvmToolchain(17)
    @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
    abiValidation {
        // Compose-generated lambda holders change with implementation details.
        filters {
            exclude { byNames.add("top.reverienook.revo.ui.ComposableSingletons**") }
        }
    }

    android {
        namespace = "top.reverienook.revo.ui"
        compileSdk = libs.versions.compileSdk.get().toInt()
        minSdk = libs.versions.minSdk.get().toInt()
        withHostTest {}
    }
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.ui)
            api(libs.compose.foundation)
            api(libs.compose.animation)
            implementation(libs.compose.material3)
            implementation(libs.haze)
            implementation(libs.material.colors)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        val desktopTest by getting {
            dependencies { implementation(compose.desktop.currentOs) }
        }
    }
}

dokka {
    moduleName.set("Revo UI")
    dokkaPublications.configureEach {
        offlineMode.set(true)
        failOnWarning.set(true)
    }
    // With two JVM targets Dokka infers JVM for commonMain and misses Compose types in its KLIBs.
    dokkaSourceSets.named("commonMain") { analysisPlatform.set(KotlinPlatform.Common) }
}

publishing {
    repositories {
        maven {
            name = "verification"
            url = uri(layout.buildDirectory.dir("verification-repo"))
        }
    }
}

mavenPublishing {
    coordinates(project.group.toString(), project.name, project.version.toString())

    // Ordinary builds and local publications never configure a remote destination or require a key.
    if (providers.gradleProperty("revoCentral").orNull == "true") {
        signAllPublications()
        publishToMavenCentral(automaticRelease = false, validateDeployment = DeploymentValidation.PUBLISHED)
    }

    pom {
        name.set("Revo UI")
        description.set("Glass surfaces and interactive Compose Multiplatform components for Android and desktop.")
        url.set("https://github.com/ReverieNook/RevoUI")
        licenses {
            license {
                name.set("GNU General Public License v3.0 or later")
                url.set("https://www.gnu.org/licenses/gpl-3.0.html")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("ReverieNook")
                name.set("ReverieNook")
                url.set("https://github.com/ReverieNook")
            }
        }
        scm {
            url.set("https://github.com/ReverieNook/RevoUI")
            connection.set("scm:git:https://github.com/ReverieNook/RevoUI.git")
            developerConnection.set("scm:git:ssh://git@github.com/ReverieNook/RevoUI.git")
            tag.set("v" + project.version)
        }
    }
}
