package models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

// OOP Concept: Classes & Objects + Encapsulation - Immutable transaction record
public class Transaction {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String transactionId;
    private final String type;
    private final double amount;
    private final double balanceAfter;
    private final String note;
    private final LocalDateTime timestamp;

    // OOP Concept: Parameterized Constructor - Initializes a timestamped transaction entry
    public Transaction(String type, double amount, double balanceAfter, String note) {
        this.transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.note = (note == null || note.isBlank()) ? "N/A" : note.trim();
        this.timestamp = LocalDateTime.now();
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    public String getNote() {
        return note;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("[%s] %-12s | %s | Amount: $%,10.2f | Bal: $%,10.2f | Note: %s",
                timestamp.format(FORMATTER), type, transactionId, amount, balanceAfter, note);
    }
}
