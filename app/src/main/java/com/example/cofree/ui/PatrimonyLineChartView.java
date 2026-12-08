package com.example.cofree.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.example.cofree.R;
import com.example.cofree.model.PatrimonyDataPoint;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PatrimonyLineChartView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<PatrimonyDataPoint> dados = new ArrayList<>();

    private final int corLinha;
    private final int corGrade = 0xFF555258;
    private final int corTexto = 0xFFB0ADB2;
    private final int corTooltip = 0xFF29262D;
    private final int corDestaque = 0xFFFFFFFF;

    private final NumberFormat formatoMoeda =
            NumberFormat.getCurrencyInstance(new Locale("pt", "BR"));

    private int pontoSelecionado = -1;

    private float margemEsquerda;
    private float margemDireita;
    private float margemSuperior;
    private float margemInferior;

    private float graficoLargura;
    private float graficoAltura;

    private double minimo;
    private double maximo;
    private double intervaloEixo;

    public PatrimonyLineChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        corLinha = ContextCompat.getColor(context, R.color.income);
        configurar();
    }

    public PatrimonyLineChartView(Context context) {
        super(context);
        corLinha = ContextCompat.getColor(context, R.color.income);
        configurar();
    }

    private void configurar() {
        paint.setStrokeWidth(dp(1));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setDither(true);

        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setClickable(true);
    }

    public void atualizarDados(List<PatrimonyDataPoint> novosDados) {
        dados.clear();

        if (novosDados != null) {
            dados.addAll(novosDados);
        }

        pontoSelecionado = -1;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.medium));

        RectF fundo = new RectF(0, 0, getWidth(), getHeight());
        canvas.drawRoundRect(fundo, dp(12), dp(12), paint);

        if (dados.isEmpty()) {
            desenharMensagem(canvas, "Sem dados para exibir");
            return;
        }

        calcularDimensoes();

        if (graficoLargura <= 0 || graficoAltura <= 0) {
            return;
        }

        calcularEscala();

        desenharGrade(canvas);
        desenharLinha(canvas);
        desenharPontosERotulos(canvas);

        if (pontoSelecionado >= 0 && pontoSelecionado < dados.size()) {
            desenharTooltip(canvas, pontoSelecionado);
        }
    }

    private void calcularDimensoes() {
        margemDireita = dp(16);
        margemSuperior = dp(30);
        margemInferior = dp(38);

        // Reserva espaço para os valores do eixo Y.
        paint.setTextSize(sp(11));
        paint.setTypeface(Typeface.DEFAULT);

        double maiorValor = 0;

        for (PatrimonyDataPoint ponto : dados) {
            maiorValor = Math.max(maiorValor, Math.abs(ponto.getValor()));
        }

        String maiorRotulo = formatarEixo(maiorValor);
        float larguraTexto = paint.measureText(maiorRotulo);

        margemEsquerda = Math.max(dp(48), larguraTexto + dp(14));

        graficoLargura = getWidth() - margemEsquerda - margemDireita;
        graficoAltura = getHeight() - margemSuperior - margemInferior;
    }

    private void calcularEscala() {
        minimo = Double.MAX_VALUE;
        maximo = -Double.MAX_VALUE;

        for (PatrimonyDataPoint ponto : dados) {
            minimo = Math.min(minimo, ponto.getValor());
            maximo = Math.max(maximo, ponto.getValor());
        }

        if (minimo == maximo) {
            double margem = Math.max(Math.abs(maximo) * 0.1, 1);
            minimo -= margem;
            maximo += margem;
        }

        double amplitude = maximo - minimo;

        // Adiciona espaço acima e abaixo dos dados.
        double margem = amplitude * 0.12;
        double limiteInferior = minimo - margem;
        double limiteSuperior = maximo + margem;

        double amplitudeAjustada = limiteSuperior - limiteInferior;

        // Define intervalos arredondados para o eixo.
        intervaloEixo = calcularIntervaloBonito(amplitudeAjustada / 4.0);

        minimo = Math.floor(limiteInferior / intervaloEixo) * intervaloEixo;
        maximo = Math.ceil(limiteSuperior / intervaloEixo) * intervaloEixo;

        if (minimo == maximo) {
            minimo -= intervaloEixo;
            maximo += intervaloEixo;
        }
    }

    private double calcularIntervaloBonito(double valor) {
        if (valor <= 0 || Double.isNaN(valor) || Double.isInfinite(valor)) {
            return 1;
        }

        double potencia = Math.pow(10, Math.floor(Math.log10(valor)));
        double fracao = valor / potencia;

        double intervaloBonito;

        if (fracao <= 1) {
            intervaloBonito = 1;
        } else if (fracao <= 2) {
            intervaloBonito = 2;
        } else if (fracao <= 5) {
            intervaloBonito = 5;
        } else {
            intervaloBonito = 10;
        }

        return intervaloBonito * potencia;
    }

    private void desenharGrade(Canvas canvas) {
        paint.setColor(corGrade);
        paint.setStrokeWidth(dp(1));
        paint.setStyle(Paint.Style.STROKE);
        paint.setTextSize(sp(11));
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextAlign(Paint.Align.RIGHT);

        int quantidadeLinhas = (int) Math.round((maximo - minimo) / intervaloEixo);

        for (int i = 0; i <= quantidadeLinhas; i++) {
            double valorEixo = maximo - (intervaloEixo * i);

            float y = margemSuperior
                    + (float) ((maximo - valorEixo) / (maximo - minimo))
                    * graficoAltura;

            paint.setColor(corGrade);
            paint.setStyle(Paint.Style.STROKE);

            canvas.drawLine(
                    margemEsquerda,
                    y,
                    getWidth() - margemDireita,
                    y,
                    paint
            );

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(corTexto);

            canvas.drawText(
                    formatarEixo(valorEixo),
                    margemEsquerda - dp(8),
                    y + dp(4),
                    paint
            );
        }
    }

    private void desenharLinha(Canvas canvas) {
        if (dados.size() < 2) {
            return;
        }

        Path caminho = new Path();

        for (int i = 0; i < dados.size(); i++) {
            float x = calcularX(i);
            float y = calcularY(dados.get(i).getValor());

            if (i == 0) {
                caminho.moveTo(x, y);
            } else {
                caminho.lineTo(x, y);
            }
        }

        paint.setColor(corLinha);
        paint.setStrokeWidth(dp(2.5f));
        paint.setStyle(Paint.Style.STROKE);

        canvas.drawPath(caminho, paint);
    }

    private void desenharPontosERotulos(Canvas canvas) {
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(sp(11));
        paint.setTypeface(Typeface.DEFAULT);

        float larguraRotulo = dp(48);

        float distanciaEntrePontos = dados.size() > 1
                ? graficoLargura / (dados.size() - 1)
                : graficoLargura;

        int intervaloRotulos = Math.max(
                1,
                (int) Math.ceil(larguraRotulo / Math.max(distanciaEntrePontos, 1))
        );

        for (int i = 0; i < dados.size(); i++) {
            float x = calcularX(i);
            float y = calcularY(dados.get(i).getValor());

            boolean selecionado = i == pontoSelecionado;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(corLinha);

            canvas.drawCircle(
                    x,
                    y,
                    selecionado ? dp(7) : dp(4),
                    paint
            );

            if (selecionado) {
                paint.setColor(corDestaque);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2));

                canvas.drawCircle(x, y, dp(7), paint);
            }

            if (i % intervaloRotulos == 0 || i == dados.size() - 1) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(corTexto);

                canvas.drawText(
                        dados.get(i).getRotulo(),
                        x,
                        getHeight() - dp(10),
                        paint
                );
            }
        }
    }

    private void desenharTooltip(Canvas canvas, int indice) {
        PatrimonyDataPoint ponto = dados.get(indice);

        float pontoX = calcularX(indice);
        float pontoY = calcularY(ponto.getValor());

        String data = ponto.getRotulo();
        String valor = formatoMoeda.format(ponto.getValor());

        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(sp(12));

        float larguraTexto = Math.max(
                paint.measureText(data),
                paint.measureText(valor)
        );

        float largura = larguraTexto + dp(24);
        float altura = dp(54);

        float esquerda = pontoX - largura / 2;

        // Mantém o tooltip dentro da área visível.
        esquerda = Math.max(dp(4), Math.min(esquerda, getWidth() - largura - dp(4)));

        float topo = pontoY - altura - dp(16);

        // Se não houver espaço acima do ponto, posiciona abaixo.
        if (topo < dp(4)) {
            topo = pontoY + dp(16);

            if (topo + altura > getHeight() - dp(4)) {
                topo = getHeight() - altura - dp(4);
            }
        }

        RectF caixa = new RectF(
                esquerda,
                topo,
                esquerda + largura,
                topo + altura
        );

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(corTooltip);
        canvas.drawRoundRect(caixa, dp(8), dp(8), paint);

        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(corTexto);
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextSize(sp(10));

        canvas.drawText(
                data,
                caixa.centerX(),
                topo + dp(19),
                paint
        );

        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(sp(12));

        canvas.drawText(
                valor,
                caixa.centerX(),
                topo + dp(40),
                paint
        );

        // Linha ligando o tooltip ao ponto selecionado.
        paint.setColor(corLinha);
        paint.setStrokeWidth(dp(1.5f));
        paint.setStyle(Paint.Style.STROKE);

        float finalY = topo > pontoY ? topo : topo + altura;

        canvas.drawLine(
                pontoX,
                pontoY,
                pontoX,
                finalY,
                paint
        );

        paint.setStyle(Paint.Style.FILL);
    }

    private void desenharMensagem(Canvas canvas, String mensagem) {
        paint.setColor(corTexto);
        paint.setTextSize(sp(13));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStyle(Paint.Style.FILL);

        canvas.drawText(
                mensagem,
                getWidth() / 2f,
                getHeight() / 2f,
                paint
        );
    }

    private float calcularX(int indice) {
        if (dados.size() == 1) {
            return margemEsquerda + graficoLargura / 2f;
        }

        return margemEsquerda
                + graficoLargura * indice / (dados.size() - 1);
    }

    private float calcularY(double valor) {
        return margemSuperior
                + (float) ((maximo - valor) / (maximo - minimo))
                * graficoAltura;
    }

    private String formatarEixo(double valor) {
        double absoluto = Math.abs(valor);

        if (absoluto >= 1_000_000) {
            return String.format(
                    Locale.forLanguageTag("pt-BR"),
                    "%.1f mi",
                    valor / 1_000_000
            );
        }

        if (absoluto >= 1_000) {
            return String.format(
                    Locale.forLanguageTag("pt-BR"),
                    "%.0f mil",
                    valor / 1_000
            );
        }

        return String.format(
                Locale.forLanguageTag("pt-BR"),
                "%.0f",
                valor
        );
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                return true;

            case MotionEvent.ACTION_UP:
                if (dados.isEmpty() || graficoLargura <= 0) {
                    return true;
                }

                float toqueX = event.getX();
                float toqueY = event.getY();

                int pontoMaisProximo = -1;
                float menorDistancia = Float.MAX_VALUE;

                for (int i = 0; i < dados.size(); i++) {
                    float x = calcularX(i);
                    float y = calcularY(dados.get(i).getValor());

                    float distancia = (float) Math.sqrt(
                            Math.pow(toqueX - x, 2)
                                    + Math.pow(toqueY - y, 2)
                    );

                    if (distancia < menorDistancia) {
                        menorDistancia = distancia;
                        pontoMaisProximo = i;
                    }
                }

                // Permite selecionar o ponto mesmo tocando próximo dele.
                if (pontoMaisProximo >= 0
                        && menorDistancia <= dp(28)) {
                    pontoSelecionado = pontoMaisProximo;
                } else {
                    pontoSelecionado = -1;
                }

                invalidate();
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:
                return true;
        }

        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private float dp(float valor) {
        return valor * getResources().getDisplayMetrics().density;
    }

    private float sp(float valor) {
        return valor * getResources().getDisplayMetrics().scaledDensity;
    }
}
