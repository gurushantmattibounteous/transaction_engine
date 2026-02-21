package com.trading.engine.util;

import com.trading.engine.model.Account;
import com.trading.engine.model.Position;
import com.trading.engine.model.Trade;
import com.trading.engine.model.TradeStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class ReportGenerator {
    private static final Logger logger = LoggerFactory.getLogger(ReportGenerator.class);

    public void generateSummaryReport(List<Trade> trades,
                                      ConcurrentHashMap<Long, Account> accounts) {
        logger.info("\n" + "=".repeat(80));
        logger.info("TRADING ENGINE SUMMARY REPORT");
        logger.info("=".repeat(80));

        // Trade Statistics
        generateTradeStatistics(trades);

        // Account Summary
        generateAccountSummary(accounts);

        // Symbol Summary
        generateSymbolSummary(trades);

        logger.info("=".repeat(80) + "\n");
    }

    private void generateTradeStatistics(List<Trade> trades) {
        long totalTrades = trades.size();
        long processedTrades = trades.stream()
                .filter(t -> t.getStatus() == TradeStatus.PROCESSED)
                .count();
        long failedTrades = trades.stream()
                .filter(t -> t.getStatus() == TradeStatus.FAILED)
                .count();

        BigDecimal totalVolume = trades.stream()
                .filter(t -> t.getStatus() == TradeStatus.PROCESSED)
                .map(t -> t.getPrice().multiply(BigDecimal.valueOf(t.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        logger.info("\nTRADE STATISTICS:");
        logger.info("  Total Trades: {}", totalTrades);
        logger.info("  Processed: {} ({} %)", processedTrades,
                totalTrades > 0 ? (processedTrades * 100 / totalTrades) : 0);
        logger.info("  Failed: {} ({} %)", failedTrades,
                totalTrades > 0 ? (failedTrades * 100 / totalTrades) : 0);
        logger.info("  Total Volume: ${}", totalVolume);
    }

    private void generateAccountSummary(ConcurrentHashMap<Long, Account> accounts) {
        logger.info("\nACCOUNT SUMMARY:");
        logger.info("  Total Accounts: {}", accounts.size());

        accounts.forEach((accountId, account) -> {
            int totalPositions = account.getPositions().size();
            BigDecimal totalValue = account.getPositions().values().stream()
                    .map(p -> p.getAvgPrice().multiply(BigDecimal.valueOf(p.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            logger.info("    Account {}: {} positions, Total Value: ${}",
                    accountId, totalPositions, totalValue);
        });
    }

    private void generateSymbolSummary(List<Trade> trades) {
        Map<String, Long> tradesBySymbol = trades.stream()
                .filter(t -> t.getStatus() == TradeStatus.PROCESSED)
                .collect(Collectors.groupingBy(Trade::getSymbol, Collectors.counting()));

        Map<String, Integer> volumeBySymbol = trades.stream()
                .filter(t -> t.getStatus() == TradeStatus.PROCESSED)
                .collect(Collectors.groupingBy(
                        Trade::getSymbol,
                        Collectors.summingInt(Trade::getQuantity)
                ));

        logger.info("\nSYMBOL SUMMARY (Top 10):");
        tradesBySymbol.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .forEach(entry -> {
                    String symbol = entry.getKey();
                    long count = entry.getValue();
                    int volume = volumeBySymbol.getOrDefault(symbol, 0);
                    logger.info("  {}: {} trades, {} shares", symbol, count, volume);
                });
    }

    public void generateDetailedPositionReport(ConcurrentHashMap<Long, Account> accounts) {
        logger.info("\n" + "=".repeat(80));
        logger.info("DETAILED POSITION REPORT");
        logger.info("=".repeat(80));

        accounts.forEach((accountId, account) -> {
            logger.info("\nAccount: {}", accountId);
            if (account.getPositions().isEmpty()) {
                logger.info("  No positions");
            } else {
                account.getPositions().forEach((symbol, position) -> {
                    BigDecimal value = position.getAvgPrice()
                            .multiply(BigDecimal.valueOf(position.getQuantity()));
                    logger.info("  {} - Qty: {}, Avg Price: ${}, Value: ${}",
                            symbol, position.getQuantity(), position.getAvgPrice(), value);
                });
            }
        });

        logger.info("=".repeat(80) + "\n");
    }
}