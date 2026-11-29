package com.agritech.controllers;

import com.agritech.models.Huerto;
import com.agritech.services.GestionHuertosLocales;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;

/** Muestra los huertos guardados y los formularios de alta y cambio de nombre. */
public final class HuertosController {
    private final GestionHuertosLocales gestionHuertos;
    private final Consumer<Huerto> alAbrir;
    private final Runnable alSalir;

    @FXML private BorderPane vistaHuertos;
    @FXML private Label etiquetaUsuario;
    @FXML private VBox listaHuertos;

    public HuertosController(GestionHuertosLocales gestionHuertos, Consumer<Huerto> alAbrir, Runnable alSalir) {
        this.gestionHuertos = gestionHuertos;
        this.alAbrir = alAbrir;
        this.alSalir = alSalir;
    }

    public void inicializarPantalla(String nombre, List<Huerto> huertos) {
        etiquetaUsuario.setText("Hola, " + nombre);
        mostrarHuertos(huertos);
    }

    private void mostrarHuertos(List<Huerto> huertos) {
        listaHuertos.getChildren().clear();
        if (huertos.isEmpty()) {
            Button inicial = new Button("Huerto 1");
            inicial.setId("configurarHuertoInicial");
            inicial.getStyleClass().add("nombre-huerto");
            inicial.setOnAction(evento -> mostrarAlta("Huerto 1", true));
            listaHuertos.getChildren().add(tarjeta(new VBox(4, inicial, new Label("Configurar primer huerto"))));
            return;
        }
        for (Huerto huerto : huertos) {
            Button abrir = new Button(huerto.obtenerNombre());
            abrir.getStyleClass().add("nombre-huerto");
            abrir.setMaxWidth(Double.MAX_VALUE);
            abrir.setOnAction(evento -> alAbrir.accept(huerto));
            Label detalles = new Label(String.format("%s · %s · %s m²", huerto.obtenerUbicacion(),
                    huerto.obtenerTipoUbicacion(), huerto.obtenerAreaTotalM2()));
            detalles.setWrapText(true);
            VBox datos = new VBox(4, abrir, detalles);
            datos.setMinWidth(0);
            HBox.setHgrow(datos, Priority.ALWAYS);
            Button editar = new Button("Editar nombre");
            editar.setAccessibleText("Editar nombre de " + huerto.obtenerNombre());
            editar.getStyleClass().add("boton-secundario");
            editar.setOnAction(evento -> mostrarEdicion(huerto));
            listaHuertos.getChildren().add(tarjeta(datos, editar));
        }
    }

    private HBox tarjeta(javafx.scene.Node... contenido) {
        HBox tarjeta = new HBox(16, contenido);
        tarjeta.setAlignment(Pos.CENTER_LEFT);
        tarjeta.getStyleClass().add("tarjeta-huerto");
        return tarjeta;
    }

    @FXML
    private void anadirHuerto() {
        mostrarAlta("", false);
    }

    private void mostrarAlta(String nombreInicial, boolean abrirAlGuardar) {
        TextField nombre = new TextField(nombreInicial);
        nombre.setId("nombreHuerto");
        TextField ubicacion = new TextField();
        ubicacion.setId("ubicacionHuerto");
        TextField tipoUbicacion = new TextField();
        tipoUbicacion.setId("tipoUbicacionHuerto");
        TextField superficie = new TextField();
        superficie.setId("superficieHuerto");

        GridPane campos = new GridPane();
        campos.setHgap(12);
        campos.setVgap(10);
        agregarCampo(campos, 0, "Nombre", nombre);
        agregarCampo(campos, 1, "Ubicación", ubicacion);
        agregarCampo(campos, 2, "Tipo de ubicación", tipoUbicacion);
        agregarCampo(campos, 3, "Superficie (m²)", superficie);

        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        Dialog<Huerto> dialogo = dialogo(abrirAlGuardar ? "Configurar Huerto 1" : "Añadir nuevo huerto", guardar);
        Label error = etiquetaError();
        dialogo.getDialogPane().setContent(new VBox(12, campos, error));
        dialogo.getDialogPane().lookupButton(guardar).addEventFilter(ActionEvent.ACTION, evento -> {
            try {
                double area = Double.parseDouble(superficie.getText().trim().replace(',', '.'));
                dialogo.setResult(gestionHuertos.crear(nombre.getText(), ubicacion.getText(), tipoUbicacion.getText(), area));
                dialogo.close();
            } catch (NumberFormatException excepcion) {
                error.setText("Escribe una superficie válida en m².");
            } catch (IllegalArgumentException excepcion) {
                error.setText(excepcion.getMessage());
            } catch (SQLException excepcion) {
                error.setText("No se pudo guardar el huerto. " + excepcion.getMessage());
            }
            evento.consume();
        });
        dialogo.showAndWait().ifPresent(huerto -> {
            actualizarLista();
            if (abrirAlGuardar) {
                alAbrir.accept(huerto);
            }
        });
    }

    private void mostrarEdicion(Huerto huerto) {
        TextField nombre = new TextField(huerto.obtenerNombre());
        nombre.setId("nombreHuerto");
        nombre.setAccessibleText("Nombre");
        ButtonType guardar = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        Dialog<Boolean> dialogo = dialogo("Editar nombre", guardar);
        Label error = etiquetaError();
        dialogo.getDialogPane().setContent(new VBox(12, new Label("Nombre"), nombre, error));
        dialogo.getDialogPane().lookupButton(guardar).addEventFilter(ActionEvent.ACTION, evento -> {
            try {
                gestionHuertos.renombrar(huerto.obtenerId(), nombre.getText());
                dialogo.setResult(true);
                dialogo.close();
            } catch (IllegalArgumentException excepcion) {
                error.setText(excepcion.getMessage());
            } catch (SQLException excepcion) {
                error.setText("No se pudo guardar el nombre. " + excepcion.getMessage());
            }
            evento.consume();
        });
        dialogo.showAndWait().ifPresent(guardado -> actualizarLista());
    }

    private <T> Dialog<T> dialogo(String titulo, ButtonType guardar) {
        Dialog<T> dialogo = new Dialog<>();
        dialogo.initOwner(vistaHuertos.getScene().getWindow());
        dialogo.setTitle(titulo);
        dialogo.getDialogPane().getButtonTypes().addAll(guardar, ButtonType.CANCEL);
        dialogo.setResultConverter(boton -> null);
        dialogo.getDialogPane().getStylesheets().setAll(vistaHuertos.getStylesheets());
        return dialogo;
    }

    private void agregarCampo(GridPane campos, int fila, String titulo, TextField campo) {
        Label etiqueta = new Label(titulo);
        etiqueta.setLabelFor(campo);
        GridPane.setHgrow(campo, Priority.ALWAYS);
        campos.addRow(fila, etiqueta, campo);
    }

    private Label etiquetaError() {
        Label error = new Label();
        error.setWrapText(true);
        error.getStyleClass().add("error-acceso");
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        return error;
    }

    private void actualizarLista() {
        try {
            mostrarHuertos(gestionHuertos.listar());
        } catch (SQLException excepcion) {
            Alert alerta = new Alert(Alert.AlertType.ERROR, excepcion.getMessage());
            alerta.initOwner(vistaHuertos.getScene().getWindow());
            alerta.setHeaderText("No se pudieron cargar los huertos.");
            alerta.showAndWait();
        }
    }

    @FXML
    private void cerrarSesion() {
        alSalir.run();
    }
}
