package models;

import exceptions.InsufficientFundsException;
import exceptions.InvalidAmountException;
import exceptions.InvalidPinException;
import interfaces.LoanEligible;

// OOP Concept: Inheritance & Interface Implementation - SavingsAccount extends BankAccount and implements LoanEligible
public class SavingsAccount extends BankAccount implements LoanEligible {

    private static final double DEFAULT_INTEREST_RATE = 0.045; // 4.5% annual interest
    private static final double DEFAULT_MIN_BALANCE = 1000.0;
    private static final double LOAN_MIN_BALANCE = 5000.0;

    private final double interestRate;
    private final double minimumBalance;

    // OOP Concept: Constructor Overloading + super(...) - Creates a SavingsAccount with 0 initial balance
    public SavingsAccount(String accountNumber, Customer customer, int pin)
            throws InvalidPinException, InvalidAmountException {
        super(accountNumber, customer, pin);
        this.interestRate = DEFAULT_INTEREST_RATE;
        this.minimumBalance = DEFAULT_MIN_BALANCE;
    }

    // OOP Concept: Parameterized Constructor + super(...) - Creates a SavingsAccount with an initial deposit
    public SavingsAccount(String accountNumber, Customer customer, int pin, double initialBalance)
            throws InvalidPinException, InvalidAmountException {
        this(accountNumber, customer, pin, initialBalance, DEFAULT_INTEREST_RATE, DEFAULT_MIN_BALANCE);
    }

    // OOP Concept: Constructor Overloading + super(...) - Custom interest rate and minimum balance
    public SavingsAccount(String accountNumber, Customer customer, int pin, double initialBalance,
                          double interestRate, double minimumBalance)
            throws InvalidPinException, InvalidAmountException {
        super(accountNumber, customer, pin, initialBalance);
        if (interestRate < 0 || minimumBalance < 0) {
            throw new InvalidAmountException("Interest rate and minimum balance cannot be negative.");
        }
        this.interestRate = interestRate;
        this.minimumBalance = minimumBalance;
    }

    public double getInterestRate() {
        return interestRate;
    }

    public double getMinimumBalance() {
        return minimumBalance;
    }

    // OOP Concept: Method Overriding - Savings accounts earn annual interest based on balance
    @Override
    public double calculateInterest() {
        if (getBalance() <= 0) {
            return 0.0;
        }
        return getBalance() * interestRate;
    }

    // OOP Concept: Method Overriding - Enforces PIN verification and minimum balance rule on withdrawal
    @Override
    public void withdraw(double amount, int enteredPin)
            throws InvalidPinException, InsufficientFundsException, InvalidAmountException {
        verifyPin(enteredPin);
        if (amount <= 0) {
            throw new InvalidAmountException("Withdrawal amount must be greater than zero.");
        }
        double projectedBalance = getBalance() - amount;
        if (projectedBalance < minimumBalance) {
            throw new InsufficientFundsException(String.format(
                    "Withdrawal denied! Savings account %s must maintain a minimum balance of $%,.2f (Current: $%,.2f, Requested: $%,.2f).",
                    getAccountNumber(), minimumBalance, getBalance(), amount));
        }
        setBalance(projectedBalance);
        logTransaction("WITHDRAW", amount, "Savings withdrawal");
    }

    // OOP Concept: Interface Implementation (LoanEligible) - Savings loan rule: balance >= $5,000
    @Override
    public boolean checkLoanEligibility() {
        return getBalance() >= LOAN_MIN_BALANCE;
    }

    // OOP Concept: Interface Implementation (LoanEligible) - Up to 3x current savings balance
    @Override
    public double getMaxLoanAmount() {
        return checkLoanEligibility() ? getBalance() * 3.0 : 0.0;
    }

    // OOP Concept: Method Overriding - Displays Savings-specific rules alongside base account info
    @Override
    public void displayAccountDetails() {
        super.displayAccountDetails();
        System.out.println("Account Type   : Savings Account");
        System.out.printf("Interest Rate  : %.2f%% p.a.%n", interestRate * 100);
        System.out.printf("Min Balance    : $%,.2f%n", minimumBalance);
        System.out.printf("Loan Eligible  : %s (Max Loan: $%,.2f)%n",
                checkLoanEligibility() ? "YES" : "NO", getMaxLoanAmount());
        System.out.println("--------------------------------------------------");
    }
}
