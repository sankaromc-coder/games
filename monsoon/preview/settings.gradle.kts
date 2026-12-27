// Local-only JVM build of Monsoon's pure-Kotlin core: tests and screenshots without an Android SDK.
pluginManagement { repositories { maven("https://repo1.maven.org/maven2"); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { maven("https://repo1.maven.org/maven2"); mavenCentral() } }
rootProject.name = "monsoon-preview"
