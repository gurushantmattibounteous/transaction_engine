package com.trading.engine.util;

import com.trading.engine.model.Trade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class TradeFileLoader {
    private static final Logger logger = LoggerFactory.getLogger(TradeFileLoader.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public List<Trade> loadTradesFromFile(String filePath) throws IOException {
        List<Trade> trades = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            boolean isHeader = true;

            while ((line = reader.readLine()) != null) {
                if (isHeader) {
                    isHeader = false;
                    continue; // Skip header
                }

                try {
                    Trade trade = parseTradeLine(line);
                    trades.add(trade);
                } catch (Exception e) {
                    logger.error("Failed to parse line: {}", line, e);
                }
            }
        }

        logger.info("Loaded {} trades from file: {}", trades.size(), filePath);
        return trades;
    }

    private Trade parseTradeLine(String line) {
        String[] parts = line.split(",");

        if (parts.length != 7) {
            throw new IllegalArgumentException("Invalid trade format: " + line);
        }

        Trade trade = new Trade();
        trade.setTradeId(Long.parseLong(parts[0].trim()));
        trade.setAccountId(Long.parseLong(parts[1].trim()));
        trade.setSymbol(parts[2].trim());
        trade.setQuantity(Integer.parseInt(parts[3].trim()));
        trade.setPrice(new BigDecimal(parts[4].trim()));
        trade.setSide(parts[5].trim().toUpperCase());
        trade.setTimestamp(LocalDateTime.parse(parts[6].trim(), FORMATTER));

        return trade;
    }
}