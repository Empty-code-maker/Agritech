package com.agritech.repositories.sqlite;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Crea conexiones a la base SQLite local del proyecto. */
public final class ConexionSQLite {

    private static final String DIRECTORIO_DATOS = "datos";
    private static final String ARCHIVO_BASE_DATOS = "agritech-huertos.db";

    private ConexionSQLite() {
    }

    public static File obtenerArchivoBaseDatos() {
        return new File(new File(System.getProperty("user.dir"), DIRECTORIO_DATOS), ARCHIVO_BASE_DATOS);
    }

    public static Connection obtenerConexion() throws SQLException {
        File archivoBaseDatos = obtenerArchivoBaseDatos();
        File directorio = archivoBaseDatos.getParentFile();
        if (!directorio.isDirectory() && !directorio.mkdirs() && !directorio.isDirectory()) {
            throw new SQLException("No se pudo crear el directorio de datos: " + directorio);
        }
        Connection conexion = DriverManager.getConnection("jdbc:sqlite:" + archivoBaseDatos.getAbsolutePath());
        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute("PRAGMA foreign_keys = ON");
            return conexion;
        } catch (SQLException excepcion) {
            conexion.close();
            throw excepcion;
        }
    }
}
