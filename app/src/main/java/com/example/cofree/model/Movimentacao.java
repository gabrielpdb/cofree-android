package com.example.cofree.model;

public class Movimentacao {

    private int id;
    private String tipoApi;
    private boolean valida;

    private Tipo tipo;
    private String titulo;
    private double valor;
    private String data;
    private String categoria;
    private String conta;
    private String contaDestino;
    private String detalhe;
    private String valorSecundario;
    private String detalheTerciario;

    public Movimentacao(
            Tipo tipo,
            String titulo,
            double valor,
            String data,
            String categoria,
            String conta,
            String contaDestino,
            String detalhe,
            String valorSecundario) {

        this.tipo = tipo;
        this.titulo = titulo;
        this.valor = valor;
        this.data = data;
        this.categoria = categoria;
        this.conta = conta;
        this.contaDestino = contaDestino;
        this.detalhe = detalhe;
        this.valorSecundario = valorSecundario;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTipoApi() {
        return tipoApi;
    }

    public void setTipoApi(String tipoApi) {
        this.tipoApi = tipoApi;
    }

    public boolean isValida() {
        return valida;
    }

    public void setValida(boolean valida) {
        this.valida = valida;
    }

    public Tipo getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public double getValor() {
        return valor;
    }

    public String getData() {
        return data;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getConta() {
        return conta;
    }

    public String getContaDestino() {
        return contaDestino;
    }

    public String getDetalhe() {
        return detalhe;
    }

    public String getValorSecundario() {
        return valorSecundario;
    }

    public String getDetalheTerciario() {
        return detalheTerciario;
    }

    public void setDetalheTerciario(String detalheTerciario) {
        this.detalheTerciario = detalheTerciario;
    }

    public enum Tipo {
        RECEITA,
        DESPESA,
        TRANSFERENCIA,
        CREDITO,
        RENDIMENTO,
        ALTERACAO,
        PAGAMENTO_FATURA
    }
}
