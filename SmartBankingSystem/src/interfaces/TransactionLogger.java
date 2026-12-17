package interfaces;

// OOP Concept: Interface (Abstraction & Contract) - Defines transaction logging and statement printing behavior
public interface TransactionLogger {

    void logTransaction(String type, double amount, String note);

    void printMiniStatement();
}
