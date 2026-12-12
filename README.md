# twitch-led

Сервис на Spring Boot, который подключается к Twitch-чату и сохраняет входящие сообщения в PostgreSQL.

## Что проект умеет сейчас

- Запускает Spring Boot приложение.
- Подключается к Twitch-чату через `twitch4j`.
- Подписывается на события новых сообщений в канале (`ChannelMessageEvent`).
- Для каждого сообщения формирует запись:
  - `username` - автор сообщения
  - `type` - `TEXT`
  - `payload` - JSON с текстом сообщения
  - `status` - `CREATED`
  - `created_at` - время получения
- Сохраняет сообщения в таблицу `twitch_message`.
- Создаёт таблицу и индексы через Liquibase при старте приложения.

## Текущие ограничения

- В проекте пока нет REST API для чтения/обработки сообщений.
- `assigned_at` и `completed_at` в текущей логике не заполняются.
- Для подключения к Twitch используется значение `TWITCH_SECRET` как OAuth token (`oauth:...`) в текущей реализации.

## Стек

- Java 17
- Spring Boot 4
- Spring Data JPA
- Liquibase
- PostgreSQL
- Twitch4J

## Переменные окружения

Нужны следующие переменные:

- `DB_URL` - адрес БД в формате `host:port/database`
- `DB_LOGIN` - логин PostgreSQL
- `DB_PASSWORD` - пароль PostgreSQL
- `TWITCH_CLIENT_ID` - Twitch Client ID (сейчас не используется в коде)
- `TWITCH_SECRET` - OAuth token для чата (без префикса `oauth:`)
- `TWITCH_REFRESH_TOKEN` - refresh token (сейчас не используется в коде)
- `TWITCH_CANAL_NAME` - имя Twitch-канала для подписки

## Миграции

- `twitch-led/src/main/resources/db/changelog/db.changelog-master.yaml` - master changelog Liquibase, подключает SQL-миграции.
- `twitch-led/src/main/resources/db/changelog/ddl/create-twitch-message.sql`:
  - создаёт таблицу `twitch_message`;
  - делает обязательными поля `username`, `type`, `payload`, `status`, `created_at`;
  - задаёт дефолты для `status` (`CREATED`) и `created_at` (`CURRENT_TIMESTAMP`);
  - добавляет `CHECK`-ограничения по жизненному циклу сообщения:
    - `assigned_at >= created_at` (если `assigned_at` заполнен),
    - `completed_at >= created_at` (если `completed_at` заполнен),
    - `completed_at` не может быть заполнен без `assigned_at`;
  - создаёт индексы по `status`, `type` и `created_at`.

## Запуск

```bash
cd twitch-led
mvn spring-boot:run
```

После запуска сервис подключается к указанному каналу Twitch и начинает сохранять новые сообщения в БД.
