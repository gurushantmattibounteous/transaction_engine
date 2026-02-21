package com.trading.engine.repository;

import com.trading.engine.model.Trade;
import com.trading.engine.model.TradeStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TradeRepository {
    private static final Logger logger = LoggerFactory.getLogger(TradeRepository.class);
    private final DatabaseManager dbManager;

    public TradeRepository(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public void saveTrade(Trade trade) throws SQLException {
        String sql = "INSERT INTO trades (trade_id, account_id, symbol, quantity, price, side, " +
                "timestamp, status, error_message, processed_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, trade.getTradeId());
            pstmt.setLong(2, trade.getAccountId());
            pstmt.setString(3, trade.getSymbol());
            pstmt.setInt(4, trade.getQuantity());
            pstmt.setBigDecimal(5, trade.getPrice());
            pstmt.setString(6, trade.getSide());
            pstmt.setTimestamp(7, Timestamp.valueOf(trade.getTimestamp()));
            pstmt.setString(8, trade.getStatus().name());
            pstmt.setString(9, trade.getErrorMessage());
            pstmt.setTimestamp(10, trade.getProcessedAt() != null ?
                    Timestamp.valueOf(trade.getProcessedAt()) : null);

            pstmt.executeUpdate();
            logger.debug("Trade {} saved to database", trade.getTradeId());
        }
    }

    public void updateTradeStatus(Long tradeId, TradeStatus status, String errorMessage)
            throws SQLException {
        String sql = "UPDATE trades SET status = ?, error_message = ?, processed_at = ? " +
                "WHERE trade_id = ?";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, status.name());
            pstmt.setString(2, errorMessage);
            pstmt.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setLong(4, tradeId);

            pstmt.executeUpdate();
            logger.debug("Trade {} status updated to {}", tradeId, status);
        }
    }

    public List<Trade> getAllTrades() throws SQLException {
        List<Trade> trades = new ArrayList<>();
        String sql = "SELECT * FROM trades ORDER BY timestamp";

        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                trades.add(mapResultSetToTrade(rs));
            }
        }

        return trades;
    }

    public List<Trade> getTradesByAccount(Long accountId) throws SQLException {
        List<Trade> trades = new ArrayList<>();
        String sql = "SELECT * FROM trades WHERE account_id = ? ORDER BY timestamp";

        try (Connection conn = dbManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, accountId);
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                trades.add(mapResultSetToTrade(rs));
            }
        }

        return trades;
    }

    private Trade mapResultSetToTrade(ResultSet rs) throws SQLException {
        Trade trade = new Trade();
        trade.setTradeId(rs.getLong("trade_id"));
        trade.setAccountId(rs.getLong("account_id"));
        trade.setSymbol(rs.getString("symbol"));
        trade.setQuantity(rs.getInt("quantity"));
        trade.setPrice(rs.getBigDecimal("price"));
        trade.setSide(rs.getString("side"));
        trade.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
        trade.setStatus(TradeStatus.valueOf(rs.getString("status")));
        trade.setErrorMessage(rs.getString("error_message"));

        Timestamp processedAt = rs.getTimestamp("processed_at");
        if (processedAt != null) {
            trade.setProcessedAt(processedAt.toLocalDateTime());
        }

        return trade;
    }
}