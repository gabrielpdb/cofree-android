package com.example.cofree.activities;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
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
import com.example.cofree.repository.ContaRepository;
import com.example.cofree.ui.Input;
import com.example.cofree.ui.InputColor;
import com.example.cofree.ui.InputSelect;
import com.example.cofree.ui.MoedaTextWatcher;
import com.example.cofree.ui.TextButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONObject;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Account extends AppCompatActivity {

    private ImageView buttonBack;
    private TextButton buttonExcluir;
    private FloatingActionButton buttonSalvar;

    private Input inputNome;
    private Input inputValor;
    private InputSelect inputTipo;
    private InputColor inputCor;
    private CheckBox inputRendimento;

    private ContaRepository contaRepository;
    private ExecutorService executor;

    private boolean modoEdicao = false;

    private int accountId;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_account);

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

        contaRepository = new ContaRepository(this);
        executor = Executors.newSingleThreadExecutor();

        // Componentes
        buttonBack = findViewById(R.id.button_back);
        buttonExcluir = findViewById(R.id.button_excluir);
        buttonSalvar = findViewById(R.id.button_salvar);

        inputNome = findViewById(R.id.input_nome);
        inputValor = findViewById(R.id.input_valor);
        inputTipo = findViewById(R.id.input_tipo);
        inputCor = findViewById(R.id.input_cor);
        inputRendimento = findViewById(R.id.input_rendimento);

        inputValor.getEditText().addTextChangedListener(
                new MoedaTextWatcher(inputValor.getEditText())
        );

        // Tipos de conta
        inputTipo.setOptions(new SelectOption[]{
                new SelectOption(1, "Dinheiro"),
                new SelectOption(2, "Conta Corrente"),
                new SelectOption(3, "Investimento"),
                new SelectOption(4, "Conta Poupança"),
                new SelectOption(5, "Outro")
        });

        // Verifica se está editando
        modoEdicao = getIntent().hasExtra("account_id");

        if (modoEdicao) {
            carregarDadosConta();
            buttonExcluir.setVisibility(View.VISIBLE);
        } else {
            inputTipo.setSelectedId(1);
            buttonExcluir.setVisibility(View.GONE);
        }

        // Eventos
        buttonBack.setOnClickListener(v -> finish());

        buttonSalvar.setOnClickListener(v -> salvarConta());

        buttonExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void carregarDadosConta() {

        accountId = getIntent().getIntExtra("account_id", -1);
        userId = getIntent().getIntExtra("account_user_id", -1);

        String nome = getIntent().getStringExtra("account_title");
        double saldo = getIntent().getDoubleExtra("account_balance", 0);
        String cor = getIntent().getStringExtra("account_color");
        boolean hasYield = getIntent().getBooleanExtra(
                "account_has_yield", false
        );
        int tipoId = getIntent().getIntExtra("account_type_id", 1);

        inputNome.setValue(nome);
        inputValor.setValue(
                java.text.NumberFormat.getCurrencyInstance(
                        new java.util.Locale("pt", "BR")
                ).format(saldo)
        );
        inputTipo.setSelectedId(tipoId);
        inputCor.setSelectedColor(cor);
        inputRendimento.setChecked(hasYield);


    }

    private void salvarConta() {

        String nome = inputNome.getValue().trim();
        String valorTexto = inputValor.getValue().trim();

        if (nome.isEmpty()) {
            inputNome.setError("Informe o nome da conta.");
            return;
        }

        inputNome.clearError();

        if (valorTexto.isEmpty()) {
            inputValor.setError("Informe o saldo.");
            return;
        }

        inputValor.clearError();

        double saldo;

        try {

            String valorNumerico = valorTexto.replaceAll("[^0-9]", "");

            saldo = valorNumerico.isEmpty()
                    ? 0
                    : Double.parseDouble(valorNumerico) / 100.0;

            if (!Double.isFinite(saldo) || saldo < 0) {
                inputValor.setError("Informe um valor válido.");
                return;
            }

        } catch (NumberFormatException e) {
            inputValor.setError("Informe um valor válido.");
            return;
        }

        SelectOption tipoSelecionado = inputTipo.getSelectedOption();

        if (tipoSelecionado == null) {
            Toast.makeText(
                    this,
                    "Selecione o tipo da conta.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        int tipoId = tipoSelecionado.getId();

        String cor = inputCor.getSelectedColor();
        boolean hasYield = inputRendimento.isChecked();

        JSONObject body = new JSONObject();

        try {

            body.put("title", nome);

            if (modoEdicao) {
                body.put("current_balance", saldo);
                body.put("user_id", userId);
            } else {
                body.put("initial_balance", saldo);
            }

            body.put("color", cor);
            body.put("has_yield", hasYield);
            body.put("account_type_id", tipoId);

        } catch (Exception e) {

            Log.e("CONTAS_API", "Erro ao montar JSON", e);

            Toast.makeText(
                    this,
                    "Erro ao preparar os dados da conta.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        buttonSalvar.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response;

                if (modoEdicao) {
                    response = contaRepository.updateAccount(
                            accountId,
                            body
                    );
                } else {
                    response = contaRepository.createAccount(body);
                }

                runOnUiThread(() -> {

                    buttonSalvar.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                modoEdicao
                                        ? "Conta atualizada com sucesso!"
                                        : "Conta cadastrada com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        Log.e(
                                "CONTAS_API",
                                "HTTP " + response.getStatusCode()
                                        + ": " + response.getBody()
                        );

                        Toast.makeText(
                                this,
                                "Não foi possível salvar a conta.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (IOException e) {

                Log.e("CONTAS_API", "Erro ao salvar conta", e);

                runOnUiThread(() -> {

                    buttonSalvar.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Erro de conexão ao salvar conta.",
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    private void confirmarExclusao() {

        new AlertDialog.Builder(this)
                .setTitle("Excluir conta")
                .setMessage(
                        "Tem certeza de que deseja excluir esta conta?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) ->
                        excluirConta()
                )
                .show();
    }

    private void excluirConta() {

        buttonExcluir.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response =
                        contaRepository.deleteAccount(accountId);

                runOnUiThread(() -> {

                    buttonExcluir.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Conta excluída com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        Log.e(
                                "CONTAS_API",
                                "Erro ao excluir: HTTP "
                                        + response.getStatusCode()
                                        + " - " + response.getBody()
                        );

                        Toast.makeText(
                                this,
                                "Não foi possível excluir a conta.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });

            } catch (IOException e) {

                Log.e("CONTAS_API", "Erro ao excluir conta", e);

                runOnUiThread(() -> {

                    buttonExcluir.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Erro de conexão ao excluir conta.",
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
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
