package com.example.cofree.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cofree.R;
import com.example.cofree.adapter.CartaoCreditoAdapter;
import com.example.cofree.model.CartaoCredito;
import com.example.cofree.api.ApiClient;
import com.example.cofree.api.ApiResponse;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreditCards extends AppCompatActivity {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private ImageView buttonBack;
    private ImageView buttonAddCreditCard;

    private RecyclerView recyclerCartoes;

    private CartaoCreditoAdapter adapter;

    private ApiClient apiClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_credit_cards);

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

        apiClient = new ApiClient(this);

        buttonBack = findViewById(R.id.button_back);
        buttonAddCreditCard = findViewById(R.id.button_add_card);
        recyclerCartoes = findViewById(R.id.recycler_cartoes);

        recyclerCartoes.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new CartaoCreditoAdapter(
                this,
                new ArrayList<>()
        );

        recyclerCartoes.setAdapter(adapter);

        buttonBack.setOnClickListener(v -> finish());

        buttonAddCreditCard.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CreditCards.this,
                    CreditCard.class
            );

            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        carregarCartoes();
    }

    private void carregarCartoes() {

        executor.execute(() -> {

            try {

                ApiResponse response = apiClient.request(
                        "/credit_cards",
                        "GET",
                        null
                );

                if (response == null || !response.isSuccessful()) {

                    runOnUiThread(() -> Toast.makeText(
                            this,
                            "Não foi possível carregar os cartões.",
                            Toast.LENGTH_SHORT
                    ).show());

                    return;
                }

                List<CartaoCredito> cartoes = parseCartoes(
                        response.getBody()
                );

                runOnUiThread(() -> {

                    adapter = new CartaoCreditoAdapter(
                            this,
                            cartoes
                    );

                    recyclerCartoes.setAdapter(adapter);
                });

            } catch (Exception e) {

                runOnUiThread(() -> Toast.makeText(
                        this,
                        "Erro ao carregar cartões: " + e.getMessage(),
                        Toast.LENGTH_LONG
                ).show());
            }
        });
    }

    private List<CartaoCredito> parseCartoes(String body)
            throws JSONException {

        List<CartaoCredito> cartoes = new ArrayList<>();

        if (body == null || body.trim().isEmpty()) {
            return cartoes;
        }

        JSONArray array;

        if (body.trim().startsWith("[")) {

            array = new JSONArray(body);

        } else {

            JSONObject resposta = new JSONObject(body);

            array = resposta.optJSONArray("data");

            if (array == null) {
                array = resposta.optJSONArray("credit_cards");
            }

            if (array == null) {
                throw new JSONException(
                        "Formato de resposta de cartões não reconhecido."
                );
            }
        }

        for (int i = 0; i < array.length(); i++) {

            JSONObject item = array.optJSONObject(i);

            if (item == null) {
                continue;
            }

            int id = item.optInt("id", -1);

            String nome = item.optString("title", "Cartão");
            String bandeira = item.optString("brand", "");

            double limiteTotal = parseDouble(
                    item.optString("limit", "0")
            );

            double limiteUsado = parseDouble(
                    item.optString("used_limit", "0")
            );

            if (id == -1) {
                continue;
            }

            CartaoCredito cartao = new CartaoCredito(
                    id,
                    nome,
                    bandeira,
                    limiteTotal,
                    limiteUsado
            );

            cartoes.add(cartao);
        }

        return cartoes;
    }

    private double parseDouble(String valor) {

        if (valor == null || valor.isEmpty()) {
            return 0;
        }

        try {
            return Double.parseDouble(
                    valor.replace(",", ".")
            );

        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
