import io.papermc.hangarpublishplugin.model.Platforms
import net.minecrell.pluginyml.paper.PaperPluginDescription

plugins {
    id("java")
    id("com.gradleup.shadow") version "9.6.1"
    id("com.modrinth.minotaur") version "2.+"
    id("io.papermc.hangar-publish-plugin") version "0.1.4"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
    id("de.eldoria.plugin-yml.paper") version "0.9.0"
}

group = "net.thenextlvl.characters"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks.compileJava {
    options.release.set(21)
}

configurations.compileClasspath {
    attributes.attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
}

repositories {
    mavenCentral()
    maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
    maven("https://repo.inventivetalent.org/repository/public/")
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.thenextlvl.net/releases")
    maven("https://repo.thenextlvl.net/snapshots")
}

dependencies {
    paperweight.paperDevBundle("26.3.build.+")

    compileOnly("io.github.miniplaceholders:miniplaceholders-api:3.2.1-SNAPSHOT")
    compileOnly("me.clip:placeholderapi:2.12.3")

    implementation("net.thenextlvl.core:paper:3.0.0-pre5")
    implementation("net.thenextlvl:nbt:4.3.6")
    implementation("net.thenextlvl:static-binder:0.1.3")
    implementation("net.thenextlvl.version-checker:modrinth-paper:1.0.1")
    implementation("net.thenextlvl:i18n:1.2.0")
    implementation("org.mineskin:java-client-java11:3.2.7") {
        exclude("com.google.code.gson", "gson")
        exclude("com.google.guava", "guava")
    }

    implementation("dev.faststats.metrics:bukkit:0.33.0")
    implementation("org.bstats:bstats-bukkit:3.2.1")

    implementation(project(":api"))

    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation(platform("org.junit:junit-bom:6.2.0-SNAPSHOT"))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks.shadowJar {
    minimize()
    relocate("org.bstats", "net.thenextlvl.character.bstats")
    relocate("org.mineskin", "net.thenextlvl.character.mineskin")
}

val faststatsToken = providers.environmentVariable("FASTSTATS_TOKEN")
    .orElse(providers.gradleProperty("faststats.token"))
    .orElse(providers.fileContents(layout.projectDirectory.file("faststats.token")).asText.map { it.trim() })
    .orElse("")
tasks.processResources {
    val token = faststatsToken
    inputs.property("faststatsToken", token)
    doLast {
        val file = destinationDir.resolve("META-INF/faststats/Characters.token")
        file.parentFile.mkdirs()
        file.writeText(token.get())
    }
}

paper {
    name = "Characters"
    main = "net.thenextlvl.character.plugin.CharacterPlugin"
    bootstrapper = "net.thenextlvl.character.plugin.CharacterBootstrap"
    apiVersion = "26.1"
    website = "https://thenextlvl.net"
    authors = listOf("NonSwag")
    foliaSupported = true

    serverDependencies {
        register("MiniPlaceholders") {
            load = PaperPluginDescription.RelativeLoadOrder.BEFORE
            required = false
        }
        register("PlaceholderAPI") {
            load = PaperPluginDescription.RelativeLoadOrder.BEFORE
            required = false
        }
    }

    permissions {
        register("characters.admin") {
            description = "Allows access to all characters commands"
            children = listOf(
                "characters.command.action",
                "characters.command.action.add",
                "characters.command.action.chance",
                "characters.command.action.cooldown",
                "characters.command.action.list",
                "characters.command.action.notification",
                "characters.command.action.notification.list",
                "characters.command.action.notification.remove",
                "characters.command.action.notification.set",
                "characters.command.action.permission",
                "characters.command.action.remove",
                "characters.command.attribute",
                "characters.command.create",
                "characters.command.delete",
                "characters.command.equipment",
                "characters.command.goal",
                "characters.command.list",
                "characters.command.save",
                "characters.command.skin",
                "characters.command.tag",
                "characters.command.teleport",
                "characters.command.view-permission"
            )
        }

        register("characters.command")
        register("characters.command.action") { children = listOf("characters.command") }
        register("characters.command.action.add") { children = listOf("characters.command.action") }
        register("characters.command.action.cooldown") { children = listOf("characters.command.action") }
        register("characters.command.action.list") { children = listOf("characters.command.action") }
        register("characters.command.action.notification") { children = listOf("characters.command.action") }
        register("characters.command.action.notification.list") {
            children = listOf("characters.command.action.notification")
        }
        register("characters.command.action.notification.remove") {
            children = listOf("characters.command.action.notification")
        }
        register("characters.command.action.notification.set") {
            children = listOf("characters.command.action.notification")
        }
        register("characters.command.action.permission") { children = listOf("characters.command.action") }
        register("characters.command.action.remove") { children = listOf("characters.command.action") }
        register("characters.command.attribute") { children = listOf("characters.command") }
        register("characters.command.create") { children = listOf("characters.command") }
        register("characters.command.delete") { children = listOf("characters.command") }
        register("characters.command.equipment") { children = listOf("characters.command") }
        register("characters.command.goal") { children = listOf("characters.command") }
        register("characters.command.list") { children = listOf("characters.command") }
        register("characters.command.save") { children = listOf("characters.command") }
        register("characters.command.skin") { children = listOf("characters.command") }
        register("characters.command.tag") { children = listOf("characters.command") }
        register("characters.command.teleport") { children = listOf("characters.command") }
        register("characters.command.view-permission") { children = listOf("characters.command") }
    }
}

val versionString: String = project.version as String
val isRelease: Boolean = !versionString.contains("-pre")

val versions: List<String> = (property("gameVersions") as String)
    .split(",")
    .map { it.trim() }

hangarPublish { // docs - https://docs.papermc.io/misc/hangar-publishing
    publications.register("plugin") {
        id.set("Characters")
        version.set(versionString)
        changelog = System.getenv("CHANGELOG")
        channel.set(if (isRelease) "Release" else "Snapshot")
        apiKey.set(System.getenv("HANGAR_API_TOKEN"))
        platforms.register(Platforms.PAPER) {
            jar.set(tasks.shadowJar.flatMap { it.archiveFile })
            platformVersions.set(versions)
            dependencies {
                hangar("MiniPlaceholders") {
                    required.set(false)
                }
                hangar("PlaceholderAPI") {
                    required.set(false)
                }
            }
        }
    }
}

modrinth {
    token.set(System.getenv("MODRINTH_TOKEN"))
    projectId.set("oeBa7ep1")
    changelog = System.getenv("CHANGELOG")
    versionType = if (isRelease) "release" else "beta"
    uploadFile.set(tasks.shadowJar)
    gameVersions.set(versions)
    syncBodyFrom.set(rootProject.file("README.md").readText())
    loaders.addAll((property("loaders") as String).split(",").map { it.trim() })
    dependencies {
        optional.project("miniplaceholders")
        optional.project("placeholderapi")
    }
}