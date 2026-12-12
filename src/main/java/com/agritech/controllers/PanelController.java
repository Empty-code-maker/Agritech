package com.agritech.controllers;

import com.agritech.models.Huerto;
import com.agritech.services.AlertasService;
import com.agritech.services.MedidasService;
import com.agritech.services.PlantasService;
import com.agritech.services.RiegoService;
import com.agritech.services.FavoritosService;
import com.agritech.services.HistorialService;
import com.agritech.repositories.sqlite.SQLiteHistorialRepository;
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
    private final FavoritosService favoritos = new FavoritosService();
    private MonitorizacionController controladorMonitorizacion;
    private List<Huerto> huertosDisponibles;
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
    @FXML private javafx.scene.control.CheckBox huertoFavorito;
    @FXML private javafx.scene.layout.VBox resumenFavoritos;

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
        huertosDisponibles = huertos;
        dashboard = cargarVista("dashboard", this);
        controladorMonitorizacion = new MonitorizacionController();
        monitorizacion = cargarVista("monitorizacion", controladorMonitorizacion);
        controladorMonitorizacion.configurar(huerto, huertos);
        historial = cargarVista("historial", controladorHistorial);
        controladorHistorial.configurar(huertos, huerto,
                new HistorialService(new SQLiteHistorialRepository()));

        Parent riego = cargarVista("riego", controladorRiego);
        PlantaController controladorPlantas = new PlantaController(servicioPlantas,
                controladorRiego::refrescarPlantas);
        Parent plantas = cargarVista("plantas", controladorPlantas);
        etiquetaUsuario.setText("Hola, " + nombre);
        nombreHuerto.setText(huerto.obtenerNombre());
        detallesHuerto.setText(String.format("%s · %s · %s m²", huerto.obtenerUbicacion(),
                huerto.obtenerTipoUbicacion(), huerto.obtenerAreaTotalM2()));
        inicializarSelector(huertos);
        inicializarFavoritos();
        pestanaRiego.setContent(riego);
        pestanaPlantas.setContent(plantas);
        pestanasHuerto.getSelectionModel().select(pestanaPlantas);
        controladorPlantas.inicializarPantalla();
        controladorRiego.vincularResumen(cantidadPlantas, estadoRiego);
        controladorRiego.vincularMonitorizacion(controladorMonitorizacion);
        mostrarDashboard();
    }

    private void inicializarFavoritos() {
        try {
            huertoFavorito.setSelected(favoritos.huertoFavorito(
                    huerto.obtenerIdUsuario(), huerto.obtenerId()));
            huertoFavorito.setOnAction(e -> {
                try {
                    favoritos.marcarHuerto(
                            huerto.obtenerIdUsuario(), huerto.obtenerId(), huertoFavorito.isSelected());
                    actualizarResumenFavoritos();
                } catch (SQLException excepcion) {
                    mostrarErrorFavoritos(excepcion);
                }
            });
            actualizarResumenFavoritos();
        } catch (SQLException excepcion) {
            mostrarErrorFavoritos(excepcion);
        }
    }

    private void actualizarResumenFavoritos() {
        resumenFavoritos.getChildren().clear();
        Label tituloHuertos = new Label("Huertos favoritos");
        tituloHuertos.getStyleClass().add("titulo-tarjeta-huerto");
        resumenFavoritos.getChildren().add(tituloHuertos);

        for (Huerto huertoFavorito : huertosDisponibles) {
            try {
                if (favoritos.huertoFavorito(
                        huerto.obtenerIdUsuario(), huertoFavorito.obtenerId())) {
                    javafx.scene.control.Button boton = new javafx.scene.control.Button(
                            huertoFavorito.obtenerNombre());
                    boton.setOnAction(evento -> alAbrirHuerto.accept(huertoFavorito));
                    resumenFavoritos.getChildren().add(boton);
                }
            } catch (SQLException excepcion) {
                mostrarErrorFavoritos(excepcion);
            }
        }

        try {
            Label tituloGraficas = new Label("Gráficas favoritas de este huerto");
            tituloGraficas.getStyleClass().add("titulo-tarjeta-huerto");
            resumenFavoritos.getChildren().add(tituloGraficas);

            for (String nombreGrafica : favoritos.graficasFavoritas(
                    huerto.obtenerIdUsuario(), huerto.obtenerId())) {
                resumenFavoritos.getChildren().add(new Label(nombreGrafica));

                if (controladorMonitorizacion != null) {
                    resumenFavoritos.getChildren().add(
                            controladorMonitorizacion.crearGraficaFavorita(
                                    huerto.obtenerId(), nombreGrafica));
                }
            }
        } catch (SQLException excepcion) {
            mostrarErrorFavoritos(excepcion);
        }
    }

    private void mostrarErrorFavoritos(Exception excepcion) {
        new Alert(Alert.AlertType.ERROR,
                "No se pudieron guardar los favoritos: " + excepcion.getMessage()).show();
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
        controladorHistorial.refrescar();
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

    public Huerto obtenerHuerto() {
        return huerto;
    }

    public PlantasService obtenerServicioPlantas() {
        return servicioPlantas;
    }

    public MedidasService obtenerServicioMedidas() {
        return servicioMedidas;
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
