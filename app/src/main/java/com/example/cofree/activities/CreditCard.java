package com.example.cofree.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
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
import com.example.cofree.repository.CreditCardRepository;
import com.example.cofree.ui.Input;
import com.example.cofree.ui.InputSelect;
import com.example.cofree.ui.TextButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreditCard extends AppCompatActivity {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private ImageView buttonBack;
    private Input inputNome;
    private Input inputLimite;
    private Input inputFechamento;
    private Input inputVencimento;
    private InputSelect inputBandeira;
    private TextButton buttonExcluir;
    private FloatingActionButton buttonSalvar;
    private TextView headerTitle;
    private CreditCardRepository repository;
    private int cardId = -1;
    private int selectedBrandId = -1;

    private boolean isEditing = false;
    private boolean brandsLoaded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_credit_card);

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

        repository = new CreditCardRepository(this);

        inicializarViews();
        configurarListeners();

        cardId = getIntent().getIntExtra("card_id", -1);
        isEditing = cardId != -1;

        configurarModoTela();
        carregarBandeiras();

        if (isEditing) {
            carregarCartao();
        }
    }

    private void inicializarViews() {

        buttonBack = findViewById(R.id.button_back);

        inputNome = findViewById(R.id.input_nome);
        inputLimite = findViewById(R.id.input_limite);
        inputBandeira = findViewById(R.id.input_bandeira);
        inputFechamento = findViewById(R.id.input_fechamento);
        inputVencimento = findViewById(R.id.input_vencimento);

        buttonExcluir = findViewById(R.id.button_excluir);
        buttonSalvar = findViewById(R.id.button_salvar);

        headerTitle = findViewById(R.id.header_title);
    }

    private void configurarListeners() {

        buttonBack.setOnClickListener(v -> finish());

        buttonSalvar.setOnClickListener(v -> salvarCartao());

        buttonExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void configurarModoTela() {

        if (isEditing) {

            headerTitle.setText("Editar cartão");
            buttonExcluir.setVisibility(View.VISIBLE);

        } else {

            headerTitle.setText("Novo cartão");
            buttonExcluir.setVisibility(View.GONE);
        }
    }

    private void carregarBandeiras() {

        executor.execute(() -> {

            try {

                ApiResponse response = repository.getBrands();

                if (!response.isSuccessful()) {

                    executarNaUI(() -> mostrarErro(
                            "Não foi possível carregar as bandeiras"
                    ));

                    return;
                }

                SelectOption[] options = repository.parseBrands(
                        response.getBody()
                );

                executarNaUI(() -> {

                    inputBandeira.setOptions(options);

                    brandsLoaded = true;

                    if (selectedBrandId != -1) {
                        inputBandeira.setSelectedId(selectedBrandId);

                    } else if (options.length > 0) {
                        inputBandeira.setSelectedId(options[0].getId());
                    }
                });

            } catch (Exception e) {

                executarNaUI(() -> mostrarErro(
                        "Erro ao carregar as bandeiras"
                ));
            }
        });
    }

    private void carregarCartao() {

        executor.execute(() -> {

            try {

                ApiResponse response = repository.getCard(cardId);

                if (!response.isSuccessful()) {

                    executarNaUI(() -> mostrarErro(
                            "Não foi possível carregar o cartão"
                    ));

                    return;
                }

                JSONObject json = extrairObjetoCartao(
                        response.getBody()
                );

                String nome = json.optString("title", "");
                String limite = json.optString("limit", "");
                String fechamento = json.optString("close_date", "");
                String vencimento = json.optString("due_date", "");

                int brandId = json.optInt("brand_id", -1);

                executarNaUI(() -> {

                    inputNome.setValue(nome);
                    inputLimite.setValue(limite);
                    inputFechamento.setValue(fechamento);
                    inputVencimento.setValue(vencimento);

                    selectedBrandId = brandId;

                    if (brandsLoaded && brandId != -1) {
                        inputBandeira.setSelectedId(brandId);
                    }
                });

            } catch (Exception e) {

                executarNaUI(() -> mostrarErro(
                        "Erro ao carregar os dados do cartão"
                ));
            }
        });
    }

    private JSONObject extrairObjetoCartao(String body)
            throws Exception {

        JSONObject json = new JSONObject(body);

        if (json.has("data")
                && json.opt("data") instanceof JSONObject) {

            json = json.getJSONObject("data");
        }

        if (json.has("credit_card")
                && json.opt("credit_card") instanceof JSONObject) {

            json = json.getJSONObject("credit_card");
        }

        return json;
    }

    private void salvarCartao() {

        String nome = inputNome.getValue().trim();
        String limiteTexto = inputLimite.getValue().trim();
        String fechamentoTexto = inputFechamento.getValue().trim();
        String vencimentoTexto = inputVencimento.getValue().trim();

        if (nome.isEmpty()) {
            mostrarErro("Informe o nome do cartão");
            return;
        }

        if (limiteTexto.isEmpty()) {
            mostrarErro("Informe o limite do cartão");
            return;
        }

        if (fechamentoTexto.isEmpty()) {
            mostrarErro("Informe o dia de fechamento");
            return;
        }

        if (vencimentoTexto.isEmpty()) {
            mostrarErro("Informe o dia de vencimento");
            return;
        }

        if (inputBandeira.getSelectedOption() == null) {
            mostrarErro("Escolha uma bandeira");
            return;
        }

        double limite;
        int fechamento;
        int vencimento;
        int brandId;

        try {

            limite = converterLimite(limiteTexto);

            fechamento = Integer.parseInt(fechamentoTexto);
            vencimento = Integer.parseInt(vencimentoTexto);

            brandId = inputBandeira.getSelectedOption().getId();

        } catch (Exception e) {

            mostrarErro("Verifique os valores informados");
            return;
        }

        if (limite <= 0) {
            mostrarErro("O limite deve ser maior que zero");
            return;
        }

        if (fechamento < 1 || fechamento > 31) {
            mostrarErro("O fechamento deve ser entre 1 e 31");
            return;
        }

        if (vencimento < 1 || vencimento > 31) {
            mostrarErro("O vencimento deve ser entre 1 e 31");
            return;
        }

        JSONObject data = new JSONObject();

        try {

            data.put("title", nome);
            data.put("brand_id", brandId);
            data.put("limit", limite);
            data.put("close_date", fechamento);
            data.put("due_date", vencimento);

        } catch (Exception e) {

            mostrarErro("Erro ao preparar os dados do cartão");
            return;
        }

        buttonSalvar.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response;

                if (isEditing) {
                    response = repository.updateCard(cardId, data);
                } else {
                    response = repository.createCard(data);
                }

                executarNaUI(() -> {

                    buttonSalvar.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                isEditing
                                        ? "Cartão atualizado com sucesso"
                                        : "Cartão cadastrado com sucesso",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        finish();

                    } else {

                        mostrarErro(extrairMensagemErro(
                                response.getBody()
                        ));
                    }
                });

            } catch (Exception e) {

                executarNaUI(() -> {

                    buttonSalvar.setEnabled(true);

                    mostrarErro("Erro ao salvar o cartão");
                });
            }
        });
    }

    // CONVERTER LIMITE SEM PERDER A PARTE DECIMAL
    private double converterLimite(String valor) {

        valor = valor
                .replace("R$", "")
                .replace(" ", "")
                .trim();

        if (valor.isEmpty()) {
            throw new NumberFormatException("Limite vazio");
        }

        int ultimaVirgula = valor.lastIndexOf(',');
        int ultimoPonto = valor.lastIndexOf('.');

        char separadorDecimal = '\0';

        if (ultimaVirgula != -1 && ultimoPonto != -1) {

            // Quando existem os dois separadores,
            // o último representa as casas decimais.
            separadorDecimal = ultimaVirgula > ultimoPonto
                    ? ','
                    : '.';

        } else if (ultimaVirgula != -1) {

            int casasDecimais = valor.length() - ultimaVirgula - 1;

            if (casasDecimais <= 2 && casasDecimais > 0) {
                separadorDecimal = ',';
            }

        } else if (ultimoPonto != -1) {

            int casasDecimais = valor.length() - ultimoPonto - 1;

            if (casasDecimais <= 2 && casasDecimais > 0) {
                separadorDecimal = '.';
            }
        }

        StringBuilder resultado = new StringBuilder();

        for (int i = 0; i < valor.length(); i++) {

            char caractere = valor.charAt(i);

            if (Character.isDigit(caractere)) {

                resultado.append(caractere);

            } else if (caractere == separadorDecimal) {

                resultado.append('.');
            }
        }

        double limite = Double.parseDouble(resultado.toString());

        if (Double.isNaN(limite) || Double.isInfinite(limite)) {
            throw new NumberFormatException("Limite inválido");
        }

        return limite;
    }

    private void confirmarExclusao() {

        new AlertDialog.Builder(this)
                .setTitle("Excluir cartão")
                .setMessage(
                        "Tem certeza que deseja excluir este cartão?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) ->
                        excluirCartao()
                )
                .show();
    }

    private void excluirCartao() {

        buttonExcluir.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response = repository.deleteCard(cardId);

                executarNaUI(() -> {

                    buttonExcluir.setEnabled(true);

                    if (response.isSuccessful()) {

                        Toast.makeText(
                                this,
                                "Cartão excluído com sucesso",
                                Toast.LENGTH_SHORT
                        ).show();

                        setResult(RESULT_OK);
                        Intent intent = new Intent(CreditCard.this, CreditCards.class);

                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                                | Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TASK);

                        startActivity(intent);
                        finish();

                    } else {

                        mostrarErro(extrairMensagemErro(
                                response.getBody()
                        ));
                    }
                });

            } catch (Exception e) {

                executarNaUI(() -> {

                    buttonExcluir.setEnabled(true);

                    mostrarErro("Erro ao excluir o cartão");
                });
            }
        });
    }

    private String extrairMensagemErro(String body) {

        try {

            JSONObject json = new JSONObject(body);

            if (json.has("message")) {
                return json.getString("message");
            }

            if (json.has("error")) {
                return json.getString("error");
            }

        } catch (Exception ignored) {
        }

        return "Não foi possível concluir a operação";
    }

    private void mostrarErro(String mensagem) {

        Toast.makeText(
                this,
                mensagem,
                Toast.LENGTH_LONG
        ).show();
    }

    private void executarNaUI(Runnable runnable) {
        runOnUiThread(runnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
