package com.example.cofree.utils;

import com.example.cofree.model.ItemListaMovimentacao;
import com.example.cofree.model.Movimentacao;
import com.example.cofree.model.TransactionReport;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionParser {

    public static Result parse(JSONObject response) throws Exception {

        List<ItemListaMovimentacao> itens = new ArrayList<>();

        JSONObject reportJson = response.getJSONObject("report");

        TransactionReport report = new TransactionReport();

        report.setIncomeAmount(
                reportJson.optDouble("incomeAmount", 0)
        );

        report.setExpenseAmount(
                reportJson.optDouble("expenseAmount", 0)
        );

        report.setCreditExpenseAmount(
                reportJson.optDouble("creditExpenseAmount", 0)
        );

        report.setYieldAmount(
                reportJson.optDouble("yieldAmount", 0)
        );

        report.setTotal(
                reportJson.optDouble("total", 0)
        );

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

                JSONObject category =
                        metadata.optJSONObject("category");

                JSONObject installments =
                        metadata.optJSONObject("installments");

                JSONObject invoice =
                        metadata.optJSONObject("invoice");

                categoria = getTitle(category);

                conta = metadata.optString("card", null);

                if (installments != null) {

                    int number = installments.optInt("number");
                    int total = installments.optInt("total");

                    detalhe = number + "/" + total;
                }

                if (invoice != null) {

                    String referencia =
                            invoice.optString("reference_month", "");

                    if (!referencia.isEmpty()) {
                        valorSecundario = "Fatura: " + referencia;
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
                        Locale.getDefault(),
                        "%.2f%%",
                        percent
                );

                break;
            }

            case "balance_change": {

                tipo = Movimentacao.Tipo.ALTERACAO;

                JSONObject account =
                        metadata.optJSONObject("account");

                conta = getTitle(account);

                double oldBalance = metadata.optDouble("old_balance", 0);
                double newBalance = metadata.optDouble("new_balance", 0);

                detalhe = String.format(
                        Locale.getDefault(),
                        "R$ %.2f → R$ %.2f",
                        oldBalance,
                        newBalance
                );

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

        return movimentacao;
    }

    private static String getTitle(JSONObject json) {

        if (json == null) {
            return null;
        }

        return json.optString("title", null);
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
