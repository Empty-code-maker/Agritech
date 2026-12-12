
package com.agritech.models;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

/**
 * Agrupa los datos necesarios para generar
 * el informe de un huerto.
 */
public class InformeHuerto {

    private final Huerto huerto;
    private final List<Planta> plantas;
    private final List<Medida> medidas;
    private final LocalDate fechaInicial;
    private final LocalDate fechaFinal;

    public InformeHuerto(
            Huerto huerto,
            List<Planta> plantas,
            List<Medida> medidas,
            LocalDate fechaInicial,
            LocalDate fechaFinal) {

        this.huerto = huerto;
        this.plantas = new ArrayList<>(plantas);
        this.medidas = new ArrayList<>(medidas);
        this.fechaInicial = fechaInicial;
        this.fechaFinal = fechaFinal;
    }

    public Huerto obtenerHuerto() {
        return huerto;
    }

    public List<Planta> obtenerPlantas() {
        return plantas;
    }

    public List<Medida> obtenerMedidas() {
        return medidas;
    }

    public LocalDate obtenerFechaInicial() {
        return fechaInicial;
    }

    public LocalDate obtenerFechaFinal() {
        return fechaFinal;
    }
}
