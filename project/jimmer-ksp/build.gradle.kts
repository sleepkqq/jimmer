plugins {
    `kotlin-publish-convention`
    `dokka-convention`
}

// The compiler test harness runs on the build JDK and still emits Java 8 bytecode for fixtures.
configurations.testCompileClasspath {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 17)
}
configurations.testRuntimeClasspath {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 17)
}

dependencies {
    implementation(libs.kotlin.stdlib)
    implementation(projects.jimmerCore)
    implementation(projects.jimmerDtoCompiler)
    implementation(libs.ksp.symbolProcessing.api)
    implementation(libs.kotlinpoet)
    implementation(libs.kotlinpoet.ksp)
    implementation(libs.jackson2.databind)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.dev.zacsweers.kctfork.ksp) {
        exclude(module = "symbol-processing-api")
    }

    testImplementation(projects.jimmerSqlKotlin)
    testImplementation(libs.javax.validation.api)
    testImplementation(libs.hibernate.validation)
}

val testJvmTarget = tasks.compileTestKotlin
    .flatMap { it.compilerOptions.jvmTarget }
    .map { it.target }

tasks.test {
    useJUnit()
    maxHeapSize = "3g"
    systemProperty("jimmer.test.jvmTarget", testJvmTarget.get())
}
