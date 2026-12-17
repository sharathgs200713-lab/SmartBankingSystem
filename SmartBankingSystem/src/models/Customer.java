package models;

// OOP Concept: Classes & Objects + Encapsulation - Represents a bank customer with private fields and validated setters
public class Customer {

    private final String customerId;
    private String name;
    private String email;
    private String phone;

    // OOP Concept: Constructor Overloading - Minimal customer constructor
    public Customer(String customerId, String name) {
        this(customerId, name, "not-provided@bank.com", "0000000000");
    }

    // OOP Concept: Parameterized Constructor - Full customer initialization with validation
    public Customer(String customerId, String name, String email, String phone) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID cannot be empty.");
        }
        this.customerId = customerId.trim();
        setName(name);
        setEmail(email);
        setPhone(phone);
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getName() {
        return name;
    }

    // OOP Concept: Encapsulation - Validation inside public setter
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Customer name cannot be empty.");
        }
        this.name = name.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Invalid email address.");
        }
        this.email = email.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        if (phone == null || phone.trim().length() < 7) {
            throw new IllegalArgumentException("Phone number must be at least 7 digits.");
        }
        this.phone = phone.trim();
    }

    @Override
    public String toString() {
        return String.format("%s (ID: %s, Email: %s, Phone: %s)", name, customerId, email, phone);
    }
}
