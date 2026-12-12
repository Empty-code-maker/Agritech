package com.agritech.services;

import com.agritech.models.HistorialEvento;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Lee y escribe archivos CSV con los eventos del historial. */
public final class HistorialCsvService {

    private static final String CABECERA =
            "fecha_hora,tipo_evento,descripcion,estado_riego,nombre_planta";

    // Tipos de evento que reconoce la pantalla Historial.
    private static final List<String> TIPOS_VALIDOS = Arrays.asList(
            "MEDIDA", "ALERTA_CREADA", "ALERTA_CERRADA",
            "PLANTA_CREADA", "PLANTA_ACTUALIZADA", "HUERTO_CREADO",
            "HUERTO_ACTUALIZADO", "RIEGO_ACTIVADO", "RIEGO_DESACTIVADO");

    /** Exporta los eventos a un archivo CSV en formato UTF-8. */
    public void exportar(Path archivo, List<HistorialEvento> eventos) throws IOException {
        if (archivo == null || eventos == null) {
            throw new IllegalArgumentException("El archivo y los eventos son obligatorios.");
        }

        try (BufferedWriter escritor = Files.newBufferedWriter(archivo, StandardCharsets.UTF_8)) {
            escritor.write(CABECERA);
            escritor.newLine();

            for (HistorialEvento evento : eventos) {
                // Convertimos los datos del evento en una fila CSV.
                String[] campos = {
                        evento.obtenerFechaHora().toString(),
                        evento.obtenerTipoEvento(),
                        evento.obtenerDescripcion(),
                        evento.obtenerEstadoRiego(),
                        evento.obtenerNombrePlanta()
                };
                escritor.write(construirFila(campos));
                escritor.newLine();
            }
        }
    }

    /** Lee el CSV y valida todos los registros antes de devolverlos. */
    public List<RegistroCsv> importar(Path archivo) throws IOException {
        if (archivo == null) {
            throw new IllegalArgumentException("Debes seleccionar un archivo CSV.");
        }

        List<List<String>> filas;
        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            filas = leerFilas(lector);
        }

        if (filas.isEmpty()) {
            throw new IOException("El archivo CSV está vacío.");
        }

        // La primera fila debe coincidir con las cinco columnas acordadas.
        List<String> cabecera = filas.get(0);
        if (cabecera.size() != 5 || !CABECERA.equals(construirFila(cabecera.toArray(new String[0])))) {
            throw new IOException("La cabecera del CSV no tiene el formato esperado.");
        }

        List<RegistroCsv> registros = new ArrayList<>();
        for (int i = 1; i < filas.size(); i++) {
            List<String> campos = filas.get(i);
            if (campos.size() != 5) {
                throw new IOException("Número incorrecto de columnas en la fila " + (i + 1) + ".");
            }

            LocalDateTime fecha;
            try {
                fecha = LocalDateTime.parse(campos.get(0));
            } catch (DateTimeParseException excepcion) {
                throw new IOException("Fecha incorrecta en la fila " + (i + 1) + ".", excepcion);
            }

            String tipo = campos.get(1);
            String descripcion = campos.get(2);
            String estado = campos.get(3);
            String planta = campos.get(4);

            if (!TIPOS_VALIDOS.contains(tipo)) {
                throw new IOException("Tipo de evento desconocido en la fila " + (i + 1) + ".");
            }
            if (descripcion.trim().isEmpty()) {
                throw new IOException("Falta la descripción en la fila " + (i + 1) + ".");
            }
            if (!estado.isEmpty() && !"ACTIVADO".equals(estado)
                    && !"DESACTIVADO".equals(estado)) {
                throw new IOException("Estado de riego incorrecto en la fila " + (i + 1) + ".");
            }

            registros.add(new RegistroCsv(fecha, tipo, descripcion, estado, planta));
        }
        return registros;
    }

    /** Protege los separadores, las comillas y los saltos de línea en una celda. */
    private static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        if (valor.contains(",") || valor.contains("\"")
                || valor.contains("\n") || valor.contains("\r")) {
            return "\"" + valor.replace("\"", "\"\"") + "\"";
        }
        return valor;
    }

    private static String construirFila(String[] campos) {
        StringBuilder fila = new StringBuilder();
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) {
                fila.append(',');
            }
            fila.append(escapar(campos[i]));
        }
        return fila.toString();
    }

    /** Interpreta el CSV carácter a carácter, incluso con saltos de línea entre comillas. */
    private static List<List<String>> leerFilas(BufferedReader lector) throws IOException {
        List<List<String>> filas = new ArrayList<>();
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        boolean comillasCerradas = false;
        int numero;

        while ((numero = lector.read()) != -1) {
            char caracter = (char) numero;

            if (entreComillas) {
                if (caracter == '"') {
                    lector.mark(1);
                    int siguiente = lector.read();
                    if (siguiente == '"') {
                        campo.append('"'); // Dos comillas representan una sola.
                    } else {
                        entreComillas = false;
                        comillasCerradas = true;
                        if (siguiente != -1) {
                            lector.reset();
                        }
                    }
                } else {
                    campo.append(caracter);
                }
            } else if (caracter == ',') {
                campos.add(campo.toString());
                campo.setLength(0);
                comillasCerradas = false;
            } else if (caracter == '\n' || caracter == '\r') {
                if (caracter == '\r') {
                    lector.mark(1);
                    if (lector.read() != '\n') {
                        lector.reset();
                    }
                }
                campos.add(campo.toString());
                filas.add(campos);
                campos = new ArrayList<>();
                campo.setLength(0);
                comillasCerradas = false;
            } else if (caracter == '"' && campo.length() == 0 && !comillasCerradas) {
                entreComillas = true;
            } else if (caracter == '"' || comillasCerradas) {
                throw new IOException("Comillas incorrectas en el archivo CSV.");
            } else {
                campo.append(caracter);
            }
        }

        if (entreComillas) {
            throw new IOException("Hay comillas sin cerrar en el archivo CSV.");
        }
        // Añadimos la última fila aunque el archivo no termine con salto de línea.
        if (!campos.isEmpty() || campo.length() > 0 || comillasCerradas) {
            campos.add(campo.toString());
            filas.add(campos);
        }
        // Algunos programas añaden una marca UTF-8 al comienzo del archivo.
        if (!filas.isEmpty() && !filas.get(0).isEmpty()) {
            String primero = filas.get(0).get(0);
            if (primero.startsWith("\uFEFF")) {
                filas.get(0).set(0, primero.substring(1));
            }
        }
        return filas;
    }

    /** Datos validados del CSV, todavía sin modificar la base de datos. */
    public static final class RegistroCsv {
        private final LocalDateTime fechaHora;
        private final String tipoEvento;
        private final String descripcion;
        private final String estadoRiego;
        private final String nombrePlanta;

        private RegistroCsv(LocalDateTime fechaHora, String tipoEvento, String descripcion,
                            String estadoRiego, String nombrePlanta) {
            this.fechaHora = fechaHora;
            this.tipoEvento = tipoEvento;
            this.descripcion = descripcion;
            this.estadoRiego = estadoRiego;
            this.nombrePlanta = nombrePlanta;
        }

        public LocalDateTime obtenerFechaHora() { return fechaHora; }
        public String obtenerTipoEvento() { return tipoEvento; }
        public String obtenerDescripcion() { return descripcion; }
        public String obtenerEstadoRiego() { return estadoRiego; }
        public String obtenerNombrePlanta() { return nombrePlanta; }
    }
}
