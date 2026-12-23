# IntelliJ IDEA: запуск LabEscape 2.0

## Требования

Установите JDK 21. IntelliJ IDEA должна поддерживать Maven. При первом импорте потребуется интернет для скачивания Maven-зависимостей. Готовая Windows-игра запускается без IDE: загрузите release ZIP, извлеките его целиком и откройте `Play.cmd`.

## Откройте проект

1. Скачайте исходники или клонируйте репозиторий с GitHub.
2. В IntelliJ IDEA выберите **File → Open** и укажите корневой `pom.xml`.
3. Подтвердите **Open as Project** и дождитесь Maven Sync.
4. В **File → Project Structure → Project** установите **Project SDK: JDK 21** и уровень языка 21.
5. В **Settings → Build, Execution, Deployment → Build Tools → Maven → Runner** выберите в **JRE** JDK 21.

## Запуск

Откройте **View → Tool Windows → Maven → Plugins → javafx** и запустите **javafx:run**. Можно выполнить цель в терминале IDE из корня проекта:

```powershell
mvn javafx:run
```

SDK JavaFX отдельно не требуется. JavaFX Maven Plugin подготавливает модульный путь и native-библиотеки, поэтому предпочтительна цель `javafx:run`, а не обычная конфигурация JavaFX Application.

## Проверка и сборка

```powershell
mvn clean verify
```

Эта команда компилирует проект и запускает JUnit-тесты. Автономный каталог для Windows x64:

```powershell
mvn javafx:jlink
```

Результат появляется в `target/LabEscape`. Сборка jlink предназначена для ОС, на которой выполнена сборка.

## Устранение ошибки JDK

При ошибке `release version 21 not supported` проверьте **оба** значения: `Project Structure → Project → SDK` и `Settings → Build Tools → Maven → Runner → JRE`. Оба должны указывать на JDK 21. После замены снова синхронизируйте Maven.

## Где искать код

- `src/main/java/ru/labescape/game` — правила, генерация и прогрессия.
- `src/main/java/ru/labescape/ui` — экраны, ввод и пиксельная графика.
- `src/main/java/ru/labescape/audio` — синтез и воспроизведение звука.
- `src/main/resources/ru/labescape/ui/theme.css` — внешний вид элементов.
- `src/test/java/ru/labescape/game` — автоматические тесты.

Полная архитектура и геймплей описаны в [корневом README](../README.md), сценарий защиты — в [`DEFENSE.md`](../DEFENSE.md).