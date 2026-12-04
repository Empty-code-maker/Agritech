package com.agritech;

import java.io.IOException;
import java.sql.SQLException;

import com.agritech.controllers.VentanaPrincipalController;
import com.agritech.repositories.sqlite.ConexionSQLite;
import com.agritech.repositories.sqlite.SQLiteAlertasRepository;
import com.agritech.repositories.sqlite.SQLiteHuertosRepository;
import com.agritech.repositories.sqlite.SQLiteMedidasRepository;
import com.agritech.repositories.sqlite.SQLiteRiegoRepository;
import com.agritech.services.AlertasService;
import com.agritech.services.GestionHuertosLocales;
import com.agritech.services.HuertosService;
import com.agritech.services.MedidasService;
import com.agritech.services.RiegoService;
import com.agritech.utils.BaseDatosHuertos;
import com.agritech.utils.DatosDemoGraficas;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import com.agritech.repositories.sqlite.SQLiteUsuarioRepository;
import com.agritech.services.AutenticacionService;

/** Inicia la portada y conecta las pantallas de la aplicación. */
public class AplicacionAgriTech extends Application {

    private VentanaPrincipalController controlador;

    @Override
    public void start(Stage escenario) throws IOException, SQLException {
        BaseDatosHuertos.inicializar();

        AutenticacionService servicioAutenticacion =
                new AutenticacionService(new SQLiteUsuarioRepository());

        controlador = new VentanaPrincipalController(
                new GestionHuertosLocales(new HuertosService(new SQLiteHuertosRepository())),
                new MedidasService(new SQLiteMedidasRepository()),
                new AlertasService(new SQLiteAlertasRepository()),
                new RiegoService(new SQLiteRiegoRepository()),
                servicioAutenticacion);

        FXMLLoader cargador = new FXMLLoader(
            AplicacionAgriTech.class.getResource("/fxml/main.fxml"));
        cargador.setController(controlador);
        Parent portada = cargador.load();

        escenario.setTitle("AgriTech");
        escenario.setMinWidth(680);
        escenario.setMinHeight(480);
        escenario.setScene(new Scene(portada, 900, 600));
        escenario.show();
    }

    @Override
    public void stop() {
        if (controlador != null) {
            controlador.cerrarSesion();
        }
    }

    public static void main(String[] argumentos) throws IOException, SQLException {
        if (argumentos.length == 1 && "--inicializar-bd".equals(argumentos[0])) {
            BaseDatosHuertos.inicializar();
            System.out.println("Base de datos SQLite inicializada en: "
                    + ConexionSQLite.obtenerArchivoBaseDatos().getAbsolutePath());
            return;
        }

        if (argumentos.length == 1 && "--cargar-datos-demo".equals(argumentos[0])) {
            BaseDatosHuertos.inicializar();
            DatosDemoGraficas.cargar();
            System.out.println("Datos de demostración cargados en: "
                    + ConexionSQLite.obtenerArchivoBaseDatos().getAbsolutePath());
            return;
        }
        launch(argumentos);
    }
}
