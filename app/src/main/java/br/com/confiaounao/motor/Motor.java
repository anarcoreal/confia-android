package br.com.confiaounao.motor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Decide o risco com regras fixas, dentro do celular, sem internet. */
public final class Motor {
    private static final class Regra {
        int peso; boolean negativa; String titulo, explica; Pattern re;
    }
    public static final class Sinal {
        public final String id, titulo, explica; public final int peso;
        Sinal(String i, int p, String t, String e) { id = i; peso = p; titulo = t; explica = e; }
    }
    public static final class Resultado {
        public int nivel, pontos;
        public String faixa, titulo, resumo;
        public final List<Sinal> sinais = new ArrayList<>();
        public final List<String> passos = new ArrayList<>();
        public boolean tem(String id) { for (Sinal s : sinais) if (s.id.equals(id)) return true; return false; }
    }

    private static final Pattern NAO = Pattern.compile("\\b(nao|nunca|jamais)\\b[^.!?\\n]{0,18}$");
    private static final Pattern HOST = Pattern.compile("(?:https?://)?((?:[a-z0-9-]+\\.)+(?:com|br|net|org|app|shop|store|site|online|xyz|top|club|info|link|live|click|io|me|ly|gd|at|gy|gl|vip|pro|fun|icu|co))(?![a-z0-9-]|\\.[a-z])");
    private final Map<String, Regra> regras = new LinkedHashMap<>();
    private final Map<String, String[]> marcas = new LinkedHashMap<>();
    private Pattern curto = Pattern.compile("$^");

    public Motor(InputStream tsv) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(tsv, StandardCharsets.UTF_8))) {
            for (String l; (l = r.readLine()) != null; ) {
                String[] c = l.split("\t", -1);
                if (c[0].equals("R")) {
                    Regra x = new Regra();
                    x.peso = Integer.parseInt(c[2]); x.negativa = c[3].equals("1"); x.titulo = c[4]; x.explica = c[5];
                    x.re = c[6].isEmpty() ? null : Pattern.compile(c[6]);
                    regras.put(c[1], x);
                } else if (c[0].equals("M")) marcas.put(c[1], c[2].split(","));
                else if (c[0].equals("C")) curto = Pattern.compile(c[1]);
            }
        }
    }

    static String norm(String t) {
        return Normalizer.normalize(t.replaceAll("[\\u200b-\\u200f\\u2060\\ufeff]", ""), Normalizer.Form.NFD)
            .replaceAll("\\p{Mn}+", "").toLowerCase(java.util.Locale.ROOT);
    }

    /** Um título que é só telefone quer dizer que o contato não está salvo. */
    public static boolean desconhecido(String contato) {
        return contato != null && contato.replaceAll("[\\u200e\\u200f\\u202a-\\u202e\\u2066-\\u2069\\u00a0]", " ").trim().matches("~.*|\\+?[0-9][0-9 ().\\-]{8,20}");
    }

    public static String numero(String x) {
        String n = x == null ? "" : x.replaceAll("[^0-9]", "");
        return n.length() == 10 || n.length() == 11 ? "55" + n : n;
    }

    public Resultado analisa(String texto, String contato, boolean marcado, LocalDate hoje) {
        if (texto.length() > 6000) texto = texto.substring(texto.length() - 6000);
        Resultado r = new Resultado();
        String n = norm(texto);
        for (Map.Entry<String, Regra> e : regras.entrySet()) {
            Regra x = e.getValue();
            if (x.re == null) continue;
            Matcher m = x.re.matcher(n);
            while (m.find()) {
                if (!x.negativa && NAO.matcher(n.substring(Math.max(0, m.start() - 30), m.start())).find()) continue;
                soma(r, e.getKey(), x.peso, x.titulo, x.explica);
                break;
            }
        }
        Matcher h = HOST.matcher(n);
        while (h.find()) {
            String host = h.group(1).replaceFirst("^www\\.", "");
            if (curto.matcher(host).find()) daRegra(r, "link");
            if (imita(host)) daRegra(r, "dominio");
        }
        Boleto b = Boleto.acha(texto, hoje);
        if (b != null) {
            if (!b.valido) soma(r, "boletoruim", 5, "Boleto com números inválidos", "Os dígitos de conferência não batem. Pode ser erro ao copiar ou boleto adulterado. Não pague.");
            else soma(r, "boleto", 3, "Chegou um boleto", (b.conta ? "Conta de consumo ou imposto" : "Emitido por " + b.banco)
                + (b.valor == null ? "" : ", R$ " + b.valor.toPlainString().replace('.', ',')) + (b.vencimento == null ? "" : ", vence em " + b.vencimento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                + ". Os números estão corretos, mas isso não prova quem recebe: leia o nome no app do banco.");
        }
        Pix p = Pix.acha(texto);
        if (p != null) {
            if (p.codigo && !p.valido) soma(r, "pixruim", 4, "Código Pix com erro", "O código está incompleto ou foi alterado. Peça outro direto a quem vai receber.");
            else if (p.codigo) soma(r, "pix", 3, "Chegou um código Pix", "O nome escrito no código é \"" + (p.nome.isEmpty() ? "não informado" : p.nome) + "\"" + (p.valor.isEmpty() ? "" : ", valor R$ " + p.valor.replace('.', ',')) + ". Esse nome pode ser inventado: vale o que aparece no app do banco.");
            else soma(r, "pix", 3, "Chegou uma chave Pix", "Chave do tipo " + p.tipo + ". O nome de quem recebe só aparece no app do banco: confira antes de confirmar.");
        }
        if (marcado) soma(r, "marcado", 7, "Número que você marcou como suspeito", "Você colocou esse número na sua lista.");
        if (!r.sinais.isEmpty() && desconhecido(contato)) {
            soma(r, "desconhecido", 2, "Contato que não está salvo", "Confirme quem é por outro canal.");
            if (contato.trim().startsWith("+") && !numero(contato).startsWith("55")) soma(r, "exterior", 2, "Número de outro país", "Golpistas costumam usar números do exterior.");
        }
        fecha(r);
        return r;
    }

    private boolean imita(String host) {
        if (host.contains("xn--")) return true;
        if (host.endsWith(".gov.br")) return false;
        String d = host.replace('0', 'o').replace('1', 'l').replace('3', 'e');
        for (Map.Entry<String, String[]> e : marcas.entrySet()) {
            if (!Pattern.compile("(^|[.-])" + e.getKey()).matcher(d).find()) continue;
            boolean oficial = false;
            for (String o : e.getValue()) oficial |= host.equals(o) || host.endsWith("." + o);
            if (!oficial) return true;
        }
        return false;
    }

    private void daRegra(Resultado r, String id) { Regra x = regras.get(id); if (x != null) soma(r, id, x.peso, x.titulo, x.explica); }

    private static void soma(Resultado r, String id, int peso, String t, String e) {
        if (r.tem(id)) return;
        r.sinais.add(new Sinal(id, peso, t, e));
        r.pontos += peso;
    }

    private static void fecha(Resultado r) {
        r.nivel = r.pontos >= 7 ? 3 : r.pontos >= 3 ? 2 : 1;
        r.faixa = r.nivel == 3 ? "Muitos sinais de risco" : r.nivel == 2 ? "Alguns sinais de risco" : "Poucos sinais";
        r.sinais.sort((a, b) -> b.peso - a.peso);
        boolean compra = false;
        for (String i : new String[]{"adiantado", "taxa", "parente", "dominio", "codigo", "remoto", "premio", "tarefa"}) compra |= r.tem(i);
        if (r.tem("arquivo")) {
            poe(r, "Não abra esse arquivo", "Ele pode instalar algo que rouba seus dados.", "Não abra nem instale. Apague a mensagem.", "Se já abriu, use o modo avião e fale com o banco por outro aparelho.");
        } else if (r.tem("devolucao") && !compra) {
            poe(r, "Não devolva ainda", "Primeiro, veja no extrato se o dinheiro caiu.", "Procure o Pix no app do seu banco.", "Se entrou, use a função de devolver na própria transação.", "Nunca devolva com um Pix novo para outra chave.");
        } else if (r.tem("comprovante") && !compra) {
            poe(r, "Não entregue ainda", "Comprovante não é pagamento: confira no extrato.", "Procure o Pix no app do seu banco.", "Só entregue quando o dinheiro aparecer no saldo.", "Se houver pressa, responda: \"Assim que cair aqui, eu libero\".");
        } else if (r.tem("boletoruim")) {
            poe(r, "Não pague esse boleto", "Os números dele não batem.", "Peça a segunda via no site ou app oficial da empresa.", "Não use o contato que mandou o boleto.");
        } else if (r.nivel < 3 && (r.tem("boleto") || r.tem("pix") || r.tem("pixruim"))) {
            poe(r, "Veja quem recebe antes de pagar", "Leia o nome na tela do banco.", "O nome é de quem você queria pagar? Se não for, pare.", "Na dúvida, ligue para a pessoa ou empresa em um número que você já tinha.");
        } else if (r.nivel == 3) {
            poe(r, "Melhor não pagar nem clicar", "Isso parece muito com golpes conhecidos.", "Pare de responder e não passe códigos nem dados.", "Fale com a pessoa ou empresa por um contato que você já tinha.", "Bloqueie e denuncie.");
        } else if (r.nivel == 2) {
            poe(r, "Vale conferir antes", "Tem coisa aqui que pede calma.", "Confirme por um canal oficial que você mesmo procurou.", "Não pague nem clique ainda.");
        } else poe(r, "Confia, mas confere", "Não achei muita coisa estranha. Isso não garante que é seguro.", "Confira o nome de quem recebe antes do Pix.");
    }

    private static void poe(Resultado r, String t, String s, String... passos) { r.titulo = t; r.resumo = s; for (String p : passos) r.passos.add(p); }
}
