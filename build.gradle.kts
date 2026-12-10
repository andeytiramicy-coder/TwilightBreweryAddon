plugins {
    java
}

group = "ru.twilightfox"
version = "1.0.0"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

repositories {
    mavenCentral()
    maven("https://papermc.io")
    maven("https://jitpack.io")
    maven("https://devs.beer")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
    compileOnly("com.github.BreweryTeam:BreweryX:3.4.12")
    compileOnly("dev.lone:api-itemsadder:4.0.10")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}
