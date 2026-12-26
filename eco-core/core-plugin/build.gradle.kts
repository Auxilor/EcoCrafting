import wiki.ecohub.gradle.modules.EcoModulesExtension

apply(plugin = "wiki.ecohub.eco-modules")

group = "wiki.ecohub"
version = rootProject.version

val freeVersion = rootProject.hasProperty("free")
val buildConfigDir = layout.buildDirectory.dir("generated/buildconfig")

sourceSets {
    main {
        kotlin.srcDir(buildConfigDir)
    }
}

val generateBuildConfig by tasks.registering {
    inputs.property("freeVersion", freeVersion)
    outputs.dir(buildConfigDir)
    doFirst {
        val file = buildConfigDir.get().file("wiki/ecohub/ecocrafting/BuildConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            package wiki.ecohub.ecocrafting

            object BuildConfig {
                const val FREE_VERSION = $freeVersion
            }
            """.trimIndent()
        )
    }
}

dependencies {
    api(project(":eco-core:core-api"))

    compileOnly("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
    compileOnly("wiki.ecohub:EcoShop:2027.01")

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("io.mockk:mockk:1.14.12")
    testRuntimeOnly("com.github.ben-manes.caffeine:caffeine:3.2.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Model/service tests construct real eco value types (ConditionList, Chain,
    // ConfiguredPrice) rather than mocking them - those are compileOnly in production (the
    // server provides them at runtime) but need to be present on the test runtime classpath.
    testImplementation("io.papermc.paper:paper-api:1.21.8-R0.1-SNAPSHOT")
}

configure<EcoModulesExtension> {
    use("menus", "recipe", "effects-system")
}

configurations.testImplementation.get().extendsFrom(configurations.compileOnly.get())

tasks {
    compileKotlin {
        dependsOn(generateBuildConfig)
    }

    named("sourcesJar") {
        dependsOn(generateBuildConfig)
    }

    test {
        useJUnitPlatform()
    }
}
