package com.stapimex.baobi.dao;

import com.stapimex.baobi.config.DatabaseConnection;
import com.stapimex.baobi.mapper.RowMapper;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class AbstractDao {

    @FunctionalInterface
    protected interface SqlCallback<R> {
        R execute(Connection conn) throws SQLException;
    }

    @FunctionalInterface
    protected interface SqlVoidCallback {
        void execute(Connection conn) throws SQLException;
    }

    // ==================== KẾT NỐI & THAM SỐ ====================

    protected Connection getConnection() throws SQLException {
        return DatabaseConnection.getConnection();
    }

    protected void setParameters(PreparedStatement stmt, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            int index = i + 1;
            Object val = params[i];

            if (val == null) {
                stmt.setNull(index, Types.NULL);
            } else if (val instanceof LocalDate ld) {
                stmt.setDate(index, Date.valueOf(ld));
            } else if (val instanceof LocalDateTime ldt) {
                stmt.setTimestamp(index, Timestamp.valueOf(ldt));
            } else if (val instanceof Enum<?> e) {
                stmt.setString(index, e.name());
            } else {
                stmt.setObject(index, val);
            }
        }
    }

    // ==================== TRUY VẤN (SELECT) ====================

    protected <T> List<T> queryList(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection conn = getConnection()) {
            return queryList(conn, sql, mapper, params);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn danh sách: " + e.getMessage(), e);
        }
    }

    protected <T> List<T> queryList(Connection conn, String sql, RowMapper<T> mapper, Object... params)
            throws SQLException {
        List<T> results = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            setParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapper.mapRow(rs));
                }
            }
        }
        return results;
    }

    protected <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection conn = getConnection()) {
            return queryOne(conn, sql, mapper, params);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn 1 bản ghi: " + e.getMessage(), e);
        }
    }

    protected <T> Optional<T> queryOne(Connection conn, String sql, RowMapper<T> mapper, Object... params)
            throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            setParameters(stmt, params);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.ofNullable(mapper.mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    protected long queryCount(String sql, Object... params) {
        return queryOne(sql, rs -> rs.getLong(1), params).orElse(0L);
    }

    // ==================== GHI DỮ LIỆU (INSERT / UPDATE / DELETE) ====================

    protected int executeUpdate(String sql, Object... params) {
        try (Connection conn = getConnection()) {
            return executeUpdate(conn, sql, params);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi cập nhật dữ liệu: " + e.getMessage(), e);
        }
    }

    protected int executeUpdate(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            setParameters(stmt, params);
            return stmt.executeUpdate();
        }
    }

    /**
     * Dùng cho INSERT vào bảng có AUTO_INCREMENT (vd: don_hang_hop_dong, danh_muc_vat_tu).
     * Trả về khóa chính vừa sinh, hoặc -1 nếu không có.
     */
    protected long executeInsertAndGetKey(String sql, Object... params) {
        try (Connection conn = getConnection()) {
            return executeInsertAndGetKey(conn, sql, params);
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi thêm mới dữ liệu: " + e.getMessage(), e);
        }
    }

    protected long executeInsertAndGetKey(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setParameters(stmt, params);
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
                return -1L;
            }
        }
    }

    /**
     * Chạy hàng loạt (batch) trong 1 transaction — tiện khi import Excel hoặc đồng bộ nhiều dòng.
     */
    protected int[] executeBatch(String sql, List<Object[]> paramsList) {
        return executeInTransaction(conn -> executeBatch(conn, sql, paramsList));
    }

    protected int[] executeBatch(Connection conn, String sql, List<Object[]> paramsList) throws SQLException {
        if (paramsList == null || paramsList.isEmpty()) {
            return new int[0];
        }
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (Object[] params : paramsList) {
                setParameters(stmt, params);
                stmt.addBatch();
            }
            return stmt.executeBatch();
        }
    }

    // ==================== STORED PROCEDURE ====================

    protected void callProcedure(String procedureSql, Object... params) {
        try (Connection conn = getConnection();
             CallableStatement stmt = conn.prepareCall(procedureSql)) {
            setParameters(stmt, params);
            stmt.execute();
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi gọi stored procedure: " + e.getMessage(), e);
        }
    }

    // ==================== TRANSACTION ====================

    protected <R> R executeInTransaction(SqlCallback<R> action) {
        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = getConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            R result = action.execute(conn);
            conn.commit();
            return result;
        } catch (Exception e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            if (e instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException("Lỗi giao dịch CSDL (đã rollback): " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                    conn.close();
                } catch (SQLException ignored) {
                    // Không che mất lỗi gốc khi đóng kết nối trả về HikariCP pool
                }
            }
        }
    }

    protected void runInTransaction(SqlVoidCallback action) {
        executeInTransaction(conn -> {
            action.execute(conn);
            return null;
        });
    }
}