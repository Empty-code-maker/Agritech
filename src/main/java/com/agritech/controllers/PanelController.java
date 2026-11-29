package com.agritech.controllers;

import com.agritech.models.Huerto;
import com.agritech.services.AlertasService;
import com.agritech.services.MedidasService;
import com.agritech.services.PlantasService;
import com.agritech.services.RiegoService;
import com.agritech.simulation.SimuladorSensor;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Consumer;

/** Ventana principal con menú lateral y las pantallas existentes del huerto. */
public class PanelController {
    private final Huerto huerto;
    private final PlantasService servicioPlantas;
    private final MedidasService servicioMedidas;
    private final RiegoController controladorRiego;
    private final Runnable alSalir;
    private final Runnable alAbrirInformes;
    private final Runnable alVolverAHuertos;
    private final Consumer<Huerto> alAbrirHuerto;
    private final HistorialController controladorHistorial = new HistorialController();
    private Parent dashboard;
    private Parent monitorizacion;
    private Parent historial;
    @FXML private MenuButton selectorHuertos;
    @FXML private Label etiquetaUsuario;
    @FXML private Label etiquetaSeccion;
    @FXML private Label nombreHuerto;
    @FXML private Label detallesHuerto;
    @FXML private Label cantidadPlantas;
    @FXML private Label estadoRiego;
    @FXML private StackPane contenidoPanel;
    @FXML private ToggleButton botonDashboard;
    @FXML private ToggleButton botonMonitorizacion;
    @FXML private ToggleButton botonHistorial;
    @FXML private ToggleButton botonMisPlantas;
    @FXML private TabPane pestanasHuerto;
    @FXML private Tab pestanaRiego;
    @FXML private Tab pestanaPlantas;

    public PanelController(Huerto huerto, PlantasService servicioPlantas,
            MedidasService servicioMedidas, AlertasService servicioAlertas,
            RiegoService servicioRiego, Runnable alSalir, Runnable alAbrirInformes,
            Runnable alVolverAHuertos, Consumer<Huerto> alAbrirHuerto) {
        this.huerto = huerto;
        this.servicioPlantas = servicioPlantas;
        this.servicioMedidas = servicioMedidas;
        this.alSalir = alSalir;
        this.alAbrirInformes = alAbrirInformes;
        this.alVolverAHuertos = alVolverAHuertos;
        this.alAbrirHuerto = alAbrirHuerto;
        controladorRiego = new RiegoController(huerto.obtenerId(), servicioRiego, servicioPlantas,
                servicioMedidas, servicioAlertas, new SimuladorSensor());
    }

    public void inicializarPantalla(String nombre, List<Huerto> huertos) throws IOException {
        dashboard = cargarVista("dashboard", this);
        MonitorizacionController controladorMonitorizacion = new MonitorizacionController();
        monitorizacion = cargarVista("monitorizacion", controladorMonitorizacion);
        historial = cargarVista("historial", controladorHistorial);

        Parent riego = cargarVista("riego", controladorRiego);
        PlantaController controladorPlantas = new PlantaController(servicioPlantas,
                controladorRiego::refrescarPlantas);
        Parent plantas = cargarVista("plantas", controladorPlantas);
        etiquetaUsuario.setText("Hola, " + nombre);
        nombreHuerto.setText(huerto.obtenerNombre());
        detallesHuerto.setText(String.format("%s · %s · %s m²", huerto.obtenerUbicacion(),
                huerto.obtenerTipoUbicacion(), huerto.obtenerAreaTotalM2()));
        inicializarSelector(huertos);
        pestanaRiego.setContent(riego);
        pestanaPlantas.setContent(plantas);
        pestanasHuerto.getSelectionModel().select(pestanaPlantas);
        controladorPlantas.inicializarPantalla();
        controladorRiego.vincularResumen(cantidadPlantas, estadoRiego);
        controladorRiego.vincularMonitorizacion(controladorMonitorizacion);
        mostrarDashboard();
    }

    private Parent cargarVista(String nombre, Object controlador) throws IOException {
        FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/" + nombre + ".fxml"));
        cargador.setController(controlador);
        return cargador.load();
    }

    private void inicializarSelector(List<Huerto> huertos) {
        selectorHuertos.setText(huerto.obtenerNombre());
        selectorHuertos.setAccessibleText("Huerto activo: " + huerto.obtenerNombre());
        for (Huerto opcion : huertos) {
            MenuItem item = new MenuItem(opcion.obtenerNombre());
            item.setOnAction(evento -> {
                if (opcion.obtenerId() != huerto.obtenerId()) {
                    alAbrirHuerto.accept(opcion);
                }
            });
            selectorHuertos.getItems().add(item);
        }
        MenuItem volver = new MenuItem("Mis huertos");
        volver.setOnAction(evento -> alVolverAHuertos.run());
        selectorHuertos.getItems().addAll(new SeparatorMenuItem(), volver);
    }

    @FXML
    private void mostrarDashboard() {
        mostrarVista("Dashboard", dashboard, botonDashboard);
    }

    @FXML
    private void mostrarMonitorizacion() {
        mostrarVista("Monitorización", monitorizacion, botonMonitorizacion);
    }

    @FXML
    private void mostrarHistorial() {
        try {
            controladorHistorial.mostrarLecturas(servicioMedidas.listarPorHuerto(huerto.obtenerId()),
                    servicioPlantas.obtenerPorHuerto(huerto.obtenerId()));
        } catch (SQLException excepcion) {
            controladorHistorial.mostrarError();
            Alert alerta = new Alert(Alert.AlertType.ERROR, excepcion.getMessage());
            alerta.initOwner(contenidoPanel.getScene().getWindow());
            alerta.setHeaderText("No se pudo cargar el histórico.");
            alerta.showAndWait();
        }
        mostrarVista("Histórico", historial, botonHistorial);
    }

    @FXML
    private void mostrarMisPlantas() {
        mostrarVista("Mis plantas", pestanasHuerto, botonMisPlantas);
    }

    private void mostrarVista(String titulo, Parent vista, ToggleButton boton) {
        etiquetaSeccion.setText(titulo);
        boton.setSelected(true);
        contenidoPanel.getChildren().setAll(vista);
    }

    public void mostrarInformes(Parent informes) {
        etiquetaSeccion.setText("Informes");
        botonDashboard.getToggleGroup().selectToggle(null);
        contenidoPanel.getChildren().setAll(informes);
    }

    public void volverDesdeInformes() {
        mostrarDashboard();
    }

    public void detenerSimulacion() {
        controladorRiego.detenerSimulacion();
    }

    public void iniciarSimulacion() {
        controladorRiego.inicializarPantalla();
    }

    @FXML
    private void cerrarSesion() {
        alSalir.run();
    }

    @FXML
    private void abrirInformes() {
        alAbrirInformes.run();
    }
}
