package com.example.cofree.activities;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cofree.R;
import com.example.cofree.adapter.MovimentacaoAdapter;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.Categoria;
import com.example.cofree.model.TransactionReport;
import com.example.cofree.repository.CategoriaRepository;
import com.example.cofree.repository.TransactionRepository;
import com.example.cofree.utils.TransactionParser;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Transactions extends AppCompatActivity {

    private final Locale localeBR = new Locale("pt", "BR");
    private final Calendar mesSelecionado = Calendar.getInstance();
    private final Set<Integer> categoriasReceitaSelecionadas =
            new LinkedHashSet<>();
    private final Set<Integer> categoriasDespesaSelecionadas =
            new LinkedHashSet<>();
    /*
     * Valores lógicos dos filtros:
     * receita, despesa, transferencia, rendimento e credito.
     */
    private final Set<String> tiposSelecionados = new HashSet<>();
    private ImageButton buttonFilter;
    private ImageButton buttonMesAnterior;
    private ImageButton buttonProximoMes;
    private ImageButton filtroReceita;
    private ImageButton filtroDespesa;
    private ImageButton filtroTransferencia;
    private ImageButton filtroRendimento;
    private ImageButton filtroCredito;
    private LinearLayout areaFiltros;
    private RecyclerView recyclerMovimentacoes;
    private TextView textMesAtual;
    private TextView textCategoriaReceita;
    private TextView textCategoriaDespesa;
    private TextView textSaldoTotal;
    private TextView textSaldoReceitas;
    private TextView textSaldoDespesas;
    private TextView textSaldoCredit;
    private MovimentacaoAdapter adapter;
    private TransactionRepository transactionRepository;
    private CategoriaRepository categoriaRepository;
    private ExecutorService executor;
    private List<Categoria> categoriasReceita = new ArrayList<>();
    private List<Categoria> categoriasDespesa = new ArrayList<>();
    private boolean categoriasCarregadas = false;

    private ImageButton filtroAlteracaoSaldo;
    private ImageButton filtroPagamentoFatura;

    private LinearLayout linhaCategoriaReceita;
    private LinearLayout linhaCategoriaDespesa;

    private LinearLayout listaCategoriaReceita;
    private LinearLayout listaCategoriaDespesa;

    private ImageView setaCategoriaReceita;
    private ImageView setaCategoriaDespesa;

    private EditText inputPesquisar;

    private String textoPesquisa = "";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_transactions);

        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main), (v, insets) -> {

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

        transactionRepository = new TransactionRepository(this);
        categoriaRepository = new CategoriaRepository(this);
        executor = Executors.newSingleThreadExecutor();

        inicializarComponentes();
        configurarEventos();

        atualizarTextoMes();
        carregarCategorias();
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarMovimentacoes();
    }

    private void inicializarComponentes() {

        buttonFilter = findViewById(R.id.button_filter);
        buttonMesAnterior = findViewById(R.id.button_mes_anterior);
        buttonProximoMes = findViewById(R.id.button_proximo_mes);

        areaFiltros = findViewById(R.id.area_filtros);
        recyclerMovimentacoes = findViewById(R.id.recycler_movimentacoes);

        textMesAtual = findViewById(R.id.text_mes_atual);

        textCategoriaReceita =
                findViewById(R.id.filtro_categoria_receita);

        textCategoriaDespesa =
                findViewById(R.id.filtro_categoria_despesa);

        filtroReceita = findViewById(R.id.filtro_receita);
        filtroDespesa = findViewById(R.id.filtro_despesa);
        filtroTransferencia = findViewById(R.id.filtro_transferencia);
        filtroRendimento = findViewById(R.id.filtro_rendimento);
        filtroCredito = findViewById(R.id.filtro_credito);

        textSaldoTotal = findViewById(R.id.text_saldo_total);
        textSaldoReceitas = findViewById(R.id.text_saldo_receitas);
        textSaldoDespesas = findViewById(R.id.text_saldo_despesas);
        textSaldoCredit = findViewById(R.id.text_saldo_credit);

        filtroAlteracaoSaldo = findViewById(R.id.filtro_alteracao_saldo);
        filtroPagamentoFatura = findViewById(R.id.filtro_pagamento_fatura);

        linhaCategoriaReceita = findViewById(R.id.linha_categoria_receita);
        linhaCategoriaDespesa = findViewById(R.id.linha_categoria_despesa);

        listaCategoriaReceita = findViewById(R.id.lista_categoria_receita);
        listaCategoriaDespesa = findViewById(R.id.lista_categoria_despesa);

        setaCategoriaReceita = findViewById(R.id.seta_categoria_receita);
        setaCategoriaDespesa = findViewById(R.id.seta_categoria_despesa);

        inputPesquisar = findViewById(R.id.input_pesquisar_movimentacao);

        recyclerMovimentacoes.setLayoutManager(
                new LinearLayoutManager(this)
        );
    }

    private void configurarEventos() {

        buttonFilter.setOnClickListener(v -> {
            if (areaFiltros.getVisibility() == View.VISIBLE) {
                areaFiltros.setVisibility(View.GONE);
            } else {
                areaFiltros.setVisibility(View.VISIBLE);
            }
        });

        buttonMesAnterior.setOnClickListener(v -> {
            mesSelecionado.add(Calendar.MONTH, -1);
            atualizarTextoMes();
            carregarMovimentacoes();
        });

        textMesAtual.setOnClickListener(v -> {
            mesSelecionado.setTimeInMillis(System.currentTimeMillis());

            atualizarTextoMes();
            carregarMovimentacoes();
        });

        buttonProximoMes.setOnClickListener(v -> {
            mesSelecionado.add(Calendar.MONTH, 1);
            atualizarTextoMes();
            carregarMovimentacoes();
        });

        filtroReceita.setOnClickListener(v ->
                alternarTipo("receita", filtroReceita));

        filtroDespesa.setOnClickListener(v ->
                alternarTipo("despesa", filtroDespesa));

        filtroTransferencia.setOnClickListener(v ->
                alternarTipo("transferencia", filtroTransferencia));

        filtroRendimento.setOnClickListener(v ->
                alternarTipo("rendimento", filtroRendimento));

        filtroCredito.setOnClickListener(v ->
                alternarTipo("credito", filtroCredito));

        textCategoriaReceita.setOnClickListener(v ->
                abrirDialogCategorias(
                        "Categorias de receitas",
                        categoriasReceita,
                        categoriasReceitaSelecionadas,
                        textCategoriaReceita
                ));

        textCategoriaDespesa.setOnClickListener(v ->
                abrirDialogCategorias(
                        "Categorias de despesas",
                        categoriasDespesa,
                        categoriasDespesaSelecionadas,
                        textCategoriaDespesa
                ));

        findViewById(R.id.button_limpar_filtros).setOnClickListener(v ->
                limparFiltros());

        filtroAlteracaoSaldo.setOnClickListener(v ->
                alternarTipo("alteracao_saldo", filtroAlteracaoSaldo));

        filtroPagamentoFatura.setOnClickListener(v ->
                alternarTipo("pagamento_fatura", filtroPagamentoFatura));

        linhaCategoriaReceita.setOnClickListener(v ->
                alternarListaCategorias(
                        listaCategoriaReceita,
                        setaCategoriaReceita
                ));

        linhaCategoriaDespesa.setOnClickListener(v ->
                alternarListaCategorias(
                        listaCategoriaDespesa,
                        setaCategoriaDespesa
                ));

        inputPesquisar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                textoPesquisa = s.toString().trim();
                carregarMovimentacoes();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void alternarListaCategorias(
            LinearLayout lista,
            ImageView seta
    ) {
        boolean expandir = lista.getVisibility() != View.VISIBLE;

        lista.setVisibility(expandir ? View.VISIBLE : View.GONE);

        seta.setRotation(expandir ? 180f : 0f);
    }

    private void atualizarTextoMes() {

        SimpleDateFormat formato = new SimpleDateFormat(
                "MMMM 'de' yyyy",
                localeBR
        );

        String mes = formato.format(mesSelecionado.getTime());

        mes = mes.substring(0, 1).toUpperCase(localeBR)
                + mes.substring(1);

        textMesAtual.setText(mes);
    }

    private void carregarCategorias() {
        executor.execute(() -> {
            try {
                List<Categoria> receitas =
                        categoriaRepository.getCategorias(
                                Categoria.TipoCategoria.RECEITA
                        );

                List<Categoria> despesas =
                        categoriaRepository.getCategorias(
                                Categoria.TipoCategoria.DESPESA
                        );

                runOnUiThread(() -> {
                    categoriasReceita = receitas;
                    categoriasDespesa = despesas;
                    categoriasCarregadas = true;

                    montarListaCategorias(
                            categoriasReceita,
                            listaCategoriaReceita,
                            categoriasReceitaSelecionadas,
                            textCategoriaReceita,
                            "income"
                    );

                    montarListaCategorias(
                            categoriasDespesa,
                            listaCategoriaDespesa,
                            categoriasDespesaSelecionadas,
                            textCategoriaDespesa,
                            "expense"
                    );
                });

            } catch (Exception e) {
                Log.e("TRANSACTIONS", "Erro ao carregar categorias", e);

                runOnUiThread(() -> Toast.makeText(
                        this,
                        "Não foi possível carregar as categorias.",
                        Toast.LENGTH_LONG
                ).show());
            }
        });
    }

    private void montarListaCategorias(
            List<Categoria> categorias,
            LinearLayout container,
            Set<Integer> selecionadas,
            TextView textoSelecionadas,
            String tipo
    ) {
        container.removeAllViews();

        for (Categoria categoria : categorias) {
            CheckBox checkBox = new CheckBox(this);

            checkBox.setText(categoria.getNome());
            checkBox.setTextColor(
                    getResources().getColor(R.color.text_primary, getTheme())
            );

            checkBox.setButtonTintList(
                    android.content.res.ColorStateList.valueOf(
                            android.graphics.Color.parseColor(categoria.getCor())
                    )
            );

            checkBox.setChecked(
                    selecionadas.contains(categoria.getId())
            );

            checkBox.setOnCheckedChangeListener((buttonView, checked) -> {
                if (checked) {
                    selecionadas.add(categoria.getId());
                } else {
                    selecionadas.remove(categoria.getId());
                }

                atualizarTextoCategorias(
                        textoSelecionadas,
                        selecionadas,
                        categorias
                );

                carregarMovimentacoes();
            });

            container.addView(checkBox);
        }
    }

    private void alternarTipo(String tipo, ImageButton botao) {

        if (tiposSelecionados.contains(tipo)) {
            tiposSelecionados.remove(tipo);
        } else {
            tiposSelecionados.add(tipo);
        }

        atualizarAparenciaFiltros();
        carregarMovimentacoes();
    }

    private void atualizarAparenciaFiltros() {
        atualizarAparenciaBotao(filtroReceita, tiposSelecionados.contains("receita"));
        atualizarAparenciaBotao(filtroDespesa, tiposSelecionados.contains("despesa"));
        atualizarAparenciaBotao(filtroTransferencia, tiposSelecionados.contains("transferencia"));
        atualizarAparenciaBotao(filtroRendimento, tiposSelecionados.contains("rendimento"));
        atualizarAparenciaBotao(filtroCredito, tiposSelecionados.contains("credito"));
        atualizarAparenciaBotao(filtroAlteracaoSaldo, tiposSelecionados.contains("alteracao_saldo"));
        atualizarAparenciaBotao(filtroPagamentoFatura, tiposSelecionados.contains("pagamento_fatura"));
    }

    private void atualizarAparenciaBotao(
            ImageButton botao,
            boolean selecionado
    ) {

        botao.setSelected(selecionado);
        botao.setAlpha(selecionado ? 1.0f : 0.5f);
    }

    private void abrirDialogCategorias(
            String titulo,
            List<Categoria> categorias,
            Set<Integer> selecionadas,
            TextView texto
    ) {

        if (!categoriasCarregadas) {
            Toast.makeText(
                    this,
                    "As categorias ainda estão sendo carregadas.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String[] nomes = new String[categorias.size()];
        boolean[] marcadas = new boolean[categorias.size()];

        Set<Integer> selecaoTemporaria = new HashSet<>(selecionadas);

        for (int i = 0; i < categorias.size(); i++) {
            Categoria categoria = categorias.get(i);
            nomes[i] = categoria.getNome();
            marcadas[i] = selecaoTemporaria.contains(categoria.getId());
        }

        new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMultiChoiceItems(
                        nomes,
                        marcadas,
                        (dialog, which, checked) -> {

                            int id = categorias.get(which).getId();

                            if (checked) {
                                selecaoTemporaria.add(id);
                            } else {
                                selecaoTemporaria.remove(id);
                            }
                        }
                )
                .setPositiveButton("Aplicar", (dialog, which) -> {

                    selecionadas.clear();
                    selecionadas.addAll(selecaoTemporaria);

                    atualizarTextoCategorias(
                            texto,
                            selecionadas,
                            categorias
                    );

                    carregarMovimentacoes();
                })
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Limpar", (dialog, which) -> {

                    selecionadas.clear();
                    texto.setText("Todas");

                    carregarMovimentacoes();
                })
                .show();
    }

    private void atualizarTextoCategorias(
            TextView texto,
            Set<Integer> selecionadas,
            List<Categoria> categorias
    ) {

        if (selecionadas.isEmpty()) {
            texto.setText("Todas");
            return;
        }

        if (selecionadas.size() == 1) {

            for (Categoria categoria : categorias) {

                if (selecionadas.contains(categoria.getId())) {
                    texto.setText(categoria.getNome());
                    return;
                }
            }
        }

        texto.setText(selecionadas.size() + " selecionadas");
    }

    private void limparFiltros() {
        tiposSelecionados.clear();

        categoriasReceitaSelecionadas.clear();
        categoriasDespesaSelecionadas.clear();

        textoPesquisa = "";
        inputPesquisar.setText("");

        atualizarAparenciaFiltros();

        textCategoriaReceita.setText("Todas");
        textCategoriaDespesa.setText("Todas");

        atualizarChecksCategorias();

        carregarMovimentacoes();
    }

    private void atualizarChecksCategorias() {
        atualizarChecksLista(
                listaCategoriaReceita,
                categoriasReceitaSelecionadas
        );

        atualizarChecksLista(
                listaCategoriaDespesa,
                categoriasDespesaSelecionadas
        );
    }

    private void atualizarChecksLista(
            LinearLayout lista,
            Set<Integer> selecionadas
    ) {
        for (int i = 0; i < lista.getChildCount(); i++) {
            View view = lista.getChildAt(i);

            if (view instanceof CheckBox) {
                CheckBox checkBox = (CheckBox) view;
                Categoria categoria = null;

                List<Categoria> categorias =
                        lista == listaCategoriaReceita
                                ? categoriasReceita
                                : categoriasDespesa;

                if (i < categorias.size()) {
                    categoria = categorias.get(i);
                }

                if (categoria != null) {
                    checkBox.setChecked(
                            selecionadas.contains(categoria.getId())
                    );
                }
            }
        }
    }

    private JSONObject criarFiltros() throws Exception {
        JSONObject filtros = new JSONObject();

        if (!tiposSelecionados.isEmpty()) {
            JSONArray tipos = new JSONArray();

            if (tiposSelecionados.contains("receita")) {
                tipos.put("income");
            }

            if (tiposSelecionados.contains("despesa")) {
                tipos.put("expense");
            }

            if (tiposSelecionados.contains("transferencia")) {
                tipos.put("transfer");
            }

            if (tiposSelecionados.contains("rendimento")) {
                tipos.put("yield_balance_change");
            }

            if (tiposSelecionados.contains("credito")) {
                tipos.put("installment");
            }

            if (tiposSelecionados.contains("alteracao_saldo")) {
                tipos.put("balance_change");
            }

            if (tiposSelecionados.contains("pagamento_fatura")) {
                tipos.put("invoice_payment");
            }

            filtros.put("types", tipos);
        }

        JSONArray categorias = new JSONArray();

        for (Categoria categoria : categoriasReceita) {
            if (categoriasReceitaSelecionadas.contains(categoria.getId())) {
                JSONObject item = new JSONObject();
                item.put("id", categoria.getId());
                item.put("type", "income");
                categorias.put(item);
            }
        }

        for (Categoria categoria : categoriasDespesa) {
            if (categoriasDespesaSelecionadas.contains(categoria.getId())) {
                JSONObject item = new JSONObject();
                item.put("id", categoria.getId());
                item.put("type", "expense");
                categorias.put(item);
            }
        }

        if (categorias.length() > 0) {
            filtros.put("category", categorias);
        }

        if (!textoPesquisa.isEmpty()) {
            filtros.put("search", textoPesquisa);
        }

        return filtros;
    }

    private void carregarMovimentacoes() {

        executor.execute(() -> {

            try {

                Calendar inicio = (Calendar) mesSelecionado.clone();

                inicio.set(Calendar.DAY_OF_MONTH, 1);

                Calendar fim = (Calendar) inicio.clone();

                fim.set(
                        Calendar.DAY_OF_MONTH,
                        fim.getActualMaximum(Calendar.DAY_OF_MONTH)
                );

                String dataInicial = formatarData(inicio.getTime());
                String dataFinal = formatarData(fim.getTime());

                JSONObject filtros = criarFiltros();

                ApiResponse response =
                        transactionRepository.getTransactions(
                                dataInicial,
                                dataFinal,
                                filtros
                        );

                if (!response.isSuccessful()) {

                    Log.e(
                            "TRANSACTIONS_API",
                            "HTTP " + response.getStatusCode()
                                    + " - " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar movimentações: HTTP "
                                    + response.getStatusCode()
                    );

                    return;
                }

                TransactionParser.Result resultado =
                        TransactionParser.parse(
                                new JSONObject(response.getBody())
                        );

                runOnUiThread(() -> {

                    adapter = new MovimentacaoAdapter(
                            this,
                            resultado.getItens()
                    );

                    recyclerMovimentacoes.setAdapter(adapter);

                    atualizarResumo(resultado.getReport());
                });

            } catch (IOException e) {

                Log.e(
                        "TRANSACTIONS_API",
                        "Erro de conexão",
                        e
                );

                mostrarErro(
                        "Erro de conexão ao carregar movimentações."
                );

            } catch (Exception e) {

                Log.e(
                        "TRANSACTIONS_API",
                        "Erro ao interpretar resposta",
                        e
                );

                mostrarErro(
                        "Não foi possível interpretar as movimentações."
                );
            }
        });
    }

    private String formatarData(Date data) {

        SimpleDateFormat formato =
                new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        return formato.format(data);
    }

    private void atualizarResumo(TransactionReport report) {

        NumberFormat formatoMoeda =
                NumberFormat.getCurrencyInstance(localeBR);

        textSaldoTotal.setText(
                formatoMoeda.format(report.getTotal())
        );

        textSaldoReceitas.setText(
                formatoMoeda.format(report.getIncomeAmount())
        );

        textSaldoDespesas.setText(
                formatoMoeda.format(report.getExpenseAmount())
        );

        textSaldoCredit.setText(
                formatoMoeda.format(report.getCreditExpenseAmount())
        );
    }

    private void mostrarErro(String mensagem) {

        runOnUiThread(() -> Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show());
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        if (executor != null) {
            executor.shutdown();
        }
    }
}