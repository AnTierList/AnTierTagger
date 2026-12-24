plugins { java }

apply(from = "gradle/dependencies.gradle.kts")

val libraries = files(extra["antiersLibraries"])
val clientJar = extra["antiersClient"] as File
val unmapped = sourceSets.create("unmapped") {
    java.setSrcDirs(listOf("universal/src/main/java", "shared/src/main/java"))
    compileClasspath = libraries
}
val tools = sourceSets.create("tools") {
    java.setSrcDirs(listOf("universal/src/tools/java"))
    compileClasspath = libraries
    runtimeClasspath = output + libraries
}
sourceSets.main {
    resources.setSrcDirs(listOf("universal/src/main/resources", "shared/src/main/resources"))
}
sourceSets.test {
    java.setSrcDirs(listOf("universal/src/test/java"))
    compileClasspath = unmapped.output + libraries
}

java.toolchain.languageVersion.set(JavaLanguageVersion.of(25))
tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.add("-proc:none")
    options.release.set(17)
}

val mapClasses = tasks.register<JavaExec>("mapClasses") {
    classpath = tools.runtimeClasspath
    mainClass.set("Pack")
    val classes = unmapped.output.classesDirs
    val mapped = layout.buildDirectory.dir("mapped")
    inputs.files(classes)
    outputs.dir(mapped)
    args(classes.singleFile, mapped.get().asFile)
    doFirst { delete(mapped) }
}

tasks.jar {
    archiveFileName.set("antiers-universal-1.20-26.4.jar")
    duplicatesStrategy = DuplicatesStrategy.FAIL
    from(mapClasses)
    from("LICENSE", "LICENSES/MPL-2.0.txt")
    manifest.attributes["MixinConfigs"] = "antiers.compat.json"
}

val checkUniversal = tasks.register<JavaExec>("checkUniversal") {
    group = "verification"
    val artifact = tasks.jar.flatMap { it.archiveFile }
    classpath = files(sourceSets.test.get().output, artifact, libraries)
    mainClass.set("net.uku3lig.antiers.compat.CheckSelector")
    args(artifact.get().asFile, "26.4;named;$clientJar")
}
tasks.test {
    dependsOn(checkUniversal)
    exclude("**/CheckSelector.class", "**/CheckFeatures.class")
}
