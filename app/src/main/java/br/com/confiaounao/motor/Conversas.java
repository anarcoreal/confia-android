package br.com.confiaounao.motor;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Junta as últimas mensagens de cada conversa, só na memória, para pegar golpe contado aos poucos. */
public final class Conversas {
    private static final long JANELA = 30 * 60_000L;
    private static final int MAX_MSG = 15, MAX_CONV = 60;
    private static final class Msg { long quando; String texto; }
    private static final class Conv { final Deque<Msg> msgs = new ArrayDeque<>(); int avisado; long ultimo; }
    private final Motor motor;
    private final Map<String, Conv> convs = new LinkedHashMap<String, Conv>(16, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Conv> e) { return size() > MAX_CONV; }
    };
    public Conversas(Motor m) { motor = m; }

    /** Devolve um resultado só quando vale avisar; senão, null. */
    public synchronized Motor.Resultado chegou(String chave, String contato, boolean grupo, boolean marcado, String texto, long quando, long agora, LocalDate hoje) {
        if (texto == null || texto.trim().isEmpty()) return null;
        Conv c = convs.get(chave);
        if (c == null) convs.put(chave, c = new Conv());
        while (!c.msgs.isEmpty() && agora - c.msgs.peekFirst().quando > JANELA) c.msgs.pollFirst();
        for (Msg m : c.msgs) if (m.quando == quando && m.texto.equals(texto)) return null; // o app reenvia a mesma notificação
        Msg nova = new Msg(); nova.quando = quando; nova.texto = texto; c.msgs.addLast(nova);
        if (c.msgs.size() > MAX_MSG) c.msgs.pollFirst();
        if (agora - c.ultimo > 6 * 3600_000L) c.avisado = 0;
        List<String> t = new ArrayList<>();
        for (Msg m : c.msgs) t.add(m.texto);
        Motor.Resultado r = motor.analisa(String.join("\n", t), contato, marcado, hoje);
        int minimo = marcado ? 7 : !grupo && Motor.desconhecido(contato) ? 5 : 7;
        // quem vende precisa do aviso mesmo com cliente salvo
        if (!grupo && (r.titulo.startsWith("Não entregue") || r.titulo.startsWith("Não devolva"))) minimo = 3;
        if (r.pontos < minimo || r.nivel <= c.avisado) return null;
        c.avisado = r.nivel; c.ultimo = agora;
        return r;
    }
    public synchronized void limpa() { convs.clear(); }
}
