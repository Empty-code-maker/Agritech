package com.agritech.controllers;

import com.agritech.models.Huerto;
import com.agritech.models.Planta;
import com.agritech.repositories.sqlite.ConexionSQLite;
import com.agritech.services.FavoritosService;
import javafx.beans.value.ObservableBooleanValue;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.Chart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gráficas del huerto seleccionado y sus preferencias persistentes. */
public final class MonitorizacionController {
    private static final String HUMEDAD_POR_PLANTA = "Humedad por planta";
    private static final String HUMEDAD_EN_TIEMPO = "Humedad en el tiempo";
    private static final String ALERTAS_POR_PLANTA = "Alertas por planta";

    @FXML private ComboBox<Huerto> selectorHuerto;
    @FXML private VBox graficas;

    private int idUsuario;
    private final FavoritosService favoritos = new FavoritosService();
    private ComboBox<String> selectorGrafica;
    private CheckBox favorita;

    /** Mantiene compatibilidad con el panel de riego que comparte el selector de planta. */
    public void vincular(ComboBox<Planta> plantas, Label umbral, Label humedad,
                         Label aviso, ObservableBooleanValue mostrarAviso) {
        // El panel de riego conserva sus propios indicadores; aquí se muestran gráficas.
    }

    public void configurar(Huerto actual, List<Huerto> huertos) {
        idUsuario = actual.obtenerIdUsuario();

        selectorHuerto.setItems(FXCollections.observableArrayList(huertos));
        selectorHuerto.getSelectionModel().select(actual);
        selectorHuerto.setOnAction(evento -> cargar());

        selectorGrafica = new ComboBox<>(FXCollections.observableArrayList(
                HUMEDAD_POR_PLANTA,
                HUMEDAD_EN_TIEMPO,
                ALERTAS_POR_PLANTA));
        selectorGrafica.getSelectionModel().selectFirst();
        selectorGrafica.setOnAction(evento -> cargar());

        favorita = new CheckBox("Añadir esta gráfica a favoritos del dashboard");
        favorita.setOnAction(evento -> guardarFavorita());

        graficas.getChildren().addAll(
                new Label("Gráfica"),
                selectorGrafica,
                favorita);
        cargar();
    }

    private void guardarFavorita() {
        Huerto huerto = selectorHuerto.getValue();
        if (huerto == null) {
            return;
        }

        try {
            favoritos.marcarGrafica(
                    idUsuario,
                    huerto.obtenerId(),
                    selectorGrafica.getValue(),
                    favorita.isSelected());
        } catch (SQLException excepcion) {
            mostrarError(excepcion);
        }
    }

    private void cargar() {
        Huerto huerto = selectorHuerto.getValue();
        if (huerto == null) {
            return;
        }

        actualizarEstadoFavorito(huerto);
        limpiarGraficasAnteriores();

        try {
            Chart grafica = crearGrafica(huerto.obtenerId(), selectorGrafica.getValue());
            grafica.setPrefHeight(360);
            grafica.setAnimated(false);
            graficas.getChildren().add(grafica);

            if (((XYChart<?, ?>) grafica).getData().isEmpty()) {
                graficas.getChildren().add(new Label("Sin datos para esta gráfica."));
            }
        } catch (SQLException excepcion) {
            mostrarError(excepcion);
        }
    }

    private void actualizarEstadoFavorito(Huerto huerto) {
        try {
            favorita.setSelected(favoritos.graficasFavoritas(
                    idUsuario, huerto.obtenerId()).contains(selectorGrafica.getValue()));
        } catch (SQLException excepcion) {
            mostrarError(excepcion);
        }
    }

    private void limpiarGraficasAnteriores() {
        graficas.getChildren().removeIf(nodo -> nodo instanceof Chart
                || nodo instanceof Label
                && "Sin datos para esta gráfica.".equals(((Label) nodo).getText()));
    }

    private Chart crearGrafica(int idHuerto, String nombre) throws SQLException {
        if (HUMEDAD_POR_PLANTA.equals(nombre)) {
            return crearGraficaHumedadPorPlanta(idHuerto);
        }
        if (ALERTAS_POR_PLANTA.equals(nombre)) {
            return crearGraficaAlertas(idHuerto);
        }
        return crearGraficaHumedadEnTiempo(idHuerto);
    }

    private Chart crearGraficaHumedadPorPlanta(int idHuerto) throws SQLException {
        CategoryAxis ejeX = new CategoryAxis();
        ejeX.setLabel("Planta");

        NumberAxis ejeY = new NumberAxis(0, 100, 10);
        ejeY.setLabel("Humedad (%)");

        BarChart<String, Number> grafica = new BarChart<>(ejeX, ejeY);
        grafica.setTitle("Última humedad por planta");

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        String consulta = "SELECT p.nombre, m.humedad_suelo "
                + "FROM planta p "
                + "LEFT JOIN medida m ON m.id = ("
                + "SELECT id FROM medida WHERE planta_id = p.id "
                + "ORDER BY fecha_hora DESC, id DESC LIMIT 1) "
                + "WHERE p.huerto_id = ? ORDER BY p.nombre";

        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, idHuerto);

            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    if (resultados.getObject(2) != null) {
                        serie.getData().add(new XYChart.Data<>(
                                resultados.getString(1), resultados.getDouble(2)));
                    }
                }
            }
        }

        grafica.getData().add(serie);
        return grafica;
    }

    private Chart crearGraficaHumedadEnTiempo(int idHuerto) throws SQLException {
        CategoryAxis ejeX = new CategoryAxis();
        ejeX.setLabel("Fecha y hora");

        NumberAxis ejeY = new NumberAxis(0, 100, 10);
        ejeY.setLabel("Humedad (%)");

        LineChart<String, Number> grafica = new LineChart<>(ejeX, ejeY);
        grafica.setTitle("Humedad registrada en el tiempo");

        String consulta = "SELECT p.nombre, m.fecha_hora, m.humedad_suelo "
                + "FROM medida m JOIN planta p ON p.id = m.planta_id "
                + "WHERE p.huerto_id = ? ORDER BY m.fecha_hora DESC LIMIT 100";
        Map<String, XYChart.Series<String, Number>> series = new LinkedHashMap<>();

        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, idHuerto);

            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    String nombrePlanta = resultados.getString(1);
                    XYChart.Series<String, Number> serie = series.get(nombrePlanta);

                    if (serie == null) {
                        serie = new XYChart.Series<>();
                        serie.setName(nombrePlanta);
                        series.put(nombrePlanta, serie);
                    }

                    String fecha = resultados.getString(2).replace('T', ' ');
                    serie.getData().add(0, new XYChart.Data<>(fecha, resultados.getDouble(3)));
                }
            }
        }

        grafica.getData().addAll(series.values());
        return grafica;
    }

    private Chart crearGraficaAlertas(int idHuerto) throws SQLException {
        CategoryAxis ejeX = new CategoryAxis();
        ejeX.setLabel("Planta");

        NumberAxis ejeY = new NumberAxis();
        ejeY.setLabel("Alertas");

        BarChart<String, Number> grafica = new BarChart<>(ejeX, ejeY);
        grafica.setTitle("Alertas por planta");

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        String consulta = "SELECT p.nombre, COUNT(a.id) "
                + "FROM planta p LEFT JOIN alerta a ON a.planta_id = p.id "
                + "WHERE p.huerto_id = ? GROUP BY p.id ORDER BY p.nombre";

        try (Connection conexion = ConexionSQLite.obtenerConexion();
             PreparedStatement sentencia = conexion.prepareStatement(consulta)) {
            sentencia.setInt(1, idHuerto);

            try (ResultSet resultados = sentencia.executeQuery()) {
                while (resultados.next()) {
                    serie.getData().add(new XYChart.Data<>(
                            resultados.getString(1), resultados.getInt(2)));
                }
            }
        }

        grafica.getData().add(serie);
        return grafica;
    }

    public Chart crearGraficaFavorita(int idHuerto, String nombre) throws SQLException {
        Chart grafica = crearGrafica(idHuerto, nombre);
        double altura = HUMEDAD_EN_TIEMPO.equals(nombre) ? 440 : 280;
        grafica.setPrefHeight(altura);
        grafica.setMinHeight(altura);
        grafica.setAnimated(false);
        return grafica;
    }

    private void mostrarError(Exception excepcion) {
        new Alert(Alert.AlertType.ERROR,
                "No se pudieron cargar los datos: " + excepcion.getMessage()).show();
    }
}
