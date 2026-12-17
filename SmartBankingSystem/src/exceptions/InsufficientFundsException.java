package exceptions;

// OOP Concept: Exception Handling - Custom checked exception when withdrawal/transfer exceeds available funds
public class InsufficientFundsException extends Exception {

    // OOP Concept: Constructor - Passes descriptive error message to Exception superclass
    public InsufficientFundsException(String message) {
        super(message);
    }
}
