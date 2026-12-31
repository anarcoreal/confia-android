package br.com.confiaounao;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import br.com.confiaounao.motor.Motor;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private String recebido = "";

    @Override protected void onCreate(Bundle b) { super.onCreate(b); recebe(getIntent()); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); recebe(i); }
    @Override protected void onResume() { super.onResume(); monta(); }

    private void recebe(Intent i) {
        CharSequence t = null;
        if (Intent.ACTION_SEND.equals(i.getAction())) t = i.getCharSequenceExtra(Intent.EXTRA_TEXT);
        else if (Intent.ACTION_PROCESS_TEXT.equals(i.getAction())) t = i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        if (t != null) recebido = t.toString();
    }

    private boolean acesso() {
        ComponentName e = new ComponentName(this, Escuta.class);
        if (Build.VERSION.SDK_INT >= 27) return getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(e);
        String l = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return l != null && l.contains(e.flattenToString());
    }

    private void monta() {
        Tela t = new Tela(this);
        t.texto(t.raiz, "Confia ou Não", 26, true, R.color.texto);

        LinearLayout c = t.cartao(t.raiz);
        boolean ok = Dados.ligado(this) && acesso() && Alertas.pode(this);
        t.texto(c, ok ? "Proteção ligada" : "Proteção desligada", 19, true, R.color.texto);
        if (ok) {
            t.texto(c, "Aviso quando chegar mensagem com sinal de golpe no WhatsApp, Telegram, Instagram, Messenger ou SMS.", 16, false, R.color.fraco);
            t.botao(c, "Desligar", false, v -> { Dados.ligar(this, false); monta(); });
        } else {
            t.texto(c, !Dados.ligado(this) ? "Posso avisar sozinho quando chegar algo suspeito." : !acesso() ? "Falta permitir o acesso às notificações." : "Falta permitir que eu mostre avisos.", 16, false, R.color.fraco);
            t.botao(c, "Ligar proteção", true, v -> explica());
        }

        LinearLayout q = t.cartao(t.raiz);
        t.texto(q, "Conferir agora", 19, true, R.color.texto);
        EditText e = campo("Cole a mensagem, o boleto ou o Pix", true);
        e.setText(recebido);
        q.addView(e);
        LinearLayout saida = Tela.coluna(this);
        t.botao(q, "Conferir", true, v -> confere(t, saida, e.getText().toString()));
        t.raiz.addView(saida);
        if (!recebido.trim().isEmpty()) { confere(t, saida, recebido); }

        LinearLayout n = t.cartao(t.raiz);
        t.texto(n, "Números suspeitos", 19, true, R.color.texto);
        t.texto(n, "Só você vê esta lista. Ela funciona com contatos que não estão salvos.", 15, false, R.color.fraco);
        for (String x : Dados.numeros(this)) t.botao(n, "+" + x + "   Remover", false, v -> { Set<String> s = Dados.numeros(this); s.remove(x); Dados.salva(this, s); guardaTexto(e); monta(); });
        EditText f = campo("Número com DDD", false);
        n.addView(f);
        t.botao(n, "Adicionar", false, v -> {
            String x = Motor.numero(f.getText().toString());
            if (x.length() < 10) { f.setError("Digite o número com DDD"); return; }
            Set<String> s = Dados.numeros(this); s.add(x); Dados.salva(this, s); guardaTexto(e); monta();
        });
        t.texto(t.raiz, "Este app não tem acesso à internet. O que ele lê não sai do seu celular nem é guardado.", 14, false, R.color.fraco);
    }

    private void guardaTexto(EditText e) { recebido = e.getText().toString(); }

    private void confere(Tela t, LinearLayout saida, String x) {
        saida.removeAllViews();
        if (x.trim().isEmpty()) return;
        recebido = x;
        Motor.Resultado r = Dados.motor(this).analisa(x, "", false, LocalDate.now());
        List<String> s = new ArrayList<>();
        for (Motor.Sinal y : r.sinais) { s.add(y.titulo); s.add(y.explica); }
        t.resultado(saida, r.nivel, r.faixa, r.titulo, r.resumo, s, r.passos);
    }

    private EditText campo(String dica, boolean longo) {
        EditText e = new EditText(this);
        e.setHint(dica); e.setTextSize(16); e.setTextColor(getColor(R.color.texto)); e.setHintTextColor(getColor(R.color.fraco));
        e.setInputType(longo ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS : InputType.TYPE_CLASS_PHONE);
        if (longo) { e.setMinLines(3); e.setMaxLines(8); }
        return e;
    }

    private void explica() {
        new AlertDialog.Builder(this).setTitle("Antes de ligar")
            .setMessage("O Android vai pedir para o Confia ler suas notificações.\n\nO app usa só as de WhatsApp, Telegram, Instagram, Messenger e SMS para procurar sinais de golpe. A leitura acontece dentro do celular, mesmo com o app fechado. Nada é enviado nem guardado, e você pode desligar quando quiser.\n\nEle não vê conversas silenciadas nem fotos, e pode errar.")
            .setPositiveButton("Concordo", (d, w) -> {
                Dados.ligar(this, true);
                if (!acesso()) startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                else if (Build.VERSION.SDK_INT >= 33 && !Alertas.pode(this)) {
                    if (getPreferences(MODE_PRIVATE).getBoolean("pediu", false) && !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
                        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
                    else { getPreferences(MODE_PRIVATE).edit().putBoolean("pediu", true).apply(); requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1); }
                } else monta();
            }).setNegativeButton("Agora não", null).show();
    }
}
