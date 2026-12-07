package com.example.cofree.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;

import com.example.cofree.R;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreditCardInstallments extends AppCompatActivity {

    private static final String TAG = "CREDIT_INSTALLMENTS";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Locale localeBR = new Locale("pt", "BR");

    private ApiClient apiClient;

    private int expenseId = -1;
    private String expenseTitle = "Despesa";

    private ImageView buttonBack;
    private TextView txtTitle;
    private LinearLayout layoutInstallments;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_credit_card_installments);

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

        expenseId = getIntent().getIntExtra("expense_id", -1);

        String tituloRecebido =
                getIntent().getStringExtra("expense_title");

        if (tituloRecebido != null && !tituloRecebido.trim().isEmpty()) {
            expenseTitle = tituloRecebido;
        }

        if (expenseId <= 0) {

            Toast.makeText(
                    this,
                    "Não foi possível identificar a despesa.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        apiClient = new ApiClient(this);

        inicializarViews();

        buttonBack.setOnClickListener(v -> finish());

        carregarParcelas();
    }

    private void inicializarViews() {

        buttonBack = findViewById(R.id.button_back);

        txtTitle = findViewById(R.id.txt_expense_title);

        layoutInstallments =
                findViewById(R.id.layout_installments);

        txtTitle.setText(expenseTitle);
    }

    /**
     * Consulta:
     * GET /installments/{expense_id}
     */
    private void carregarParcelas() {

        mostrarMensagem("Carregando parcelas...");

        executor.execute(() -> {

            try {

                ApiResponse response = apiClient.request(
                        "/installments/" + expenseId,
                        "GET",
                        null
                );

                if (response == null) {

                    mostrarErro(
                            "Não foi possível carregar as parcelas."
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
                            "Erro ao carregar parcelas. Código: "
                                    + response.getStatusCode()
                    );

                    return;
                }

                String body = response.getBody();

                Log.d(TAG, "Parcelas recebidas: " + body);

                JSONArray parcelas = new JSONArray(body);

                List<JSONObject> listaParcelas =
                        new ArrayList<>();

                for (int i = 0; i < parcelas.length(); i++) {

                    JSONObject parcela =
                            parcelas.optJSONObject(i);

                    if (parcela != null) {
                        listaParcelas.add(parcela);
                    }
                }

                // Garante a ordem correta das parcelas.
                listaParcelas.sort(
                        Comparator.comparingInt(
                                parcela -> parcela.optInt("number", 0)
                        )
                );

                runOnUiThread(() ->
                        apresentarParcelas(listaParcelas)
                );

            } catch (Exception e) {

                Log.e(TAG, "Erro ao consultar parcelas", e);

                mostrarErro(
                        "Erro ao carregar parcelas: " + e.getMessage()
                );
            }
        });
    }

    /**
     * Apresenta todas as parcelas retornadas pela API.
     */
    private void apresentarParcelas(
            List<JSONObject> parcelas
    ) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        layoutInstallments.removeAllViews();

        if (parcelas.isEmpty()) {

            adicionarMensagem(
                    "Nenhuma parcela encontrada."
            );

            return;
        }

        // Atualiza o título com o nome retornado pela API.
        String titulo = parcelas.get(0).optString(
                "expense_title",
                expenseTitle
        );

        if (!titulo.isEmpty()) {
            txtTitle.setText(titulo);
        }

        for (JSONObject parcela : parcelas) {
            adicionarParcela(parcela);
        }
    }

    /**
     * Cria visualmente uma parcela.
     */
    private void adicionarParcela(JSONObject parcela) {

        int numero = parcela.optInt("number", 0);

        String data = parcela.optString(
                "date",
                ""
        );

        double valor = parseValor(
                parcela.optString("value", "0")
        );

        boolean paga = parcela.optBoolean(
                "is_paid",
                false
        );

        String referenciaFatura = parcela.optString(
                "invoice_reference_month",
                ""
        );

        LinearLayout linha = new LinearLayout(this);

        linha.setOrientation(LinearLayout.HORIZONTAL);
        linha.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams linhaParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        linhaParams.topMargin = dp(26);

        linha.setLayoutParams(linhaParams);

        // Número da parcela
        TextView txtNumero = new TextView(this);

        txtNumero.setText(numero + "ª");

        txtNumero.setTextColor(
                getColor(R.color.text_secondary)
        );

        txtNumero.setTextSize(17);

        LinearLayout.LayoutParams numeroParams =
                new LinearLayout.LayoutParams(
                        dp(42),
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        linha.addView(txtNumero, numeroParams);

        // Data da parcela
        TextView txtData = new TextView(this);

        txtData.setText(formatarData(data));

        txtData.setTextColor(
                getColor(R.color.text_primary)
        );

        txtData.setTextSize(17);

        LinearLayout.LayoutParams dataParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        linha.addView(txtData, dataParams);

        // Valor
        TextView txtValor = new TextView(this);

        txtValor.setText(formatarMoeda(valor));

        txtValor.setTextColor(
                getColor(R.color.text_primary)
        );

        txtValor.setTextSize(17);

        LinearLayout.LayoutParams valorParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        valorParams.setMarginEnd(dp(20));

        linha.addView(txtValor, valorParams);

        // Indicador de situação
        TextView txtSituacao = new TextView(this);

        if (paga) {
            txtSituacao.setText("✓");

            txtSituacao.setTextColor(
                    getColor(R.color.income)
            );
        } else {
            txtSituacao.setText("◷");

            txtSituacao.setTextColor(
                    getColor(R.color.credit)
            );
        }

        txtSituacao.setTextSize(25);
        txtSituacao.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams situacaoParams =
                new LinearLayout.LayoutParams(
                        dp(32),
                        dp(36)
                );

        linha.addView(txtSituacao, situacaoParams);

        linha.setContentDescription(
                "Parcela " + numero
                        + ", " + formatarData(data)
                        + ", " + formatarMoeda(valor)
                        + ", " + (paga ? "Paga" : "Pendente")
        );

        layoutInstallments.addView(linha);

        // Situação e referência da fatura
        TextView txtDetalhe = new TextView(this);

        String detalhe = paga ? "Paga" : "Pendente";

        if (!referenciaFatura.isEmpty()) {
            detalhe += " • Fatura " + referenciaFatura;
        }

        txtDetalhe.setText(detalhe);

        txtDetalhe.setTextSize(12);

        txtDetalhe.setTextColor(
                getColor(R.color.text_secondary)
        );

        LinearLayout.LayoutParams detalheParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        detalheParams.topMargin = dp(4);
        detalheParams.leftMargin = dp(42);

        layoutInstallments.addView(
                txtDetalhe,
                detalheParams
        );
    }

    private double parseValor(String valor) {

        try {

            String texto = valor
                    .replace("R$", "")
                    .replace(" ", "")
                    .trim();

            if (texto.contains(",")) {
                texto = texto.replace(".", "")
                        .replace(",", ".");
            }

            return Double.parseDouble(texto);

        } catch (Exception e) {

            Log.e(TAG, "Valor inválido: " + valor);

            return 0;
        }
    }

    /**
     * Exemplo:
     * 2026-12-05 -> 5 de dez.
     */
    private String formatarData(String data) {

        if (data == null || data.isEmpty()) {
            return "Data não informada";
        }

        try {

            LocalDate localDate =
                    LocalDate.parse(data.substring(0, 10));

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern(
                            "d 'de' MMM.",
                            localeBR
                    );

            return localDate.format(formatter);

        } catch (Exception e) {

            Log.w(
                    TAG,
                    "Não foi possível formatar a data: " + data
            );

            return data;
        }
    }

    private String formatarMoeda(double valor) {

        return NumberFormat
                .getCurrencyInstance(localeBR)
                .format(valor);
    }

    private void mostrarMensagem(String mensagem) {

        runOnUiThread(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            layoutInstallments.removeAllViews();

            adicionarMensagem(mensagem);
        });
    }

    private void adicionarMensagem(String mensagem) {

        TextView textView = new TextView(this);

        textView.setText(mensagem);

        textView.setTextColor(
                getColor(R.color.text_secondary)
        );

        textView.setTextSize(15);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(28);

        layoutInstallments.addView(textView, params);
    }

    private void mostrarErro(String mensagem) {

        runOnUiThread(() -> {

            if (isFinishing() || isDestroyed()) {
                return;
            }

            layoutInstallments.removeAllViews();

            adicionarMensagem(mensagem);

            Toast.makeText(
                    this,
                    mensagem,
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    private int dp(float valor) {

        return (int) (
                valor * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.shutdown();
    }
}
