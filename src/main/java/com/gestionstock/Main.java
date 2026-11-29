package com.gestionstock;

import com.gestionstock.controller.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import java.util.Objects;

public class Main extends Application {
    private MainController controller;
    @Override public void start(Stage stage)throws Exception{
        FXMLLoader loader=new FXMLLoader(Main.class.getResource("/fxml/main.fxml"));
        Scene scene=new Scene(loader.load(),1180,760);
        scene.getStylesheets().add(Objects.requireNonNull(Main.class.getResource("/css/app.css")).toExternalForm());
        controller=loader.getController();stage.setTitle("GestionStock");stage.setMinWidth(900);stage.setMinHeight(640);stage.setScene(scene);stage.show();
    }
    @Override public void stop(){if(controller!=null)controller.shutdown();}
    public static void main(String[] args){launch(args);}
}
