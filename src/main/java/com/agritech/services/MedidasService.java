package com.agritech.services;

import com.agritech.models.Medida;
import com.agritech.repositories.MedidasRepository;

import java.sql.SQLException;
import java.util.List;

/** Valida y persiste las lecturas simuladas. */
public class MedidasService {

    private final MedidasRepository repositorioMedidas;

    public MedidasService(MedidasRepository repositorioMedidas) {
        this.repositorioMedidas = repositorioMedidas;
    }

    public List<Medida> listarPorHuerto(int idHuerto) throws SQLException {
        return repositorioMedidas.listarPorHuerto(idHuerto);
    }

    public Medida registrar(Medida medida) throws SQLException {
        if (medida.obtenerHumedadSuelo() < 0 || medida.obtenerHumedadSuelo() > 100) {
            throw new IllegalArgumentException("La humedad simulada debe estar entre 0 y 100 %.");
        }
        return repositorioMedidas.guardar(medida);
    }
}
