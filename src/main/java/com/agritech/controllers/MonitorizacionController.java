package com.agritech.controllers;

import com.agritech.models.Planta;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

/** Muestra las lecturas y los avisos producidos por la simulación del huerto activo. */
public final class MonitorizacionController {
    @FXML private ComboBox<Planta> plantaMonitorizada;
    @FXML private Label humedadMonitorizada;
    @FXML private Label umbralMonitorizado;
    @FXML private Label avisoMonitorizado;

    public void vincular(ComboBox<Planta> plantas, Label umbral, Label humedad,
                         Label aviso, ObservableBooleanValue mostrarAviso) {
        plantaMonitorizada.setItems(plantas.getItems());
        plantaMonitorizada.valueProperty().bindBidirectional(plantas.valueProperty());
        plantaMonitorizada.disableProperty().bind(Bindings.isEmpty(plantas.getItems()));
        humedadMonitorizada.textProperty().bind(humedad.textProperty());
        umbralMonitorizado.textProperty().bind(umbral.textProperty());
        avisoMonitorizado.textProperty().bind(aviso.textProperty());
        avisoMonitorizado.visibleProperty().bind(mostrarAviso);
        avisoMonitorizado.managedProperty().bind(mostrarAviso);
    }
}
