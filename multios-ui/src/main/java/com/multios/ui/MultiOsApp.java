package com.multios.ui;

import com.multios.api.AppEntry;
import com.multios.core.AppRunStatus;
import com.multios.core.MultiOsEngine;
import com.multios.core.ProcessOutputStream;
import com.multios.core.ProcessSession;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * JavaFX desktop shell for MultiOs. All platform behavior is delegated to {@link MultiOsEngine}.
 */
public final class MultiOsApp extends Application {

    private static final String APP_VERSION = "v0.1.0";

    private MultiOsEngine engine;
    private FlowPane libraryPane;
    private ScrollPane libraryScroll;
    private StackPane emptyHost;
    private Label emptyTitle;
    private Label emptyHint;
    private Label libraryCountLabel;
    private TextArea consoleArea;
    private Label activeProcessesLabel;
    private Label vaultPathLabel;
    private String activeFilter = "ALL";
    private final Map<String, Button> filterButtons = new LinkedHashMap<>();
    private final Map<String, Label> filterCountLabels = new LinkedHashMap<>();

    @Override
    public void start(Stage primaryStage) {
        engine = new MultiOsEngine();

        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-shell");

        Image logo = loadLogo();
        root.setTop(buildTopBar(primaryStage, logo));
        root.setLeft(buildSidebar());
        root.setCenter(buildCenter());

        Scene scene = new Scene(root, 1280, 800);
        scene.setFill(Color.web("#0B0C10"));
        UiTheme.apply(scene);

        if (logo != null) {
            primaryStage.getIcons().add(logo);
        }
        primaryStage.setTitle("MULTIOS");
        primaryStage.setMinWidth(980);
        primaryStage.setMinHeight(640);
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(event -> shutdown());

        refreshLibrary();
        primaryStage.show();

        appendConsoleLine("SYSTEM", "Runtime Vault: " + engine.getRuntimeVaultDir());
        appendConsoleLine("SYSTEM", "Registered platforms: "
                + engine.listRegisteredPlatforms().stream().map(PlatformLabels::displayName).toList());
    }

    private HBox buildTopBar(Stage stage, Image logo) {
        Label title = new Label("MULTIOS");
        title.getStyleClass().add("app-title");

        Label version = new Label(APP_VERSION);
        version.getStyleClass().add("version-badge");

        HBox brand = new HBox(12, buildLogo(logo), title, version);
        brand.setAlignment(Pos.CENTER_LEFT);

        Button addButton = new Button("+ Register Software");
        addButton.getStyleClass().addAll("glow");
        addButton.setOnAction(event -> {
            AddSoftwareDialog.show(stage, engine).ifPresent(entry -> {
                appendConsoleLine("SYSTEM", "Added \"" + entry.displayName() + "\" ("
                        + PlatformLabels.displayName(entry.platformType()) + ")");
                refreshLibrary();
            });
        });

        Button settingsButton = new Button("Settings");
        settingsButton.getStyleClass().add("settings");
        settingsButton.setOnAction(event -> {
            SettingsDialog.show(stage, engine);
            refreshVaultLabel();
            appendConsoleLine("SYSTEM", "Runtime Vault: " + engine.getRuntimeVaultDir());
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actions = new HBox(10, addButton, settingsButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox topBar = new HBox(brand, spacer, actions);
        topBar.getStyleClass().add("top-bar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        return topBar;
    }

    private VBox buildSidebar() {
        Label heading = new Label("PLATFORMS");
        heading.getStyleClass().add("sidebar-heading");

        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.getChildren().add(heading);
        for (String filterId : PlatformGroups.FILTER_IDS) {
            sidebar.getChildren().add(createFilterButton(filterId));
        }
        return sidebar;
    }

    private Button createFilterButton(String filterId) {
        Label name = new Label(PlatformGroups.displayLabel(filterId));
        name.getStyleClass().add("filter-label");

        Label count = new Label("0");
        count.getStyleClass().add("count-badge");
        filterCountLabels.put(filterId, count);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox content = new HBox(8, name, spacer, count);
        content.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setUserData(filterId);
        button.setGraphic(content);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("filter-button");
        content.prefWidthProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(0, button.getWidth() - 16),
                button.widthProperty()
        ));
        button.setOnAction(event -> {
            activeFilter = filterId;
            refreshLibrary();
        });
        filterButtons.put(filterId, button);
        return button;
    }

    private SplitPane buildCenter() {
        Label heading = new Label("APP LIBRARY");
        heading.getStyleClass().add("library-heading");
        libraryCountLabel = new Label("0 SHOWN");
        libraryCountLabel.getStyleClass().add("library-count");
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox libraryHeader = new HBox(heading, headerSpacer, libraryCountLabel);
        libraryHeader.getStyleClass().add("library-header");

        libraryPane = new FlowPane(16, 16);
        libraryPane.getStyleClass().add("library-pane");
        libraryPane.setPadding(new Insets(8, 18, 18, 18));

        emptyTitle = new Label("No software registered");
        emptyTitle.getStyleClass().add("empty-title");
        emptyHint = new Label("Use + Register Software to add an app folder.");
        emptyHint.getStyleClass().add("empty-hint");
        emptyHint.setWrapText(true);
        Label emptyMark = new Label("◇");
        emptyMark.getStyleClass().add("empty-mark");

        VBox emptyStateBox = new VBox(emptyMark, emptyTitle, emptyHint);
        emptyStateBox.getStyleClass().add("empty-state-box");
        emptyStateBox.setAlignment(Pos.CENTER);
        emptyStateBox.setMaxWidth(460);

        emptyHost = new StackPane(emptyStateBox);
        emptyHost.getStyleClass().add("empty-host");
        StackPane.setAlignment(emptyStateBox, Pos.CENTER);

        libraryScroll = new ScrollPane(libraryPane);
        libraryScroll.setFitToWidth(true);
        libraryScroll.setFitToHeight(true);
        libraryScroll.getStyleClass().add("library-scroll");
        libraryPane.prefWrapLengthProperty().bind(libraryScroll.widthProperty().subtract(36));

        BorderPane librarySection = new BorderPane();
        librarySection.getStyleClass().add("library-section");
        librarySection.setTop(libraryHeader);
        librarySection.setCenter(libraryScroll);

        SplitPane splitPane = new SplitPane();
        splitPane.setOrientation(Orientation.VERTICAL);
        splitPane.getItems().addAll(librarySection, buildConsolePanel());
        splitPane.setDividerPositions(0.70);
        return splitPane;
    }

    private VBox buildConsolePanel() {
        Label consoleTitle = new Label("DIAGNOSTICS");
        consoleTitle.getStyleClass().add("console-title");

        activeProcessesLabel = new Label("0 ACTIVE");
        activeProcessesLabel.getStyleClass().addAll("console-chip", "idle");

        vaultPathLabel = new Label();
        vaultPathLabel.getStyleClass().add("console-vault");
        vaultPathLabel.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        vaultPathLabel.setMinWidth(80);

        Button clearButton = new Button("Clear Logs");
        clearButton.getStyleClass().add("ghost");
        clearButton.setOnAction(event -> consoleArea.clear());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(consoleTitle, activeProcessesLabel, vaultPathLabel, spacer, clearButton);
        header.getStyleClass().add("console-header");
        vaultPathLabel.maxWidthProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(120, header.getWidth() - 380),
                header.widthProperty()
        ));

        consoleArea = new TextArea();
        consoleArea.getStyleClass().add("console-area");
        consoleArea.setEditable(false);
        consoleArea.setWrapText(false);
        VBox.setVgrow(consoleArea, Priority.ALWAYS);

        VBox panel = new VBox(header, consoleArea);
        panel.getStyleClass().add("console-panel");
        panel.setMinHeight(180);
        panel.setPrefHeight(230);
        return panel;
    }

    private void refreshLibrary() {
        List<AppEntry> apps = engine.listApps();
        updateFilterCounts(apps);
        updateFilterSelection();
        updateActiveCount(apps);
        refreshVaultLabel();

        List<AppEntry> visible = apps.stream()
                .filter(app -> PlatformGroups.matches(app.platformType(), activeFilter))
                .toList();
        libraryCountLabel.setText(visible.size() + " SHOWN");

        libraryPane.getChildren().clear();
        if (visible.isEmpty()) {
            if (apps.isEmpty()) {
                emptyTitle.setText("No software registered");
                emptyHint.setText("Use + Register Software to add an app folder.");
            } else {
                emptyTitle.setText("Nothing in this group");
                emptyHint.setText("No registered apps match this platform filter.");
            }
            libraryScroll.setContent(emptyHost);
            return;
        }

        libraryScroll.setContent(libraryPane);
        for (AppEntry app : visible) {
            libraryPane.getChildren().add(buildAppCard(app));
        }
    }

    private void updateFilterCounts(List<AppEntry> apps) {
        for (String filterId : PlatformGroups.FILTER_IDS) {
            long count = apps.stream()
                    .filter(app -> PlatformGroups.matches(app.platformType(), filterId))
                    .count();
            Label badge = filterCountLabels.get(filterId);
            if (badge != null) {
                badge.setText(Long.toString(count));
            }
        }
    }

    private void updateFilterSelection() {
        for (Map.Entry<String, Button> entry : filterButtons.entrySet()) {
            Button button = entry.getValue();
            if (entry.getKey().equals(activeFilter)) {
                if (!button.getStyleClass().contains("active")) {
                    button.getStyleClass().add("active");
                }
            } else {
                button.getStyleClass().remove("active");
            }
        }
    }

    private void updateActiveCount(List<AppEntry> apps) {
        long active = apps.stream()
                .filter(app -> engine.getAppRunStatus(app.id()) == AppRunStatus.RUNNING)
                .count();
        activeProcessesLabel.setText(active + " ACTIVE");
        if (active == 0) {
            if (!activeProcessesLabel.getStyleClass().contains("idle")) {
                activeProcessesLabel.getStyleClass().add("idle");
            }
        } else {
            activeProcessesLabel.getStyleClass().remove("idle");
        }
    }

    private void refreshVaultLabel() {
        String path = engine.getRuntimeVaultDir().toString();
        vaultPathLabel.setText("VAULT  " + path);
        vaultPathLabel.setTooltip(new Tooltip(path));
    }

    private VBox buildAppCard(AppEntry app) {
        String group = PlatformGroups.groupKey(app.platformType()).toLowerCase(Locale.ROOT);

        Label platformBadge = new Label(PlatformLabels.displayName(app.platformType()));
        platformBadge.getStyleClass().addAll("platform-badge", "platform-" + group);

        AppRunStatus status = engine.getAppRunStatus(app.id());
        HBox statusIndicator = buildStatusIndicator(status);

        Region badgeSpacer = new Region();
        HBox.setHgrow(badgeSpacer, Priority.ALWAYS);
        HBox badges = new HBox(8, platformBadge, badgeSpacer, statusIndicator);
        badges.setAlignment(Pos.CENTER_LEFT);

        Label nameLabel = new Label(app.displayName());
        nameLabel.getStyleClass().add("app-card-title");
        nameLabel.setWrapText(true);

        String pathText = app.entryPointPath().toString();
        Label pathLabel = new Label(pathText);
        pathLabel.getStyleClass().add("app-card-path");
        pathLabel.setMaxWidth(268);
        pathLabel.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        pathLabel.setTooltip(new Tooltip(pathText));

        Button launchButton = new Button("Launch");
        launchButton.getStyleClass().add("launch");
        launchButton.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(launchButton, Priority.ALWAYS);
        launchButton.setDisable(status == AppRunStatus.RUNNING);
        launchButton.setOnAction(event -> launchApp(app));

        Button stopButton = new Button("Stop");
        stopButton.getStyleClass().add("stop");
        stopButton.setDisable(status != AppRunStatus.RUNNING);
        stopButton.setOnAction(event -> {
            engine.stop(app.id());
            appendConsoleLine("SYSTEM", "Stop requested for \"" + app.displayName() + "\"");
            refreshLibrary();
        });

        Button removeButton = new Button("Remove");
        removeButton.getStyleClass().add("remove");
        removeButton.setOnAction(event -> {
            engine.deleteApp(app.id());
            appendConsoleLine("SYSTEM", "Removed \"" + app.displayName() + "\"");
            refreshLibrary();
        });

        HBox actions = new HBox(launchButton, stopButton, removeButton);
        actions.getStyleClass().add("card-actions");

        VBox card = new VBox(badges, nameLabel, pathLabel, actions);
        card.getStyleClass().addAll("app-card", "group-" + group);
        card.setPrefWidth(300);
        return card;
    }

    private static HBox buildStatusIndicator(AppRunStatus status) {
        String token = status.name().toLowerCase(Locale.ROOT);
        Region dot = new Region();
        dot.getStyleClass().addAll("status-dot", "status-" + token);
        Label text = new Label(status.name());
        text.getStyleClass().addAll("status-text", "status-" + token);
        HBox indicator = new HBox(dot, text);
        indicator.getStyleClass().add("status-indicator");
        indicator.setAlignment(Pos.CENTER_LEFT);
        return indicator;
    }

    private void launchApp(AppEntry app) {
        try {
            appendConsoleLine("SYSTEM", "Launching \"" + app.displayName() + "\"…");
            ProcessSession session = engine.launch(app, (stream, line) ->
                    Platform.runLater(() -> appendConsoleLine(streamLabel(stream), line)));
            session.onExit().whenComplete((exitCode, error) -> Platform.runLater(() -> {
                if (error != null) {
                    appendConsoleLine("SYSTEM", "\"" + app.displayName() + "\" failed: " + error.getMessage());
                } else {
                    appendConsoleLine("SYSTEM", "\"" + app.displayName() + "\" exited with code " + exitCode);
                }
                refreshLibrary();
            }));
            refreshLibrary();
        } catch (RuntimeException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Launch Failed");
            alert.setHeaderText("Could not launch \"" + app.displayName() + "\"");
            alert.setContentText(ex.getMessage());
            if (consoleArea.getScene() != null) {
                alert.initOwner(consoleArea.getScene().getWindow());
                UiTheme.apply(alert, consoleArea.getScene().getWindow());
            }
            alert.showAndWait();
            appendConsoleLine("SYSTEM", "Launch failed: " + ex.getMessage());
            refreshLibrary();
        }
    }

    private void appendConsoleLine(String channel, String line) {
        consoleArea.appendText("[" + channel + "] " + line + System.lineSeparator());
    }

    private static String streamLabel(ProcessOutputStream stream) {
        return stream == ProcessOutputStream.STDOUT ? "STDOUT" : "STDERR";
    }

    private StackPane buildLogo(Image logo) {
        StackPane frame = new StackPane();
        frame.getStyleClass().add("logo-frame");
        if (logo == null) {
            Label mark = new Label("M");
            mark.getStyleClass().add("logo-fallback");
            frame.getChildren().add(mark);
            return frame;
        }
        ImageView view = new ImageView(logo);
        view.setFitWidth(32);
        view.setFitHeight(32);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        Rectangle clip = new Rectangle(32, 32);
        clip.setArcWidth(12);
        clip.setArcHeight(12);
        view.setClip(clip);
        frame.getChildren().add(view);
        return frame;
    }

    private static Image loadLogo() {
        for (String path : List.of("/images/logo.png", "/images/logo.jpg", "/images/logo.jpeg")) {
            var resource = MultiOsApp.class.getResource(path);
            if (resource == null) {
                continue;
            }
            try {
                Image image = new Image(resource.toExternalForm(), false);
                if (!image.isError() && image.getWidth() > 0 && image.getHeight() > 0) {
                    return image;
                }
            } catch (RuntimeException ignored) {
                // Try the next supported extension.
            }
        }
        return null;
    }

    private void shutdown() {
        if (engine != null) {
            engine.close();
            engine = null;
        }
    }

    @Override
    public void stop() {
        shutdown();
    }
}
