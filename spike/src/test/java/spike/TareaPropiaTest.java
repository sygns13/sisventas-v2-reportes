package spike;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.design.JRDesignField;
import org.junit.jupiter.api.Test;

/** Alternativa al plugin (compilar con JasperCompileManager) y su costo, que es también el de compilar al arrancar. */
class TareaPropiaTest {
    @Test
    void compilarSinPlugin() throws Exception {
        Path raiz = Path.of(System.getProperty("plantillas", "humo"));
        List<Path> plantillas;
        try (var s = Files.walk(raiz)) {
            plantillas = s.filter(p -> p.toString().endsWith(".jrxml")).sorted().toList();
        }
        assertTrue(!plantillas.isEmpty(), "sin plantillas en " + raiz);
        for (int vuelta = 1; vuelta <= 2; vuelta++) {
            for (Path p : plantillas) {
                long t = System.nanoTime();
                JasperCompileManager.compileReport(p.toString());
                System.out.printf("COMPILAR vuelta=%d %-32s %6.0f ms%n", vuelta, p.getFileName(), (System.nanoTime() - t) / 1e6);
            }
        }
    }

    public record Fila(long nro, BigDecimal monto) {}

    /** ¿Sirven los record de Java como bean de las plantillas? (patrón bean, P-REP-05) */
    @Test
    void recordComoBean() throws Exception {
        var ds = new JRBeanCollectionDataSource(List.of(new Fila(7, new BigDecimal("1.50"))));
        assertTrue(ds.next());
        var campo = new JRDesignField();
        campo.setName("nro");
        campo.setValueClass(Long.class);
        Object valor;
        try {
            valor = ds.getFieldValue(campo);
        } catch (Exception e) {
            System.out.println("RECORD no: " + e.getMessage() + " / " + e.getCause());
            return;
        }
        System.out.println("RECORD si");
        assertEquals(7L, valor);
    }
}
