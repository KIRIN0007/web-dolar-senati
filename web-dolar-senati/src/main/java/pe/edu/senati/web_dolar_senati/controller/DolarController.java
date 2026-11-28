
package pe.edu.senati.web_dolar_senati.controller;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import pe.edu.senati.web_dolar_senati.service.ConversionLotes;

@Controller
public class DolarController {
    private static final String ERROR_MODELO =
            "El modelo de Python no está disponible. Inicie la API local e intente otra vez.";
    private static final String EJEMPLO = "75\n150\n225\n300";

    private final RestClient cliente;

    public DolarController(@Value("${modelo.url:http://127.0.0.1:5000}") String urlModelo) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        JdkClientHttpRequestFactory solicitudes = new JdkClientHttpRequestFactory(http);
        solicitudes.setReadTimeout(Duration.ofSeconds(3));
        cliente = RestClient.builder().baseUrl(urlModelo).requestFactory(solicitudes).build();
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/dolar";
    }

    @GetMapping("/dolar")
    public String formulario(@RequestParam(name = "modo", defaultValue = "individual") String modo,
                             @RequestParam(name = "ejemplo", defaultValue = "false") boolean ejemplo,
                             Model modelo) {
        boolean lote = "lote".equals(modo);
        modelo.addAttribute("esLote", lote);
        if (lote && ejemplo) {
            modelo.addAttribute("montos", EJEMPLO);
        }
        return "dolar";
    }

    @PostMapping("/dolar")
    public String predecir(@RequestParam(name = "soles", defaultValue = "") String soles,
                           Model modelo) {
        modelo.addAttribute("esLote", false);
        modelo.addAttribute("soles", soles);
        try {
            BigDecimal monto = ConversionLotes.leerMonto(soles);
            modelo.addAttribute("resultadoSoles", monto);
            modelo.addAttribute("dolares", convertir(monto));
        } catch (IllegalArgumentException error) {
            modelo.addAttribute("error", error.getMessage());
        } catch (RestClientException error) {
            modelo.addAttribute("error", ERROR_MODELO);
        }
        return "dolar";
    }

    @PostMapping("/dolar/lote")
    public String predecirLote(@RequestParam(name = "montos", defaultValue = "") String texto,
                              Model modelo) {
        modelo.addAttribute("esLote", true);
        modelo.addAttribute("montos", texto);
        try {
            List<BigDecimal> montos = ConversionLotes.leerLote(texto);
            if (montos.isEmpty()) {
                modelo.addAttribute("aviso", "El lote está vacío. El caso base devuelve cero sin llamar al modelo.");
            }
            modelo.addAttribute("lote", ConversionLotes.convertir(montos, this::convertir));
        } catch (IllegalArgumentException error) {
            modelo.addAttribute("error", error.getMessage());
        } catch (RestClientException error) {
            modelo.addAttribute("error", ERROR_MODELO);
        }
        return "dolar";
    }

    private BigDecimal convertir(BigDecimal soles) {
        String respuesta = cliente.get()
                .uri("/predecir?soles={valor}", soles.toPlainString())
                .retrieve()
                .body(String.class);
        if (respuesta == null) {
            throw new RestClientException("El modelo respondió sin importe.");
        }
        try {
            BigDecimal dolares = new BigDecimal(respuesta.strip()).setScale(2);
            if (dolares.signum() < 0) {
                throw new RestClientException("El modelo respondió con un importe negativo.");
            }
            return dolares;
        } catch (NumberFormatException | ArithmeticException error) {
            throw new RestClientException("El modelo devolvió un importe inválido.", error);
        }
    }
}
