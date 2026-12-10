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
│   │                       ├── CauldronAnimations$1.class
│   │                       ├── CauldronAnimations$2.class
│   │                       ├── CauldronAnimations.class
│   │                       ├── CauldronHoloFormatter.class
│   │                       ├── CauldronState.class
│   │                       ├── CauldronStirManager$1.class
│   │                       ├── CauldronStirManager$2.class
│   │                       ├── CauldronStirManager.class
│   │                       ├── DrinkConsumeListener.class
│   │                       ├── DrinkItemFactory.class
│   │                       ├── DrinkSpecialEffects.class
│   │                       ├── RecipeHintMatcher$HintResult.class
│   │                       ├── RecipeHintMatcher.class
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
│       │   │       ├── BrewBookFactory.class.uniqueId8
│       │   │       ├── BrewMinigameListener.class.uniqueId4
│       │   │       ├── BrewMinigameManager$MinigameHolder.class.uniqueId11
│       │   │       ├── BrewMinigameManager$Session.class.uniqueId6
│       │   │       ├── BrewMinigameManager.class.uniqueId5
│       │   │       ├── CauldronAnimations$1.class.uniqueId9
│       │   │       ├── CauldronAnimations$2.class.uniqueId1
│       │   │       ├── CauldronAnimations.class.uniqueId12
│       │   │       ├── CauldronHoloFormatter.class.uniqueId10
│       │   │       ├── CauldronStirManager$1.class.uniqueId3
│       │   │       ├── CauldronStirManager$2.class.uniqueId2
│       │   │       ├── CauldronStirManager.class.uniqueId14
│       │   │       ├── CustomDrinkRegistry$DrinkConfig.class.uniqueId0
│       │   │       ├── CustomDrinkRegistry.class.uniqueId7
│       │   │       └── TwilightBreweryPlugin.class.uniqueId13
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
│       │               ├── CauldronAnimations.java
│       │               ├── CauldronHoloFormatter.java
│       │               ├── CauldronState.java
│       │               ├── CauldronStirManager.java
│       │               ├── DrinkConsumeListener.java
│       │               ├── DrinkItemFactory.java
│       │               ├── DrinkSpecialEffects.java
│       │               ├── RecipeHintMatcher.java
│       │               └── TwilightBreweryPlugin.java
│       └── resources/
│           ├── config.yml
│           └── plugin.yml
├── build.gradle.kts
├── README.md
└── settings.gradle.kts
```
