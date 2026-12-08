import com.library.domain.Member;
import com.library.factory.FineStrategyFactory;
import com.library.factory.MemberFactory;
import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.strategy.FineStrategy;
import com.library.strategy.PerDayFineStrategy;
import com.library.strategy.StudentFineStrategy;
import com.library.strategy.TeacherFineStrategy;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Proof for Task 05 (not part of src/): adds a NEW member type (VISITOR) and a NEW fine rule
 * without editing any existing class under src/main/java. Compiled against target/classes.
 */
public class OcpProof {
    /** New member type: lives only in this file. */
    static class Visitor extends Member {
        Visitor(int id, String name, String email, LocalDate joined) { super(id, name, email, joined); }
        @Override public String getType() { return "VISITOR"; }
        @Override public int getMaxBooks() { return 1; }
        @Override public int getLoanDays() { return 7; }
    }

    public static void main(String[] args) {
        FineStrategyFactory fines = new FineStrategyFactory()
                .register("STUDENT", new StudentFineStrategy())
                .register("TEACHER", new TeacherFineStrategy());
        MemberFactory members = new MemberFactory()
                .register("STUDENT", Student::new)
                .register("TEACHER", Teacher::new);

        System.out.println("== Existing rules, 14 days overdue ==");
        for (String t : new String[] {"STUDENT", "TEACHER"}) {
            System.out.println(t + " -> " + fines.forMemberType(t).calculate(14) + " VND");
        }

        System.out.println("== Add VISITOR: only new code, no existing class edited ==");
        fines.register("VISITOR", new PerDayFineStrategy(new BigDecimal("2000")));
        members.register("VISITOR", Visitor::new);
        Member v = members.create(99, "Guest", "guest@example.com", "visitor", LocalDate.of(2026, 12, 8));
        FineStrategy s = fines.forMemberType(v.getType());
        System.out.println(v);
        System.out.println("VISITOR 14 days overdue -> " + s.calculate(14) + " VND");
        System.out.println("0 days overdue -> " + s.calculate(0) + " VND");

        System.out.println("== Unknown type is rejected ==");
        try {
            members.create(1, "X", "x@example.com", "ALIEN", LocalDate.now());
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}
