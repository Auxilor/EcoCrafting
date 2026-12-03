group = "com.exanthiax"
version = rootProject.version

base {
    archivesName.set("ecocrafting-api")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
}

// The root build's `allprojects` block wires compileJava -> dependsOn(clean) (meant for
// projects with real Java sources). This module is Kotlin-only (compileJava is NO-SOURCE),
// so that edge only races clean against compileKotlin when this module's jar is resolved
// as a project dependency - clear it rather than risk wiping just-compiled classes.
tasks.named("compileJava") {
    dependsOn.clear()
}
