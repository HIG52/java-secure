package com.example.board.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

public class BoardDao {

    public ResultSet find(String id) throws Exception {
        Connection conn = DriverManager.getConnection("jdbc:oracle:thin:@db:1521:ORCL", "scott", "test1234");
        Statement stmt = conn.createStatement();
        return stmt.executeQuery("SELECT * FROM BOARD WHERE ID = '" + id + "'");
    }

    public ResultSet search(Connection conn, String keyword, String sort) throws Exception {
        String sql = "SELECT * FROM BOARD"
                + " WHERE TITLE LIKE '%"
                + keyword + "%'";
        StringBuilder sb = new StringBuilder(sql);
        sb.append(" ORDER BY ").append(sort);
        return conn.createStatement().executeQuery(sb.toString());
    }

    public void close(Connection conn) {
        try {
            conn.close();
        } catch (Exception e) {
        }
    }
}
