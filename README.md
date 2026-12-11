# TwilightBreweryAddon

**Стек:** `Python 3.11+`

## 📂 Архитектура проекта

```text
TwilightBreweryAddon/
├── bin/
│   └── main/
│       ├── ru/
│       │   └── twilightfox/
│       │       └── brewery/
│       │           ├── minigame/
│       │           │   ├── BrewMinigameListener.class
│       │           │   ├── BrewMinigameManager$MinigameHolder.class
│       │           │   ├── BrewMinigameManager$Session.class
│       │           │   └── BrewMinigameManager.class
│       │           ├── recipes/
│       │           │   ├── CustomDrinkRegistry$DrinkConfig.class
│       │           │   └── CustomDrinkRegistry.class
│       │           ├── BrewBookFactory.class
│       │           ├── CauldronAnimations$1.class
│       │           ├── CauldronAnimations$2.class
│       │           ├── CauldronAnimations.class
│       │           ├── CauldronHoloFormatter.class
│       │           ├── CauldronState.class
│       │           ├── CauldronStirManager$1.class
│       │           ├── CauldronStirManager$2.class
│       │           ├── CauldronStirManager.class
│       │           ├── DrinkConsumeListener.class
│       │           ├── DrinkItemFactory.class
│       │           ├── DrinkSpecialEffects.class
│       │           ├── RecipeHintMatcher$HintResult.class
│       │           ├── RecipeHintMatcher.class
│       │           └── TwilightBreweryPlugin.class
│       ├── config.yml
│       └── plugin.yml
├── ready_plugins/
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
│       │               ├── CauldronWorldWidget.java
│       │               ├── DrinkConsumeListener.java
│       │               ├── DrinkItemFactory.java
│       │               ├── DrinkSpecialEffects.java
│       │               ├── RecipeHintMatcher.java
│       │               └── TwilightBreweryPlugin.java
│       └── resources/
│           ├── config.yml
│           └── plugin.yml
├── build.gradle.kts
├── jar_build.log
├── README.md
└── settings.gradle.kts
```
