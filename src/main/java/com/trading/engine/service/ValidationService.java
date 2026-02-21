package com.trading.engine.service;

import com.trading.engine.model.Position;
import com.trading.engine.model.Trade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

public class ValidationService {
    private static final Logger logger = LoggerFactory.getLogger(ValidationService.class);

    public boolean validateTrade(Trade trade, Position currentPosition) {
        // Validate quantity is positive
        if (trade.getQuantity() == null || trade.getQuantity() <= 0) {
            logger.warn("Trade {} failed: quantity must be positive", trade.getTradeId());
            return false;
        }

        // Validate price is positive
        if (trade.getPrice() == null || trade.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("Trade {} failed: price must be positive", trade.getTradeId());
            return false;
        }

        // Validate side is BUY or SELL
        if (!"BUY".equals(trade.getSide()) && !"SELL".equals(trade.getSide())) {
            logger.warn("Trade {} failed: side must be BUY or SELL", trade.getTradeId());
            return false;
        }

        // Validate SELL doesn't create negative position
        if ("SELL".equals(trade.getSide())) {
            int currentQuantity = currentPosition != null ? currentPosition.getQuantity() : 0;
            if (currentQuantity < trade.getQuantity()) {
                logger.warn("Trade {} failed: insufficient quantity for SELL. Current: {}, Sell: {}",
                        trade.getTradeId(), currentQuantity, trade.getQuantity());
                return false;
            }
        }

        return true;
    }

    public String getValidationErrorMessage(Trade trade, Position currentPosition) {
        if (trade.getQuantity() == null || trade.getQuantity() <= 0) {
            return "Quantity must be positive";
        }
        if (trade.getPrice() == null || trade.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            return "Price must be positive";
        }
        if (!"BUY".equals(trade.getSide()) && !"SELL".equals(trade.getSide())) {
            return "Side must be BUY or SELL";
        }
        if ("SELL".equals(trade.getSide())) {
            int currentQuantity = currentPosition != null ? currentPosition.getQuantity() : 0;
            if (currentQuantity < trade.getQuantity()) {
                return String.format("Insufficient quantity for SELL. Current: %d, Required: %d",
                        currentQuantity, trade.getQuantity());
            }
        }
        return null;
    }
}