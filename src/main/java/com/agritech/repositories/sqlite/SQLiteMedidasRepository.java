package com.agritech.repositories.sqlite;

import com.agritech.models.Medida;
import com.agritech.repositories.MedidasRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;

/** Persiste las lecturas simuladas de humedad. */
public class SQLiteMedidasRepository implements MedidasRepository {

    @Override
    public List<Medida> listarPorHuerto(int idHuerto) throws SQLException {
        String consulta = "SELECT m.id, m.planta_id, m.humedad_suelo, m.fecha_hora "
                + "FROM medida m JOIN planta p ON p.id = m.planta_id "
                + "WHERE p.huerto_id = ? ORDER BY m.fecha_hora DESC, m.id DESC";
        List<Medida> medidas = new ArrayList<>();
        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, idHuerto);
            try (ResultSet resultado = sentencia.executeQuery()) {
                while (resultado.next()) {
                    medidas.add(new Medida(resultado.getLong("id"), resultado.getInt("planta_id"),
                            resultado.getDouble("humedad_suelo"), LocalDateTime.parse(resultado.getString("fecha_hora"))));
                }
            }
        }
        return medidas;
    }

    @Override
    public Medida guardar(Medida medida) throws SQLException {
        String insertar = "INSERT INTO medida "
                + "(planta_id, humedad_suelo, fecha_hora) VALUES (?, ?, ?)";

        try (Connection conexion = ConexionSQLite.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                long id;
                try (PreparedStatement sentencia = conexion.prepareStatement(insertar)) {
                    sentencia.setInt(1, medida.obtenerIdPlanta());
                    sentencia.setDouble(2, medida.obtenerHumedadSuelo());
                    sentencia.setString(3, medida.obtenerFechaHora().toString());
                    sentencia.executeUpdate();
                }
                try (PreparedStatement sentenciaId = conexion.prepareStatement("SELECT last_insert_rowid()");
                     java.sql.ResultSet resultadoId = sentenciaId.executeQuery()) {
                    if (!resultadoId.next()) {
                        throw new SQLException("No se pudo obtener el id de la medición.");
                    }
                    id = resultadoId.getLong(1);
                }
                Integer idHuerto = SQLiteHistorialRepository.obtenerHuertoDePlanta(
                        conexion, medida.obtenerIdPlanta());
                SQLiteHistorialRepository.registrar(conexion, idHuerto,
                        medida.obtenerIdPlanta(), id, null, "MEDIDA",
                        String.format(Locale.ROOT, "Humedad del suelo: %.1f %%",
                                medida.obtenerHumedadSuelo()), null, medida.obtenerFechaHora());
                conexion.commit();
                return new Medida(id, medida.obtenerIdPlanta(), medida.obtenerHumedadSuelo(),
                        medida.obtenerFechaHora());
            } catch (SQLException | RuntimeException error) {
                conexion.rollback();
                throw error;
            } finally {
                conexion.setAutoCommit(true);
            }
        }
    }
}
