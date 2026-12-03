package com.agritech.services;

import com.agritech.repositories.sqlite.ConexionSQLite;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

/** Persiste los huertos y las gráficas favoritas de cada usuario. */
public final class FavoritosService {

    public boolean huertoFavorito(int idUsuario, int idHuerto) throws SQLException {
        String consulta = "SELECT 1 FROM favorito_huerto "
                + "WHERE usuario_id = ? AND huerto_id = ?";
        return existe(consulta, idUsuario, idHuerto);
    }

    public void marcarHuerto(int idUsuario, int idHuerto, boolean favorito) throws SQLException {
        actualizar("favorito_huerto", idUsuario, idHuerto, null, favorito);
    }

    public Set<String> graficasFavoritas(int idUsuario, int idHuerto) throws SQLException {
        String consulta = "SELECT grafica FROM favorito_grafica "
                + "WHERE usuario_id = ? AND huerto_id = ?";
        Set<String> resultado = new HashSet<>();

        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, idUsuario);
            sentencia.setInt(2, idHuerto);

            try (ResultSet filas = sentencia.executeQuery()) {
                while (filas.next()) {
                    resultado.add(filas.getString("grafica"));
                }
            }
        }

        return resultado;
    }

    public void marcarGrafica(int idUsuario, int idHuerto, String grafica,
                              boolean favorita) throws SQLException {
        actualizar("favorito_grafica", idUsuario, idHuerto, grafica, favorita);
    }

    private boolean existe(String consulta, int idUsuario, int idHuerto) throws SQLException {
        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, idUsuario);
            sentencia.setInt(2, idHuerto);

            try (ResultSet filas = sentencia.executeQuery()) {
                return filas.next();
            }
        }
    }

    private void actualizar(String tabla, int idUsuario, int idHuerto,
                            String grafica, boolean favorito) throws SQLException {
        String consulta = crearConsultaActualizacion(tabla, grafica, favorito);

        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, idUsuario);
            sentencia.setInt(2, idHuerto);

            if (grafica != null) {
                sentencia.setString(3, grafica);
            }

            sentencia.executeUpdate();
        }
    }

    private String crearConsultaActualizacion(String tabla, String grafica, boolean favorito) {
        if ("favorito_huerto".equals(tabla)) {
            return favorito
                    ? "INSERT OR IGNORE INTO favorito_huerto (usuario_id, huerto_id) VALUES (?, ?)"
                    : "DELETE FROM favorito_huerto WHERE usuario_id = ? AND huerto_id = ?";
        }

        if (favorito) {
            return "INSERT OR IGNORE INTO favorito_grafica "
                    + "(usuario_id, huerto_id, grafica) VALUES (?, ?, ?)";
        }

        return "DELETE FROM favorito_grafica "
                + "WHERE usuario_id = ? AND huerto_id = ? AND grafica = ?";
    }
}
