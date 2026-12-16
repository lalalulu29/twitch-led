INSERT INTO twitch_user (username, role, score, created_at)
SELECT src.username, 'USER', 1.0, NOW()
FROM (
    SELECT DISTINCT TRIM(tm.username) AS username
    FROM twitch_message tm
    WHERE tm.username IS NOT NULL
      AND TRIM(tm.username) <> ''
) src
WHERE NOT EXISTS (
    SELECT 1
    FROM twitch_user tu
    WHERE tu.username = src.username
);