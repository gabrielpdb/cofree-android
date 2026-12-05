package com.example.cofree.activities;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cofree.R;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.SelectOption;
import com.example.cofree.repository.ExpenseRepository;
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

public class Expense extends AppCompatActivity {

    private static final String TAG = "Expense";

    ImageView buttonBack;
    Input inputValor;
    Input inputTitulo;
    InputDate inputData;
    InputTextArea inputObservacao;
    InputSelect inputCategoria;
    InputSelect inputConta;
    TextButton buttonExcluir;
    FloatingActionButton buttonSalvar;

    private ExpenseRepository expenseRepository;
    private ExecutorService executor;

    private boolean modoEdicao = false;
    private int expenseId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_expense);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );
            return insets;
        });

        expenseRepository = new ExpenseRepository(this);
        executor = Executors.newSingleThreadExecutor();

        inicializarViews();
        configurarEventos();

        if (getIntent().hasExtra("expense_id")) {
            modoEdicao = true;
            expenseId = getIntent().getIntExtra("expense_id", -1);
            buttonExcluir.setVisibility(android.view.View.VISIBLE);
        } else {
            buttonExcluir.setVisibility(android.view.View.GONE);
        }

        carregarOpcoes();
    }

    private void inicializarViews() {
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

        buttonSalvar.setOnClickListener(v -> salvarDespesa());

        buttonExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void carregarOpcoes() {
        bloquearFormulario(true);

        executor.execute(() -> {
            try {
                ApiResponse contasResponse = expenseRepository.getAccounts();
                ApiResponse categoriasResponse = expenseRepository.getExpenseCategories();

                if (!contasResponse.isSuccessful()) {
                    throw new IOException("Erro ao carregar contas.");
                }

                if (!categoriasResponse.isSuccessful()) {
                    throw new IOException("Erro ao carregar categorias.");
                }

                JSONArray contasJson = new JSONArray(contasResponse.getBody());
                JSONArray categoriasJson = new JSONArray(categoriasResponse.getBody());

                SelectOption[] contas = new SelectOption[contasJson.length()];
                SelectOption[] categorias = new SelectOption[categoriasJson.length()];

                for (int i = 0; i < contasJson.length(); i++) {
                    JSONObject conta = contasJson.getJSONObject(i);

                    int id = conta.getInt("id");
                    String titulo = conta.getString("title");
                    double saldo = conta.optDouble("current_balance", 0);

                    NumberFormat formato = NumberFormat.getCurrencyInstance(
                            new Locale("pt", "BR")
                    );

                    contas[i] = new SelectOption(
                            id,
                            titulo,
                            formato.format(saldo)
                    );
                }

                for (int i = 0; i < categoriasJson.length(); i++) {
                    JSONObject categoria = categoriasJson.getJSONObject(i);

                    int id = categoria.getInt("id");
                    String titulo = categoria.getString("title");

                    categorias[i] = new SelectOption(id, titulo);
                }

                runOnUiThread(() -> {
                    inputConta.setOptions(contas);
                    inputCategoria.setOptions(categorias);

                    bloquearFormulario(false);

                    if (modoEdicao) {
                        carregarDespesa();
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Erro ao carregar opções", e);

                runOnUiThread(() -> {
                    bloquearFormulario(false);
                    mostrarErro("Não foi possível carregar as contas e categorias.");
                });
            }
        });
    }

    private void carregarDespesa() {
        bloquearFormulario(true);

        executor.execute(() -> {
            try {
                ApiResponse response = expenseRepository.getExpense(expenseId);

                if (!response.isSuccessful()) {
                    throw new IOException("Erro ao carregar despesa.");
                }

                JSONObject json = new JSONObject(response.getBody());

                if (json.opt("data") instanceof JSONObject) {
                    json = json.getJSONObject("data");
                }

                JSONObject despesa = json;

                runOnUiThread(() -> {
                    preencherFormulario(despesa);
                    bloquearFormulario(false);
                });

            } catch (Exception e) {
                Log.e(TAG, "Erro ao carregar despesa", e);

                runOnUiThread(() -> {
                    bloquearFormulario(false);
                    mostrarErro("Não foi possível carregar a despesa.");
                });
            }
        });
    }

    private void preencherFormulario(JSONObject despesa) {
        try {
            inputTitulo.setValue(despesa.optString("title", ""));

            double valor = despesa.optDouble("value", 0);

            NumberFormat formato = NumberFormat.getCurrencyInstance(
                    new Locale("pt", "BR")
            );

            inputValor.setValue(formato.format(valor));

            inputObservacao.setValue(
                    despesa.optString("observation", "")
            );

            String data = despesa.optString("date", "");

            if (!data.isEmpty() && data.length() >= 10) {
                data = data.substring(0, 10);

                SimpleDateFormat formatoApi = new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.getDefault()
                );

                SimpleDateFormat formatoTela = new SimpleDateFormat(
                        "dd/MM/yyyy",
                        Locale.getDefault()
                );

                Date dataConvertida = formatoApi.parse(data);

                if (dataConvertida != null) {
                    inputData.setValue(formatoTela.format(dataConvertida));
                }
            }

            inputCategoria.setSelectedId(
                    despesa.optInt("expense_category_id", -1)
            );

            inputConta.setSelectedId(
                    despesa.optInt("account_id", -1)
            );

        } catch (Exception e) {
            Log.e(TAG, "Erro ao preencher formulário", e);
            mostrarErro("Erro ao preencher os dados da despesa.");
        }
    }

    private void salvarDespesa() {
        String titulo = inputTitulo.getValue().trim();
        String valorTexto = inputValor.getValue().trim();
        String observacao = inputObservacao.getValue().trim();
        String dataTexto = inputData.getValue().trim();

        SelectOption categoriaSelecionada = inputCategoria.getSelectedOption();
        SelectOption contaSelecionada = inputConta.getSelectedOption();

        if (titulo.isEmpty()) {
            mostrarErro("Informe o título da despesa.");
            return;
        }

        if (valorTexto.isEmpty()) {
            mostrarErro("Informe o valor da despesa.");
            return;
        }

        double valor;

        try {
            String valorNumerico = valorTexto.replaceAll("[^0-9]", "");
            valor = Double.parseDouble(valorNumerico) / 100.0;

            if (valor <= 0) {
                mostrarErro("Informe um valor maior que zero.");
                return;
            }

        } catch (NumberFormatException e) {
            mostrarErro("Valor inválido.");
            return;
        }

        if (categoriaSelecionada == null) {
            mostrarErro("Selecione uma categoria.");
            return;
        }

        if (contaSelecionada == null) {
            mostrarErro("Selecione uma conta.");
            return;
        }

        if (dataTexto.isEmpty()) {
            mostrarErro("Informe a data da despesa.");
            return;
        }

        String dataApi;

        try {
            SimpleDateFormat formatoTela = new SimpleDateFormat(
                    "dd/MM/yyyy",
                    Locale.getDefault()
            );

            formatoTela.setLenient(false);

            Date data = formatoTela.parse(dataTexto);

            if (data == null) {
                mostrarErro("Data inválida.");
                return;
            }

            SimpleDateFormat formatoApi = new SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.getDefault()
            );

            dataApi = formatoApi.format(data);

        } catch (ParseException e) {
            mostrarErro("Data inválida.");
            return;
        }

        JSONObject body = new JSONObject();

        try {
            body.put("title", titulo);
            body.put("observation", observacao);
            body.put("value", valor);
            body.put("date", dataApi);
            body.put("expense_category_id", categoriaSelecionada.getId());
            body.put("account_id", contaSelecionada.getId());

        } catch (Exception e) {
            Log.e(TAG, "Erro ao preparar os dados", e);
            mostrarErro("Erro ao preparar os dados.");
            return;
        }

        bloquearFormulario(true);

        executor.execute(() -> {
            try {
                ApiResponse response;

                if (modoEdicao) {
                    response = expenseRepository.updateExpense(expenseId, body);
                } else {
                    response = expenseRepository.createExpense(body);
                }

                runOnUiThread(() -> {
                    bloquearFormulario(false);

                    if (response.isSuccessful()) {
                        Toast.makeText(
                                this,
                                modoEdicao
                                        ? "Despesa atualizada com sucesso!"
                                        : "Despesa cadastrada com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {
                        Log.e(TAG, "Erro ao salvar despesa: " + response.getBody());
                        mostrarErro("Não foi possível salvar a despesa.");
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Erro ao salvar despesa", e);

                runOnUiThread(() -> {
                    bloquearFormulario(false);
                    mostrarErro("Erro de comunicação com o servidor.");
                });
            }
        });
    }

    private void confirmarExclusao() {
        new AlertDialog.Builder(this)
                .setTitle("Excluir despesa")
                .setMessage("Tem certeza que deseja excluir esta despesa?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) -> excluirDespesa())
                .show();
    }

    private void excluirDespesa() {
        bloquearFormulario(true);

        executor.execute(() -> {
            try {
                ApiResponse response = expenseRepository.deleteExpense(expenseId);

                runOnUiThread(() -> {
                    bloquearFormulario(false);

                    if (response.isSuccessful()) {
                        Toast.makeText(
                                this,
                                "Despesa excluída com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {
                        Log.e(TAG, "Erro ao excluir despesa: " + response.getBody());
                        mostrarErro("Não foi possível excluir a despesa.");
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Erro ao excluir despesa", e);

                runOnUiThread(() -> {
                    bloquearFormulario(false);
                    mostrarErro("Erro de comunicação com o servidor.");
                });
            }
        });
    }

    private void bloquearFormulario(boolean bloquear) {
        inputValor.setEnabled(!bloquear);
        inputTitulo.setEnabled(!bloquear);
        inputData.setEnabled(!bloquear);
        inputObservacao.setEnabled(!bloquear);
        inputCategoria.setEnabled(!bloquear);
        inputConta.setEnabled(!bloquear);

        buttonSalvar.setEnabled(!bloquear);
        buttonExcluir.setEnabled(!bloquear);
    }

    private void mostrarErro(String mensagem) {
        Toast.makeText(this, mensagem, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (executor != null) {
            executor.shutdown();
        }
    }
}
