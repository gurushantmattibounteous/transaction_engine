package com.trading.engine;

import com.trading.engine.model.Trade;
import com.trading.engine.repository.DatabaseManager;
import com.trading.engine.repository.TradeRepository;
import com.trading.engine.service.PortfolioManager;
import com.trading.engine.service.TradeProcessor;
import com.trading.engine.service.ValidationService;
import com.trading.engine.util.ReportGenerator;
import com.trading.engine.util.TradeFileLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class TradingEngineMain {
    private static final Logger logger = LoggerFactory.getLogger(TradingEngineMain.class);

    public static void main(String[] args) {
        logger.info("Starting Trading Transaction Processing Engine...");

        // Initialize components
        DatabaseManager dbManager = DatabaseManager.getInstance();
        TradeRepository tradeRepository = new TradeRepository(dbManager);
        PortfolioManager portfolioManager = new PortfolioManager();
        ValidationService validationService = new ValidationService();
        TradeProcessor tradeProcessor = new TradeProcessor(
                tradeRepository, portfolioManager, validationService);
        TradeFileLoader fileLoader = new TradeFileLoader();
        ReportGenerator reportGenerator = new ReportGenerator();

        try {
            // 1. Load trades from file
            String filePath = args.length > 0 ? args[0] : "trades-1.csv";
            logger.info("Loading trades from: {}", filePath);
            List<Trade> trades = fileLoader.loadTradesFromFile(filePath);

            // 2. Process trades concurrently
            long startTime = System.currentTimeMillis();
            tradeProcessor.processTradesAsync(trades);
            long endTime = System.currentTimeMillis();

            logger.info("Processing completed in {} ms", (endTime - startTime));

            // 3. Generate reports
            List<Trade> allTrades = tradeRepository.getAllTrades();
            reportGenerator.generateSummaryReport(allTrades, portfolioManager.getAllAccounts());
            reportGenerator.generateDetailedPositionReport(portfolioManager.getAllAccounts());

        } catch (Exception e) {
            logger.error("Application error", e);
        } finally {
            // Cleanup
            tradeProcessor.shutdown();
//            dbManager.close();
            logger.info("Trading Engine shutdown complete");
        }
    }
}