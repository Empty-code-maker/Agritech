package com.agritech.utils;

import com.agritech.repositories.sqlite.ConexionSQLite;
import org.mindrot.jbcrypt.BCrypt;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Collectors;

/** Carga datos reproducibles para revisar las gráficas desde la aplicación. */
public final class DatosDemoGraficas {
    private static final String USUARIO_DEMO = "__agritech_demo_local__";
    private static final String RUTA_SCRIPT = "/sql/datos_demo_graficas.sql";

    private DatosDemoGraficas() {
    }

    public static void cargar() throws IOException, SQLException {
        String script = leerScript();

        try (Connection conexion = ConexionSQLite.obtenerConexion()) {
            conexion.setAutoCommit(false);

            try {
                asegurarUsuarioDemo(conexion);
                ejecutarScript(conexion, script);
                conexion.commit();
            } catch (SQLException | RuntimeException error) {
                revertirCambios(conexion, error);
                throw error;
            }
        }
    }

    private static void ejecutarScript(Connection conexion, String script) throws SQLException {
        try (Statement sentencia = conexion.createStatement()) {
            for (String instruccion : script.split(";")) {
                if (!instruccion.trim().isEmpty()) {
                    sentencia.execute(instruccion);
                }
            }
        }
    }

    private static void revertirCambios(Connection conexion, Throwable error) {
        try {
            conexion.rollback();
        } catch (SQLException errorRollback) {
            error.addSuppressed(errorRollback);
        }
    }

    private static void asegurarUsuarioDemo(Connection conexion) throws SQLException {
        if (existeUsuarioDemo(conexion)) {
            return;
        }

        String hash = BCrypt.hashpw(UUID.randomUUID().toString(), BCrypt.gensalt());
        String insercion = "INSERT INTO usuario "
                + "(nombre_usuario, password_hash, fecha_alta) VALUES (?, ?, ?)";

        try (PreparedStatement sentencia = conexion.prepareStatement(insercion)) {
            sentencia.setString(1, USUARIO_DEMO);
            sentencia.setString(2, hash);
            sentencia.setString(3, LocalDateTime.now().toString());
            sentencia.executeUpdate();
        }
    }

    private static boolean existeUsuarioDemo(Connection conexion) throws SQLException {
        String consulta = "SELECT 1 FROM usuario WHERE nombre_usuario = ?";

        try (PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setString(1, USUARIO_DEMO);

            try (ResultSet resultado = sentencia.executeQuery()) {
                return resultado.next();
            }
        }
    }

    private static String leerScript() throws IOException {
        InputStream recurso = DatosDemoGraficas.class.getResourceAsStream(RUTA_SCRIPT);
        if (recurso == null) {
            throw new IOException("No se encontró " + RUTA_SCRIPT + ".");
        }

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(recurso, StandardCharsets.UTF_8))) {
            return lector.lines().collect(Collectors.joining("\n"));
        }
    }
}
