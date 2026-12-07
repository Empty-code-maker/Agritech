package com.agritech.models;

import java.time.LocalDateTime;

/** Evento persistido en el historial del huerto. */
public final class HistorialEvento {
    private final long id;
    private final Integer idHuerto;
    private final Integer idPlanta;
    private final Long idMedida;
    private final Long idAlerta;
    private final String tipoEvento;
    private final String descripcion;
    private final String estadoRiego;
    private final LocalDateTime fechaHora;
    private final String nombrePlanta;

    public HistorialEvento(long id, Integer idHuerto, Integer idPlanta,
            Long idMedida, Long idAlerta, String tipoEvento, String descripcion,
            String estadoRiego, LocalDateTime fechaHora, String nombrePlanta) {
        this.id = id;
        this.idHuerto = idHuerto;
        this.idPlanta = idPlanta;
        this.idMedida = idMedida;
        this.idAlerta = idAlerta;
        this.tipoEvento = tipoEvento;
        this.descripcion = descripcion;
        this.estadoRiego = estadoRiego;
        this.fechaHora = fechaHora;
        this.nombrePlanta = nombrePlanta;
    }

    public long obtenerId() { return id; }
    public Integer obtenerIdHuerto() { return idHuerto; }
    public Integer obtenerIdPlanta() { return idPlanta; }
    public Long obtenerIdMedida() { return idMedida; }
    public Long obtenerIdAlerta() { return idAlerta; }
    public String obtenerTipoEvento() { return tipoEvento; }
    public String obtenerDescripcion() { return descripcion; }
    public String obtenerEstadoRiego() { return estadoRiego; }
    public LocalDateTime obtenerFechaHora() { return fechaHora; }
    public String obtenerNombrePlanta() { return nombrePlanta; }
}
