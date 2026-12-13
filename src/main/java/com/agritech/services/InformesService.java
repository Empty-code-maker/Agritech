package com.agritech.services;

import com.agritech.models.InformeHuerto;
import com.agritech.models.Planta;
import com.agritech.models.Huerto;
import com.agritech.models.Medida;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import java.io.File;
import java.io.IOException;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import java.time.Duration;
import java.time.LocalDateTime;

public class InformesService {

    private static final int MAX_PUNTOS_GRAFICA = 20;

    // Paleta AgriTech: azul petróleo, verde hoja y verde lima.
    private static final float[] AZUL_AGRITECH = {0.02f, 0.25f, 0.32f};
    private static final float[] VERDE_AGRITECH = {0.25f, 0.48f, 0.12f};
    private static final float[] VERDE_CLARO = {0.91f, 0.95f, 0.87f};
    private static final float MARGEN_SUPERIOR = 780;
    private static final float MARGEN_INFERIOR = 50;

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DateTimeFormatter FORMATO_FECHA_GRAFICA =
            DateTimeFormatter.ofPattern("dd/MM HH:mm");

    public void generar(InformeHuerto informe, File archivo)
            throws IOException {

        try (PDDocument documento = new PDDocument()) {

            try (GestorPaginas gestor = new GestorPaginas(documento, cargarLogo())) {

                PDType1Font titulo =
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

                PDType1Font texto =
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA);

                PDType1Font subtitulo =
                        new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

                Huerto huerto = informe.obtenerHuerto();

                // Título
                escribirLinea(gestor, titulo, 20,
                        "Informe AgriTech - " + huerto.obtenerNombre(), 50);

                // Información general
                escribirLinea(gestor, subtitulo, 14,
                        "Informacion general del huerto", 50);

                escribirLinea(gestor, texto, 11,
                        "Nombre: " + huerto.obtenerNombre(), 50);

                escribirLinea(gestor, texto, 11,
                        "Ubicacion: " + valor(huerto.obtenerUbicacion()), 50);

                escribirLinea(gestor, texto, 11,
                        "Tipo de ubicacion: " + valor(huerto.obtenerTipoUbicacion()), 50);

                escribirLinea(gestor, texto, 11,
                        "Superficie total: " + huerto.obtenerAreaTotalM2() + " m2", 50);

                escribirLinea(gestor, texto, 11,
                        "Descripcion: " + valor(huerto.obtenerDescripcion()), 50);

                escribirLinea(gestor, texto, 11,
                        "Fecha de alta: " + formatearFecha(huerto.obtenerFechaAlta()), 50);

                // Periodo del informe
                escribirLinea(gestor, subtitulo, 14,
                        "Periodo analizado", 50);

                escribirLinea(gestor, texto, 11,
                        "Desde: " + informe.obtenerFechaInicial().format(FORMATO_FECHA), 50);

                escribirLinea(gestor, texto, 11,
                        "Hasta: " + informe.obtenerFechaFinal().format(FORMATO_FECHA), 50);

                // Inventario de plantas
                escribirLinea(gestor, subtitulo, 14,
                        "Inventario de plantas", 50);

                escribirLinea(gestor, texto, 11,
                        "Total de plantas: " + informe.obtenerPlantas().size(), 50);

                // Información, estadísticas y gráfica de cada planta
                for (Planta planta : informe.obtenerPlantas()) {

                    escribirLinea(gestor, subtitulo, 12,
                            planta.obtenerNombre(), 50);

                    escribirLinea(gestor, texto, 10,
                            "Especie: " + valor(planta.obtenerEspecie()), 65);

                    escribirLinea(gestor, texto, 10,
                            "Zona: " + valor(planta.obtenerUbicacionZona()), 65);

                    escribirLinea(gestor, texto, 10,
                            "Superficie: " + valor(planta.obtenerAreaM2()) + " m2", 65);

                    String humedadMinima = planta.obtenerUmbral() == null
                            ? "No disponible"
                            : planta.obtenerUmbral().obtenerHumedadSueloMinima() + " %";

                    escribirLinea(gestor, texto, 10,
                            "Humedad minima: " + humedadMinima, 65);

                    escribirLinea(gestor, texto, 10,
                            "Fecha de alta: " + formatearFecha(planta.obtenerFechaAlta()), 65);

                    // Estadísticas de humedad
                    EstadisticasPlanta estadisticas =
                            calcularEstadisticas(planta, informe);

                    escribirLinea(gestor, subtitulo, 11,
                            "Estadisticas de humedad", 65);

                    escribirLinea(gestor, texto, 10,
                            "Humedad media: " + String.format(java.util.Locale.US, "%.2f",
                                    estadisticas.obtenerHumedadMedia()) + " %", 75);

                    escribirLinea(gestor, texto, 10,
                            "Humedad minima: " + String.format(java.util.Locale.US, "%.2f",
                                    estadisticas.obtenerHumedadMinima()) + " %", 75);

                    escribirLinea(gestor, texto, 10,
                            "Humedad maxima: " + String.format(java.util.Locale.US, "%.2f",
                                    estadisticas.obtenerHumedadMaxima()) + " %", 75);

                    escribirLinea(gestor, texto, 10,
                            "Total de mediciones: "
                                    + estadisticas.obtenerTotalMediciones(), 75);

                    escribirLinea(gestor, texto, 10,
                            "Mediciones bajo umbral: "
                                    + estadisticas.obtenerMedicionesBajoUmbral(), 75);

                    // Gráfica de evolución de humedad
                    dibujarGraficaHumedad(gestor, planta, informe, texto, subtitulo);
                }

                // Resumen de mediciones
                escribirLinea(gestor, subtitulo, 14,
                        "Resumen de mediciones", 50);

                escribirLinea(gestor, texto, 11,
                        "Total de mediciones: " + informe.obtenerMedidas().size(), 50);
            }

            dibujarPiesDePagina(documento, textoFuentePie());
            documento.save(archivo);
        }
    }

    // Añade un pie corporativo numerado a todas las páginas.
    private void dibujarPiesDePagina(PDDocument documento, PDType1Font fuente)
            throws IOException {
        int total = documento.getNumberOfPages();

        for (int i = 0; i < total; i++) {
            PDPage pagina = documento.getPage(i);
            try (PDPageContentStream pie = new PDPageContentStream(
                    documento, pagina, PDPageContentStream.AppendMode.APPEND, true, true)) {
                pie.setStrokingColor(0.82f, 0.87f, 0.84f);
                pie.setLineWidth(0.7f);
                pie.moveTo(42, 38);
                pie.lineTo(553, 38);
                pie.stroke();

                pie.setNonStrokingColor(0.32f, 0.39f, 0.36f);
                pie.beginText();
                pie.setFont(fuente, 8);
                pie.newLineAtOffset(45, 24);
                pie.showText("AgriTech | Informe de monitorizacion");
                pie.endText();

                pie.beginText();
                pie.setFont(fuente, 8);
                pie.newLineAtOffset(500, 24);
                pie.showText("Pagina " + (i + 1) + " de " + total);
                pie.endText();
            }
        }
    }

    private PDType1Font textoFuentePie() throws IOException {
        return new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    }

    // Calcula las estadísticas de una planta concreta.
    private EstadisticasPlanta calcularEstadisticas(
            Planta planta,
            InformeHuerto informe) {

        double suma = 0;
        double minima = Double.POSITIVE_INFINITY;
        double maxima = Double.NEGATIVE_INFINITY;

        int totalMediciones = 0;
        int medicionesBajoUmbral = 0;

        Double umbral = planta.obtenerUmbral() == null
                ? null
                : planta.obtenerUmbral().obtenerHumedadSueloMinima();

        for (Medida medida : informe.obtenerMedidas()) {

            if (medida.obtenerIdPlanta() != planta.obtenerId()) {
                continue;
            }

            double humedad = medida.obtenerHumedadSuelo();

            suma += humedad;

            if (humedad < minima) {
                minima = humedad;
            }

            if (humedad > maxima) {
                maxima = humedad;
            }

            totalMediciones++;

            if (umbral != null && humedad < umbral) {
                medicionesBajoUmbral++;
            }
        }

        if (totalMediciones == 0) {
            return new EstadisticasPlanta(0, 0, 0, 0, 0);
        }

        double media = suma / totalMediciones;

        return new EstadisticasPlanta(
                media,
                minima,
                maxima,
                totalMediciones,
                medicionesBajoUmbral
        );
    }

    // Dibuja la evolución de humedad usando 20 intervalos temporales iguales.
    // Los intervalos cubren todo el periodo solicitado en el informe.
    private void dibujarGraficaHumedad(
            GestorPaginas gestor,
            Planta planta,
            InformeHuerto informe,
            PDType1Font texto,
            PDType1Font subtitulo) throws IOException {

        List<Medida> mediciones = new ArrayList<>();
        for (Medida medida : informe.obtenerMedidas()) {
            if (medida.obtenerIdPlanta() == planta.obtenerId()) {
                mediciones.add(medida);
            }
        }

        Collections.sort(mediciones, new Comparator<Medida>() {
            @Override
            public int compare(Medida a, Medida b) {
                return a.obtenerFechaHora().compareTo(b.obtenerFechaHora());
            }
        });

        asegurarEspacio(gestor, 235);
        escribirLinea(gestor, subtitulo, 12,
                "Evolucion de humedad del suelo", 50);

        if (mediciones.isEmpty()) {
            escribirLinea(gestor, texto, 10,
                    "No hay mediciones disponibles para representar.", 65);
            return;
        }

        final int intervalos = MAX_PUNTOS_GRAFICA;
        LocalDateTime inicioPeriodo = informe.obtenerFechaInicial().atStartOfDay();
        LocalDateTime finPeriodoExclusivo =
                informe.obtenerFechaFinal().plusDays(1).atStartOfDay();

        long duracionTotal = Duration.between(
                inicioPeriodo, finPeriodoExclusivo).toMillis();

        if (duracionTotal <= 0) {
            escribirLinea(gestor, texto, 10,
                    "El periodo seleccionado no es valido.", 65);
            return;
        }

        double[] sumas = new double[intervalos];
        int[] cantidades = new int[intervalos];
        double[] medias = new double[intervalos];
        boolean[] presentes = new boolean[intervalos];

        // Cada medición se asigna a un intervalo dentro del periodo solicitado.
        for (Medida medida : mediciones) {
            LocalDateTime fecha = medida.obtenerFechaHora();

            if (fecha.isBefore(inicioPeriodo) || !fecha.isBefore(finPeriodoExclusivo)) {
                continue;
            }

            long transcurrido = Duration.between(inicioPeriodo, fecha).toMillis();
            int indice = (int) Math.floor(
                    (transcurrido / (double) duracionTotal) * intervalos);
            indice = Math.max(0, Math.min(intervalos - 1, indice));

            sumas[indice] += medida.obtenerHumedadSuelo();
            cantidades[indice]++;
        }

        double minimoMedia = Double.POSITIVE_INFINITY;
        double maximoMedia = Double.NEGATIVE_INFINITY;
        int puntosConDatos = 0;

        for (int i = 0; i < intervalos; i++) {
            if (cantidades[i] == 0) {
                continue;
            }

            medias[i] = sumas[i] / cantidades[i];
            presentes[i] = true;
            minimoMedia = Math.min(minimoMedia, medias[i]);
            maximoMedia = Math.max(maximoMedia, medias[i]);
            puntosConDatos++;
        }

        if (puntosConDatos == 0) {
            escribirLinea(gestor, texto, 10,
                    "No hay mediciones dentro del periodo seleccionado.", 65);
            return;
        }

        Double umbral = planta.obtenerUmbral() == null
                ? null
                : planta.obtenerUmbral().obtenerHumedadSueloMinima();

        // Escala vertical: incluye medias y umbral, con margen visual.
        double valorMinimo = minimoMedia;
        double valorMaximo = maximoMedia;
        if (umbral != null && umbral >= 0 && umbral <= 100) {
            valorMinimo = Math.min(valorMinimo, umbral);
            valorMaximo = Math.max(valorMaximo, umbral);
        }

        double minimoEscala = Math.max(0, Math.floor((valorMinimo - 5) / 5) * 5);
        double maximoEscala = Math.min(100, Math.ceil((valorMaximo + 5) / 5) * 5);

        if (maximoEscala - minimoEscala < 10) {
            double centro = (maximoEscala + minimoEscala) / 2.0;
            minimoEscala = Math.max(0, Math.floor((centro - 5) / 5) * 5);
            maximoEscala = Math.min(100, minimoEscala + 10);
            if (maximoEscala - minimoEscala < 10) {
                minimoEscala = Math.max(0, maximoEscala - 10);
            }
        }

        PDPageContentStream c = gestor.obtenerContenido();

        // A4 vertical: ancho útil entre márgenes de 50 puntos.
        float xInicial = 82;
        float xFinal = 545;
        float ySuperior = gestor.obtenerY() - 20;
        float yInferior = ySuperior - 126;
        float ancho = xFinal - xInicial;
        float alto = ySuperior - yInferior;
        double rango = maximoEscala - minimoEscala;

        // Ejes y cuadrícula.
        c.setStrokingColor(0.35f, 0.40f, 0.38f);
        c.setLineWidth(0.8f);
        c.moveTo(xInicial, yInferior);
        c.lineTo(xInicial, ySuperior);
        c.lineTo(xFinal, yInferior);
        c.stroke();

        double paso = (maximoEscala - minimoEscala) <= 25 ? 5 : 10;
        for (double v = minimoEscala; v <= maximoEscala + 0.001; v += paso) {
            float y = yInferior + (float) ((v - minimoEscala) / rango) * alto;
            c.setStrokingColor(0.86f, 0.88f, 0.87f);
            c.setLineWidth(0.45f);
            c.moveTo(xInicial, y);
            c.lineTo(xFinal, y);
            c.stroke();

            escribirTextoEnGrafica(c, texto, 8,
                    String.format(java.util.Locale.US, "%.0f%%", v),
                    48, y - 3);
        }

        // Posición X de cada intervalo: centro de cada uno de los 20 tramos.
        float[] xs = new float[intervalos];
        float[] ys = new float[intervalos];
        for (int i = 0; i < intervalos; i++) {
            xs[i] = xInicial + ((i + 0.5f) / intervalos) * ancho;
            if (presentes[i]) {
                ys[i] = yInferior
                        + (float) ((medias[i] - minimoEscala) / rango) * alto;
            }
        }

        // Umbral horizontal.
        if (umbral != null && umbral >= minimoEscala && umbral <= maximoEscala) {
            float yUmbral = yInferior
                    + (float) ((umbral - minimoEscala) / rango) * alto;
            c.setStrokingColor(0.82f, 0.25f, 0.22f);
            c.setLineWidth(1.5f);
            c.setLineDashPattern(new float[]{5, 3}, 0);
            c.moveTo(xInicial, yUmbral);
            c.lineTo(xFinal, yUmbral);
            c.stroke();
            c.setLineDashPattern(new float[]{}, 0);
            escribirTextoEnGrafica(c, texto, 7,
                    "Umbral " + String.format(java.util.Locale.US, "%.1f", umbral) + "%",
                    xFinal - 55, yUmbral + 5);
        }

        // Conecta todos los puntos disponibles en orden temporal.
        // Si hay intervalos vacíos, la línea une los puntos reales adyacentes
        // en la serie sin crear puntos ficticios.
        int anterior = -1;
        for (int i = 0; i < intervalos; i++) {
            if (!presentes[i]) {
                continue;
            }

            if (anterior >= 0) {
                boolean bajoUmbral = umbral != null
                        && (medias[anterior] < umbral || medias[i] < umbral);

                if (bajoUmbral) {
                    c.setStrokingColor(0.82f, 0.25f, 0.22f);
                } else {
                    c.setStrokingColor(
                            VERDE_AGRITECH[0], VERDE_AGRITECH[1], VERDE_AGRITECH[2]);
                }

                c.setLineWidth(2.0f);
                c.moveTo(xs[anterior], ys[anterior]);
                c.lineTo(xs[i], ys[i]);
                c.stroke();
            }

            anterior = i;
        }

        // Marcadores de los intervalos con datos.
        for (int i = 0; i < intervalos; i++) {
            if (!presentes[i]) {
                continue;
            }

            c.setNonStrokingColor(
                    VERDE_AGRITECH[0], VERDE_AGRITECH[1], VERDE_AGRITECH[2]);
            dibujarPunto(c, xs[i], ys[i], 2.8f);
        }

        // Cinco etiquetas temporales repartidas por todo el periodo del informe.
        for (int marca = 0; marca < 5; marca++) {
            double fraccion = marca / 4.0;
            float x = xInicial + (float) fraccion * ancho;
            LocalDateTime fechaMarca = inicioPeriodo.plusNanos(
                    (long) (duracionTotal * fraccion) * 1_000_000L);
            String fecha = fechaMarca.format(FORMATO_FECHA_GRAFICA);

            c.setStrokingColor(0.55f, 0.58f, 0.56f);
            c.setLineWidth(0.5f);
            c.moveTo(x, yInferior);
            c.lineTo(x, yInferior - 3);
            c.stroke();

            float desplazamiento = marca == 0 ? 0 : (marca == 4 ? -43 : -21);
            escribirTextoEnGrafica(c, texto, 7, fecha,
                    x + desplazamiento, yInferior - 14);
        }

        // Leyenda.
        c.setStrokingColor(
                VERDE_AGRITECH[0], VERDE_AGRITECH[1], VERDE_AGRITECH[2]);
        c.setLineWidth(2.0f);
        c.moveTo(150, yInferior - 31);
        c.lineTo(166, yInferior - 31);
        c.stroke();
        escribirTextoEnGrafica(c, texto, 7,
                "Media por intervalo", 171, yInferior - 34);

        if (umbral != null) {
            c.setStrokingColor(0.82f, 0.25f, 0.22f);
            c.setLineWidth(1.4f);
            c.setLineDashPattern(new float[]{4, 2}, 0);
            c.moveTo(300, yInferior - 31);
            c.lineTo(316, yInferior - 31);
            c.stroke();
            c.setLineDashPattern(new float[]{}, 0);
            escribirTextoEnGrafica(c, texto, 7,
                    "Umbral minimo", 321, yInferior - 34);
        }

        escribirTextoEnGrafica(c, texto, 7,
                "Intervalos con mediciones: " + puntosConDatos + " / " + intervalos,
                82, yInferior - 49);

        gestor.actualizarY(yInferior - 62);
    }

    // Dibuja un marcador circular con cuatro curvas de Bezier.
    private void dibujarPunto(
            PDPageContentStream contenido,
            float centroX,
            float centroY,
            float radio) throws IOException {

        float k = radio * 0.55228475f;
        contenido.moveTo(centroX + radio, centroY);
        contenido.curveTo(centroX + radio, centroY + k,
                centroX + k, centroY + radio, centroX, centroY + radio);
        contenido.curveTo(centroX - k, centroY + radio,
                centroX - radio, centroY + k, centroX - radio, centroY);
        contenido.curveTo(centroX - radio, centroY - k,
                centroX - k, centroY - radio, centroX, centroY - radio);
        contenido.curveTo(centroX + k, centroY - radio,
                centroX + radio, centroY - k, centroX + radio, centroY);
        contenido.closePath();
        contenido.fill();
    }

    // Comprueba si hay espacio suficiente antes de dibujar la gráfica.
    private void asegurarEspacio(
            GestorPaginas gestor,
            float espacioNecesario) throws IOException {

        if (gestor.obtenerY() - espacioNecesario < MARGEN_INFERIOR) {
            gestor.nuevaPagina();
        }
    }

    // Escribe texto en una posición concreta de la gráfica.
    private void escribirTextoEnGrafica(
            PDPageContentStream contenido,
            PDType1Font fuente,
            int tamano,
            String texto,
            float x,
            float y) throws IOException {

        contenido.beginText();
        contenido.setFont(fuente, tamano);
        contenido.newLineAtOffset(x, y);
        contenido.showText(normalizar(texto));
        contenido.endText();
    }

    private void escribirLinea(
            GestorPaginas gestor,
            PDType1Font fuente,
            int tamano,
            String texto,
            float x) throws IOException {

        if (gestor.obtenerY() < MARGEN_INFERIOR + 18) {
            gestor.nuevaPagina();
        }

        PDPageContentStream contenido = gestor.obtenerContenido();

        if (tamano >= 14 || texto.startsWith("Informe AgriTech")) {
            contenido.setNonStrokingColor(AZUL_AGRITECH[0], AZUL_AGRITECH[1], AZUL_AGRITECH[2]);
        } else if (tamano == 12 || texto.equals("Estadisticas de humedad")) {
            contenido.setNonStrokingColor(VERDE_AGRITECH[0], VERDE_AGRITECH[1], VERDE_AGRITECH[2]);
        } else {
            contenido.setNonStrokingColor(0.16f, 0.20f, 0.19f);
        }

        contenido.beginText();
        contenido.setFont(fuente, tamano);
        contenido.newLineAtOffset(x, gestor.obtenerY());
        contenido.showText(normalizar(texto));
        contenido.endText();

        if (tamano >= 14 || tamano == 12) {
            contenido.setStrokingColor(VERDE_AGRITECH[0],
                    VERDE_AGRITECH[1], VERDE_AGRITECH[2]);
            contenido.setLineWidth(0.6f);
            contenido.moveTo(x, gestor.obtenerY() - 4);
            contenido.lineTo(545, gestor.obtenerY() - 4);
            contenido.stroke();
        }

        gestor.actualizarY(gestor.obtenerY() - (tamano >= 14 ? 23 : 20));
    }

    // Lee el logotipo incluido en src/main/resources/images/agritech-logo.png.
    private byte[] cargarLogo() throws IOException {
        try (InputStream entrada = getClass().getResourceAsStream("/images/agritech-logo.png")) {
            if (entrada == null) {
                return null; // El informe sigue generándose aunque falte el recurso.
            }

            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int leidos;

            while ((leidos = entrada.read(buffer)) != -1) {
                salida.write(buffer, 0, leidos);
            }

            return salida.toByteArray();
        }
    }

    private String formatearFecha(java.time.LocalDateTime fecha) {
        if (fecha == null) {
            return "No disponible";
        }

        return fecha.format(FORMATO_FECHA);
    }

    private String valor(Object dato) {
        return dato == null ? "No disponible" : dato.toString();
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private class EstadisticasPlanta {

        private final double humedadMedia;
        private final double humedadMinima;
        private final double humedadMaxima;
        private final int totalMediciones;
        private final int medicionesBajoUmbral;

        public EstadisticasPlanta(
                double humedadMedia,
                double humedadMinima,
                double humedadMaxima,
                int totalMediciones,
                int medicionesBajoUmbral) {

            this.humedadMedia = humedadMedia;
            this.humedadMinima = humedadMinima;
            this.humedadMaxima = humedadMaxima;
            this.totalMediciones = totalMediciones;
            this.medicionesBajoUmbral = medicionesBajoUmbral;
        }

        public double obtenerHumedadMedia() {
            return humedadMedia;
        }

        public double obtenerHumedadMinima() {
            return humedadMinima;
        }

        public double obtenerHumedadMaxima() {
            return humedadMaxima;
        }

        public int obtenerTotalMediciones() {
            return totalMediciones;
        }

        public int obtenerMedicionesBajoUmbral() {
            return medicionesBajoUmbral;
        }
    }

    private class GestorPaginas implements AutoCloseable {

        private final PDDocument documento;
        private final byte[] logo;
        private PDPageContentStream contenido;
        private float y;

        public GestorPaginas(PDDocument documento, byte[] logo) throws IOException {
            this.documento = documento;
            this.logo = logo;
            nuevaPagina();
        }

        private void nuevaPagina() throws IOException {

            if (contenido != null) {
                contenido.close();
            }

            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);

            contenido = new PDPageContentStream(documento, pagina);

            // Cabecera corporativa repetida en todas las páginas.
            contenido.setNonStrokingColor(AZUL_AGRITECH[0], AZUL_AGRITECH[1], AZUL_AGRITECH[2]);
            contenido.addRect(0, 817, 595, 25);
            contenido.fill();

            contenido.setNonStrokingColor(1f, 1f, 1f);
            contenido.beginText();
            contenido.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 9);
            contenido.newLineAtOffset(105, 826);
            contenido.showText("AGRITECH  |  INFORME DE MONITORIZACION");
            contenido.endText();

            contenido.setStrokingColor(VERDE_AGRITECH[0], VERDE_AGRITECH[1], VERDE_AGRITECH[2]);
            contenido.setLineWidth(3f);
            contenido.moveTo(42, 752);
            contenido.lineTo(553, 752);
            contenido.stroke();

            if (logo != null) {
                PDImageXObject imagenLogo = PDImageXObject.createFromByteArray(
                        documento, logo, "agritech-logo");
                contenido.drawImage(imagenLogo, 45, 758, 42, 45);
            }

            y = 735;
        }

        public PDPageContentStream obtenerContenido() {
            return contenido;
        }

        public float obtenerY() {
            return y;
        }

        public void actualizarY(float nuevaY) {
            this.y = nuevaY;
        }

        @Override
        public void close() throws IOException {
            if (contenido != null) {
                contenido.close();
            }
        }
    }
}