package com.agritech.repositories.sqlite;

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
