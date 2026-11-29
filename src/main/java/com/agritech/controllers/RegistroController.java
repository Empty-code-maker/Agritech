package com.agritech.controllers;

import com.agritech.services.AutenticacionService;
import com.agritech.services.ResultadoRegistro;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.util.function.Consumer;

public class RegistroController {

    private final AutenticacionService servicioAutenticacion;
    private final Runnable alCancelar;
    private final Consumer<String> alRegistrarse;

    @FXML private TextField campoNombre;
    @FXML private PasswordField campoContrasena;
    @FXML private PasswordField campoConfirmarContrasena;
    @FXML private Label etiquetaError;

    public RegistroController(AutenticacionService servicioAutenticacion,
                              Runnable alCancelar,
                              Consumer<String> alRegistrarse) {
        this.servicioAutenticacion = servicioAutenticacion;
        this.alCancelar = alCancelar;
        this.alRegistrarse = alRegistrarse;
    }

    @FXML
    private void initialize() {
        campoNombre.textProperty().addListener(
                (propiedad, anterior, actual) -> ocultarError());

        campoContrasena.textProperty().addListener(
                (propiedad, anterior, actual) -> ocultarError());

        campoConfirmarContrasena.textProperty().addListener(
                (propiedad, anterior, actual) -> ocultarError());
    }

    @FXML
    private void registrar() {
        String nombre = campoNombre.getText().trim();
        String contrasena = campoContrasena.getText();
        String confirmarContrasena = campoConfirmarContrasena.getText();

        if (nombre.isEmpty() || contrasena.isEmpty()
                || confirmarContrasena.isEmpty()) {
            mostrarError("Todos los campos son obligatorios.");
            return;
        }

        if (!contrasena.equals(confirmarContrasena)) {
            mostrarError("Las contraseñas no coinciden.");
            campoConfirmarContrasena.requestFocus();
            return;
        }

        ResultadoRegistro resultado =
                servicioAutenticacion.registrarUsuario(nombre, contrasena);

        switch (resultado) {
            case REGISTRO_CORRECTO:
                alRegistrarse.accept("Usuario creado correctamente");
                break;

            case USUARIO_EXISTENTE:
                mostrarError("El usuario ya existe.");
                campoNombre.requestFocus();
                break;

            case CAMPOS_INVALIDOS:
                mostrarError("Todos los campos son obligatorios.");
                break;
        }
    }

    @FXML
    private void cancelar() {
        alCancelar.run();
    }

    private void mostrarError(String mensaje) {
        etiquetaError.setText(mensaje);
        etiquetaError.setVisible(true);
        etiquetaError.setManaged(true);
    }

    private void ocultarError() {
        etiquetaError.setVisible(false);
        etiquetaError.setManaged(false);
    }
}