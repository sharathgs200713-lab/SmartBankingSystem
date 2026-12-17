package exceptions;

// OOP Concept: Exception Handling - Custom checked exception for incorrect or invalid PIN entries
public class InvalidPinException extends Exception {

    // OOP Concept: Constructor - Passes descriptive error message to Exception superclass
    public InvalidPinException(String message) {
        super(message);
    }
}
