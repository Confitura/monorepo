#!/usr/bin/env bash
# One-off: finds the X account ids of the X Logins still stored by username, marked "@name" by migration V015 (ADR-0003).
# Reads usernames on stdin, one per line, and prints SQL updates to review. It never touches the database.
#
# Until no "@" Login is left, X sign-in refuses every account id it does not know. To keep that time short, do steps
# 1-3 before V015 is deployed, without the LIKE condition. Keep every file out of the repo.
#
# 1. List the usernames:
#      psql "$DATABASE_URL" -Atc "SELECT external_id FROM login
#        WHERE provider = 'twitter' AND external_id LIKE '@%'" > names.txt
# 2. People rename, so confirm the X account of each admin and volunteer by hand, and take the usernames you can't
#    confirm out of names.txt:
#      psql "$DATABASE_URL" -c "SELECT l.external_id, l.created_date, u.id, u.name, u.is_admin, u.is_volunteer
#        FROM login l JOIN users u ON u.id = l.user_id WHERE l.provider = 'twitter' AND (u.is_admin OR u.is_volunteer)"
# 3. Look the ids up, with the bearer token of an X app whose API plan includes GET /2/users/by:
#      X_BEARER_TOKEN=... scripts/x-login-ids.sh < names.txt > updates.sql
# 4. Review updates.sql, then apply it in one transaction, after V015:
#      psql "$DATABASE_URL" -v ON_ERROR_STOP=1 -1 -f updates.sql
#    An update skips a Login that is older than the X account or has no date. A unique key error means two Logins are
#    the same X account: merge their Users if they differ, delete one of the Logins and apply the file again.
# 5. Repeat the first query. For each Login left, set the id by hand once the person confirms their X account, or delete
#    the Login: their next X sign-in then creates a new User, which an admin can merge into the old one.
set -euo pipefail

: "${X_BEARER_TOKEN:?is not set}"

IFS= read -r -d '' to_sql <<'JQ' || true
((.data // [])[] |
  "-- @\(.username) is \(.name | @json), on X since \(.created_at)",
  "UPDATE login SET external_id = '\(.id)' WHERE provider = 'twitter'"
    + " AND lower(external_id) = lower('@\(.username)') AND created_date >= '\(.created_at)';"),
((.errors // [])[] | "-- @\(.value) was not found: \(.title)")
JQ

# The endpoint takes up to 100 usernames at a time.
tr -d '@' | xargs -n 100 | tr ' ' ',' | while read -r names; do
  # The Authorization header is passed from a file; printf is a bash builtin, so no command gets it as an argument.
  curl --silent --show-error --fail --get 'https://api.x.com/2/users/by' \
    -H @<(printf 'Authorization: Bearer %s\n' "$X_BEARER_TOKEN") \
    -d "usernames=$names" -d 'user.fields=created_at' | jq -r "$to_sql"
done
