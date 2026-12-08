# Design Patterns (Task 05)

Paths relative to `src/main/java/com/library/`. Evidence: `evidence/task-05/`.

| Pattern | Problem in Task 04 code | Solution | Where |
|---|---|---|---|
| **Strategy** | Fine was one hard-coded constant (`FINE_PER_DAY = 1000`) in `BorrowServiceImpl`; every member paid the same and a new rule meant editing the service. | `FineStrategy` interface (`calculate(daysOverdue)`); one class per rule: `StudentFineStrategy` (1000 VND/day), `TeacherFineStrategy` (500 VND/day), both reuse `PerDayFineStrategy`. | `strategy/`; used in `service/impl/BorrowServiceImpl.java` `returnBook` |
| **Factory** (registry style) | Two copies of `switch (type)` that create `Student`/`Teacher`: `MemberServiceImpl` and `JdbcMemberRepository`. | `MemberFactory.create(...)` builds a Member from a type name; `FineStrategyFactory.forMemberType(...)` returns the strategy. Types are added with `register(...)`, no `switch`. | `factory/`; wired in `Main.java` |

## Business rule changed on purpose
Teacher fine is now **500 VND/day** (student stays 1000). Before Task 05 every member paid 1000. This is the "fine by member type" requirement; the rate is my choice and can be changed in `TeacherFineStrategy`. Student behaviour is unchanged.

## Not used: Builder
`Book`, `Member`, `Loan` have 4–6 fields and one natural constructor, so Builder would add code without solving a problem. Skipped on purpose.

## Open/Closed result
Adding a member type + fine rule = write a new `Member` subclass, a new `FineStrategy`, and add two `register(...)` lines in `Main` (the composition root). No `switch`, service or repository is edited. Proof: `evidence/task-05/ocp-proof/OcpProof.java` adds a `VISITOR` type with no change to existing classes.

## Honest limits
- A new member type must also be added to the DB `ENUM member_type` (`database/schema.sql`) to be stored; the proof is in memory only.
- The registry in `Main` is still a place that changes when types are added (unavoidable for any composition root).
- Teacher rate 500 VND/day was checked by `OcpProof` (14 days → 7000.00), not by an end-to-end demo with a late teacher loan. Automated tests come in Task 06.
