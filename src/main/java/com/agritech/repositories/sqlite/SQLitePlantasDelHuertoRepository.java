package com.agritech.repositories.sqlite;

import com.agritech.models.Planta;

import java.sql.SQLException;
import java.util.List;

/** Aplica el huerto activo al catálogo que utilizan las pantallas de plantas y riego. */
public final class SQLitePlantasDelHuertoRepository extends SQLitePlantasRepository {
    private final int idHuerto;

    public SQLitePlantasDelHuertoRepository(int idHuerto) {
        this.idHuerto = idHuerto;
    }

    @Override
    public List<Planta> obtenerTodas() throws SQLException {
        return obtenerPorHuerto(idHuerto);
    }

    @Override
    public Planta crear(Planta planta) throws SQLException {
        return super.crear(new Planta(planta.obtenerId(), planta.obtenerNombre(), planta.obtenerUmbral(),
                idHuerto, planta.obtenerAreaM2(), planta.obtenerEspecie(),
                planta.obtenerUbicacionZona(), planta.obtenerFechaAlta()));
    }
}
