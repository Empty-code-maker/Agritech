package com.agritech.repositories.sqlite;

import com.agritech.services.HistorialCsvService.RegistroCsv;
import com.agritech.models.HistorialEvento;
import com.agritech.repositories.HistorialRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Lee el historial cronológico y registra eventos en la misma transacción de origen. */
public final class SQLiteHistorialRepository implements HistorialRepository {
    @Override
    public List<HistorialEvento> listarPorHuerto(int idHuerto) throws SQLException {
        String sql = "SELECT h.*, p.nombre AS nombre_planta "
                + "FROM historial h LEFT JOIN planta p ON p.id = h.planta_id "
                + "WHERE h.huerto_id = ? ORDER BY h.fecha_hora DESC, h.id DESC";
        List<HistorialEvento> eventos = new ArrayList<>();
        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, idHuerto);
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    String fechaHora = resultado.getString("fecha_hora");
                    eventos.add(new HistorialEvento(
                            resultado.getLong("id"), enteroOpcional(resultado, "huerto_id"),
                            enteroOpcional(resultado, "planta_id"), largoOpcional(resultado, "medida_id"),
                            largoOpcional(resultado, "alerta_id"), resultado.getString("tipo_evento"),
                            resultado.getString("descripcion"), resultado.getString("estado_riego"),
                            LocalDateTime.parse(fechaHora), resultado.getString("nombre_planta")));
                }
            }
        }
        return eventos;
    }
    /** Guarda los eventos nuevos en una sola transacción. */
    @Override
    public int importarEventos(int idHuerto, List<RegistroCsv> registros) throws SQLException {
        if (idHuerto <= 0 || registros == null) {
            throw new IllegalArgumentException("El huerto y los registros son obligatorios.");
        }

        try (Connection conexion = ConexionSQLite.obtenerConexion()) {
            conexion.setAutoCommit(false);

            int insertados = 0;

            // Preparamos la consulta una sola vez para todo el archivo.
            String sql = "SELECT fecha_hora FROM historial WHERE huerto_id = ? "
                    + "AND fecha_hora >= ? AND fecha_hora < ? AND planta_id IS ? "
                    + "AND tipo_evento = ? AND descripcion = ? "
                    + "AND COALESCE(estado_riego, '') = ?";

            try (PreparedStatement consulta = conexion.prepareStatement(sql)) {
                consulta.setInt(1, idHuerto);

                for (RegistroCsv registro : registros) {
                    Integer idPlanta = buscarPlantaParaImportar(
                            conexion, idHuerto, registro.obtenerNombrePlanta());

                    // Saltamos los eventos que ya están guardados.
                    if (existeEvento(consulta, registro, idPlanta)) {
                        continue;
                    }

                    String estado = registro.obtenerEstadoRiego();

                    registrar(conexion, idHuerto, idPlanta, null, null,
                            registro.obtenerTipoEvento(), registro.obtenerDescripcion(),
                            estado.isEmpty() ? null : estado, registro.obtenerFechaHora());

                    insertados++;
                }

                conexion.commit();
                return insertados;

            } catch (SQLException | RuntimeException error) {
                try {
                    conexion.rollback();
                } catch (SQLException errorAlRevertir) {
                    error.addSuppressed(errorAlRevertir);
                }
                throw error;
            }
        }
    }

    /** Comprueba si el evento ya existe con la misma fecha y datos. */
    private static boolean existeEvento(PreparedStatement consulta, RegistroCsv registro,
                                        Integer idPlanta) throws SQLException {

        LocalDateTime fecha = registro.obtenerFechaHora();

        // Buscamos en el mismo minuto y después comparamos la fecha exacta.
        LocalDateTime minuto = fecha.withSecond(0).withNano(0);

        consulta.setString(2, minuto.toString());
        consulta.setString(3, minuto.plusMinutes(1).toString());
        consulta.setObject(4, idPlanta);
        consulta.setString(5, registro.obtenerTipoEvento());
        consulta.setString(6, registro.obtenerDescripcion());
        consulta.setString(7, registro.obtenerEstadoRiego());

        try (ResultSet resultado = consulta.executeQuery()) {
            while (resultado.next()) {
                if (fecha.equals(LocalDateTime.parse(resultado.getString(1)))) {
                    return true;
                }
            }
            return false;
        }
    }

    /** Busca la planta dentro del huerto y exige que el nombre identifique una sola. */
    private static Integer buscarPlantaParaImportar(Connection conexion, int idHuerto,
                                                    String nombrePlanta) throws SQLException {
        if (nombrePlanta.isEmpty()) {
            return null;
        }

        String sql = "SELECT id FROM planta WHERE huerto_id = ? AND nombre = ? LIMIT 2";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setInt(1, idHuerto);
            sentencia.setString(2, nombrePlanta);

            try (ResultSet resultado = sentencia.executeQuery()) {
                if (!resultado.next()) {
                    throw new SQLException("No se encontró la planta «" + nombrePlanta
                            + "» en el huerto seleccionado.");
                }

                int idPlanta = resultado.getInt("id");
                if (resultado.next()) {
                    throw new SQLException("Hay varias plantas llamadas «" + nombrePlanta
                            + "» en el huerto seleccionado.");
                }
                return idPlanta;
            }
        }
    }

    /** Inserta una fila con la conexión del evento para conservar la atomicidad. */
    public static void registrar(Connection conexion, Integer idHuerto, Integer idPlanta,
            Long idMedida, Long idAlerta, String tipoEvento, String descripcion,
            String estadoRiego, LocalDateTime fechaHora) throws SQLException {
        String sql = "INSERT INTO historial (huerto_id, planta_id, medida_id, alerta_id, "
                + "tipo_evento, descripcion, estado_riego, fecha_hora) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            if (idHuerto == null) sentencia.setNull(1, java.sql.Types.INTEGER);
            else sentencia.setInt(1, idHuerto);
            if (idPlanta == null) sentencia.setNull(2, java.sql.Types.INTEGER);
            else sentencia.setInt(2, idPlanta);
            if (idMedida == null) sentencia.setNull(3, java.sql.Types.INTEGER);
            else sentencia.setLong(3, idMedida);
            if (idAlerta == null) sentencia.setNull(4, java.sql.Types.INTEGER);
            else sentencia.setLong(4, idAlerta);
            sentencia.setString(5, tipoEvento);
            sentencia.setString(6, descripcion);
            sentencia.setString(7, estadoRiego);
            sentencia.setString(8, fechaHora.toString());
            sentencia.executeUpdate();
        }
    }

    public static Integer obtenerHuertoDePlanta(Connection conexion, int idPlanta)
            throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(
                "SELECT huerto_id FROM planta WHERE id = ?")) {
            sentencia.setInt(1, idPlanta);
            try (ResultSet resultado = sentencia.executeQuery()) {
                if (!resultado.next()) return null;
                return enteroOpcional(resultado, "huerto_id");
            }
        }
    }

    private static Integer enteroOpcional(ResultSet resultado, String columna)
            throws SQLException {
        int valor = resultado.getInt(columna);
        return resultado.wasNull() ? null : valor;
    }

    private static Long largoOpcional(ResultSet resultado, String columna)
            throws SQLException {
        long valor = resultado.getLong(columna);
        return resultado.wasNull() ? null : valor;
    }
}
