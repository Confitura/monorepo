#!/usr/bin/env bash
# Runs x-login-ids.sh against a canned X API answer: scripts/x-login-ids.test.sh
set -euo pipefail

curl() {
  [[ "$*" == *"usernames=jane_doe,gone"* ]] || { echo "unexpected request: $*" >&2; return 1; }
  cat <<'JSON'
{"data": [{"id": "1234567890123456789", "name": "Jane\nDoe", "username": "Jane_Doe", "created_at": "2010-01-02T03:04:05.000Z"}],
 "errors": [{"value": "gone", "title": "Not Found Error"}]}
JSON
}
export -f curl

expected=$(cat <<'SQL'
-- @Jane_Doe is "Jane\nDoe", on X since 2010-01-02T03:04:05.000Z
UPDATE login SET external_id = '1234567890123456789' WHERE provider = 'twitter' AND lower(external_id) = lower('@Jane_Doe') AND created_date >= '2010-01-02T03:04:05.000Z';
-- @gone was not found: Not Found Error
SQL
)
actual=$(printf '@jane_doe\n@gone\n' | X_BEARER_TOKEN=token "$(dirname "$0")/x-login-ids.sh")
diff <(echo "$expected") <(echo "$actual") && echo "OK"
