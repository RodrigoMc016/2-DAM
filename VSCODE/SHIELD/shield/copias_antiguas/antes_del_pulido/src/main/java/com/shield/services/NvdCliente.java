package com.shield.services;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.shield.model.Vulnerabilidad;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Consulta la base de datos pública de vulnerabilidades NVD (API 2.0 del NIST) por palabra clave.
 * Sin clave de API el servicio admite unas 5 peticiones cada 30 segundos.
 * Ojo: la búsqueda es por texto, así que los resultados son "posibles coincidencias" que una persona debe revisar.
 */
public class NvdCliente implements BuscadorVulnerabilidades {

    private static final String URL_BASE = "https://services.nvd.nist.gov/rest/json/cves/2.0";
    private static final int MAX_RESULTADOS = 5;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Override
    public List<Vulnerabilidad> buscar(String programa) throws ServiceException {
        String clave = URLEncoder.encode(programa, StandardCharsets.UTF_8);
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(URL_BASE + "?keywordSearch=" + clave + "&resultsPerPage=40"))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", "Shield/1.0 (proyecto academico)")
                .GET().build();
        try {
            HttpResponse<String> r = http.send(peticion, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (r.statusCode() == 403 || r.statusCode() == 429) {
                throw new ServiceException("La NVD limita las consultas seguidas; espera medio minuto e inténtalo de nuevo");
            }
            if (r.statusCode() != 200) {
                throw new ServiceException("La NVD respondió con el código " + r.statusCode());
            }
            return parsear(r.body(), programa);
        } catch (IOException e) {
            throw new ServiceException("No se pudo contactar con la NVD (¿hay conexión a Internet?)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("Consulta cancelada");
        }
    }

    /**
     * Convierte la respuesta JSON de la NVD en una lista ordenada de las vulnerabilidades más graves
     * cuya descripción menciona el programa buscado.
     */
    public static List<Vulnerabilidad> parsear(String json, String programa) throws ServiceException {
        List<Vulnerabilidad> lista = new ArrayList<>();
        try {
            JsonObject raiz = JsonParser.parseString(json).getAsJsonObject();
            JsonArray vulnerabilidades = raiz.has("vulnerabilities") ? raiz.getAsJsonArray("vulnerabilities") : new JsonArray();
            List<String> palabras = palabras(programa);
            for (JsonElement el : vulnerabilidades) {
                JsonObject cve = el.getAsJsonObject().getAsJsonObject("cve");
                if (cve == null || !cve.has("id")) {
                    continue;
                }
                String descripcion = descripcion(cve);
                String minuscula = descripcion.toLowerCase(Locale.ROOT);
                if (!palabras.stream().allMatch(minuscula::contains)) {
                    continue; // la palabra clave coincidió en otro sitio: no es de este programa
                }
                double[] puntuacion = new double[]{0};
                String[] severidad = new String[]{"DESCONOCIDA"};
                puntuar(cve, puntuacion, severidad);
                lista.add(new Vulnerabilidad(cve.get("id").getAsString(), puntuacion[0], severidad[0], recortar(descripcion, 160)));
            }
        } catch (RuntimeException e) {
            throw new ServiceException("La respuesta de la NVD no tiene el formato esperado");
        }
        lista.sort(Comparator.comparingDouble(Vulnerabilidad::puntuacion).reversed());
        return lista.size() > MAX_RESULTADOS ? new ArrayList<>(lista.subList(0, MAX_RESULTADOS)) : lista;
    }

    private static List<String> palabras(String programa) {
        List<String> palabras = new ArrayList<>();
        for (String p : programa.toLowerCase(Locale.ROOT).split("\\s+")) {
            if (p.length() > 2) {
                palabras.add(p);
            }
        }
        return palabras;
    }

    private static String descripcion(JsonObject cve) {
        if (!cve.has("descriptions")) {
            return "";
        }
        String primera = "";
        for (JsonElement d : cve.getAsJsonArray("descriptions")) {
            JsonObject o = d.getAsJsonObject();
            String texto = o.has("value") ? o.get("value").getAsString() : "";
            if (primera.isEmpty()) {
                primera = texto;
            }
            if (o.has("lang") && "en".equals(o.get("lang").getAsString())) {
                return texto;
            }
        }
        return primera;
    }

    /** Usa la métrica CVSS más reciente disponible (3.1, 3.0 y por último 2.0). */
    private static void puntuar(JsonObject cve, double[] puntuacion, String[] severidad) {
        if (!cve.has("metrics")) {
            return;
        }
        JsonObject metricas = cve.getAsJsonObject("metrics");
        for (String clave : new String[]{"cvssMetricV31", "cvssMetricV30", "cvssMetricV2"}) {
            if (metricas.has(clave) && metricas.getAsJsonArray(clave).size() > 0) {
                JsonObject m = metricas.getAsJsonArray(clave).get(0).getAsJsonObject();
                JsonObject datos = m.getAsJsonObject("cvssData");
                puntuacion[0] = datos.get("baseScore").getAsDouble();
                if (datos.has("baseSeverity")) {
                    severidad[0] = datos.get("baseSeverity").getAsString();
                } else if (m.has("baseSeverity")) {
                    severidad[0] = m.get("baseSeverity").getAsString();
                }
                return;
            }
        }
    }

    private static String recortar(String t, int max) {
        String limpio = t.replaceAll("\\s+", " ").trim();
        return limpio.length() <= max ? limpio : limpio.substring(0, max - 1) + "…";
    }
}
