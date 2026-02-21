package com.trading.engine;

import com.trading.engine.model.Trade;
import com.trading.engine.model.TradeStatus;
import com.trading.engine.repository.DatabaseManager;
import com.trading.engine.repository.TradeRepository;
import com.trading.engine.service.PortfolioManager;
import com.trading.engine.service.TradeProcessor;
import com.trading.engine.service.ValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TradeProcessorTest {
    private TradeProcessor tradeProcessor;
    private PortfolioManager portfolioManager;

    @BeforeEach
    void setUp() {
        DatabaseManager dbManager = DatabaseManager.getInstance();
        TradeRepository tradeRepository = new TradeRepository(dbManager);
        portfolioManager = new PortfolioManager();
        ValidationService validationService = new ValidationService();
        tradeProcessor = new TradeProcessor(tradeRepository, portfolioManager, validationService);
    }

    @Test
    void testBuyTrade() {
        Trade trade = new Trade(1L, 1001L, "AAPL", 50,
                new BigDecimal("150.00"), "BUY", LocalDateTime.now());

        tradeProcessor.processTradesAsync(List.of(trade));

        assertEquals(TradeStatus.PROCESSED, trade.getStatus());
        assertEquals(50, portfolioManager.getPosition(1001L, "AAPL").getQuantity());
    }

    @Test
    void testSellWithoutPosition() {
        Trade trade = new Trade(2L, 1002L, "GOOGL", 10,
                new BigDecimal("2800.00"), "SELL", LocalDateTime.now());

        tradeProcessor.processTradesAsync(List.of(trade));

        assertEquals(TradeStatus.FAILED, trade.getStatus());
    }
}