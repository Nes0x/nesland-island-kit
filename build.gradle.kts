import com.android.build.api.dsl.LibraryExtension

plugins {
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Single source of truth for coordinates and version of every kit artifact.
val kitGroup = "pl.nes0x.islandkit"
val kitVersion = "0.1.0-alpha.1"

subprojects {
    group = kitGroup
    version = kitVersion
    val mitArtifact = project.name in setOf("island-sdk", "island-sdk-compose")
    val artifactLicense = if (mitArtifact) "MIT License" else "GNU General Public License v3.0 only"
    val artifactLicenseUrl = if (mitArtifact) "https://opensource.org/license/mit" else "https://www.gnu.org/licenses/gpl-3.0.html"
    val artifactDescription = when (project.name) {
        "island-sdk" -> "Backward-compatible Island provider SDK and AIDL contracts."
        "island-sdk-compose" -> "Compose helpers for Island providers and surfaces."
        "island-cards-core" -> "Shared card models, serialization and validation."
        "island-cards-ui" -> "Shared Island card editor, design system and preview contracts."
        "island-tasker-plugin" -> "Reusable Tasker blocks, fields and plugin support."
        else -> "Shared Island Kit library."
    }

    plugins.withId("com.android.library") {
        apply(plugin = "maven-publish")
        extensions.configure<LibraryExtension> {
            publishing {
                singleVariant("release") { withSourcesJar() }
            }
        }
        afterEvaluate {
            extensions.configure<PublishingExtension> {
                publications.create<MavenPublication>("release") {
                    from(components["release"])
                    artifactId = project.name
                    pom {
                        name.set("Island Kit: ${project.name}")
                        description.set(artifactDescription)
                        url.set("https://github.com/Nes0x/nesland-island-kit")
                        licenses {
                            license {
                                name.set(artifactLicense)
                                url.set(artifactLicenseUrl)
                                distribution.set("repo")
                            }
                        }
                        developers {
                            developer {
                                id.set("nes0x")
                                name.set("Nes0x")
                            }
                        }
                        scm {
                            connection.set("scm:git:git://github.com/Nes0x/nesland-island-kit.git")
                            developerConnection.set("scm:git:ssh://github.com/Nes0x/nesland-island-kit.git")
                            url.set("https://github.com/Nes0x/nesland-island-kit")
                        }
                    }
                }
            }
        }
    }
}
