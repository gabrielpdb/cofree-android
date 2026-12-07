package com.example.cofree.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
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

    private static final String TAG = "CREDIT_CARD_EXPENSE";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final List<CartaoCredito> cartoes =
            new ArrayList<>();

    private final List<SelectOption> categorias =
            new ArrayList<>();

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

    private int categoriaOriginalId = -1;

    private String tituloOriginal = "";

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

        expenseRepository =
                new CreditCardExpenseRepository(this);

        cardRepository =
                new CreditCardRepository(this);

        apiClient = new ApiClient(this);

        expenseId = getIntent().getIntExtra(
                "credit_card_expense_id",
                -1
        );

        cardIdInicial = getIntent().getIntExtra(
                "card_id",
                -1
        );

        modoEdicao = expenseId > 0;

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

        buttonExcluir.setOnClickListener(
                v -> confirmarExclusao()
        );
    }

    private void configurarTela() {

        buttonExcluir.setVisibility(
                modoEdicao ? View.VISIBLE : View.GONE
        );

        if (modoEdicao) {

            android.widget.TextView headerTitle =
                    findViewById(R.id.header_title);

            if (headerTitle != null) {
                headerTitle.setText("Editar despesa");
            }
        }
    }

    // =========================================================
    // CARREGAMENTO INICIAL
    // =========================================================

    private void carregarDadosIniciais() {

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                carregarCategorias();
                carregarCartoes();

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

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

                Log.e(TAG, "Erro ao carregar dados iniciais", e);

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(
                            "Erro ao carregar os dados: "
                                    + e.getMessage()
                    );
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

        if (response == null || !response.isSuccessful()) {
            throw new Exception(
                    "Não foi possível carregar as categorias."
            );
        }

        JSONArray array = new JSONArray(response.getBody());

        categorias.clear();

        for (int i = 0; i < array.length(); i++) {

            JSONObject json = array.getJSONObject(i);

            int id = json.getInt("id");
            String nome = json.getString("title");

            categorias.add(
                    new SelectOption(id, nome)
            );
        }
    }

    private void carregarCartoes() throws Exception {

        ApiResponse response = cardRepository.getCards();

        if (response == null || !response.isSuccessful()) {
            throw new Exception(
                    "Não foi possível carregar os cartões."
            );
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

        SelectOption[] options =
                new SelectOption[cartoes.size()];

        for (int i = 0; i < cartoes.size(); i++) {

            CartaoCredito cartao = cartoes.get(i);

            options[i] = new SelectOption(
                    cartao.getId(),
                    cartao.getNome()
                            + " (" + cartao.getBandeira() + ")",
                    formatarMoeda(cartao.getLimiteDisponivel())
            );
        }

        inputCartao.setOptions(options);
    }

    // =========================================================
    // CARREGAMENTO DA DESPESA PARA EDIÇÃO
    // =========================================================

    private void carregarDespesa() {

        executor.execute(() -> {

            try {

                ApiResponse response =
                        expenseRepository.getExpense(expenseId);

                if (response == null || !response.isSuccessful()) {
                    throw new Exception(
                            "Não foi possível carregar a despesa."
                    );
                }

                JSONObject json =
                        new JSONObject(response.getBody());

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    preencherFormulario(json);
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar despesa", e);

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(
                            "Erro ao carregar despesa: "
                                    + e.getMessage()
                    );
                });
            }
        });
    }

    private void preencherFormulario(JSONObject json) {

        try {

            tituloOriginal = json.optString(
                    "title",
                    ""
            );

            categoriaOriginalId = json.optInt(
                    "expense_category_id",
                    -1
            );

            inputTitulo.setValue(tituloOriginal);

            inputValor.setValue(
                    formatarMoeda(
                            parseValor(json.opt("value"))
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

            // Trata observation nulo retornado pela API.
            // Se não existir observação, o campo fica vazio.
            String observacao = "";

            if (json.has("observation") && !json.isNull("observation")) {
                observacao = json.optString("observation", "");
            }

            inputObservacao.setValue(observacao);

            inputCategoria.setSelectedId(
                    categoriaOriginalId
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

            Log.e(TAG, "Erro ao preencher formulário", e);

            mostrarErro(
                    "Erro ao preencher os dados da despesa."
            );

            bloquearFormulario(false);
        }
    }

    /**
     * Se houver parcela paga, somente título e categoria
     * podem ser alterados nesta tela.
     */
    private void aplicarRegrasDeEdicao() {

        if (!possuiParcelaPaga) {
            return;
        }

        inputValor.setEnabled(false);
        inputParcelas.setEnabled(false);
        inputData.setEnabled(false);
        inputCartao.setEnabled(false);

        inputObservacao.setEnabled(false);

        Toast.makeText(
                this,
                "Esta despesa possui parcelas pagas. Somente nome e categoria podem ser alterados.",
                Toast.LENGTH_LONG
        ).show();
    }

    // =========================================================
    // SALVAR
    // =========================================================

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

        SelectOption categoriaSelecionada =
                inputCategoria.getSelectedOption();

        if (categoriaSelecionada == null) {
            mostrarErro("Selecione uma categoria.");
            return;
        }

        int categoriaId = categoriaSelecionada.getId();

        /*
         * Quando existem parcelas pagas, não enviamos
         * valor, data, cartão, quantidade de parcelas
         * ou observação.
         *
         * São utilizados os endpoints específicos de
         * alteração de nome e categoria.
         */
        if (modoEdicao && possuiParcelaPaga) {

            salvarAlteracaoComParcelasPagas(
                    titulo,
                    categoriaId
            );

            return;
        }

        double valor = converterValor(valorTexto);

        if (valor <= 0) {
            mostrarErro("Informe um valor válido.");
            return;
        }

        int parcelas;

        try {

            parcelas = Integer.parseInt(
                    parcelasTexto.trim()
            );

        } catch (Exception e) {

            mostrarErro(
                    "Informe uma quantidade válida de parcelas."
            );

            return;
        }

        if (parcelas <= 0) {
            mostrarErro(
                    "A quantidade de parcelas deve ser maior que zero."
            );
            return;
        }

        SelectOption cartaoSelecionado =
                inputCartao.getSelectedOption();

        if (cartaoSelecionado == null) {
            mostrarErro("Selecione um cartão.");
            return;
        }

        String dataISO =
                converterDataParaISO(dataTexto);

        if (dataISO == null) {
            mostrarErro("Informe uma data válida.");
            return;
        }

        int cartaoId = cartaoSelecionado.getId();

        JSONObject body = new JSONObject();

        try {

            body.put("title", titulo);
            body.put("value", valor);
            body.put("date", dataISO);
            body.put("observation", observacao);
            body.put("expense_category_id", categoriaId);
            body.put("card_id", cartaoId);
            body.put("installments_count", parcelas);
            body.put("is_shared", false);

        } catch (Exception e) {

            mostrarErro(
                    "Não foi possível preparar os dados."
            );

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

                    if (response != null && response.isSuccessful()) {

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

                        Log.e(
                                TAG,
                                "Erro ao salvar despesa: "
                                        + (response == null
                                        ? "Resposta vazia"
                                        : response.getBody())
                        );

                        mostrarErro(
                                mensagemErroApi(
                                        response,
                                        "Não foi possível salvar a despesa."
                                )
                        );
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao salvar despesa", e);

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(
                            "Erro ao salvar: " + e.getMessage()
                    );
                });
            }
        });
    }

    /**
     * Edição restrita quando há parcelas pagas.
     * <p>
     * PATCH /credit_card_expenses/:id/name
     * PATCH /credit_card_expenses/:id/category
     */
    private void salvarAlteracaoComParcelasPagas(
            String titulo,
            int categoriaId
    ) {

        boolean alterarNome =
                !titulo.equals(tituloOriginal);

        boolean alterarCategoria =
                categoriaId != categoriaOriginalId;

        if (!alterarNome && !alterarCategoria) {

            Toast.makeText(
                    this,
                    "Nenhuma alteração realizada.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                // Primeiro atualiza o nome, se necessário.
                if (alterarNome) {

                    JSONObject bodyNome = new JSONObject();

                    bodyNome.put("title", titulo);

                    ApiResponse responseNome = apiClient.request(
                            "/credit_card_expenses/"
                                    + expenseId
                                    + "/name",
                            "PATCH",
                            bodyNome
                    );

                    if (responseNome == null
                            || !responseNome.isSuccessful()) {

                        throw new Exception(
                                mensagemErroApi(
                                        responseNome,
                                        "Não foi possível atualizar o nome."
                                )
                        );
                    }
                }

                // Depois atualiza a categoria, se necessário.
                if (alterarCategoria) {

                    JSONObject bodyCategoria = new JSONObject();

                    bodyCategoria.put("category", categoriaId);

                    ApiResponse responseCategoria = apiClient.request(
                            "/credit_card_expenses/"
                                    + expenseId
                                    + "/category",
                            "PATCH",
                            bodyCategoria
                    );

                    if (responseCategoria == null
                            || !responseCategoria.isSuccessful()) {

                        throw new Exception(
                                mensagemErroApi(
                                        responseCategoria,
                                        "Não foi possível atualizar a categoria."
                                )
                        );
                    }
                }

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    Toast.makeText(
                            this,
                            "Despesa atualizada!",
                            Toast.LENGTH_SHORT
                    ).show();

                    setResult(RESULT_OK);
                    finish();
                });

            } catch (Exception e) {

                Log.e(
                        TAG,
                        "Erro ao atualizar despesa com parcelas pagas",
                        e
                );

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(e.getMessage());
                });
            }
        });
    }

    // =========================================================
    // EXCLUSÃO
    // =========================================================

    private void confirmarExclusao() {

        new AlertDialog.Builder(this)
                .setTitle("Excluir despesa")
                .setMessage(
                        "Tem certeza que deseja excluir esta despesa no crédito?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton(
                        "Excluir",
                        (dialog, which) -> excluirDespesa()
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

                    if (response != null && response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Despesa excluída!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        Log.e(
                                TAG,
                                "Erro ao excluir despesa: "
                                        + (response == null
                                        ? "Resposta vazia"
                                        : response.getBody())
                        );

                        mostrarErro(
                                mensagemErroApi(
                                        response,
                                        "Não foi possível excluir a despesa. Verifique se existem parcelas pagas."
                                )
                        );
                    }
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao excluir despesa", e);

                runOnUiThread(() -> {

                    bloquearFormulario(false);

                    mostrarErro(
                            "Erro ao excluir: " + e.getMessage()
                    );
                });
            }
        });
    }

    // =========================================================
    // DATAS
    // =========================================================

    private String converterDataParaISO(String data) {

        try {

            SimpleDateFormat formatoBR =
                    new SimpleDateFormat(
                            "dd/MM/yyyy",
                            Locale.getDefault()
                    );

            formatoBR.setLenient(false);

            Date date = formatoBR.parse(data);

            if (date == null) {
                return null;
            }

            SimpleDateFormat formatoISO =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            return formatoISO.format(date);

        } catch (Exception e) {

            return null;
        }
    }

    private String converterDataParaBrasileiro(String data) {

        try {

            SimpleDateFormat formatoISO =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            formatoISO.setLenient(false);

            Date date = formatoISO.parse(data);

            if (date == null) {
                return "";
            }

            SimpleDateFormat formatoBR =
                    new SimpleDateFormat(
                            "dd/MM/yyyy",
                            Locale.getDefault()
                    );

            return formatoBR.format(date);

        } catch (Exception e) {

            return "";
        }
    }

    // =========================================================
    // VALORES
    // =========================================================

    private double converterValor(String valor) {

        return parseValor(valor);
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

                texto = texto
                        .replace(".", "")
                        .replace(",", ".");

            } else {

                texto = texto.replaceAll("[^0-9.-]", "");
            }

            if (texto.isEmpty()) {
                return 0;
            }

            return Double.parseDouble(texto);

        } catch (Exception e) {

            Log.e(TAG, "Valor inválido: " + valor, e);

            return 0;
        }
    }

    private String formatarMoeda(double valor) {

        DecimalFormatSymbols symbols =
                new DecimalFormatSymbols(
                        new Locale("pt", "BR")
                );

        DecimalFormat format =
                new DecimalFormat("#,##0.00", symbols);

        return "R$ " + format.format(valor);
    }

    // =========================================================
    // FORMULÁRIO
    // =========================================================

    private void bloquearFormulario(boolean bloquear) {

        carregando = bloquear;

        boolean camposFinanceirosHabilitados =
                !bloquear && !possuiParcelaPaga;

        inputValor.setEnabled(
                camposFinanceirosHabilitados
        );

        inputTitulo.setEnabled(!bloquear);

        inputParcelas.setEnabled(
                camposFinanceirosHabilitados
        );

        inputData.setEnabled(
                camposFinanceirosHabilitados
        );

        inputObservacao.setEnabled(
                !bloquear && !possuiParcelaPaga
        );

        inputCategoria.setEnabled(!bloquear);

        inputCartao.setEnabled(
                camposFinanceirosHabilitados
        );

        buttonSalvar.setEnabled(!bloquear);

        buttonExcluir.setEnabled(!bloquear);
    }

    // =========================================================
    // ERROS
    // =========================================================

    private String mensagemErroApi(
            ApiResponse response,
            String mensagemPadrao
    ) {

        if (response == null) {
            return mensagemPadrao;
        }

        String body = response.getBody();

        if (body == null || body.trim().isEmpty()) {
            return mensagemPadrao
                    + " Código: "
                    + response.getStatusCode();
        }

        try {

            JSONObject json = new JSONObject(body);

            String mensagem = json.optString(
                    "message",
                    json.optString("error", "")
            );

            if (!mensagem.isEmpty()) {
                return mensagem;
            }

        } catch (Exception ignored) {
            // O corpo pode não ser JSON.
        }

        return mensagemPadrao
                + " Código: "
                + response.getStatusCode();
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
