package com.example.cofree.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cofree.R;
import com.example.cofree.adapter.CreditCardExpenseAdapter;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.Conta;
import com.example.cofree.model.ItemListaMovimentacao;
import com.example.cofree.model.Movimentacao;
import com.example.cofree.model.SelectOption;
import com.example.cofree.repository.ContaRepository;
import com.example.cofree.repository.CreditCardExpenseRepository;
import com.example.cofree.ui.InputDate;
import com.example.cofree.ui.InputSelect;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Invoice extends AppCompatActivity {

    private static final String TAG = "INVOICE";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Locale localeBR = new Locale("pt", "BR");

    private ImageView buttonBack;
    private ImageView buttonFaturaAnterior;
    private ImageView buttonProximaFatura;

    private TextView textNomeCartao;
    private TextView textMesFatura;
    private TextView textValorFatura;
    private TextView textStatusFatura;
    private TextView textDataFechamento;
    private TextView textDataVencimento;
    private TextView textQuantidadeGastos;

    private RecyclerView recyclerGastos;

    private Button buttonPagarFatura;

    private CreditCardExpenseRepository expenseRepository;
    private ContaRepository contaRepository;

    private CreditCardExpenseAdapter adapter;

    private int cardId = -1;
    private int invoiceId = -1;

    private double valorFatura = 0;

    private boolean faturaPaga = false;
    private boolean solicitarPagamentoAoAbrir = false;
    private boolean dialogPagamentoExibido = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_invoice);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        cardId = getIntent().getIntExtra("card_id", -1);

        solicitarPagamentoAoAbrir =
                getIntent().getBooleanExtra(
                        "open_payment_dialog",
                        false
                );

        if (cardId <= 0) {

            Toast.makeText(
                    this,
                    "Não foi possível identificar o cartão.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        expenseRepository =
                new CreditCardExpenseRepository(this);

        contaRepository =
                new ContaRepository(this);

        inicializarViews();

        configurarRecyclerView();

        configurarBotoes();

        carregarFaturaAtual();
    }

    private void inicializarViews() {

        buttonBack = findViewById(R.id.button_back);

        buttonFaturaAnterior =
                findViewById(R.id.button_fatura_anterior);

        buttonProximaFatura =
                findViewById(R.id.button_proxima_fatura);

        textNomeCartao =
                findViewById(R.id.text_nome_cartao);

        textMesFatura =
                findViewById(R.id.text_mes_fatura);

        textValorFatura =
                findViewById(R.id.text_valor_fatura);

        textStatusFatura =
                findViewById(R.id.text_status_fatura);

        textDataFechamento =
                findViewById(R.id.text_data_fechamento);

        textDataVencimento =
                findViewById(R.id.text_data_vencimento);

        textQuantidadeGastos =
                findViewById(R.id.text_quantidade_gastos);

        recyclerGastos =
                findViewById(R.id.recycler_gastos_fatura);

        buttonPagarFatura =
                findViewById(R.id.button_pagar_fatura);
    }


    private void configurarRecyclerView() {

        recyclerGastos.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // Permite que a lista tenha rolagem independente.
        recyclerGastos.setNestedScrollingEnabled(true);

        recyclerGastos.setHasFixedSize(false);

        adapter = new CreditCardExpenseAdapter(
                this,
                new ArrayList<>(),
                this::abrirDetalhesDespesa
        );

        recyclerGastos.setAdapter(adapter);
    }


    private void configurarBotoes() {

        buttonBack.setOnClickListener(v -> finish());

        buttonFaturaAnterior.setOnClickListener(
                v -> navegarFaturaAnterior()
        );

        buttonProximaFatura.setOnClickListener(
                v -> navegarProximaFatura()
        );

        // Clicar no mês retorna à fatura atual.
        textMesFatura.setOnClickListener(
                v -> carregarFaturaAtual()
        );

        buttonPagarFatura.setOnClickListener(
                v -> abrirDialogPagamento()
        );
    }

    private void carregarFaturaAtual() {

        executarConsultaFatura(
                () -> expenseRepository.getCurrentInvoice(cardId),
                "Não foi possível carregar a fatura atual."
        );
    }

    private void navegarFaturaAnterior() {

        if (invoiceId <= 0) {
            return;
        }

        int idAtual = invoiceId;

        executarConsultaFatura(
                () -> expenseRepository.getPreviousInvoice(idAtual),
                "Não foi possível carregar a fatura anterior."
        );
    }

    private void navegarProximaFatura() {

        if (invoiceId <= 0) {
            return;
        }

        int idAtual = invoiceId;

        executarConsultaFatura(
                () -> expenseRepository.getNextInvoice(idAtual),
                "Não foi possível carregar a próxima fatura."
        );
    }

    private void executarConsultaFatura(
            InvoiceRequest request,
            String mensagemErro
    ) {

        executor.execute(() -> {

            try {

                ApiResponse response = request.executar();

                if (response == null) {
                    mostrarErro(mensagemErro);
                    return;
                }

                if (!response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro HTTP " + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    mostrarErro(
                            mensagemErro + " Código: "
                                    + response.getStatusCode()
                    );

                    return;
                }

                String body = response.getBody();

                if (body == null || body.trim().isEmpty()
                        || body.trim().equals("null")) {

                    mostrarErro(mensagemErro);
                    return;
                }

                JSONObject json = new JSONObject(body);

                int novoInvoiceId = json.optInt("id", -1);

                if (novoInvoiceId <= 0) {

                    mostrarErro(
                            "A resposta não contém um ID válido de fatura."
                    );

                    return;
                }

                String nomeCartao =
                        json.optString("card", "Cartão de crédito");

                String referencia =
                        json.optString("reference_month", "");

                String fechamento =
                        json.optString("close_date", "");

                String vencimento =
                        json.optString("due_date", "");

                boolean paga =
                        json.optBoolean("is_paid", false);

                double valor =
                        parseValor(json.opt("value"));

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    invoiceId = novoInvoiceId;
                    valorFatura = valor;
                    faturaPaga = paga;

                    atualizarDadosFatura(
                            nomeCartao,
                            referencia,
                            fechamento,
                            vencimento,
                            valor,
                            paga
                    );

                    carregarGastosFatura(invoiceId);

                    if (solicitarPagamentoAoAbrir
                            && !dialogPagamentoExibido) {

                        dialogPagamentoExibido = true;
                        solicitarPagamentoAoAbrir = false;

                        if (!paga) {
                            buttonPagarFatura.post(
                                    this::abrirDialogPagamento
                            );
                        }
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro na consulta da fatura", e);

                mostrarErro(
                        mensagemErro + " " + e.getMessage()
                );
            }
        });
    }

    private void atualizarDadosFatura(
            String nomeCartao,
            String referencia,
            String fechamento,
            String vencimento,
            double valor,
            boolean paga
    ) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        textNomeCartao.setText(nomeCartao);

        textMesFatura.setText(
                formatarMesReferencia(referencia)
        );

        textValorFatura.setText(
                formatarMoeda(valor)
        );

        textStatusFatura.setText(
                paga ? "Paga" : "Em aberto"
        );

        textDataFechamento.setText(
                formatarData(fechamento)
        );

        textDataVencimento.setText(
                formatarData(vencimento)
        );

        buttonPagarFatura.setEnabled(!paga);

        buttonPagarFatura.setText(
                paga ? "Fatura paga" : "Pagar fatura"
        );
    }

    private void carregarGastosFatura(int idFatura) {

        executor.execute(() -> {

            try {

                ApiResponse response =
                        expenseRepository.getInstallmentsByInvoice(idFatura);

                if (response == null) {

                    mostrarErro(
                            "Não foi possível carregar os gastos da fatura."
                    );

                    return;
                }

                if (!response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro ao carregar parcelas. HTTP "
                                    + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar gastos. Código: "
                                    + response.getStatusCode()
                    );

                    return;
                }

                List<Movimentacao> gastos =
                        parseGastosFatura(response.getBody());

                List<ItemListaMovimentacao> itens =
                        agruparPorData(gastos);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    adapter = new CreditCardExpenseAdapter(
                            this,
                            itens,
                            this::abrirDetalhesDespesa
                    );

                    recyclerGastos.setAdapter(adapter);

                    atualizarQuantidadeGastos(gastos.size());
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar gastos da fatura", e);

                mostrarErro(
                        "Erro ao carregar gastos: " + e.getMessage()
                );
            }
        });
    }

    private List<Movimentacao> parseGastosFatura(String body)
            throws JSONException {

        List<Movimentacao> gastos = new ArrayList<>();

        if (body == null || body.trim().isEmpty()) {
            return gastos;
        }

        JSONArray grupos = new JSONArray(body);

        for (int i = 0; i < grupos.length(); i++) {

            JSONObject grupo = grupos.optJSONObject(i);

            if (grupo == null) {
                continue;
            }

            String dataGrupo =
                    grupo.optString("date", "");

            JSONArray transacoes =
                    grupo.optJSONArray("transactions");

            if (transacoes == null) {
                continue;
            }

            for (int j = 0; j < transacoes.length(); j++) {

                JSONObject transacao =
                        transacoes.optJSONObject(j);

                if (transacao != null) {

                    adicionarGasto(
                            transacao,
                            gastos,
                            dataGrupo
                    );
                }
            }
        }

        gastos.sort(
                Comparator.comparing(
                        Movimentacao::getData
                ).reversed()
        );

        return gastos;
    }

    private void adicionarGasto(
            JSONObject transacao,
            List<Movimentacao> gastos,
            String dataGrupo
    ) {

        int expenseId = transacao.optInt(
                "credit_card_expense_id",
                -1
        );

        if (expenseId <= 0) {
            return;
        }

        String titulo = transacao.optString(
                "expense_title",
                "Despesa"
        );

        double valor = parseValor(
                transacao.opt("value")
        );

        String data = transacao.optString(
                "date",
                ""
        );

        if (data.isEmpty() || data.equals("null")) {
            data = dataGrupo;
        }

        if (data == null || data.isEmpty() || data.equals("null")) {
            return;
        }

        if (data.length() >= 10) {
            data = data.substring(0, 10);
        }

        try {

            LocalDate.parse(
                    data,
                    DateTimeFormatter.ISO_LOCAL_DATE
            );

        } catch (DateTimeParseException e) {

            Log.e(TAG, "Data inválida na parcela: " + data);
            return;
        }

        if (valor <= 0) {
            return;
        }

        String categoria = transacao.optString(
                "category",
                ""
        );

        String cartao = transacao.optString(
                "card",
                ""
        );

        int numeroParcela = transacao.optInt(
                "number",
                1
        );

        int quantidadeParcelas = transacao.optInt(
                "installments_count",
                1
        );

        String descricaoParcelas =
                quantidadeParcelas > 1
                        ? "Parcela " + numeroParcela
                          + " de " + quantidadeParcelas
                        : "À vista";

        Movimentacao movimentacao = new Movimentacao(
                Movimentacao.Tipo.CREDITO,
                titulo,
                valor,
                data,
                categoria,
                cartao,
                null,
                descricaoParcelas,
                null
        );

        movimentacao.setId(expenseId);

        gastos.add(movimentacao);
    }

    private List<ItemListaMovimentacao> agruparPorData(
            List<Movimentacao> gastos
    ) {

        List<ItemListaMovimentacao> itens =
                new ArrayList<>();

        DateTimeFormatter formatoEntrada =
                DateTimeFormatter.ISO_LOCAL_DATE;

        DateTimeFormatter formatoSaida =
                DateTimeFormatter.ofPattern(
                        "EEEE, dd 'de' MMMM",
                        localeBR
                );

        String ultimaData = null;

        for (Movimentacao gasto : gastos) {

            if (!gasto.getData().equals(ultimaData)) {

                LocalDate data = LocalDate.parse(
                        gasto.getData(),
                        formatoEntrada
                );

                String dataFormatada =
                        formatoSaida.format(data);

                dataFormatada =
                        dataFormatada.substring(0, 1).toUpperCase(
                                localeBR
                        ) + dataFormatada.substring(1);

                itens.add(
                        new ItemListaMovimentacao(dataFormatada)
                );

                ultimaData = gasto.getData();
            }

            itens.add(
                    new ItemListaMovimentacao(gasto)
            );
        }

        return itens;
    }

    private void atualizarQuantidadeGastos(int quantidade) {

        textQuantidadeGastos.setText(
                quantidade == 1
                        ? "1 compra"
                        : quantidade + " compras"
        );
    }

    private void abrirDetalhesDespesa(Movimentacao movimentacao) {

        if (movimentacao == null || movimentacao.getId() <= 0) {

            Toast.makeText(
                    this,
                    "Não foi possível identificar a despesa.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent = new Intent(
                this,
                CreditCardExpenseDetails.class
        );

        intent.putExtra(
                "expense_id",
                movimentacao.getId()
        );

        startActivity(intent);
    }

    /**
     * Abre o modal e carrega as contas disponíveis.
     */
    private void abrirDialogPagamento() {

        if (faturaPaga) {

            Toast.makeText(
                    this,
                    "Esta fatura já está paga.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (invoiceId <= 0) {

            Toast.makeText(
                    this,
                    "Não foi possível identificar a fatura.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        View dialogView = getLayoutInflater()
                .inflate(R.layout.dialog_pagar_fatura, null);

        TextView valorFaturaView =
                dialogView.findViewById(R.id.dialog_valor_fatura);

        InputDate inputData =
                dialogView.findViewById(R.id.input_data);

        InputSelect inputConta =
                dialogView.findViewById(R.id.input_conta);

        valorFaturaView.setText(
                formatarMoeda(valorFatura)
        );

        androidx.appcompat.app.AlertDialog dialog =
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Pagar fatura")
                        .setView(dialogView)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Confirmar pagamento", null)
                        .create();

        dialog.setOnShowListener(ignored -> {

            Drawable fundo =
                    androidx.appcompat.content.res.AppCompatResources.getDrawable(
                            this,
                            R.drawable.bg_dialog_cofree
                    );

            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(fundo);
            }

            Button cancelar = dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE
            );

            cancelar.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.text_secondary
                    )
            );

            Button confirmar = dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE
            );

            confirmar.setTextColor(
                    ContextCompat.getColor(
                            this,
                            R.color.text_primary
                    )
            );

            confirmar.setBackgroundTintList(
                    ColorStateList.valueOf(
                            ContextCompat.getColor(
                                    this,
                                    R.color.green_cofree
                            )
                    )
            );

            confirmar.setEnabled(false);

            confirmar.setOnClickListener(v -> {

                SelectOption selecionada =
                        inputConta.getSelectedOption();

                if (selecionada == null || selecionada.getId() <= 0) {

                    Toast.makeText(
                            this,
                            "Selecione a conta utilizada.",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                String data = converterDataParaApi(
                        inputData.getValue()
                );

                if (data == null) {

                    Toast.makeText(
                            this,
                            "Informe uma data de pagamento válida.",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                confirmar.setEnabled(false);

                pagarFatura(
                        invoiceId,
                        selecionada.getId(),
                        data,
                        dialog
                );
            });

            carregarContasPagamento(
                    inputConta,
                    confirmar
            );
        });

        dialog.show();
    }

    /**
     * Busca as contas cadastradas e preenche o InputSelect.
     */
    private void carregarContasPagamento(
            InputSelect inputConta,
            Button buttonConfirmar
    ) {

        executor.execute(() -> {

            try {

                ApiResponse response =
                        contaRepository.getAccounts();

                if (response == null) {

                    mostrarErro(
                            "Não foi possível carregar as contas."
                    );

                    runOnUiThread(() ->
                            buttonConfirmar.setEnabled(false)
                    );

                    return;
                }

                if (!response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro ao carregar contas. HTTP "
                                    + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar contas. Código: "
                                    + response.getStatusCode()
                    );

                    runOnUiThread(() ->
                            buttonConfirmar.setEnabled(false)
                    );

                    return;
                }

                List<Conta> contas =
                        contaRepository.parseAccounts(
                                response.getBody()
                        );

                List<SelectOption> opcoes =
                        new ArrayList<>();

                for (Conta conta : contas) {

                    String saldo = formatarMoeda(
                            conta.getSaldo()
                    );

                    opcoes.add(
                            new SelectOption(
                                    conta.getId(),
                                    conta.getNome(),
                                    saldo
                            )
                    );
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (opcoes.isEmpty()) {

                        buttonConfirmar.setEnabled(false);

                        Toast.makeText(
                                this,
                                "Nenhuma conta cadastrada.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    inputConta.setOptions(
                            opcoes.toArray(
                                    new SelectOption[0]
                            )
                    );

                    // Seleciona a primeira conta por padrão.
                    inputConta.setSelectedId(
                            opcoes.get(0).getId()
                    );

                    buttonConfirmar.setEnabled(true);
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar contas", e);

                runOnUiThread(() ->
                        buttonConfirmar.setEnabled(false)
                );

                mostrarErro(
                        "Erro ao carregar contas: " + e.getMessage()
                );
            }
        });
    }

    /**
     * Converte a data do InputDate para yyyy-MM-dd.
     */
    private String converterDataParaApi(String data) {

        if (data == null || data.trim().isEmpty()) {
            return null;
        }

        String valor = data.trim();

        try {

            return LocalDate.parse(
                    valor,
                    DateTimeFormatter.ISO_LOCAL_DATE
            ).toString();

        } catch (DateTimeParseException ignored) {
        }

        try {

            return LocalDate.parse(
                    valor,
                    DateTimeFormatter.ofPattern("dd/MM/yyyy")
            ).format(
                    DateTimeFormatter.ISO_LOCAL_DATE
            );

        } catch (DateTimeParseException ignored) {
        }

        return null;
    }

    /**
     * Envia o pagamento da fatura à API.
     */
    private void pagarFatura(
            int idFatura,
            int idConta,
            String data,
            androidx.appcompat.app.AlertDialog dialog
    ) {

        executor.execute(() -> {

            try {

                ApiResponse response =
                        expenseRepository.payInvoice(
                                idFatura,
                                idConta,
                                data
                        );

                if (response == null) {

                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            dialog.dismiss();

                            mostrarErro(
                                    "Não foi possível realizar o pagamento."
                            );
                        }
                    });

                    return;
                }

                if (!response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro ao pagar fatura. HTTP "
                                    + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            dialog.dismiss();

                            mostrarErro(
                                    "Erro ao pagar fatura. Código: "
                                            + response.getStatusCode()
                            );
                        }
                    });

                    return;
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    dialog.dismiss();

                    Toast.makeText(
                            this,
                            "Fatura paga com sucesso!",
                            Toast.LENGTH_LONG
                    ).show();

                    carregarFaturaAtual();
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao pagar fatura", e);

                runOnUiThread(() -> {

                    if (!isFinishing() && !isDestroyed()) {
                        dialog.dismiss();

                        mostrarErro(
                                "Erro ao realizar pagamento: "
                                        + e.getMessage()
                        );
                    }
                });
            }
        });
    }

    private String formatarMesReferencia(String referencia) {

        if (referencia == null || referencia.trim().isEmpty()) {
            return "Fatura atual";
        }

        try {

            YearMonth mes = YearMonth.parse(
                    referencia,
                    DateTimeFormatter.ofPattern("MM/yyyy")
            );

            DateTimeFormatter formato =
                    DateTimeFormatter.ofPattern(
                            "MMMM 'de' yyyy",
                            localeBR
                    );

            String resultado = mes.format(formato);

            return resultado.substring(0, 1).toUpperCase(localeBR)
                    + resultado.substring(1);

        } catch (DateTimeParseException e) {

            Log.e(TAG, "Referência inválida: " + referencia);

            return referencia;
        }
    }

    private String formatarData(String data) {

        if (data == null || data.trim().isEmpty()
                || data.equals("null")) {

            return "Não informado";
        }

        try {

            LocalDate localDate = LocalDate.parse(
                    data.substring(0, 10),
                    DateTimeFormatter.ISO_LOCAL_DATE
            );

            return localDate.format(
                    DateTimeFormatter.ofPattern("dd/MM/yyyy")
            );

        } catch (DateTimeParseException e) {

            Log.e(TAG, "Data inválida: " + data);

            return data;
        }
    }

    private String formatarMoeda(double valor) {

        NumberFormat formato =
                NumberFormat.getCurrencyInstance(localeBR);

        return formato.format(valor);
    }

    private double parseValor(Object valor) {

        if (valor == null) {
            return 0;
        }

        try {

            if (valor instanceof Number) {
                return ((Number) valor).doubleValue();
            }

            String texto = valor.toString()
                    .replace("R$", "")
                    .replace(" ", "")
                    .trim();

            if (texto.contains(",")) {
                texto = texto.replace(".", "")
                        .replace(",", ".");
            }

            return Double.parseDouble(texto);

        } catch (NumberFormatException e) {

            Log.e(TAG, "Valor inválido: " + valor);

            return 0;
        }
    }

    private void mostrarErro(String mensagem) {

        runOnUiThread(() -> {

            if (!isFinishing() && !isDestroyed()) {

                Toast.makeText(
                        this,
                        mensagem,
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.shutdown();
    }

    private interface InvoiceRequest {
        ApiResponse executar() throws Exception;
    }
}
