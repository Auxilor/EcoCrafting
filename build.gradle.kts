import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import wiki.ecohub.gradle.modules.EcoModulesExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    kotlin("jvm") version "2.4.21"
    id("java")
    id("java-library")
    id("maven-publish")
    id("com.gradleup.shadow") version "9.6.1"
    id("wiki.ecohub.eco-modules") version "1.0.0"
}

group = "wiki.ecohub"
version = findProperty("version")!!
val ecoApiVersion = findProperty("eco-api-version")
val ecoHubId = if (hasProperty("free")) "ecocrafting-free" else "ecocrafting"

base {
    archivesName.set(if (project.hasProperty("free")) "${project.name}-Free" else project.name)
}

dependencies {
    project.project(project(":eco-core").path).subprojects {
        implementation(this)
    }
}

configure<EcoModulesExtension> {
    use("menus", "recipe", "effects-system")
}

publishing {
    publications {
        // releases: only the shaded jar
        create<MavenPublication>("private") {
            // Not the API jar's name: EcoHub allows a version in only one of api/ and releases/.
            artifactId = if (project.hasProperty("free")) "${rootProject.name}-Free-plugin" else "${rootProject.name}-plugin"
        }
        // api: the API jar
        create<MavenPublication>("release") {
            artifactId = if (project.hasProperty("free")) "${rootProject.name}-Free" else rootProject.name
        }
    }
    repositories {
        maven {
            name = "EcoHub"
            // Uploads take no folder: RELEASE on the end of the username puts them in releases/.
            url = uri("https://ecohub.wiki/maven/")
            credentials {
                username = (findProperty("ecohubUsername") as String?)?.let { "${it}RELEASE" }
                password = findProperty("ecohubKey") as String?
            }
        }
        maven {
            name = "EcoHubApi"
            // The plain username puts them in api/.
            url = uri("https://ecohub.wiki/maven/")
            credentials {
                username = findProperty("ecohubUsername") as String?
                password = findProperty("ecohubKey") as String?
            }
        }
    }
}

afterEvaluate {
    // shadowJar has the "all" classifier, but EcoHub looks for the jar without one.
    publishing.publications.named<MavenPublication>("private") {
        artifact(tasks.named("shadowJar")) {
            classifier = ""
        }
    }
    // The public artifact is what other plugins compile against, so it must be the
    // plain jar, not shadowJar: shadowJar drops META-INF (taking the .kotlin_module
    // with it, which hides every top-level declaration from the Kotlin compiler) and
    // relocates kotlin.* into wiki.ecohub.libs.kotlin, which rewrites @kotlin.Metadata
    // and makes the whole API read as Java. Only core-api is published: it has no
    // eco-priv or implementation types on its classpath.
    publishing.publications.named<MavenPublication>("release") {
        artifact(project(":eco-core:core-api").tasks.named<Jar>("jar")) {
            classifier = ""
        }
    }
}

tasks.matching { it.name.startsWith("generatePomFileFor") }.configureEach {
    mustRunAfter(tasks.named("clean"))
}
tasks.register("publishToEcoHub") {
    dependsOn(
        "publishPrivatePublicationToEcoHubRepository",
        "publishReleasePublicationToEcoHubApiRepository",
    )
}

allprojects {
    apply(plugin = "java")
    apply(plugin = "kotlin")
    apply(plugin = "maven-publish")
    apply(plugin = "com.gradleup.shadow")

    repositories {
        mavenCentral()
        mavenLocal()

        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://ecohub.wiki/maven/api/")
        maven("https://jitpack.io")
        maven("https://repo.dmulloy2.net/repository/public/")
        maven("https://repo.codemc.io/repository/maven-releases/")
        maven("https://repo.codemc.io/repository/maven-snapshots/")
    }

    dependencies {
        compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
        compileOnly("org.jetbrains:annotations:26.1.0")
        compileOnly("org.jetbrains.kotlin:kotlin-stdlib:2.4.21")
    }

    tasks {
        shadowJar {
            exclude("META-INF/**")
            relocate("kotlin", "wiki.ecohub.libs.kotlin") {
                exclude("kotlin.kotlin_builtins")
            }
        }

        withType<KotlinJvmCompile>().configureEach {
            compilerOptions {
                jvmTarget = JvmTarget.JVM_21
            }
        }

        compileJava {
            options.isDeprecation = true
            options.encoding = "UTF-8"
            dependsOn(clean)
        }

        processResources {
            filesMatching(listOf("**plugin.yml", "**eco.yml")) {
                expand(
                    "version" to project.version,
                    "ecoApiVersion" to ecoApiVersion!!,
                    "ecoHubId" to ecoHubId,
                    "pluginName" to rootProject.name
                )
            }
        }

        build {
            dependsOn(shadowJar)
        }

        withType<JavaCompile>().configureEach {
            options.release = 21
        }
    }

    java {
        withSourcesJar()
        toolchain {
            languageVersion = JavaLanguageVersion.of(25)
        }
    }
}
