package com.library.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.factory.FineStrategyFactory;
import com.library.factory.MemberFactory;
import com.library.service.impl.BookServiceImpl;
import com.library.service.impl.BorrowServiceImpl;
import com.library.service.impl.MemberServiceImpl;
import com.library.strategy.StudentFineStrategy;
import com.library.strategy.TeacherFineStrategy;
import com.library.support.FakeRepositories.FakeBookRepository;
import com.library.support.FakeRepositories.FakeLoanRepository;
import com.library.support.FakeRepositories.FakeMemberRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Security behaviour of the REST API: authentication, input limits, hostile input, safe headers. */
class ApiSecurityTest {
    private static final String KEY = "correct-key-0123456789";
    private final HttpClient http = HttpClient.newHttpClient();
    private ApiServer api;
    private String base;

    @BeforeEach
    void setUp() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);
        FakeBookRepository books = new FakeBookRepository();
        FakeMemberRepository members = new FakeMemberRepository();
        MemberFactory mf = new MemberFactory().register("STUDENT", Student::new).register("TEACHER", Teacher::new);
        FineStrategyFactory fines = new FineStrategyFactory()
                .register("STUDENT", new StudentFineStrategy()).register("TEACHER", new TeacherFineStrategy());
        api = new ApiServer(new BookServiceImpl(books), new MemberServiceImpl(members, mf, clock),
                new BorrowServiceImpl(books, members, new FakeLoanRepository(books), fines, clock), KEY);
        base = "http://127.0.0.1:" + api.start(0) + "/api";
    }

    @AfterEach
    void tearDown() { api.stop(); }

    private HttpResponse<String> send(String method, String path, String key, String contentType, String body)
            throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path)).method(method,
                body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (key != null) { b.header("X-API-Key", key); }
        if (contentType != null) { b.header("Content-Type", contentType); }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return send("POST", path, KEY, "application/json", body);
    }

    // ---- authentication ----

    @Test
    void noKey_returns401() throws Exception {
        assertEquals(401, send("GET", "/books", null, null, null).statusCode());
    }

    @Test
    void wrongKey_returns401_evenWhenSameLengthOrOnlyLastCharDiffers() throws Exception {
        assertEquals(401, send("GET", "/books", "wrong", null, null).statusCode());
        assertEquals(401, send("GET", "/books", "correct-key-0123456780", null, null).statusCode());
        assertEquals(401, send("GET", "/books", "", null, null).statusCode());
    }

    @Test
    void correctKey_isAccepted() throws Exception {
        assertEquals(200, send("GET", "/books", KEY, null, null).statusCode());
    }

    @Test
    void everyEndpointRequiresTheKey_includingUnknownPaths() throws Exception {
        assertEquals(401, send("GET", "/members", null, null, null).statusCode());
        assertEquals(401, send("GET", "/loans/overdue", null, null, null).statusCode());
        assertEquals(401, send("POST", "/loans", null, "application/json", "{\"memberId\":1,\"bookId\":1}").statusCode());
        assertEquals(401, send("POST", "/loans/1/return", null, null, null).statusCode());
        assertEquals(401, send("GET", "/nothing", null, null, null).statusCode()); // no endpoint discovery without a key
    }

    @Test
    void unauthenticatedWrite_changesNothing() throws Exception {
        send("POST", "/books", null, "application/json", "{\"title\":\"X\",\"isbn\":\"1\",\"categoryId\":1,\"copies\":1}");
        assertEquals("[]", send("GET", "/books", KEY, null, null).body());
    }

    @Test
    void missingAndWrongKeyGiveTheSameAnswer_soNothingLeaks() throws Exception {
        assertEquals(send("GET", "/books", null, null, null).body(), send("GET", "/books", "nope", null, null).body());
    }

    @Test
    void serverRefusesToStartWithoutAStrongKey() {
        assertThrows(IllegalArgumentException.class, () -> new ApiServer(null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new ApiServer(null, null, null, ""));
        assertThrows(IllegalArgumentException.class, () -> new ApiServer(null, null, null, "short"));
    }

    // ---- input limits ----

    @Test
    void bodyOverLimit_returns413() throws Exception {
        String big = "{\"title\":\"" + "a".repeat(ApiServer.MAX_BODY_BYTES) + "\"}";
        assertEquals(413, post("/books", big).statusCode());
    }

    @Test
    void notJson_contentType_returns415() throws Exception {
        String body = "{\"name\":\"An\",\"email\":\"a@x.com\",\"type\":\"STUDENT\"}";
        assertEquals(415, send("POST", "/members", KEY, "text/plain", body).statusCode());
        assertEquals(415, send("POST", "/members", KEY, null, body).statusCode());
    }

    @Test
    void tooLongFields_return400_insteadOfReachingTheDatabase() throws Exception {
        assertEquals(400, post("/books", "{\"title\":\"" + "a".repeat(256) + "\",\"isbn\":\"1\",\"categoryId\":1,\"copies\":1}").statusCode());
        assertEquals(400, post("/books", "{\"title\":\"t\",\"isbn\":\"" + "1".repeat(21) + "\",\"categoryId\":1,\"copies\":1}").statusCode());
        assertEquals(400, post("/members", "{\"name\":\"" + "n".repeat(151) + "\",\"email\":\"a@x.com\",\"type\":\"STUDENT\"}").statusCode());
        assertEquals(400, post("/members", "{\"name\":\"n\",\"email\":\"" + "e".repeat(151) + "@x.com\",\"type\":\"STUDENT\"}").statusCode());
        assertEquals(400, send("GET", "/books?title=" + "a".repeat(256), KEY, null, null).statusCode());
    }

    @Test
    void fieldsAtTheExactLimit_areStillAccepted() throws Exception {
        assertEquals(201, post("/books", "{\"title\":\"" + "a".repeat(255) + "\",\"isbn\":\"" + "1".repeat(20) + "\",\"categoryId\":1,\"copies\":1}").statusCode());
    }

    // ---- hostile input is treated as plain data ----

    @Test
    void sqlInjectionText_isJustTextToTheApi() throws Exception {
        assertEquals(200, send("GET", "/books?title=%27%20OR%20%271%27%3D%271", KEY, null, null).statusCode());
        assertEquals("[]", send("GET", "/books?title=%27%20OR%20%271%27%3D%271", KEY, null, null).body());
        assertEquals(201, post("/books", "{\"title\":\"x'); DROP TABLE book;--\",\"isbn\":\"1\",\"categoryId\":1,\"copies\":1}").statusCode());
        assertEquals(1, send("GET", "/books", KEY, null, null).body().split("\"id\"").length - 1);
    }

    @Test
    void htmlInInput_isNeverReturnedAsRawHtml() throws Exception {
        HttpResponse<String> r = post("/members", "{\"name\":\"<script>alert(1)</script>\",\"email\":\"x@y.com\",\"type\":\"STUDENT\"}");
        assertEquals(201, r.statusCode());
        assertFalse(r.body().contains("<script>"));
        assertTrue(r.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
    }

    // ---- safe headers and error bodies ----

    @Test
    void responsesCarrySafeHeaders_onSuccessAndOnError() throws Exception {
        for (HttpResponse<String> r : new HttpResponse[] {send("GET", "/books", KEY, null, null), send("GET", "/books", null, null, null)}) {
            assertEquals("nosniff", r.headers().firstValue("X-Content-Type-Options").orElse(""));
            assertEquals("no-store", r.headers().firstValue("Cache-Control").orElse(""));
        }
    }

    @Test
    void errorBodies_neverContainStackTracesOrJavaClassNames() throws Exception {
        for (String body : new String[] {"{broken", "{}", "[]"}) {
            String text = post("/members", body).body();
            assertFalse(text.contains("Exception"));
            assertFalse(text.contains("com.library"));
            assertFalse(text.contains("\tat "));
        }
    }
}
