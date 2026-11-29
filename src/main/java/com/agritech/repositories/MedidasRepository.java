package com.agritech.repositories;

import com.agritech.models.Medida;

import java.sql.SQLException;
import java.util.List;

/** Define la persistencia de lecturas simuladas. */
public interface MedidasRepository {

    Medida guardar(Medida medida) throws SQLException;

    List<Medida> listarPorHuerto(int idHuerto) throws SQLException;
}
