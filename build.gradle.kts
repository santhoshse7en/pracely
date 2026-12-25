// The build, lint and benchmark tools still ask for libraries with known vulnerabilities, even at their
// newest stable versions. These set a minimum version: a tool that asks for a newer one still gets it.
// None of these libraries are in the app itself.
buildscript {
    dependencies {
        constraints {
            classpath(libs.bouncycastle.bcpkix)
            classpath(libs.bouncycastle.bcprov)
            classpath(libs.bouncycastle.bcutil)
            classpath(libs.commons.lang3)
            classpath(libs.guava)
            classpath(libs.httpclient)
            classpath(libs.jdom2)
            classpath(libs.jose4j)
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.baselineprofile) apply false
}

// The block above covers Gradle plugins. This covers what each module resolves for itself, such as Android Lint.
val patchedLibraries =
    listOf(
        libs.bouncycastle.bcpkix,
        libs.bouncycastle.bcprov,
        libs.bouncycastle.bcutil,
        libs.commons.lang3,
        libs.guava,
        libs.httpclient,
        libs.jdom2,
        libs.jose4j,
        libs.wire.runtime,
    )

subprojects {
    configurations.configureEach {
        if (isCanBeDeclared) {
            patchedLibraries.forEach { dependencyConstraints.add(project.dependencies.constraints.create(it.get())) }
        }
    }
}
