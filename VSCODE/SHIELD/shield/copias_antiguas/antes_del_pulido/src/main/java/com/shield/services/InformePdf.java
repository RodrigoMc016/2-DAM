package com.shield.services;

import com.shield.model.InformeMensual;
import com.shield.utils.PdfSencillo;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Map;

/** Dibuja un {@link InformeMensual} como PDF de una página. */
public final class InformePdf {

    private static final float[] AZUL = {0.15f, 0.39f, 0.92f};
    private static final float[] OSCURO = {0.11f, 0.13f, 0.18f};
    private static final float[] GRIS = {0.42f, 0.45f, 0.5f};
    private static final float[] CLARO = {0.93f, 0.95f, 0.98f};
    private static final float[] ROJO = {0.86f, 0.15f, 0.15f};

    private InformePdf() {
    }

    public static String nombreMes(int mes) {
        String m = LocalDate.of(2000, mes, 1).getMonth().getDisplayName(TextStyle.FULL, new Locale("es", "ES"));
        return Character.toUpperCase(m.charAt(0)) + m.substring(1);
    }

    public static byte[] generar(InformeMensual r, String generadoPor, String fechaGeneracion) {
        PdfSencillo pdf = new PdfSencillo();
        float izq = 50;

        pdf.rectangulo(0, 742, PdfSencillo.ANCHO, 100, AZUL);
        pdf.texto(izq, 800, "SHIELD", 13, true, new float[]{1, 1, 1});
        pdf.texto(izq, 772, "Informe mensual de actividad", 24, true, new float[]{1, 1, 1});
        pdf.texto(izq, 752, nombreMes(r.mes()) + " de " + r.anio(), 12, false, new float[]{1, 1, 1});

        float y = 700;
        pdf.texto(izq, y, "Resumen", 15, true, OSCURO);
        y -= 18;
        pdf.texto(izq, y, "Incidencias abiertas este mes: " + r.incidenciasNuevas() + "   |   resueltas: " + r.incidenciasResueltas(), 11, false, OSCURO);
        y -= 16;
        pdf.texto(izq, y, "Alertas de seguridad generadas: " + r.alertasGeneradas(), 11, false, OSCURO);
        y -= 16;
        pdf.texto(izq, y, "Accesos correctos: " + r.accesosCorrectos() + "   |   accesos fallidos: " + r.accesosFallidos(), 11, false, OSCURO);
        y -= 16;
        pdf.texto(izq, y, "Equipos en el inventario (sin contar bajas): " + r.equiposTotales() + "   |   en reparación: " + r.equiposEnReparacion(), 11, false, OSCURO);

        y -= 36;
        y = barras(pdf, "Incidencias por prioridad", r.porPrioridad(), izq, y);
        y -= 36;
        y = barras(pdf, "Incidencias por tipo", r.porTipo(), izq, y);

        y -= 36;
        pdf.texto(izq, y, "Equipos con más incidencias", 15, true, OSCURO);
        y -= 8;
        if (r.equiposConflictivos().isEmpty()) {
            y -= 14;
            pdf.texto(izq, y, "Ningún equipo tuvo incidencias este mes.", 11, false, GRIS);
        }
        int fila = 0;
        for (String[] e : r.equiposConflictivos()) {
            y -= 22;
            if (fila++ % 2 == 0) {
                pdf.rectangulo(izq - 6, y - 5, 495, 20, CLARO);
            }
            pdf.texto(izq, y, e[0], 11, true, OSCURO);
            pdf.texto(izq + 400, y, e[1] + (e[1].equals("1") ? " incidencia" : " incidencias"), 11, false, e[1].length() > 0 && Integer.parseInt(e[1]) >= 3 ? ROJO : OSCURO);
        }

        pdf.linea(izq, 60, PdfSencillo.ANCHO - izq, 60, 0.5f, GRIS);
        pdf.texto(izq, 44, "Generado por " + generadoPor + " el " + fechaGeneracion, 9, false, GRIS);
        pdf.texto(PdfSencillo.ANCHO - izq - 90, 44, "Shield - Página 1 de 1", 9, false, GRIS);
        return pdf.generar();
    }

    private static String etiqueta(String clave) {
        String t = clave.charAt(0) + clave.substring(1).toLowerCase(Locale.ROOT);
        return t.replace("Tecnica", "Técnica").replace("Critica", "Crítica");
    }

    private static float barras(PdfSencillo pdf, String titulo, Map<String, Integer> datos, float izq, float y) {
        pdf.texto(izq, y, titulo, 15, true, OSCURO);
        int max = datos.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        for (Map.Entry<String, Integer> e : datos.entrySet()) {
            y -= 22;
            pdf.texto(izq, y, etiqueta(e.getKey()), 11, false, OSCURO);
            float largo = max == 0 ? 0 : 300f * e.getValue() / max;
            pdf.rectangulo(izq + 100, y - 3, 300, 14, CLARO);
            if (largo > 0) {
                pdf.rectangulo(izq + 100, y - 3, largo, 14, AZUL);
            }
            pdf.texto(izq + 410, y, String.valueOf(e.getValue()), 11, true, OSCURO);
        }
        return y;
    }
}
