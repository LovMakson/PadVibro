# PadPulse — сборка APK

## Через GitHub Actions
1. Создайте новый репозиторий GitHub и загрузите в него содержимое этого проекта.
2. Откройте вкладку **Actions**.
3. Выберите workflow **APK** и нажмите **Run workflow** (или сделайте push).
4. После завершения сборки откройте запуск workflow и скачайте artifact **PadPulse-apk**.
5. Внутри архива будет `app-debug.apk` (путь сборки: `build/outputs/apk/debug/`).

## Локальная сборка
Нужны JDK 17, Gradle 8.7 и Android SDK Platform 34. Выполните:

```bash
gradle assembleDebug
```

APK появится в `build/outputs/apk/debug/`.
