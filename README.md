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
│   │                       ├── BrewBookFactory.class
│   │                       ├── CauldronStirManager$1.class
│   │                       ├── CauldronStirManager$2.class
│   │                       ├── CauldronStirManager$3.class
│   │                       ├── CauldronStirManager$4.class
│   │                       ├── CauldronStirManager$CauldronState.class
│   │                       ├── CauldronStirManager.class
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
│       │   ├── compileTransaction/
│       │   │   ├── backup-dir/
│       │   │   └── stash-dir/
│       │   │       ├── BrewMinigameListener.class.uniqueId3
│       │   │       ├── BrewMinigameManager$MinigameHolder.class.uniqueId9
│       │   │       ├── BrewMinigameManager$Session.class.uniqueId5
│       │   │       ├── BrewMinigameManager.class.uniqueId4
│       │   │       ├── CauldronStirManager$1.class.uniqueId2
│       │   │       ├── CauldronStirManager$2.class.uniqueId1
│       │   │       ├── CauldronStirManager$3.class.uniqueId12
│       │   │       ├── CauldronStirManager$4.class.uniqueId7
│       │   │       ├── CauldronStirManager$CauldronState.class.uniqueId8
│       │   │       ├── CauldronStirManager.class.uniqueId11
│       │   │       ├── CustomDrinkRegistry$DrinkConfig.class.uniqueId0
│       │   │       ├── CustomDrinkRegistry.class.uniqueId6
│       │   │       └── TwilightBreweryPlugin.class.uniqueId10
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
│       │               ├── BrewBookFactory.java
│       │               ├── CauldronStirManager.java
│       │               └── TwilightBreweryPlugin.java
│       └── resources/
│           ├── config.yml
│           └── plugin.yml
├── build.gradle.kts
├── README.md
└── settings.gradle.kts
```
