# TwilightBreweryAddon

**Стек:** `Java 21 • PaperMC Plugin (Gradle)`

Расширение системы варки напитков для PaperMC 1.21+: персональный 3D open-world виджет над котлом, физика 3D-ингредиентов, интерактивное помешивание, 3 тира качества и 26 авторских рецептов в `config.yml`.

## ✨ Основные возможности

* **Персональный 3D open-world виджет (`CauldronWorldWidget`)**:
  * Открывается при **ПКМ пустой рукой** по кипящему котлу прямо в мире без блокирующего GUI-инвентаря.
  * Виден и кликабелен **только для взаимодействующего игрока** (`setVisibleByDefault(false)` + `player.showEntity()`).
  * Интерактивные 3D-кнопки **`[ ⬅ ]`**, **`[ ➕ ПОЛОЖИТЬ ИЗ ИНВЕНТАРЯ / 🧪 РАЗЛИТЬ 1 СКЛЯНКУ ]`**, **`[ ➡ ]`** для выбора рецепта, быстрой закладки ингредиентов и розлива.
  * Автоматически отгружается при отходе игрока дальше 6 блоков от котла.
* **3D-анимация и физика котла (`CauldronAnimations`)**:
  * Мягкие фиолетовые частицы (`#C227F5`), плавное покачивание 3D-ингредиентов в воде и вращение по кругу при помешивании палочкой / половником.
  * Выдача **ровно 1 склянки** при розливе.
* **3 тира качества и % крепости**:
  * **Плохое (`0–1 ★`)** — слабые эффекты на 5–10 сек. и лёгкая тошнота.
  * **Хорошее (`2–3 ★`)** — стандартная длительность и крепость.
  * **Отличное (`4–5 ★`)** — усиленные эффекты и повышенная крепость.

## 🛠 Команды

* `/twbrew reload` — перезагрузить конфигурацию и рецепты
* `/twbrew book [игрок]` — выдать книгу рецептов пивовара
* `/twbrew kit [игрок]` — выдать тестовый набор пивовара
* `/twbrew give <игрок> <id|book|kit> [кол-во]` — выдать напиток или предмет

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
