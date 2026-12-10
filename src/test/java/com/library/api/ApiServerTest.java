package com.library.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.library.domain.Book;
import com.library.domain.Loan;
import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.factory.FineStrategyFactory;
import com.library.factory.MemberFactory;
import com.library.service.BookService;
import com.library.service.impl.BookServiceImpl;
import com.library.service.impl.BorrowServiceImpl;
import com.library.service.impl.MemberServiceImpl;
import com.library.strategy.StudentFineStrategy;
import com.library.strategy.TeacherFineStrategy;
import com.library.support.FakeRepositories.FakeBookRepository;
import com.library.support.FakeRepositories.FakeLoanRepository;
import com.library.support.FakeRepositories.FakeMemberRepository;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Real HTTP calls against a real ApiServer on a free local port.
 * Only the repositories are fakes, so MySQL is not needed and the whole service layer is really exercised.
 */
class ApiServerTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);
    static final String KEY = "test-key-0123456789";
    private final HttpClient http = HttpClient.newHttpClient();

    private FakeBookRepository books;
    private FakeLoanRepository loans;
    private ApiServer api;
    private String base;

    private record Resp(int status, String body, String contentType) {
        JsonElement json() { return JsonParser.parseString(body); }
    }

    @BeforeEach
    void setUp() throws IOException {
        books = new FakeBookRepository();
        FakeMemberRepository members = new FakeMemberRepository();
        loans = new FakeLoanRepository(books);
        MemberFactory memberFactory = new MemberFactory().register("STUDENT", Student::new).register("TEACHER", Teacher::new);
        FineStrategyFactory fines = new FineStrategyFactory()
                .register("STUDENT", new StudentFineStrategy()).register("TEACHER", new TeacherFineStrategy());
        api = new ApiServer(new BookServiceImpl(books), new MemberServiceImpl(members, memberFactory, clock),
                new BorrowServiceImpl(books, members, loans, fines, clock), KEY);
        base = "http://127.0.0.1:" + api.start(0) + "/api";
    }

    @AfterEach
    void tearDown() { api.stop(); }

    private Resp call(String method, String path, String body) throws Exception {
        HttpRequest.BodyPublisher pub = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(base + path)).method(method, pub)
                .header("X-API-Key", KEY).header("Content-Type", "application/json").build(),
                HttpResponse.BodyHandlers.ofString());
        return new Resp(r.statusCode(), r.body(), r.headers().firstValue("Content-Type").orElse(""));
    }

    private int newStudent() throws Exception {
        return call("POST", "/members", "{\"name\":\"An\",\"email\":\"an" + System.nanoTime() + "@x.com\",\"type\":\"STUDENT\"}")
                .json().getAsJsonObject().get("id").getAsInt();
    }

    private int newBook(String title, int copies) throws Exception {
        return call("POST", "/books", "{\"title\":\"" + title + "\",\"isbn\":\"ISBN" + System.nanoTime()
                + "\",\"categoryId\":1,\"copies\":" + copies + "}").json().getAsJsonObject().get("id").getAsInt();
    }

    // ---- members ----

    @Test
    void postMember_student_returns201WithRulesAndJoinedDate() throws Exception {
        Resp r = call("POST", "/members", "{\"name\":\"An\",\"email\":\"an@x.com\",\"type\":\"student\"}");
        assertEquals(201, r.status());
        assertTrue(r.contentType().startsWith("application/json"));
        var o = r.json().getAsJsonObject();
        assertEquals("STUDENT", o.get("type").getAsString());
        assertEquals(3, o.get("maxBooks").getAsInt());
        assertEquals(14, o.get("loanDays").getAsInt());
        assertEquals("2026-12-08", o.get("joinedDate").getAsString());
    }

    @Test
    void postMember_unknownType_returns400() throws Exception {
        Resp r = call("POST", "/members", "{\"name\":\"An\",\"email\":\"an@x.com\",\"type\":\"VISITOR\"}");
        assertEquals(400, r.status());
        assertTrue(r.json().getAsJsonObject().get("error").getAsString().contains("STUDENT"));
    }

    @Test
    void postMember_duplicateEmail_returns400() throws Exception {
        String body = "{\"name\":\"An\",\"email\":\"dup@x.com\",\"type\":\"STUDENT\"}";
        assertEquals(201, call("POST", "/members", body).status());
        assertEquals(400, call("POST", "/members", body).status());
    }

    @Test
    void getMembers_listsRegisteredMembers() throws Exception {
        newStudent();
        newStudent();
        JsonArray list = call("GET", "/members", null).json().getAsJsonArray();
        assertEquals(2, list.size());
    }

    // ---- books ----

    @Test
    void postBook_returns201_andDuplicateIsbnReturns400() throws Exception {
        String body = "{\"title\":\"Clean Code\",\"isbn\":\"111\",\"categoryId\":1,\"copies\":2}";
        Resp ok = call("POST", "/books", body);
        assertEquals(201, ok.status());
        assertEquals(2, ok.json().getAsJsonObject().get("availableCopies").getAsInt());
        assertEquals(400, call("POST", "/books", body).status());
    }

    @Test
    void postBook_missingCopies_returns400() throws Exception {
        Resp r = call("POST", "/books", "{\"title\":\"X\",\"isbn\":\"1\",\"categoryId\":1}");
        assertEquals(400, r.status());
        assertTrue(r.body().contains("copies is required"));
    }

    @Test
    void getBooks_canFilterByTitle() throws Exception {
        newBook("Java Basics", 1);
        newBook("Python Basics", 1);
        assertEquals(2, call("GET", "/books", null).json().getAsJsonArray().size());
        JsonArray found = call("GET", "/books?title=java", null).json().getAsJsonArray();
        assertEquals(1, found.size());
        assertEquals("Java Basics", found.get(0).getAsJsonObject().get("title").getAsString());
    }

    // ---- borrow ----

    @Test
    void postLoan_returns201_dueIn14Days_andStockDrops() throws Exception {
        int m = newStudent();
        int b = newBook("Book", 2);
        Resp r = call("POST", "/loans", "{\"memberId\":" + m + ",\"bookId\":" + b + "}");
        assertEquals(201, r.status());
        var o = r.json().getAsJsonObject();
        assertEquals("2026-12-08", o.get("borrowDate").getAsString());
        assertEquals("2026-12-22", o.get("dueDate").getAsString());
        assertEquals(1, books.findById(b).orElseThrow().getAvailableCopies());
    }

    @Test
    void postLoan_fourthBookForStudent_returns409() throws Exception {
        int m = newStudent();
        for (int i = 0; i < 3; i++) {
            assertEquals(201, call("POST", "/loans", "{\"memberId\":" + m + ",\"bookId\":" + newBook("B" + i, 1) + "}").status());
        }
        Resp r = call("POST", "/loans", "{\"memberId\":" + m + ",\"bookId\":" + newBook("B4", 1) + "}");
        assertEquals(409, r.status());
        assertTrue(r.body().contains("limit for STUDENT is 3"));
    }

    @Test
    void postLoan_noCopyLeft_returns409() throws Exception {
        int b = newBook("Single", 1);
        assertEquals(201, call("POST", "/loans", "{\"memberId\":" + newStudent() + ",\"bookId\":" + b + "}").status());
        assertEquals(409, call("POST", "/loans", "{\"memberId\":" + newStudent() + ",\"bookId\":" + b + "}").status());
    }

    @Test
    void postLoan_unknownMemberOrBook_returns404() throws Exception {
        int b = newBook("Book", 1);
        assertEquals(404, call("POST", "/loans", "{\"memberId\":999,\"bookId\":" + b + "}").status());
        assertEquals(404, call("POST", "/loans", "{\"memberId\":" + newStudent() + ",\"bookId\":999}").status());
    }

    @Test
    void postLoan_missingFields_returns400() throws Exception {
        assertEquals(400, call("POST", "/loans", "{\"bookId\":1}").status());
        assertEquals(400, call("POST", "/loans", "{}").status());
    }

    // ---- return ----

    @Test
    void returnLoan_onTime_returns200WithZeroFine_thenSecondReturnIs409() throws Exception {
        int m = newStudent();
        int b = newBook("Book", 1);
        int loanId = call("POST", "/loans", "{\"memberId\":" + m + ",\"bookId\":" + b + "}")
                .json().getAsJsonObject().get("id").getAsInt();
        Resp r = call("POST", "/loans/" + loanId + "/return", null);
        assertEquals(200, r.status());
        assertEquals("2026-12-08", r.json().getAsJsonObject().get("returnDate").getAsString());
        assertEquals(0, r.json().getAsJsonObject().get("fineAmount").getAsBigDecimal().signum());
        assertEquals(1, books.findById(b).orElseThrow().getAvailableCopies());
        assertEquals(409, call("POST", "/loans/" + loanId + "/return", null).status());
    }

    @Test
    void returnLoan_14DaysLate_chargesStudent14000_andShowsInOverdueList() throws Exception {
        int m = newStudent();
        int b = newBook("Late", 1);
        books.setAvailable(b, 0);
        loans.add(new Loan(50, b, m, TODAY.minusDays(28), TODAY.minusDays(14)));

        JsonArray overdue = call("GET", "/loans/overdue", null).json().getAsJsonArray();
        assertEquals(1, overdue.size());
        assertEquals(50, overdue.get(0).getAsJsonObject().get("id").getAsInt());

        Resp r = call("POST", "/loans/50/return", null);
        assertEquals(200, r.status());
        assertEquals(0, new java.math.BigDecimal("14000").compareTo(
                r.json().getAsJsonObject().get("fineAmount").getAsBigDecimal()));
        assertEquals(0, call("GET", "/loans/overdue", null).json().getAsJsonArray().size());
    }

    @Test
    void returnLoan_unknownId_returns404_nonNumericId_returns400() throws Exception {
        assertEquals(404, call("POST", "/loans/999/return", null).status());
        assertEquals(400, call("POST", "/loans/abc/return", null).status());
    }

    // ---- request problems and routing ----

    @Test
    void malformedJson_returns400() throws Exception {
        assertEquals(400, call("POST", "/members", "{not json").status());
        assertEquals(400, call("POST", "/members", "").status());
        assertEquals(400, call("POST", "/books", "{\"title\":\"x\",\"isbn\":\"1\",\"categoryId\":1,\"copies\":\"many\"}").status());
    }

    @Test
    void unknownPath_returns404_wrongMethod_returns405() throws Exception {
        assertEquals(404, call("GET", "/nothing", null).status());
        assertEquals(405, call("DELETE", "/books", null).status());
        assertEquals(405, call("GET", "/loans", null).status());
        assertEquals(405, call("GET", "/loans/1/return", null).status());
    }

    @Test
    void errorBodyIsJsonWithErrorField() throws Exception {
        Resp r = call("GET", "/nothing", null);
        assertTrue(r.contentType().startsWith("application/json"));
        assertTrue(r.json().getAsJsonObject().has("error"));
    }

    @Test
    void unexpectedFailure_returns500_withoutLeakingInternals() throws Exception {
        BookService broken = new BookService() {
            @Override public Book addBook(String t, String i, int c, int n) { throw new IllegalStateException("secret SQL detail"); }
            @Override public java.util.List<Book> searchByTitle(String k) { throw new IllegalStateException("secret SQL detail"); }
            @Override public java.util.List<Book> listAll() { throw new IllegalStateException("secret SQL detail"); }
        };
        ApiServer failing = new ApiServer(broken, null, null, KEY);
        int port = failing.start(0);
        try {
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/books")).header("X-API-Key", KEY).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(500, r.statusCode());
            assertFalse(r.body().contains("secret"));
            assertTrue(r.body().contains("Internal server error"));
        } finally {
            failing.stop();
        }
    }
}
