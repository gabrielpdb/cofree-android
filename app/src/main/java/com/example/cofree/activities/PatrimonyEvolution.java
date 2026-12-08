package com.example.cofree.activities;

import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cofree.R;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.PatrimonyDataPoint;
import com.example.cofree.ui.PatrimonyLineChartView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class PatrimonyEvolution extends AppCompatActivity {

    private static final String TAG = "PATRIMONY_API";

    private final NumberFormat formatoMoeda =
            NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));

    private final NumberFormat formatoPercentual =
            NumberFormat.getNumberInstance(new Locale("pt", "BR"));

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final AtomicInteger requisicaoAtual =
            new AtomicInteger(0);

    private TextView textPeriodo;
    private TextView textPatrimonioTotal;
    private TextView textPercentualVariacao;
    private TextView textPeriodoVariacao;
    private TextView textValorInicial;
    private TextView textVariacaoValor;
    private TextView textVariacaoPercentualCard;
    private TextView textValorFinal;
    private TextView textSetaVariacao;

    private PatrimonyLineChartView grafico;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_patrimony_evolution);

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

        formatoPercentual.setMinimumFractionDigits(1);
        formatoPercentual.setMaximumFractionDigits(1);

        limparDadosIniciais();

        LinearLayout seletorPeriodo =
                findViewById(R.id.seletor_periodo);

        seletorPeriodo.setOnClickListener(
                v -> abrirSeletorPeriodo()
        );

        // Padrão: mês atual.
        atualizarPeriodo("1 mês");
    }

    // ---------------------------------------------------------
    // INICIALIZAÇÃO
    // ---------------------------------------------------------

    private void inicializarComponentes() {

        textPeriodo = findViewById(R.id.text_periodo);

        textPatrimonioTotal =
                findViewById(R.id.text_patrimonio_total);

        textPercentualVariacao =
                findViewById(R.id.text_percentual_variacao);

        textPeriodoVariacao =
                findViewById(R.id.text_periodo_variacao);

        textValorInicial =
                findViewById(R.id.text_valor_inicial);

        textVariacaoValor =
                findViewById(R.id.text_variacao_valor);

        textVariacaoPercentualCard =
                findViewById(R.id.text_variacao_percentual_card);

        textValorFinal =
                findViewById(R.id.text_valor_final);

        textSetaVariacao =
                findViewById(R.id.text_seta_variacao);

        grafico =
                findViewById(R.id.grafico_evolucao_patrimonio);
    }

    // ---------------------------------------------------------
    // LIMPAR DADOS
    // ---------------------------------------------------------

    private void limparDadosIniciais() {

        textPatrimonioTotal.setText("—");
        textPercentualVariacao.setText("—");
        textValorInicial.setText("—");
        textVariacaoValor.setText("—");
        textVariacaoPercentualCard.setText("—");
        textValorFinal.setText("—");
        textSetaVariacao.setText("");

        grafico.atualizarDados(new ArrayList<>());
    }

    // ---------------------------------------------------------
    // SELETOR DE PERÍODO
    // ---------------------------------------------------------

    private void abrirSeletorPeriodo() {

        PopupMenu menu = new PopupMenu(this, textPeriodo);

        menu.getMenu().add("1 mês");
        menu.getMenu().add("6 meses");
        menu.getMenu().add("1 ano");
        menu.getMenu().add("5 anos");

        menu.setOnMenuItemClickListener(item -> {

            atualizarPeriodo(item.getTitle().toString());

            return true;
        });

        menu.show();
    }

    // ---------------------------------------------------------
    // CONSULTAR EVOLUÇÃO
    // ---------------------------------------------------------

    private void atualizarPeriodo(String periodo) {

        textPeriodo.setText(periodo);

        int idRequisicao = requisicaoAtual.incrementAndGet();

        setLoading(true);

        LocalDate hoje = LocalDate.now();

        LocalDate inicio;

        String groupBy;

        switch (periodo) {

            case "1 mês":

                // Primeiro dia do mês atual até hoje.
                inicio = hoje.withDayOfMonth(1);

                groupBy = "day";

                break;

            case "6 meses":

                inicio = hoje.minusMonths(6);

                groupBy = "month";

                break;

            case "1 ano":

                inicio = hoje.minusYears(1);

                groupBy = "month";

                break;

            case "5 anos":

                inicio = hoje.minusYears(5);

                groupBy = "year";

                break;

            default:

                inicio = hoje.withDayOfMonth(1);

                groupBy = "day";

                break;
        }

        String startDate = inicio.toString();
        String endDate = hoje.toString();

        executor.execute(() -> {

            try {

                ApiClient apiClient = new ApiClient(this);

                String endpoint =
                        "/reports/patrimony_evolution"
                                + "?start=" + startDate
                                + "&end=" + endDate
                                + "&group_by=" + groupBy;

                String urlCompleta =
                        "https://api.cofree.app" + endpoint;

                Log.d(TAG, "URL: " + urlCompleta);

                ApiResponse response = apiClient.request(
                        endpoint,
                        "GET",
                        null
                );

                Log.d(
                        TAG,
                        "Status HTTP: " + response.getStatusCode()
                );

                Log.d(
                        TAG,
                        "Resposta: " + response.getBody()
                );

                if (!response.isSuccessful()) {

                    throw new IOException(
                            "HTTP " + response.getStatusCode()
                                    + ": " + response.getBody()
                    );
                }

                List<PatrimonyDataPoint> dados =
                        interpretarResposta(
                                response.getBody(),
                                groupBy
                        );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (idRequisicao != requisicaoAtual.get()) {
                        return;
                    }

                    if (dados.isEmpty()) {

                        limparDadosIniciais();

                        setLoading(false);

                        Toast.makeText(
                                this,
                                "Não existem dados para o período selecionado.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    atualizarTela(dados, periodo);

                    setLoading(false);
                });

            } catch (Exception error) {

                Log.e(
                        TAG,
                        "Erro ao carregar evolução do patrimônio",
                        error
                );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (idRequisicao != requisicaoAtual.get()) {
                        return;
                    }

                    setLoading(false);

                    Toast.makeText(
                            this,
                            "Erro: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    // ---------------------------------------------------------
    // INTERPRETAR RESPOSTA DA API
    // ---------------------------------------------------------

    private List<PatrimonyDataPoint> interpretarResposta(
            String resposta,
            String groupBy
    ) throws Exception {

        List<PatrimonyDataPoint> dados = new ArrayList<>();

        JSONArray jsonArray = new JSONArray(resposta);

        for (int i = 0; i < jsonArray.length(); i++) {

            JSONObject item = jsonArray.getJSONObject(i);

            String periodo = item.getString("period");

            double patrimonio = item.getDouble("patrimony");

            LocalDate data = LocalDate.parse(periodo);

            String legenda;

            switch (groupBy) {

                case "day":

                    legenda = data.format(
                            DateTimeFormatter.ofPattern(
                                    "dd/MM",
                                    new Locale("pt", "BR")
                            )
                    );

                    break;

                case "year":

                    legenda = data.format(
                            DateTimeFormatter.ofPattern("yyyy")
                    );

                    break;

                default:

                    legenda = data.format(
                            DateTimeFormatter.ofPattern(
                                    "MMM",
                                    new Locale("pt", "BR")
                            )
                    );

                    legenda = legenda.substring(0, 1).toUpperCase()
                            + legenda.substring(1);

                    break;
            }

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
    // ATUALIZAR TELA
    // ---------------------------------------------------------

    private void atualizarTela(
            List<PatrimonyDataPoint> dados,
            String periodo
    ) {

        grafico.atualizarDados(dados);

        double valorInicial = dados.get(0).getValor();

        double valorFinal =
                dados.get(dados.size() - 1).getValor();

        double variacao = valorFinal - valorInicial;

        /*
         * Quando o patrimônio inicial é zero e o final é diferente
         * de zero, o percentual de evolução é matematicamente
         * indefinido.
         */
        boolean percentualIndefinido =
                valorInicial == 0.0 && valorFinal != 0.0;

        double percentual = 0;

        if (!percentualIndefinido && valorInicial != 0.0) {

            percentual =
                    (variacao / Math.abs(valorInicial)) * 100.0;
        }

        textPatrimonioTotal.setText(
                formatarMoeda(valorFinal)
        );

        textValorInicial.setText(
                formatarMoeda(valorInicial)
        );

        textValorFinal.setText(
                formatarMoeda(valorFinal)
        );

        String sinal = variacao > 0 ? "+" : "";

        textVariacaoValor.setText(
                sinal + formatarMoeda(variacao)
        );

        if (percentualIndefinido) {

            textPercentualVariacao.setText("—");

            textVariacaoPercentualCard.setText("(—)");

        } else {

            String percentualFormatado =
                    formatoPercentual.format(percentual) + "%";

            textPercentualVariacao.setText(
                    percentualFormatado
            );

            textVariacaoPercentualCard.setText(
                    "(" + sinal + percentualFormatado + ")"
            );
        }

        String descricaoPeriodo;

        switch (periodo) {

            case "1 mês":

                descricaoPeriodo = "no mês atual";

                break;

            case "6 meses":

                descricaoPeriodo = "nos últimos 6 meses";

                break;

            case "1 ano":

                descricaoPeriodo = "no último ano";

                break;

            case "5 anos":

                descricaoPeriodo = "nos últimos 5 anos";

                break;

            default:

                descricaoPeriodo = "no mês atual";

                break;
        }

        textPeriodoVariacao.setText(descricaoPeriodo);

        boolean positivo = variacao >= 0;

        int cor = ContextCompat.getColor(
                this,
                positivo ? R.color.income : R.color.expense
        );

        textPercentualVariacao.setTextColor(cor);

        textVariacaoValor.setTextColor(cor);

        textSetaVariacao.setTextColor(cor);

        textSetaVariacao.setText(
                positivo ? "↑" : "↓"
        );
    }

    // ---------------------------------------------------------
    // LOADING
    // ---------------------------------------------------------

    private void setLoading(boolean loading) {

        TextView[] valores = {
                textPatrimonioTotal,
                textPercentualVariacao,
                textValorInicial,
                textVariacaoValor,
                textVariacaoPercentualCard,
                textValorFinal,
                textSetaVariacao
        };

        for (TextView view : valores) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                if (loading) {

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

                view.setAlpha(loading ? 0.35f : 1f);
            }
        }
    }

    // ---------------------------------------------------------
    // FORMATAÇÃO
    // ---------------------------------------------------------

    private String formatarMoeda(double valor) {

        return formatoMoeda.format(valor);
    }

    // ---------------------------------------------------------
    // CICLO DE VIDA
    // ---------------------------------------------------------

    @Override
    protected void onDestroy() {

        super.onDestroy();

        requisicaoAtual.incrementAndGet();

        executor.shutdownNow();
    }
}