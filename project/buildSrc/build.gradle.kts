plugins {
    `kotlin-dsl`
}

dependencies {
    // buildSrc is a parent classloader of Quarkus' plugins; align Dokka's Jackson with them.
    api(platform("com.fasterxml.jackson:jackson-bom:2.22.4"))
    implementation(libs.ksp.gradle.plugin)
    api(libs.kotlin.gradle.plugin)
    api("org.jetbrains.dokka:dokka-gradle-plugin:2.2.0")
    api("com.vanniktech:gradle-maven-publish-plugin:0.37.0")
}
