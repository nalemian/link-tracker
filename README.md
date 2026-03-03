# LinkTracker

LinkTracker – Telegram-бот, который отслеживает изменения на веб-страницах и оперативно информирует пользователя о них.

## Запуск и настройка токена:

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

Полезную для разработки проекта информацию вы можете найти в файле [HELP.md](./HELP.md).
