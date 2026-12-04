package com.example.cofree.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cofree.R;
import com.example.cofree.adapter.ContaAdapter;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.Conta;
import com.example.cofree.repository.ContaRepository;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Accounts extends AppCompatActivity {

    private final List<Conta> contas = new ArrayList<>();

    private ContaRepository contaRepository;
    private ContaAdapter adapter;
    private ExecutorService executor;

    private ActivityResultLauncher<Intent> accountLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_accounts);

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

        RecyclerView recyclerContas = findViewById(R.id.recycler_contas);

        adapter = new ContaAdapter(this, contas, conta -> {
            abrirEdicao(conta);
        });

        recyclerContas.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recyclerContas.setAdapter(adapter);

        ImageView buttonBack = findViewById(R.id.button_back);
        ImageView buttonAddAccount = findViewById(R.id.button_add_account);

        buttonBack.setOnClickListener(v -> finish());

        accountLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        carregarContas();
                    }
                }
        );

        buttonAddAccount.setOnClickListener(v -> {
            Intent intent = new Intent(this, Account.class);
            accountLauncher.launch(intent);
        });

        carregarContas();
    }

    private void abrirEdicao(Conta conta) {

        Intent intent = new Intent(this, Account.class);

        intent.putExtra("account_id", conta.getId());
        intent.putExtra("account_title", conta.getNome());
        intent.putExtra("account_balance", conta.getSaldo());
        intent.putExtra("account_color", conta.getCor());
        intent.putExtra("account_has_yield", conta.hasYield());
        intent.putExtra("account_type_id", conta.getAccountTypeId());
        intent.putExtra("account_icon", conta.getIcone());
        intent.putExtra("account_user_id", conta.getUserId());

        accountLauncher.launch(intent);
    }

    private void carregarContas() {

        executor.execute(() -> {

            try {

                ApiResponse response = contaRepository.getAccounts();

                if (!response.isSuccessful()) {
                    runOnUiThread(() ->
                            Toast.makeText(
                                    this,
                                    "Erro ao carregar contas: HTTP "
                                            + response.getStatusCode(),
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                    return;
                }

                List<Conta> contasApi =
                        contaRepository.parseAccounts(response.getBody());

                runOnUiThread(() -> {

                    contas.clear();
                    contas.addAll(contasApi);

                    adapter.notifyDataSetChanged();

                    Log.d(
                            "CONTAS_API",
                            "Contas carregadas: " + contas.size()
                    );
                });

            } catch (IOException e) {

                Log.e("CONTAS_API", "Erro de conexão", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Erro de conexão ao carregar contas.",
                                Toast.LENGTH_LONG
                        ).show()
                );

            } catch (Exception e) {

                Log.e("CONTAS_API", "Erro ao processar contas", e);

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Erro ao interpretar os dados das contas.",
                                Toast.LENGTH_LONG
                        ).show()
                );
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
