import br.com.confiaounao.motor.*;
import java.io.FileInputStream;
import java.time.LocalDate;

public class Teste {
    static int erros = 0, n = 0;
    static void ok(String nome, boolean c, Object o) { n++; if (!c) { erros++; System.out.println("ERRO " + nome + " -> " + o); } }
    static String s(Motor.Resultado r) { if (r == null) return "sem aviso"; StringBuilder b = new StringBuilder(r.titulo + " " + r.pontos); for (Motor.Sinal x : r.sinais) b.append(" ").append(x.id); return b.toString(); }
    public static void main(String[] a) throws Exception {
        Motor m = new Motor(new FileInputStream("app/src/main/assets/regras.tsv"));
        LocalDate h = LocalDate.of(2026, 12, 29);
        String bol = "00190.50095 40144.816069 06809.350314 3 37370000000100"; // exemplo público da Febraban
        Boleto b = Boleto.acha("segue: " + bol, h);
        ok("boleto valido", b != null && b.valido && b.banco.equals("Banco do Brasil") && b.valor.toPlainString().equals("1.00") , b == null ? null : b.valido + " " + b.valor + " " + b.vencimento);
        ok("boleto alterado", !Boleto.acha(bol.replace("000000100", "000009900"), h).valido, "");
        ok("cartao nao e boleto", Boleto.acha("5555 4444 3333 2222", h) == null, "");
        String pix = "00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D"; // exemplo do manual do Banco Central
        Pix p = Pix.acha("paga aqui\n" + pix + "\nvaleu");
        ok("pix valido", p.codigo && p.valido && p.nome.equals("Fulano de Tal"), p.valido + p.nome);
        ok("pix alterado", !Pix.acha(pix.replace("Fulano", "Fulana")).valido, "");
        ok("chave email", "e-mail".equals(Pix.acha("minha chave pix é loja@exemplo.com").tipo), "");
        ok("chave telefone", "telefone".equals(Pix.acha("pix: (11) 98888-7777").tipo), "");
        ok("telefone sem pix", Pix.acha("me liga no (11) 98888-7777") == null, "");
        String[][] c = {
            {"3", "+55 11 98888-7777", "Oi mãe, troquei de número. Preciso pagar um boleto urgente, não posso falar agora"},
            {"3", "Loja", "CORREIOS: encomenda retida. Pague a taxa de R$ 27,90 para liberar a entrega: correios-rastreio.site/pagar"},
            {"3", "Cliente", "Segue Comprovante_pix.apk"},
            {"1", "Nubank", "Seu código é 123456. Não compartilhe este código com ninguém."},
            {"1", "Amor", "Chego em 10 minutos, compra pão"},
            {"1", "+55 11 98888-7777", "Bom dia, tudo bem?"},
            {"1", "João", "Rastreie em https://rastreamento.correios.com.br/app"}};
        for (String[] x : c) { Motor.Resultado r = m.analisa(x[2], x[1], false, h); ok(x[2], r.nivel == Integer.parseInt(x[0]), s(r)); }
        long t = 1_000_000_000L; Conversas k = new Conversas(m); String q = "+55 11 97777-6666";
        ok("aos poucos 1", k.chegou("a", q, false, false, "Oi mãe, tudo bem?", t, t, h) == null, "");
        ok("aos poucos 2", k.chegou("a", q, false, false, "Troquei de número, salva esse", t + 1, t + 1, h) != null, "");
        ok("repetida", k.chegou("a", q, false, false, "Troquei de número, salva esse", t + 1, t + 2, h) == null, "");
        Motor.Resultado v = k.chegou("b", "Cliente Ana", false, false, "Fiz o pix, segue o comprovante", t, t, h);
        ok("modo loja", v != null && v.titulo.equals("Não entregue ainda"), s(v));
        v = k.chegou("b", "Cliente Ana", false, false, "Meu motoboy já tá indo buscar, ele tá com pressa", t + 5, t + 5, h);
        ok("loja piora", v != null && v.nivel == 3, s(v));
        ok("boleto conhecido", k.chegou("c", "Contador", false, false, bol, t, t, h) == null, "");
        ok("boleto de estranho", k.chegou("d", q, false, false, bol, t, t, h) != null, "");
        ok("pix de estranho", k.chegou("e", q, false, false, pix, t, t, h) != null, "");
        ok("numero marcado", k.chegou("f", q, false, true, "oi", t, t, h) != null, "");
        ok("grupo calmo", k.chegou("g", "Família", true, false, "fiz o pix do churrasco", t, t, h) == null, "");
        ok("numero", Motor.numero("(11) 98888-7777").equals(Motor.numero("+55 11 98888-7777")), "");
        ok("salvo", !Motor.desconhecido("Maria 2") && Motor.desconhecido("+55 11 98888-7777") && !Motor.desconhecido("Loja 24h"), "");
        System.out.println(n - erros + " de " + n + " testes passaram"); if (erros > 0) System.exit(1);
    }
}
