import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin)
}

group = "pl.edu.patches"

repositories {
    mavenCentral()
    google()
}

// The official Desktop release supplies the patcher API and its dependencies.
// compileOnly keeps these out of the bundle and avoids GitHub Packages credentials.
val desktopJar = rootProject.layout.projectDirectory.file(".cache/morphe/morphe-desktop.jar")
val d8 = configurations.create("d8")
val androidApi = configurations.create("androidApi")
val patchListGeneratorClasspath = configurations.create("patchListGeneratorClasspath")

dependencies {
    compileOnly(files(desktopJar))
    testImplementation(files(desktopJar))
    testImplementation(kotlin("test-junit5"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.1")
    d8(libs.r8)
    androidApi("com.google.android:android:4.1.1.4") { isTransitive = false }
    compileOnly(libs.gson)
    patchListGeneratorClasspath(libs.gson)
}

kotlin.compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
kotlin.compilerOptions.freeCompilerArgs.addAll("-Xlambdas=class", "-Xstring-concat=inline")
java.targetCompatibility = JavaVersion.VERSION_11

tasks.compileKotlin {
    dependsOn(":setupTools")
    doFirst {
        check(desktopJar.asFile.isFile) { "Run scripts/setup-tools.sh before building." }
    }
}

tasks.test {
    useJUnitPlatform()
    val fixture = providers.environmentVariable("EDUVULCAN_TEST_XAPK")
    if (fixture.isPresent) {
        systemProperty("eduvulcan.test.xapk", fixture.get())
        inputs.file(fixture).withPropertyName("authorizedTestArchive")
    }
    testLogging { events("passed", "skipped", "failed") }
}

tasks.jar {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    manifest.attributes(
        "Name" to "eduVULCAN personal patches",
        "Description" to "Personal-use modifications under LICENSE",
        "Version" to project.version,
        "Patcher-Version" to "2.0.1",
        "Source" to providers.environmentVariable("GITHUB_REPOSITORY")
            .map { "https://github.com/$it" }.getOrElse("local"),
        "Author" to "Wunder Wungiel",
        "License" to "Personal use only; see LICENSE and LICENSE",
    )
}

val dexPatches = tasks.register<JavaExec>("dexPatches") {
    dependsOn(tasks.jar)
    classpath = d8
    mainClass.set("com.android.tools.r8.D8")
    val dexDirectory = layout.buildDirectory.dir("dex")
    inputs.file(tasks.jar.flatMap { it.archiveFile })
    outputs.dir(dexDirectory)
    doFirst {
        dexDirectory.get().asFile.mkdirs()
        args = listOf(
            "--release", "--min-api", "26",
            "--lib", androidApi.singleFile.absolutePath,
            "--classpath", desktopJar.asFile.absolutePath,
            "--output", dexDirectory.get().asFile.absolutePath,
            tasks.jar.get().archiveFile.get().asFile.absolutePath,
        )
    }
}

// JVM classes for Desktop and classes.dex for Android Manager, as in the official plugin.
val buildAndroid = tasks.register<Zip>("buildAndroid") {
    group = "build"
    description = "Build a Morphe bundle for Desktop and Android Manager."
    dependsOn(dexPatches)
    from(tasks.jar.map { zipTree(it.archiveFile) })
    from(layout.buildDirectory.dir("dex")) { include("classes*.dex") }
    destinationDirectory.set(layout.buildDirectory.dir("libs"))
    archiveFileName.set("eduvulcan-personal-patches-${project.version}.mpp")
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.build { dependsOn(buildAndroid) }

tasks.register<JavaExec>("generatePatchesList") {
    group = "build"
    description = "Generate Morphe's patches-list.json from the actual built bundle."
    dependsOn(tasks.build)
    classpath = sourceSets["main"].runtimeClasspath + files(desktopJar) + patchListGeneratorClasspath
    mainClass.set("util.PatchListGeneratorKt")
    inputs.file(buildAndroid.flatMap { it.archiveFile })
    outputs.file(rootProject.file("patches-list.json"))
    doFirst {
        args = listOf(buildAndroid.get().archiveFile.get().asFile.absolutePath,
            rootProject.file("patches-list.json").absolutePath)
    }
}

// The template's Gradle release plugin requires this task. GitHub Releases are the only
// publication destination: no Maven packages, original APKs or patched APKs are uploaded.
tasks.register("publish") {
    group = "publishing"
    description = "Prepare the release bundle and patch catalog for GitHub Releases."
    dependsOn("generatePatchesList")
}
