# Лабораторна робота №5 — Інтероп між Java 25 та Kotlin

**Дисципліна:** Технології розробки на платформі Java
**Тема:** Двосторонній бінарний та синтаксичний інтероп між мовами Java 25 LTS та Kotlin
**Виконала:** Студентка групи ІС-41 Малик Поліна

## Розрахунок варіанта

Для обчислення варіанту було використано порядковий номер у списку групи: **N = 11**.

```
V = N mod 3 = 11 mod 3 = 2
```

Таким чином отримали **Варіант V = 2** — оптимізатор динамічного каталогу та цінових стратегій (`ProductCatalogOptimizer`).

## Опис проєкту

Проєкт складається з двох шарів: Java-репозиторію даних та Kotlin-сервісу, який його використовує.
Java-клієнт `HybridApp` викликає Kotlin-код.

### Java модуль (`ua.kpi.comsys.polyglot.java`)

- `package-info.java` — пакет позначений `@NullMarked` (JSpecify): усі типи за замовчуванням non-null;
- `ProductBatchQuery(productIds, categoryFilter)` — record, компактний конструктор перевіряє, що аргументи
  не `null`, категорія не порожня, а всі ID додатні;
- `PricingSummary(processedCount, totalCatalogValue, categories)` — record з перевіркою, що кількість і сума не від'ємні;
- `JavaProductRepository`:
  - `@Nullable BigDecimal findBasePrice(long productId)` — імітує запит до БД (`Thread.sleep` 150–250 мс),
    повертає ціну або `null`, якщо товар невідомий (ціни для товарів 1–8 задаються при створенні);
  - `String getStoreLocation()` — повертає `"KPI-COMSYS-MAIN"`.

### Kotlin модуль (`ua.kpi.comsys.polyglot.kotlin`)

- `ProductRepositoryExtensions.kt` — extension-функція `JavaProductRepository.storeHeader()`,
  з Java викликається як `ProductRepositoryExtensionsKt.storeHeader(repo)`;
- `ProductCatalogOptimizer`:
  - `LoomDispatcher = Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()`;
  - `suspend fun calculateBatchValue(query, defaultPrice)` — у `coroutineScope` для кожного ID запускає
    `async(LoomDispatcher)`, чекає всі через `awaitAll()`, для `null` ціни використовує `defaultPrice` (`?:`);
  - `calculateBatchValueAsync(productIds, defaultPrice = BigDecimal.TEN)` — фасад для Java, повертає `CompletableFuture`;
  - `close()` — закриває диспетчер.

### Java-friendly ABI

| Анотація | Де | Навіщо |
|----------|----|--------|
| `@JvmOverloads` | `calculateBatchValueAsync` | генерується перевантаження без `defaultPrice`, тому з Java працює значення за замовчуванням |
| `@Throws(IllegalArgumentException::class)` | `calculateBatchValueAsync` | метод у байткоді має `throws IllegalArgumentException` |
| `@JvmStatic` | `companion object { fun create(...) }` | `ProductCatalogOptimizer.create(repo)` без `.Companion` |
| `const val` | `DEFAULT_CATEGORY` | статичне поле `ProductCatalogOptimizer.DEFAULT_CATEGORY` |

### Null-safety

Завдяки `@NullMarked` та `@Nullable` Kotlin бачить `findBasePrice` як `BigDecimal?`, а не як platform type.
У build.gradle.kts увімкнено `-Xjspecify-annotations=strict`. Якщо прибрати `?: defaultPrice`, збірка падає:

```
e: ProductCatalogOptimizer.kt:29:38 Initializer type mismatch: expected 'List<BigDecimal>', actual 'List<BigDecimal?>'.
```

### Java-клієнт `ua.kpi.comsys.java.HybridApp`

Створює репозиторій, викликає extension-функцію, створює сервіс через `create`, викликає
`calculateBatchValueAsync` з аргументом за замовчуванням та показує обробку `IllegalArgumentException`.

```
=== Java 25 - Kotlin Polyglot Interop Application ===
Extension Result: << STORE: KPI-COMSYS-MAIN >>
Processed result: PricingSummary[processedCount=5, totalCatalogValue=2368.49, categories=[ALL]]
Invalid request rejected: Product IDs must be positive
```

(товари 1, 2, 3 мають ціни 1299.99 + 849.50 + 199.00, товари 42 і 100 невідомі — по 10)

### Структура

```
gradle/libs.versions.toml      Version Catalog (Kotlin 2.4.21, kotlinx-coroutines 1.11.0, JSpecify 1.0.1, JUnit 5)
build.gradle.kts               плагіни java, application, kotlin("jvm"); toolchain Java 25
settings.gradle.kts
gradlew, gradlew.bat, gradle/wrapper/   Gradle Wrapper 9.8.1
src/main/java/ua/kpi/comsys/polyglot/java/
    package-info.java, ProductBatchQuery.java, PricingSummary.java, JavaProductRepository.java
src/main/java/ua/kpi/comsys/java/
    package-info.java, HybridApp.java
src/main/kotlin/ua/kpi/comsys/polyglot/kotlin/
    ProductRepositoryExtensions.kt, ProductCatalogOptimizer.kt
src/test/java/...              тести records, репозиторію та виклику Kotlin з Java
src/test/kotlin/...            тести сервісу
```

## Тести

- records: валідація в компактних конструкторах, незмінність списків;
- репозиторій: відома/невідома ціна, затримка 150–250 мс;
- сервіс: сума з fallback-ціною, паралельність (40 запитів виконуються менш ніж за 1 с),
  виконання на віртуальних потоках, помилка репозиторію завершує future з винятком;
- інтероп з Java: виклик extension через `*Kt`, `create` без `.Companion`, перевантаження з `@JvmOverloads`,
  `IllegalArgumentException`, вивід `HybridApp`.

## Перевірка байткоду

```bash
javap -v build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | grep "major version"
```

Результат для всіх класів: `major version: 69` (Java 25).

## Запуск

Потрібен JDK 17+ для запуску Gradle. Код компілюється під Java 25: якщо JDK 25 не встановлений,
Gradle завантажить його автоматично. Gradle встановлювати не треба — використовується wrapper.

```bash
./gradlew build     # збірка + тести
./gradlew test      # лише тести
./gradlew run       # запуск HybridApp
```

У Windows: `gradlew.bat test`. HTML-звіт тестів: `build/reports/tests/test/index.html`.
