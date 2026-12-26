# Су және калория

Су балансы мен тамақ калориясын есептейтін Android қолданбасы (Группа 5, 3-тақырып).

- **Home**: күндік калория, ақуыз/май/көмірсу, су балансы, соңғы 7 күн.
- **Food**: OpenFoodFacts арқылы өнім іздеу және тамақтану күнделігі.
- **Water**: ішілген су, пайыз, мөлшерін азайту, WorkManager еске салғышы.

## Іске қосу

1. Android Studio: **File → Open**, осы папканы таңдаңыз.
2. Gradle Sync аяқталғанын күтіңіз (бірінші рет интернет керек).
3. Эмулятор немесе телефон таңдап, **Run** басыңыз. Ең төменгі нұсқа: Android 8.0.

```
./gradlew testDebugUnitTest   # unit-тесттер
./gradlew assembleDebug       # APK: app/build/outputs/apk/debug/app-debug.apk
```

## Құрылымы

```
kz.sukaloriya
├── search     OpenFoodFacts API, өнім іздеу        (1-адам)
├── diary      тамақтану күнделігі, Room            (2-адам)
├── water      су балансы, WorkManager еске салғышы (3-адам)
├── settings   мақсаттар мен еске салғыш баптауы    (3-адам)
├── home, food, ui   экрандар, навигация, біріктіру (4-адам)
└── core       AppError (1), AppDatabase (2), қалғаны (4)
```

Деректің жолы: `Screen → ViewModel (StateFlow) → Repository → Room / Retrofit`.

Рөлдер мен қорғау сұрақтары: [docs/ROLDER.md](docs/ROLDER.md)

Өнім деректері: [Open Food Facts](https://world.openfoodfacts.org), ODbL лицензиясы.
