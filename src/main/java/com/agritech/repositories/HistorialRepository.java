package com.agritech.repositories;

import com.agritech.models.HistorialEvento;

import java.sql.SQLException;
import java.util.List;

/** Consulta los eventos persistidos para un huerto. */
public interface HistorialRepository {
    List<HistorialEvento> listarPorHuerto(int idHuerto) throws SQLException;
}
