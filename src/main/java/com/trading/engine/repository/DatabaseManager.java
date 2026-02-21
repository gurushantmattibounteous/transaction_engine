package com.trading.engine.repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public class DatabaseManager {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);

    private static final String DB_URL =
            "jdbc:h2:mem:trading_db;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";

    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "";

    private static DatabaseManager instance;

    private DatabaseManager() {
        initializeDatabase();
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private void initializeDatabase() {
        try (Connection connection =
                     DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {

            executeSchema(connection);
            logger.info("Database initialized successfully");

        } catch (SQLException e) {
            logger.error("Failed to initialize database", e);
            throw new RuntimeException("Database initialization failed", e);
        }
    }

    private void executeSchema(Connection connection) {
        try (InputStream is =
                     getClass().getClassLoader().getResourceAsStream("schema.sql");
             Statement stmt = connection.createStatement()) {

            if (is == null) {
                throw new RuntimeException("schema.sql not found in resources");
            }

            String schema = new BufferedReader(new InputStreamReader(is))
                    .lines()
                    .collect(Collectors.joining("\n"));

            stmt.execute(schema);
            logger.info("Database schema created successfully");

        } catch (Exception e) {
            logger.error("Failed to execute schema", e);
            throw new RuntimeException("Schema execution failed", e);
        }
    }

    // Always return a NEW connection (thread-safe)
    public Connection getConnection() {
        try {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
        } catch (SQLException e) {
            logger.error("Failed to get database connection", e);
            throw new RuntimeException("Cannot get database connection", e);
        }
    }
}