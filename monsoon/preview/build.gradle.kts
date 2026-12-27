plugins {
    kotlin("jvm") version "2.2.20"
    application
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
sourceSets {
    main { kotlin.srcDir("../src/main/java/com/umasankar/monsoon/core") }
    test { kotlin.srcDir("../src/test/java/com/umasankar/monsoon/core") }
}
dependencies { testImplementation(kotlin("test")) }
application { mainClass.set("PreviewKt") }
val assets = file("../src/main/assets").absolutePath
tasks.test { useJUnitPlatform(); systemProperty("monsoon.assets", assets) }
tasks.named<JavaExec>("run") { systemProperty("monsoon.assets", assets); systemProperty("java.awt.headless", "true") }
// Run: gradle -p monsoon/preview run --args="out/"
