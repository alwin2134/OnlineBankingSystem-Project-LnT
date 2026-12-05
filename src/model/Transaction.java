package model;

import java.sql.Timestamp;

/**
 * Represents a financial transaction recorded for an account.
 */
public class Transaction {
    private int txnId;
    private int accountId;
    private String txnType;
    private double amount;
    private double balanceAfter;
    private String referenceNote;
    private Timestamp txnDate;

    public Transaction() {}

    public Transaction(int txnId, int accountId, String txnType, double amount, double balanceAfter,
                       String referenceNote, Timestamp txnDate) {
        this.txnId = txnId;
        this.accountId = accountId;
        this.txnType = txnType;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.referenceNote = referenceNote;
        this.txnDate = txnDate;
    }

    public int getTxnId() { return txnId; }
    public void setTxnId(int txnId) { this.txnId = txnId; }

    public int getAccountId() { return accountId; }
    public void setAccountId(int accountId) { this.accountId = accountId; }

    public String getTxnType() { return txnType; }
    public void setTxnType(String txnType) { this.txnType = txnType; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public double getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(double balanceAfter) { this.balanceAfter = balanceAfter; }

    public String getReferenceNote() { return referenceNote; }
    public void setReferenceNote(String referenceNote) { this.referenceNote = referenceNote; }

    public Timestamp getTxnDate() { return txnDate; }
    public void setTxnDate(Timestamp txnDate) { this.txnDate = txnDate; }
}
