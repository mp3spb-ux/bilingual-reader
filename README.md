# Читалка (BilingualReader)

Android-приложение для чтения адаптированных книг на английском с переводом.

## Возможности

- Книги с параллельным текстом: основной язык крупно, перевод мелким.
- 6 уровней сложности по шкале CEFR: A1, A2, B1, B2, C1, C2 + группа «Демо».
- Настройка «Приоритетный язык» (Русский / English) — какой текст основной.
- Личное переключение ⇄ для каждой книги.
- Группы книг со сворачиванием (состояние сохраняется между запусками, по умолчанию свёрнуты).
- 4 темы оформления: Индиго, Тёмная, Сепия (по умолчанию), Лесная.
- Добавление своих книг (TXT или JSON) и создание своих групп.
- Подсветка слов и работа со словарём.

## Формат книги (JSON)

```json
{
  "title": "Название",
  "level": "A1",
  "paragraphs": [
    ["Основной текст (русский).", "Secondary text (english)."]
  ]
}
```

TXT-книги тоже поддерживаются (простой текст).

## Сборка

1. Android SDK + Gradle.
2. Для подписанного релиза создайте `release.keystore` и `keystore.properties`
   (см. `app/build.gradle`), либо соберите debug-версию:

```bash
gradle assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
gradle assembleRelease   # app/build/outputs/apk/release/app-release.apk
```

## Установка

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Минимальная версия Android: 7.0 (API 24).