import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import javax.tools.*;

/** Compila e roda cada .java de uma pasta; grava o que ele mostrou em um .out ao lado. */
public class Executor {
    public static void main(String[] a) throws Exception {
        Path pasta = Path.of(a[0]);
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        PrintStream original = System.out;
        List<Path> fontes;
        try (var s = Files.list(pasta)) { fontes = s.filter(p -> p.toString().endsWith(".java")).sorted().toList(); }
        var gerente = javac.getStandardFileManager(null, null, null);
        for (Path fonte : fontes) {
            String nome = fonte.getFileName().toString().replace(".java", "");
            Path classes = Files.createDirectories(pasta.resolve("c_" + nome));
            var erros = new StringWriter();
            boolean ok = javac.getTask(erros, gerente, d -> { }, List.of("-proc:none", "-d", classes.toString()), null,
                    gerente.getJavaFileObjects(fonte)).call();
            String texto;
            if (!ok) texto = "\u0000ERRO " + erros;
            else {
                var saida = new ByteArrayOutputStream();
                System.setOut(new PrintStream(saida, true, "UTF-8"));
                try (var loader = new java.net.URLClassLoader(new java.net.URL[]{classes.toUri().toURL()})) {
                    loader.loadClass(nome).getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                    texto = saida.toString("UTF-8");
                } catch (Throwable t) { texto = "\u0000ERRO " + t.getCause(); }
                finally { System.setOut(original); }
            }
            Files.writeString(pasta.resolve(nome + ".out"), texto);
        }
    }
}
