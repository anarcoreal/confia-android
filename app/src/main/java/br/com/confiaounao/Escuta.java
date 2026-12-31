package br.com.confiaounao;

import android.app.Notification;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import br.com.confiaounao.motor.Conversas;
import br.com.confiaounao.motor.Motor;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Lê notificações de apps de conversa. O texto fica só na memória e nunca é gravado nem registrado em log. */
public class Escuta extends NotificationListenerService {
    private static final Set<String> APPS = new HashSet<>(Arrays.asList(
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "com.instagram.android", "com.facebook.orca",
        "com.google.android.apps.messaging", "com.samsung.android.messaging"));
    private Conversas conversas;

    @Override public void onNotificationPosted(StatusBarNotification s) {
        if (s == null || !APPS.contains(s.getPackageName())) return;
        if (!Dados.ligado(this)) { if (conversas != null) conversas.limpa(); return; }
        try { le(s); } catch (RuntimeException e) { Log.w("Confia", "Notificação ignorada: " + e.getClass().getSimpleName()); }
    }

    private void le(StatusBarNotification s) {
        Notification n = s.getNotification();
        if ((n.flags & (Notification.FLAG_GROUP_SUMMARY | Notification.FLAG_ONGOING_EVENT)) != 0) return;
        Bundle x = n.extras;
        String contato = texto(x.getCharSequence(Notification.EXTRA_TITLE));
        boolean grupo = x.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false);
        String chave = s.getKey();
        Parcelable[] ms = x.getParcelableArray(Notification.EXTRA_MESSAGES);
        if (ms == null || ms.length == 0) {
            CharSequence t = x.getCharSequence(Notification.EXTRA_BIG_TEXT);
            confere(chave, contato, grupo, texto(t != null ? t : x.getCharSequence(Notification.EXTRA_TEXT)), s.getPostTime());
            return;
        }
        for (int i = Math.max(0, ms.length - 8); i < ms.length; i++) {
            if (!(ms[i] instanceof Bundle)) continue;
            Bundle m = (Bundle) ms[i];
            // sem remetente: é uma resposta do próprio dono do celular
            if (m.getCharSequence("sender") == null && m.getParcelable("sender_person") == null) continue;
            confere(chave, contato, grupo, texto(m.getCharSequence("text")), m.getLong("time"));
        }
    }

    private void confere(String chave, String contato, boolean grupo, String t, long quando) {
        if (conversas == null) conversas = new Conversas(Dados.motor(this));
        String num = Motor.numero(contato);
        boolean marcado = Motor.desconhecido(contato) && !num.isEmpty() && Dados.numeros(this).contains(num);
        Motor.Resultado r = conversas.chegou(chave, contato, grupo, marcado, t, quando, System.currentTimeMillis(), LocalDate.now());
        if (r != null) Alertas.mostra(this, chave, contato, r);
    }

    private static String texto(CharSequence c) { return c == null ? "" : c.toString(); }
    @Override public void onListenerDisconnected() { if (conversas != null) conversas.limpa(); }
}
