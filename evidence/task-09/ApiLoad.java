import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Task 09 helper (not part of src/): load and concurrency probe for the REST API.
 * Usage: java ApiLoad.java load|race-last-copy|race-member-limit  BASE_URL(e.g. http://127.0.0.1:8089/api)
 * The API key is read from the environment variable LIBRARY_API_KEY.
 */
public class ApiLoad {
    static final HttpClient HTTP = HttpClient.newBuilder().executor(Executors.newCachedThreadPool()).build();
    static String base, key;

    record Result(int status, long micros, int bytes) { }

    static Result call(String method, String path, String body) {
        long t = System.nanoTime();
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path)).header("X-API-Key", key)
                    .header("Content-Type", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Result(r.statusCode(), (System.nanoTime() - t) / 1000, r.body().length());
        } catch (Exception e) {
            return new Result(-1, (System.nanoTime() - t) / 1000, 0);
        }
    }

    static String json(String method, String path, String body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path)).header("X-API-Key", key)
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    static int idOf(String body) { // tiny JSON read: first "id":N
        int i = body.indexOf("\"id\":") + 5;
        int j = i;
        while (Character.isDigit(body.charAt(j))) { j++; }
        return Integer.parseInt(body.substring(i, j));
    }

    static void load(String label, String method, String path, int total, int threads) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<Result>> fs = new ArrayList<>();
        long t0 = System.nanoTime();
        for (int i = 0; i < total; i++) { fs.add(pool.submit(() -> call(method, path, null))); }
        List<Long> lat = new ArrayList<>();
        Map<Integer, Integer> codes = new TreeMap<>();
        long bytes = 0;
        for (Future<Result> f : fs) { Result r = f.get(); lat.add(r.micros()); codes.merge(r.status(), 1, Integer::sum); bytes += r.bytes(); }
        double secs = (System.nanoTime() - t0) / 1e9;
        pool.shutdown();
        Collections.sort(lat);
        System.out.printf("%-34s threads=%-3d requests=%-5d %7.0f req/s  p50=%7.1f ms  p95=%7.1f ms  max=%7.1f ms  avg body=%6d B  status=%s%n",
                label, threads, total, total / secs, lat.get(total / 2) / 1000.0, lat.get((int) (total * 0.95)) / 1000.0,
                lat.get(total - 1) / 1000.0, bytes / total, codes);
    }

    public static void main(String[] a) throws Exception {
        String mode = a[0]; base = a[1]; key = System.getenv("LIBRARY_API_KEY");
        long run = System.currentTimeMillis() % 1_000_000;
        switch (mode) {
            case "load" -> {
                for (int threads : new int[]{1, 10, 50}) {
                    load("GET /books?title=Perf Book 77 (111 rows)", "GET", "/books?title=Perf%20Book%2077", 300, threads);
                }
                for (int threads : new int[]{1, 10}) {
                    load("GET /loans/overdue (5001 rows)", "GET", "/loans/overdue", 60, threads);
                    load("GET /books (all 10k rows)", "GET", "/books", 30, threads);
                }
            }
            case "race-last-copy" -> {
                int n = 30;
                int book = idOf(json("POST", "/books", "{\"title\":\"Race last copy " + run + "\",\"isbn\":\"RACE-" + run + "\",\"categoryId\":1,\"copies\":1}"));
                int[] members = new int[n];
                for (int i = 0; i < n; i++) { members[i] = idOf(json("POST", "/members", "{\"name\":\"Racer " + i + "\",\"email\":\"racer" + run + "_" + i + "@example.com\",\"type\":\"STUDENT\"}")); }
                CountDownLatch go = new CountDownLatch(1);
                ExecutorService pool = Executors.newFixedThreadPool(n);
                List<Future<Result>> fs = new ArrayList<>();
                for (int m : members) { fs.add(pool.submit(() -> { go.await(); return call("POST", "/loans", "{\"memberId\":" + m + ",\"bookId\":" + book + "}"); })); }
                Thread.sleep(300); go.countDown();
                Map<Integer, Integer> codes = new TreeMap<>();
                for (Future<Result> f : fs) { codes.merge(f.get().status(), 1, Integer::sum); }
                pool.shutdown();
                System.out.println("30 members borrow the ONLY copy of book " + book + " at the same time -> status counts " + codes);
                System.out.println("book after: " + json("GET", "/books?title=Race%20last%20copy%20" + run, null));
            }
            case "race-member-limit" -> {
                int n = 10;
                int member = idOf(json("POST", "/members", "{\"name\":\"Limit racer\",\"email\":\"limit" + run + "@example.com\",\"type\":\"STUDENT\"}"));
                int[] books = new int[n];
                for (int i = 0; i < n; i++) { books[i] = idOf(json("POST", "/books", "{\"title\":\"Limit book " + run + " " + i + "\",\"isbn\":\"LIM-" + run + "-" + i + "\",\"categoryId\":1,\"copies\":5}")); }
                CountDownLatch go = new CountDownLatch(1);
                ExecutorService pool = Executors.newFixedThreadPool(n);
                List<Future<Result>> fs = new ArrayList<>();
                for (int b : books) { fs.add(pool.submit(() -> { go.await(); return call("POST", "/loans", "{\"memberId\":" + member + ",\"bookId\":" + b + "}"); })); }
                Thread.sleep(300); go.countDown();
                Map<Integer, Integer> codes = new TreeMap<>();
                for (Future<Result> f : fs) { codes.merge(f.get().status(), 1, Integer::sum); }
                pool.shutdown();
                System.out.println("ONE student (limit 3) sends 10 borrow requests for 10 different books at the same time -> status counts " + codes);
                System.out.println("member id=" + member + "; the database is checked separately with SQL");
            }
            default -> System.out.println("unknown mode");
        }
        System.exit(0);
    }
}
