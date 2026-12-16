# twitch-led

[![Build](https://github.com/lalalulu29/twitch-led/actions/workflows/build.yml/badge.svg)](https://github.com/lalalulu29/twitch-led/actions/workflows/build.yml)

Spring Boot service that turns Twitch channel-point redemptions into moderated messages on a physical
LED matrix and posts AI-written stream announcements to Telegram.

Viewers redeem a channel-point reward and type a message. A local LLM (Ollama) checks it, and if it is
fine, a Raspberry Pi with an RGB LED matrix shows it on the wall behind the streamer. When the stream
goes live, the service looks the game up in IGDB and posts an announcement to a Telegram channel.

<!-- TODO: photo or GIF of the panel -->

## How it works

```mermaid
flowchart LR
    subgraph Twitch
        R[Channel-point reward<br/>EventSub]
        L[Go live / offline<br/>Helix]
    end

    R --> S[twitch-led]
    L --> S
    S -- moderation, texts --> O[(Ollama)]
    S -- game facts --> I[IGDB]
    S -- queue, settings --> DB[(PostgreSQL)]
    S -- announcements --> TG[Telegram channel]
    B[Telegram bot] <--> S
    P[LED panel<br/>Raspberry Pi] -- polls REST API --> S
```

- **Viewer messages.** A redemption of the `LED` reward arrives over EventSub. The message is saved
  as `CREATED`, checked by the LLM and becomes `APPROVED`, `BLOCKED` or `ERROR`. The panel picks up
  approved messages one by one with `GET /api/v1/tasks/next` and reports the result with
  `POST /api/v1/tasks/status`.
- **Calls to subscribe.** While the stream is live, a scheduler adds a short LLM-written "subscribe to
  the channel" message to the panel queue: the first one 10 minutes after the stream starts, then every
  `HOW_OFTEN_SEND_SYSTEM_MESSAGE_BY_MINUTES` minutes after the previous one was shown.
- **Go-live post.** When the stream starts, the service finds the game in IGDB (genres, themes,
  summary), asks the LLM for a short announcement based only on these facts and posts it to the
  Telegram channel with the stream link.
- **Planned stream announcement.** The streamer sends `/generateannounce` to the Telegram bot with
  rough notes (text, game, time). The LLM turns them into a formatted post, the bot shows the draft,
  and after the reply `ok` publishes it to the channel.

## Features

- Channel-point reward → LLM moderation → queue in PostgreSQL → LED panel.
- Moderation rules in the prompt: ads and links, insults, politics, Twitch-prohibited content, spam,
  emoji-only messages (the panel cannot render emoji). Neutral swearing is allowed.
- Periodic AI-generated calls to subscribe on the panel during a stream.
- Telegram post on go-live with facts from IGDB.
- Telegram bot for planned announcements with a confirmation step: `/generateannounce` and `/cancel`
  are available only to the bot owner, `/start` greets everyone else.
- Panel settings (matrix size, brightness, idle mode, polling interval) are stored in the `property`
  table and can be changed without restarting anything.
- The stream state is restored from Twitch on startup, so a restart in the middle of a stream is safe.
- Actuator health endpoint with a custom Ollama health indicator (checks that the model is pulled).

## Tech stack

Java 21, Spring Boot 4, Spring AI (Ollama), Spring Data JPA, Liquibase, PostgreSQL, Twitch4J,
TelegramBots (abilities), MapStruct, Lombok, Spring Boot Actuator, JUnit 5, Mockito, GitHub Actions.

## Panel API

The panel client (Raspberry Pi) lives in a separate repository. <!-- TODO: link to the client -->
It polls the service over plain HTTP.

### `GET /api/v1/runtime`

Current mode and panel settings. The panel calls it every `nextCheckInMs` milliseconds.

```json
{
  "active": true,
  "nextCheckInMs": 10000,
  "idleMode": "LOCAL_GIF",
  "idleGifName": "gif/junimo-stardew.gif",
  "panel": {
    "rows": 64,
    "cols": 64,
    "chainLength": null,
    "parallel": null,
    "hardwareMapping": null,
    "gpioSlowdown": null,
    "brightness": 100,
    "pwmBits": null,
    "limitRefreshRateHz": null
  }
}
```

- `active` is `true` while the stream is live; otherwise the panel shows its idle mode.
- `idleMode` is one of `BLACK`, `LOCAL_TIME`, `LOCAL_GIF`. `idleGifName` is a file on the panel.
- `panel` fields correspond to the [rpi-rgb-led-matrix](https://github.com/hzeller/rpi-rgb-led-matrix)
  options; `null` means "use the default".

### `GET /api/v1/tasks/next`

Takes the oldest approved message from the queue and marks it as `SENT`.

- `200 OK` with the task:

  ```json
  {
    "uuid": "7f1c2d3e-4b5a-4c6d-8e9f-0a1b2c3d4e5f",
    "type": "TEXT",
    "payload": {
      "text": "Hello from chat!",
      "font": "fonts/10x20.bdf",
      "effect": "PER_CHAR_RAINBOW",
      "repeatCount": 1
    }
  }
  ```

  `type` is `TEXT` for viewer messages and `SYSTEM` for calls to subscribe.
- `204 No Content` when the queue is empty.

### `POST /api/v1/tasks/status`

Reports the result of a task.

```json
{
  "uuid": "7f1c2d3e-4b5a-4c6d-8e9f-0a1b2c3d4e5f",
  "status": "ERROR",
  "errorCode": "RENDER_FAILED",
  "errorMessage": "Font not found"
}
```

- `status` must be `DONE` (shown) or `ERROR` (could not be shown). `errorCode` and `errorMessage` are
  optional and are written to the service log.
- `200 OK` on success.
- `400 Bad Request` for any other status or a missing uuid; `404 Not Found` for an unknown uuid.
  Error body: `{"error": "Not Found", "message": "Unknown task with uuid ..."}`.

### Message lifecycle

```mermaid
stateDiagram-v2
    [*] --> CREATED: viewer redeems the reward
    CREATED --> APPROVED: moderation passed
    CREATED --> BLOCKED: moderation rejected
    CREATED --> ERROR: moderation failed
    [*] --> APPROVED: system message
    APPROVED --> SENT: GET /tasks/next
    SENT --> DONE: panel reports DONE
    SENT --> ERROR: panel reports ERROR
```

## Configuration

All settings come from environment variables; see [`.env.example`](.env.example).

| Variable | Required | Description |
|---|---|---|
| `DB_URL` | no | PostgreSQL `host:port/database`, default `localhost:5432/twitch_led` |
| `DB_LOGIN`, `DB_PASSWORD` | yes | PostgreSQL credentials (`twitch_led` / `twitch_led` with `compose.yaml`) |
| `TWITCH_CHANNEL_NAME` | yes | Channel login to listen to |
| `TWITCH_CLIENT_ID` | yes | Client ID of an application from the [Twitch developer console](https://dev.twitch.tv/console/apps) |
| `TWITCH_ACCESS_TOKEN` | yes | User access token of the channel owner with the `channel:read:redemptions` scope |
| `TWITCH_REFRESH_TOKEN` | no | Stored with the credential; the token is not refreshed automatically |
| `TELEGRAM_TOKEN` | yes | Bot token from [@BotFather](https://t.me/BotFather) |
| `TELEGRAM_USERNAME` | yes | Bot username |
| `TELEGRAM_CREATOR_ID` | yes | Your numeric Telegram user id (ask [@userinfobot](https://t.me/userinfobot)); only this user can use the bot |
| `TELEGRAM_CHANNEL_ID` | yes | `@channel_username` or a numeric channel id; the bot must be a channel administrator |
| `OLLAMA_BASE_URL` | no | Default `http://localhost:11434` |
| `OLLAMA_MODEL` | no | Default `qwen3.5:9b`; planned announcements are generated with thinking mode enabled |
| `SCHEDULE_CRON` | no | How often the scheduler checks for a due call to subscribe, default every minute |

**Spring Boot does not read `.env` by itself.** Load it into the shell before starting the
application (`set -a; source .env; set +a`) or use an EnvFile plugin in your IDE.

The channel-point reward must be called exactly `LED` and require the viewer to enter text. Other
rewards of the channel are ignored.

Panel settings live in the `property` table and are created by Liquibase migrations. Change them
with SQL, for example `UPDATE property SET value = '60' WHERE key = 'BRIGHTNESS';`.

## Run locally

Requirements: JDK 21, Docker (for PostgreSQL), [Ollama](https://ollama.com).

```bash
# 1. PostgreSQL
docker compose up -d

# 2. LLM
ollama pull qwen3.5:9b

# 3. Configuration
cp .env.example .env    # fill in the Twitch and Telegram values
set -a; source .env; set +a

# 4. Start
./mvnw spring-boot:run
```

Liquibase creates the schema on the first start. Check that everything is up:

```bash
curl http://localhost:8080/actuator/health
```

The Telegram bot keeps its state in a local file named after the bot in the working directory; it is
git-ignored.

## Testing

```bash
./mvnw verify
```

The tests need no database, network or environment variables:

- `@WebMvcTest` for the task API: next task, empty queue, status report, 400 and 404 responses;
- unit tests for scheduling of calls to subscribe, moderation statuses and task completion;
- parsing of the LLM moderation verdict, the `!led` command prefix and IGDB query escaping.

## Design notes and limitations

- The service is built for a home network: the REST API has no authentication and the health
  endpoint shows details. Do not expose it to the internet.
- The queue is designed for a single consumer (one panel). A task that the panel fetched but never
  reported stays `SENT`.
- Moderation is fail-closed: if the LLM is unavailable or returns an invalid answer, the message is
  kept with the `ERROR` status and is never shown.
- The Twitch access token is not refreshed automatically (no client secret is used). When it expires,
  replace it and restart the service.
- Announcements always mention the game: if IGDB does not know it or is unavailable, the LLM only gets
  the game name.

## Possible improvements

- A chain of moderation filters with weights: a cheap word list first, the LLM only when needed.
- A user rating based on moderation history (the `twitch_user` table already has a score and
  counters), so repeat offenders are blocked earlier.
- More panel modes outside of streams: clock, weather, notifications.
- Regenerating a Telegram announcement draft with the streamer's corrections.
- A small admin UI or mobile app to change panel settings and review the queue.
- Authentication for the panel API and support for several panels.

## License

[MIT](LICENSE)
