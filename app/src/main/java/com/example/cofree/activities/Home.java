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
            Executors.newFixedThreadPool(4);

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

    private PatrimonyLineChartView graficoEvolucaoPatrimonio;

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

        graficoEvolucaoPatrimonio =
                findViewById(R.id.grafico_evolucao_patrimonio);
    }

    // ---------------------------------------------------------
    // LOADING COM BLUR
    // ---------------------------------------------------------

    private void configurarLoading() {

        txtNomeUsuario.setText("...");
        txtSaldo.setText("R$ •••••••");
        txtTotalReceitas.setText("R$ •••••");
        txtTotalDespesas.setText("R$ •••••");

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

            if (isFinishing() || isDestroyed()) {
                return;
            }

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

            if (isFinishing() || isDestroyed()) {
                return;
            }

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

        graficoEvolucaoPatrimonio.atualizarDados(
                new ArrayList<>()
        );
    }

    /**
     * Consulta a evolução patrimonial do mês atual.
     * <p>
     * Período:
     * Primeiro dia do mês até a data atual.
     * <p>
     * Agrupamento:
     * Diário.
     */
    private void carregarEvolucaoPatrimonio() throws Exception {

        Calendar hoje = Calendar.getInstance();

        Calendar inicio = (Calendar) hoje.clone();

        inicio.set(Calendar.DAY_OF_MONTH, 1);

        SimpleDateFormat formatoData =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        String startDate = formatoData.format(
                inicio.getTime()
        );

        String endDate = formatoData.format(
                hoje.getTime()
        );

        String endpoint =
                "/reports/patrimony_evolution"
                        + "?start=" + startDate
                        + "&end=" + endDate
                        + "&group_by=day";

        Log.d(TAG, "Consulta evolução patrimonial: " + endpoint);

        ApiClient apiClient = new ApiClient(Home.this);

        ApiResponse response = apiClient.request(
                endpoint,
                "GET",
                null
        );

        Log.d(TAG, "Status evolução: " + response.getStatusCode());
        Log.d(TAG, "Resposta evolução: " + response.getBody());

        if (!response.isSuccessful()) {
            throw new Exception(
                    "Erro ao consultar evolução patrimonial: "
                            + response.getBody()
            );
        }

        List<PatrimonyDataPoint> dados =
                interpretarEvolucaoPatrimonio(response.getBody());

        runOnUiThread(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            graficoEvolucaoPatrimonio.atualizarDados(dados);

            Log.d(
                    TAG,
                    "Pontos carregados no gráfico: " + dados.size()
            );
        });
    }

    /**
     * Converte a resposta do endpoint em pontos do gráfico.
     * <p>
     * Formato esperado:
     * <p>
     * [
     * {
     * "period": "2026-12-01",
     * "patrimony": 25000.00
     * }
     * ]
     */
    private List<PatrimonyDataPoint> interpretarEvolucaoPatrimonio(
            String resposta
    ) throws Exception {

        List<PatrimonyDataPoint> dados =
                new ArrayList<>();

        JSONArray jsonArray = new JSONArray(resposta);

        SimpleDateFormat formatoEntrada =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        SimpleDateFormat formatoSaida =
                new SimpleDateFormat(
                        "dd/MM",
                        localeBR
                );

        for (int i = 0; i < jsonArray.length(); i++) {

            JSONObject item = jsonArray.getJSONObject(i);

            String periodo = item.getString("period");

            double patrimonio = item.getDouble("patrimony");

            Date data = formatoEntrada.parse(periodo);

            if (data == null) {
                continue;
            }

            String legenda = formatoSaida.format(data);

            dados.add(
                    new PatrimonyDataPoint(
                            legenda,
                            patrimonio
                    )
            );
        }

        return dados;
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

                String descricao = metadata.optString(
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

            if (isFinishing() || isDestroyed()) {
                return;
            }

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
    // CONSULTAS DA HOME
    // ---------------------------------------------------------

    private void carregarDadosHome() {

        // Usuário.
        executor.execute(() -> {

            try {

                carregarUsuario();

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar usuário", e);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    txtNomeUsuario.setText("Usuário!");

                    aplicarLoading(txtNomeUsuario, false);
                });
            }
        });

        // Patrimônio atual.
        executor.execute(() -> {

            try {

                carregarPatrimonio();

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar patrimônio", e);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    txtSaldo.setText("—");

                    aplicarLoading(txtSaldo, false);
                });
            }
        });

        // Movimentações e totais do mês.
        executor.execute(() -> {

            try {

                carregarTransacoes();

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar movimentações", e);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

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

        // Evolução patrimonial do mês atual.
        executor.execute(() -> {

            try {

                carregarEvolucaoPatrimonio();

            } catch (Exception e) {

                Log.e(
                        TAG,
                        "Erro ao carregar gráfico de evolução patrimonial",
                        e
                );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    graficoEvolucaoPatrimonio.atualizarDados(
                            new ArrayList<>()
                    );
                });
            }
        });
    }

    // ---------------------------------------------------------
    // NAVEGAÇÃO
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
    // CICLO DE VIDA
    // ---------------------------------------------------------

    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.shutdownNow();
    }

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