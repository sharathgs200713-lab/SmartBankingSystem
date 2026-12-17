package web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import exceptions.AccountNotFoundException;
import exceptions.InsufficientFundsException;
import exceptions.InvalidAmountException;
import exceptions.InvalidPinException;
import interfaces.LoanEligible;
import models.BankAccount;
import models.CurrentAccount;
import models.SavingsAccount;
import models.Transaction;
import service.BankService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Embedded Java HttpServer exposing static web assets and JSON REST APIs backed by BankService.
 */
public class WebServer {

    private static final int PORT = 8080;
    private static final DateTimeFormatter TXN_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BankService bankService;
    private final Path webRoot;
    private HttpServer server;

    public WebServer(BankService bankService) {
        this.bankService = bankService;
        this.webRoot = resolveWebRoot();
    }

    private Path resolveWebRoot() {
        Path direct = Path.of("web").toAbsolutePath().normalize();
        if (Files.isDirectory(direct)) {
            return direct;
        }
        Path parent = Path.of("..", "web").toAbsolutePath().normalize();
        if (Files.isDirectory(parent)) {
            return parent;
        }
        return direct;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.setExecutor(Executors.newFixedThreadPool(4));

        // API endpoints
        server.createContext("/api/accounts", this::handleAccounts);
        server.createContext("/api/deposit", this::handleDeposit);
        server.createContext("/api/withdraw", this::handleWithdraw);
        server.createContext("/api/transfer", this::handleTransfer);
        server.createContext("/api/statement", this::handleStatement);
        server.createContext("/api/interest", this::handleInterest);

        // Static frontend files
        server.createContext("/", this::handleStatic);

        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public int getPort() {
        return PORT;
    }

    private void handleAccounts(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            sendCorsPreflight(exchange);
            return;
        }
        if ("GET".equals(method)) {
            String json;
            synchronized (bankService) {
                List<BankAccount> all = bankService.getAllAccounts();
                double totalBalance = 0.0;
                int savingsCount = 0;
                int currentCount = 0;
                StringBuilder items = new StringBuilder("[");
                for (int i = 0; i < all.size(); i++) {
                    BankAccount acc = all.get(i);
                    totalBalance += acc.getBalance();
                    if (acc instanceof SavingsAccount) {
                        savingsCount++;
                    } else if (acc instanceof CurrentAccount) {
                        currentCount++;
                    }
                    if (i > 0) {
                        items.append(',');
                    }
                    items.append(accountToJson(acc));
                }
                items.append(']');

                json = "{"
                        + "\"accounts\":" + items + ","
                        + "\"summary\":{"
                        + "\"totalAccounts\":" + all.size() + ","
                        + "\"totalBalance\":" + String.format(Locale.US, "%.2f", totalBalance) + ","
                        + "\"savingsCount\":" + savingsCount + ","
                        + "\"currentCount\":" + currentCount
                        + "}"
                        + "}";
            }
            sendJson(exchange, 200, json);
            return;
        }

        if ("POST".equals(method)) {
            try {
                Map<String, String> body = readJsonBody(exchange);
                String type = requireNonBlank(body.get("accountType"), "Account type is required (SAVINGS or CURRENT).");
                String name = requireNonBlank(body.get("name"), "Customer name is required.");
                String email = requireNonBlank(body.get("email"), "Customer email is required.");
                String phone = requireNonBlank(body.get("phone"), "Customer phone is required.");
                int pin = parseIntField(body.get("pin"), "PIN");
                double initialDeposit = parseDoubleOrDefault(body.get("initialDeposit"), 0.0, "Initial deposit");

                BankAccount created;
                synchronized (bankService) {
                    if ("SAVINGS".equalsIgnoreCase(type) || "SavingsAccount".equalsIgnoreCase(type)) {
                        created = bankService.createSavingsAccount(name, email, phone, pin, initialDeposit);
                    } else if ("CURRENT".equalsIgnoreCase(type) || "CurrentAccount".equalsIgnoreCase(type)) {
                        created = bankService.createCurrentAccount(name, email, phone, pin, initialDeposit);
                    } else {
                        throw new IllegalArgumentException("Invalid accountType. Use SAVINGS or CURRENT.");
                    }
                }
                String json = "{"
                        + "\"message\":" + JsonUtil.quote("Account " + created.getAccountNumber() + " created successfully!") + ","
                        + "\"account\":" + accountToJson(created)
                        + "}";
                sendJson(exchange, 201, json);
            } catch (Exception e) {
                sendExceptionError(exchange, e);
            }
            return;
        }

        sendMethodNotAllowed(exchange);
    }

    private void handleDeposit(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            sendCorsPreflight(exchange);
            return;
        }
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange);
            return;
        }
        try {
            Map<String, String> body = readJsonBody(exchange);
            String accountNumber = requireNonBlank(body.get("accountNumber"), "Account number is required.");
            double amount = parseDoubleField(body.get("amount"), "Deposit amount");
            String remark = body.get("remark");

            double newBalance;
            synchronized (bankService) {
                if (remark == null || remark.isBlank()) {
                    bankService.deposit(accountNumber, amount);
                } else {
                    bankService.deposit(accountNumber, amount, remark);
                }
                newBalance = bankService.findAccount(accountNumber).getBalance();
            }

            String json = "{"
                    + "\"message\":" + JsonUtil.quote(String.format(Locale.US, "Deposited $%,.2f into %s.", amount, accountNumber.trim().toUpperCase())) + ","
                    + "\"accountNumber\":" + JsonUtil.quote(accountNumber.trim().toUpperCase()) + ","
                    + "\"newBalance\":" + String.format(Locale.US, "%.2f", newBalance)
                    + "}";
            sendJson(exchange, 200, json);
        } catch (Exception e) {
            sendExceptionError(exchange, e);
        }
    }

    private void handleWithdraw(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            sendCorsPreflight(exchange);
            return;
        }
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange);
            return;
        }
        try {
            Map<String, String> body = readJsonBody(exchange);
            String accountNumber = requireNonBlank(body.get("accountNumber"), "Account number is required.");
            double amount = parseDoubleField(body.get("amount"), "Withdrawal amount");
            int pin = parseIntField(body.get("pin"), "PIN");

            double newBalance;
            synchronized (bankService) {
                bankService.withdraw(accountNumber, amount, pin);
                newBalance = bankService.findAccount(accountNumber).getBalance();
            }

            String json = "{"
                    + "\"message\":" + JsonUtil.quote(String.format(Locale.US, "Withdrew $%,.2f from %s.", amount, accountNumber.trim().toUpperCase())) + ","
                    + "\"accountNumber\":" + JsonUtil.quote(accountNumber.trim().toUpperCase()) + ","
                    + "\"newBalance\":" + String.format(Locale.US, "%.2f", newBalance)
                    + "}";
            sendJson(exchange, 200, json);
        } catch (Exception e) {
            sendExceptionError(exchange, e);
        }
    }

    private void handleTransfer(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            sendCorsPreflight(exchange);
            return;
        }
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange);
            return;
        }
        try {
            Map<String, String> body = readJsonBody(exchange);
            String fromAcc = requireNonBlank(body.get("fromAccount"), "Source account number is required.");
            String toAcc = requireNonBlank(body.get("toAccount"), "Destination account number is required.");
            double amount = parseDoubleField(body.get("amount"), "Transfer amount");
            int pin = parseIntField(body.get("pin"), "Source PIN");
            String remark = body.get("remark");

            double sourceBalance;
            double destBalance;
            synchronized (bankService) {
                if (remark == null || remark.isBlank()) {
                    bankService.transferFunds(fromAcc, toAcc, amount, pin);
                } else {
                    bankService.transferFunds(fromAcc, toAcc, amount, pin, remark);
                }
                sourceBalance = bankService.findAccount(fromAcc).getBalance();
                destBalance = bankService.findAccount(toAcc).getBalance();
            }

            String json = "{"
                    + "\"message\":" + JsonUtil.quote(String.format(Locale.US, "Transferred $%,.2f from %s to %s.",
                    amount, fromAcc.trim().toUpperCase(), toAcc.trim().toUpperCase())) + ","
                    + "\"fromAccount\":" + JsonUtil.quote(fromAcc.trim().toUpperCase()) + ","
                    + "\"toAccount\":" + JsonUtil.quote(toAcc.trim().toUpperCase()) + ","
                    + "\"sourceNewBalance\":" + String.format(Locale.US, "%.2f", sourceBalance) + ","
                    + "\"destinationNewBalance\":" + String.format(Locale.US, "%.2f", destBalance)
                    + "}";
            sendJson(exchange, 200, json);
        } catch (Exception e) {
            sendExceptionError(exchange, e);
        }
    }

    private void handleStatement(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            sendCorsPreflight(exchange);
            return;
        }
        if (!"GET".equals(method)) {
            sendMethodNotAllowed(exchange);
            return;
        }
        try {
            String query = exchange.getRequestURI().getRawQuery();
            String accountNumber = getQueryParam(query, "accountNumber");
            if (accountNumber == null || accountNumber.isBlank()) {
                throw new IllegalArgumentException("Query parameter 'accountNumber' is required.");
            }

            String json;
            synchronized (bankService) {
                BankAccount account = bankService.findAccount(accountNumber);
                List<Transaction> txns = account.getTransactions();
                StringBuilder txnArray = new StringBuilder("[");
                for (int i = 0; i < txns.size(); i++) {
                    Transaction t = txns.get(i);
                    if (i > 0) {
                        txnArray.append(',');
                    }
                    txnArray.append('{')
                            .append("\"transactionId\":").append(JsonUtil.quote(t.getTransactionId())).append(',')
                            .append("\"type\":").append(JsonUtil.quote(t.getType())).append(',')
                            .append("\"amount\":").append(String.format(Locale.US, "%.2f", t.getAmount())).append(',')
                            .append("\"balanceAfter\":").append(String.format(Locale.US, "%.2f", t.getBalanceAfter())).append(',')
                            .append("\"note\":").append(JsonUtil.quote(t.getNote())).append(',')
                            .append("\"timestamp\":").append(JsonUtil.quote(t.getTimestamp().format(TXN_TIME_FMT)))
                            .append('}');
                }
                txnArray.append(']');

                json = "{"
                        + "\"account\":" + accountToJson(account) + ","
                        + "\"transactions\":" + txnArray
                        + "}";
            }
            sendJson(exchange, 200, json);
        } catch (Exception e) {
            sendExceptionError(exchange, e);
        }
    }

    private void handleInterest(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            sendCorsPreflight(exchange);
            return;
        }
        if (!"POST".equals(method)) {
            sendMethodNotAllowed(exchange);
            return;
        }
        try {
            String json;
            synchronized (bankService) {
                List<BankAccount> accounts = bankService.getAllAccounts();
                Map<String, Double> beforeBalances = new LinkedHashMap<>();
                for (BankAccount acc : accounts) {
                    beforeBalances.put(acc.getAccountNumber(), acc.getBalance());
                }

                // Triggers polymorphic calculateInterest() across List<BankAccount> inside BankService
                bankService.applyAnnualInterestToAll();

                double totalCredited = 0.0;
                StringBuilder results = new StringBuilder("[");
                for (int i = 0; i < accounts.size(); i++) {
                    BankAccount acc = accounts.get(i);
                    double before = beforeBalances.getOrDefault(acc.getAccountNumber(), acc.getBalance());
                    double credited = Math.max(0.0, acc.getBalance() - before);
                    totalCredited += credited;
                    if (i > 0) {
                        results.append(',');
                    }
                    results.append('{')
                            .append("\"accountNumber\":").append(JsonUtil.quote(acc.getAccountNumber())).append(',')
                            .append("\"holderName\":").append(JsonUtil.quote(acc.getHolderName())).append(',')
                            .append("\"accountType\":").append(JsonUtil.quote(acc.getClass().getSimpleName())).append(',')
                            .append("\"interestCredited\":").append(String.format(Locale.US, "%.2f", credited)).append(',')
                            .append("\"newBalance\":").append(String.format(Locale.US, "%.2f", acc.getBalance()))
                            .append('}');
                }
                results.append(']');

                json = "{"
                        + "\"message\":" + JsonUtil.quote(String.format(Locale.US, "Annual interest applied! Total interest credited: $%,.2f", totalCredited)) + ","
                        + "\"totalInterestCredited\":" + String.format(Locale.US, "%.2f", totalCredited) + ","
                        + "\"results\":" + results
                        + "}";
            }
            sendJson(exchange, 200, json);
        } catch (Exception e) {
            sendExceptionError(exchange, e);
        }
    }

    private void handleStatic(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendMethodNotAllowed(exchange);
            return;
        }
        String rawPath = exchange.getRequestURI().getPath();
        String relPath = ("/".equals(rawPath) || rawPath.isBlank()) ? "index.html" : rawPath.substring(1);

        Path resolved = webRoot.resolve(relPath).normalize();
        if (!resolved.startsWith(webRoot) || !Files.isRegularFile(resolved)) {
            byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(404, notFound.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(notFound);
            }
            return;
        }

        byte[] bytes = Files.readAllBytes(resolved);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentTypeFor(resolved.getFileName().toString()));
        headers.set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String contentTypeFor(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".html")) return "text/html; charset=utf-8";
        if (lower.endsWith(".css")) return "text/css; charset=utf-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (lower.endsWith(".json")) return "application/json; charset=utf-8";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }

    private String accountToJson(BankAccount acc) {
        boolean loanEligible = false;
        double maxLoanAmount = 0.0;
        if (acc instanceof LoanEligible eligible) {
            loanEligible = eligible.checkLoanEligibility();
            maxLoanAmount = eligible.getMaxLoanAmount();
        }

        double interestRatePercent = 0.0;
        double minimumBalance = 0.0;
        double overdraftLimit = 0.0;
        double availableFunds = acc.getBalance();

        if (acc instanceof SavingsAccount sa) {
            interestRatePercent = sa.getInterestRate() * 100.0;
            minimumBalance = sa.getMinimumBalance();
            availableFunds = Math.max(0.0, sa.getBalance() - sa.getMinimumBalance());
        } else if (acc instanceof CurrentAccount ca) {
            overdraftLimit = ca.getOverdraftLimit();
            availableFunds = ca.getBalance() + ca.getOverdraftLimit();
        }

        return "{"
                + "\"accountNumber\":" + JsonUtil.quote(acc.getAccountNumber()) + ","
                + "\"holderName\":" + JsonUtil.quote(acc.getHolderName()) + ","
                + "\"customerId\":" + JsonUtil.quote(acc.getCustomer().getCustomerId()) + ","
                + "\"email\":" + JsonUtil.quote(acc.getCustomer().getEmail()) + ","
                + "\"phone\":" + JsonUtil.quote(acc.getCustomer().getPhone()) + ","
                + "\"accountType\":" + JsonUtil.quote(acc.getClass().getSimpleName()) + ","
                + "\"balance\":" + String.format(Locale.US, "%.2f", acc.getBalance()) + ","
                + "\"interestRatePercent\":" + String.format(Locale.US, "%.2f", interestRatePercent) + ","
                + "\"minimumBalance\":" + String.format(Locale.US, "%.2f", minimumBalance) + ","
                + "\"overdraftLimit\":" + String.format(Locale.US, "%.2f", overdraftLimit) + ","
                + "\"availableFunds\":" + String.format(Locale.US, "%.2f", availableFunds) + ","
                + "\"loanEligible\":" + loanEligible + ","
                + "\"maxLoanAmount\":" + String.format(Locale.US, "%.2f", maxLoanAmount) + ","
                + "\"transactionCount\":" + acc.getTransactions().size()
                + "}";
    }

    private Map<String, String> readJsonBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            String raw = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return JsonUtil.parseObject(raw);
        }
    }

    private String getQueryParam(String query, String key) {
        if (query == null || query.isBlank()) {
            return null;
        }
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                if (key.equals(k)) {
                    return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                }
            }
        }
        return null;
    }

    private String requireNonBlank(String val, String message) {
        if (val == null || val.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return val.trim();
    }

    private int parseIntField(String val, String fieldName) {
        if (val == null || val.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        try {
            return Integer.parseInt(val.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid integer.");
        }
    }

    private double parseDoubleField(String val, String fieldName) throws InvalidAmountException {
        if (val == null || val.isBlank()) {
            throw new InvalidAmountException(fieldName + " is required.");
        }
        try {
            return Double.parseDouble(val.trim());
        } catch (NumberFormatException e) {
            throw new InvalidAmountException(fieldName + " must be a valid number.");
        }
    }

    private double parseDoubleOrDefault(String val, double defaultVal, String fieldName) throws InvalidAmountException {
        if (val == null || val.isBlank()) {
            return defaultVal;
        }
        try {
            return Double.parseDouble(val.trim());
        } catch (NumberFormatException e) {
            throw new InvalidAmountException(fieldName + " must be a valid number.");
        }
    }

    private void sendExceptionError(HttpExchange exchange, Exception e) throws IOException {
        int status = 400;
        if (e instanceof AccountNotFoundException) {
            status = 404;
        } else if (e instanceof InvalidPinException
                || e instanceof InsufficientFundsException
                || e instanceof InvalidAmountException
                || e instanceof IllegalArgumentException) {
            status = 400;
        } else {
            status = 500;
        }
        String json = JsonUtil.errorJson(e.getClass().getSimpleName(), e.getMessage());
        sendJson(exchange, status, json);
    }

    private void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        sendJson(exchange, 405, JsonUtil.errorJson("MethodNotAllowed", "HTTP method not supported for this endpoint."));
    }

    private void sendCorsPreflight(HttpExchange exchange) throws IOException {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type");
        exchange.sendResponseHeaders(204, -1);
    }

    private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=utf-8");
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
