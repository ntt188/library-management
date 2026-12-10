#!/usr/bin/env bash
# Task 08 demo against the real MySQL database.
# Start the API first:  LIBRARY_API_KEY=<key of 16+ chars> mvn exec:java@api -Dexec.args=8089
# Then run:             LIBRARY_API_KEY=<same key> ./evidence/task-08/security-demo.sh
B=http://127.0.0.1:8089/api; K="${LIBRARY_API_KEY:?set LIBRARY_API_KEY}"
show() { echo; echo "### $1"; shift; echo "\$ $*" | sed "s/$K/<KEY>/g"; "$@" -s -w '\nHTTP %{http_code}\n' | cut -c1-200; }
show "1. No key -> 401"                       curl "$B/books"
show "2. Wrong key -> 401"                    curl -H "X-API-Key: not-the-right-key-000" "$B/books"
show "3. Unknown path without key -> 401 (no endpoint discovery)" curl "$B/nothing"
show "4. Correct key -> 200 (first book only)" curl -H "X-API-Key: $K" "$B/books?title=effective"
show "5. SQL injection in a search: ' OR '1'='1  -> treated as text, no rows" curl -H "X-API-Key: $K" --get --data-urlencode "title=' OR '1'='1" "$B/books"
show "6. SQL injection in a search: '; DROP TABLE book; --" curl -H "X-API-Key: $K" --get --data-urlencode "title='; DROP TABLE book; --" "$B/books"
show "7. SQL injection stored as a title -> saved as plain text" curl -H "X-API-Key: $K" -H 'Content-Type: application/json' -d '{"title":"x\u0027); DROP TABLE book;--","isbn":"SEC-0001","categoryId":1,"copies":1}' "$B/books"
show "8. Script tag in a name -> returned escaped, as JSON" curl -H "X-API-Key: $K" -H 'Content-Type: application/json' -d '{"name":"<script>alert(1)</script>","email":"xss@example.com","type":"STUDENT"}' "$B/members"
show "9. Text/plain body -> 415" curl -H "X-API-Key: $K" -H 'Content-Type: text/plain' -d '{"name":"a"}' "$B/members"
show "10. Field too long (title 300 chars) -> 400, never reaches MySQL" curl -H "X-API-Key: $K" -H 'Content-Type: application/json' -d "{\"title\":\"$(head -c 300 /dev/zero | tr '\0' a)\",\"isbn\":\"SEC-0002\",\"categoryId\":1,\"copies\":1}" "$B/books"
show "11. Body over 16 KiB -> 413" curl -H "X-API-Key: $K" -H 'Content-Type: application/json' --data-binary "{\"title\":\"$(head -c 20000 /dev/zero | tr '\0' a)\"}" "$B/books"
show "12. Error body has no stack trace or class name (broken JSON)" curl -H "X-API-Key: $K" -H 'Content-Type: application/json' -d '{broken' "$B/members"
echo; echo "### 13. Response headers on a normal call"; curl -s -D - -o /dev/null -H "X-API-Key: $K" "$B/books" | grep -iE "^HTTP|content-type|x-content-type-options|cache-control"
