package com.example.cofree.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cofree.R;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.SelectOption;
import com.example.cofree.repository.IncomeRepository;
import com.example.cofree.ui.Input;
import com.example.cofree.ui.InputDate;
import com.example.cofree.ui.InputSelect;
import com.example.cofree.ui.InputTextArea;
import com.example.cofree.ui.MoedaTextWatcher;
import com.example.cofree.ui.TextButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.NumberFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Income extends AppCompatActivity {

    private ImageView buttonBack;

    private Input inputValor;
    private Input inputTitulo;
    private InputDate inputData;
    private InputTextArea inputObservacao;
    private InputSelect inputCategoria;
    private InputSelect inputConta;

    private TextButton buttonExcluir;
    private FloatingActionButton buttonSalvar;

    private IncomeRepository incomeRepository;
    private ExecutorService executor;

    private boolean modoEdicao = false;
    private int incomeId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_income);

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

        incomeRepository = new IncomeRepository(this);
        executor = Executors.newSingleThreadExecutor();

        inicializarComponentes();
        configurarEventos();

        modoEdicao = getIntent().hasExtra("income_id");

        if (modoEdicao) {
            incomeId = getIntent().getIntExtra("income_id", -1);
            buttonExcluir.setVisibility(View.VISIBLE);
        } else {
            buttonExcluir.setVisibility(View.GONE);
        }

        carregarOpcoes();
    }

    private void inicializarComponentes() {

        buttonBack = findViewById(R.id.button_back);

        inputValor = findViewById(R.id.input_valor);
        inputTitulo = findViewById(R.id.input_titulo);
        inputData = findViewById(R.id.input_data);
        inputCategoria = findViewById(R.id.input_categoria);
        inputConta = findViewById(R.id.input_conta);
        inputObservacao = findViewById(R.id.input_observacao);

        buttonSalvar = findViewById(R.id.button_salvar);
        buttonExcluir = findViewById(R.id.button_excluir);

        inputValor.getEditText().addTextChangedListener(
                new MoedaTextWatcher(inputValor.getEditText())
        );
    }

    private void configurarEventos() {

        buttonBack.setOnClickListener(v -> finish());

        buttonSalvar.setOnClickListener(v -> salvarReceita());

        buttonExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void carregarOpcoes() {

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                ApiResponse contasResponse =
                        incomeRepository.getAccounts();

                ApiResponse categoriasResponse =
                        incomeRepository.getIncomeCategories();

                if (!contasResponse.isSuccessful()) {
                    mostrarErro(
                            "Erro ao carregar contas: HTTP "
                                    + contasResponse.getStatusCode()
                    );
                    return;
                }

                if (!categoriasResponse.isSuccessful()) {
                    mostrarErro(
                            "Erro ao carregar categorias: HTTP "
                                    + categoriasResponse.getStatusCode()
                    );
                    return;
                }

                JSONArray contasJson =
                        new JSONArray(contasResponse.getBody());

                JSONArray categoriasJson =
                        new JSONArray(categoriasResponse.getBody());

                SelectOption[] contasOptions =
                        new SelectOption[contasJson.length()];

                for (int i = 0; i < contasJson.length(); i++) {

                    JSONObject item = contasJson.getJSONObject(i);

                    int id = item.getInt("id");
                    String nome = item.getString("title");

                    double saldo = Double.parseDouble(
                            item.optString("current_balance", "0")
                    );

                    String saldoFormatado =
                            NumberFormat.getCurrencyInstance(
                                    new Locale("pt", "BR")
                            ).format(saldo);

                    contasOptions[i] = new SelectOption(
                            id,
                            nome,
                            saldoFormatado
                    );
                }

                SelectOption[] categoriasOptions =
                        new SelectOption[categoriasJson.length()];

                for (int i = 0; i < categoriasJson.length(); i++) {

                    JSONObject item =
                            categoriasJson.getJSONObject(i);

                    categoriasOptions[i] = new SelectOption(
                            item.getInt("id"),
                            item.getString("title")
                    );
                }

                runOnUiThread(() -> {

                    inputConta.setOptions(contasOptions);
                    inputCategoria.setOptions(categoriasOptions);

                    bloquearFormulario(false);

                    if (modoEdicao) {
                        carregarReceita();
                    }
                });

            } catch (Exception e) {

                Log.e("INCOME_API", "Erro ao carregar opções", e);

                mostrarErro(
                        "Não foi possível carregar contas e categorias."
                );
            }
        });
    }

    private void carregarReceita() {

        executor.execute(() -> {

            try {

                ApiResponse response =
                        incomeRepository.getIncome(incomeId);

                if (!response.isSuccessful()) {
                    Log.e(
                            "INCOME_API",
                            "Erro ao carregar receita: HTTP "
                                    + response.getStatusCode()
                                    + " - " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar receita: HTTP "
                                    + response.getStatusCode()
                    );
                    return;
                }

                JSONObject json = new JSONObject(response.getBody());

                if (json.has("data")
                        && json.opt("data") instanceof JSONObject) {
                    json = json.getJSONObject("data");
                }

                JSONObject receita = json;

                runOnUiThread(() -> preencherFormulario(receita));

            } catch (Exception e) {

                Log.e("INCOME_API", "Erro ao consultar receita", e);

                mostrarErro("Erro ao carregar os dados da receita.");
            }
        });
    }

    private void preencherFormulario(JSONObject receita) {

        inputTitulo.setValue(receita.optString("title", ""));

        double valor = receita.optDouble("value", 0);

        String valorFormatado =
                NumberFormat.getCurrencyInstance(
                        new Locale("pt", "BR")
                ).format(valor);

        inputValor.setValue(valorFormatado);

        inputObservacao.setValue(
                receita.optString("observation", "")
        );

        String data = receita.optString("date", "");

        if (data.length() >= 10) {

            try {

                String ano = data.substring(0, 4);
                String mes = data.substring(5, 7);
                String dia = data.substring(8, 10);

                inputData.setValue(dia + "/" + mes + "/" + ano);

            } catch (Exception e) {
                Log.e("INCOME_API", "Erro ao interpretar data", e);
            }
        }

        inputCategoria.setSelectedId(
                receita.optInt("income_category_id", -1)
        );

        inputConta.setSelectedId(
                receita.optInt("account_id", -1)
        );
    }

    private void salvarReceita() {

        String titulo = inputTitulo.getValue().trim();
        String valorTexto = inputValor.getValue().trim();
        String observacao = inputObservacao.getValue().trim();
        String dataTexto = inputData.getValue().trim();

        if (titulo.isEmpty()) {
            inputTitulo.setError("Informe o título.");
            return;
        }

        inputTitulo.clearError();

        String numeros = valorTexto.replaceAll("[^0-9]", "");

        if (numeros.isEmpty() || numeros.equals("0")) {
            inputValor.setError("Informe um valor válido.");
            return;
        }

        double valor = Double.parseDouble(numeros) / 100.0;

        SelectOption categoriaSelecionada =
                inputCategoria.getSelectedOption();

        SelectOption contaSelecionada =
                inputConta.getSelectedOption();

        if (categoriaSelecionada == null) {
            Toast.makeText(
                    this,
                    "Selecione uma categoria.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (contaSelecionada == null) {
            Toast.makeText(
                    this,
                    "Selecione uma conta.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String dataApi = converterDataParaISO(dataTexto);

        if (dataApi == null) {

            Toast.makeText(
                    this,
                    "Informe uma data válida.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        JSONObject body = new JSONObject();

        try {

            body.put("title", titulo);
            body.put("observation", observacao);
            body.put("value", valor);
            body.put("date", dataApi);

            body.put(
                    "income_category_id",
                    categoriaSelecionada.getId()
            );

            body.put(
                    "account_id",
                    contaSelecionada.getId()
            );

        } catch (Exception e) {

            Log.e("INCOME_API", "Erro ao montar JSON", e);
            mostrarErro("Erro ao preparar os dados da receita.");
            return;
        }

        buttonSalvar.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response;

                if (modoEdicao) {
                    response = incomeRepository.updateIncome(
                            incomeId,
                            body
                    );
                } else {
                    response = incomeRepository.createIncome(body);
                }

                runOnUiThread(() -> {

                    buttonSalvar.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                modoEdicao
                                        ? "Receita atualizada com sucesso!"
                                        : "Receita cadastrada com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        Log.e(
                                "INCOME_ERROR",
                                "Status: " + response.getStatusCode()
                                        + " | Body: " + response.getBody()
                        );

                        Toast.makeText(
                                this,
                                "Erro " + response.getStatusCode()
                                        + ": " + response.getBody(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (IOException e) {

                Log.e("INCOME_API", "Erro ao salvar receita", e);

                runOnUiThread(() -> {

                    buttonSalvar.setEnabled(true);

                    mostrarErro("Erro de conexão ao salvar receita.");
                });
            }
        });
    }

    private String converterDataParaISO(String data) {

        try {

            SimpleDateFormat formatoEntrada =
                    new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

            formatoEntrada.setLenient(false);

            SimpleDateFormat formatoSaida =
                    new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            Date dataConvertida = formatoEntrada.parse(data);

            if (dataConvertida == null) {
                return null;
            }

            return formatoSaida.format(dataConvertida);

        } catch (ParseException e) {

            Log.e("INCOME_API", "Data inválida: " + data, e);

            return null;
        }
    }

    private void confirmarExclusao() {

        new AlertDialog.Builder(this)
                .setTitle("Excluir receita")
                .setMessage(
                        "Tem certeza de que deseja excluir esta receita?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) ->
                        excluirReceita()
                )
                .show();
    }

    private void excluirReceita() {

        buttonExcluir.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response =
                        incomeRepository.deleteIncome(incomeId);

                runOnUiThread(() -> {

                    buttonExcluir.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Receita excluída com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        Log.e(
                                "INCOME_API",
                                "Erro ao excluir: HTTP "
                                        + response.getStatusCode()
                                        + " - " + response.getBody()
                        );

                        mostrarErro(
                                "Não foi possível excluir a receita."
                        );
                    }
                });

            } catch (IOException e) {

                Log.e("INCOME_API", "Erro ao excluir receita", e);

                runOnUiThread(() -> {

                    buttonExcluir.setEnabled(true);

                    mostrarErro("Erro de conexão ao excluir receita.");
                });
            }
        });
    }

    private void bloquearFormulario(boolean bloquear) {

        buttonSalvar.setEnabled(!bloquear);

        inputTitulo.setEnabled(!bloquear);
        inputValor.setEnabled(!bloquear);
        inputData.setEnabled(!bloquear);
        inputCategoria.setEnabled(!bloquear);
        inputConta.setEnabled(!bloquear);
        inputObservacao.setEnabled(!bloquear);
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
