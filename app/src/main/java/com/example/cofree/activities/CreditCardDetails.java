package com.example.cofree.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cofree.R;
import com.example.cofree.adapter.CreditCardExpenseAdapter;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.CartaoCredito;
import com.example.cofree.model.ItemListaMovimentacao;
import com.example.cofree.model.Movimentacao;
import com.example.cofree.repository.CreditCardExpenseRepository;
import com.example.cofree.repository.CreditCardRepository;
import com.example.cofree.ui.TextButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreditCardDetails extends AppCompatActivity {

    private static final String TAG = "CREDIT_CARD_DETAILS";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Locale localeBR = new Locale("pt", "BR");

    private ImageView buttonBack;
    private ImageView buttonEditCard;
    private ImageView buttonNewCreditExpense;

    private TextButton buttonVerFatura;
    private TextButton buttonPagarFatura;

    private TextView txtCardName;
    private TextView txtTotalFatura;
    private TextView txtDisponivelFatura;
    private TextView txtVencimentoFatura;

    private RecyclerView recyclerGastos;

    private CreditCardExpenseAdapter adapter;

    private CreditCardExpenseRepository expenseRepository;
    private CreditCardRepository cardRepository;

    private int cardId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_credit_card_details);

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

        if (cardId == -1) {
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

        cardRepository =
                new CreditCardRepository(this);

        inicializarViews();
        configurarRecyclerView();
        configurarBotoes();
    }

    private void inicializarViews() {
        buttonBack = findViewById(R.id.button_back);

        buttonEditCard = findViewById(R.id.button_edit_card);

        buttonNewCreditExpense =
                findViewById(R.id.button_new_credit_expense);

        buttonVerFatura =
                findViewById(R.id.button_ver_fatura);

        buttonPagarFatura =
                findViewById(R.id.button_pagar_fatura);

        txtCardName =
                findViewById(R.id.txt_card_name);

        txtTotalFatura =
                findViewById(R.id.txt_total_fatura);

        txtDisponivelFatura =
                findViewById(R.id.txt_disponivel_fatura);

        txtVencimentoFatura =
                findViewById(R.id.txt_vencimento_fatura);

        recyclerGastos =
                findViewById(R.id.recycler_gastos_credito);
    }

    private void configurarRecyclerView() {
        recyclerGastos.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new CreditCardExpenseAdapter(
                this,
                new ArrayList<>(),
                this::abrirDetalhesDespesa
        );

        recyclerGastos.setAdapter(adapter);
    }

    private void configurarBotoes() {
        buttonBack.setOnClickListener(v -> finish());

        buttonEditCard.setOnClickListener(v -> {
            Intent intent = new Intent(
                    this,
                    CreditCard.class
            );

            intent.putExtra("card_id", cardId);

            startActivity(intent);
        });

        buttonNewCreditExpense.setOnClickListener(v -> {
            Intent intent = new Intent(
                    this,
                    CreditCardExpense.class
            );

            intent.putExtra("card_id", cardId);

            startActivity(intent);
        });

        buttonVerFatura.setOnClickListener(v ->
                abrirFatura(false)
        );

        buttonPagarFatura.setOnClickListener(v ->
                abrirFatura(true)
        );
    }

    /**
     * Abre a tela de fatura.
     * <p>
     * Se solicitarPagamento for true,
     * o diálogo de pagamento será aberto
     * depois que a fatura atual for carregada.
     */
    private void abrirFatura(boolean solicitarPagamento) {
        Intent intent = new Intent(
                this,
                Invoice.class
        );

        intent.putExtra("card_id", cardId);

        intent.putExtra(
                "open_payment_dialog",
                solicitarPagamento
        );

        startActivity(intent);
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

    @Override
    protected void onResume() {
        super.onResume();

        if (cardId != -1 && cardRepository != null) {
            carregarCartao();
            carregarDespesas();
        }
    }

    /**
     * Busca os cartões na API e localiza o cartão
     * correspondente ao ID recebido pela Activity.
     */
    private void carregarCartao() {
        executor.execute(() -> {
            try {
                ApiResponse response =
                        cardRepository.getCards();

                if (response == null) {
                    mostrarErro(
                            "Não foi possível carregar o cartão."
                    );
                    return;
                }

                if (!response.isSuccessful()) {
                    Log.e(
                            TAG,
                            "Erro ao carregar cartão. HTTP "
                                    + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar cartão. Código: "
                                    + response.getStatusCode()
                    );

                    return;
                }

                String body = response.getBody();

                Log.d(TAG, "Resposta dos cartões: " + body);

                List<CartaoCredito> cartoes =
                        cardRepository.parseCards(body);

                CartaoCredito cartaoEncontrado = null;

                for (CartaoCredito cartao : cartoes) {
                    if (cartao.getId() == cardId) {
                        cartaoEncontrado = cartao;
                        break;
                    }
                }

                if (cartaoEncontrado == null) {
                    mostrarErro("Cartão não encontrado.");
                    return;
                }

                CartaoCredito cartao = cartaoEncontrado;

                runOnUiThread(() ->
                        atualizarDadosCartao(cartao)
                );

            } catch (Exception e) {
                Log.e(TAG, "Erro ao carregar dados do cartão", e);

                mostrarErro(
                        "Erro ao carregar cartão: " + e.getMessage()
                );
            }
        });
    }

    /**
     * Atualiza os campos da tela com os dados reais
     * retornados pela API.
     */
    private void atualizarDadosCartao(CartaoCredito cartao) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        txtCardName.setText(cartao.getNome());

        txtTotalFatura.setText(
                formatarMoeda(cartao.getLimiteUsado())
        );

        txtDisponivelFatura.setText(
                "Disponível: "
                        + formatarMoeda(cartao.getLimiteDisponivel())
        );

        txtVencimentoFatura.setText(
                "Vencimento não informado"
        );

        Log.d(
                TAG,
                "Cartão carregado: "
                        + cartao.getNome()
                        + " | Limite total: "
                        + cartao.getLimiteTotal()
                        + " | Limite usado: "
                        + cartao.getLimiteUsado()
                        + " | Limite disponível: "
                        + cartao.getLimiteDisponivel()
        );
    }

    private String formatarMoeda(double valor) {
        NumberFormat formato =
                NumberFormat.getCurrencyInstance(localeBR);

        return formato.format(valor);
    }

    /**
     * Carrega as despesas do cartão.
     */
    private void carregarDespesas() {
        executor.execute(() -> {
            try {
                ApiResponse response =
                        expenseRepository.getExpensesByCard(cardId);

                if (response == null) {
                    mostrarErro(
                            "Não foi possível carregar as despesas."
                    );
                    return;
                }

                if (!response.isSuccessful()) {
                    Log.e(
                            TAG,
                            "Erro HTTP " + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar despesas. Código: "
                                    + response.getStatusCode()
                    );

                    return;
                }

                String body = response.getBody();

                Log.d(TAG, "Resposta das despesas: " + body);

                List<Movimentacao> gastos =
                        parseDespesas(body);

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

                    if (itens.isEmpty()) {
                        Toast.makeText(
                                this,
                                "Nenhuma despesa encontrada neste cartão.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Erro ao carregar despesas", e);

                mostrarErro(
                        "Erro ao carregar despesas: " + e.getMessage()
                );
            }
        });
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

    /**
     * Interpreta a resposta agrupada da API de despesas.
     */
    private List<Movimentacao> parseDespesas(String body)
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
                    grupo.optString("date", null);

            JSONArray transacoes =
                    grupo.optJSONArray("transactions");

            if (transacoes == null) {
                Log.w(
                        TAG,
                        "Grupo sem propriedade transactions: " + grupo
                );

                continue;
            }

            for (int j = 0; j < transacoes.length(); j++) {
                JSONObject despesa =
                        transacoes.optJSONObject(j);

                if (despesa != null) {
                    adicionarDespesa(
                            despesa,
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

    /**
     * Converte uma despesa da API em Movimentacao.
     */
    private void adicionarDespesa(
            JSONObject despesa,
            List<Movimentacao> gastos,
            String dataGrupo
    ) {
        int id = despesa.optInt("id", -1);

        if (id <= 0) {
            Log.w(
                    TAG,
                    "Despesa sem ID válido: " + despesa
            );
            return;
        }

        String titulo = despesa.optString(
                "title",
                "Despesa"
        );

        double valor = parseValor(
                despesa.opt("value")
        );

        String data = despesa.optString(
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
            Log.e(TAG, "Data inválida na despesa: " + data);
            return;
        }

        if (valor <= 0) {
            return;
        }

        String categoria = despesa.optString(
                "category",
                ""
        );

        String cartao = despesa.optString(
                "card",
                ""
        );

        int parcelas = despesa.optInt(
                "installments_count",
                1
        );

        String descricaoParcelas =
                parcelas > 1
                        ? "Parcelado em " + parcelas + " vezes"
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

        movimentacao.setId(id);

        gastos.add(movimentacao);
    }

    /**
     * Converte valores recebidos como String ou Number.
     */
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

    /**
     * Agrupa as despesas por data para exibição no RecyclerView.
     */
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
