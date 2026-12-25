// Local-only JVM build of Twain's pure-Kotlin core: draws screenshots and sound previews without an Android SDK,
// and runs the tests. Not part of the root build. Run: gradle -p twain/preview run --args="out/"
pluginManagement { repositories { maven("https://repo1.maven.org/maven2"); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { maven("https://repo1.maven.org/maven2"); mavenCentral() } }
rootProject.name = "twain-preview"
