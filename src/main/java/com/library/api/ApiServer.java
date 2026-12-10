package com.library.api;

import com.google.gson.JsonSyntaxException;
import com.library.api.dto.AddBookRequestDto;
import com.library.api.dto.BookResponseDto;
import com.library.api.dto.BorrowRequestDto;
import com.library.api.dto.ErrorResponseDto;
import com.library.api.dto.LoanResponseDto;
import com.library.api.dto.MemberResponseDto;
import com.library.api.dto.RegisterMemberRequestDto;
import com.library.domain.Book;
import com.library.exception.BookNotAvailableException;
import com.library.exception.BookNotFoundException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.InvalidInputException;
import com.library.exception.LibraryException;
import com.library.exception.LoanAlreadyReturnedException;
import com.library.exception.LoanNotFoundException;
import com.library.exception.MemberNotFoundException;
import com.library.service.BookService;
import com.library.service.BorrowService;
import com.library.service.MemberService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * REST API over the existing services, built on the JDK's own HttpServer (no web framework).
 * It is only a new "front door": all business rules stay in the service layer, exactly like ConsoleMenu.
 * Only service interfaces, domain and exception types are used here, never repository or JDBC classes.
 *
 * <pre>
 *   GET  /api/books[?title=kw]     200 list           POST /api/books            201 created
 *   GET  /api/members              200 list           POST /api/members          201 created
 *   POST /api/loans                201 created        POST /api/loans/{id}/return 200 returned
 *   GET  /api/loans/overdue        200 list
 * </pre>
 * Errors are JSON {"error": "..."}: 400 bad input, 404 not found, 409 business rule refused, 405 wrong method.
 *
 * <p>Security (see docs/SECURITY.md): every request needs the header {@code X-API-Key} (401 otherwise, compared in
 * constant time); the server listens on localhost only; request bodies are limited to {@link #MAX_BODY_BYTES}
 * (413) and must be JSON (415); text fields are length-limited to what the database columns can hold (400);
 * internal errors never reach the client; responses carry {@code nosniff} and {@code no-store} headers.
 */
public class ApiServer {
    static final String API_KEY_HEADER = "X-API-Key";
    static final int MIN_KEY_LENGTH = 16;
    static final int MAX_BODY_BYTES = 16 * 1024;
    /** Requests are handled by this many threads. The JDK default would handle them strictly one at a time. */
    static final int WORKER_THREADS = 16;

    private final byte[] apiKey;
    private final BookService bookService;
    private final MemberService memberService;
    private final BorrowService borrowService;
    private HttpServer server;
    private ExecutorService workers;

    /** @param apiKey secret every client must send in the X-API-Key header; at least 16 characters (fail secure). */
    public ApiServer(BookService bookService, MemberService memberService, BorrowService borrowService,
                     String apiKey) {
        if (apiKey == null || apiKey.length() < MIN_KEY_LENGTH) {
            throw new IllegalArgumentException("API key must be at least " + MIN_KEY_LENGTH + " characters");
        }
        this.apiKey = apiKey.getBytes(StandardCharsets.UTF_8);
        this.bookService = bookService;
        this.memberService = memberService;
        this.borrowService = borrowService;
    }

    /** Starts listening on localhost only (there is no authentication). Port 0 picks a free port. */
    public int start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        workers = Executors.newFixedThreadPool(WORKER_THREADS);
        server.setExecutor(workers);
        server.createContext("/api", this::handle);
        server.start();
        return server.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            workers.shutdownNow();
        }
    }

    private void handle(HttpExchange ex) throws IOException {
        try {
            if (!isAuthenticated(ex)) {
                throw new ApiRequestException(401, "Missing or invalid " + API_KEY_HEADER + " header");
            }
            route(ex);
        } catch (JsonSyntaxException | NumberFormatException e) {
            send(ex, 400, new ErrorResponseDto("Invalid request body or path"));
        } catch (ApiRequestException e) {
            send(ex, e.status, new ErrorResponseDto(e.getMessage()));
        } catch (LibraryException e) {
            int status = statusOf(e);
            if (status == 500) {
                e.printStackTrace(); // database problems: keep the cause in the server log
            }
            send(ex, status, new ErrorResponseDto(status == 500 ? "Internal server error" : e.getMessage()));
        } catch (RuntimeException e) {
            e.printStackTrace(); // real cause stays in the server log; the client gets no internals
            send(ex, 500, new ErrorResponseDto("Internal server error"));
        }
    }

    private void route(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String[] p = ex.getRequestURI().getPath().replaceFirst("^/api/?", "").split("/");
        String resource = p[0];

        if (resource.equals("books") && p.length == 1) {
            if (method.equals("GET")) {
                listBooks(ex);
            } else if (method.equals("POST")) {
                AddBookRequestDto r = body(ex, AddBookRequestDto.class);
                maxLength(r.title(), 255, "title");
                maxLength(r.isbn(), 20, "isbn");
                var book = bookService.addBook(r.title(), r.isbn(), required(r.categoryId(), "categoryId"),
                        required(r.copies(), "copies"));
                send(ex, 201, BookResponseDto.of(book));
            } else {
                throw new ApiRequestException(405, "Method not allowed");
            }
        } else if (resource.equals("members") && p.length == 1) {
            if (method.equals("GET")) {
                send(ex, 200, memberService.listAll().stream().map(MemberResponseDto::of).toList());
            } else if (method.equals("POST")) {
                RegisterMemberRequestDto r = body(ex, RegisterMemberRequestDto.class);
                maxLength(r.name(), 150, "name");
                maxLength(r.email(), 150, "email");
                maxLength(r.type(), 20, "type");
                send(ex, 201, MemberResponseDto.of(memberService.registerMember(r.name(), r.email(), r.type())));
            } else {
                throw new ApiRequestException(405, "Method not allowed");
            }
        } else if (resource.equals("loans") && p.length == 1 && method.equals("POST")) {
            BorrowRequestDto r = body(ex, BorrowRequestDto.class);
            var loan = borrowService.borrowBook(required(r.memberId(), "memberId"), required(r.bookId(), "bookId"));
            send(ex, 201, LoanResponseDto.of(loan));
        } else if (resource.equals("loans") && p.length == 2 && p[1].equals("overdue") && method.equals("GET")) {
            send(ex, 200, borrowService.listOverdueLoans().stream().map(LoanResponseDto::of).toList());
        } else if (resource.equals("loans") && p.length == 3 && p[2].equals("return") && method.equals("POST")) {
            send(ex, 200, LoanResponseDto.of(borrowService.returnBook(Integer.parseInt(p[1]))));
        } else if (isKnownResource(resource)) {
            throw new ApiRequestException(405, "Method not allowed");
        } else {
            throw new ApiRequestException(404, "No such endpoint: " + ex.getRequestURI().getPath());
        }
    }

    /** Constant-time comparison, so response time does not reveal how many leading characters were right. */
    private boolean isAuthenticated(HttpExchange ex) {
        String given = ex.getRequestHeaders().getFirst(API_KEY_HEADER);
        return given != null && MessageDigest.isEqual(apiKey, given.getBytes(StandardCharsets.UTF_8));
    }

    private void listBooks(HttpExchange ex) throws IOException {
        String title = queryParam(ex, "title");
        maxLength(title, 255, "title");
        List<Book> books = title == null ? bookService.listAll() : bookService.searchByTitle(title);
        send(ex, 200, books.stream().map(BookResponseDto::of).toList());
    }

    private static boolean isKnownResource(String r) {
        return r.equals("books") || r.equals("members") || r.equals("loans");
    }

    /** Maps a business error to an HTTP status. Rule refused by the domain is 409, bad input 400, missing 404. */
    static int statusOf(LibraryException e) {
        if (e instanceof InvalidInputException) {
            return 400;
        }
        if (e instanceof BookNotFoundException || e instanceof MemberNotFoundException
                || e instanceof LoanNotFoundException) {
            return 404;
        }
        if (e instanceof BookNotAvailableException || e instanceof BorrowLimitExceededException
                || e instanceof LoanAlreadyReturnedException) {
            return 409;
        }
        return 500; // DataAccessException and anything unexpected
    }

    private static <T> T body(HttpExchange ex, Class<T> type) throws IOException {
        String contentType = ex.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.toLowerCase().startsWith("application/json")) {
            throw new ApiRequestException(415, "Content-Type must be application/json");
        }
        byte[] raw = ex.getRequestBody().readNBytes(MAX_BODY_BYTES + 1); // never read more than the limit
        if (raw.length > MAX_BODY_BYTES) {
            throw new ApiRequestException(413, "Request body is larger than " + MAX_BODY_BYTES + " bytes");
        }
        String text = new String(raw, StandardCharsets.UTF_8);
        T value = text.isBlank() ? null : Json.GSON.fromJson(text, type);
        if (value == null) {
            throw new ApiRequestException(400, "Request body must be a JSON object");
        }
        return value;
    }

    private static void maxLength(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw new ApiRequestException(400, field + " must be at most " + max + " characters");
        }
    }

    private static int required(Integer value, String field) {
        if (value == null) {
            throw new ApiRequestException(400, field + " is required");
        }
        return value;
    }

    private static String queryParam(HttpExchange ex, String name) {
        String query = ex.getRequestURI().getRawQuery();
        if (query == null) {
            return null;
        }
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv[0].equals(name) && kv.length == 2) {
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static void send(HttpExchange ex, int status, Object payload) throws IOException {
        byte[] bytes = Json.GSON.toJson(payload).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    /** A request problem found by the API layer itself (bad body, wrong method, unknown path). */
    private static class ApiRequestException extends RuntimeException {
        final int status;

        ApiRequestException(int status, String message) {
            super(message);
            this.status = status;
        }
    }
}
