package com.example.cofree.adapter;

import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cofree.R;
import com.example.cofree.activities.CreditCardExpenseDetails;
import com.example.cofree.activities.Expense;
import com.example.cofree.activities.Income;
import com.example.cofree.activities.Transfer;
import com.example.cofree.api.ApiResponse;
import com.example.cofree.model.ItemListaMovimentacao;
import com.example.cofree.model.Movimentacao;
import com.example.cofree.repository.CreditCardExpenseRepository;

import org.json.JSONObject;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class MovimentacaoAdapter extends
        RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TIPO_DATA = 0;
    private static final int TIPO_MOVIMENTACAO = 1;

    private final Context context;
    private final List<ItemListaMovimentacao> itens;

    private final CreditCardExpenseRepository expenseRepository;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public MovimentacaoAdapter(
            Context context,
            List<ItemListaMovimentacao> itens) {

        this.context = context;
        this.itens = itens;

        this.expenseRepository =
                new CreditCardExpenseRepository(context);
    }

    @Override
    public int getItemViewType(int position) {

        return itens.get(position).getTipoItem()
                == ItemListaMovimentacao.TipoItem.DATA
                ? TIPO_DATA
                : TIPO_MOVIMENTACAO;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        LayoutInflater inflater =
                LayoutInflater.from(parent.getContext());

        if (viewType == TIPO_DATA) {

            View view = inflater.inflate(
                    R.layout.item_data_movimentacao,
                    parent,
                    false
            );

            return new DataViewHolder(view);
        }

        View view = inflater.inflate(
                R.layout.item_movimentacao,
                parent,
                false
        );

        return new MovimentacaoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull RecyclerView.ViewHolder holder,
            int position) {

        ItemListaMovimentacao item = itens.get(position);

        if (holder instanceof DataViewHolder) {

            ((DataViewHolder) holder).textData.setText(
                    item.getData()
            );

            return;
        }

        MovimentacaoViewHolder movimentacaoHolder =
                (MovimentacaoViewHolder) holder;

        Movimentacao movimentacao = item.getMovimentacao();

        NumberFormat formatoMoeda =
                NumberFormat.getCurrencyInstance(
                        new Locale("pt", "BR")
                );

        movimentacaoHolder.textTitulo.setText(
                movimentacao.getTitulo()
        );

        movimentacaoHolder.textValor.setText(
                formatoMoeda.format(movimentacao.getValor())
        );

        int icone;
        int cor;
        boolean usarCorOriginal = false;

        switch (movimentacao.getTipo()) {

            case RECEITA:

                icone = R.drawable.ic_income;
                cor = R.color.income;
                break;

            case DESPESA:

                icone = R.drawable.ic_expense;
                cor = R.color.expense;
                break;

            case TRANSFERENCIA:

                icone = R.drawable.ic_transfer;
                cor = R.color.transfer;
                break;

            case CREDITO:

                icone = R.drawable.ic_credit_card;
                cor = R.color.credit;
                break;

            case RENDIMENTO:

                if (movimentacao.getValor() >= 0) {
                    icone = R.drawable.ic_yield;
                } else {
                    icone = R.drawable.ic_negative_yield;
                }

                cor = R.color.income;
                usarCorOriginal = true;
                break;

            case ALTERACAO:

                icone = R.drawable.ic_balance_change;
                cor = R.color.transfer;
                usarCorOriginal = true;
                break;

            case PAGAMENTO_FATURA:

                icone = R.drawable.ic_invoice;
                cor = R.color.credit;
                usarCorOriginal = true;
                break;

            default:

                icone = R.drawable.ic_wallet;
                cor = R.color.text_secondary;
                break;
        }

        movimentacaoHolder.imageTipo.setImageResource(icone);

        if (usarCorOriginal) {

            movimentacaoHolder.imageTipo.clearColorFilter();

        } else {

            movimentacaoHolder.imageTipo.setColorFilter(
                    ContextCompat.getColor(context, cor)
            );
        }

        movimentacaoHolder.textValor.setTextColor(
                ContextCompat.getColor(context, cor)
        );

        configurarInformacoes(
                movimentacaoHolder,
                movimentacao
        );

        configurarClique(movimentacaoHolder, movimentacao);
    }

    private void configurarInformacoes(
            MovimentacaoViewHolder holder,
            Movimentacao movimentacao) {

        String titulo = movimentacao.getTitulo();

        String detalheEsquerdo = null;
        String extraEsquerdo = null;

        String secundarioDireito = null;
        String terciarioDireito = null;

        switch (movimentacao.getTipo()) {

            case RECEITA:
            case DESPESA:

                secundarioDireito = movimentacao.getConta();
                detalheEsquerdo = movimentacao.getCategoria();

                break;

            case RENDIMENTO:

                secundarioDireito = movimentacao.getValorSecundario();
                terciarioDireito = movimentacao.getDetalheTerciario();

                break;

            case CREDITO:

                if (movimentacao.getDetalhe() != null
                        && !movimentacao.getDetalhe().isEmpty()) {

                    titulo += " (" + movimentacao.getDetalhe() + ")";
                }

                detalheEsquerdo = movimentacao.getConta();
                extraEsquerdo = movimentacao.getCategoria();
                secundarioDireito = movimentacao.getValorSecundario();

                break;

            case TRANSFERENCIA:

                detalheEsquerdo = movimentacao.getConta();
                secundarioDireito = movimentacao.getContaDestino();

                break;

            case ALTERACAO:

                titulo = movimentacao.getConta();
                detalheEsquerdo = "Alteração de saldo";
                secundarioDireito = movimentacao.getValorSecundario();

                break;

            case PAGAMENTO_FATURA:

                detalheEsquerdo = movimentacao.getDetalhe();
                secundarioDireito = movimentacao.getValorSecundario();
                terciarioDireito = movimentacao.getConta();

                break;
        }

        holder.textTitulo.setText(titulo);

        configurarTexto(
                holder.textDetalhe,
                detalheEsquerdo
        );

        configurarTexto(
                holder.textExtra,
                extraEsquerdo
        );

        configurarTexto(
                holder.textValorSecundario,
                secundarioDireito
        );

        configurarTexto(
                holder.textTerciario,
                terciarioDireito
        );

        if (movimentacao.getTipo() == Movimentacao.Tipo.ALTERACAO) {

            holder.textValorSecundario.setPaintFlags(
                    holder.textValorSecundario.getPaintFlags()
                            | Paint.STRIKE_THRU_TEXT_FLAG
            );

        } else {

            holder.textValorSecundario.setPaintFlags(
                    holder.textValorSecundario.getPaintFlags()
                            & ~Paint.STRIKE_THRU_TEXT_FLAG
            );
        }
    }

    private void configurarTexto(
            TextView textView,
            String texto) {

        if (texto == null || texto.trim().isEmpty()) {

            textView.setVisibility(View.GONE);

        } else {

            textView.setText(texto);
            textView.setVisibility(View.VISIBLE);
        }
    }

    private void configurarClique(
            MovimentacaoViewHolder holder,
            Movimentacao movimentacao) {

        holder.itemView.setOnClickListener(v -> {

            if (movimentacao.getTipo() == Movimentacao.Tipo.CREDITO) {

                Intent intent = new Intent(
                        context,
                        CreditCardExpenseDetails.class
                );

                intent.putExtra("expense_id", movimentacao.getId());

                context.startActivity(intent);
                return;
            }
            Class<?> activityClass;
            String extraId;

            switch (movimentacao.getTipo()) {

                case RECEITA:

                    activityClass = Income.class;
                    extraId = "income_id";
                    break;

                case DESPESA:

                    activityClass = Expense.class;
                    extraId = "expense_id";
                    break;

                case TRANSFERENCIA:

                    activityClass = Transfer.class;
                    extraId = "transfer_id";
                    break;

                default:

                    return;
            }

            Intent intent = new Intent(
                    context,
                    activityClass
            );

            intent.putExtra(
                    extraId,
                    movimentacao.getId()
            );

            context.startActivity(intent);
        });
    }


    @Override
    public int getItemCount() {
        return itens.size();
    }

    static class DataViewHolder extends RecyclerView.ViewHolder {

        TextView textData;

        DataViewHolder(@NonNull View itemView) {
            super(itemView);

            textData = itemView.findViewById(
                    R.id.text_data_movimentacao
            );
        }
    }

    static class MovimentacaoViewHolder extends RecyclerView.ViewHolder {

        ImageView imageTipo;

        TextView textTitulo;
        TextView textDetalhe;
        TextView textExtra;

        TextView textValor;
        TextView textValorSecundario;
        TextView textTerciario;

        MovimentacaoViewHolder(@NonNull View itemView) {
            super(itemView);

            imageTipo = itemView.findViewById(
                    R.id.image_tipo_movimentacao
            );

            textTitulo = itemView.findViewById(
                    R.id.text_titulo_movimentacao
            );

            textDetalhe = itemView.findViewById(
                    R.id.text_detalhe_movimentacao
            );

            textExtra = itemView.findViewById(
                    R.id.text_extra_movimentacao
            );

            textValor = itemView.findViewById(
                    R.id.text_valor_movimentacao
            );

            textValorSecundario = itemView.findViewById(
                    R.id.text_valor_secundario
            );

            textTerciario = itemView.findViewById(
                    R.id.text_terciario_movimentacao
            );
        }
    }
}
