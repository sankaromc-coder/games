// Local-only JVM build of Tonic's pure-Kotlin core: renders screenshots and music previews without an Android SDK.
// Not part of the root build. Run: gradle -p tonic/preview run --args="out/"
pluginManagement { repositories { gradlePluginPortal(); mavenCentral() } }
dependencyResolutionManagement { repositories { maven("https://repo1.maven.org/maven2"); mavenCentral() } }
rootProject.name = "tonic-preview"
