package com.example.cofree.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cofree.R;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.Categoria;
import com.example.cofree.repository.CategoriaRepository;
import com.example.cofree.repository.CreditCardExpenseRepository;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreditCardExpenseDetails extends AppCompatActivity {

    private static final String TAG = "CREDIT_EXPENSE_DETAILS";

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private final Locale localeBR = new Locale("pt", "BR");

    private int expenseId = -1;
    private int expenseCategoryId = -1;
    private int expenseCardId = -1;

    private String expenseTitle = "";
    private String expenseCategory = "";

    private CreditCardExpenseRepository expenseRepository;
    private CategoriaRepository categoriaRepository;
    private ApiClient apiClient;

    private ActivityResultLauncher<Intent> editExpenseLauncher;

    private ImageView buttonBack;
    private ImageView buttonEdit;

    private Button buttonEditName;
    private Button buttonEditCategory;
    private Button buttonDelete;

    private TextView txtTitle;
    private TextView txtValue;
    private TextView txtDate;
    private TextView txtStatus;
    private TextView txtExpenseName;
    private TextView txtCategory;
    private TextView txtCard;
    private TextView txtInstallments;

    private LinearLayout layoutInstallments;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        editExpenseLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {

                    if (result.getResultCode() == RESULT_OK) {
                        carregarDespesa();
                    }
                }
        );

        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_credit_card_expense_details);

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

        if (expenseId <= 0) {

            Toast.makeText(
                    this,
                    "Não foi possível identificar a despesa.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        expenseRepository =
                new CreditCardExpenseRepository(this);

        categoriaRepository =
                new CategoriaRepository(this);

        apiClient = new ApiClient(this);

        inicializarViews();
        configurarBotoes();

        carregarDespesa();
    }

    private void inicializarViews() {

        buttonBack = findViewById(R.id.button_back);
        buttonEdit = findViewById(R.id.button_edit_expense);

        buttonEditName = findViewById(R.id.button_edit_name);
        buttonEditCategory = findViewById(R.id.button_edit_category);
        buttonDelete = findViewById(R.id.button_delete_expense);

        txtTitle = findViewById(R.id.txt_expense_title);
        txtValue = findViewById(R.id.txt_expense_value);
        txtDate = findViewById(R.id.txt_expense_date);
        txtStatus = findViewById(R.id.txt_expense_status);

        txtExpenseName = findViewById(R.id.txt_expense_name);
        txtCategory = findViewById(R.id.txt_expense_category);
        txtCard = findViewById(R.id.txt_expense_card);
        txtInstallments = findViewById(R.id.txt_expense_installments);

        layoutInstallments = findViewById(R.id.layout_installments);
    }

    private void configurarBotoes() {

        buttonBack.setOnClickListener(v -> finish());

        buttonEdit.setOnClickListener(v ->
                abrirEdicaoCompleta()
        );

        buttonEditName.setOnClickListener(v ->
                abrirEdicaoNome()
        );

        buttonEditCategory.setOnClickListener(v ->
                carregarCategorias()
        );

        layoutInstallments.setOnClickListener(v ->
                abrirParcelamento()
        );

        buttonDelete.setOnClickListener(v ->
                confirmarExclusao()
        );
    }

    // =========================================================
    // CARREGAMENTO DA DESPESA
    // =========================================================

    private void carregarDespesa() {

        executor.execute(() -> {

            try {

                ApiResponse response =
                        expenseRepository.getExpense(expenseId);

                if (response == null) {
                    mostrarErro("Não foi possível carregar a despesa.");
                    return;
                }

                if (!response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro HTTP " + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    mostrarErro(
                            "Erro ao carregar despesa. Código: "
                                    + response.getStatusCode()
                    );

                    return;
                }

                JSONObject despesa =
                        new JSONObject(response.getBody());

                runOnUiThread(() ->
                        apresentarDespesa(despesa)
                );

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar despesa", e);

                mostrarErro(
                        "Erro ao carregar despesa: " + e.getMessage()
                );
            }
        });
    }

    private void apresentarDespesa(JSONObject despesa) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        expenseCardId = despesa.optInt("card_id", -1);

        expenseTitle = despesa.optString(
                "title",
                "Despesa"
        );

        expenseCategory = despesa.optString(
                "category",
                "Não informada"
        );

        expenseCategoryId = despesa.optInt(
                "expense_category_id",
                -1
        );

        double valor = parseValor(
                despesa.opt("value")
        );

        String data = despesa.optString(
                "date",
                ""
        );

        String cartao = despesa.optString(
                "card",
                "Não informado"
        );

        int quantidadeParcelas = despesa.optInt(
                "installments_count",
                1
        );

        txtTitle.setText(expenseTitle);
        txtExpenseName.setText(expenseTitle);

        txtValue.setText(formatarMoeda(valor));

        txtDate.setText(formatarData(data));

        txtCategory.setText(expenseCategory);

        txtCard.setText(cartao);

        if (quantidadeParcelas > 1) {

            txtStatus.setText("Compra parcelada");

            double valorParcela =
                    valor / quantidadeParcelas;

            txtInstallments.setText(
                    quantidadeParcelas + "x de "
                            + formatarMoeda(valorParcela)
            );

        } else {

            txtStatus.setText("Compra à vista");

            txtInstallments.setText(
                    "1x de " + formatarMoeda(valor)
            );
        }
    }

    // =========================================================
    // EDIÇÃO DO NOME
    // =========================================================

    private void abrirEdicaoNome() {

        EditText input = new EditText(this);

        input.setSingleLine(true);
        input.setText(expenseTitle);
        input.setSelection(input.getText().length());
        input.setHint("Nome da despesa");

        LinearLayout container = new LinearLayout(this);

        container.setPadding(
                dp(24),
                dp(8),
                dp(24),
                dp(8)
        );

        container.addView(
                input,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Editar nome")
                .setView(container)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Salvar", null)
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String novoNome = input.getText()
                                .toString()
                                .trim();

                        if (novoNome.isEmpty()) {

                            input.setError(
                                    "Informe o nome da despesa."
                            );

                            return;
                        }

                        if (novoNome.equals(expenseTitle)) {
                            dialog.dismiss();
                            return;
                        }

                        atualizarNome(novoNome, dialog);
                    });
        });

        dialog.show();
    }

    private void atualizarNome(
            String novoNome,
            AlertDialog dialog
    ) {

        executor.execute(() -> {

            try {

                JSONObject body = new JSONObject();

                body.put("title", novoNome);

                ApiResponse response = apiClient.request(
                        "/credit_card_expenses/"
                                + expenseId
                                + "/name",
                        "PATCH",
                        body
                );

                if (response == null || !response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro ao atualizar nome: "
                                    + (response == null
                                    ? "Resposta vazia"
                                    : response.getBody())
                    );

                    mostrarErro(
                            "Não foi possível atualizar o nome."
                    );

                    return;
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    expenseTitle = novoNome;

                    txtTitle.setText(novoNome);
                    txtExpenseName.setText(novoNome);

                    dialog.dismiss();

                    Toast.makeText(
                            this,
                            "Nome atualizado com sucesso.",
                            Toast.LENGTH_SHORT
                    ).show();
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao atualizar nome", e);

                mostrarErro(
                        "Erro ao atualizar nome: " + e.getMessage()
                );
            }
        });
    }

    // =========================================================
    // EDIÇÃO DA CATEGORIA
    // =========================================================

    private void carregarCategorias() {

        buttonEditCategory.setEnabled(false);

        executor.execute(() -> {

            try {

                List<Categoria> categorias =
                        categoriaRepository.getCategorias(
                                Categoria.TipoCategoria.DESPESA
                        );

                runOnUiThread(() -> {

                    buttonEditCategory.setEnabled(true);

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (categorias == null || categorias.isEmpty()) {

                        Toast.makeText(
                                this,
                                "Nenhuma categoria encontrada.",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    abrirSelecaoCategoria(categorias);
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao carregar categorias", e);

                runOnUiThread(() ->
                        buttonEditCategory.setEnabled(true)
                );

                mostrarErro(
                        "Não foi possível carregar as categorias."
                );
            }
        });
    }

    private void abrirSelecaoCategoria(
            List<Categoria> categorias
    ) {

        List<Categoria> categoriasValidas =
                new ArrayList<>();

        for (Categoria categoria : categorias) {

            if (categoria != null) {
                categoriasValidas.add(categoria);
            }
        }

        if (categoriasValidas.isEmpty()) {
            return;
        }

        String[] nomes = new String[categoriasValidas.size()];

        int categoriaSelecionada = -1;

        for (int i = 0; i < categoriasValidas.size(); i++) {

            Categoria categoria = categoriasValidas.get(i);

            nomes[i] = categoria.getNome();

            if (categoria.getId() == expenseCategoryId) {
                categoriaSelecionada = i;
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Editar categoria")
                .setSingleChoiceItems(
                        nomes,
                        categoriaSelecionada,
                        (d, which) -> {

                            Categoria selecionada =
                                    categoriasValidas.get(which);

                            atualizarCategoria(
                                    selecionada,
                                    (AlertDialog) d
                            );
                        }
                )
                .setNegativeButton("Cancelar", null)
                .create();

        dialog.show();
    }

    private void atualizarCategoria(
            Categoria categoria,
            AlertDialog dialog
    ) {

        if (categoria.getId() == expenseCategoryId) {
            dialog.dismiss();
            return;
        }

        dialog.dismiss();

        buttonEditCategory.setEnabled(false);

        executor.execute(() -> {

            try {

                JSONObject body = new JSONObject();

                body.put("category", categoria.getId());

                ApiResponse response = apiClient.request(
                        "/credit_card_expenses/"
                                + expenseId
                                + "/category",
                        "PATCH",
                        body
                );

                if (response == null || !response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro ao atualizar categoria: "
                                    + (response == null
                                    ? "Resposta vazia"
                                    : response.getBody())
                    );

                    habilitarBotaoCategoria();

                    mostrarErro(
                            "Não foi possível atualizar a categoria."
                    );

                    return;
                }

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    expenseCategoryId = categoria.getId();
                    expenseCategory = categoria.getNome();

                    txtCategory.setText(expenseCategory);

                    buttonEditCategory.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Categoria atualizada com sucesso.",
                            Toast.LENGTH_SHORT
                    ).show();
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao atualizar categoria", e);

                habilitarBotaoCategoria();

                mostrarErro(
                        "Erro ao atualizar categoria: " + e.getMessage()
                );
            }
        });
    }

    private void habilitarBotaoCategoria() {

        runOnUiThread(() -> {

            if (!isFinishing() && !isDestroyed()) {
                buttonEditCategory.setEnabled(true);
            }
        });
    }

    // =========================================================
    // PARCELAMENTO
    // =========================================================

    private void abrirParcelamento() {

        Intent intent = new Intent(
                this,
                CreditCardInstallments.class
        );

        intent.putExtra("expense_id", expenseId);
        intent.putExtra("expense_title", expenseTitle);

        startActivity(intent);
    }

    // =========================================================
    // EDIÇÃO COMPLETA
    // =========================================================

    private void abrirEdicaoCompleta() {

        Intent intent = new Intent(
                this,
                CreditCardExpense.class
        );

        intent.putExtra(
                "credit_card_expense_id",
                expenseId
        );

        intent.putExtra(
                "card_id",
                expenseCardId
        );

        editExpenseLauncher.launch(intent);
    }

    // =========================================================
    // EXCLUSÃO
    // =========================================================

    private void confirmarExclusao() {

        new AlertDialog.Builder(this)
                .setTitle("Excluir despesa")
                .setMessage(
                        "Tem certeza de que deseja excluir esta despesa?"
                )
                .setNegativeButton("Cancelar", (dialog, which) ->
                        dialog.dismiss()
                )
                .setPositiveButton("Excluir", (dialog, which) ->
                        excluirDespesa()
                )
                .show();
    }

    private void excluirDespesa() {

        buttonDelete.setEnabled(false);

        executor.execute(() -> {

            try {

                ApiResponse response =
                        expenseRepository.deleteExpense(expenseId);

                if (response == null) {

                    habilitarBotaoExcluir();

                    mostrarErro(
                            "Não foi possível excluir a despesa."
                    );

                    return;
                }

                if (!response.isSuccessful()) {

                    Log.e(
                            TAG,
                            "Erro ao excluir despesa. HTTP "
                                    + response.getStatusCode()
                                    + ": " + response.getBody()
                    );

                    habilitarBotaoExcluir();

                    mostrarErro(
                            "Erro ao excluir despesa. Código: "
                                    + response.getStatusCode()
                    );

                    return;
                }

                runOnUiThread(() -> {

                    Toast.makeText(
                            this,
                            "Despesa excluída com sucesso.",
                            Toast.LENGTH_SHORT
                    ).show();

                    setResult(RESULT_OK);
                    finish();
                });

            } catch (Exception e) {

                Log.e(TAG, "Erro ao excluir despesa", e);

                habilitarBotaoExcluir();

                mostrarErro(
                        "Erro ao excluir despesa: " + e.getMessage()
                );
            }
        });
    }

    private void habilitarBotaoExcluir() {

        runOnUiThread(() -> {

            if (!isFinishing() && !isDestroyed()) {
                buttonDelete.setEnabled(true);
            }
        });
    }

    // =========================================================
    // FORMATAÇÃO E UTILITÁRIOS
    // =========================================================

    private double parseValor(Object valor) {

        if (valor == null) {
            return 0;
        }

        try {

            if (valor instanceof Number) {
                return ((Number) valor).doubleValue();
            }

            String texto = valor.toString()
                    .replace("R$", "")
                    .replace(" ", "")
                    .trim();

            if (texto.contains(",")) {
                texto = texto.replace(".", "")
                        .replace(",", ".");
            }

            return Double.parseDouble(texto);

        } catch (NumberFormatException e) {

            Log.e(TAG, "Valor inválido: " + valor);

            return 0;
        }
    }

    private String formatarMoeda(double valor) {

        return NumberFormat
                .getCurrencyInstance(localeBR)
                .format(valor);
    }

    private String formatarData(String data) {

        if (data == null || data.isEmpty() || data.equals("null")) {
            return "Data não informada";
        }

        try {

            LocalDate localDate =
                    LocalDate.parse(data.substring(0, 10));

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern(
                            "EEEE, d 'de' MMMM",
                            localeBR
                    );

            String resultado = localDate.format(formatter);

            return resultado.substring(0, 1).toUpperCase(localeBR)
                    + resultado.substring(1);

        } catch (Exception e) {

            Log.e(TAG, "Erro ao formatar data: " + data, e);

            return data;
        }
    }

    private int dp(float valor) {

        return (int) (
                valor * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    private void mostrarErro(String mensagem) {

        runOnUiThread(() -> {

            if (!isFinishing() && !isDestroyed()) {

                Toast.makeText(
                        this,
                        mensagem,
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        executor.shutdown();
    }
}
