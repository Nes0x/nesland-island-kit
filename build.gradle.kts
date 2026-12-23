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
                }
            }
        }
    }
}
