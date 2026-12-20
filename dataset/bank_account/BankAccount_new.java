class BankAccount {
    private final String owner;
    private double balance;
    private int transactionCount;

    public BankAccount(String owner, double startingBalance) {
        this.owner = owner;
        this.balance = startingBalance;
        this.transactionCount = 0;
    }

    public void deposit(double amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        balance += amount;
        transactionCount++;
    }

    public boolean withdraw(double amount) {
        if (amount > balance) {
            return false;
        }
        balance -= amount;
        transactionCount++;
        return true;
    }

    public String summary() {
        return "Account of " + owner
                + " has balance " + balance
                + " after " + transactionCount + " transactions";
    }

    public double getBalance() {
        return balance;
    }
}
