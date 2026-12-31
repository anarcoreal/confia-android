package br.com.confiaounao.motor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lê a linha digitável. Só confere os números: não sabe quem recebe. */
public final class Boleto {
    public final boolean valido;
    public final boolean conta; // água, luz, impostos
    public final String banco;
    public final BigDecimal valor; // null quando não informado
    public final LocalDate vencimento;

    private static final Pattern LINHA = Pattern.compile("(?<![0-9])[0-9](?:[ .\\-]{0,3}[0-9]){46,47}(?![0-9])");

    private Boleto(boolean v, boolean c, String b, BigDecimal val, LocalDate d) {
        valido = v; conta = c; banco = b; valor = val; vencimento = d;
    }

    public static Boleto acha(String texto, LocalDate hoje) {
        Matcher m = LINHA.matcher(texto);
        return m.find() ? le(m.group().replaceAll("[^0-9]", ""), hoje) : null;
    }

    static Boleto le(String n, LocalDate hoje) {
        if (n.length() == 48 && n.charAt(0) == '8') {
            boolean dez = n.charAt(2) == '6' || n.charAt(2) == '7';
            boolean ok = dez || n.charAt(2) == '8' || n.charAt(2) == '9';
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                String p = n.substring(i * 12, i * 12 + 11);
                ok &= (dez ? mod10(p) : mod11Conta(p)) == n.charAt(i * 12 + 11) - '0';
                b.append(p);
            }
            String semDv = b.substring(0, 3) + b.substring(4);
            ok &= (dez ? mod10(semDv) : mod11Conta(semDv)) == b.charAt(3) - '0';
            boolean emReais = n.charAt(2) == '6' || n.charAt(2) == '8';
            BigDecimal v = emReais ? new BigDecimal(b.substring(4, 15)).movePointLeft(2) : null;
            return new Boleto(ok, true, "", v != null && v.signum() > 0 ? v : null, null);
        }
        if (n.length() != 47) return new Boleto(false, false, "", null, null);
        boolean ok = n.charAt(3) == '9'
            && mod10(n.substring(0, 9)) == n.charAt(9) - '0'
            && mod10(n.substring(10, 20)) == n.charAt(20) - '0'
            && mod10(n.substring(21, 31)) == n.charAt(31) - '0';
        String livre = n.substring(4, 9) + n.substring(10, 20) + n.substring(21, 31);
        ok &= mod11Banco(n.substring(0, 4) + n.substring(33) + livre) == n.charAt(32) - '0';
        int fator = Integer.parseInt(n.substring(33, 37));
        LocalDate venc = null;
        if (fator >= 1000) { // a contagem recomeçou em 22/02/2025: fica a data mais próxima de hoje
            LocalDate a = LocalDate.of(1997, 10, 7).plusDays(fator), b = LocalDate.of(2025, 2, 22).plusDays(fator - 1000);
            venc = Math.abs(ChronoUnit.DAYS.between(a, hoje)) < Math.abs(ChronoUnit.DAYS.between(b, hoje)) ? a : b;
        }
        BigDecimal v = new BigDecimal(n.substring(37)).movePointLeft(2);
        return new Boleto(ok, false, nomeBanco(n.substring(0, 3)), v.signum() > 0 ? v : null, venc);
    }

    static int mod10(String s) {
        int soma = 0, peso = 2;
        for (int i = s.length() - 1; i >= 0; i--) {
            int x = (s.charAt(i) - '0') * peso;
            soma += x > 9 ? x - 9 : x;
            peso = 3 - peso;
        }
        return (10 - soma % 10) % 10;
    }

    private static int resto11(String s) {
        int soma = 0, peso = 2;
        for (int i = s.length() - 1; i >= 0; i--) {
            soma += (s.charAt(i) - '0') * peso;
            peso = peso == 9 ? 2 : peso + 1;
        }
        return soma % 11;
    }

    static int mod11Banco(String s) { int d = 11 - resto11(s); return d > 9 || d == 0 ? 1 : d; }

    static int mod11Conta(String s) { int r = resto11(s); return r < 2 ? 0 : 11 - r; }

    private static String nomeBanco(String c) {
        switch (c) {
            case "001": return "Banco do Brasil";
            case "033": return "Santander";
            case "077": return "Inter";
            case "104": return "Caixa";
            case "237": return "Bradesco";
            case "260": return "Nubank";
            case "341": return "Itaú";
            case "748": return "Sicredi";
            case "756": return "Sicoob";
            default: return "banco " + c;
        }
    }
}
