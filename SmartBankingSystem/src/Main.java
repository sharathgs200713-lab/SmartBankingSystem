import exceptions.AccountNotFoundException;
import exceptions.InsufficientFundsException;
import exceptions.InvalidAmountException;
import exceptions.InvalidPinException;
import models.BankAccount;
import service.BankService;
import web.WebServer;

import java.io.IOException;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;

// OOP Concept: Console & Web Application Entry Point with Exception Handling (try-catch-finally)
public class Main {

    private static final Scanner SCANNER = new Scanner(System.in);

    public static void main(String[] args) {
        BankService bankService = new BankService();
        preloadSampleAccounts(bankService);

        WebServer webServer = new WebServer(bankService);
        try {
            webServer.start();
        } catch (IOException e) {
            System.out.println("[WebServer Error] Could not start HTTP server on port 8080: " + e.getMessage());
            webServer = null;
        }

        System.out.println("============================================================");
        System.out.println("   SMART BANKING & ACCOUNT MANAGEMENT SYSTEM (Core Java)    ");
        System.out.println("============================================================");
        if (webServer != null) {
            System.out.println("Web Dashboard running at: http://localhost:" + webServer.getPort());
        }
        System.out.println("Pre-loaded Sample Accounts for Quick Testing:");
        System.out.println("  1) ACC1001 | SavingsAccount | Aarav Sharma | PIN: 1234 | Bal: $15,000.00");
        System.out.println("  2) ACC1002 | CurrentAccount | Priya Nair   | PIN: 5678 | Bal: $25,000.00");

        // Optional --web flag keeps only the HTTP server alive for headless/background runs
        boolean webOnly = args.length > 0 && ("--web".equalsIgnoreCase(args[0]) || "--server".equalsIgnoreCase(args[0]));
        if (webOnly && webServer != null) {
            System.out.println("Running in --web mode. Press Ctrl+C to stop the server.");
            CountDownLatch keepAlive = new CountDownLatch(1);
            WebServer finalServer = webServer;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                finalServer.stop();
                keepAlive.countDown();
            }));
            try {
                keepAlive.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return;
        }

        boolean running = true;
        while (running) {
            printMenu();
            if (!SCANNER.hasNextLine()) {
                break;
            }
            // OOP Concept: Exception Handling - try-catch-finally prevents crashes on invalid user inputs
            try {
                int choice = readInt("Enter your choice (1-9): ");
                switch (choice) {
                    case 1 -> handleCreateAccount(bankService);
                    case 2 -> handleDeposit(bankService);
                    case 3 -> handleWithdraw(bankService);
                    case 4 -> handleTransfer(bankService);
                    case 5 -> handleCheckBalanceAndLoan(bankService);
                    case 6 -> handleMiniStatement(bankService);
                    case 7 -> bankService.applyAnnualInterestToAll();
                    case 8 -> bankService.displayAllAccounts();
                    case 9 -> {
                        running = false;
                        System.out.println("Thank you for using Smart Banking System. Goodbye!");
                    }
                    default -> System.out.println("[Error] Please select a valid option between 1 and 9.");
                }
            } catch (AccountNotFoundException | InvalidPinException | InsufficientFundsException
                     | InvalidAmountException e) {
                System.out.println("[Banking Error] " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("[Input Error] Invalid number format. Please enter numeric values where required.");
            } catch (IllegalArgumentException e) {
                System.out.println("[Validation Error] " + e.getMessage());
            } finally {
                if (running) {
                    System.out.println("------------------------------------------------------------");
                }
            }
        }
        if (webServer != null) {
            webServer.stop();
        }
        SCANNER.close();
    }

    private static void preloadSampleAccounts(BankService bankService) {
        try {
            bankService.createSavingsAccount("Aarav Sharma", "aarav@example.com", "9876543210", 1234, 15000.00);
            bankService.createCurrentAccount("Priya Nair", "priya@example.com", "9123456780", 5678, 25000.00);
        } catch (InvalidPinException | InvalidAmountException e) {
            System.out.println("[Startup Warning] Failed to preload sample accounts: " + e.getMessage());
        }
    }

    private static void printMenu() {
        System.out.println("\nMain Menu:");
        System.out.println("1. Create New Account (Savings or Current)");
        System.out.println("2. Deposit Money (with optional remark)");
        System.out.println("3. Withdraw Money (with PIN check)");
        System.out.println("4. Transfer Funds (with or without remark)");
        System.out.println("5. Check Balance & Loan Eligibility");
        System.out.println("6. View Mini Statement (Transaction History)");
        System.out.println("7. Apply Annual Interest to All Accounts (Polymorphism demo)");
        System.out.println("8. View All Accounts Summary");
        System.out.println("9. Exit");
    }

    private static void handleCreateAccount(BankService bankService)
            throws InvalidPinException, InvalidAmountException {
        System.out.println("\n--- Create New Account ---");
        System.out.println("Select Account Type: 1) Savings Account  2) Current Account");
        int type = readInt("Account Type (1 or 2): ");
        if (type != 1 && type != 2) {
            throw new IllegalArgumentException("Account type must be 1 (Savings) or 2 (Current).");
        }

        String name = readString("Customer Full Name: ");
        String email = readString("Customer Email    : ");
        String phone = readString("Customer Phone    : ");
        int pin = readInt("Set 4-digit PIN   : ");
        double initialDeposit = readDouble("Initial Deposit (enter 0 for zero-balance): ");

        BankAccount created = (type == 1)
                ? bankService.createSavingsAccount(name, email, phone, pin, initialDeposit)
                : bankService.createCurrentAccount(name, email, phone, pin, initialDeposit);

        System.out.println("\nAccount created successfully!");
        created.displayAccountDetails();
    }

    private static void handleDeposit(BankService bankService)
            throws AccountNotFoundException, InvalidAmountException {
        System.out.println("\n--- Deposit Money ---");
        String accNo = readString("Account Number: ");
        double amount = readDouble("Deposit Amount: ");
        String note = readString("Remark (optional, press Enter to skip): ");

        // Calls overloaded deposit() depending on whether a remark was provided
        if (note.isBlank()) {
            bankService.deposit(accNo, amount);
        } else {
            bankService.deposit(accNo, amount, note);
        }
        BankAccount updated = bankService.findAccount(accNo);
        System.out.printf("Deposit successful! New Balance: $%,.2f%n", updated.getBalance());
    }

    private static void handleWithdraw(BankService bankService)
            throws AccountNotFoundException, InvalidPinException, InsufficientFundsException, InvalidAmountException {
        System.out.println("\n--- Withdraw Money ---");
        String accNo = readString("Account Number   : ");
        double amount = readDouble("Withdrawal Amount: ");
        int pin = readInt("Enter 4-digit PIN: ");

        bankService.withdraw(accNo, amount, pin);
        BankAccount updated = bankService.findAccount(accNo);
        System.out.printf("Withdrawal successful! New Balance: $%,.2f%n", updated.getBalance());
    }

    private static void handleTransfer(BankService bankService)
            throws AccountNotFoundException, InvalidPinException, InsufficientFundsException, InvalidAmountException {
        System.out.println("\n--- Transfer Funds ---");
        String fromAcc = readString("From Account Number: ");
        String toAcc = readString("To Account Number  : ");
        double amount = readDouble("Transfer Amount    : ");
        int pin = readInt("Enter Source PIN   : ");
        String remark = readString("Transfer Remark (optional, press Enter to skip): ");

        // Calls overloaded transferFunds() depending on whether remarks were entered
        if (remark.isBlank()) {
            bankService.transferFunds(fromAcc, toAcc, amount, pin);
        } else {
            bankService.transferFunds(fromAcc, toAcc, amount, pin, remark);
        }
        BankAccount source = bankService.findAccount(fromAcc);
        System.out.printf("Transfer successful! Remaining Source Balance: $%,.2f%n", source.getBalance());
    }

    private static void handleCheckBalanceAndLoan(BankService bankService) throws AccountNotFoundException {
        System.out.println("\n--- Check Balance & Loan Eligibility ---");
        String accNo = readString("Account Number: ");
        bankService.checkBalanceAndLoanEligibility(accNo);
    }

    private static void handleMiniStatement(BankService bankService) throws AccountNotFoundException {
        System.out.println("\n--- View Mini Statement ---");
        String accNo = readString("Account Number: ");
        bankService.viewMiniStatement(accNo);
    }

    private static String readString(String prompt) {
        System.out.print(prompt);
        return SCANNER.nextLine().trim();
    }

    private static int readInt(String prompt) {
        System.out.print(prompt);
        return Integer.parseInt(SCANNER.nextLine().trim());
    }

    private static double readDouble(String prompt) {
        System.out.print(prompt);
        return Double.parseDouble(SCANNER.nextLine().trim());
    }
}
