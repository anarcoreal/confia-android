package br.com.confiaounao;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import br.com.confiaounao.motor.Motor;
import java.util.ArrayList;

final class Alertas {
    static final String CANAL = "risco";
    private Alertas() {}

    static boolean pode(Context c) {
        return Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    static void mostra(Context c, String chave, String contato, Motor.Resultado r) {
        if (!pode(c)) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel canal = new NotificationChannel(CANAL, "Alertas de golpe", NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription("Aparece quando uma mensagem tem sinais de risco");
        nm.createNotificationChannel(canal);
        int id = chave.hashCode();
        Intent i = new Intent(c, AlertaActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("faixa", r.faixa).putExtra("nivel", r.nivel).putExtra("titulo", r.titulo).putExtra("resumo", r.resumo)
            .putExtra("numero", Motor.desconhecido(contato) ? Motor.numero(contato) : "").putExtra("aviso", id);
        ArrayList<String> s = new ArrayList<>();
        for (Motor.Sinal x : r.sinais) { s.add(x.titulo); s.add(x.explica); }
        i.putStringArrayListExtra("sinais", s).putStringArrayListExtra("passos", new ArrayList<>(r.passos));
        PendingIntent p = PendingIntent.getActivity(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String corpo = r.resumo + " Toque para ver por quê.";
        nm.notify(id, new Notification.Builder(c, CANAL).setSmallIcon(R.drawable.aviso).setColor(c.getColor(R.color.azul))
            .setContentTitle(r.titulo).setContentText(corpo).setStyle(new Notification.BigTextStyle().bigText(corpo))
            .setCategory(Notification.CATEGORY_MESSAGE).setContentIntent(p).setAutoCancel(true).build());
    }
}
