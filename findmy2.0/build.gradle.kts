plugins {
    java
    id("com.github.johnrengelman.shadow") version "8.1.1"
    // THIS IS THE MISSING PIECE FOR runServer
    id("xyz.jpenilla.run-paper") version "2.3.0"
}

group = "me.inorl"
version = "1.21.1-HYPER-KTS"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.aikar.co/content/groups/omni/")
    maven("https://repo.minebench.de/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.1-R0.1-SNAPSHOT")
    compileOnly("com.acrobot.chestshop:chestshop:3.12")
    compileOnly("net.kyori:adventure-text-minimessage:4.17.0")
    implementation("co.aikar:acf-paper:0.5.1-SNAPSHOT")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.runServer {
    // This tells the plugin which version of Minecraft to download and run
    minecraftVersion("1.21.1")
}

tasks.shadowJar {
    relocate("co.aikar.commands", "me.inorl.findmy.acf")
    relocate("co.aikar.locales", "me.inorl.findmy.locales")
}