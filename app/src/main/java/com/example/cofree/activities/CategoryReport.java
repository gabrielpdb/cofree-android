package com.example.cofree.activities;

import android.os.Bundle;
import android.widget.ImageButton;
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
import com.example.cofree.adapter.CategoriaRelatorioAdapter;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.ItemCategoriaRelatorio;
import com.example.cofree.ui.DonutChartView;
import com.google.android.material.button.MaterialButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CategoryReport extends AppCompatActivity {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private final Calendar periodo = Calendar.getInstance();
    private final Locale localeBR = new Locale("pt", "BR");
    private RecyclerView recyclerCategorias;
    private DonutChartView grafico;
    private MaterialButton buttonReceitas;
    private MaterialButton buttonDespesas;
    private TextView textMes;
    private ImageButton buttonMesAnterior;
    private ImageButton buttonProximoMes;
    private CategoriaRelatorioAdapter adapter;
    private ApiClient apiClient;
    private List<ItemCategoriaRelatorio> receitas =
            new ArrayList<>();
    private List<ItemCategoriaRelatorio> despesas =
            new ArrayList<>();
    private List<CategoriaGrafico> dadosGraficoReceitas =
            new ArrayList<>();
    private List<CategoriaGrafico> dadosGraficoDespesas =
            new ArrayList<>();
    private boolean exibindoReceitas = false;
    private boolean carregando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_category_report);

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

        apiClient = new ApiClient(this);

        adapter = new CategoriaRelatorioAdapter(
                this,
                new ArrayList<>()
        );

        recyclerCategorias.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerCategorias.setAdapter(adapter);

        configurarEventos();

        atualizarTextoMes();

        selecionarDespesas();
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Sempre atualiza os dados quando a tela volta a ficar visível.
        carregarRelatorio();
    }

    private void inicializarComponentes() {

        recyclerCategorias = findViewById(
                R.id.recycler_categorias_relatorio
        );

        grafico = findViewById(
                R.id.grafico_donut
        );

        buttonReceitas = findViewById(
                R.id.button_receitas
        );

        buttonDespesas = findViewById(
                R.id.button_despesas
        );

        textMes = findViewById(
                R.id.text_mes
        );

        buttonMesAnterior = findViewById(
                R.id.button_mes_anterior
        );

        buttonProximoMes = findViewById(
                R.id.button_proximo_mes
        );
    }

    private void configurarEventos() {

        buttonReceitas.setOnClickListener(v ->
                selecionarReceitas()
        );

        buttonDespesas.setOnClickListener(v ->
                selecionarDespesas()
        );

        buttonMesAnterior.setOnClickListener(v -> {

            periodo.add(Calendar.MONTH, -1);

            atualizarTextoMes();

            carregarRelatorio();
        });

        buttonProximoMes.setOnClickListener(v -> {

            Calendar hoje = Calendar.getInstance();

            if (periodo.get(Calendar.YEAR) == hoje.get(Calendar.YEAR)
                    && periodo.get(Calendar.MONTH) == hoje.get(Calendar.MONTH)) {
                return;
            }

            periodo.add(Calendar.MONTH, 1);

            atualizarTextoMes();

            carregarRelatorio();
        });

        // Ao clicar no mês, retorna ao mês atual.
        textMes.setOnClickListener(v -> {

            Calendar hoje = Calendar.getInstance();

            boolean jaEstaNoMesAtual =
                    periodo.get(Calendar.YEAR) == hoje.get(Calendar.YEAR)
                            && periodo.get(Calendar.MONTH) == hoje.get(Calendar.MONTH);

            if (jaEstaNoMesAtual) {
                return;
            }

            periodo.set(
                    hoje.get(Calendar.YEAR),
                    hoje.get(Calendar.MONTH),
                    1
            );

            atualizarTextoMes();

            carregarRelatorio();
        });
    }

    private void atualizarTextoMes() {

        SimpleDateFormat formato =
                new SimpleDateFormat(
                        "MMMM 'de' yyyy",
                        localeBR
                );

        String mes = formato.format(periodo.getTime());

        mes = mes.substring(0, 1).toUpperCase(localeBR)
                + mes.substring(1);

        textMes.setText(mes);
    }

    private void selecionarReceitas() {

        exibindoReceitas = true;

        atualizarSelecao(
                buttonReceitas,
                buttonDespesas
        );

        atualizarExibicao();
    }

    private void selecionarDespesas() {

        exibindoReceitas = false;

        atualizarSelecao(
                buttonDespesas,
                buttonReceitas
        );

        atualizarExibicao();
    }

    private void atualizarSelecao(
            MaterialButton selecionado,
            MaterialButton naoSelecionado
    ) {

        int corSelecionada =
                selecionado.getId() == R.id.button_receitas
                        ? getColor(R.color.income)
                        : getColor(R.color.expense);

        selecionado.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        corSelecionada
                )
        );

        selecionado.setTextColor(
                getColor(R.color.white)
        );

        naoSelecionado.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        getColor(R.color.surface)
                )
        );

        naoSelecionado.setTextColor(
                getColor(R.color.text_primary)
        );
    }

    private void carregarRelatorio() {

        if (carregando) {
            return;
        }

        carregando = true;

        int ano = periodo.get(Calendar.YEAR);
        int mes = periodo.get(Calendar.MONTH);

        Calendar inicio = Calendar.getInstance();

        inicio.set(ano, mes, 1);

        Calendar fim = (Calendar) inicio.clone();

        fim.set(
                Calendar.DAY_OF_MONTH,
                fim.getActualMaximum(Calendar.DAY_OF_MONTH)
        );

        SimpleDateFormat formatoData =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.US
                );

        String start = formatoData.format(inicio.getTime());
        String end = formatoData.format(fim.getTime());

        executor.execute(() -> {

            try {

                ResultadoCategorias resultadoReceitas =
                        consultarCategorias(
                                "incomes_by_category",
                                start,
                                end
                        );

                ResultadoCategorias resultadoDespesas =
                        consultarCategorias(
                                "expenses_by_category",
                                start,
                                end
                        );

                runOnUiThread(() -> {

                    receitas = resultadoReceitas.itens;
                    despesas = resultadoDespesas.itens;

                    dadosGraficoReceitas =
                            resultadoReceitas.dadosGrafico;

                    dadosGraficoDespesas =
                            resultadoDespesas.dadosGrafico;

                    carregando = false;

                    atualizarExibicao();
                });

            } catch (Exception e) {

                android.util.Log.e(
                        "CATEGORY_REPORT",
                        "Erro ao carregar relatório",
                        e
                );

                runOnUiThread(() -> {

                    carregando = false;

                    Toast.makeText(
                            this,
                            "Erro ao carregar relatório: "
                                    + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private ResultadoCategorias consultarCategorias(
            String endpoint,
            String start,
            String end
    ) throws Exception {

        String url = "/reports/" + endpoint
                + "?start=" + start
                + "&end=" + end;

        ApiResponse response = apiClient.request(
                url,
                "GET",
                null
        );

        if (response == null || !response.isSuccessful()) {

            throw new Exception(
                    "Não foi possível consultar " + endpoint
            );
        }

        JSONArray categoriasJson =
                new JSONArray(response.getBody());

        List<ItemCategoriaRelatorio> itens =
                new ArrayList<>();

        List<CategoriaGrafico> dadosGrafico =
                new ArrayList<>();

        for (int i = 0; i < categoriasJson.length(); i++) {

            JSONObject categoriaJson =
                    categoriasJson.getJSONObject(i);

            String titulo =
                    categoriaJson.optString(
                            "title",
                            "Sem categoria"
                    );

            String cor =
                    categoriaJson.optString(
                            "color",
                            "#808080"
                    );

            int id = categoriaJson.optInt("id", -1);

            double valor;

            try {

                valor = Double.parseDouble(
                        categoriaJson.optString("value", "0")
                );

            } catch (NumberFormatException e) {

                valor = 0;
            }

            itens.add(
                    new ItemCategoriaRelatorio(
                            titulo,
                            cor,
                            valor
                    )
            );

            dadosGrafico.add(
                    new CategoriaGrafico(
                            id,
                            titulo,
                            cor,
                            valor
                    )
            );
        }

        return new ResultadoCategorias(
                itens,
                dadosGrafico
        );
    }

    private void atualizarExibicao() {

        List<ItemCategoriaRelatorio> categorias =
                exibindoReceitas ? receitas : despesas;

        List<CategoriaGrafico> dados =
                exibindoReceitas
                        ? dadosGraficoReceitas
                        : dadosGraficoDespesas;

        adapter.atualizarCategorias(categorias);

        atualizarGrafico(dados);
    }

    private void atualizarGrafico(
            List<CategoriaGrafico> categorias
    ) {

        String[] nomes = new String[categorias.size()];

        double[] valores = new double[categorias.size()];

        int[] cores = new int[categorias.size()];

        for (int i = 0; i < categorias.size(); i++) {

            CategoriaGrafico item = categorias.get(i);

            nomes[i] = item.titulo;

            valores[i] = item.valor;

            try {

                cores[i] = android.graphics.Color.parseColor(
                        item.cor
                );

            } catch (Exception e) {

                cores[i] = android.graphics.Color.GRAY;
            }
        }

        grafico.atualizarDados(
                nomes,
                valores,
                cores
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.shutdown();
    }

    private static class CategoriaGrafico {

        final int id;
        final String titulo;
        final String cor;
        final double valor;

        CategoriaGrafico(
                int id,
                String titulo,
                String cor,
                double valor
        ) {
            this.id = id;
            this.titulo = titulo;
            this.cor = cor;
            this.valor = valor;
        }
    }

    private static class ResultadoCategorias {

        final List<ItemCategoriaRelatorio> itens;

        final List<CategoriaGrafico> dadosGrafico;

        ResultadoCategorias(
                List<ItemCategoriaRelatorio> itens,
                List<CategoriaGrafico> dadosGrafico
        ) {
            this.itens = itens;
            this.dadosGrafico = dadosGrafico;
        }
    }
}
