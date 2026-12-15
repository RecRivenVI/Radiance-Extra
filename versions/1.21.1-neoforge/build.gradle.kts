import io.github.recrivenvi.conventions.platform.TargetExtension
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test

plugins { id("net.neoforged.moddev") }

val facts = extensions.getByType<TargetExtension>()
val compatibilityDirectory = layout.buildDirectory.dir("compatibility-compile")
val compatibility =
    configurations.create("compatibilityCompileArtifacts") {
        isCanBeConsumed = false
        isCanBeResolved = true
        isTransitive = false
    }

val renderHost =
    configurations.create("renderHost") {
        isCanBeConsumed = false
        isTransitive = false
    }

// Unit tests execute the host's material code without the mod loader. Reproduce
// its Minecraft access rules directly, without unpacking the implementation JAR.
val gameAccess =
    configurations.create("gameAccess") {
        isCanBeConsumed = false
        isTransitive = false
    }

neoForge { accessTransformers.from(gameAccess) }

configurations.named("compileOnly") { extendsFrom(renderHost) }

configurations.named("testImplementation") { extendsFrom(renderHost) }

repositories {
    mavenLocal { content { includeGroup("com.radiance") } }
    mavenCentral()
    maven("https://maven.blamejared.com/") { content { includeGroup("foundry.veil") } }
}

dependencies {
    compileOnly(facts.module("com.radiance:radiance-api", "radiance_version")) {
        isTransitive = false
    }
    testImplementation(facts.module("com.radiance:radiance-api", "radiance_version")) {
        isTransitive = false
    }
    add(
        renderHost.name,
        facts.module("com.radiance:Radiance-game", "radiance_version") + ":host",
    ) {
        isTransitive = false
    }
    add(
        gameAccess.name,
        facts.module("com.radiance:Radiance-probe", "radiance_version") + ":access@cfg",
    )
    compileOnly(libs.snakeyaml)
    testRuntimeOnly(libs.snakeyaml)
    compileOnly(
        facts.module(
            "foundry.veil:veil-neoforge-${facts.fact("minecraft_version")}",
            "veil_version",
        ),
    ) {
        isTransitive = false
    }
    add(
        compatibility.name,
        facts.module(
            "foundry.veil:veil-neoforge-${facts.fact("minecraft_version")}",
            "veil_version",
        ),
    )
    testRuntimeOnly(
        facts.module(
            "foundry.veil:veil-neoforge-${facts.fact("minecraft_version")}",
            "veil_version",
        ),
    ) {
        isTransitive = false
    }
    for (name in listOf("create", "sable", "aeronautics_bundled", "voxy")) {
        compileOnly(facts.input(name))
        add(compatibility.name, facts.input(name))
        testRuntimeOnly(facts.input(name))
    }
    compileOnly(fileTree(compatibilityDirectory) { include("*.jar") })
    testRuntimeOnly(fileTree(compatibilityDirectory) { include("*.jar") })
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.launcher)
}

val prepareCompatibilityCompileDependencies =
    tasks.register<Sync>("prepareCompatibilityCompileDependencies") {
        from(provider { compatibility.map { zipTree(it) } })
        include("META-INF/jarjar/*.jar")
        // The adapters use the host mod's APIs, never its bundled database drivers.
        exclude("META-INF/jarjar/rocksdbjni-*.jar", "META-INF/jarjar/sqlite-jdbc-*.jar")
        eachFile { path = name }
        includeEmptyDirs = false
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
        into(compatibilityDirectory)
    }

tasks.withType<JavaCompile>().configureEach { dependsOn(prepareCompatibilityCompileDependencies) }

tasks.withType<Test>().configureEach { jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED") }

dependencies {
    add("probeImplementation", facts.module("com.radiance:Radiance-probe", "radiance_version")) {
        isTransitive = false
    }
}

tasks.withType<Test>().configureEach {
    dependsOn(tasks.named("jar"))
    systemProperty("radiance.test.sableVersion", facts.fact("sable_metadata_version"))
    val jarFile = tasks.named<Jar>("jar").flatMap { it.archiveFile }
    doFirst {
        systemProperty(
            "radiance.test.compatibilityArtifacts",
            compatibility.files.joinToString(File.pathSeparator) { it.absolutePath },
        )
        systemProperty("radiance.extra.distribution", jarFile.get().asFile.absolutePath)
    }
    useJUnitPlatform()
}

val sourceSets = extensions.getByType<org.gradle.api.tasks.SourceSetContainer>()

val surfaceProgram = layout.buildDirectory.file("generated/surface/levitite.comp.spv")
val compileSurfaceProgram =
    tasks.register<Exec>("compileSurfaceProgram") {
        val input =
            layout.projectDirectory.file(
                "src/main/resources/assets/radiance_extra/shaders/world/levitite.comp",
            )
        inputs.file(input)
        outputs.file(surfaceProgram)
        val sdk = providers.environmentVariable("VULKAN_SDK").orElse("")
        executable(
            sdk.map { if (it.isBlank()) "glslangValidator" else "$it/Bin/glslangValidator.exe" }
                .get(),
        )
        args(
            "-V",
            "--target-env",
            facts.fact("surface_vulkan_target"),
            input.asFile.absolutePath,
            "-o",
            surfaceProgram.get().asFile.absolutePath,
        )
        doFirst { surfaceProgram.get().asFile.parentFile.mkdirs() }
    }

tasks.named<ProcessResources>("processResources") {
    from(compileSurfaceProgram) { into("assets/radiance_extra/shaders/world") }
}

sourceSets.named("test") {
    compileClasspath += sourceSets.named("main").get().compileClasspath
    runtimeClasspath += sourceSets.named("main").get().runtimeClasspath
}

// Only the Veil renderer still needs host internals. Import those compiled peers
// (and their nested classes), never the rest of the already compiled mod.
val veilBridges =
    setOf(
        "RadianceVertexArray",
        "RadianceVertexArrayBuilder",
        "SpringRasterLowering",
        "VeilAdapter",
        "VeilDynamicBufferAdapter",
        "VeilFramebufferCompatibility",
        "VeilRuntimeAdapter",
        "VeilSableShaderAdapter",
        "VeilScreenEffectAdapter",
        "VeilShaderAdapter",
        "VeilShaderBridge",
        "VeilShaderProgramWrapperMixins",
        "VeilVanillaShaderReloadBridge",
        "VeilVertexArrayBridge",
    )

val adapterPeers =
    tasks.register<Sync>("adapterPeers") {
        from(sourceSets.named("main").get().output.classesDirs)
        include(
            veilBridges.flatMap {
                listOf("**/compatibility/veil/$it.class", "**/compatibility/veil/$it\$*.class")
            },
        )
        into(layout.buildDirectory.dir("verification/veil-peers"))
        includeEmptyDirs = false
    }

val verifyPublicAdapters =
    tasks.register<JavaCompile>("verifyPublicAdapters") {
        group = "verification"
        val main = sourceSets.named("main").get()
        val bridges =
            main.java.matching { include(veilBridges.map { "**/compatibility/veil/$it.java" }) }
        source(main.java.minus(bridges))
        classpath = main.compileClasspath.minus(renderHost).plus(files(adapterPeers))
        destinationDirectory.set(layout.buildDirectory.dir("verification/public-adapters"))
        options.compilerArgs.add("-proc:none")
        inputs.files(bridges).withPathSensitivity(PathSensitivity.RELATIVE)
        doFirst {
            check(bridges.files.map { it.nameWithoutExtension }.toSet() == veilBridges)
            for (bridge in bridges) {
                check(
                    Regex("""\bcom\.radiance\.(client|mixin_related)\.""")
                        .containsMatchIn(bridge.readText()),
                ) {
                    "Remove migrated adapter from veilBridges: $bridge"
                }
            }
            check(source.files.isNotEmpty())
            check(classpath.any { it.name.startsWith("radiance-api-") })
            check(classpath.none { it.name.startsWith("Radiance-game-") })
            logger.lifecycle(
                "Compiling ${source.files.size} adapters against radiance-api without Radiance-game or host",
            )
        }
    }

tasks.named("check") { dependsOn(verifyPublicAdapters) }

sourceSets.named("test") {
    compileClasspath +=
        sourceSets.named("probe").get().output + sourceSets.named("probe").get().compileClasspath
    runtimeClasspath +=
        sourceSets.named("probe").get().output + sourceSets.named("probe").get().runtimeClasspath
}
