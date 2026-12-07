package com.shield.utils;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Escritor de PDF mínimo, sin dependencias: páginas A4, texto en Helvetica (fuente estándar del PDF,
 * con codificación WinAnsi para tildes y eñes), rectángulos y líneas. Suficiente para informes sencillos.
 */
public class PdfSencillo {

    public static final float ANCHO = 595f;
    public static final float ALTO = 842f;

    private static final Charset WIN_ANSI = Charset.forName("windows-1252");

    private final List<StringBuilder> paginas = new ArrayList<>();
    private StringBuilder actual;

    public PdfSencillo() {
        nuevaPagina();
    }

    public void nuevaPagina() {
        actual = new StringBuilder();
        paginas.add(actual);
    }

    public int numeroPaginas() {
        return paginas.size();
    }

    /** Escribe texto con la esquina inferior izquierda en (x, y); el origen es la esquina inferior izquierda de la página. */
    public void texto(float x, float y, String texto, float tamano, boolean negrita, float[] rgb) {
        actual.append("BT ").append(color(rgb, false))
                .append('/').append(negrita ? "F2" : "F1").append(' ').append(tamano).append(" Tf ")
                .append(x).append(' ').append(y).append(" Td (").append(escapar(texto)).append(") Tj ET\n");
    }

    public void rectangulo(float x, float y, float ancho, float alto, float[] rgb) {
        actual.append(color(rgb, true)).append(x).append(' ').append(y).append(' ')
                .append(ancho).append(' ').append(alto).append(" re f\n");
    }

    public void linea(float x1, float y1, float x2, float y2, float grosor, float[] rgb) {
        actual.append(color(rgb, false).replace(" rg", " RG")).append(grosor).append(" w ")
                .append(x1).append(' ').append(y1).append(" m ").append(x2).append(' ').append(y2).append(" l S\n");
    }

    /** Anchura aproximada del texto en Helvetica (media de 0,5 em por carácter). */
    public static float anchoAprox(String t, float tamano) {
        return t.length() * tamano * 0.5f;
    }

    private static String color(float[] rgb, boolean relleno) {
        String c = rgb[0] + " " + rgb[1] + " " + rgb[2];
        return relleno ? c + " rg " : c + " rg ";
    }

    private static String escapar(String t) {
        StringBuilder sb = new StringBuilder();
        for (char ch : t.toCharArray()) {
            if (ch == '(' || ch == ')' || ch == '\\') {
                sb.append('\\').append(ch);
            } else if (ch == '\n' || ch == '\r') {
                sb.append(' ');
            } else if (ch < 256 || WIN_ANSI.newEncoder().canEncode(ch)) {
                // Se escribe como octal para no depender de la codificación del flujo
                byte[] b = String.valueOf(ch).getBytes(WIN_ANSI);
                int v = b[0] & 0xFF;
                if (v < 32 || v > 126) {
                    sb.append(String.format("\\%03o", v));
                } else {
                    sb.append(ch);
                }
            } else {
                sb.append('?');
            }
        }
        return sb.toString();
    }

    public byte[] generar() {
        List<byte[]> objetos = new ArrayList<>();
        int n = paginas.size();
        // Objetos: 1 catálogo, 2 páginas, 3 fuente normal, 4 fuente negrita, luego (página, contenido) por cada página
        objetos.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < n; i++) {
            kids.append(5 + i * 2).append(" 0 R ");
        }
        objetos.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count " + n + " >>"));
        objetos.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objetos.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));
        for (int i = 0; i < n; i++) {
            int contenido = 6 + i * 2;
            objetos.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents "
                    + contenido + " 0 R >>"));
            byte[] flujo = paginas.get(i).toString().getBytes(StandardCharsets.ISO_8859_1);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            o.writeBytes(ascii("<< /Length " + flujo.length + " >>\nstream\n"));
            o.writeBytes(flujo);
            o.writeBytes(ascii("\nendstream"));
            objetos.add(o.toByteArray());
        }

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        pdf.writeBytes(ascii("%PDF-1.4\n"));
        int[] posiciones = new int[objetos.size()];
        for (int i = 0; i < objetos.size(); i++) {
            posiciones[i] = pdf.size();
            pdf.writeBytes(ascii((i + 1) + " 0 obj\n"));
            pdf.writeBytes(objetos.get(i));
            pdf.writeBytes(ascii("\nendobj\n"));
        }
        int xref = pdf.size();
        StringBuilder x = new StringBuilder("xref\n0 " + (objetos.size() + 1) + "\n0000000000 65535 f \n");
        for (int p : posiciones) {
            x.append(String.format("%010d 00000 n \n", p));
        }
        x.append("trailer\n<< /Size ").append(objetos.size() + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        pdf.writeBytes(ascii(x.toString()));
        return pdf.toByteArray();
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }
}
