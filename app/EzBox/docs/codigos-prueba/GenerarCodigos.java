import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.oned.Code39Writer;
import com.google.zxing.oned.EAN13Writer;
import com.google.zxing.oned.EAN8Writer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Genera codigos-prueba.html: hoja imprimible con los códigos del catálogo de prueba (db/init.sql)
 * y el lote de 20 códigos de R1, en versión normal, chica y dañada.
 *
 * Uso (desde docs/codigos-prueba, con el jar de ZXing 3.5.3 de la caché de Gradle):
 *   java -cp "$(find ~/.gradle/caches -name core-3.5.3.jar -path '*zxing*' | head -1)" GenerarCodigos.java
 */
public class GenerarCodigos {

    record Codigo(String formato, String valor, String nombre) {}

    static final List<Codigo> CATALOGO = List.of(
        new Codigo("EAN_13", "7790001000019", "Caja de cartón 40x30x30"),
        new Codigo("EAN_13", "7798123456783", "Monitor Samsung 24\""),
        new Codigo("EAN_13", "5099206020870", "Teclado Logitech K120"),
        new Codigo("EAN_13", "5099206027299", "Mouse inalámbrico M280"),
        new Codigo("EAN_13", "0196800411204", "Notebook Lenovo V15"),
        new Codigo("EAN_13", "7798000210200", "Cable HDMI 2 m"),
        new Codigo("CODE_128", "EZBOX-SP-ERG1", "Soporte monitor Ergo")
    );

    static final List<Codigo> NO_REGISTRADOS = List.of(
        new Codigo("EAN_13", conVerificador("779000199999"), "No está en el catálogo (P04)"),
        new Codigo("QR_CODE", "EZBOX-NO-EXISTE", "No está en el catálogo (P04)")
    );

    /** Mismo lote que LecturaCodigosTest. */
    static final List<Codigo> LOTE_R1 = List.of(
        new Codigo("EAN_13", conVerificador("779000100001"), ""),
        new Codigo("EAN_13", conVerificador("779812345678"), ""),
        new Codigo("EAN_13", conVerificador("509920602087"), ""),
        new Codigo("EAN_13", conVerificador("509920602729"), ""),
        new Codigo("EAN_13", conVerificador("019680041120"), ""),
        new Codigo("EAN_13", conVerificador("779800021020"), ""),
        new Codigo("EAN_8", conVerificador("7790001"), ""),
        new Codigo("EAN_8", conVerificador("7798123"), ""),
        new Codigo("EAN_8", conVerificador("5099206"), ""),
        new Codigo("UPC_A", conVerificador("03600029145"), ""),
        new Codigo("UPC_A", conVerificador("04210000526"), ""),
        new Codigo("UPC_A", conVerificador("07800000002"), ""),
        new Codigo("CODE_128", "EZBOX-SP-ERG1", ""),
        new Codigo("CODE_128", "LG-K120", ""),
        new Codigo("CODE_128", "CB-HD20-2M", ""),
        new Codigo("CODE_128", "LOTE-2026-11-27", ""),
        new Codigo("CODE_39", "EZ-0001", ""),
        new Codigo("CODE_39", "CAJA 40X30", ""),
        new Codigo("QR_CODE", "EZBOX-SP-ERG1", ""),
        new Codigo("QR_CODE", "EZBOX-QR-0002", "")
    );

    static String conVerificador(String base) {
        int suma = 0;
        for (int i = 0; i < base.length(); i++) {
            int d = base.charAt(base.length() - 1 - i) - '0';
            suma += d * (i % 2 == 0 ? 3 : 1);
        }
        return base + (10 - suma % 10) % 10;
    }

    static boolean[] barras(Codigo c) {
        return switch (c.formato()) {
            case "EAN_13" -> new EAN13Writer().encode(c.valor());
            case "UPC_A" -> new EAN13Writer().encode("0" + c.valor()); // UPC-A = EAN-13 con 0 adelante
            case "EAN_8" -> new EAN8Writer().encode(c.valor());
            case "CODE_128" -> new Code128Writer().encode(c.valor());
            case "CODE_39" -> new Code39Writer().encode(c.valor());
            default -> throw new IllegalArgumentException(c.formato());
        };
    }

    /** SVG con zona de silencio; ancho en mm para que la impresión respete el tamaño. */
    static String svg(Codigo c, double anchoMm, boolean danado) {
        StringBuilder s = new StringBuilder();
        int ancho;
        int alto;
        if (c.formato().equals("QR_CODE")) {
            BitMatrix m;
            try {
                m = new QRCodeWriter().encode(c.valor(), BarcodeFormat.QR_CODE, 0, 0,
                    Map.of(EncodeHintType.MARGIN, 4, EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            ancho = m.getWidth();
            alto = m.getHeight();
            for (int y = 0; y < alto; y++)
                for (int x = 0; x < ancho; x++)
                    if (m.get(x, y)) s.append("<rect x='").append(x).append("' y='").append(y).append("' width='1' height='1'/>");
        } else {
            boolean[] b = barras(c);
            int margen = 10;
            ancho = b.length + 2 * margen;
            alto = Math.max(30, b.length / 3);
            for (int i = 0; i < b.length; ) {
                if (!b[i]) { i++; continue; }
                int j = i;
                while (j < b.length && b[j]) j++;
                s.append("<rect x='").append(i + margen).append("' y='0' width='").append(j - i)
                    .append("' height='").append(alto).append("'/>");
                i = j;
            }
        }
        if (danado) {
            // Rayón diagonal y mancha, como en LecturaCodigosTest.
            double w = ancho;
            double h = alto;
            s.append(String.format(java.util.Locale.ROOT,
                "<line x1='%.1f' y1='%.1f' x2='%.1f' y2='%.1f' stroke='#fff' stroke-width='%.1f'/>",
                w * 0.12, h * 0.15, w * 0.85, h * 0.9, Math.max(1.2, w / 80)));
            s.append(String.format(java.util.Locale.ROOT,
                "<rect x='%.1f' y='%.1f' width='%.1f' height='%.1f' fill='#e6e6e1'/>",
                w * 0.58, h * 0.35, w * 0.07, h * 0.3));
        }
        double altoMm = anchoMm * alto / ancho;
        return String.format(java.util.Locale.ROOT,
            "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 %d %d' width='%.1fmm' height='%.1fmm' shape-rendering='crispEdges'>"
                + "<rect width='100%%' height='100%%' fill='#fff'/><g fill='#000'>%s</g></svg>",
            ancho, alto, anchoMm, altoMm, s);
    }

    static double anchoNormal(Codigo c) {
        return switch (c.formato()) {
            case "QR_CODE" -> 32;
            case "EAN_8" -> 30;
            default -> 45;
        };
    }

    static String tarjeta(Codigo c, double anchoMm, boolean danado, String titulo) {
        return "<figure>" + svg(c, anchoMm, danado)
            + "<figcaption><b>" + esc(c.valor()) + "</b><br>" + esc(titulo) + "</figcaption></figure>";
    }

    static String esc(String t) {
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    public static void main(String[] args) throws Exception {
        StringBuilder h = new StringBuilder();
        h.append("""
            <!DOCTYPE html>
            <html lang="es"><head><meta charset="utf-8"><title>EzBox - Códigos de prueba</title>
            <style>
              body { font: 14px/1.4 system-ui, sans-serif; margin: 16mm; color: #111; }
              h1 { font-size: 22px; margin: 0 0 4px; } h2 { font-size: 17px; margin: 22px 0 6px; break-after: avoid; }
              p, li { max-width: 70em; } code { background: #f2f2f2; padding: 0 3px; }
              .grilla { display: flex; flex-wrap: wrap; gap: 10mm 12mm; }
              figure { margin: 0; text-align: center; break-inside: avoid; }
              figcaption { font-size: 11px; margin-top: 2px; }
              .par { display: flex; gap: 6mm; align-items: flex-end; }
              section { break-inside: auto; } .salto { break-before: page; }
            </style></head><body>
            <h1>EzBox - Códigos de prueba</h1>
            <p>Generado por <code>GenerarCodigos.java</code>. Imprimir al 100&nbsp;% (sin «ajustar a la página») o mostrar en
            otra pantalla. Usuario de prueba: <code>juan.perez@ezbox.com</code> / <code>ezbox123</code>.</p>
            <p>Lecturas en Logcat: <code>adb logcat -s EzBoxMedicion</code> (formato, valor y tiempo de ML Kit).</p>
            """);

        h.append("<h2>1. Catálogo de prueba (db/init.sql)</h2><p>Cada artículo con su código de barras y el mismo valor en QR."
            + " Los dos deben abrir el mismo artículo.</p><div class='grilla'>");
        for (Codigo c : CATALOGO) {
            h.append("<div class='par'>").append(tarjeta(c, anchoNormal(c), false, c.nombre()))
                .append(tarjeta(new Codigo("QR_CODE", c.valor(), c.nombre()), 26, false, "QR")).append("</div>");
        }
        h.append("</div>");

        h.append("<h2>2. No registrados (P04)</h2><p>Deben mostrar «Artículo no registrado» sin permitir el movimiento.</p><div class='grilla'>");
        for (Codigo c : NO_REGISTRADOS) h.append(tarjeta(c, anchoNormal(c), false, c.nombre()));
        h.append("</div>");

        String[][] variantes = {{"normal", "R1 - Normal"}, {"chico", "R1 - Chico (40 %)"}, {"danado", "R1 - Dañado (rayón y mancha)"}};
        for (String[] v : variantes) {
            h.append("<h2 class='salto'>3. Lote de 20 códigos: ").append(v[1].substring(5)).append("</h2>")
                .append("<p>Mismo lote que <code>LecturaCodigosTest</code>. Los que no están en el catálogo terminan en"
                    + " «no registrado»: lo que se mide es la lectura (Logcat).</p><div class='grilla'>");
            for (Codigo c : LOTE_R1) {
                double ancho = anchoNormal(c) * (v[0].equals("chico") ? 0.4 : 1);
                h.append(tarjeta(c, ancho, v[0].equals("danado"), c.formato()));
            }
            h.append("</div>");
        }
        h.append("</body></html>\n");
        Files.writeString(Path.of("codigos-prueba.html"), h.toString());
        System.out.println("codigos-prueba.html generado");
    }
}
