plugins {
    id("fabric-loom") version "1.15.3"
    id("babric-loom-extension") version "1.15.3"
}

val archivesBaseName = property("archives_base_name") as String
val modVersion = property("mod_version") as String

base.archivesName = archivesBaseName
version = modVersion
group = property("maven_group") as String

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    withSourcesJar()
}

// Runtime-sensitive mixin selectors use the pinned BINY intermediary names
// directly with remap=false, avoiding legacy refmap/AP ambiguity on b1.7.3.
repositories {
    maven("https://maven.fabricmc.net/")
    maven("https://maven.glass-launcher.net/snapshots/")
    maven("https://maven.glass-launcher.net/releases/")
    maven("https://maven.glass-launcher.net/babric")
    mavenCentral()
}

dependencies {
    compileOnly("io.github.llamalad7:mixinextras-fabric:0.5.0") // bundled by Fabric Loader
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings("net.glasslauncher:biny:${property("biny_mappings")}:v2")
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")

    // These are development/runtime bridge dependencies used by the current
    // Babric b1.7.3 toolchain. They are not Babric Seasons API dependencies.
    implementation("org.apache.logging.log4j:log4j-core:2.17.2")
    implementation("org.slf4j:slf4j-api:1.8.0-beta4")
    implementation("org.apache.logging.log4j:log4j-slf4j18-impl:2.17.1")
}

configurations.all {
    exclude("babric")
}

tasks.withType<ProcessResources> {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand(mapOf("version" to project.version))
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(17)
}

// The project uses a dependency-free JavaExec smoke test instead of a JUnit engine.
// Gradle 9 otherwise treats compiled classes under src/test as a failed test discovery.
tasks.named<Test>("test") {
    failOnNoDiscoveredTests.set(false)
}

val verifySeasonCycle by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Runs the dependency-free calendar, atmosphere, weather, and surface-climate smoke tests."
    dependsOn(tasks.named("testClasses"))
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("babricseasons.season.SeasonCycleSmokeTest")
}

val verifyRenderContext by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Verifies render-world identity nesting and immutable seasonal snapshot reuse."
    dependsOn(tasks.named("testClasses"))
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("babricseasons.client.SeasonSnapshotStackSmokeTest")
}

val verifyMixinSelectors by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Verifies required runtime mixin selectors against the pinned BINY intermediary contract."
    dependsOn(tasks.named("testClasses"))
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("babricseasons.mixin.MixinSelectorSmokeTest")
}

tasks.named("check") {
    dependsOn(verifySeasonCycle, verifyRenderContext, verifyMixinSelectors)
}

val syncDist by tasks.registering(Copy::class) {
    group = "distribution"
    description = "Copies the remapped release JAR into the root dist directory."
    dependsOn(tasks.named("remapJar"))
    from(tasks.named("remapJar"))
    into(layout.projectDirectory.dir("dist"))
}

tasks.named("build") {
    dependsOn(syncDist)
}

tasks.named<Delete>("clean") {
    delete(layout.projectDirectory.dir("dist"))
}
