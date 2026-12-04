package com.example.cofree.model;

public class Conta {

    private int id;
    private int userId;
    private String nome;
    private double saldo;
    private int icone;
    private String cor;
    private boolean hasYield;
    private int accountTypeId;

    // Construtor antigo: preserva a compatibilidade com a interface atual.
    public Conta(String nome, double saldo, int icone, String cor) {
        this.nome = nome;
        this.saldo = saldo;
        this.icone = icone;
        this.cor = cor;
    }

    // Construtor completo: utilizado ao carregar contas da API.
    public Conta(int id, String nome, double saldo, int icone,
                 String cor, boolean hasYield, int accountTypeId) {
        this.id = id;
        this.nome = nome;
        this.saldo = saldo;
        this.icone = icone;
        this.cor = cor;
        this.hasYield = hasYield;
        this.accountTypeId = accountTypeId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public double getSaldo() {
        return saldo;
    }

    public void setSaldo(double saldo) {
        this.saldo = saldo;
    }

    public int getIcone() {
        return icone;
    }

    public void setIcone(int icone) {
        this.icone = icone;
    }

    public String getCor() {
        return cor;
    }

    public void setCor(String cor) {
        this.cor = cor;
    }

    public boolean hasYield() {
        return hasYield;
    }

    public int getAccountTypeId() {
        return accountTypeId;
    }

    public void setAccountTypeId(int accountTypeId) {
        this.accountTypeId = accountTypeId;
    }

    public void setHasYield(boolean hasYield) {
        this.hasYield = hasYield;
    }
}
