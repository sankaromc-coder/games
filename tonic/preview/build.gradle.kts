plugins {
    kotlin("jvm") version "2.2.20"
    application
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
sourceSets {
    main { kotlin.srcDir("../src/main/java/com/umasankar/tonic/core"); kotlin.srcDir("../src/main/java/com/umasankar/duo") }
    test { kotlin.srcDir("../src/test/java/com/umasankar/tonic/core") }
}
dependencies { testImplementation(kotlin("test")) }
application { mainClass.set("PreviewKt") }
tasks.test { useJUnitPlatform() }
