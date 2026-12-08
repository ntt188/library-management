package com.library.repository.jdbc;

import com.library.domain.Member;
import com.library.exception.DataAccessException;
import com.library.exception.InvalidInputException;
import com.library.factory.MemberFactory;
import com.library.repository.MemberRepository;
import com.library.util.ConnectionProvider;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** MySQL implementation of MemberRepository using plain JDBC. */
public class JdbcMemberRepository implements MemberRepository {
    private static final String COLUMNS = "id, name, email, member_type, joined_date";

    private final ConnectionProvider db;
    private final MemberFactory memberFactory;

    public JdbcMemberRepository(ConnectionProvider db, MemberFactory memberFactory) {
        this.db = db;
        this.memberFactory = memberFactory;
    }

    @Override
    public Member save(Member member) {
        String sql = "INSERT INTO member (name, email, member_type, joined_date) VALUES (?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, member.getName());
            ps.setString(2, member.getEmail());
            ps.setString(3, member.getType());
            ps.setDate(4, Date.valueOf(member.getJoinedDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return create(keys.getInt(1), member.getName(), member.getEmail(),
                        member.getType(), member.getJoinedDate());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save member: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Member> findById(int id) {
        String sql = "SELECT " + COLUMNS + " FROM member WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot read member " + id, e);
        }
    }

    @Override
    public List<Member> findAll() {
        List<Member> members = new ArrayList<>();
        String sql = "SELECT " + COLUMNS + " FROM member ORDER BY id";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                members.add(map(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot read members", e);
        }
        return members;
    }

    @Override
    public boolean existsByEmail(String email) {
        String sql = "SELECT 1 FROM member WHERE email = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot check email", e);
        }
    }

    private Member map(ResultSet rs) throws SQLException {
        return create(rs.getInt("id"), rs.getString("name"), rs.getString("email"),
                rs.getString("member_type"), rs.getDate("joined_date").toLocalDate());
    }

    /** Builds the right Member subclass from the database value (via the factory). */
    private Member create(int id, String name, String email, String type, LocalDate joinedDate) {
        try {
            return memberFactory.create(id, name, email, type, joinedDate);
        } catch (InvalidInputException e) {
            throw new DataAccessException("Unknown member type in database: " + type, e);
        }
    }
}
