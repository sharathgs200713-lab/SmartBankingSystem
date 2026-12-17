package exceptions;

// OOP Concept: Exception Handling - Custom checked exception for missing bank accounts
public class AccountNotFoundException extends Exception {

    // OOP Concept: Constructor - Passes descriptive error message to Exception superclass
    public AccountNotFoundException(String message) {
        super(message);
    }
}
