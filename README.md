# TwilightBreweryAddon

**Стек:** `Python 3.11+`

## 📂 Архитектура проекта

```text
TwilightBreweryAddon/
├── build/
│   ├── classes/
│   │   └── java/
│   │       └── main/
│   │           └── ru/
│   │               └── twilightfox/
│   │                   └── brewery/
│   │                       ├── minigame/
│   │                       │   ├── BrewMinigameListener.class
│   │                       │   ├── BrewMinigameManager$MinigameHolder.class
│   │                       │   ├── BrewMinigameManager$Session.class
│   │                       │   └── BrewMinigameManager.class
│   │                       ├── recipes/
│   │                       │   ├── CustomDrinkRegistry$DrinkConfig.class
│   │                       │   └── CustomDrinkRegistry.class
│   │                       └── TwilightBreweryPlugin.class
│   ├── generated/
│   │   └── sources/
│   │       ├── annotationProcessor/
│   │       │   └── java/
│   │       │       └── main/
│   │       └── headers/
│   │           └── java/
│   │               └── main/
│   ├── libs/
│   │   └── TwilightBreweryAddon-1.0.0.jar
│   ├── resources/
│   │   └── main/
│   │       ├── config.yml
│   │       └── plugin.yml
│   └── tmp/
│       ├── compileJava/
│       │   └── previous-compilation-data.bin
│       └── jar/
│           └── MANIFEST.MF
├── ready_plugins/
│   ├── BreweryX-3.7.1.jar
│   └── TwilightBreweryAddon-1.0.0.jar
├── src/
│   └── main/
│       ├── java/
│       │   └── ru/
│       │       └── twilightfox/
│       │           └── brewery/
│       │               ├── minigame/
│       │               │   ├── BrewMinigameListener.java
│       │               │   └── BrewMinigameManager.java
│       │               ├── recipes/
│       │               │   └── CustomDrinkRegistry.java
│       │               └── TwilightBreweryPlugin.java
│       └── resources/
│           ├── config.yml
│           └── plugin.yml
├── build.gradle.kts
├── jar_builder.py
├── README.md
└── settings.gradle.kts
```
