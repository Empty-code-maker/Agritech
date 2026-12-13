package com.agritech.repositories;

import com.agritech.models.HistorialEvento;
import com.agritech.services.HistorialCsvService.RegistroCsv;

import java.sql.SQLException;
import java.util.List;

/** Consulta e importa eventos del historial de un huerto. */
public interface HistorialRepository {
    List<HistorialEvento> listarPorHuerto(int idHuerto) throws SQLException;
    /** Guarda los eventos nuevos y devuelve cuántos se han insertado. */
    int importarEventos(int idHuerto, List<RegistroCsv> registros) throws SQLException;
}