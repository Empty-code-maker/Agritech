package com.agritech.services;

import com.agritech.models.HistorialEvento;
import com.agritech.repositories.HistorialRepository;

import java.sql.SQLException;
import java.util.List;

/** Proporciona los eventos históricos del huerto seleccionado. */
public final class HistorialService {
    private final HistorialRepository repositorio;

    public HistorialService(HistorialRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<HistorialEvento> listarPorHuerto(int idHuerto) throws SQLException {
        if (idHuerto <= 0) {
            throw new IllegalArgumentException("El identificador del huerto no es válido.");
        }
        return repositorio.listarPorHuerto(idHuerto);
    }
}
