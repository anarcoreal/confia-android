package br.com.confiaounao;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;

/** Peças simples de tela, com letra que acompanha o tamanho escolhido no celular. */
final class Tela {
    final Activity a; final LinearLayout raiz;
    Tela(Activity a) {
        this.a = a;
        ScrollView s = new ScrollView(a);
        s.setFitsSystemWindows(true);
        raiz = coluna(a);
        raiz.setPadding(dp(16), dp(16), dp(16), dp(32));
        s.addView(raiz);
        a.setContentView(s);
    }
    static LinearLayout coluna(Activity a) { LinearLayout l = new LinearLayout(a); l.setOrientation(LinearLayout.VERTICAL); return l; }
    int dp(int v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }
    LinearLayout cartao(LinearLayout em) {
        LinearLayout c = coluna(a);
        GradientDrawable g = new GradientDrawable(); g.setColor(a.getColor(R.color.cartao)); g.setCornerRadius(dp(18));
        c.setBackground(g); c.setPadding(dp(16), dp(14), dp(16), dp(14));
        em.addView(c, margem(12));
        return c;
    }
    private LinearLayout.LayoutParams margem(int topo) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(topo); return p;
    }
    TextView texto(LinearLayout em, String t, int sp, boolean forte, int cor) {
        TextView v = new TextView(a); v.setText(t); v.setTextSize(sp); v.setTextColor(a.getColor(cor));
        if (forte) v.setTypeface(Typeface.DEFAULT_BOLD);
        em.addView(v, margem(4)); return v;
    }
    Button botao(LinearLayout em, String t, boolean principal, View.OnClickListener f) {
        Button b = new Button(a); b.setText(t); b.setAllCaps(false); b.setTextSize(16); b.setMinHeight(dp(48)); b.setStateListAnimator(null);
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(24));
        if (principal) g.setColor(a.getColor(R.color.azul)); else g.setStroke(dp(1), a.getColor(R.color.destaque));
        b.setBackground(g); b.setTextColor(principal ? 0xFFFFFFFF : a.getColor(R.color.destaque)); b.setOnClickListener(f);
        em.addView(b, margem(10)); return b;
    }
    LinearLayout resultado(LinearLayout em, int nivel, String faixa, String titulo, String resumo, List<String> sinais, List<String> passos) {
        LinearLayout c = cartao(em);
        texto(c, faixa, 14, true, nivel == 3 ? R.color.risco : nivel == 2 ? R.color.atencao : R.color.fraco);
        TextView h = texto(c, titulo, 22, true, R.color.texto);
        if (android.os.Build.VERSION.SDK_INT >= 28) h.setAccessibilityHeading(true);
        texto(c, resumo, 16, false, R.color.texto);
        texto(c, "O que fazer", 14, true, R.color.fraco);
        for (String p : passos) texto(c, "•  " + p, 16, false, R.color.texto);
        if (!sinais.isEmpty()) texto(c, "O que chamou atenção", 14, true, R.color.fraco);
        for (int i = 0; i + 1 < sinais.size(); i += 2) { texto(c, sinais.get(i), 16, true, R.color.texto); texto(c, sinais.get(i + 1), 15, false, R.color.fraco); }
        texto(c, "Análise automática por regras fixas. Pode errar.", 13, false, R.color.fraco);
        return c;
    }
}
