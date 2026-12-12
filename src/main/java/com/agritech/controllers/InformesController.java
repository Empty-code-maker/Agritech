
package com.agritech.controllers;

import com.agritech.models.Huerto;
import com.agritech.models.InformeHuerto;
import com.agritech.models.Planta;
import com.agritech.models.Medida;

import com.agritech.services.InformesService;
import com.agritech.services.MedidasService;
import com.agritech.services.PlantasService;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gestiona la generación de documentos PDF.
 */
public class InformesController {

    private final Runnable alVolver;
    private final Huerto huerto;
    private final PlantasService servicioPlantas;
    private final MedidasService servicioMedidas;

    @FXML
    private VBox vistaInformes;

    @FXML
    private Label etiquetaHuerto;

    @FXML
    private DatePicker fechaInicial;

    @FXML
    private DatePicker fechaFinal;

    public InformesController(
            Huerto huerto,
            PlantasService servicioPlantas,
            MedidasService servicioMedidas,
            Runnable alVolver) {

        this.huerto = huerto;
        this.servicioPlantas = servicioPlantas;
        this.servicioMedidas = servicioMedidas;
        this.alVolver = alVolver;
    }

    @FXML
    private void generarPdf() {

        LocalDate inicio = fechaInicial.getValue();
        LocalDate fin = fechaFinal.getValue();

        if (inicio == null || fin == null) {
            mostrarMensaje(
                    Alert.AlertType.WARNING,
                    "Debes seleccionar una fecha inicial y una fecha final."
            );
            return;
        }

        if (inicio.isAfter(fin)) {
            mostrarMensaje(
                    Alert.AlertType.WARNING,
                    "La fecha inicial no puede ser posterior a la fecha final."
            );
            return;
        }

        FileChooser selector = new FileChooser();
        selector.setTitle("Guardar informe PDF");
        selector.setInitialFileName("Informe_AgriTech.pdf");
        selector.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivos PDF", "*.pdf"));

        File archivo = selector.showSaveDialog(
                vistaInformes.getScene().getWindow());

        if (archivo == null) {
            return;
        }

        try {

            // 1. Recuperar todas las plantas del huerto actual.
            List<Planta> plantas =
                    servicioPlantas.obtenerPorHuerto(huerto.obtenerId());

            // 2. Recuperar todas las mediciones del huerto actual.
            List<Medida> medidas =
                    servicioMedidas.listarPorHuerto(huerto.obtenerId());

            // 3. Establecer los límites del periodo seleccionado.
            LocalDateTime inicioPeriodo = inicio.atStartOfDay();
            LocalDateTime finPeriodo = fin.plusDays(1).atStartOfDay();

            // 4. Filtrar las mediciones por fecha.
            List<Medida> medidasFiltradas = medidas.stream()
                    .filter(medida ->
                            !medida.obtenerFechaHora().isBefore(inicioPeriodo)
                                    && medida.obtenerFechaHora().isBefore(finPeriodo))
                    .collect(Collectors.toList());

            // 5. Agrupar los datos del informe.
            InformeHuerto informe = new InformeHuerto(
                    huerto,
                    plantas,
                    medidasFiltradas,
                    inicio,
                    fin
            );

            // 6. Generar el documento PDF.
            InformesService servicioInformes = new InformesService();
            servicioInformes.generar(informe, archivo);

            // 7. Confirmar la generación.
            mostrarMensaje(
                    Alert.AlertType.INFORMATION,
                    "Informe PDF generado correctamente.\n"
                            + "Plantas: " + informe.obtenerPlantas().size()
                            + "\nMediciones: " + informe.obtenerMedidas().size()
                            + "\nArchivo: " + archivo.getAbsolutePath()
            );

        } catch (SQLException excepcion) {

            mostrarMensaje(
                    Alert.AlertType.ERROR,
                    "No se pudieron recuperar los datos del huerto: "
                            + excepcion.getMessage()
            );

        } catch (IOException excepcion) {

            mostrarMensaje(
                    Alert.AlertType.ERROR,
                    "Error al generar el PDF: "
                            + excepcion.getMessage()
            );
        }
    }

    @FXML
    private void volverInicio() {
        alVolver.run();
    }

    private void mostrarMensaje(Alert.AlertType tipo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.initOwner(vistaInformes.getScene().getWindow());
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    @FXML
    private void initialize() {
        etiquetaHuerto.setText("Informe de " + huerto.obtenerNombre());
    }
}
