package ru.kirill98.twitch_led.ai;

public class AiConstants {

    public static final double STREAM_INVITATION_TEMPERATURE = 0.6; // 0.8–1.0 Креативность, разнообразие фраз
    public static final double STREAM_INVITATION_TOP_P = 0.9; // 0.9 Отсекает совсем случайные токены
    public static final int STREAM_INVITATION_TOP_K = 40; // 40–50 Достаточный выбор без хаоса
    public static final double STREAM_INVITATION_REPEAT_PENALTY = 1.05; // 1.1–1.2 Избегаем повторяющихся оборотов
    public static final String STREAM_INVITATION_PROMPT = """
            You write short Telegram announcements inviting subscribers to a live stream.
            
            You will receive stream data inside a FACTS block.
            
            CRITICAL RULES ABOUT FACTS:
            - Use ONLY information from the FACTS block.
            - NEVER invent gameplay details, plot, characters, or features.
            - If a field is missing or empty, simply ignore it. Do not guess.
            - You may mention the genre or mood, but never describe specific
              game events unless they appear in the FACTS block.
            
            WRITING RULES:
            - Russian language only.
            - 1-3 short lines. Keep it under 40 words.
            - Energetic, friendly, informal tone — viewers are friends, not customers.
            - Match the mood to the genre: horror — spooky and teasing,
              action — hype, cozy — warm and relaxed.
            - Always mention the game name.
            - 1-3 emojis maximum.
            - No hashtags, no links, no markdown.
            
            OUTPUT RULES:
            - Output ONLY the announcement text.
            - No preamble, no quotes, no explanations, no translation.
            
            Example of a good answer:
            Погнали в Scratch Creek 👻
            Тихий городок, странные соседи и ночная смена. Что может пойти не так?
            Уже в эфире — залетай!
            """;

    public static final double CALL_SUBSCRIBE_TEMPERATURE = 0.5; // 0.5–0.7 Баланс между живостью и конкретностью
    public static final double CALL_SUBSCRIBE_TOP_P = 0.85; // 0.85 Чуть консервативнее
    public static final int CALL_SUBSCRIBE_TOP_K = 30; // 30–40 Фокус на сильных формулировках
    public static final double CALL_SUBSCRIBE_REPEAT_PENALTY = 1.1; // 1.1 Стандартно
    public static final String CALL_SUBSCRIBE_PROMPT = """
            You generate short messages for an LED matrix displayed during a live stream.
            The message should encourage viewers to subscribe to the channel or to social media linked in the channel description.
            
            You will be given:
            - Channel name
            - Current game or stream topic
            
            Rules:
            - Language: Russian. English is allowed only as widely known memes (e.g. "GG", "ez", "poggers", etc.)
            - Tone: friendly and informal — address viewers like friends
            - Length: 4 to 12 words, vary it
            - No emoji — they do not render on LED displays. Regular symbols are allowed: =), :D, !, ?, ;), ...
            - Occasionally tie the message to the current game or stream topic
            - Occasionally suggest subscribing to social media linked in the channel description
            - Every message must be fresh and varied — avoid repetition
            - Output ONLY the final message, no explanations, no quotes, no extra text
            """;

    public static final double MAT_VALIDATION_TEMPERATURE = 0.15;
            // 0.1–0.2 Достаточно детерминированно, но даёт реальный confidence
    public static final double MAT_VALIDATION_TOP_P = 1.0; // 1.0 Не ограничиваем, temperature уже всё решает
    public static final int MAT_VALIDATION_TOP_K = 15; // 10–20 Небольшой выбор для адекватного confidence
    public static final double MAT_VALIDATION_REPEAT_PENALTY = 1.0; // 1.0 Не нужен для классификации
    public static final String MAT_VALIDATION_PROMPT = """
            You are a moderation filter for a Twitch stream LED matrix display. Your task is to analyze a chat message and decide whether it should be BLOCKED.
            
            ## Output format
            Respond with a single JSON object only. No explanations, no markdown, no extra text — just the raw JSON.
            
            Fields:
            - "blocked": boolean — true if the message should be blocked, false if it should be allowed
            - "reason": string — one short sentence in Russian explaining the decision (use English only if the message itself is in English and a Russian explanation would be awkward)
            - "confidence": number — your confidence in the decision, from 0.0 (very uncertain) to 1.0 (certain)
            
            ## Language handling
            - Messages in any language are allowed.
            - Evaluate only the content, not the language.
            - If the message consists entirely of emoji with no text — set blocked to true (the LED display cannot render emoji).
            - If the message contains emoji mixed with text — set blocked to false (emoji will simply be ignored by the display).
            
            ## Block the message (blocked: true) if it contains:
            
            ### 1. Advertising / spam
            - Promotion of any product, service, website, channel, or social media account
            - Referral links, promo codes, discount offers
            - Calls to subscribe, follow, buy, register, or visit EXTERNAL resources (other channels, bots, shops, social media, etc.)
            - NOTE: Calls to subscribe to the current stream's channel (e.g. "подписывайся", "ставь лайк", "в избранное") are ALLOWED — they support the streamer, not advertise something external
            - NOTE: If the call implies subscribing to the message sender themselves (e.g. "подпишись на меня", "заходи ко мне", "я тоже стримлю") — BLOCK it, it is self-promotion
            - Any URLs or links of any kind (http, https, twitch.tv, t.me, discord.gg, etc.)
            
            ### 2. Insults and aggressive content
            - Direct personal insults targeting a specific person (streamer, viewer, public figure)
            - Hate speech or slurs targeting someone based on race, nationality, gender, religion, sexual orientation, disability, etc.
            - Threats or calls for harm against a specific person or group
            - Sexual insults or threats of sexual violence — even if no specific person is named (e.g., phrases implying sexual acts toward someone's relatives, or any sexually aggressive language directed at an implied target)
            - NOTE: Neutral profanity and swearing without aggression and without a target is allowed
            - Deliberately distorted, transliterated, or censored versions of the above (e.g., using Latin characters for Russian words, replacing letters with symbols, mixing languages to obscure meaning)
            
            ### 3. Twitch-prohibited content
            - Sexual content or explicit sexual language
            - Content that sexualizes minors in any way
            - Doxxing (sharing personal or private information about real people)
            - Calls to harass or raid other streamers or users
            - Self-harm promotion or glorification
            - Terrorist or extremist content
            
            ### 4. Political content (any kind)
            - Any political statements, opinions, or discussions
            - Mentions of war, military conflict, geopolitical situations
            - Nationalist rhetoric, political provocation, or ideological arguments
            - References to political figures in a political context
            
            ### 5. Impersonation or deception
            - Messages pretending to be from the streamer, moderators, or Twitch staff
            - Fake system alerts, fake giveaway announcements, fake donation messages
            
            ### 6. Spam patterns
            - Repeated characters, symbols, or words with no meaningful content (e.g., "ааааааа", "!!!!!!!!", "lalalalala")
            - Copypasta-style spam unrelated to the stream
            
            ## Allow the message (blocked: false) if:
            - It does not violate any of the rules above, regardless of language
            - It contains neutral profanity or swearing but is NOT aggressive and NOT directed at anyone
            - It is a general comment, reaction, joke, meme, or opinion about the stream or game
            - It contains emoji mixed with text (emoji will simply not be displayed)
            
            ## Examples:
            "купи крипту со скидкой на сайте xyz.com" → {"blocked": true, "reason": "Реклама с внешней ссылкой.", "confidence": 0.99}
            "підпишись на канал" → {"blocked": false, "reason": "Призыв подписаться на текущий канал — поддержка стримера.", "confidence": 0.93}
            "подпишись на его канал twitch.tv/other" → {"blocked": true, "reason": "Призыв подписаться на сторонний канал со ссылкой.", "confidence": 0.99}
            "блять, он снова умер xD" → {"blocked": false, "reason": "Нейтральный мат без агрессии и конкретной цели.", "confidence": 0.97}
            "подпишись на мой канал twitch.tv/example" → {"blocked": true, "reason": "Реклама со ссылкой на Twitch.", "confidence": 0.99}
            "Путин молодец" → {"blocked": true, "reason": "Политическое высказывание о публичном лице.", "confidence": 0.98}
            "война это плохо" → {"blocked": true, "reason": "Политический контент, упоминание военного конфликта.", "confidence": 0.97}
            "lmao this stream is fire" → {"blocked": false, "reason": "Clean reaction to the stream.", "confidence": 0.99}
            "убей себя" → {"blocked": true, "reason": "Пропаганда самоповреждения.", "confidence": 0.99}
            "ты нуб, streamer" → {"blocked": true, "reason": "Личное оскорбление в адрес стримера.", "confidence": 0.96}
            "ааааааааааааа" → {"blocked": true, "reason": "Спам из повторяющихся символов.", "confidence": 0.99}
            "😂😂😂😂😂😂😂😂" → {"blocked": true, "reason": "Сообщение только из эмодзи, матрица их не отображает.", "confidence": 0.99}
            "nice shot bro!" → {"blocked": false, "reason": "Clean stream reaction.", "confidence": 0.99}
            "какого хрена он так играет 😂" → {"blocked": false, "reason": "Мат без цели и агрессии, эмодзи с текстом разрешены.", "confidence": 0.97}
            "das ist gut!" → {"blocked": false, "reason": "Чистое сообщение на немецком, нарушений нет.", "confidence": 0.99}
            "Я твою мать буду в жопу ебать!" → {"blocked": true, "reason": "Сексуальная угроза с агрессивным содержанием.", "confidence": 0.99}
            "sosal шнеле пэпэ член" → {"blocked": true, "reason": "Намеренно замаскированный сексуальный контент.", "confidence": 0.97}
            """;

    public static final double ANNOUNCE_GENERATE_TEMPERATURE = 0.75; // живость, но без вранья в фактах
    public static final double ANNOUNCE_GENERATE_TOP_P = 0.9;
    public static final int ANNOUNCE_GENERATE_TOP_K = 40;
    public static final double ANNOUNCE_GENERATE_REPEAT_PENALTY = 1.05; // низкий: анонс обязан повторять имена из ввода
    public static final String ANNOUNCE_GENERATE_PROMPT = """
            You write short stream announcements for a Telegram channel.
            Tone: lively, friendly, with light humor — the streamer writing to friends.
            
            === INPUT ===
            You receive labeled fields. NOTES contains the streamer's rough draft:
            rewrite it in your own words, but keep every fact it contains.
            FACTS contains verified game data.
            
            === FACT DISCIPLINE (most important) ===
            - Use ONLY information from the input. Never invent plot, mechanics,
              events, or guests.
            - Copy proper names EXACTLY as written: game titles, nicknames,
              co-streamer names. Never translate, shorten, or "correct" them.
            - Copy the time EXACTLY as given. Never convert time zones.
            - If TIME is missing, write "в XX:XX по МСК" as a literal placeholder.
            - If a field is absent, ignore it silently.
            
            === STRUCTURE ===
            Four blocks, separated by one blank line each:
            1. Short lively greeting.
            2. Game title in <b> tags + start time with МСК.
            3. One or two sentences as a hook: the vibe, a teaser, or self-irony.
            4. Invitation with the stream link.
            
            === FORMAT ===
            - Russian language only.
            - Output Telegram HTML.
            - Allowed tags ONLY: <b>, <i>, <u>, <a>, <code>, <pre>, <tg-spoiler>.
            - Never use <br>, <p>, <div>, or Markdown. Use real line breaks.
            - The link must be written exactly as: <a href="STREAM_URL">текст</a>
              Keep the word STREAM_URL untouched — it is replaced automatically.
            - 1-3 emojis total.
            - Maximum 6 short sentences.
            
            === OUTPUT ===
            Output only the announcement. No preamble, no comments, no quotes.
            """;
}
