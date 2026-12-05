package com.example.cofree.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cofree.R;
import com.example.cofree.adapter.CategoriaAdapter;
import com.example.cofree.model.Categoria;
import com.example.cofree.repository.CategoriaRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Categories extends AppCompatActivity {

    private final List<Categoria> todasCategorias = new ArrayList<>();
    private final List<Categoria> categoriasExibidas = new ArrayList<>();
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();
    private RecyclerView recyclerCategorias;
    private Button buttonReceitas;
    private Button buttonDespesas;
    private CategoriaRepository repository;
    private CategoriaAdapter adapter;
    private Categoria.TipoCategoria tipoSelecionado =
            Categoria.TipoCategoria.RECEITA;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        repository = new CategoriaRepository(this);

        ImageView buttonBack = findViewById(R.id.button_back);
        ImageView buttonAddCategory = findViewById(R.id.button_add_category);

        buttonReceitas = findViewById(R.id.button_receitas);
        buttonDespesas = findViewById(R.id.button_despesas);
        recyclerCategorias = findViewById(R.id.recycler_categorias);

        recyclerCategorias.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new CategoriaAdapter(
                categoriasExibidas,
                categoria -> abrirEdicao(categoria)
        );

        recyclerCategorias.setAdapter(adapter);

        buttonBack.setOnClickListener(v -> finish());

        buttonAddCategory.setOnClickListener(v -> {
            Intent intent = new Intent(this, Category.class);
            intent.putExtra("category_type",
                    tipoSelecionado == Categoria.TipoCategoria.RECEITA ? 1 : 2);
            startActivity(intent);
        });

        buttonReceitas.setOnClickListener(v -> {
            tipoSelecionado = Categoria.TipoCategoria.RECEITA;
            atualizarSelecaoBotoes();
            filtrarCategorias();
        });

        buttonDespesas.setOnClickListener(v -> {
            tipoSelecionado = Categoria.TipoCategoria.DESPESA;
            atualizarSelecaoBotoes();
            filtrarCategorias();
        });

        buttonReceitas.performClick();
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarCategorias();
    }

    private void carregarCategorias() {
        executor.execute(() -> {
            try {
                List<Categoria> receitas = repository.getCategorias(
                        Categoria.TipoCategoria.RECEITA
                );

                List<Categoria> despesas = repository.getCategorias(
                        Categoria.TipoCategoria.DESPESA
                );

                runOnUiThread(() -> {
                    todasCategorias.clear();
                    todasCategorias.addAll(receitas);
                    todasCategorias.addAll(despesas);

                    filtrarCategorias();
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Erro ao carregar categorias: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
            }
        });
    }

    private void filtrarCategorias() {
        categoriasExibidas.clear();

        for (Categoria categoria : todasCategorias) {
            if (categoria.getTipo() == tipoSelecionado) {
                categoriasExibidas.add(categoria);
            }
        }

        adapter.notifyDataSetChanged();
    }

    private void atualizarSelecaoBotoes() {
        boolean receitasSelecionadas =
                tipoSelecionado == Categoria.TipoCategoria.RECEITA;

        int corReceitas = receitasSelecionadas
                ? R.color.income
                : R.color.surface;

        int corDespesas = receitasSelecionadas
                ? R.color.surface
                : R.color.expense;

        buttonReceitas.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        androidx.core.content.ContextCompat.getColor(
                                this, corReceitas
                        )
                )
        );

        buttonDespesas.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        androidx.core.content.ContextCompat.getColor(
                                this, corDespesas
                        )
                )
        );

        buttonReceitas.setTextColor(
                androidx.core.content.ContextCompat.getColor(
                        this, R.color.text_primary
                )
        );

        buttonDespesas.setTextColor(
                androidx.core.content.ContextCompat.getColor(
                        this, R.color.text_primary
                )
        );
    }

    private void abrirEdicao(Categoria categoria) {
        Intent intent = new Intent(this, Category.class);

        intent.putExtra("category_id", categoria.getId());
        intent.putExtra("category_name", categoria.getNome());
        intent.putExtra("category_color", categoria.getCor());
        intent.putExtra(
                "category_type",
                categoria.getTipo() == Categoria.TipoCategoria.RECEITA ? 1 : 2
        );

        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
