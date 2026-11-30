package com.fixtrack.demo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Supporting viva demo showing plain JDBC underneath Spring Data JPA / Hibernate:
 * opening a Connection, running a PreparedStatement SELECT with ResultSet,
 * and controlling a manual transaction with setAutoCommit(false), commit(), and rollback().
 */
public class JdbcDemo {

    public static void main(String[] args) {
        String url = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/fixtrack");
        String user = System.getenv().getOrDefault("DB_USERNAME", "postgres");
        String pass = System.getenv().getOrDefault("DB_PASSWORD", "postgres");

        try (Connection conn = DriverManager.getConnection(url, user, pass)) {
            System.out.println("Connected via plain JDBC: " + conn.getMetaData().getDatabaseProductName());

            // 1. PreparedStatement SELECT with ResultSet loop
            String sql = "SELECT id, name, category, purchase_price FROM products ORDER BY id DESC LIMIT 5";
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    System.out.println("Product row -> id=" + rs.getLong("id")
                            + ", name=" + rs.getString("name")
                            + ", category=" + rs.getString("category")
                            + ", price=" + rs.getBigDecimal("purchase_price"));
                }
            }

            // 2. Manual transaction demo: setAutoCommit(false), commit / rollback
            conn.setAutoCommit(false);
            try (PreparedStatement check = conn.prepareStatement("SELECT COUNT(*) FROM products");
                 ResultSet rs = check.executeQuery()) {
                if (rs.next()) {
                    System.out.println("Total products inside manual tx: " + rs.getInt(1));
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            System.err.println("JDBC demo failed: " + ex.getMessage());
        }
    }
}
