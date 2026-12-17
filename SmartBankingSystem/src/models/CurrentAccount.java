package models;

import exceptions.InsufficientFundsException;
import exceptions.InvalidAmountException;
import exceptions.InvalidPinException;
import interfaces.LoanEligible;

// OOP Concept: Inheritance & Interface Implementation - CurrentAccount extends BankAccount and implements LoanEligible
public class CurrentAccount extends BankAccount implements LoanEligible {

    private static final double DEFAULT_OVERDRAFT_LIMIT = 10000.0;
    private static final double LOAN_MIN_BALANCE = 10000.0;

    private final double overdraftLimit;

    // OOP Concept: Constructor Overloading + super(...) - Creates a CurrentAccount with 0 initial balance
    public CurrentAccount(String accountNumber, Customer customer, int pin)
            throws InvalidPinException, InvalidAmountException {
        super(accountNumber, customer, pin);
        this.overdraftLimit = DEFAULT_OVERDRAFT_LIMIT;
    }

    // OOP Concept: Parameterized Constructor + super(...) - Creates a CurrentAccount with an initial deposit
    public CurrentAccount(String accountNumber, Customer customer, int pin, double initialBalance)
            throws InvalidPinException, InvalidAmountException {
        this(accountNumber, customer, pin, initialBalance, DEFAULT_OVERDRAFT_LIMIT);
    }

    // OOP Concept: Constructor Overloading + super(...) - Custom overdraft limit
    public CurrentAccount(String accountNumber, Customer customer, int pin, double initialBalance,
                          double overdraftLimit)
            throws InvalidPinException, InvalidAmountException {
        super(accountNumber, customer, pin, initialBalance);
        if (overdraftLimit < 0) {
            throw new InvalidAmountException("Overdraft limit cannot be negative.");
        }
        this.overdraftLimit = overdraftLimit;
    }

    public double getOverdraftLimit() {
        return overdraftLimit;
    }

    // OOP Concept: Method Overriding - Current accounts earn 0% interest
    @Override
    public double calculateInterest() {
        return 0.0;
    }

    // OOP Concept: Method Overriding - Allows withdrawal up to (balance + overdraftLimit)
    @Override
    public void withdraw(double amount, int enteredPin)
            throws InvalidPinException, InsufficientFundsException, InvalidAmountException {
        verifyPin(enteredPin);
        if (amount <= 0) {
            throw new InvalidAmountException("Withdrawal amount must be greater than zero.");
        }
        double availableFunds = getBalance() + overdraftLimit;
        if (amount > availableFunds) {
            throw new InsufficientFundsException(String.format(
                    "Withdrawal denied! Exceeds balance + overdraft limit ($%,.2f available, $%,.2f requested).",
                    availableFunds, amount));
        }
        double newBalance = getBalance() - amount;
        setBalance(newBalance);
        String note = (newBalance < 0) ? "Current withdrawal (Overdraft utilized)" : "Current withdrawal";
        logTransaction("WITHDRAW", amount, note);
    }

    // OOP Concept: Interface Implementation (LoanEligible) - Current loan rule: balance >= $10,000
    @Override
    public boolean checkLoanEligibility() {
        return getBalance() >= LOAN_MIN_BALANCE;
    }

    // OOP Concept: Interface Implementation (LoanEligible) - Up to 5x balance + overdraft limit
    @Override
    public double getMaxLoanAmount() {
        return checkLoanEligibility() ? (getBalance() * 5.0) + overdraftLimit : 0.0;
    }

    // OOP Concept: Method Overriding - Displays Current-specific overdraft details alongside base account info
    @Override
    public void displayAccountDetails() {
        super.displayAccountDetails();
        System.out.println("Account Type   : Current Account");
        System.out.println("Interest Rate  : 0.00% (No interest on Current accounts)");
        System.out.printf("Overdraft Limit: $%,.2f%n", overdraftLimit);
        System.out.printf("Available Funds: $%,.2f%n", getBalance() + overdraftLimit);
        System.out.printf("Loan Eligible  : %s (Max Loan: $%,.2f)%n",
                checkLoanEligibility() ? "YES" : "NO", getMaxLoanAmount());
        System.out.println("--------------------------------------------------");
    }
}
