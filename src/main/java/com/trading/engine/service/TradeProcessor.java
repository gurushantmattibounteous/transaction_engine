package com.trading.engine.service;

import com.trading.engine.model.Position;
import com.trading.engine.model.Trade;
import com.trading.engine.model.TradeStatus;
import com.trading.engine.repository.TradeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;

public class TradeProcessor {
    private static final Logger logger = LoggerFactory.getLogger(TradeProcessor.class);
    private static final int THREAD_POOL_SIZE = 10;

    private final TradeRepository tradeRepository;
    private final PortfolioManager portfolioManager;
    private final ValidationService validationService;
    private final ExecutorService executorService;

    public TradeProcessor(TradeRepository tradeRepository,
                          PortfolioManager portfolioManager,
                          ValidationService validationService) {
        this.tradeRepository = tradeRepository;
        this.portfolioManager = portfolioManager;
        this.validationService = validationService;
        this.executorService = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
    }

    public void processTradesAsync(List<Trade> trades) {
        logger.info("Starting async processing of {} trades", trades.size());

        List<CompletableFuture<Void>> futures = trades.stream()
                .map(trade -> CompletableFuture.runAsync(() -> processTrade(trade), executorService))
                .toList();

        // Wait for all trades to complete
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        logger.info("Completed processing all {} trades", trades.size());
    }

    private void processTrade(Trade trade) {
        try {
            logger.debug("Processing trade: {}", trade.getTradeId());

            // Get current position for validation
            Position currentPosition = portfolioManager.getPosition(
                    trade.getAccountId(), trade.getSymbol());

            // Validate trade
            if (!validationService.validateTrade(trade, currentPosition)) {
                String errorMsg = validationService.getValidationErrorMessage(trade, currentPosition);
                trade.setStatus(TradeStatus.FAILED);
                trade.setErrorMessage(errorMsg);
                trade.setProcessedAt(LocalDateTime.now());
                tradeRepository.saveTrade(trade);
                logger.warn("Trade {} validation failed: {}", trade.getTradeId(), errorMsg);
                return;
            }

            // Update status to validated
            trade.setStatus(TradeStatus.VALIDATED);

            // Update portfolio (thread-safe)
            portfolioManager.updatePosition(trade);

            // Update status to processed
            trade.setStatus(TradeStatus.PROCESSED);
            trade.setProcessedAt(LocalDateTime.now());
            tradeRepository.saveTrade(trade);

            logger.info("Successfully processed trade: {}", trade.getTradeId());

        } catch (Exception e) {
            logger.error("Error processing trade {}: {}", trade.getTradeId(), e.getMessage(), e);
            try {
                trade.setStatus(TradeStatus.FAILED);
                trade.setErrorMessage("Processing error: " + e.getMessage());
                trade.setProcessedAt(LocalDateTime.now());
                tradeRepository.saveTrade(trade);
            } catch (SQLException ex) {
                logger.error("Failed to save error status for trade {}", trade.getTradeId(), ex);
            }
        }
    }

    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}