package com.agritech.services;

import com.agritech.models.Huerto;
import com.agritech.repositories.sqlite.ConexionSQLite;
import com.agritech.repositories.sqlite.SQLiteHistorialRepository;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Vincula los huertos a un propietario persistente para el acceso local de demostración. */
public final class GestionHuertosLocales {
    private static final String PROPIETARIO_LOCAL = "__agritech_demo_local__";
    private final HuertosService servicioHuertos;

    public GestionHuertosLocales(HuertosService servicioHuertos) {
        this.servicioHuertos = servicioHuertos;
    }

    public List<Huerto> listar() throws SQLException {
        int idPropietario = buscarPropietario();
        return idPropietario == 0 ? Collections.emptyList() : servicioHuertos.listarHuertos(idPropietario);
    }

    public Huerto crear(String nombre, String ubicacion, String tipoUbicacion, double area) throws SQLException {
        nombre = textoObligatorio(nombre, "Escribe un nombre para el huerto.");
        ubicacion = textoObligatorio(ubicacion, "Escribe la ubicación del huerto.");
        tipoUbicacion = textoObligatorio(tipoUbicacion, "Escribe el tipo de ubicación.");
        if (!Double.isFinite(area) || area <= 0) {
            throw new IllegalArgumentException("La superficie debe ser mayor que cero.");
        }

        int idPropietario = buscarPropietario();
        if (idPropietario == 0) {
            idPropietario = crearPropietario();
        }
        Huerto nuevo = new Huerto(0, idPropietario, nombre, ubicacion, tipoUbicacion, area,
                null, LocalDateTime.now());
        return servicioHuertos.buscarHuerto(servicioHuertos.crearHuerto(nuevo));
    }

    public void renombrar(int idHuerto, String nombre) throws SQLException {
        nombre = textoObligatorio(nombre, "Escribe un nombre para el huerto.");
        String sql = "UPDATE huerto SET nombre = ? WHERE id = ? AND usuario_id = "
                + "(SELECT id FROM usuario WHERE nombre_usuario = ?)";
        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, nombre);
            sentencia.setInt(2, idHuerto);
            sentencia.setString(3, PROPIETARIO_LOCAL);
            if (sentencia.executeUpdate() != 1) {
                throw new SQLException("No se encontró el huerto que se quiere renombrar.");
            }
            SQLiteHistorialRepository.registrar(conexion, idHuerto, null, null, null,
                    "HUERTO_ACTUALIZADO", "Nombre del huerto actualizado a: " + nombre,
                    null, LocalDateTime.now());
        }
    }

    private int buscarPropietario() throws SQLException {
        String sql = "SELECT id FROM usuario WHERE nombre_usuario = ?";
        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, PROPIETARIO_LOCAL);
            try (ResultSet resultado = sentencia.executeQuery()) {
                return resultado.next() ? resultado.getInt("id") : 0;
            }
        }
    }

    private int crearPropietario() throws SQLException {
        String hash = BCrypt.hashpw(UUID.randomUUID().toString(), BCrypt.gensalt());

        String sql = "INSERT INTO usuario (nombre_usuario, password_hash, fecha_alta) "
                + "VALUES (?, ?, ?) ON CONFLICT(nombre_usuario) DO NOTHING";

        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {

            sentencia.setString(1, PROPIETARIO_LOCAL);
            sentencia.setString(2, hash);
            sentencia.setString(3, LocalDateTime.now().toString());

            sentencia.executeUpdate();
        }

        int idPropietario = buscarPropietario();

        if (idPropietario == 0) {
            throw new SQLException("No se pudo preparar el propietario local de los huertos.");
        }

        return idPropietario;
    }

    private static String textoObligatorio(String texto, String mensaje) {
        String limpio = texto.trim();
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException(mensaje);
        }
        return limpio;
    }
}
