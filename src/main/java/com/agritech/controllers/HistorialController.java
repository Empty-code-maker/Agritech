package com.agritech.controllers;

import com.agritech.models.Medida;
import com.agritech.models.Huerto;
import com.agritech.models.Planta;
import com.agritech.repositories.sqlite.SQLitePlantasDelHuertoRepository;
import com.agritech.services.MedidasService;
import com.agritech.services.PlantasService;
import javafx.beans.property.ReadOnlyDoubleWrapper;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Presenta las mediciones guardadas para las plantas del huerto activo. */
public final class HistorialController {
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private final Map<Integer, String> nombresPlantas = new HashMap<>();

    @FXML private TableView<Medida> tablaMedidas;
    @FXML private TableColumn<Medida, LocalDateTime> columnaFecha;
    @FXML private TableColumn<Medida, String> columnaPlanta;
    @FXML private TableColumn<Medida, Number> columnaHumedad;
    @FXML private Label mensajeSinLecturas;
    @FXML private ComboBox<Huerto> selectorHuerto;
    private MedidasService servicioMedidas;

    @FXML
    private void initialize() {
        tablaMedidas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        columnaFecha.setCellValueFactory(fila -> new ReadOnlyObjectWrapper<>(
                fila.getValue().obtenerFechaHora()));
        columnaFecha.setCellFactory(columna -> new TableCell<Medida, LocalDateTime>() {
            @Override
            protected void updateItem(LocalDateTime fecha, boolean vacia) {
                super.updateItem(fecha, vacia);
                setText(vacia || fecha == null ? null : FORMATO_FECHA.format(fecha));
            }
        });
        columnaPlanta.setCellValueFactory(fila -> new ReadOnlyStringWrapper(
                nombresPlantas.getOrDefault(fila.getValue().obtenerIdPlanta(), "—")));
        columnaHumedad.setCellValueFactory(fila -> new ReadOnlyDoubleWrapper(
                fila.getValue().obtenerHumedadSuelo()));
        columnaHumedad.setCellFactory(columna -> new TableCell<Medida, Number>() {
            @Override
            protected void updateItem(Number humedad, boolean vacia) {
                super.updateItem(humedad, vacia);
                setText(vacia || humedad == null ? null : String.format("%.1f %%", humedad.doubleValue()));
            }
        });
    }

    public void configurar(List<Huerto> huertos, Huerto actual, MedidasService medidas) {
        servicioMedidas = medidas;
        selectorHuerto.getItems().setAll(huertos);
        selectorHuerto.getSelectionModel().select(actual);
        selectorHuerto.setOnAction(evento -> cargarSeleccionado());
        cargarSeleccionado();
    }

    private void cargarSeleccionado() {
        Huerto huerto = selectorHuerto.getValue();
        if (huerto == null || servicioMedidas == null) {
            return;
        }

        try {
            List<Medida> lecturas = servicioMedidas.listarPorHuerto(huerto.obtenerId());
            List<Planta> plantas = new PlantasService(
                    new SQLitePlantasDelHuertoRepository(huerto.obtenerId())).obtenerPlantas();
            mostrarLecturas(lecturas, plantas);
        } catch (Exception excepcion) {
            mostrarError();
        }
    }

    public void mostrarLecturas(List<Medida> lecturas, List<Planta> plantas) {
        nombresPlantas.clear();
        for (Planta planta : plantas) {
            nombresPlantas.put(planta.obtenerId(), planta.obtenerNombre());
        }
        mensajeSinLecturas.setText("Todavía no hay lecturas en este huerto.");
        tablaMedidas.getItems().setAll(lecturas);
        tablaMedidas.sort();
    }

    public void mostrarError() {
        tablaMedidas.getItems().clear();
        mensajeSinLecturas.setText("No se pudo cargar el histórico.");
    }
}
