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
import com.example.cofree.repository.ContaRepository;
import com.example.cofree.repository.TransferRepository;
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

public class Transfer extends AppCompatActivity {

    private ImageView buttonBack;

    private Input inputValor;
    private InputDate inputData;
    private InputTextArea inputObservacao;
    private InputSelect inputContaOrigem;
    private InputSelect inputContaDestino;

    private TextButton buttonExcluir;
    private FloatingActionButton buttonSalvar;

    private TransferRepository transferRepository;
    private ContaRepository contaRepository;

    private ExecutorService executor;

    private boolean modoEdicao = false;
    private int transferId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_transfer);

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

        transferRepository = new TransferRepository(this);
        contaRepository = new ContaRepository(this);

        executor = Executors.newSingleThreadExecutor();

        inicializarComponentes();
        configurarEventos();

        modoEdicao = getIntent().hasExtra("transfer_id");

        if (modoEdicao) {
            transferId = getIntent().getIntExtra("transfer_id", -1);
            buttonExcluir.setVisibility(View.VISIBLE);
        } else {
            buttonExcluir.setVisibility(View.GONE);
        }

        carregarContas();
    }

    private void inicializarComponentes() {

        buttonBack = findViewById(R.id.button_back);

        inputValor = findViewById(R.id.input_valor);
        inputData = findViewById(R.id.input_data);
        inputObservacao = findViewById(R.id.input_observacao);

        inputContaOrigem = findViewById(R.id.input_conta_origem);
        inputContaDestino = findViewById(R.id.input_conta_destino);

        buttonSalvar = findViewById(R.id.button_salvar);
        buttonExcluir = findViewById(R.id.button_excluir);

        inputValor.getEditText().addTextChangedListener(
                new MoedaTextWatcher(inputValor.getEditText())
        );
    }

    private void configurarEventos() {

        buttonBack.setOnClickListener(v -> finish());

        buttonSalvar.setOnClickListener(v -> salvarTransferencia());

        buttonExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void carregarContas() {

        bloquearFormulario(true);

        executor.execute(() -> {

            try {

                ApiResponse response = contaRepository.getAccounts();

                if (!response.isSuccessful()) {
                    mostrarErro(
                            "Erro ao carregar contas: HTTP "
                                    + response.getStatusCode()
                    );
                    return;
                }

                JSONArray contasJson = new JSONArray(response.getBody());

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

                runOnUiThread(() -> {

                    inputContaOrigem.setOptions(contasOptions);
                    inputContaDestino.setOptions(contasOptions);


                    if (contasOptions.length >= 2) {
                        inputContaOrigem.setSelectedId(contasOptions[0].getId());
                        inputContaDestino.setSelectedId(contasOptions[1].getId());
                    }

                    bloquearFormulario(false);

                    if (modoEdicao) {
                        carregarTransferencia();
                    }
                });

            } catch (Exception e) {

                Log.e("TRANSFER_API", "Erro ao carregar contas", e);

                mostrarErro(
                        "Não foi possível carregar as contas."
                );
            }
        });
    }

    private void carregarTransferencia() {

        executor.execute(() -> {

            try {

                ApiResponse response =
                        transferRepository.getTransfer(transferId);

                if (!response.isSuccessful()) {

                    Log.e(
                            "TRANSFER_API",
                            "Erro ao carregar transferência: HTTP "
                                    + response.getStatusCode()
                                    + " - " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar transferência: HTTP "
                                    + response.getStatusCode()
                    );

                    return;
                }

                JSONObject json = new JSONObject(response.getBody());

                if (json.has("data")
                        && json.opt("data") instanceof JSONObject) {
                    json = json.getJSONObject("data");
                }

                JSONObject transferencia = json;

                runOnUiThread(() ->
                        preencherFormulario(transferencia)
                );

            } catch (Exception e) {

                Log.e(
                        "TRANSFER_API",
                        "Erro ao consultar transferência",
                        e
                );

                mostrarErro(
                        "Erro ao carregar os dados da transferência."
                );
            }
        });
    }

    private void preencherFormulario(JSONObject transferencia) {

        double valor = transferencia.optDouble("value", 0);

        String valorFormatado =
                NumberFormat.getCurrencyInstance(
                        new Locale("pt", "BR")
                ).format(valor);

        inputValor.setValue(valorFormatado);

        inputObservacao.setValue(
                transferencia.optString("observation", "")
        );

        String data = transferencia.optString("date", "");

        if (data.length() >= 10) {

            try {

                String ano = data.substring(0, 4);
                String mes = data.substring(5, 7);
                String dia = data.substring(8, 10);

                inputData.setValue(
                        dia + "/" + mes + "/" + ano
                );

            } catch (Exception e) {

                Log.e(
                        "TRANSFER_API",
                        "Erro ao interpretar data",
                        e
                );
            }
        }

        inputContaOrigem.setSelectedId(
                transferencia.optInt("origin_account_id", -1)
        );

        inputContaDestino.setSelectedId(
                transferencia.optInt("destiny_account_id", -1)
        );
    }

    private void salvarTransferencia() {

        String valorTexto = inputValor.getValue().trim();
        String observacao = inputObservacao.getValue().trim();
        String dataTexto = inputData.getValue().trim();

        String numeros = valorTexto.replaceAll("[^0-9]", "");

        if (numeros.isEmpty() || numeros.equals("0")) {
            Toast.makeText(
                    this,
                    "Informe um valor válido.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        double valor = Double.parseDouble(numeros) / 100.0;

        SelectOption origemSelecionada =
                inputContaOrigem.getSelectedOption();

        SelectOption destinoSelecionada =
                inputContaDestino.getSelectedOption();

        if (origemSelecionada == null) {

            Toast.makeText(
                    this,
                    "Selecione a conta de origem.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (destinoSelecionada == null) {

            Toast.makeText(
                    this,
                    "Selecione a conta de destino.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (origemSelecionada.getId()
                == destinoSelecionada.getId()) {

            Toast.makeText(
                    this,
                    "A conta de origem e destino devem ser diferentes.",
                    Toast.LENGTH_LONG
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

            body.put("date", dataApi);
            body.put("value", valor);
            body.put("observation", observacao);

            body.put(
                    "origin_account_id",
                    origemSelecionada.getId()
            );

            body.put(
                    "destiny_account_id",
                    destinoSelecionada.getId()
            );

        } catch (Exception e) {

            Log.e("TRANSFER_API", "Erro ao montar JSON", e);

            mostrarErro(
                    "Erro ao preparar os dados da transferência."
            );

            return;
        }

        buttonSalvar.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response;

                if (modoEdicao) {

                    response = transferRepository.updateTransfer(
                            transferId,
                            body
                    );

                } else {

                    response = transferRepository.createTransfer(body);
                }

                runOnUiThread(() -> {

                    buttonSalvar.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                modoEdicao
                                        ? "Transferência atualizada com sucesso!"
                                        : "Transferência cadastrada com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        Log.e(
                                "TRANSFER_ERROR",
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

                Log.e(
                        "TRANSFER_API",
                        "Erro ao salvar transferência",
                        e
                );

                runOnUiThread(() -> {

                    buttonSalvar.setEnabled(true);

                    mostrarErro(
                            "Erro de conexão ao salvar transferência."
                    );
                });
            }
        });
    }

    private String converterDataParaISO(String data) {

        try {

            SimpleDateFormat formatoEntrada =
                    new SimpleDateFormat(
                            "dd/MM/yyyy",
                            Locale.getDefault()
                    );

            formatoEntrada.setLenient(false);

            SimpleDateFormat formatoSaida =
                    new SimpleDateFormat(
                            "yyyy-MM-dd",
                            Locale.US
                    );

            Date dataConvertida = formatoEntrada.parse(data);

            if (dataConvertida == null) {
                return null;
            }

            return formatoSaida.format(dataConvertida);

        } catch (ParseException e) {

            Log.e(
                    "TRANSFER_API",
                    "Data inválida: " + data,
                    e
            );

            return null;
        }
    }

    private void confirmarExclusao() {

        new AlertDialog.Builder(this)
                .setTitle("Excluir transferência")
                .setMessage(
                        "Tem certeza de que deseja excluir esta transferência?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) ->
                        excluirTransferencia()
                )
                .show();
    }

    private void excluirTransferencia() {

        buttonExcluir.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response =
                        transferRepository.deleteTransfer(transferId);

                runOnUiThread(() -> {

                    buttonExcluir.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Transferência excluída com sucesso!",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        Log.e(
                                "TRANSFER_API",
                                "Erro ao excluir: HTTP "
                                        + response.getStatusCode()
                                        + " - " + response.getBody()
                        );

                        mostrarErro(
                                "Não foi possível excluir a transferência."
                        );
                    }
                });

            } catch (IOException e) {

                Log.e(
                        "TRANSFER_API",
                        "Erro ao excluir transferência",
                        e
                );

                runOnUiThread(() -> {

                    buttonExcluir.setEnabled(true);

                    mostrarErro(
                            "Erro de conexão ao excluir transferência."
                    );
                });
            }
        });
    }

    private void bloquearFormulario(boolean bloquear) {

        buttonSalvar.setEnabled(!bloquear);

        inputValor.setEnabled(!bloquear);
        inputData.setEnabled(!bloquear);
        inputContaOrigem.setEnabled(!bloquear);
        inputContaDestino.setEnabled(!bloquear);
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
