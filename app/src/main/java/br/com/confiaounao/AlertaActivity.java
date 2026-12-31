package br.com.confiaounao;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class AlertaActivity extends Activity {
    @Override protected void onCreate(Bundle b) { super.onCreate(b); monta(getIntent()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); monta(i); }

    private void monta(Intent i) {
        Tela t = new Tela(this);
        LinearLayout c = t.resultado(t.raiz, i.getIntExtra("nivel", 2), s(i, "faixa"), s(i, "titulo"), s(i, "resumo"), l(i, "sinais"), l(i, "passos"));
        String n = s(i, "numero");
        if (!n.isEmpty() && !Dados.numeros(this).contains(n)) t.botao(c, "Marcar número como suspeito", false, v -> {
            Set<String> x = Dados.numeros(this); x.add(n); Dados.salva(this, x); v.setEnabled(false);
            Toast.makeText(this, "Pronto. Aviso você se ele escrever de novo.", Toast.LENGTH_LONG).show();
        });
        t.botao(c, "Entendi", true, v -> finish());
    }
    private static String s(Intent i, String k) { String x = i.getStringExtra(k); return x == null ? "" : x; }
    private static List<String> l(Intent i, String k) { ArrayList<String> x = i.getStringArrayListExtra(k); return x == null ? new ArrayList<>() : x; }
}
