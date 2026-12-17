package exceptions;

// OOP Concept: Exception Handling - Custom checked exception for invalid (zero, negative, or malformed) monetary amounts
public class InvalidAmountException extends Exception {

    // OOP Concept: Constructor - Passes descriptive error message to Exception superclass
    public InvalidAmountException(String message) {
        super(message);
    }
}
