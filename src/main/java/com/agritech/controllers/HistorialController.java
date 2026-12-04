package com.agritech.controllers;

import com.agritech.models.Huerto;
import com.agritech.models.HistorialEvento;
import com.agritech.services.HistorialService;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Presenta los eventos de actividad guardados para el huerto seleccionado. */
public final class HistorialController {
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    @FXML private TableView<HistorialEvento> tablaHistorial;
    @FXML private TableColumn<HistorialEvento, LocalDateTime> columnaFecha;
    @FXML private TableColumn<HistorialEvento, String> columnaTipo;
    @FXML private TableColumn<HistorialEvento, String> columnaPlanta;
    @FXML private TableColumn<HistorialEvento, String> columnaDescripcion;
    @FXML private TableColumn<HistorialEvento, String> columnaEstadoRiego;
    @FXML private Label mensajeSinLecturas;
    @FXML private ComboBox<Huerto> selectorHuerto;
    private HistorialService servicioHistorial;

    @FXML
    private void initialize() {
        tablaHistorial.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        columnaFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(
                fila.getValue().obtenerFechaHora()));
        columnaFecha.setCellFactory(columna -> new TableCell<HistorialEvento, LocalDateTime>() {
            @Override
            protected void updateItem(LocalDateTime fecha, boolean vacia) {
                super.updateItem(fecha, vacia);
                setText(vacia || fecha == null ? null : FORMATO_FECHA.format(fecha));
            }
        });
        columnaTipo.setCellValueFactory(fila -> new ReadOnlyStringWrapper(
                etiquetaTipo(fila.getValue().obtenerTipoEvento())));
        columnaPlanta.setCellValueFactory(fila -> new ReadOnlyStringWrapper(
                valorOTraVez(fila.getValue().obtenerNombrePlanta(), "—")));
        columnaDescripcion.setCellValueFactory(fila -> new ReadOnlyStringWrapper(
                fila.getValue().obtenerDescripcion()));
        columnaEstadoRiego.setCellValueFactory(fila -> new ReadOnlyStringWrapper(
                valorOTraVez(fila.getValue().obtenerEstadoRiego(), "—")));
    }

    public void configurar(List<Huerto> huertos, Huerto actual, HistorialService historial) {
        servicioHistorial = historial;
        selectorHuerto.getItems().setAll(huertos);
        selectorHuerto.getSelectionModel().select(actual);
        selectorHuerto.setOnAction(evento -> cargarSeleccionado());
        cargarSeleccionado();
    }

    private void cargarSeleccionado() {
        Huerto huerto = selectorHuerto.getValue();
        if (huerto == null || servicioHistorial == null) {
            return;
        }

        try {
            mostrarEventos(servicioHistorial.listarPorHuerto(huerto.obtenerId()));
        } catch (Exception excepcion) {
            mostrarError();
        }
    }

    public void refrescar() {
        cargarSeleccionado();
    }

    private void mostrarEventos(List<HistorialEvento> eventos) {
        mensajeSinLecturas.setText("Todavía no hay actividad registrada en este huerto.");
        tablaHistorial.getItems().setAll(eventos);
        tablaHistorial.sort();
    }

    public void mostrarError() {
        tablaHistorial.getItems().clear();
        mensajeSinLecturas.setText("No se pudo cargar el histórico.");
    }

    private static String valorOTraVez(String valor, String alternativo) {
        return valor == null || valor.trim().isEmpty() ? alternativo : valor;
    }

    private static String etiquetaTipo(String tipo) {
        if (tipo == null) return "Actividad";
        switch (tipo) {
            case "MEDIDA": return "Medición";
            case "ALERTA_CREADA": return "Alerta creada";
            case "ALERTA_CERRADA": return "Alerta cerrada";
            case "PLANTA_CREADA": return "Planta añadida";
            case "PLANTA_ACTUALIZADA": return "Planta actualizada";
            case "HUERTO_CREADO": return "Huerto creado";
            case "HUERTO_ACTUALIZADO": return "Huerto actualizado";
            case "RIEGO_ACTIVADO": return "Riego activado";
            case "RIEGO_DESACTIVADO": return "Riego desactivado";
            default: return tipo.replace('_', ' ');
        }
    }
}
