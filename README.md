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
│       │   │       ├── BrewMinigameListener.class.uniqueId6
│       │   │       ├── BrewMinigameManager$MinigameHolder.class.uniqueId2
│       │   │       ├── BrewMinigameManager$Session.class.uniqueId9
│       │   │       ├── BrewMinigameManager.class.uniqueId7
│       │   │       ├── CauldronStirManager$1.class.uniqueId5
│       │   │       ├── CauldronStirManager$2.class.uniqueId4
│       │   │       ├── CauldronStirManager$3.class.uniqueId10
│       │   │       ├── CauldronStirManager$CauldronState.class.uniqueId1
│       │   │       ├── CauldronStirManager.class.uniqueId8
│       │   │       ├── CustomDrinkRegistry$DrinkConfig.class.uniqueId0
│       │   │       ├── CustomDrinkRegistry.class.uniqueId11
│       │   │       └── TwilightBreweryPlugin.class.uniqueId3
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
│       │               ├── CauldronStirManager.java
│       │               └── TwilightBreweryPlugin.java
│       └── resources/
│           ├── config.yml
│           └── plugin.yml
├── build.gradle.kts
├── README.md
└── settings.gradle.kts
```
