package spike;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

/** Spike de 12-reportes T2 (descartable): .jasper precompilados, cargados desde el JAR, a PDF y XLSX. */
@SpringBootApplication
@RestController
public class Spike {
    private final ObjectMapper json = new ObjectMapper();
    private final Map<String, JasperReport> cache = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        SpringApplication.run(Spike.class, args);
    }

    /** Datos de datos/{caso}.json: plantilla, parámetros y filas (los valores del dorado de T1). */
    record Caso(String plantilla, Map<String, Object> parametros, List<Map<String, Object>> filas) {}

    @GetMapping("/{caso}.pdf")
    ResponseEntity<byte[]> pdf(@PathVariable String caso) throws JRException {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(exportarPdf(caso));
    }

    @GetMapping("/{caso}.xlsx")
    ResponseEntity<byte[]> xlsx(@PathVariable String caso) throws JRException {
        var salida = new ByteArrayOutputStream();
        var exportador = new JRXlsxExporter();
        var config = new SimpleXlsxReportConfiguration();
        config.setSheetNames(new String[] {"hoja1"});
        exportador.setConfiguration(config);
        exportador.setExporterInput(new SimpleExporterInput(llenar(caso)));
        exportador.setExporterOutput(new SimpleOutputStreamExporterOutput(salida));
        exportador.exportReport();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).body(salida.toByteArray());
    }

    /** Tiempos en ms de n generaciones en serie; la primera incluye cargar el .jasper y las fuentes. */
    @GetMapping("/medir/{caso}")
    Map<String, Object> medir(@PathVariable String caso, @RequestParam(defaultValue = "200") int n) throws JRException {
        var ms = new double[n];
        for (int i = 0; i < n; i++) {
            long t = System.nanoTime();
            exportarPdf(caso);
            ms[i] = (System.nanoTime() - t) / 1e6;
        }
        double primera = ms[0];
        Arrays.sort(ms);
        var r = new LinkedHashMap<String, Object>();
        r.put("n", n);
        r.put("primera", primera);
        r.put("p50", ms[n / 2]);
        r.put("p95", ms[(int) (n * 0.95)]);
        r.put("max", ms[n - 1]);
        return r;
    }

    private byte[] exportarPdf(String caso) throws JRException {
        return JasperExportManager.exportReportToPdf(llenar(caso));
    }

    private JasperPrint llenar(String nombre) throws JRException {
        Caso caso = leer("datos/" + nombre + ".json");
        var parametros = new LinkedHashMap<String, Object>(caso.parametros());
        parametros.put("data", new JRBeanCollectionDataSource(tipar(caso.filas())));
        return JasperFillManager.fillReport(plantilla(caso.plantilla()), parametros, new JREmptyDataSource());
    }

    /** Los tipos de los campos de la plantilla: nro es Long y monto BigDecimal; el resto, String. */
    private static List<Map<String, Object>> tipar(List<Map<String, Object>> filas) {
        filas.forEach(f -> {
            f.computeIfPresent("nro", (k, v) -> ((Number) v).longValue());
            f.computeIfPresent("monto", (k, v) -> new BigDecimal((String) v));
        });
        return filas;
    }

    private JasperReport plantilla(String nombre) {
        return cache.computeIfAbsent(nombre, n -> {
            try (InputStream in = new ClassPathResource("jasper/" + n + ".jasper").getInputStream()) {
                return (JasperReport) JRLoader.loadObject(in);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            } catch (JRException e) {
                throw new IllegalStateException("plantilla " + n, e);
            }
        });
    }

    private Caso leer(String ruta) {
        try (InputStream in = new ClassPathResource(ruta).getInputStream()) {
            return json.readValue(in, Caso.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
