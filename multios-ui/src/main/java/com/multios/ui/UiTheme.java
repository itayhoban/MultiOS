package com.multios.ui;

import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.stage.Window;

import java.util.Objects;

/**
 * Loads the shared dashboard stylesheet onto scenes and dialogs.
 */
final class UiTheme {

    static final String STYLESHEET = "/styles.css";

    private UiTheme() {
    }

    static String stylesheetUrl() {
        var resource = UiTheme.class.getResource(STYLESHEET);
        return Objects.requireNonNull(resource, "styles.css missing from application resources").toExternalForm();
    }

    static void apply(Scene scene) {
        String url = stylesheetUrl();
        if (!scene.getStylesheets().contains(url)) {
            scene.getStylesheets().add(url);
        }
    }

    static void apply(Dialog<?> dialog, Window owner) {
        dialog.getDialogPane().getStyleClass().add("multios-dialog");
        if (owner != null && owner.getScene() != null && !owner.getScene().getStylesheets().isEmpty()) {
            dialog.getDialogPane().getStylesheets().setAll(owner.getScene().getStylesheets());
            return;
        }
        String url = stylesheetUrl();
        if (!dialog.getDialogPane().getStylesheets().contains(url)) {
            dialog.getDialogPane().getStylesheets().add(url);
        }
    }
}
