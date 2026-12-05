package com.example.cofree.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.cofree.R;
import com.example.cofree.model.Categoria;
import com.example.cofree.model.SelectOption;
import com.example.cofree.repository.CategoriaRepository;
import com.example.cofree.ui.Input;
import com.example.cofree.ui.InputColor;
import com.example.cofree.ui.InputSelect;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Category extends AppCompatActivity {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private InputSelect inputTipo;
    private Input inputNome;
    private InputColor inputCor;
    private View buttonExcluir;
    private FloatingActionButton buttonSalvar;
    private CategoriaRepository repository;
    private int categoryId = -1;
    private Categoria.TipoCategoria tipoSelecionado =
            Categoria.TipoCategoria.RECEITA;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);

        repository = new CategoriaRepository(this);

        inputTipo = findViewById(R.id.input_tipo);
        inputNome = findViewById(R.id.input_nome);
        inputCor = findViewById(R.id.input_cor);
        buttonExcluir = findViewById(R.id.button_excluir);
        buttonSalvar = findViewById(R.id.button_salvar);

        findViewById(R.id.button_back).setOnClickListener(v -> finish());

        configurarTipo();
        carregarDadosRecebidos();

        buttonSalvar.setOnClickListener(v -> salvarCategoria());

        buttonExcluir.setOnClickListener(v -> confirmarExclusao());
    }

    private void configurarTipo() {
        inputTipo.setOptions(new SelectOption[]{
                new SelectOption(1, "Receita"),
                new SelectOption(2, "Despesa")
        });

        inputTipo.setSelectedId(
                tipoSelecionado == Categoria.TipoCategoria.RECEITA ? 1 : 2
        );

        inputTipo.setOnClickListener(v -> {
            if (categoryId != -1) {
                Toast.makeText(
                        this,
                        "Não é possível alterar o tipo de uma categoria existente.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void carregarDadosRecebidos() {
        categoryId = getIntent().getIntExtra("category_id", -1);

        int tipo = getIntent().getIntExtra("category_type", 1);

        tipoSelecionado = tipo == 2
                ? Categoria.TipoCategoria.DESPESA
                : Categoria.TipoCategoria.RECEITA;

        inputTipo.setSelectedId(tipo);

        if (categoryId != -1) {
            inputNome.setValue(
                    getIntent().getStringExtra("category_name")
            );

            String cor = getIntent().getStringExtra("category_color");

            if (cor != null && !cor.isEmpty()) {
                inputCor.setSelectedColor(cor);
            }

            buttonExcluir.setVisibility(View.VISIBLE);

            TextView headerTitle = findViewById(R.id.header_title);
            if (headerTitle != null) {
                headerTitle.setText("Editar categoria");
            }

        } else {
            buttonExcluir.setVisibility(View.GONE);

            TextView headerTitle = findViewById(R.id.header_title);
            if (headerTitle != null) {
                headerTitle.setText("Nova categoria");
            }
        }
    }

    private void salvarCategoria() {
        String nome = inputNome.getValue().trim();
        String cor = inputCor.getSelectedColor();

        if (nome.isEmpty()) {
            inputNome.setError("Informe o nome da categoria.");
            return;
        }

        inputNome.clearError();

        executor.execute(() -> {
            try {
                if (categoryId == -1) {
                    repository.criarCategoria(
                            tipoSelecionado,
                            nome,
                            cor
                    );
                } else {
                    repository.atualizarCategoria(
                            tipoSelecionado,
                            categoryId,
                            nome,
                            cor
                    );
                }

                runOnUiThread(() -> {
                    Toast.makeText(
                            this,
                            categoryId == -1
                                    ? "Categoria cadastrada com sucesso!"
                                    : "Categoria atualizada com sucesso!",
                            Toast.LENGTH_SHORT
                    ).show();

                    finish();
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Erro ao salvar categoria: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
            }
        });
    }

    private void confirmarExclusao() {
        new AlertDialog.Builder(this)
                .setTitle("Excluir categoria")
                .setMessage("Tem certeza que deseja excluir esta categoria?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Excluir", (dialog, which) ->
                        excluirCategoria()
                )
                .show();
    }


    private void excluirCategoria() {
        buttonExcluir.setEnabled(false);

        executor.execute(() -> {
            try {
                repository.excluirCategoria(
                        tipoSelecionado,
                        categoryId
                );

                runOnUiThread(() -> {
                    Toast.makeText(
                            this,
                            "Categoria excluída com sucesso!",
                            Toast.LENGTH_LONG
                    ).show();

                    finish();
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    buttonExcluir.setEnabled(true);

                    Toast.makeText(
                            this,
                            e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
