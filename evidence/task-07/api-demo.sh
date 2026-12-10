#!/usr/bin/env bash
# Task 07 demo: calls the REST API (started with: mvn exec:java@api -Dexec.args=8089) and prints status + body.
# Re-seed the database first (database/schema.sql then database/seed.sql) so ids match.
# The API needs a key: start it with LIBRARY_API_KEY=<16+ chars> and export the same value before running this script.
B=http://127.0.0.1:8089/api; K="${LIBRARY_API_KEY:?set LIBRARY_API_KEY}"
call() { # call "description" METHOD path [json]
  echo; echo "### $1"; echo "\$ $2 $3 ${4:+$4}"
  if [ -n "$4" ]; then curl -s -w '\nHTTP %{http_code}\n' -X "$2" -H "X-API-Key: $K" -H 'Content-Type: application/json' -d "$4" "$B$3"
  else curl -s -w '\nHTTP %{http_code}\n' -X "$2" -H "X-API-Key: $K" "$B$3"; fi
}
call "1. List members (seed data)" GET /members
call "2. Search books by title" GET "/books?title=clean"
call "3. Register a student" POST /members '{"name":"Pham Thi D","email":"d.api@example.com","type":"student"}'
call "4. Register again with the same email -> rejected" POST /members '{"name":"Pham Thi D","email":"d.api@example.com","type":"student"}'
call "5. Add 4 books with 5 copies each" POST /books '{"title":"API Book 1","isbn":"API-0001","categoryId":1,"copies":5}'
call "5b." POST /books '{"title":"API Book 2","isbn":"API-0002","categoryId":1,"copies":5}'
call "5c." POST /books '{"title":"API Book 3","isbn":"API-0003","categoryId":1,"copies":5}'
call "5d." POST /books '{"title":"API Book 4","isbn":"API-0004","categoryId":1,"copies":5}'
call "6. Same ISBN again -> rejected" POST /books '{"title":"Dup","isbn":"API-0001","categoryId":1,"copies":1}'
MID=$(curl -s -H "X-API-Key: $K" "$B/members" | python3 -c "import sys,json;print([m['id'] for m in json.load(sys.stdin) if m['email']=='d.api@example.com'][0])")
BID=$(curl -s -H "X-API-Key: $K" "$B/books?title=API%20Book%201" | python3 -c "import sys,json;print(json.load(sys.stdin)[0]['id'])")
echo; echo "(new member id=$MID, first new book id=$BID)"
for i in 0 1 2; do call "7. Borrow book $((BID+i)) (limit for STUDENT is 3)" POST /loans "{\"memberId\":$MID,\"bookId\":$((BID+i))}"; done
call "8. Fourth borrow -> blocked by the member limit" POST /loans "{\"memberId\":$MID,\"bookId\":$((BID+3))}"
call "9. Return the first new loan on time" POST /loans/5/return
call "10. Return it again -> rejected" POST /loans/5/return
call "11. List overdue loans" GET /loans/overdue
call "12. Return the overdue seed loan 4 (fine = days late x 1000 for a student)" POST /loans/4/return
call "13. Unknown member -> 404" POST /loans "{\"memberId\":999,\"bookId\":$BID}"
call "14. Missing field -> 400" POST /loans '{"bookId":1}'
call "15. Broken JSON -> 400" POST /members '{not json'
call "16. Unknown path -> 404" GET /nothing
call "17. Wrong method -> 405" DELETE /books
