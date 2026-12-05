package com.example.cofree.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cofree.R;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.CartaoCredito;
import com.example.cofree.model.SelectOption;
import com.example.cofree.repository.CreditCardExpenseRepository;
import com.example.cofree.repository.CreditCardRepository;
import com.example.cofree.ui.Input;
import com.example.cofree.ui.InputDate;
import com.example.cofree.ui.InputSelect;
import com.example.cofree.ui.InputTextArea;
import com.example.cofree.ui.TextButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreditCardExpense extends AppCompatActivity {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private final List<CartaoCredito> cartoes = new ArrayList<>();
    private final List<SelectOption> categorias = new ArrayList<>();
    private ImageView buttonBack;
    private Input inputValor;
    private Input inputTitulo;
    private Input inputParcelas;
    private InputDate inputData;
    private InputTextArea inputObservacao;
    private InputSelect inputCategoria;
    private InputSelect inputCartao;
    private TextButton buttonExcluir;
    private FloatingActionButton buttonSalvar;
    private CreditCardExpenseRepository expenseRepository;
    private CreditCardRepository cardRepository;
    private ApiClient apiClient;
    private int expenseId = -1;
    private int cardIdInicial = -1;

    private boolean modoEdicao = false;
    private boolean possuiParcelaPaga = false;
    private boolean carregando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_credit_card_expense);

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

        inicializarComponentes();

        expenseRepository = new CreditCardExpenseRepository(this);
        cardRepository = new CreditCardRepository(this);
        apiClient = new ApiClient(this);

        expenseId = getIntent().getIntExtra(
                "credit_card_expense_id",
                -1
        );

        cardIdInicial = getIntent().getIntExtra(
                "card_id",
                -1
        );

        modoEdicao = expenseId != -1;

        configurarTela();

        carregarDadosIniciais();
    }

    private void inicializarComponentes() {

        buttonBack = findViewById(R.id.button_back);

        inputValor = findViewById(R.id.input_valor);
        inputTitulo = findViewById(R.id.input_titulo);
        inputParcelas = findViewById(R.id.input_parcelas);

        inputData = findViewById(R.id.input_data);
        inputObservacao = findViewById(R.id.input_observacao);

        inputCategoria = findViewById(R.id.input_categoria);
        inputCartao = findViewById(R.id.input_cartao);

        buttonSalvar = findViewById(R.id.button_salvar);
        buttonExcluir = findViewById(R.id.button_excluir);

        buttonBack.setOnClickListener(v -> finish());

        buttonSalvar.setOnClickListener(v -> salvarDespesa());

        buttonExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void configurarTela() {

        if (modoEdicao) {
            buttonExcluir.setVisibility(View.VISIBLE);
        } else {
            buttonExcluir.setVisibility(View.GONE);
        }
    }

    private void carregarDadosIniciais() {

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                carregarCategorias();
                carregarCartoes();

                runOnUiThread(() -> {

                    preencherCategorias();
                    preencherCartoes();

                    if (modoEdicao) {
                        carregarDespesa();
                    } else {
                        if (cardIdInicial != -1) {
                            inputCartao.setSelectedId(cardIdInicial);
                        }

                        bloquearFormulario(false);
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    Toast.makeText(
                            this,
                            "Erro ao carregar os dados: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private void carregarCategorias() throws Exception {

        ApiResponse response = apiClient.request(
                "/expense_categories",
                "GET",
                null
        );

        if (!response.isSuccessful()) {
            throw new Exception("Não foi possível carregar as categorias.");
        }

        String body = response.getBody();

        JSONArray array = new JSONArray(body);

        categorias.clear();

        for (int i = 0; i < array.length(); i++) {

            JSONObject json = array.getJSONObject(i);

            int id = json.getInt("id");
            String nome = json.getString("title");

            categorias.add(new SelectOption(id, nome));
        }
    }

    private void carregarCartoes() throws Exception {

        ApiResponse response = cardRepository.getCards();

        if (!response.isSuccessful()) {
            throw new Exception("Não foi possível carregar os cartões.");
        }

        cartoes.clear();

        cartoes.addAll(
                cardRepository.parseCards(response.getBody())
        );
    }

    private void preencherCategorias() {

        SelectOption[] options = categorias.toArray(
                new SelectOption[0]
        );

        inputCategoria.setOptions(options);
    }

    private void preencherCartoes() {

        SelectOption[] options = new SelectOption[cartoes.size()];

        for (int i = 0; i < cartoes.size(); i++) {

            CartaoCredito cartao = cartoes.get(i);

            options[i] = new SelectOption(
                    cartao.getId(),
                    cartao.getNome() + " (" + cartao.getBandeira() + ")",
                    formatarMoeda(cartao.getLimiteDisponivel())
            );
        }

        inputCartao.setOptions(options);
    }

    private void carregarDespesa() {

        executor.execute(() -> {

            try {

                ApiResponse response = expenseRepository.getExpense(expenseId);

                if (!response.isSuccessful()) {
                    throw new Exception("Não foi possível carregar a despesa.");
                }

                JSONObject json = new JSONObject(response.getBody());

                runOnUiThread(() -> preencherFormulario(json));

            } catch (Exception e) {

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    Toast.makeText(
                            this,
                            "Erro ao carregar despesa: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private void preencherFormulario(JSONObject json) {

        try {

            inputTitulo.setValue(json.optString("title", ""));

            inputValor.setValue(
                    formatarMoeda(
                            json.optDouble("value", 0)
                    )
            );

            inputParcelas.setValue(
                    String.valueOf(
                            json.optInt("installments_count", 1)
                    )
            );

            inputData.setValue(
                    converterDataParaBrasileiro(
                            json.optString("date", "")
                    )
            );

            inputObservacao.setValue(
                    json.optString("observation", "")
            );

            inputCategoria.setSelectedId(
                    json.optInt("expense_category_id", -1)
            );

            inputCartao.setSelectedId(
                    json.optInt("card_id", -1)
            );

            possuiParcelaPaga = json.optBoolean(
                    "has_paid_installment",
                    false
            );

            aplicarRegrasDeEdicao();

            bloquearFormulario(false);

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Erro ao preencher os dados.",
                    Toast.LENGTH_SHORT
            ).show();

            bloquearFormulario(false);
        }
    }

    private void aplicarRegrasDeEdicao() {

        if (!possuiParcelaPaga) {
            return;
        }

        inputValor.setEnabled(false);
        inputParcelas.setEnabled(false);
        inputData.setEnabled(false);
        inputCartao.setEnabled(false);

        Toast.makeText(
                this,
                "Esta despesa possui parcelas pagas. Valor, data, cartão e parcelas não podem ser alterados.",
                Toast.LENGTH_LONG
        ).show();
    }

    private void salvarDespesa() {

        if (carregando) {
            return;
        }

        String titulo = inputTitulo.getValue().trim();
        String valorTexto = inputValor.getValue();
        String parcelasTexto = inputParcelas.getValue();
        String dataTexto = inputData.getValue();
        String observacao = inputObservacao.getValue();

        if (titulo.isEmpty()) {
            mostrarErro("Informe o título da despesa.");
            return;
        }

        double valor = converterValor(valorTexto);

        if (valor <= 0) {
            mostrarErro("Informe um valor válido.");
            return;
        }

        int parcelas;

        try {
            parcelas = Integer.parseInt(parcelasTexto.trim());
        } catch (Exception e) {
            mostrarErro("Informe uma quantidade válida de parcelas.");
            return;
        }

        if (parcelas <= 0) {
            mostrarErro("A quantidade de parcelas deve ser maior que zero.");
            return;
        }

        SelectOption categoriaSelecionada =
                inputCategoria.getSelectedOption();

        SelectOption cartaoSelecionado =
                inputCartao.getSelectedOption();

        if (categoriaSelecionada == null) {
            mostrarErro("Selecione uma categoria.");
            return;
        }

        if (cartaoSelecionado == null) {
            mostrarErro("Selecione um cartão.");
            return;
        }

        String dataISO = converterDataParaISO(dataTexto);

        if (dataISO == null) {
            mostrarErro("Informe uma data válida.");
            return;
        }

        int categoriaId = categoriaSelecionada.getId();
        int cartaoId = cartaoSelecionado.getId();

        if (modoEdicao && possuiParcelaPaga) {

            // A API permite apenas alteração de título e categoria
            // quando a despesa já possui parcelas pagas.

            salvarAlteracaoComParcelasPagas(
                    titulo,
                    valor,
                    dataISO,
                    observacao,
                    categoriaId,
                    cartaoId,
                    parcelas
            );

            return;
        }

        JSONObject body = new JSONObject();

        try {

            body.put("title", titulo);
            body.put("value", valor);
            body.put("date", dataISO);
            body.put("observation", observacao);
            body.put("expense_category_id", categoriaId);
            body.put("card_id", cartaoId);
            body.put("installments_count", parcelas);

            // O formulário atual não possui opção de compartilhamento.
            body.put("is_shared", false);

        } catch (Exception e) {

            mostrarErro("Não foi possível preparar os dados.");
            return;
        }

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                ApiResponse response;

                if (modoEdicao) {
                    response = expenseRepository.updateExpense(
                            expenseId,
                            body
                    );
                } else {
                    response = expenseRepository.createExpense(body);
                }

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                modoEdicao
                                        ? "Despesa atualizada!"
                                        : "Despesa cadastrada!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        mostrarErro(
                                "Não foi possível salvar a despesa."
                        );
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(
                            "Erro ao salvar: " + e.getMessage()
                    );
                });
            }
        });
    }

    private void salvarAlteracaoComParcelasPagas(
            String titulo,
            double valor,
            String data,
            String observacao,
            int categoriaId,
            int cartaoId,
            int parcelas
    ) {

        JSONObject body = new JSONObject();

        try {
            body.put("title", titulo);
            body.put("expense_category_id", categoriaId);
            body.put("observation", observacao);

        } catch (Exception e) {
            mostrarErro("Não foi possível preparar os dados.");
            return;
        }

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                ApiResponse response =
                        expenseRepository.updateExpense(expenseId, body);

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Despesa atualizada!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        mostrarErro(
                                "Não foi possível atualizar a despesa."
                        );
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(
                            "Erro ao atualizar: " + e.getMessage()
                    );
                });
            }
        });
    }

    private void confirmarExclusao() {

        new AlertDialog.Builder(this)
                .setTitle("Excluir despesa")
                .setMessage(
                        "Tem certeza que deseja excluir esta despesa no crédito?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) ->
                        excluirDespesa()
                )
                .show();
    }

    private void excluirDespesa() {

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                ApiResponse response =
                        expenseRepository.deleteExpense(expenseId);

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Despesa excluída!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        mostrarErro(
                                "Não foi possível excluir a despesa. Verifique se existem parcelas pagas."
                        );
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(
                            "Erro ao excluir: " + e.getMessage()
                    );
                });
            }
        });
    }

    private String converterDataParaISO(String data) {

        try {

            SimpleDateFormat formatoBR =
                    new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

            formatoBR.setLenient(false);

            Date date = formatoBR.parse(data);

            if (date == null) {
                return null;
            }

            SimpleDateFormat formatoISO =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            return formatoISO.format(date);

        } catch (Exception e) {
            return null;
        }
    }

    private String converterDataParaBrasileiro(String data) {

        try {

            SimpleDateFormat formatoISO =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            formatoISO.setLenient(false);

            Date date = formatoISO.parse(data);

            if (date == null) {
                return "";
            }

            SimpleDateFormat formatoBR =
                    new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

            return formatoBR.format(date);

        } catch (Exception e) {
            return "";
        }
    }

    private double converterValor(String valor) {

        if (valor == null || valor.trim().isEmpty()) {
            return 0;
        }

        try {

            String numeros = valor
                    .replace("R$", "")
                    .replace(".", "")
                    .replace(",", ".")
                    .replaceAll("[^0-9.]", "")
                    .trim();

            if (numeros.isEmpty()) {
                return 0;
            }

            return Double.parseDouble(numeros);

        } catch (Exception e) {
            return 0;
        }
    }

    private String formatarMoeda(double valor) {

        DecimalFormatSymbols symbols =
                new DecimalFormatSymbols(new Locale("pt", "BR"));

        DecimalFormat format =
                new DecimalFormat("#,##0.00", symbols);

        return "R$ " + format.format(valor);
    }

    private void bloquearFormulario(boolean bloquear) {

        carregando = bloquear;

        inputValor.setEnabled(!bloquear && !possuiParcelaPaga);
        inputTitulo.setEnabled(!bloquear);
        inputParcelas.setEnabled(!bloquear && !possuiParcelaPaga);
        inputData.setEnabled(!bloquear && !possuiParcelaPaga);
        inputObservacao.setEnabled(!bloquear);
        inputCategoria.setEnabled(!bloquear);
        inputCartao.setEnabled(!bloquear && !possuiParcelaPaga);

        buttonSalvar.setEnabled(!bloquear);
        buttonExcluir.setEnabled(!bloquear);
    }

    private void mostrarErro(String mensagem) {

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
