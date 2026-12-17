package models;

import exceptions.InsufficientFundsException;
import exceptions.InvalidAmountException;
import exceptions.InvalidPinException;
import interfaces.TransactionLogger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// OOP Concept: Abstraction & Interface Implementation - Abstract base class implementing TransactionLogger
public abstract class BankAccount implements TransactionLogger {

    // OOP Concept: Encapsulation - All core account fields are strictly private
    private final String accountNumber;
    private String holderName;
    private final Customer customer;
    private int pin;
    private double balance;
    private final List<Transaction> transactions;

    // OOP Concept: Constructor Overloading - Creates an account with a 0.0 initial balance
    public BankAccount(String accountNumber, Customer customer, int pin)
            throws InvalidPinException, InvalidAmountException {
        this(accountNumber, customer, pin, 0.0);
    }

    // OOP Concept: Parameterized Constructor - Creates an account with a specified initial deposit
    public BankAccount(String accountNumber, Customer customer, int pin, double initialBalance)
            throws InvalidPinException, InvalidAmountException {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Account number cannot be empty.");
        }
        if (customer == null) {
            throw new IllegalArgumentException("Customer details are required.");
        }
        if (initialBalance < 0) {
            throw new InvalidAmountException("Initial balance cannot be negative.");
        }
        this.accountNumber = accountNumber.trim();
        this.customer = customer;
        this.holderName = customer.getName();
        setPin(pin);
        this.balance = initialBalance;
        this.transactions = new ArrayList<>();

        if (initialBalance > 0) {
            logTransaction("OPENING", initialBalance, "Initial account deposit");
        }
    }

    // OOP Concept: Encapsulation - Controlled getters and validated setters
    public String getAccountNumber() {
        return accountNumber;
    }

    public String getHolderName() {
        return holderName;
    }

    public void setHolderName(String holderName) {
        if (holderName == null || holderName.isBlank()) {
            throw new IllegalArgumentException("Holder name cannot be empty.");
        }
        this.holderName = holderName.trim();
        this.customer.setName(this.holderName);
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setPin(int pin) throws InvalidPinException {
        if (pin < 1000 || pin > 9999) {
            throw new InvalidPinException("PIN must be a 4-digit number (1000-9999).");
        }
        this.pin = pin;
    }

    // OOP Concept: Encapsulation - Validates PIN internally without exposing raw PIN value
    public void verifyPin(int enteredPin) throws InvalidPinException {
        if (this.pin != enteredPin) {
            throw new InvalidPinException("Incorrect PIN entered for account " + accountNumber + ".");
        }
    }

    public double getBalance() {
        return balance;
    }

    // Protected setter so only subclasses and internal operations can mutate balance safely
    protected void setBalance(double balance) {
        this.balance = balance;
    }

    // Returns an unmodifiable view so callers cannot tamper with transaction history
    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    // OOP Concept: Method Overloading - Version 1: Deposit with default note
    public void deposit(double amount) throws InvalidAmountException {
        deposit(amount, "Standard deposit");
    }

    // OOP Concept: Method Overloading - Version 2: Deposit with custom remark/note
    public void deposit(double amount, String note) throws InvalidAmountException {
        if (amount <= 0) {
            throw new InvalidAmountException("Deposit amount must be greater than zero.");
        }
        this.balance += amount;
        String finalNote = (note == null || note.isBlank()) ? "Standard deposit" : note.trim();
        logTransaction("DEPOSIT", amount, finalNote);
    }

    // Credits calculated annual interest using runtime polymorphism
    public double applyAnnualInterest() {
        double interest = calculateInterest();
        if (interest > 0) {
            this.balance += interest;
            logTransaction("INTEREST", interest, "Annual interest credited");
        }
        return interest;
    }

    // OOP Concept: Abstraction - Subclasses must define their own interest calculation
    public abstract double calculateInterest();

    // OOP Concept: Abstraction - Subclasses must define their own withdrawal rules
    public abstract void withdraw(double amount, int enteredPin)
            throws InvalidPinException, InsufficientFundsException, InvalidAmountException;

    // Base display method designed to be overridden by subclasses
    public void displayAccountDetails() {
        System.out.println("--------------------------------------------------");
        System.out.printf("Account Number : %s%n", accountNumber);
        System.out.printf("Holder Name    : %s%n", holderName);
        System.out.printf("Customer Info  : %s%n", customer);
        System.out.printf("Current Balance: $%,.2f%n", balance);
    }

    // OOP Concept: Interface Implementation (TransactionLogger)
    @Override
    public void logTransaction(String type, double amount, String note) {
        transactions.add(new Transaction(type, amount, this.balance, note));
    }

    // OOP Concept: Interface Implementation (TransactionLogger)
    @Override
    public void printMiniStatement() {
        System.out.println("\n================ MINI STATEMENT ================");
        System.out.printf("Account: %s | Holder: %s | Balance: $%,.2f%n", accountNumber, holderName, balance);
        System.out.println("------------------------------------------------");
        if (transactions.isEmpty()) {
            System.out.println("No transactions recorded yet.");
        } else {
            for (Transaction txn : transactions) {
                System.out.println(txn);
            }
        }
        System.out.println("================================================");
    }
}
