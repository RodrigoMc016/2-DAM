package com.shield.utils;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/** Búsqueda global (Ctrl+K): filtra una lista de resultados y devuelve el elegido. */
public final class DialogoBusqueda {

    /** Un resultado: sección a la que salta, etiqueta visible y texto que se aplicará allí. */
    public record Resultado(String seccion, String etiqueta, String texto) {
        @Override
        public String toString() {
            return etiqueta;
        }
    }

    private DialogoBusqueda() {
    }

    public static Optional<Resultado> buscar(List<Resultado> todos) {
        ObservableList<Resultado> base = FXCollections.observableArrayList(todos);
        FilteredList<Resultado> filtrados = new FilteredList<>(base, r -> true);
        TextField campo = new TextField();
        campo.setPromptText("Busca equipos, incidencias o usuarios…");
        ListView<Resultado> lista = new ListView<>(filtrados);
        lista.setPrefHeight(300);
        campo.textProperty().addListener((obs, a, t) -> {
            String q = t == null ? "" : t.trim().toLowerCase();
            filtrados.setPredicate(r -> q.isEmpty() || r.etiqueta().toLowerCase().contains(q));
            if (!filtrados.isEmpty()) {
                lista.getSelectionModel().selectFirst();
            }
        });

        Dialog<Resultado> dialogo = new Dialog<>();
        dialogo.setTitle("Búsqueda global");
        dialogo.setHeaderText("Ir directamente a un equipo, incidencia o usuario");
        dialogo.getDialogPane().setContent(new VBox(10, campo, lista));
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogos.preparar(dialogo);
        dialogo.setResultConverter(b -> b == ButtonType.OK ? lista.getSelectionModel().getSelectedItem() : null);

        campo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN) {
                lista.requestFocus();
            } else if (e.getCode() == KeyCode.ENTER && !lista.getSelectionModel().isEmpty()) {
                dialogo.setResult(lista.getSelectionModel().getSelectedItem());
                dialogo.close();
            }
        });
        lista.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && !lista.getSelectionModel().isEmpty()) {
                dialogo.setResult(lista.getSelectionModel().getSelectedItem());
                dialogo.close();
            }
        });
        dialogo.setOnShown(e -> campo.requestFocus());
        return dialogo.showAndWait();
    }
}
