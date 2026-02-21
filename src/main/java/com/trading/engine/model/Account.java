package com.trading.engine.model;

import java.util.concurrent.ConcurrentHashMap;

public class Account {
    private Long accountId;
    private ConcurrentHashMap<String, Position> positions;

    public Account(Long accountId) {
        this.accountId = accountId;
        this.positions = new ConcurrentHashMap<>();
    }

    public Long getAccountId() { return accountId; }

    public ConcurrentHashMap<String, Position> getPositions() { return positions; }

    public Position getPosition(String symbol) {
        return positions.get(symbol);
    }

    public void addOrUpdatePosition(String symbol, Position position) {
        positions.put(symbol, position);
    }
}