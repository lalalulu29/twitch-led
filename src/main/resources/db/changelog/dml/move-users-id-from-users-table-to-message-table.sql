WITH user_map AS (
    SELECT BTRIM(username) AS username_key, MIN(id) AS user_id
    FROM twitch_user
    WHERE username IS NOT NULL
      AND BTRIM(username) <> ''
    GROUP BY BTRIM(username)
)
UPDATE twitch_message tm
SET user_id = um.user_id
FROM user_map um
WHERE tm.user_id IS NULL
  AND tm.username IS NOT NULL
  AND BTRIM(tm.username) <> ''
  AND BTRIM(tm.username) = um.username_key;