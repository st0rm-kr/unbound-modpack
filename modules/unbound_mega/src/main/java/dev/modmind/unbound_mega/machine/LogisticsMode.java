package dev.modmind.unbound_mega.machine;

public enum LogisticsMode {
    SUPPLY, DEMAND;

    public boolean externalInsert() { return this==SUPPLY; }
    public boolean externalExtract() { return this==DEMAND; }
}
