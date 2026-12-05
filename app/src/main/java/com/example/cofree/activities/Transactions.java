package com.example.cofree.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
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
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.TransactionReport;
import com.example.cofree.repository.TransactionRepository;
import com.example.cofree.utils.TransactionParser;

import java.io.IOException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Transactions extends AppCompatActivity {

    private final Locale localeBR = new Locale("pt", "BR");
    private ImageButton buttonFilter;
    private LinearLayout areaFiltros;
    private RecyclerView recyclerMovimentacoes;
    private MovimentacaoAdapter adapter;
    private TextView textSaldoTotal;
    private TextView textSaldoReceitas;
    private TextView textSaldoDespesas;
    private TextView textSaldoCredit;
    private TransactionRepository transactionRepository;
    private ExecutorService executor;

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
        executor = Executors.newSingleThreadExecutor();

        inicializarComponentes();
        configurarEventos();

    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarMovimentacoes();
        
    }

    private void inicializarComponentes() {

        buttonFilter = findViewById(R.id.button_filter);
        areaFiltros = findViewById(R.id.area_filtros);

        recyclerMovimentacoes =
                findViewById(R.id.recycler_movimentacoes);

        textSaldoTotal = findViewById(R.id.text_saldo_total);
        textSaldoReceitas = findViewById(R.id.text_saldo_receitas);
        textSaldoDespesas = findViewById(R.id.text_saldo_despesas);
        textSaldoCredit = findViewById(R.id.text_saldo_credit);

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
    }

    private void carregarMovimentacoes() {

        executor.execute(() -> {

            try {

                Calendar calendario = Calendar.getInstance();

                calendario.set(Calendar.DAY_OF_MONTH, 1);

                String dataInicial = formatarData(calendario.getTime());

                calendario.set(
                        Calendar.DAY_OF_MONTH,
                        calendario.getActualMaximum(Calendar.DAY_OF_MONTH)
                );

                String dataFinal = formatarData(calendario.getTime());

                ApiResponse response =
                        transactionRepository.getTransactions(
                                dataInicial,
                                dataFinal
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
                                new org.json.JSONObject(response.getBody())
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

        runOnUiThread(() -> {

            Toast.makeText(
                    this,
                    mensagem,
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdown();
        }
    }
}
