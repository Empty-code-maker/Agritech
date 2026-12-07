package com.agritech.utils;

import com.agritech.repositories.sqlite.ConexionSQLite;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

/** Crea el esquema de trabajo de los huertos sin insertar datos de demostración. */
public final class BaseDatosHuertos {
    private BaseDatosHuertos() {
    }

    public static void inicializar() throws IOException, SQLException {
        InputStream recurso = BaseDatosHuertos.class.getResourceAsStream("/sql/huertos.sql");
        if (recurso == null) {
            throw new IOException("No se encontró el esquema SQL de los huertos.");
        }

        String esquema;
        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(recurso, StandardCharsets.UTF_8))) {
            esquema = lector.lines().collect(Collectors.joining("\n"));
        }

        try (Connection conexion = ConexionSQLite.obtenerConexion();
             Statement sentencia = conexion.createStatement()) {
            conexion.setAutoCommit(false);
            try {
                for (String sql : esquema.split(";")) {
                    if (!sql.trim().isEmpty()) {
                        sentencia.execute(sql);
                    }
                }
                asegurarFechaAltaUsuario(conexion);
                conexion.commit();
            } catch (SQLException error) {
                try {
                    conexion.rollback();
                } catch (SQLException errorRollback) {
                    error.addSuppressed(errorRollback);
                }
                throw error;
            }
        }
    }

    /** Migra bases creadas antes de que usuario guardara su fecha de alta. */
    private static void asegurarFechaAltaUsuario(Connection conexion) throws SQLException {
        boolean existe = false;
        try (Statement consulta = conexion.createStatement();
             ResultSet columnas = consulta.executeQuery("PRAGMA table_info(usuario)")) {
            while (columnas.next()) {
                if ("fecha_alta".equalsIgnoreCase(columnas.getString("name"))) {
                    existe = true;
                    break;
                }
            }
        }
        if (!existe) {
            String fechaAnterior = LocalDateTime.now().toString();
            try (Statement cambio = conexion.createStatement()) {
                cambio.execute("ALTER TABLE usuario ADD COLUMN fecha_alta TEXT NOT NULL DEFAULT '"
                        + fechaAnterior + "'");
            }
        }
    }
}
