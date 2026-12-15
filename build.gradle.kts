import org.gradle.api.tasks.Exec

val verifyFoundation =
    tasks.register<Exec>("verifyFoundation") {
        group = "verification"
        dependsOn(":version:1.21.1-neoforge:compileJava")
        commandLine(
            "python",
            "-B",
            "-X",
            "utf8",
            "../Radiance/components/render_diagnostics/benchmark/verify_foundation.py",
            "--root",
            "../Radiance",
        )
    }

tasks.named("check") { dependsOn(verifyFoundation) }
