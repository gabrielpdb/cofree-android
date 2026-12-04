package com.example.cofree.model;

public class TransactionReport {

    private double incomeAmount;
    private double expenseAmount;
    private double creditExpenseAmount;
    private double yieldAmount;
    private double total;

    public double getIncomeAmount() {
        return incomeAmount;
    }

    public void setIncomeAmount(double incomeAmount) {
        this.incomeAmount = incomeAmount;
    }

    public double getExpenseAmount() {
        return expenseAmount;
    }

    public void setExpenseAmount(double expenseAmount) {
        this.expenseAmount = expenseAmount;
    }

    public double getCreditExpenseAmount() {
        return creditExpenseAmount;
    }

    public void setCreditExpenseAmount(double creditExpenseAmount) {
        this.creditExpenseAmount = creditExpenseAmount;
    }

    public double getYieldAmount() {
        return yieldAmount;
    }

    public void setYieldAmount(double yieldAmount) {
        this.yieldAmount = yieldAmount;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }
}
