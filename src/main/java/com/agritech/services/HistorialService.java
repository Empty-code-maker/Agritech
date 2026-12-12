package com.agritech.services;

import com.agritech.models.HistorialEvento;
import com.agritech.repositories.HistorialRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

/** Consulta, exporta e importa el historial del huerto seleccionado. */
public final class HistorialService {
    private final HistorialRepository repositorio;
    private final HistorialCsvService servicioCsv = new HistorialCsvService();

    public HistorialService(HistorialRepository repositorio) {
        this.repositorio = repositorio;
    }

    public List<HistorialEvento> listarPorHuerto(int idHuerto) throws SQLException {
        validarIdHuerto(idHuerto);
        return repositorio.listarPorHuerto(idHuerto);
    }

    /** Exporta al CSV los eventos del huerto seleccionado. */
    public void exportarCsv(int idHuerto, Path archivo) throws SQLException, IOException {
        servicioCsv.exportar(archivo, listarPorHuerto(idHuerto));
    }

    /** Valida el archivo completo antes de guardar sus eventos y devuelve cuántos importó. */
    public int importarCsv(int idHuerto, Path archivo) throws IOException, SQLException {
        validarIdHuerto(idHuerto);
        List<HistorialCsvService.RegistroCsv> registros = servicioCsv.importar(archivo);
        return repositorio.importarEventos(idHuerto, registros);
    }

    private void validarIdHuerto(int idHuerto) {
        if (idHuerto <= 0) {
            throw new IllegalArgumentException("El identificador del huerto no es válido.");
        }
    }
}