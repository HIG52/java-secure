package com.example.board.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sql.DataSource;

public class BoardDao {

    private static final Logger LOG = Logger.getLogger(BoardDao.class.getName());

    private final DataSource dataSource;

    public BoardDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public ResultSet find(String id) throws SQLException {
        Connection conn = dataSource.getConnection();
        PreparedStatement ps = conn.prepareStatement("SELECT * FROM BOARD WHERE ID = ?");
        ps.setString(1, id);
        return ps.executeQuery();
    }

    public void close(Connection conn) {
        try {
            conn.close();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "connection close failed", e);
        }
    }
}
