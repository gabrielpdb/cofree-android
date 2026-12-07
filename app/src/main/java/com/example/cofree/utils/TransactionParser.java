package com.example.cofree.utils;

import android.util.Log;

import com.example.cofree.model.ItemListaMovimentacao;
import com.example.cofree.model.Movimentacao;
import com.example.cofree.model.TransactionReport;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionParser {

    private static final String TAG_INSTALLMENT = "INSTALLMENT_DEBUG";

    public static Result parse(JSONObject response) throws Exception {

        List<ItemListaMovimentacao> itens = new ArrayList<>();

        JSONObject reportJson = response.getJSONObject("report");

        TransactionReport report = new TransactionReport();

        report.setIncomeAmount(reportJson.optDouble("incomeAmount", 0));
        report.setExpenseAmount(reportJson.optDouble("expenseAmount", 0));
        report.setCreditExpenseAmount(reportJson.optDouble("creditExpenseAmount", 0));
        report.setYieldAmount(reportJson.optDouble("yieldAmount", 0));
        report.setTotal(reportJson.optDouble("total", 0));

        JSONArray grupos = response.getJSONArray("transactions");

        SimpleDateFormat formatoEntrada =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        formatoEntrada.setLenient(false);

        SimpleDateFormat formatoSaida =
                new SimpleDateFormat(
                        "EEEE, d 'de' MMMM",
                        new Locale("pt", "BR")
                );

        for (int i = 0; i < grupos.length(); i++) {

            JSONObject grupo = grupos.getJSONObject(i);

            String data = grupo.getString("date");

            Date dataConvertida = formatoEntrada.parse(data);

            if (dataConvertida == null) {
                continue;
            }

            String dataFormatada = formatoSaida.format(dataConvertida);

            dataFormatada = dataFormatada.substring(0, 1).toUpperCase(
                    new Locale("pt", "BR")
            ) + dataFormatada.substring(1);

            itens.add(new ItemListaMovimentacao(dataFormatada));

            JSONArray transacoes = grupo.getJSONArray("transactions");

            for (int j = 0; j < transacoes.length(); j++) {

                JSONObject transacao = transacoes.getJSONObject(j);

                Movimentacao movimentacao = parseMovimentacao(transacao);

                itens.add(new ItemListaMovimentacao(movimentacao));
            }
        }

        return new Result(itens, report);
    }

    private static Movimentacao parseMovimentacao(JSONObject json) {

        int id = json.optInt("id");

        String tipoApi = json.optString("type");

        // LOG 1: JSON original recebido da API.
        // Exibe todos os campos da parcela, inclusive metadata.
        if ("installment".equalsIgnoreCase(tipoApi)) {
            Log.d(
                    TAG_INSTALLMENT,
                    "\n========== INSTALLMENT RECEBIDO =========="
                            + "\nJSON COMPLETO:\n" + json.toString()
                            + "\n=========================================="
            );
        }

        String titulo = json.optString("title");

        double valor = json.optDouble("value", 0);

        String data = json.optString("date");

        boolean valida = json.optBoolean("is_valid", true);

        JSONObject metadata = json.optJSONObject("metadata");

        if (metadata == null) {
            metadata = new JSONObject();
        }

        Movimentacao.Tipo tipo;

        String categoria = null;
        String conta = null;
        String contaDestino = null;
        String detalhe = null;
        String valorSecundario = null;
        String detalheTerciario = null;

        switch (tipoApi) {

            case "income": {

                tipo = Movimentacao.Tipo.RECEITA;

                JSONObject account = metadata.optJSONObject("account");
                JSONObject category = metadata.optJSONObject("category");

                conta = getTitle(account);
                categoria = getTitle(category);

                break;
            }

            case "expense": {

                tipo = Movimentacao.Tipo.DESPESA;

                JSONObject account = metadata.optJSONObject("account");
                JSONObject category = metadata.optJSONObject("category");

                conta = getTitle(account);
                categoria = getTitle(category);

                break;
            }

            case "transfer": {

                tipo = Movimentacao.Tipo.TRANSFERENCIA;

                JSONObject origin =
                        metadata.optJSONObject("origin_account");

                JSONObject destiny =
                        metadata.optJSONObject("destiny_account");

                conta = getTitle(origin);
                contaDestino = getTitle(destiny);

                break;
            }

            case "installment": {

                tipo = Movimentacao.Tipo.CREDITO;

                // O ID da despesa original vem dentro de metadata.
                id = metadata.optInt("expense_id", id);

                JSONObject category =
                        metadata.optJSONObject("category");

                JSONObject installments =
                        metadata.optJSONObject("installments");

                JSONObject invoice =
                        metadata.optJSONObject("invoice");

                categoria = getTitle(category);

                conta = getCardName(metadata);

                if (installments != null) {

                    int number = installments.optInt("number");
                    int total = installments.optInt("total");

                    if (total > 0) {
                        detalhe = number + "/" + total;
                    }
                }

                if (invoice != null) {

                    String referencia =
                            invoice.optString("reference_month", "");

                    if (!referencia.isEmpty()) {
                        valorSecundario =
                                "Fatura de " + formatarReferencia(referencia);
                    }
                }

                break;
            }

            case "yield_balance_change": {

                tipo = Movimentacao.Tipo.RENDIMENTO;

                JSONObject account =
                        metadata.optJSONObject("account");

                conta = getTitle(account);

                double percent = metadata.optDouble("percent", 0);
                int days = metadata.optInt("days", 0);

                detalhe = days + " dias";

                valorSecundario = String.format(
                        new Locale("pt", "BR"),
                        "%.2f%%",
                        percent
                );

                if (conta != null && !conta.isEmpty()) {
                    detalheTerciario = conta + " · " + detalhe;
                } else {
                    detalheTerciario = detalhe;
                }

                break;
            }

            case "balance_change": {

                tipo = Movimentacao.Tipo.ALTERACAO;

                JSONObject account =
                        metadata.optJSONObject("account");

                conta = getTitle(account);

                double oldBalance = metadata.optDouble("old_balance", 0);
                double newBalance = metadata.optDouble("new_balance", 0);

                // O valor principal exibido será o novo saldo.
                valor = newBalance;

                detalhe = "Alteração de saldo";

                // O saldo anterior será exibido abaixo, tachado.
                valorSecundario = java.text.NumberFormat
                        .getCurrencyInstance(new Locale("pt", "BR"))
                        .format(oldBalance);

                break;
            }

            case "invoice_payment": {

                tipo = Movimentacao.Tipo.PAGAMENTO_FATURA;

                JSONObject account =
                        metadata.optJSONObject("account");

                JSONObject card =
                        metadata.optJSONObject("card");

                JSONObject invoice =
                        metadata.optJSONObject("invoice");

                conta = getTitle(account);

                if (card != null) {
                    detalhe = getTitle(card);
                }

                if (invoice != null) {
                    valorSecundario = getTitle(invoice);
                }

                break;
            }

            default:

                tipo = Movimentacao.Tipo.ALTERACAO;

                break;
        }

        Movimentacao movimentacao = new Movimentacao(
                tipo,
                titulo,
                valor,
                data,
                categoria,
                conta,
                contaDestino,
                detalhe,
                valorSecundario
        );

        movimentacao.setId(id);
        movimentacao.setTipoApi(tipoApi);
        movimentacao.setValida(valida);
        movimentacao.setDetalheTerciario(detalheTerciario);

        // LOG 2: dados efetivamente armazenados no objeto.
        if ("installment".equalsIgnoreCase(tipoApi)) {

            Log.d(
                    TAG_INSTALLMENT,
                    "\n========== INSTALLMENT PROCESSADO =========="
                            + "\nID armazenado: " + movimentacao.getId()
                            + "\nTipo: " + movimentacao.getTipo()
                            + "\nTipo API: " + movimentacao.getTipoApi()
                            + "\nTítulo: " + titulo
                            + "\nValor: " + valor
                            + "\nData: " + data
                            + "\nCategoria: " + categoria
                            + "\nCartão: " + conta
                            + "\nDetalhe: " + detalhe
                            + "\n============================================"
            );
        }

        return movimentacao;
    }

    private static String getTitle(JSONObject json) {

        if (json == null) {
            return null;
        }

        return json.optString("title", null);
    }

    private static String getCardName(JSONObject metadata) {

        Object card = metadata.opt("card");

        if (card instanceof JSONObject) {
            return getTitle((JSONObject) card);
        }

        if (card != null && !card.toString().equals("null")) {
            return card.toString();
        }

        return null;
    }

    private static String formatarReferencia(String referencia) {

        // A API pode retornar a referência como yyyy-MM.
        if (referencia.matches("\\d{4}-\\d{2}")) {

            String[] partes = referencia.split("-");

            return partes[1] + "/" + partes[0];
        }

        return referencia;
    }

    public static class Result {

        private final List<ItemListaMovimentacao> itens;
        private final TransactionReport report;

        public Result(
                List<ItemListaMovimentacao> itens,
                TransactionReport report
        ) {
            this.itens = itens;
            this.report = report;
        }

        public List<ItemListaMovimentacao> getItens() {
            return itens;
        }

        public TransactionReport getReport() {
            return report;
        }
    }
}
