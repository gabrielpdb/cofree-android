package com.example.cofree.activities;

import android.content.Intent;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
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
import com.example.cofree.adapter.MovimentacaoAdapter;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.ItemListaMovimentacao;
import com.example.cofree.model.Movimentacao;
import com.example.cofree.model.PatrimonyDataPoint;
import com.example.cofree.ui.PatrimonyLineChartView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Home extends AppCompatActivity {

    private static final String TAG = "HOME";

    private final ExecutorService executor =
            Executors.newFixedThreadPool(3);

    private final List<ItemListaMovimentacao> itensUltimosLancamentos =
            new ArrayList<>();

    private final Locale localeBR = new Locale("pt", "BR");

    private final NumberFormat formatoMoeda =
            NumberFormat.getCurrencyInstance(localeBR);

    private TextView txtSaldo;
    private TextView txtNomeUsuario;
    private TextView txtTotalReceitas;
    private TextView txtTotalDespesas;

    private ImageView buttonOcultarSaldo;

    private RecyclerView recyclerUltimosLancamentos;

    private MovimentacaoAdapter movimentacaoAdapter;

    private boolean saldoOculto = false;
    private double patrimonioAtual = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);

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

        configurarViews();
        configurarLoading();
        configurarPatrimonio();
        configurarGrafico();
        configurarUltimosLancamentos();
        configurarNavegacao();

        carregarDadosHome();
    }

    // ---------------------------------------------------------
    // CONFIGURAÇÃO DAS VIEWS
    // ---------------------------------------------------------

    private void configurarViews() {

        txtNomeUsuario = findViewById(R.id.nome_usuario);

        txtSaldo = findViewById(R.id.txt_saldo);

        txtTotalReceitas =
                findViewById(R.id.txt_total_receitas);

        txtTotalDespesas =
                findViewById(R.id.txt_total_despesas);

        buttonOcultarSaldo =
                findViewById(R.id.button_ocultar_saldo);

        recyclerUltimosLancamentos =
                findViewById(R.id.recycler_ultimos_lancamentos);
    }

    // ---------------------------------------------------------
    // LOADING COM BLUR
    // ---------------------------------------------------------

    private void configurarLoading() {

        // Substitui os valores fictícios por placeholders.
        txtNomeUsuario.setText("...");
        txtSaldo.setText("R$ •••••••");
        txtTotalReceitas.setText("R$ •••••");
        txtTotalDespesas.setText("R$ •••••");

        // Aplica o efeito de carregamento.
        aplicarLoading(txtNomeUsuario, true);
        aplicarLoading(txtSaldo, true);
        aplicarLoading(txtTotalReceitas, true);
        aplicarLoading(txtTotalDespesas, true);
        aplicarLoading(recyclerUltimosLancamentos, true);
    }

    private void aplicarLoading(View view, boolean carregando) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            if (carregando) {

                view.setRenderEffect(
                        RenderEffect.createBlurEffect(
                                8f,
                                8f,
                                Shader.TileMode.CLAMP
                        )
                );

            } else {

                view.setRenderEffect(null);
            }

        } else {

            // Alternativa para Android 9, 10 e 11.
            view.setAlpha(carregando ? 0.35f : 1f);
        }
    }

    // ---------------------------------------------------------
    // PATRIMÔNIO
    // ---------------------------------------------------------

    private void configurarPatrimonio() {

        buttonOcultarSaldo.setOnClickListener(v -> {

            saldoOculto = !saldoOculto;

            atualizarExibicaoPatrimonio();
        });
    }

    private void atualizarExibicaoPatrimonio() {

        if (saldoOculto) {

            txtSaldo.setText("R$ •••••••");

            buttonOcultarSaldo.setImageResource(
                    R.drawable.ic_visibility
            );

            buttonOcultarSaldo.setContentDescription(
                    "Exibir patrimônio"
            );

        } else {

            txtSaldo.setText(
                    formatoMoeda.format(patrimonioAtual)
            );

            buttonOcultarSaldo.setImageResource(
                    R.drawable.ic_visibility_off
            );

            buttonOcultarSaldo.setContentDescription(
                    "Ocultar patrimônio"
            );
        }
    }

    private void carregarPatrimonio() throws Exception {

        ApiClient apiClient = new ApiClient(Home.this);

        ApiResponse response = apiClient.request(
                "/transactions/balance",
                "GET",
                null
        );

        if (!response.isSuccessful()) {
            throw new Exception(
                    "Erro ao consultar patrimônio: "
                            + response.getBody()
            );
        }

        String body = response.getBody();

        double patrimonio = Double.parseDouble(
                body.replace("\"", "").trim()
        );

        runOnUiThread(() -> {

            patrimonioAtual = patrimonio;

            atualizarExibicaoPatrimonio();

            aplicarLoading(txtSaldo, false);
        });
    }

    // ---------------------------------------------------------
    // USUÁRIO
    // ---------------------------------------------------------

    private void carregarUsuario() throws Exception {

        ApiClient apiClient = new ApiClient(Home.this);

        ApiResponse response = apiClient.request(
                "/users/info",
                "GET",
                null
        );

        if (!response.isSuccessful()) {
            throw new Exception(
                    "Erro ao consultar usuário: "
                            + response.getBody()
            );
        }

        JSONObject usuario =
                new JSONObject(response.getBody());

        String nome = usuario.optString("name", "");

        runOnUiThread(() -> {

            if (!nome.isEmpty()) {
                txtNomeUsuario.setText(nome + "!");
            } else {
                txtNomeUsuario.setText("Usuário!");
            }

            aplicarLoading(txtNomeUsuario, false);
        });
    }

    // ---------------------------------------------------------
    // GRÁFICO DE EVOLUÇÃO DO PATRIMÔNIO
    // ---------------------------------------------------------

    private void configurarGrafico() {

        PatrimonyLineChartView grafico =
                findViewById(R.id.grafico_evolucao_patrimonio);

        List<PatrimonyDataPoint> dados = new ArrayList<>();

        dados.add(new PatrimonyDataPoint("Mar", 10000));
        dados.add(new PatrimonyDataPoint("Abr", 15000));
        dados.add(new PatrimonyDataPoint("Mai", 21000));
        dados.add(new PatrimonyDataPoint("Jun", 18000));
        dados.add(new PatrimonyDataPoint("Jul", 28000));
        dados.add(new PatrimonyDataPoint("Ago", 33000));

        grafico.atualizarDados(dados);
    }

    // ---------------------------------------------------------
    // ÚLTIMOS LANÇAMENTOS
    // ---------------------------------------------------------

    private void configurarUltimosLancamentos() {

        recyclerUltimosLancamentos.setLayoutManager(
                new LinearLayoutManager(this)
        );

        movimentacaoAdapter = new MovimentacaoAdapter(
                this,
                itensUltimosLancamentos
        );

        recyclerUltimosLancamentos.setAdapter(
                movimentacaoAdapter
        );
    }

    private List<ItemListaMovimentacao> interpretarMovimentacoes(
            JSONArray grupos
    ) throws Exception {

        List<MovimentacaoComData> movimentacoes =
                new ArrayList<>();

        for (int i = 0; i < grupos.length(); i++) {

            JSONObject grupo = grupos.getJSONObject(i);

            JSONArray lancamentos =
                    grupo.optJSONArray("transactions");

            if (lancamentos == null) {
                continue;
            }

            for (int j = 0; j < lancamentos.length(); j++) {

                JSONObject item = lancamentos.getJSONObject(j);

                String tipo = item.optString("type", "");

                // Considera somente receita, despesa
                // e despesa no crédito.
                if (!tipo.equals("income")
                        && !tipo.equals("expense")
                        && !tipo.equals("installment")) {
                    continue;
                }

                JSONObject metadata =
                        item.optJSONObject("metadata");

                if (metadata == null) {
                    metadata = new JSONObject();
                }

                String titulo =
                        item.optString("title", "");

                double valor = Double.parseDouble(
                        item.optString("value", "0")
                );

                String data =
                        item.optString("date", "");

                String categoria = "";
                String conta = "";
                String descricao = "";

                JSONObject categoriaJson =
                        metadata.optJSONObject("category");

                if (categoriaJson != null) {
                    categoria = categoriaJson.optString(
                            "title",
                            ""
                    );
                }

                if (tipo.equals("installment")) {

                    conta = metadata.optString(
                            "card",
                            "Cartão de crédito"
                    );

                } else {

                    JSONObject contaJson =
                            metadata.optJSONObject("account");

                    if (contaJson != null) {
                        conta = contaJson.optString(
                                "title",
                                ""
                        );
                    }
                }

                descricao = metadata.optString(
                        "description",
                        ""
                );

                Movimentacao.Tipo tipoMovimentacao;

                switch (tipo) {

                    case "income":

                        tipoMovimentacao =
                                Movimentacao.Tipo.RECEITA;

                        break;

                    case "expense":

                        tipoMovimentacao =
                                Movimentacao.Tipo.DESPESA;

                        break;

                    case "installment":

                        tipoMovimentacao =
                                Movimentacao.Tipo.CREDITO;

                        break;

                    default:
                        continue;
                }

                Movimentacao movimentacao =
                        new Movimentacao(
                                tipoMovimentacao,
                                titulo,
                                valor,
                                formatarData(data),
                                categoria,
                                conta,
                                null,
                                descricao,
                                null
                        );

                movimentacoes.add(
                        new MovimentacaoComData(
                                data,
                                movimentacao
                        )
                );
            }
        }

        // Ordena do mais recente para o mais antigo.
        Collections.sort(
                movimentacoes,
                (a, b) -> b.data.compareTo(a.data)
        );

        List<ItemListaMovimentacao> resultado =
                new ArrayList<>();

        int limite = Math.min(5, movimentacoes.size());

        for (int i = 0; i < limite; i++) {

            resultado.add(
                    new ItemListaMovimentacao(
                            movimentacoes.get(i).movimentacao
                    )
            );
        }

        return resultado;
    }

    private String formatarData(String data) {

        try {

            SimpleDateFormat entrada =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            SimpleDateFormat saida =
                    new SimpleDateFormat(
                            "dd 'de' MMM.",
                            localeBR
                    );

            Date dataConvertida = entrada.parse(data);

            if (dataConvertida != null) {
                return saida.format(dataConvertida);
            }

        } catch (Exception e) {

            Log.e(TAG, "Erro ao formatar data", e);
        }

        return data;
    }

    private void carregarTransacoes() throws Exception {

        ApiClient apiClient = new ApiClient(Home.this);

        Calendar calendario = Calendar.getInstance();

        SimpleDateFormat formatoData =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        Calendar inicio = (Calendar) calendario.clone();

        inicio.set(Calendar.DAY_OF_MONTH, 1);

        Calendar fim = (Calendar) calendario.clone();

        fim.set(
                Calendar.DAY_OF_MONTH,
                fim.getActualMaximum(Calendar.DAY_OF_MONTH)
        );

        JSONObject body = new JSONObject();

        body.put(
                "start",
                formatoData.format(inicio.getTime())
        );

        body.put(
                "end",
                formatoData.format(fim.getTime())
        );

        ApiResponse response = apiClient.request(
                "/transactions",
                "POST",
                body
        );

        if (!response.isSuccessful()) {
            throw new Exception(
                    "Erro ao consultar movimentações: "
                            + response.getBody()
            );
        }

        JSONObject resultado =
                new JSONObject(response.getBody());

        // -----------------------------------------------------
        // TOTAIS DO MÊS
        // -----------------------------------------------------

        JSONObject report =
                resultado.optJSONObject("report");

        double totalReceitas = 0;
        double totalDespesas = 0;

        if (report != null) {

            totalReceitas = report.optDouble(
                    "incomeAmount",
                    0
            );

            double despesas = report.optDouble(
                    "expenseAmount",
                    0
            );

            double despesasCredito = report.optDouble(
                    "creditExpenseAmount",
                    0
            );

            totalDespesas = despesas + despesasCredito;
        }

        final double receitasFinal = totalReceitas;
        final double despesasFinal = totalDespesas;

        // -----------------------------------------------------
        // ÚLTIMOS LANÇAMENTOS
        // -----------------------------------------------------

        JSONArray grupos =
                resultado.optJSONArray("transactions");

        List<ItemListaMovimentacao> ultimosLancamentos =
                new ArrayList<>();

        if (grupos != null) {
            ultimosLancamentos =
                    interpretarMovimentacoes(grupos);
        }

        final List<ItemListaMovimentacao> listaFinal =
                ultimosLancamentos;

        runOnUiThread(() -> {

            txtTotalReceitas.setText(
                    formatoMoeda.format(receitasFinal)
            );

            txtTotalDespesas.setText(
                    formatoMoeda.format(despesasFinal)
            );

            itensUltimosLancamentos.clear();

            itensUltimosLancamentos.addAll(listaFinal);

            movimentacaoAdapter.notifyDataSetChanged();

            aplicarLoading(txtTotalReceitas, false);
            aplicarLoading(txtTotalDespesas, false);
            aplicarLoading(recyclerUltimosLancamentos, false);
        });
    }

    // ---------------------------------------------------------
    // CONSULTA DAS MOVIMENTAÇÕES E TOTAIS DO MÊS
    // ---------------------------------------------------------

    private void carregarDadosHome() {

        // Consulta do usuário.
        executor.execute(() -> {

            try {

                carregarUsuario();

            } catch (Exception e) {

                Log.e(
                        TAG,
                        "Erro ao carregar usuário",
                        e
                );

                runOnUiThread(() -> {

                    txtNomeUsuario.setText("Usuário!");

                    aplicarLoading(txtNomeUsuario, false);
                });
            }
        });

        // Consulta do patrimônio.
        executor.execute(() -> {

            try {

                carregarPatrimonio();

            } catch (Exception e) {

                Log.e(
                        TAG,
                        "Erro ao carregar patrimônio",
                        e
                );

                runOnUiThread(() -> {

                    txtSaldo.setText("—");

                    aplicarLoading(txtSaldo, false);
                });
            }
        });

        // Consulta das movimentações e dos totais.
        executor.execute(() -> {

            try {

                carregarTransacoes();

            } catch (Exception e) {

                Log.e(
                        TAG,
                        "Erro ao carregar movimentações",
                        e
                );

                runOnUiThread(() -> {

                    txtTotalReceitas.setText("—");
                    txtTotalDespesas.setText("—");

                    itensUltimosLancamentos.clear();

                    movimentacaoAdapter.notifyDataSetChanged();

                    aplicarLoading(txtTotalReceitas, false);
                    aplicarLoading(txtTotalDespesas, false);
                    aplicarLoading(recyclerUltimosLancamentos, false);
                });
            }
        });
    }

    // ---------------------------------------------------------
    // CARREGAMENTO GERAL
    // ---------------------------------------------------------

    private void configurarNavegacao() {

        findViewById(R.id.button_evolucao_patrimonio)
                .setOnClickListener(v ->
                        startActivity(
                                new Intent(
                                        this,
                                        PatrimonyEvolution.class
                                )
                        )
                );

        findViewById(R.id.button_contas)
                .setOnClickListener(v ->
                        startActivity(
                                new Intent(
                                        this,
                                        Accounts.class
                                )
                        )
                );

        findViewById(R.id.button_receitas)
                .setOnClickListener(v ->
                        startActivity(
                                new Intent(
                                        this,
                                        Transactions.class
                                )
                        )
                );

        findViewById(R.id.button_despesas)
                .setOnClickListener(v ->
                        startActivity(
                                new Intent(
                                        this,
                                        Transactions.class
                                )
                        )
                );
    }

    // ---------------------------------------------------------
    // NAVEGAÇÃO
    // ---------------------------------------------------------

    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.shutdown();
    }

    // ---------------------------------------------------------
    // CICLO DE VIDA
    // ---------------------------------------------------------

    private static class MovimentacaoComData {

        final String data;
        final Movimentacao movimentacao;

        MovimentacaoComData(
                String data,
                Movimentacao movimentacao
        ) {
            this.data = data;
            this.movimentacao = movimentacao;
        }
    }
}
