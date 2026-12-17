package interfaces;

// OOP Concept: Interface (Abstraction & Contract) - Defines loan eligibility rules for account types
public interface LoanEligible {

    boolean checkLoanEligibility();

    double getMaxLoanAmount();
}
