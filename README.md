# LinkTracker

LinkTracker – Telegram-бот, который отслеживает изменения на веб-страницах и оперативно информирует пользователя о них.

## Запуск и настройка Telegram-токена:

### Получение токена:

1. В Telegram найти @BotFather
2. Выполнить команду /newbot
3. Следовать инструкциям и получить токен

### Подключение токена в проект:

1. Создать файл .env в корне проекта с таким содержимым: TELEGRAM_TOKEN=ваш_токен
2. Добавить в файл .gititnore строку: .env
3. Подключить плагин EnvFile в IntelliJ IDEA: настройки -> plugins -> скачать плагин EnvFile. Затем Run -> Edit Configurations -> в настройках BotApplication для пакета bot включить EnvFile -> добавить путь к .env.

### Альтернативно (без плагина):

Run -> Edit Configurations -> в настройках BotApplication для пакета bot в Environment variables вставить TELEGRAM_TOKEN=ваш_токен

## Запуск PostgreSQL и сервисов

База данных и миграции запускаются и останавливаются через docker-compose:

```shell
docker compose up -d
docker compose down
```

Сервисы Bot и Scrapper запускаются отдельно из IDE.

## Docker и запуск тестов

Для интеграционных end-to-end тестов используется **Testcontainers**: сервисы Bot и Scrapper запускаются в отдельных Docker-контейнерах.

Перед запуском тестов необходимо собрать Docker-образы сервисов. Для этого Docker должен быть установлен и запущен. Затем нужно выполнить в терминале из корня проекта:

```shell
./mvnw package -DskipTests
docker build -t linktracker-scrapper:latest ./scrapper
docker build -t linktracker-bot:latest ./bot
```

Затем можно запустить отдельный тестовый класс через Run в IDE или выполнить все тесты проекта:

```shell
./mvnw verify
```

Эта команда автоматически запустит контейнеры Bot и Scrapper, выполнит все тесты и остановит контейнеры.

## Kafka

Интеграцию Scrapper -> Kafka -> Bot проверяет ScrapperKafkaBotIntegrationTest. Его можно запустить командой ./mvnw -pl integration-tests -am test.

Реализовано асинхронное взаимодействие между Scrapper и Bot с использованием Apache Kafka. Используются топики link-updates (JSON) и link-updates-avro (Avro), а также link-updates.DLQ и link-updates-avro.DLQ для сообщений, не прошедших обработку. Настройки топика: 3 партиции для параллельной обработки и 3 реплики для отказоустойчивости.

Для проверки Kafka используются интеграционные тесты: KafkaUpdateSenderTest и AvroKafkaUpdateSenderTest проверяют отправку сообщений из Scrapper в Kafka, OutboxUpdateSenderTest проверяет сохранение события в outbox и последующую публикацию в Kafka, LinkUpdateKafkaListenerTest и AvroLinkUpdateKafkaListenerTest проверяют обработку сообщений на стороне Bot. Их можно запустить командой ./mvnw verify.

Полезную для разработки проекта информацию вы можете найти в файле [HELP.md](./HELP.md).
