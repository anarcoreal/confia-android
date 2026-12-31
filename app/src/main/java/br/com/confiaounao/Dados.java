package br.com.confiaounao;

import android.content.Context;
import android.content.SharedPreferences;
import br.com.confiaounao.motor.Motor;
import java.io.IOException;
import java.util.Set;
import java.util.TreeSet;

/** Preferências e lista de números, guardadas só no aparelho. */
final class Dados {
    private static Motor motor;
    private Dados() {}
    private static SharedPreferences p(Context c) { return c.getSharedPreferences("confia", Context.MODE_PRIVATE); }
    static boolean ligado(Context c) { return p(c).getBoolean("ligado", false); }
    static void ligar(Context c, boolean v) { p(c).edit().putBoolean("ligado", v).apply(); }
    static Set<String> numeros(Context c) { return new TreeSet<>(p(c).getStringSet("numeros", new TreeSet<>())); }
    static void salva(Context c, Set<String> n) { p(c).edit().putStringSet("numeros", new TreeSet<>(n)).apply(); }
    static synchronized Motor motor(Context c) {
        if (motor == null) try { motor = new Motor(c.getAssets().open("regras.tsv")); } catch (IOException e) { throw new IllegalStateException(e); }
        return motor;
    }
}
