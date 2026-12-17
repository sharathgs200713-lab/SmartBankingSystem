package service;

import exceptions.AccountNotFoundException;
import exceptions.InsufficientFundsException;
import exceptions.InvalidAmountException;
import exceptions.InvalidPinException;
import interfaces.LoanEligible;
import models.BankAccount;
import models.CurrentAccount;
import models.Customer;
import models.SavingsAccount;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// OOP Concept: Classes & Objects + Polymorphism - Central service managing all BankAccount subtypes
public class BankService {

    // OOP Concept: Polymorphism - Single list storing both SavingsAccount and CurrentAccount objects
    private final List<BankAccount> accounts;
    private final Map<String, BankAccount> accountMap;
    private int accountCounter = 1001;
    private int customerCounter = 101;

    // OOP Concept: Constructor - Initializes in-memory collections
    public BankService() {
        this.accounts = new ArrayList<>();
        this.accountMap = new HashMap<>();
    }

    private String generateAccountNumber() {
        return "ACC" + (accountCounter++);
    }

    private String generateCustomerId() {
        return "CUST" + (customerCounter++);
    }

    public SavingsAccount createSavingsAccount(String name, String email, String phone, int pin, double initialDeposit)
            throws InvalidPinException, InvalidAmountException {
        Customer customer = new Customer(generateCustomerId(), name, email, phone);
        String accNo = generateAccountNumber();
        SavingsAccount account = (initialDeposit == 0)
                ? new SavingsAccount(accNo, customer, pin)
                : new SavingsAccount(accNo, customer, pin, initialDeposit);
        registerAccount(account);
        return account;
    }

    public CurrentAccount createCurrentAccount(String name, String email, String phone, int pin, double initialDeposit)
            throws InvalidPinException, InvalidAmountException {
        Customer customer = new Customer(generateCustomerId(), name, email, phone);
        String accNo = generateAccountNumber();
        CurrentAccount account = (initialDeposit == 0)
                ? new CurrentAccount(accNo, customer, pin)
                : new CurrentAccount(accNo, customer, pin, initialDeposit);
        registerAccount(account);
        return account;
    }

    private void registerAccount(BankAccount account) {
        accounts.add(account);
        accountMap.put(account.getAccountNumber().toUpperCase(), account);
    }

    public BankAccount findAccount(String accountNumber) throws AccountNotFoundException {
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new AccountNotFoundException("Account number cannot be empty.");
        }
        BankAccount account = accountMap.get(accountNumber.trim().toUpperCase());
        if (account == null) {
            throw new AccountNotFoundException("No account found with number: " + accountNumber.trim());
        }
        return account;
    }

    // OOP Concept: Method Overloading - Version 1: Deposit without remark
    public void deposit(String accountNumber, double amount)
            throws AccountNotFoundException, InvalidAmountException {
        BankAccount account = findAccount(accountNumber);
        account.deposit(amount);
    }

    // OOP Concept: Method Overloading - Version 2: Deposit with custom remark
    public void deposit(String accountNumber, double amount, String note)
            throws AccountNotFoundException, InvalidAmountException {
        BankAccount account = findAccount(accountNumber);
        account.deposit(amount, note);
    }

    public void withdraw(String accountNumber, double amount, int pin)
            throws AccountNotFoundException, InvalidPinException, InsufficientFundsException, InvalidAmountException {
        BankAccount account = findAccount(accountNumber);
        // OOP Concept: Polymorphism - Calls SavingsAccount.withdraw or CurrentAccount.withdraw at runtime
        account.withdraw(amount, pin);
    }

    // OOP Concept: Method Overloading - Version 1: Transfer funds without remarks
    public void transferFunds(String fromAcc, String toAcc, double amount, int pin)
            throws AccountNotFoundException, InvalidPinException, InsufficientFundsException, InvalidAmountException {
        transferFunds(fromAcc, toAcc, amount, pin, "Fund Transfer");
    }

    // OOP Concept: Method Overloading - Version 2: Transfer funds with custom remarks
    public void transferFunds(String fromAcc, String toAcc, double amount, int pin, String remarks)
            throws AccountNotFoundException, InvalidPinException, InsufficientFundsException, InvalidAmountException {
        BankAccount source = findAccount(fromAcc);
        BankAccount destination = findAccount(toAcc);

        if (source.getAccountNumber().equalsIgnoreCase(destination.getAccountNumber())) {
            throw new InvalidAmountException("Source and destination accounts cannot be the same.");
        }

        // Withdraw validates PIN, amount > 0, and balance/overdraft rules atomically before crediting destination
        source.withdraw(amount, pin);
        String cleanRemark = (remarks == null || remarks.isBlank()) ? "Fund Transfer" : remarks.trim();
        source.logTransaction("TRANSFER_REF", amount, "Transferred to " + destination.getAccountNumber() + " (" + cleanRemark + ")");
        destination.deposit(amount, "Transfer from " + source.getAccountNumber() + " (" + cleanRemark + ")");
    }

    public void checkBalanceAndLoanEligibility(String accountNumber) throws AccountNotFoundException {
        BankAccount account = findAccount(accountNumber);
        System.out.println("\n--- Balance & Loan Eligibility ---");
        System.out.printf("Account Number : %s%n", account.getAccountNumber());
        System.out.printf("Account Holder : %s%n", account.getHolderName());
        System.out.printf("Account Type   : %s%n", account.getClass().getSimpleName());
        System.out.printf("Current Balance: $%,.2f%n", account.getBalance());

        // OOP Concept: Interface Polymorphism - Checks LoanEligible contract dynamically
        if (account instanceof LoanEligible eligibleAccount) {
            boolean eligible = eligibleAccount.checkLoanEligibility();
            System.out.printf("Loan Eligible  : %s%n", eligible ? "YES" : "NO");
            System.out.printf("Max Loan Amount: $%,.2f%n", eligibleAccount.getMaxLoanAmount());
        } else {
            System.out.println("Loan Eligible  : Not supported for this account type.");
        }
    }

    public void viewMiniStatement(String accountNumber) throws AccountNotFoundException {
        BankAccount account = findAccount(accountNumber);
        account.printMiniStatement();
    }

    // OOP Concept: Runtime Polymorphism - Iterates over List<BankAccount> and invokes overridden calculateInterest()
    public void applyAnnualInterestToAll() {
        System.out.println("\n=== Applying Annual Interest to All Accounts (Polymorphism Demo) ===");
        if (accounts.isEmpty()) {
            System.out.println("No accounts available.");
            return;
        }
        for (BankAccount account : accounts) {
            double interest = account.applyAnnualInterest();
            System.out.printf("%-8s | %-15s | %-18s | Interest Credited: $%,9.2f | New Balance: $%,10.2f%n",
                    account.getAccountNumber(),
                    account.getClass().getSimpleName(),
                    account.getHolderName(),
                    interest,
                    account.getBalance());
        }
    }

    // OOP Concept: Runtime Polymorphism - Calls overridden displayAccountDetails() on every BankAccount in one loop
    public void displayAllAccounts() {
        System.out.println("\n================ ALL ACCOUNTS SUMMARY ================");
        if (accounts.isEmpty()) {
            System.out.println("No accounts registered in the system.");
            return;
        }
        for (BankAccount account : accounts) {
            account.displayAccountDetails();
        }
    }

    public List<BankAccount> getAllAccounts() {
        return Collections.unmodifiableList(accounts);
    }
}
