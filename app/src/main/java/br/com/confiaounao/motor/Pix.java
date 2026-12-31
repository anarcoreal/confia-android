package br.com.confiaounao.motor;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê Pix copia e cola e reconhece chaves. O dono da chave só aparece no app do banco. */
public final class Pix {
    public final boolean codigo; // true: copia e cola; false: chave solta
    public final boolean valido;
    public final String nome, valor, tipo;

    private static final Pattern CHAVE = Pattern.compile(
        "(?i)([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})"
        + "|\\b(?:chave|pix)\\b[^\\n]{0,25}?(?:([\\w.+-]+@[\\w-]+(?:\\.[\\w-]+)+)|(\\d{2}\\.\\d{3}\\.\\d{3}/\\d{4}-\\d{2})|(\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2})|((?:\\+?55 ?)?\\(?\\d{2}\\)? ?9\\d{4}[- ]?\\d{4})(?!\\d))");

    private Pix(boolean c, boolean ok, String n, String v, String t) { codigo = c; valido = ok; nome = n; valor = v; tipo = t; }

    public static Pix acha(String texto) {
        int i = texto.indexOf("000201");
        if (i >= 0 && texto.toLowerCase().contains("br.gov.bcb.pix")) {
            String s = texto.substring(i);
            int f = s.indexOf('\n');
            return le((f < 0 ? s : s.substring(0, f)).trim());
        }
        Matcher m = CHAVE.matcher(texto);
        if (!m.find()) return null;
        String[] t = {"", "aleatória", "e-mail", "CNPJ", "CPF", "telefone"};
        for (int g = 1; g < t.length; g++) if (m.group(g) != null) return new Pix(false, true, "", "", t[g]);
        return null;
    }

    static Pix le(String s) {
        Map<String, String> c = new LinkedHashMap<>();
        int i = 0;
        boolean ok = false;
        while (i + 4 <= s.length()) {
            String id = s.substring(i, i + 2), tam = s.substring(i + 2, i + 4);
            if (!tam.matches("[0-9]{2}")) break;
            int fim = i + 4 + Integer.parseInt(tam);
            if (fim > s.length()) break;
            String v = s.substring(i + 4, fim);
            c.put(id, v);
            if (id.equals("63")) { ok = v.equalsIgnoreCase(String.format("%04X", crc(s.substring(0, i + 4)))); break; }
            i = fim;
        }
        return new Pix(true, ok, limpo(c.get("59")), limpo(c.get("54")), "código");
    }

    private static String limpo(String x) { return x == null ? "" : x.replaceAll("[\\p{Cntrl}\\p{Cf}]", "").trim(); }

    static int crc(String s) {
        int r = 0xFFFF;
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
            r ^= (b & 0xFF) << 8;
            for (int k = 0; k < 8; k++) r = (r & 0x8000) != 0 ? (r << 1 ^ 0x1021) & 0xFFFF : r << 1 & 0xFFFF;
        }
        return r;
    }
}
