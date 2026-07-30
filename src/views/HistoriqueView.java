package views;

import database.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Callback;
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Module Historique des Ventes — lecture seule.
 * Affiche toutes les ventes (BS) avec recherche, filtres et réimpression.
 */
public class HistoriqueView extends VBox {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final String BLUSH_PINK    = "#F2A7C3";
    private static final String SOFT_PINK     = "#FADADD";
    private static final String LAVENDER      = "#C9B8E8";
    private static final String DEEP_LAVENDER = "#8B6EAE";
    private static final String WHITE         = "#FFFFFF";
    private static final String OFF_WHITE     = "#FDF6F9";
    private static final String BG_MAIN       = "#FDF6F9";
    private static final String TEXT_DARK     = "#3D2B4A";
    private static final String TEXT_MID      = "#7A6080";
    private static final String TEXT_LIGHT    = "#B0A0BC";
    private static final String FIELD_BORDER  = "#E8D5EF";
    private static final String FIELD_BG      = "#FDF6F9";
    private static final String SUCCESS       = "#7EC8A4";
    private static final String DANGER        = "#F07B8A";
    private static final String INFO          = "#85C1E9";
    private static final String WARNING_COLOR = "#F5A97F";
    private static final String ACCENT        = "#7EB5D6"; // teinte historique

    // ─────────────────────────────────────────────────────────────────────────
    //  MODÈLE
    // ─────────────────────────────────────────────────────────────────────────
    public static class VenteHistorique {
        final int       idBs;
        final LocalDate dateRaw;
        final double    totalRaw;
        final String    produitsStr; // pour la recherche par produit

        private final SimpleStringProperty ticketRef;
        private final SimpleStringProperty dateStr;
        private final SimpleStringProperty client;
        private final SimpleStringProperty typeVente;
        private final SimpleStringProperty modePaiement;
        private final SimpleStringProperty nbArticles;
        private final SimpleStringProperty totalStr;

        VenteHistorique(int idBs, LocalDate dateRaw, String client,
                        String typeVente, String modePaiement,
                        int nbArt, double total, String produitsStr) {
            this.idBs        = idBs;
            this.dateRaw     = dateRaw;
            this.totalRaw    = total;
            this.produitsStr = (produitsStr != null)
                    ? produitsStr.toLowerCase() : "";

            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            this.ticketRef    = new SimpleStringProperty(
                    "BS-" + String.format("%05d", idBs));
            this.dateStr      = new SimpleStringProperty(
                    dateRaw != null ? dateRaw.format(fmt) : "\u2014");
            this.client       = new SimpleStringProperty(client);
            this.typeVente    = new SimpleStringProperty(typeVente);
            this.modePaiement = new SimpleStringProperty(modePaiement);
            this.nbArticles   = new SimpleStringProperty(
                    nbArt + " article" + (nbArt > 1 ? "s" : ""));
            this.totalStr     = new SimpleStringProperty(
                    String.format("%.2f DH", total));
        }

        public String getTicketRef()    { return ticketRef.get(); }
        public String getDateStr()      { return dateStr.get(); }
        public String getClient()       { return client.get(); }
        public String getTypeVente()    { return typeVente.get(); }
        public String getModePaiement() { return modePaiement.get(); }
        public String getNbArticles()   { return nbArticles.get(); }
        public String getTotalStr()     { return totalStr.get(); }
    }

    // ── Composants ────────────────────────────────────────────────────────────
    private TableView<VenteHistorique>        table;
    private final ObservableList<VenteHistorique> allData     =
            FXCollections.observableArrayList();
    private final ObservableList<VenteHistorique> displayData =
            FXCollections.observableArrayList();

    private TextField searchField;
    private DatePicker dpDebut, dpFin;
    private HBox      customPeriodBox;
    private Label     statusLabel;
    private Button    btnDetail, btnReprint;

    private Button btnFilterAujourd, btnFilterSemaine,
            btnFilterMois,   btnFilterCustom;

    private String    currentFilter = "Ce mois";
    private LocalDate currentDebut  = LocalDate.now().withDayOfMonth(1);
    private LocalDate currentFin    = LocalDate.now();

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public HistoriqueView() {
        buildUI();
        applyDateFilter("Ce mois");
        // Forcer un refresh après que la scène est construite et le layout finalisé
        javafx.application.Platform.runLater(new Runnable() {
            public void run() {
                if (table != null) {
                    // Appliquer CONSTRAINED_RESIZE_POLICY une fois
                    // que la table a sa largeur réelle dans la scène
                    table.setColumnResizePolicy(
                            TableView.CONSTRAINED_RESIZE_POLICY);
                    table.refresh();
                    table.requestLayout();
                }
            }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  INTERFACE
    // ─────────────────────────────────────────────────────────────────────────
    private void buildUI() {
        this.setPrefSize(1060, 680);
        this.setStyle("-fx-background-color: " + BG_MAIN + ";");
        this.setSpacing(0);
        this.getChildren().addAll(buildHeader(), buildScrollBody());
    }

    // ── En-tête ───────────────────────────────────────────────────────────────
    private HBox buildHeader() {
        HBox header = new HBox();
        header.setPrefHeight(68);
        header.setMinHeight(68);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 28, 0, 28));
        header.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-border-color: "     + SOFT_PINK + ";" +
                        "-fx-border-width: 0 0 1.5 0;"
        );
        DropShadow hs = new DropShadow();
        hs.setColor(Color.web(LAVENDER, 0.18));
        hs.setRadius(10); hs.setOffsetY(3);
        header.setEffect(hs);

        Circle iconBg = new Circle(20, Color.web(ACCENT, 0.18));
        Label iconLbl = new Label("\uD83D\uDCDC");
        iconLbl.setFont(Font.font("System", 16));
        StackPane iconPane = new StackPane(iconBg, iconLbl);
        iconPane.setMaxSize(40, 40);

        VBox titleBox = new VBox(3);
        Label title = new Label("Historique des Ventes");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label(
                "Consultation en lecture seule \u00b7 Tous les bons de sortie");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        HBox leftBlock = new HBox(14, iconPane, titleBox);
        leftBlock.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        statusLabel = new Label("Chargement...");
        statusLabel.setFont(Font.font("Georgia", 11));
        statusLabel.setTextFill(Color.web(TEXT_LIGHT));
        statusLabel.setPadding(new Insets(6, 14, 6, 14));
        statusLabel.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: "      + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20; -fx-border-width: 1;"
        );

        header.getChildren().addAll(leftBlock, spacer, statusLabel);
        return header;
    }

    // ── Corps défilable ───────────────────────────────────────────────────────
    private ScrollPane buildScrollBody() {
        VBox body = new VBox(16);
        body.setPadding(new Insets(20, 24, 24, 24));
        body.setStyle("-fx-background-color: " + BG_MAIN + ";");

        VBox tableCard = buildTableCard();
        // Le card du tableau doit occuper tout l'espace vertical restant
        VBox.setVgrow(tableCard, Priority.ALWAYS);
        body.getChildren().addAll(buildFilterBar(), tableCard);

        body.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(480), body);
        fade.setFromValue(0); fade.setToValue(1);
        fade.setDelay(Duration.millis(50));
        fade.play();

        ScrollPane sp = new ScrollPane(body);
        sp.setFitToWidth(true);
        sp.setStyle(
                "-fx-background-color: " + BG_MAIN + ";" +
                        "-fx-background: "       + BG_MAIN + ";" +
                        "-fx-border-color: transparent;"
        );
        VBox.setVgrow(sp, Priority.ALWAYS);
        return sp;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  BARRE DE FILTRES
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildFilterBar() {
        VBox container = new VBox(10);

        // Ligne 1 : boutons filtre date + recherche
        HBox line1 = new HBox(10);
        line1.setAlignment(Pos.CENTER_LEFT);

        btnFilterAujourd = filterBtn("Aujourd'hui");
        btnFilterSemaine = filterBtn("Cette semaine");
        btnFilterMois    = filterBtn("Ce mois");
        btnFilterCustom  = filterBtn("P\u00e9riode personnalis\u00e9e");

        btnFilterAujourd.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter("Aujourd'hui"); }
        });
        btnFilterSemaine.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter("Cette semaine"); }
        });
        btnFilterMois.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter("Ce mois"); }
        });
        btnFilterCustom.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter("Personnalis\u00e9e"); }
        });

        Region sp1 = new Region(); HBox.setHgrow(sp1, Priority.ALWAYS);

        searchField = new TextField();
        searchField.setPromptText("\uD83D\uDD0D Rechercher par ticket, client ou produit...");
        searchField.setPrefWidth(320);
        applyFieldStyle(searchField);
        addFocusStyle(searchField);
        searchField.textProperty().addListener(new ChangeListener<String>() {
            public void changed(ObservableValue<? extends String> obs,
                                String o, String nw) { applySearch(nw); }
        });

        line1.getChildren().addAll(
                btnFilterAujourd, btnFilterSemaine,
                btnFilterMois, btnFilterCustom,
                sp1, searchField
        );

        // Ligne 2 : DatePickers (période personnalisée — cachés par défaut)
        customPeriodBox = new HBox(10);
        customPeriodBox.setAlignment(Pos.CENTER_LEFT);
        customPeriodBox.setVisible(false);
        customPeriodBox.setManaged(false);

        Label lDu = new Label("Du :");
        lDu.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
        lDu.setTextFill(Color.web(TEXT_MID));

        dpDebut = new DatePicker(LocalDate.now().withDayOfMonth(1));
        styleDatePicker(dpDebut);

        Label lAu = new Label("au :");
        lAu.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
        lAu.setTextFill(Color.web(TEXT_MID));

        dpFin = new DatePicker(LocalDate.now());
        styleDatePicker(dpFin);

        Button btnAppliquer = buildActionButton(
                "Appliquer", BLUSH_PINK, LAVENDER);
        btnAppliquer.setPrefHeight(38);
        btnAppliquer.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                if (dpDebut.getValue() == null || dpFin.getValue() == null) return;
                if (dpDebut.getValue().isAfter(dpFin.getValue())) {
                    showAlert("P\u00e9riode invalide",
                            "La date de d\u00e9but doit \u00eatre ant\u00e9rieure \u00e0 la date de fin.",
                            false);
                    return;
                }
                currentDebut = dpDebut.getValue();
                currentFin   = dpFin.getValue();
                loadData(currentDebut, currentFin);
            }
        });

        customPeriodBox.getChildren().addAll(lDu, dpDebut, lAu, dpFin, btnAppliquer);
        container.getChildren().addAll(line1, customPeriodBox);
        return container;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CARTE TABLEAU
    // ─────────────────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private VBox buildTableCard() {
        VBox card = new VBox(0);
        card.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 18; -fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.20));
        sh.setRadius(18); sh.setOffsetY(6); sh.setSpread(0.02);
        card.setEffect(sh);

        // ── Bandeau avec boutons d'action ─────────────────────────────────────
        HBox cardHeader = new HBox(10);
        cardHeader.setPadding(new Insets(14, 18, 12, 18));
        cardHeader.setAlignment(Pos.CENTER_LEFT);
        cardHeader.setStyle(
                "-fx-background-color: linear-gradient(to right,#EBF5FB,#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Liste des ventes");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);

        // Boutons (désactivés tant qu'aucune ligne n'est sélectionnée)
        btnDetail  = buildActionButton("\uD83D\uDC41  Voir les d\u00e9tails",
                DEEP_LAVENDER, LAVENDER);
        btnReprint = buildOutlineButton(
                "\uD83D\uDDB6  R\u00e9imprimer le ticket", BLUSH_PINK);
        Button btnRefresh = buildOutlineButton("↻  Actualiser", DEEP_LAVENDER);

        btnDetail .setDisable(true);
        btnReprint.setDisable(true);

        btnRefresh.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { loadData(currentDebut, currentFin); }
        });
        btnDetail.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                VenteHistorique sel = table.getSelectionModel().getSelectedItem();
                if (sel != null) openDetailDialog(sel);
            }
        });
        btnReprint.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                VenteHistorique sel = table.getSelectionModel().getSelectedItem();
                if (sel != null) reprintTicket(sel);
            }
        });

        cardHeader.getChildren().addAll(
                hTitle, sp, btnDetail, btnReprint, btnRefresh);

        // ── TableView ─────────────────────────────────────────────────────────
        table = new TableView<>(displayData);
        table.setEditable(false);
        table.setMinHeight(200);           // hauteur minimale garantie
        table.setMaxHeight(Double.MAX_VALUE); // peut grandir sans limite
        // CONSTRAINED_RESIZE_POLICY appliquée après le premier layout
        // (évite le calcul à 0px qui tronque les en-têtes au premier rendu)
        table.setPlaceholder(emptyLabel("Aucune vente pour cette p\u00e9riode."));
        table.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-table-cell-border-color: transparent;"
        );

        // Activer/désactiver boutons selon la sélection
        table.getSelectionModel().selectedItemProperty().addListener(
                new ChangeListener<VenteHistorique>() {
                    public void changed(
                            ObservableValue<? extends VenteHistorique> obs,
                            VenteHistorique o, VenteHistorique n) {
                        boolean hasSelection = (n != null);
                        btnDetail .setDisable(!hasSelection);
                        btnReprint.setDisable(!hasSelection);
                    }
                }
        );

        // Double-clic → Voir les détails
        table.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    VenteHistorique sel = table.getSelectionModel().getSelectedItem();
                    if (sel != null) openDetailDialog(sel);
                }
            }
        });

        // ── Colonnes ──────────────────────────────────────────────────────────

        // Ticket
        TableColumn<VenteHistorique, String> colTicket =
                new TableColumn<>("\uD83E\uDDFE  Ticket");
        colTicket.setCellValueFactory(new PropertyValueFactory<>("ticketRef"));
        colTicket.setMinWidth(100); colTicket.setPrefWidth(115); colTicket.setMaxWidth(140);
        colTicket.setCellFactory(
                new Callback<TableColumn<VenteHistorique, String>,
                        TableCell<VenteHistorique, String>>() {
                    public TableCell<VenteHistorique, String> call(
                            TableColumn<VenteHistorique, String> c) {
                        return new TableCell<VenteHistorique, String>() {
                            @Override
                            protected void updateItem(String v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) { setGraphic(null); return; }
                                Label chip = new Label(v);
                                chip.setFont(Font.font("Georgia", FontWeight.BOLD, 10));
                                chip.setTextFill(Color.web(ACCENT));
                                chip.setPadding(new Insets(3, 8, 3, 8));
                                chip.setStyle(
                                        "-fx-background-color: " + ACCENT + "18;" +
                                                "-fx-background-radius: 20;" +
                                                "-fx-border-color: " + ACCENT + "55;" +
                                                "-fx-border-radius: 20; -fx-border-width: 1;"
                                );
                                setGraphic(chip); setText(null);
                                setAlignment(Pos.CENTER);
                            }
                        };
                    }
                }
        );

        // Date
        TableColumn<VenteHistorique, String> colDate =
                new TableColumn<>("Date");
        colDate.setCellValueFactory(new PropertyValueFactory<>("dateStr"));
        colDate.setMinWidth(90); colDate.setPrefWidth(105); colDate.setMaxWidth(130);
        colDate.setStyle("-fx-alignment: CENTER;");

        // Client (avec initiale)
        TableColumn<VenteHistorique, String> colClient =
                new TableColumn<>("Client");
        colClient.setCellValueFactory(new PropertyValueFactory<>("client"));
        colClient.setCellFactory(
                new Callback<TableColumn<VenteHistorique, String>,
                        TableCell<VenteHistorique, String>>() {
                    public TableCell<VenteHistorique, String> call(
                            TableColumn<VenteHistorique, String> c) {
                        return new TableCell<VenteHistorique, String>() {
                            @Override
                            protected void updateItem(String nom, boolean empty) {
                                super.updateItem(nom, empty);
                                if (empty || nom == null) { setGraphic(null); return; }
                                String init = nom.trim().isEmpty() ? "?"
                                        : String.valueOf(nom.charAt(0)).toUpperCase();
                                Circle bg = new Circle(14, Color.web(BLUSH_PINK, 0.22));
                                bg.setStroke(Color.web(BLUSH_PINK, 0.55));
                                bg.setStrokeWidth(1);
                                Label iL = new Label(init);
                                iL.setFont(Font.font("Georgia", FontWeight.BOLD, 10));
                                iL.setTextFill(Color.web(DEEP_LAVENDER));
                                StackPane sp = new StackPane(bg, iL);
                                sp.setMaxSize(28, 28);
                                Label nl = new Label(nom);
                                nl.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
                                nl.setTextFill(Color.web(TEXT_DARK));
                                javafx.scene.layout.HBox cell =
                                        new javafx.scene.layout.HBox(7, sp, nl);
                                cell.setAlignment(Pos.CENTER_LEFT);
                                setGraphic(cell); setText(null);
                            }
                        };
                    }
                }
        );

        // Type de vente
        TableColumn<VenteHistorique, String> colType =
                new TableColumn<>("Type");
        colType.setCellValueFactory(new PropertyValueFactory<>("typeVente"));
        colType.setMinWidth(100); colType.setPrefWidth(120); colType.setMaxWidth(150);
        colType.setCellFactory(badgeCellFactory(
                "Commande en ligne", "\uD83C\uDF10 En ligne", LAVENDER,
                "\uD83C\uDFEA Magasin", SUCCESS));

        // Mode de paiement
        TableColumn<VenteHistorique, String> colMode =
                new TableColumn<>("Paiement");
        colMode.setCellValueFactory(new PropertyValueFactory<>("modePaiement"));
        colMode.setMinWidth(95); colMode.setPrefWidth(115); colMode.setMaxWidth(145);
        colMode.setCellFactory(badgeCellFactory(
                "Carte bancaire", "\uD83D\uDCB3 Carte", INFO,
                "\uD83D\uDCB5 Esp\u00e8ces", WARNING_COLOR));

        // Nombre articles
        TableColumn<VenteHistorique, String> colNb =
                new TableColumn<>("Articles");
        colNb.setCellValueFactory(new PropertyValueFactory<>("nbArticles"));
        colNb.setMinWidth(80); colNb.setPrefWidth(90); colNb.setMaxWidth(110);
        colNb.setStyle("-fx-alignment: CENTER;");

        // Total (droit-aligné, gras)
        TableColumn<VenteHistorique, String> colTotal =
                new TableColumn<>("Total");
        colTotal.setCellValueFactory(new PropertyValueFactory<>("totalStr"));
        colTotal.setMinWidth(90); colTotal.setPrefWidth(115); colTotal.setMaxWidth(145);
        colTotal.setCellFactory(
                new Callback<TableColumn<VenteHistorique, String>,
                        TableCell<VenteHistorique, String>>() {
                    public TableCell<VenteHistorique, String> call(
                            TableColumn<VenteHistorique, String> c) {
                        return new TableCell<VenteHistorique, String>() {
                            @Override
                            protected void updateItem(String v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) { setText(null); return; }
                                Label l = new Label(v);
                                l.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
                                l.setTextFill(Color.web(DEEP_LAVENDER));
                                setGraphic(l); setText(null);
                                setAlignment(Pos.CENTER_RIGHT);
                            }
                        };
                    }
                }
        );

        table.getColumns().addAll(
                colTicket, colDate, colClient, colType, colMode, colNb, colTotal);

        // Alternance + hover
        table.setRowFactory(
                new Callback<TableView<VenteHistorique>, TableRow<VenteHistorique>>() {
                    public TableRow<VenteHistorique> call(
                            TableView<VenteHistorique> t) {
                        final TableRow<VenteHistorique> row =
                                new TableRow<VenteHistorique>() {
                                    @Override
                                    protected void updateItem(VenteHistorique item, boolean empty) {
                                        super.updateItem(item, empty);
                                        if (empty || item == null) {
                                            setStyle("-fx-background-color: transparent;");
                                        } else if (isSelected()) {
                                            setStyle("-fx-background-color: #E8D5EF;" +
                                                    "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                        } else {
                                            setStyle("-fx-background-color: " +
                                                    (getIndex() % 2 == 0 ? "#FAFEFF" : WHITE) +
                                                    "; -fx-font-family: Georgia; -fx-font-size: 12px;");
                                        }
                                    }
                                };
                        row.setOnMouseEntered(new EventHandler<MouseEvent>() {
                            public void handle(MouseEvent e) {
                                if (!row.isEmpty())
                                    row.setStyle("-fx-background-color: #EBF5FB;" +
                                            "-fx-font-family: Georgia; -fx-font-size: 12px;");
                            }
                        });
                        row.setOnMouseExited(new EventHandler<MouseEvent>() {
                            public void handle(MouseEvent e) {
                                if (!row.isEmpty()) {
                                    if (row.isSelected()) {
                                        row.setStyle("-fx-background-color: #E8D5EF;" +
                                                "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                    } else {
                                        row.setStyle("-fx-background-color: " +
                                                (row.getIndex() % 2 == 0 ? "#FAFEFF" : WHITE) +
                                                "; -fx-font-family: Georgia; -fx-font-size: 12px;");
                                    }
                                }
                            }
                        });
                        row.selectedProperty().addListener(
                                new javafx.beans.value.ChangeListener<Boolean>() {
                                    public void changed(
                                            javafx.beans.value.ObservableValue<? extends Boolean> obs,
                                            Boolean o, Boolean sel) {
                                        if (!row.isEmpty()) {
                                            if (sel) {
                                                row.setStyle("-fx-background-color: #E8D5EF;" +
                                                        "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                            } else {
                                                row.setStyle("-fx-background-color: " +
                                                        (row.getIndex() % 2 == 0 ? "#FAFEFF" : WHITE) +
                                                        "; -fx-font-family: Georgia; -fx-font-size: 12px;");
                                            }
                                        }
                                    }
                                }
                        );
                        return row;
                    }
                }
        );

        VBox wrap = new VBox(table);
        wrap.setPadding(new Insets(10, 14, 14, 14));
        VBox.setVgrow(table, Priority.ALWAYS); // table grandit dans wrap
        VBox.setVgrow(wrap,  Priority.ALWAYS); // wrap grandit dans card
        card.getChildren().addAll(cardHeader, wrap);
        return card;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CHARGEMENT DONNÉES
    // ─────────────────────────────────────────────────────────────────────────
    private void loadData(LocalDate debut, LocalDate fin) {
        allData.clear();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) {
            updateStatus(0);
            applySearch("");
            return;
        }
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT b.id_bs, b.date_bs, " +
                            "       COALESCE(c.nom, 'Client de passage') AS nom_client, " +
                            "       COALESCE(b.type_vente, 'Vente en magasin') AS type_vente, " +
                            "       COALESCE(b.mode_paiement, 'Esp\u00e8ces') AS mode_paiement, " +
                            "       COALESCE(SUM(d.quantite), 0) AS nb_articles, " +
                            "       COALESCE(SUM(d.quantite * p.prix), 0.00) AS total, " +
                            "       GROUP_CONCAT(DISTINCT p.designation " +
                            "           ORDER BY p.designation SEPARATOR '|') AS produits_str " +
                            "FROM bs b " +
                            "LEFT JOIN client c ON b.id_client = c.id_client " +
                            "LEFT JOIN dbs d ON b.id_bs = d.id_bs " +
                            "LEFT JOIN produit p ON d.id_produit = p.id_produit " +
                            "WHERE DATE(b.date_bs) >= ? AND DATE(b.date_bs) <= ? " +
                            "GROUP BY b.id_bs, b.date_bs, c.nom, b.type_vente, b.mode_paiement " +
                            "ORDER BY b.id_bs DESC"
            );
            // Utiliser des chaînes ISO (YYYY-MM-DD) pour éviter tout décalage timezone
            // DATE() dans le WHERE garantit la comparaison sur la date seule,
            // que date_bs soit de type DATE ou DATETIME dans MySQL
            ps.setString(1, debut.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE));
            ps.setString(2, fin.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                java.sql.Date sqlDate = rs.getDate("date_bs");
                LocalDate dateRaw = (sqlDate != null)
                        ? sqlDate.toLocalDate() : null;
                allData.add(new VenteHistorique(
                        rs.getInt("id_bs"),
                        dateRaw,
                        rs.getString("nom_client"),
                        rs.getString("type_vente"),
                        rs.getString("mode_paiement"),
                        rs.getInt("nb_articles"),
                        rs.getDouble("total"),
                        rs.getString("produits_str")
                ));
            }
            rs.close(); ps.close(); conn.close();
        } catch (SQLException e) {
            System.err.println("HistoriqueView loadData: " + e.getMessage());
        }
        applySearch(searchField != null ? searchField.getText() : "");
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  FILTRE DATE
    // ─────────────────────────────────────────────────────────────────────────
    private void applyDateFilter(String filterName) {
        currentFilter = filterName;
        LocalDate today = LocalDate.now();

        // Cacher/afficher la zone de dates personnalisées
        boolean custom = "Personnalis\u00e9e".equals(filterName);
        customPeriodBox.setVisible(custom);
        customPeriodBox.setManaged(custom);

        // Mettre à jour le style des boutons
        setFilterBtnIdle(btnFilterAujourd);
        setFilterBtnIdle(btnFilterSemaine);
        setFilterBtnIdle(btnFilterMois);
        setFilterBtnIdle(btnFilterCustom);

        if (!custom) {
            switch (filterName) {
                case "Aujourd'hui":
                    currentDebut = today; currentFin = today;
                    setFilterBtnActive(btnFilterAujourd); break;
                case "Cette semaine":
                    currentDebut = today.with(DayOfWeek.MONDAY);
                    currentFin   = today;
                    setFilterBtnActive(btnFilterSemaine); break;
                case "Ce mois":
                    currentDebut = today.withDayOfMonth(1);
                    currentFin   = today;
                    setFilterBtnActive(btnFilterMois); break;
            }
            loadData(currentDebut, currentFin);
        } else {
            setFilterBtnActive(btnFilterCustom);
            // La période sera appliquée via le bouton "Appliquer"
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  RECHERCHE (ticket, client, produit)
    // ─────────────────────────────────────────────────────────────────────────
    private void applySearch(String keyword) {
        // Vider complètement puis reconstruire — évite les cellules fantômes
        displayData.clear();
        String lower = (keyword == null) ? "" : keyword.trim().toLowerCase();
        for (VenteHistorique v : allData) {
            if (lower.isEmpty()
                    || v.getTicketRef().toLowerCase().contains(lower)
                    || v.getClient().toLowerCase().contains(lower)
                    || v.produitsStr.contains(lower)) {
                displayData.add(v);
            }
        }
        // setItems() resynchronise le TableView même si displayData est déjà sa liste
        if (table != null) {
            table.setItems(null);           // forcer la déconnexion de l'ancienne liste
            table.setItems(displayData);    // reconnecter → garanti re-render complet
            table.refresh();               // forcer le re-paint de toutes les cellules
        }
        updateStatus(displayData.size());
    }

    private void updateStatus(int count) {
        if (statusLabel != null) {
            statusLabel.setText(count + " vente" + (count > 1 ? "s" : "") + " trouv\u00e9e" + (count > 1 ? "s" : ""));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  DIALOG DÉTAIL
    // ─────────────────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private void openDetailDialog(final VenteHistorique v) {
        final Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("D\u00e9tail \u2014 " + v.getTicketRef());
        dialog.setResizable(false);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: " + WHITE + ";");

        // Bande supérieure
        Rectangle topBar = new Rectangle(620, 5);
        topBar.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(ACCENT)), new Stop(1, Color.web(LAVENDER))));

        // Infos ticket
        VBox infoSection = buildDetailInfoSection(v);

        // Séparateur
        Rectangle sep = new Rectangle(620, 1);
        sep.setFill(Color.web(FIELD_BORDER, 0.8));

        // Table des articles
        List<String[]> lignes = loadLignesForBS(v.idBs);
        VBox artSection = buildDetailArticlesSection(lignes, v.totalRaw);

        // Boutons
        HBox btnBar = new HBox(10);
        btnBar.setPadding(new Insets(12, 20, 14, 20));
        btnBar.setAlignment(Pos.CENTER_RIGHT);
        btnBar.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-width: 1 0 0 0;"
        );

        Button btnReprintInDialog = buildActionButton(
                "\uD83D\uDDB6  R\u00e9imprimer le ticket", BLUSH_PINK, LAVENDER);
        btnReprintInDialog.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                dialog.close();
                reprintTicket(v);
            }
        });
        Button btnClose = buildOutlineButton("\u2715  Fermer", DEEP_LAVENDER);
        btnClose.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { dialog.close(); }
        });

        btnBar.getChildren().addAll(btnReprintInDialog, btnClose);
        root.getChildren().addAll(topBar, infoSection, sep, artSection, btnBar);

        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.30)); sh.setRadius(20);
        root.setEffect(sh);

        Scene scene = new Scene(root, 620, 520);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    // ── Section infos du ticket ───────────────────────────────────────────────
    private VBox buildDetailInfoSection(VenteHistorique v) {
        VBox box = new VBox(0);
        box.setStyle("-fx-background-color: " + OFF_WHITE + ";");
        box.setPadding(new Insets(18, 24, 14, 24));

        // Titre
        HBox titleRow = new HBox(12);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label ticketLbl = new Label(v.getTicketRef());
        ticketLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 18));
        ticketLbl.setTextFill(Color.web(DEEP_LAVENDER));
        Label dateLbl = new Label(v.getDateStr());
        dateLbl.setFont(Font.font("Georgia", 13));
        dateLbl.setTextFill(Color.web(TEXT_MID));
        dateLbl.setPadding(new Insets(4, 12, 4, 12));
        dateLbl.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12; -fx-border-width: 1;"
        );
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Label heureLbl = new Label("Heure : \u2014");
        heureLbl.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        heureLbl.setTextFill(Color.web(TEXT_LIGHT));
        titleRow.getChildren().addAll(ticketLbl, dateLbl, sp, heureLbl);
        VBox.setMargin(titleRow, new Insets(0, 0, 12, 0));

        // Grid infos
        GridPane grid = new GridPane();
        grid.setHgap(24); grid.setVgap(6);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            grid.getColumnConstraints().add(cc);
        }

        grid.add(detailInfoRow("Client",            v.getClient()),       0, 0);
        grid.add(detailInfoRow("Type de vente",     v.getTypeVente()),    1, 0);
        grid.add(detailInfoRow("Mode de paiement",  v.getModePaiement()), 0, 1);
        grid.add(detailInfoRow("Nombre d'articles", v.getNbArticles()),   1, 1);

        box.getChildren().addAll(titleRow, grid);
        return box;
    }

    private HBox detailInfoRow(String label, String value) {
        HBox row = new HBox(6);
        row.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label(label + " :");
        lbl.setFont(Font.font("Georgia", 10));
        lbl.setTextFill(Color.web(TEXT_LIGHT));
        lbl.setMinWidth(110);
        Label val = new Label(value);
        val.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
        val.setTextFill(Color.web(TEXT_DARK));
        row.getChildren().addAll(lbl, val);
        return row;
    }

    // ── Section articles ──────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private VBox buildDetailArticlesSection(List<String[]> lignes, double totalRaw) {
        VBox box = new VBox(0);
        box.setPadding(new Insets(0, 24, 0, 24));

        Label artTitle = new Label("ARTICLES");
        artTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 9));
        artTitle.setTextFill(Color.web(TEXT_LIGHT));
        artTitle.setPadding(new Insets(12, 0, 6, 0));
        artTitle.setStyle("-fx-letter-spacing: 2;");
        box.getChildren().add(artTitle);

        // Table articles
        ObservableList<String[]> data = FXCollections.observableArrayList(lignes);
        TableView<String[]> artTable = new TableView<>(data);
        artTable.setEditable(false);
        artTable.setPrefHeight(200);
        artTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        artTable.setPlaceholder(emptyLabel("Aucun article."));
        artTable.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-table-cell-border-color: transparent;"
        );

        TableColumn<String[], String> cProd = new TableColumn<>("Produit");
        cProd.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(c.getValue()[0]));

        TableColumn<String[], String> cQte = new TableColumn<>("Qté");
        cQte.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(c.getValue()[1]));
        cQte.setMaxWidth(60);
        cQte.setStyle("-fx-alignment: CENTER;");

        TableColumn<String[], String> cPU = new TableColumn<>("Prix unit.");
        cPU.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(c.getValue()[2]));
        cPU.setMaxWidth(110);
        cPU.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<String[], String> cST = new TableColumn<>("Sous-total");
        cST.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(c.getValue()[3]));
        cST.setMaxWidth(120);
        cST.setStyle("-fx-alignment: CENTER-RIGHT;");
        cST.setCellFactory(
                new Callback<TableColumn<String[], String>, TableCell<String[], String>>() {
                    public TableCell<String[], String> call(
                            TableColumn<String[], String> c) {
                        return new TableCell<String[], String>() {
                            @Override protected void updateItem(String v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) { setText(null); return; }
                                Label l = new Label(v);
                                l.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
                                l.setTextFill(Color.web(DEEP_LAVENDER));
                                setGraphic(l); setText(null);
                                setAlignment(Pos.CENTER_RIGHT);
                            }
                        };
                    }
                }
        );

        artTable.getColumns().addAll(cProd, cQte, cPU, cST);
        box.getChildren().add(artTable);

        // Total
        HBox totalRow = new HBox(0);
        totalRow.setAlignment(Pos.CENTER_LEFT);
        totalRow.setPadding(new Insets(10, 0, 14, 0));
        totalRow.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 10;"
        );
        totalRow.setPadding(new Insets(10, 16, 10, 16));

        Label totalLbl = new Label("TOTAL");
        totalLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        totalLbl.setTextFill(Color.web(TEXT_DARK));
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Label totalVal = new Label(String.format("%.2f DH", totalRaw));
        totalVal.setFont(Font.font("Georgia", FontWeight.BOLD, 16));
        totalVal.setTextFill(Color.web(DEEP_LAVENDER));
        totalVal.setPadding(new Insets(4, 12, 4, 12));
        totalVal.setStyle(
                "-fx-background-color: " + LAVENDER + "22;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: " + LAVENDER + "55;" +
                        "-fx-border-radius: 14; -fx-border-width: 1;"
        );
        totalRow.getChildren().addAll(totalLbl, sp, totalVal);
        VBox.setMargin(totalRow, new Insets(10, 0, 0, 0));

        box.getChildren().add(totalRow);
        return box;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  RÉIMPRESSION DU TICKET
    // ─────────────────────────────────────────────────────────────────────────
    private void reprintTicket(VenteHistorique v) {
        List<String[]> lignes = loadLignesForBS(v.idBs);
        if (lignes.isEmpty()) {
            showAlert("Ticket vide",
                    "Aucun article trouv\u00e9 pour ce ticket.", false);
            return;
        }
        new FactureView(
                v.idBs,
                v.getClient(),
                v.dateRaw != null ? v.dateRaw : LocalDate.now(),
                lignes,
                String.format("%.2f DH", v.totalRaw),
                v.getModePaiement(),
                v.getTypeVente()
        ).show();
    }

    // ── Chargement des lignes DBS pour un BS donné ────────────────────────────
    private List<String[]> loadLignesForBS(int idBs) {
        List<String[]> result = new ArrayList<>();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return result;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT p.designation, d.quantite, p.prix, " +
                            "       (d.quantite * p.prix) AS sous_total " +
                            "FROM dbs d " +
                            "JOIN produit p ON d.id_produit = p.id_produit " +
                            "WHERE d.id_bs = ? " +
                            "ORDER BY p.designation ASC"
            );
            ps.setInt(1, idBs);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                double prix = rs.getDouble("prix");
                int    qte  = rs.getInt("quantite");
                result.add(new String[]{
                        rs.getString("designation"),
                        String.valueOf(qte),
                        String.format("%.2f DH", prix),
                        String.format("%.2f DH", qte * prix)
                });
            }
            rs.close(); ps.close(); conn.close();
        } catch (SQLException e) {
            System.err.println("loadLignesForBS(" + idBs + "): " + e.getMessage());
        }
        return result;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS STYLE
    // ─────────────────────────────────────────────────────────────────────────

    /** Crée une cellule-badge selon la valeur (condition = texte 1 vs texte 2) */
    private Callback<TableColumn<VenteHistorique, String>,
            TableCell<VenteHistorique, String>> badgeCellFactory(
            final String condValue, final String label1, final String color1,
            final String label2,    final String color2) {
        return new Callback<TableColumn<VenteHistorique, String>,
                TableCell<VenteHistorique, String>>() {
            public TableCell<VenteHistorique, String> call(
                    TableColumn<VenteHistorique, String> c) {
                return new TableCell<VenteHistorique, String>() {
                    @Override
                    protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setGraphic(null); return; }
                        boolean cond = condValue.equals(v);
                        String  txt  = cond ? label1 : label2;
                        String  col  = cond ? color1 : color2;
                        Label lbl = new Label(txt);
                        lbl.setFont(Font.font("Georgia", 10));
                        lbl.setTextFill(Color.web(col));
                        lbl.setPadding(new Insets(3, 8, 3, 8));
                        lbl.setStyle(
                                "-fx-background-color: " + col + "20;" +
                                        "-fx-background-radius: 20;" +
                                        "-fx-border-color: "     + col + "55;" +
                                        "-fx-border-radius: 20; -fx-border-width: 1;"
                        );
                        setGraphic(lbl); setText(null);
                    }
                };
            }
        };
    }

    private Button filterBtn(String text) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", 12));
        b.setCursor(Cursor.HAND);
        setFilterBtnIdle(b);
        return b;
    }

    private void setFilterBtnActive(Button b) {
        b.setStyle(
                "-fx-background-color: linear-gradient(to right," +
                        ACCENT + "," + LAVENDER + ");" +
                        "-fx-text-fill: white; -fx-background-radius: 20;" +
                        "-fx-padding: 7 18 7 18; -fx-font-family: Georgia; -fx-font-size: 12;" +
                        "-fx-effect: dropshadow(gaussian,rgba(93,173,226,0.35),8,0.2,0,3);"
        );
    }

    private void setFilterBtnIdle(final Button b) {
        b.setStyle(
                "-fx-background-color: " + WHITE + "; -fx-text-fill: " + TEXT_MID + ";" +
                        "-fx-background-radius: 20; -fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20; -fx-border-width: 1;" +
                        "-fx-padding: 7 18 7 18; -fx-font-family: Georgia; -fx-font-size: 12;"
        );
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                b.setStyle(
                        "-fx-background-color: " + OFF_WHITE + "; -fx-text-fill: " + TEXT_DARK + ";" +
                                "-fx-background-radius: 20; -fx-border-color: " + ACCENT + ";" +
                                "-fx-border-radius: 20; -fx-border-width: 1;" +
                                "-fx-padding: 7 18 7 18; -fx-font-family: Georgia; -fx-font-size: 12;"
                );
            }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { setFilterBtnIdle(b); }
        });
    }

    private void styleDatePicker(DatePicker dp) {
        dp.setPrefHeight(38);
        dp.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12; -fx-background-radius: 12;" +
                        "-fx-font-family: Georgia; -fx-font-size: 12;"
        );
    }

    private void applyFieldStyle(TextField f) {
        f.setPrefHeight(38);
        f.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-text-fill: "        + TEXT_DARK + ";" +
                        "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12; -fx-border-width: 1.2;" +
                        "-fx-font-size: 12; -fx-font-family: Georgia; -fx-padding: 0 12 0 12;"
        );
    }

    private void addFocusStyle(final TextField f) {
        f.focusedProperty().addListener(new ChangeListener<Boolean>() {
            public void changed(ObservableValue<? extends Boolean> obs,
                                Boolean o, Boolean focused) {
                String base =
                        "-fx-background-color: " + FIELD_BG + "; -fx-text-fill: " + TEXT_DARK + ";" +
                                "-fx-prompt-text-fill: " + TEXT_LIGHT + "; -fx-background-radius: 12;" +
                                "-fx-border-radius: 12; -fx-border-width: 1.5;" +
                                "-fx-font-size: 12; -fx-font-family: Georgia; -fx-padding: 0 12 0 12;";
                f.setStyle(focused
                        ? base + "-fx-border-color: " + ACCENT + ";"
                        : base + "-fx-border-color: " + FIELD_BORDER + ";");
            }
        });
    }

    private Button buildActionButton(String text, final String c1, final String c2) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        b.setCursor(Cursor.HAND);
        final String normal =
                "-fx-background-color: linear-gradient(to right," + c1 + "," + c2 + ");" +
                        "-fx-text-fill: white; -fx-background-radius: 22; -fx-padding: 9 20 9 20;" +
                        "-fx-effect: dropshadow(gaussian,rgba(139,110,174,0.35),10,0.2,0,4);";
        final String hover =
                "-fx-background-color: linear-gradient(to right," + c1 + "CC," + c2 + "CC);" +
                        "-fx-text-fill: white; -fx-background-radius: 22; -fx-padding: 9 20 9 20;" +
                        "-fx-effect: dropshadow(gaussian,rgba(139,110,174,0.55),14,0.25,0,5);";
        b.setStyle(normal);
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                b.setStyle(hover);
                ScaleTransition sc = new ScaleTransition(Duration.millis(130), b);
                sc.setToX(1.03); sc.setToY(1.03); sc.play();
            }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                b.setStyle(normal);
                ScaleTransition sc = new ScaleTransition(Duration.millis(130), b);
                sc.setToX(1.0); sc.setToY(1.0); sc.play();
            }
        });
        return b;
    }

    private Button buildOutlineButton(String text, final String color) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        b.setCursor(Cursor.HAND);
        final String normal =
                "-fx-background-color: transparent; -fx-text-fill: " + color + ";" +
                        "-fx-border-color: " + color + "60; -fx-border-radius: 22;" +
                        "-fx-background-radius: 22; -fx-border-width: 1.4; -fx-padding: 8 18 8 18;";
        final String hover =
                "-fx-background-color: " + color + "14; -fx-text-fill: " + color + ";" +
                        "-fx-border-color: " + color + "; -fx-border-radius: 22;" +
                        "-fx-background-radius: 22; -fx-border-width: 1.4; -fx-padding: 8 18 8 18;";
        b.setStyle(normal);
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(hover); }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(normal); }
        });
        return b;
    }

    private Label emptyLabel(String msg) {
        Label l = new Label(msg);
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        l.setTextFill(Color.web(TEXT_LIGHT));
        return l;
    }

    private void showAlert(String title, String msg, boolean success) {
        Alert a = new Alert(
                success ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg);
        a.getDialogPane().setStyle(
                "-fx-background-color: " + WHITE + "; -fx-font-family: Georgia;");
        a.showAndWait();
    }
}