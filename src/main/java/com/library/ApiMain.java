package com.library;

import com.library.api.ApiServer;
import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.factory.FineStrategyFactory;
import com.library.factory.MemberFactory;
import com.library.repository.BookRepository;
import com.library.repository.LoanRepository;
import com.library.repository.MemberRepository;
import com.library.repository.jdbc.JdbcBookRepository;
import com.library.repository.jdbc.JdbcLoanRepository;
import com.library.repository.jdbc.JdbcMemberRepository;
import com.library.service.BookService;
import com.library.service.BorrowService;
import com.library.service.MemberService;
import com.library.service.impl.BookServiceImpl;
import com.library.service.impl.BorrowServiceImpl;
import com.library.service.impl.MemberServiceImpl;
import com.library.strategy.StudentFineStrategy;
import com.library.strategy.TeacherFineStrategy;
import com.library.util.DatabaseConnection;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;

/**
 * Second composition root: starts the REST API instead of the console menu.
 * The wiring mirrors Main on purpose; the services and repositories are exactly the same classes.
 * Run: LIBRARY_API_KEY=<at least 16 chars> mvn exec:java@api   (port 8080), or  mvn exec:java@api -Dexec.args=8089  for another port.
 */
public class ApiMain {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;

        // Load the driver here, in the main thread. Under "mvn exec:java" the HTTP handler threads cannot find it
        // through the automatic JDBC lookup ("No suitable driver"); the console Main does not have this problem.
        Class.forName("com.mysql.cj.jdbc.Driver");

        DatabaseConnection db = new DatabaseConnection();
        Clock clock = Clock.systemDefaultZone();

        MemberFactory memberFactory = new MemberFactory()
                .register("STUDENT", Student::new)
                .register("TEACHER", Teacher::new);
        FineStrategyFactory fineStrategies = new FineStrategyFactory()
                .register("STUDENT", new StudentFineStrategy())
                .register("TEACHER", new TeacherFineStrategy());

        BookRepository bookRepository = new JdbcBookRepository(db);
        MemberRepository memberRepository = new JdbcMemberRepository(db, memberFactory);
        LoanRepository loanRepository = new JdbcLoanRepository(db);

        BookService bookService = new BookServiceImpl(bookRepository);
        MemberService memberService = new MemberServiceImpl(memberRepository, memberFactory, clock);
        BorrowService borrowService = new BorrowServiceImpl(bookRepository, memberRepository, loanRepository,
                fineStrategies, clock);

        // The key comes from the environment, never from source code or git. Without one, a random key is made for this run.
        String apiKey = System.getenv("LIBRARY_API_KEY");
        boolean generated = apiKey == null || apiKey.isBlank();
        if (generated) {
            byte[] random = new byte[16];
            new SecureRandom().nextBytes(random);
            apiKey = HexFormat.of().formatHex(random);
        }

        int actualPort = new ApiServer(bookService, memberService, borrowService, apiKey).start(port);
        System.out.println("Library API listening on http://127.0.0.1:" + actualPort + "/api  (Ctrl+C to stop)");
        System.out.println(generated
                ? "No LIBRARY_API_KEY set. Key for this run only: " + apiKey + "   (send it as header X-API-Key)"
                : "Using the key from LIBRARY_API_KEY (send it as header X-API-Key).");
    }
}
