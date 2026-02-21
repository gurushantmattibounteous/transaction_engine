package com.trading.engine.service;

import com.trading.engine.model.Account;
import com.trading.engine.model.Position;
import com.trading.engine.model.Trade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

public class PortfolioManager {
    private static final Logger logger = LoggerFactory.getLogger(PortfolioManager.class);
    private final ConcurrentHashMap<Long, Account> accounts;

    public PortfolioManager() {
        this.accounts = new ConcurrentHashMap<>();
    }

    public Position getPosition(Long accountId, String symbol) {
        Account account = accounts.computeIfAbsent(accountId, Account::new);
        return account.getPosition(symbol);
    }

    public synchronized void updatePosition(Trade trade) {
        Account account = accounts.computeIfAbsent(trade.getAccountId(), Account::new);
        Position position = account.getPosition(trade.getSymbol());

        if ("BUY".equals(trade.getSide())) {
            position = handleBuy(position, trade);
        } else if ("SELL".equals(trade.getSide())) {
            position = handleSell(position, trade);
        }

        if (position != null && position.getQuantity() > 0) {
            account.addOrUpdatePosition(trade.getSymbol(), position);
        } else if (position != null && position.getQuantity() == 0) {
            account.getPositions().remove(trade.getSymbol());
        }

        logger.info("Updated position for Account: {}, Symbol: {}, New Position: {}",
                trade.getAccountId(), trade.getSymbol(), position);
    }

    private Position handleBuy(Position currentPosition, Trade trade) {
        if (currentPosition == null) {
            return new Position(trade.getAccountId(), trade.getSymbol(),
                    trade.getQuantity(), trade.getPrice());
        }

        // Calculate new average price
        BigDecimal currentValue = currentPosition.getAvgPrice()
                .multiply(BigDecimal.valueOf(currentPosition.getQuantity()));
        BigDecimal tradeValue = trade.getPrice()
                .multiply(BigDecimal.valueOf(trade.getQuantity()));
        int newQuantity = currentPosition.getQuantity() + trade.getQuantity();
        BigDecimal newAvgPrice = currentValue.add(tradeValue)
                .divide(BigDecimal.valueOf(newQuantity), 2, RoundingMode.HALF_UP);

        currentPosition.setQuantity(newQuantity);
        currentPosition.setAvgPrice(newAvgPrice);
        currentPosition.setLastUpdated(LocalDateTime.now());

        return currentPosition;
    }

    private Position handleSell(Position currentPosition, Trade trade) {
        if (currentPosition == null) {
            throw new IllegalStateException("Cannot sell without existing position");
        }

        int newQuantity = currentPosition.getQuantity() - trade.getQuantity();
        currentPosition.setQuantity(newQuantity);
        currentPosition.setLastUpdated(LocalDateTime.now());

        // Average price remains same on sell
        return currentPosition;
    }

    public ConcurrentHashMap<Long, Account> getAllAccounts() {
        return accounts;
    }
}