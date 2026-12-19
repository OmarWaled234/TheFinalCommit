class BankAccount {
    private final String owner;
    private double balance;
    private int transactionCount;

    public BankAccount(String owner, double startingBalance) {
        this.owner = owner;
        this.balance = startingBalance;
        this.transactionCount = 0;
    }

    public void deposit(double amt) {
        balance += amt;
        transactionCount++;
    }

    public boolean withdraw(double amt) {
        if (amt > balance) {
            return false;
        }
        balance -= amt;
        transactionCount++;
        return true;
    }

    public void resetCount() {
        transactionCount = 0;
    }

    public String summary() {
        return "Account of " + owner + " has balance " + balance + " after " + transactionCount + " transactions";
    }

    public double getBalance() {
        return balance;
    }
}
