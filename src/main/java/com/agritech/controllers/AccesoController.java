package com.agritech.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import com.agritech.services.AutenticacionService;
import java.util.function.Consumer;
import javafx.application.Platform;

/** Acceso provisional: acepta cualquier nombre y contraseña que no estén vacíos. */
public class AccesoController {
    private final AutenticacionService servicioAutenticacion;
    private final Consumer<String> alEntrar;
    @FXML private TextField campoNombre;
    @FXML private PasswordField campoContrasena;
    @FXML private Label etiquetaError;
    private final Runnable alAbrirRegistro;

    public AccesoController(AutenticacionService servicioAutenticacion, Consumer<String> alEntrar, Runnable alAbrirRegistro) {
        this.servicioAutenticacion = servicioAutenticacion;
        this.alEntrar = alEntrar;
        this.alAbrirRegistro = alAbrirRegistro;
    }

    @FXML
    private void initialize() {
        campoNombre.textProperty().addListener((propiedad, anterior, actual) -> ocultarError());
        campoContrasena.textProperty().addListener((propiedad, anterior, actual) -> ocultarError());
    }

    private void ocultarError() {
        etiquetaError.setVisible(false);
        etiquetaError.setManaged(false);
    }

    @FXML
    private void entrar() {
        String nombre = campoNombre.getText().trim();
        String contrasena = campoContrasena.getText();

        if (nombre.isEmpty() || contrasena.trim().isEmpty()) {
            etiquetaError.setText("Escribe un nombre y una contraseña para entrar.");
            etiquetaError.setVisible(true);
            etiquetaError.setManaged(true);

            if (nombre.isEmpty()) {
                campoNombre.requestFocus();
            } else {
                campoContrasena.requestFocus();
            }
            return;
        }

        if (servicioAutenticacion.login(nombre, contrasena)) {
            campoContrasena.clear();
            alEntrar.accept(nombre);
        } else {
            campoContrasena.clear();

            etiquetaError.setText("Usuario o contraseña incorrectos.");
            etiquetaError.setVisible(true);
            etiquetaError.setManaged(true);

            campoContrasena.requestFocus();
        }
    }

    @FXML
    private void abrirRegistro() {
        alAbrirRegistro.run();
    }

    public void limpiarContrasena() {
        campoContrasena.clear();
    }
}
