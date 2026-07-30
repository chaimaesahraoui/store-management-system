package views;

import database.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.beans.property.SimpleDoubleProperty;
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
import javafx.print.PrinterJob;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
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

public class CaisseView extends VBox {

    // ── Palette — identique aux autres vues ───────────────────────────────────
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

    // ── Modèle de ligne ───────────────────────────────────────────────────────
    public static class VenteItem {
        private final SimpleStringProperty ticketRef;
        private final SimpleStringProperty dateStr;
        private final SimpleStringProperty client;
        private final SimpleStringProperty typeVente;
        private final SimpleStringProperty modePaiement;
        private final SimpleStringProperty totalStr;
        private final double               totalRaw;
        private final int                  idBs;

        VenteItem(int idBs, String date, String client,
                  String typeVente, String modePaiement, double total) {
            this.idBs         = idBs;
            this.ticketRef    = new SimpleStringProperty(
                    "BS-" + String.format("%05d", idBs));
            this.dateStr      = new SimpleStringProperty(date);
            this.client       = new SimpleStringProperty(client);
            this.typeVente    = new SimpleStringProperty(typeVente);
            this.modePaiement = new SimpleStringProperty(modePaiement);
            this.totalRaw     = total;
            this.totalStr     = new SimpleStringProperty(
                    String.format("%.2f DH", total));
        }

        public String getTicketRef()    { return ticketRef.get(); }
        public String getDateStr()      { return dateStr.get(); }
        public String getClient()       { return client.get(); }
        public String getTypeVente()    { return typeVente.get(); }
        public String getModePaiement() { return modePaiement.get(); }
        public String getTotalStr()     { return totalStr.get(); }
        public double getTotalRaw()     { return totalRaw; }
        public int    getIdBs()         { return idBs; }
    }

    // ── Composants ────────────────────────────────────────────────────────────
    private TableView<VenteItem>        table;
    private final ObservableList<VenteItem> allData     = FXCollections.observableArrayList();
    private final ObservableList<VenteItem> displayData = FXCollections.observableArrayList();
    private TextField                   searchField;

    // Stat labels
    private Label lblEspecesMontant, lblEspecesNb;
    private Label lblCarteMontant,   lblCarteNb;
    private Label lblLigneMontant,   lblLigneNb;
    private Label lblTotalMontant,   lblTotalNb;

    // Filtre actif
    private LocalDate currentDebut = LocalDate.now();
    private LocalDate currentFin   = LocalDate.now();
    private String    currentFilter = "Aujourd'hui";

    // Boutons filtre (pour le style actif/inactif)
    private Button btnFiltreAujourdhui;
    private Button btnFiltresSemaine;
    private Button btnFiltreMois;

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public CaisseView() {
        buildUI();
        applyDateFilter("Aujourd'hui");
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

        Circle iconBg = new Circle(20, Color.web(SUCCESS, 0.20));
        Label iconLbl = new Label("\uD83D\uDCB0");
        iconLbl.setFont(Font.font("System", 16));
        StackPane iconPane = new StackPane(iconBg, iconLbl);
        iconPane.setMaxSize(40, 40);

        VBox titleBox = new VBox(3);
        Label title = new Label("Caisse — Tableau de Bord Financier");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label(
                "Suivi des encaissements · Règle : Espèces = Vente en magasin uniquement");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        HBox leftBlock = new HBox(14, iconPane, titleBox);
        leftBlock.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Date aujourd'hui
        Label dateLbl = new Label(LocalDate.now()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        dateLbl.setFont(Font.font("Georgia", 11));
        dateLbl.setTextFill(Color.web(TEXT_LIGHT));
        dateLbl.setPadding(new Insets(6, 14, 6, 14));
        dateLbl.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;"
        );

        header.getChildren().addAll(leftBlock, spacer, dateLbl);
        return header;
    }

    // ── Corps défilable ───────────────────────────────────────────────────────
    private ScrollPane buildScrollBody() {
        VBox body = new VBox(20);
        body.setPadding(new Insets(22, 26, 26, 26));
        body.setStyle("-fx-background-color: " + BG_MAIN + ";");

        body.getChildren().addAll(
                buildStatCards(),
                buildFilterBar(),
                buildTableCard(),
                buildFooterBar()
        );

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
    //  CARTES STATISTIQUES
    // ─────────────────────────────────────────────────────────────────────────
    private GridPane buildStatCards() {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(0);

        for (int i = 0; i < 4; i++) {
            javafx.scene.layout.ColumnConstraints cc =
                    new javafx.scene.layout.ColumnConstraints();
            cc.setPercentWidth(25);
            cc.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(cc);
        }

        // Créer les 4 cartes et stocker les labels
        VBox cardEspeces = buildStatCard(
                "\uD83D\uDCB5  Recette Caisse",
                "Espèces · Vente en magasin",
                SUCCESS, "#F0FFF6");
        lblEspecesMontant = (Label) ((VBox) cardEspeces.getChildren().get(2)).getChildren().get(0);
        lblEspecesNb      = (Label) ((VBox) cardEspeces.getChildren().get(2)).getChildren().get(1);

        VBox cardCarte = buildStatCard(
                "\uD83D\uDCB3  Carte Bancaire",
                "Paiements par carte",
                INFO, "#F0F8FF");
        lblCarteMontant = (Label) ((VBox) cardCarte.getChildren().get(2)).getChildren().get(0);
        lblCarteNb      = (Label) ((VBox) cardCarte.getChildren().get(2)).getChildren().get(1);

        VBox cardLigne = buildStatCard(
                "\uD83C\uDF10  Commandes en Ligne",
                "Ventes hors magasin",
                LAVENDER, "#F5F0FF");
        lblLigneMontant = (Label) ((VBox) cardLigne.getChildren().get(2)).getChildren().get(0);
        lblLigneNb      = (Label) ((VBox) cardLigne.getChildren().get(2)).getChildren().get(1);

        VBox cardTotal = buildStatCard(
                "\uD83D\uDCC8  Chiffre d'Affaires",
                "Toutes ventes confondues",
                BLUSH_PINK, "#FFF0F8");
        lblTotalMontant = (Label) ((VBox) cardTotal.getChildren().get(2)).getChildren().get(0);
        lblTotalNb      = (Label) ((VBox) cardTotal.getChildren().get(2)).getChildren().get(1);

        grid.add(cardEspeces, 0, 0);
        grid.add(cardCarte,   1, 0);
        grid.add(cardLigne,   2, 0);
        grid.add(cardTotal,   3, 0);

        return grid;
    }

    /**
     * Construit une carte statistique.
     * Structure interne :
     *   children[0] = Rectangle accent (5px)
     *   children[1] = Label titre
     *   children[2] = VBox contentBox
     *       contentBox.children[0] = Label montant (grand)
     *       contentBox.children[1] = Label nombre (petit)
     */
    private VBox buildStatCard(String title, String subtitle,
                               String accentHex, String bgTint) {
        final VBox card = new VBox(0);
        card.setPadding(new Insets(18, 20, 18, 20));
        card.setCursor(Cursor.DEFAULT);
        final String base =
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + bgTint + ";" +
                        "-fx-border-radius: 16;" +
                        "-fx-border-width: 1.5;";
        card.setStyle(base);

        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(accentHex, 0.20));
        sh.setRadius(16); sh.setOffsetY(5); sh.setSpread(0.02);
        card.setEffect(sh);

        // Barre accent
        Rectangle bar = new Rectangle(32, 3);
        bar.setArcWidth(3); bar.setArcHeight(3);
        bar.setFill(Color.web(accentHex));
        VBox.setMargin(bar, new Insets(0, 0, 10, 0));

        // Titre
        Label lTitle = new Label(title);
        lTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 10));
        lTitle.setTextFill(Color.web(TEXT_LIGHT));
        VBox.setMargin(lTitle, new Insets(0, 0, 2, 0));

        // Contenu (montant + nb)
        VBox contentBox = new VBox(2);
        Label lMontant = new Label("0.00 DH");
        lMontant.setFont(Font.font("Georgia", FontWeight.BOLD, 22));
        lMontant.setTextFill(Color.web(TEXT_DARK));

        Label lNb = new Label("0 opération(s)");
        lNb.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        lNb.setTextFill(Color.web(accentHex));
        contentBox.getChildren().addAll(lMontant, lNb);

        card.getChildren().addAll(bar, lTitle, contentBox);

        // Hover
        card.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                ScaleTransition sc = new ScaleTransition(Duration.millis(150), card);
                sc.setToX(1.025); sc.setToY(1.025); sc.play();
            }
        });
        card.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                ScaleTransition sc = new ScaleTransition(Duration.millis(150), card);
                sc.setToX(1.0); sc.setToY(1.0); sc.play();
            }
        });

        return card;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  BARRE DE FILTRES
    // ─────────────────────────────────────────────────────────────────────────
    private HBox buildFilterBar() {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);

        // Boutons filtre date
        btnFiltreAujourdhui = filterButton("Aujourd'hui");
        btnFiltresSemaine   = filterButton("Cette semaine");
        btnFiltreMois       = filterButton("Ce mois");

        btnFiltreAujourdhui.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter("Aujourd'hui"); }
        });
        btnFiltresSemaine.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter("Cette semaine"); }
        });
        btnFiltreMois.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter("Ce mois"); }
        });

        // Actualiser
        Button btnRefresh = buildOutlineButton("↻  Actualiser", DEEP_LAVENDER);
        btnRefresh.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { applyDateFilter(currentFilter); }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Recherche
        searchField = new TextField();
        searchField.setPromptText("Rechercher par N° ticket ou client...");
        searchField.setPrefWidth(280);
        applyFieldStyle(searchField);
        addFocusStyle(searchField);
        searchField.textProperty().addListener(new ChangeListener<String>() {
            public void changed(ObservableValue<? extends String> obs,
                                String o, String nw) { applySearch(nw); }
        });

        bar.getChildren().addAll(
                btnFiltreAujourdhui, btnFiltresSemaine, btnFiltreMois,
                btnRefresh, spacer, searchField
        );
        return bar;
    }

    private Button filterButton(String text) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", 12));
        b.setCursor(Cursor.HAND);
        applyFilterBtnIdle(b);
        return b;
    }

    private void applyFilterBtnActive(Button b) {
        b.setStyle(
                "-fx-background-color: linear-gradient(to right," + BLUSH_PINK + "," + LAVENDER + ");" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 20;" +
                        "-fx-padding: 7 18 7 18;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-font-size: 12;" +
                        "-fx-effect: dropshadow(gaussian,rgba(201,184,232,0.35),8,0.2,0,3);"
        );
    }

    private void applyFilterBtnIdle(final Button b) {
        b.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-text-fill: "        + TEXT_MID + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;" +
                        "-fx-padding: 7 18 7 18;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-font-size: 12;"
        );
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                b.setStyle(
                        "-fx-background-color: " + OFF_WHITE + ";" +
                                "-fx-text-fill: "        + TEXT_DARK + ";" +
                                "-fx-background-radius: 20;" +
                                "-fx-border-color: "     + LAVENDER + ";" +
                                "-fx-border-radius: 20;" +
                                "-fx-border-width: 1;" +
                                "-fx-padding: 7 18 7 18;" +
                                "-fx-font-family: Georgia;" +
                                "-fx-font-size: 12;"
                );
            }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { applyFilterBtnIdle(b); }
        });
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  TABLEAU DES OPÉRATIONS
    // ─────────────────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private VBox buildTableCard() {
        VBox card = new VBox(0);
        card.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.18));
        sh.setRadius(18); sh.setOffsetY(6); sh.setSpread(0.02);
        card.setEffect(sh);

        // Bandeau
        HBox cardHeader = new HBox();
        cardHeader.setPadding(new Insets(14, 20, 12, 20));
        cardHeader.setStyle(
                "-fx-background-color: linear-gradient(to right,#FFF0F8,#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Opérations de la période");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));
        cardHeader.getChildren().add(hTitle);

        // TableView
        table = new TableView<>(displayData);
        table.setEditable(false);
        table.setPrefHeight(340);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(emptyLabel("Aucune opération pour cette période."));
        table.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-table-cell-border-color: transparent;"
        );

        // Colonne Ticket
        TableColumn<VenteItem, String> colTicket = new TableColumn<>("\uD83E\uDDFE  Ticket");
        colTicket.setCellValueFactory(new PropertyValueFactory<>("ticketRef"));
        colTicket.setMaxWidth(120);
        colTicket.setStyle("-fx-alignment: CENTER;");
        colTicket.setCellFactory(new Callback<TableColumn<VenteItem, String>,
                TableCell<VenteItem, String>>() {
            public TableCell<VenteItem, String> call(TableColumn<VenteItem, String> c) {
                return new TableCell<VenteItem, String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setGraphic(null); return; }
                        Label chip = new Label(v);
                        chip.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
                        chip.setTextFill(Color.web(DEEP_LAVENDER));
                        chip.setPadding(new Insets(3, 10, 3, 10));
                        chip.setStyle(
                                "-fx-background-color: " + LAVENDER + "20;" +
                                        "-fx-background-radius: 20;" +
                                        "-fx-border-color: " + LAVENDER + "50;" +
                                        "-fx-border-radius: 20; -fx-border-width: 1;"
                        );
                        setGraphic(chip); setText(null);
                        setAlignment(Pos.CENTER);
                    }
                };
            }
        });

        // Colonne Date
        TableColumn<VenteItem, String> colDate = new TableColumn<>("Date");
        colDate.setCellValueFactory(new PropertyValueFactory<>("dateStr"));
        colDate.setMaxWidth(110);
        colDate.setStyle("-fx-alignment: CENTER;");

        // Colonne Client
        TableColumn<VenteItem, String> colClient = new TableColumn<>("Client");
        colClient.setCellValueFactory(new PropertyValueFactory<>("client"));

        // Colonne Type de vente
        TableColumn<VenteItem, String> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(new PropertyValueFactory<>("typeVente"));
        colType.setCellFactory(new Callback<TableColumn<VenteItem, String>,
                TableCell<VenteItem, String>>() {
            public TableCell<VenteItem, String> call(TableColumn<VenteItem, String> c) {
                return new TableCell<VenteItem, String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setGraphic(null); return; }
                        boolean enLigne = "Commande en ligne".equals(v);
                        Label lbl = new Label(enLigne ? "\uD83C\uDF10 En ligne" : "\uD83C\uDFEA Magasin");
                        lbl.setFont(Font.font("Georgia", 11));
                        String col = enLigne ? LAVENDER : SUCCESS;
                        lbl.setTextFill(Color.web(col));
                        lbl.setPadding(new Insets(3, 10, 3, 10));
                        lbl.setStyle(
                                "-fx-background-color: " + col + "20;" +
                                        "-fx-background-radius: 20;" +
                                        "-fx-border-color: " + col + "50;" +
                                        "-fx-border-radius: 20; -fx-border-width: 1;"
                        );
                        setGraphic(lbl); setText(null);
                    }
                };
            }
        });

        // Colonne Mode de paiement
        TableColumn<VenteItem, String> colMode = new TableColumn<>("Paiement");
        colMode.setCellValueFactory(new PropertyValueFactory<>("modePaiement"));
        colMode.setCellFactory(new Callback<TableColumn<VenteItem, String>,
                TableCell<VenteItem, String>>() {
            public TableCell<VenteItem, String> call(TableColumn<VenteItem, String> c) {
                return new TableCell<VenteItem, String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setGraphic(null); return; }
                        boolean carte = "Carte bancaire".equals(v);
                        Label lbl = new Label(carte ? "\uD83D\uDCB3 Carte" : "\uD83D\uDCB5 Espèces");
                        lbl.setFont(Font.font("Georgia", 11));
                        String col = carte ? INFO : WARNING_COLOR;
                        lbl.setTextFill(Color.web(col));
                        lbl.setPadding(new Insets(3, 10, 3, 10));
                        lbl.setStyle(
                                "-fx-background-color: " + col + "20;" +
                                        "-fx-background-radius: 20;" +
                                        "-fx-border-color: " + col + "50;" +
                                        "-fx-border-radius: 20; -fx-border-width: 1;"
                        );
                        setGraphic(lbl); setText(null);
                    }
                };
            }
        });

        // Colonne Total
        TableColumn<VenteItem, String> colTotal = new TableColumn<>("Total");
        colTotal.setCellValueFactory(new PropertyValueFactory<>("totalStr"));
        colTotal.setMaxWidth(120);
        colTotal.setStyle("-fx-alignment: CENTER-RIGHT;");
        colTotal.setCellFactory(new Callback<TableColumn<VenteItem, String>,
                TableCell<VenteItem, String>>() {
            public TableCell<VenteItem, String> call(TableColumn<VenteItem, String> c) {
                return new TableCell<VenteItem, String>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); return; }
                        Label lbl = new Label(v);
                        lbl.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
                        lbl.setTextFill(Color.web(DEEP_LAVENDER));
                        setGraphic(lbl); setText(null);
                        setAlignment(Pos.CENTER_RIGHT);
                    }
                };
            }
        });

        table.getColumns().addAll(
                colTicket, colDate, colClient, colType, colMode, colTotal);

        // Style des lignes
        table.setRowFactory(new Callback<TableView<VenteItem>, TableRow<VenteItem>>() {
            public TableRow<VenteItem> call(TableView<VenteItem> t) {
                final TableRow<VenteItem> row = new TableRow<VenteItem>() {
                    @Override protected void updateItem(VenteItem item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setStyle("-fx-background-color: transparent;");
                        } else {
                            // Vert clair pour espèces
                            boolean isCaisse = "Vente en magasin".equals(item.getTypeVente())
                                    && "Espèces".equals(item.getModePaiement());
                            setStyle(
                                    "-fx-background-color: " +
                                            (isCaisse ? "#F0FFF6" : (getIndex() % 2 == 0 ? "#FDFAFF" : WHITE)) +
                                            "; -fx-font-family: Georgia; -fx-font-size: 12px;"
                            );
                        }
                    }
                };
                row.setOnMouseEntered(new EventHandler<MouseEvent>() {
                    public void handle(MouseEvent e) {
                        if (!row.isEmpty())
                            row.setStyle("-fx-background-color: #FFF0F8;" +
                                    "-fx-font-family: Georgia; -fx-font-size: 12px;");
                    }
                });
                row.setOnMouseExited(new EventHandler<MouseEvent>() {
                    public void handle(MouseEvent e) {
                        if (!row.isEmpty() && row.getItem() != null) {
                            boolean isCaisse =
                                    "Vente en magasin".equals(row.getItem().getTypeVente())
                                            && "Espèces".equals(row.getItem().getModePaiement());
                            row.setStyle(
                                    "-fx-background-color: " +
                                            (isCaisse ? "#F0FFF6" : (row.getIndex() % 2 == 0 ? "#FDFAFF" : WHITE)) +
                                            "; -fx-font-family: Georgia; -fx-font-size: 12px;"
                            );
                        }
                    }
                });
                return row;
            }
        });

        VBox wrap = new VBox(table);
        wrap.setPadding(new Insets(10, 14, 14, 14));
        VBox.setVgrow(table, Priority.ALWAYS);

        card.getChildren().addAll(cardHeader, wrap);
        return card;
    }

    // ── Barre de pied (bouton Clôture) ────────────────────────────────────────
    private HBox buildFooterBar() {
        HBox bar = new HBox();
        bar.setAlignment(Pos.CENTER_RIGHT);

        Button btnCloture = buildActionButton(
                "\uD83D\uDCCB  Clôturer la Caisse", SUCCESS, DEEP_LAVENDER);
        btnCloture.setPrefHeight(44);
        btnCloture.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { openClotureDialog(); }
        });

        bar.getChildren().add(btnCloture);
        return bar;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CHARGEMENT DONNÉES
    // ─────────────────────────────────────────────────────────────────────────
    private void loadData(LocalDate debut, LocalDate fin) {
        allData.clear();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) { updateStats(); applySearch(""); return; }
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT b.id_bs, b.date_bs, " +
                            "       COALESCE(c.nom, 'Client de passage') AS nom_client, " +
                            "       COALESCE(b.type_vente, 'Vente en magasin') AS type_vente, " +
                            "       COALESCE(b.mode_paiement, 'Esp\u00e8ces') AS mode_paiement, " +
                            "       COALESCE(SUM(d.quantite * p.prix), 0.00) AS total_bs " +
                            "FROM bs b " +
                            "LEFT JOIN client c ON b.id_client = c.id_client " +
                            "LEFT JOIN dbs d ON b.id_bs = d.id_bs " +
                            "LEFT JOIN produit p ON d.id_produit = p.id_produit " +
                            "WHERE b.date_bs BETWEEN ? AND ? " +
                            "GROUP BY b.id_bs, b.date_bs, c.nom, b.type_vente, b.mode_paiement " +
                            "ORDER BY b.id_bs DESC"
            );
            ps.setDate(1, java.sql.Date.valueOf(debut));
            ps.setDate(2, java.sql.Date.valueOf(fin));
            ResultSet rs = ps.executeQuery();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            while (rs.next()) {
                java.sql.Date sqlDate = rs.getDate("date_bs");
                String dateFormatted = (sqlDate != null)
                        ? sqlDate.toLocalDate().format(fmt) : "\u2014";
                allData.add(new VenteItem(
                        rs.getInt("id_bs"),
                        dateFormatted,
                        rs.getString("nom_client"),
                        rs.getString("type_vente"),
                        rs.getString("mode_paiement"),
                        rs.getDouble("total_bs")
                ));
            }
            rs.close(); ps.close(); conn.close();
        } catch (SQLException e) {
            System.err.println("CaisseView loadData: " + e.getMessage());
            if (e.getMessage() != null && e.getMessage().contains("Unknown column")) {
                showAlert(
                        "Mise à jour requise",
                        "Les colonnes type_vente et mode_paiement n'existent pas encore.\n" +
                                "Veuillez ex\u00e9cuter le script SQL fourni dans la documentation.",
                        false);
            }
        }
        applySearch(searchField != null ? searchField.getText() : "");
        updateStats();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  LOGIQUE FILTRE + RECHERCHE
    // ─────────────────────────────────────────────────────────────────────────
    private void applyDateFilter(String filterName) {
        currentFilter = filterName;
        LocalDate today = LocalDate.now();

        switch (filterName) {
            case "Aujourd'hui":
                currentDebut = today;
                currentFin   = today;
                break;
            case "Cette semaine":
                currentDebut = today.with(DayOfWeek.MONDAY);
                currentFin   = today;
                break;
            case "Ce mois":
                currentDebut = today.withDayOfMonth(1);
                currentFin   = today;
                break;
            default:
                currentDebut = today;
                currentFin   = today;
        }

        // Mettre à jour le style des boutons filtre
        applyFilterBtnIdle(btnFiltreAujourdhui);
        applyFilterBtnIdle(btnFiltresSemaine);
        applyFilterBtnIdle(btnFiltreMois);
        if ("Aujourd'hui".equals(filterName))    applyFilterBtnActive(btnFiltreAujourdhui);
        if ("Cette semaine".equals(filterName))  applyFilterBtnActive(btnFiltresSemaine);
        if ("Ce mois".equals(filterName))        applyFilterBtnActive(btnFiltreMois);

        loadData(currentDebut, currentFin);
    }

    private void applySearch(String keyword) {
        displayData.clear();
        String lower = (keyword == null) ? "" : keyword.trim().toLowerCase();
        for (VenteItem v : allData) {
            if (lower.isEmpty() ||
                    v.getTicketRef().toLowerCase().contains(lower) ||
                    v.getClient().toLowerCase().contains(lower)) {
                displayData.add(v);
            }
        }
        if (table != null) table.setItems(displayData);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CALCUL DES STATISTIQUES
    //  Règle métier :
    //   Espèces   = Vente en magasin + Espèces
    //   Carte     = Vente en magasin + Carte bancaire
    //   En ligne  = Commande en ligne (quel que soit le mode)
    // ─────────────────────────────────────────────────────────────────────────
    private void updateStats() {
        double especesMontant = 0, carteMontant = 0, ligneMontant = 0, totalMontant = 0;
        int    especesNb      = 0, carteNb      = 0, ligneNb      = 0, totalNb      = 0;

        for (VenteItem v : allData) {
            totalMontant += v.getTotalRaw();
            totalNb++;
            String tv = v.getTypeVente();
            String mp = v.getModePaiement();

            if ("Vente en magasin".equals(tv) && "Esp\u00e8ces".equals(mp)) {
                especesMontant += v.getTotalRaw(); especesNb++;
            } else if ("Vente en magasin".equals(tv) && "Carte bancaire".equals(mp)) {
                carteMontant   += v.getTotalRaw(); carteNb++;
            } else if ("Commande en ligne".equals(tv)) {
                ligneMontant   += v.getTotalRaw(); ligneNb++;
            }
        }

        if (lblEspecesMontant != null) {
            lblEspecesMontant.setText(String.format("%.2f DH", especesMontant));
            lblEspecesNb     .setText(especesNb + " vente" + (especesNb > 1 ? "s" : ""));
        }
        if (lblCarteMontant != null) {
            lblCarteMontant.setText(String.format("%.2f DH", carteMontant));
            lblCarteNb     .setText(carteNb + " paiement" + (carteNb > 1 ? "s" : ""));
        }
        if (lblLigneMontant != null) {
            lblLigneMontant.setText(String.format("%.2f DH", ligneMontant));
            lblLigneNb     .setText(ligneNb + " commande" + (ligneNb > 1 ? "s" : ""));
        }
        if (lblTotalMontant != null) {
            lblTotalMontant.setText(String.format("%.2f DH", totalMontant));
            lblTotalNb     .setText(totalNb + " op\u00e9ration" + (totalNb > 1 ? "s" : ""));
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CLÔTURE DE CAISSE (dialog — ne modifie pas la DB)
    // ─────────────────────────────────────────────────────────────────────────
    private void openClotureDialog() {
        // Calculer les totaux
        double especesMontant = 0, carteMontant = 0, ligneMontant = 0, totalMontant = 0;
        int    especesNb = 0, carteNb = 0, ligneNb = 0, totalNb = 0;
        for (VenteItem v : allData) {
            totalMontant += v.getTotalRaw(); totalNb++;
            String tv = v.getTypeVente(), mp = v.getModePaiement();
            if ("Vente en magasin".equals(tv) && "Esp\u00e8ces".equals(mp)) {
                especesMontant += v.getTotalRaw(); especesNb++;
            } else if ("Vente en magasin".equals(tv) && "Carte bancaire".equals(mp)) {
                carteMontant   += v.getTotalRaw(); carteNb++;
            } else if ("Commande en ligne".equals(tv)) {
                ligneMontant   += v.getTotalRaw(); ligneNb++;
            }
        }

        final Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Cl\u00f4ture de Caisse");
        dialog.setResizable(false);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: " + WHITE + ";");

        // Bande supérieure
        Rectangle topBar = new Rectangle(520, 5);
        topBar.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(SUCCESS)), new Stop(1, Color.web(LAVENDER))));

        // En-tête
        VBox headerBox = new VBox(4);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setPadding(new Insets(18, 20, 14, 20));
        headerBox.setStyle("-fx-background-color: " + OFF_WHITE + ";");
        Label hTitle = new Label("CL\u00d4TURE DE CAISSE");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 18));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));
        Label hPeriod = new Label(periodLabel());
        hPeriod.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        hPeriod.setTextFill(Color.web(TEXT_LIGHT));
        headerBox.getChildren().addAll(hTitle, hPeriod);

        Label sep1 = clotureHLine();

        // Section encaissements
        VBox encaissements = new VBox(6);
        encaissements.setPadding(new Insets(14, 24, 12, 24));
        Label encLabel = new Label("ENCAISSEMENTS");
        encLabel.setFont(Font.font("Georgia", FontWeight.BOLD, 9));
        encLabel.setTextFill(Color.web(TEXT_LIGHT));
        encLabel.setStyle("-fx-letter-spacing: 2;");

        encaissements.getChildren().addAll(
                encLabel,
                clotureRow("\uD83D\uDCB5 Ventes Esp\u00e8ces (magasin)",
                        especesNb, especesMontant, SUCCESS, true),
                clotureRow("\uD83D\uDCB3 Paiements Carte bancaire",
                        carteNb,   carteMontant,   INFO,    false)
        );

        Label sep2 = clotureHLine();

        // Section commandes en ligne
        VBox enLigne = new VBox(6);
        enLigne.setPadding(new Insets(12, 24, 12, 24));
        Label ligneLabel = new Label("COMMANDES EN LIGNE");
        ligneLabel.setFont(Font.font("Georgia", FontWeight.BOLD, 9));
        ligneLabel.setTextFill(Color.web(TEXT_LIGHT));
        ligneLabel.setStyle("-fx-letter-spacing: 2;");
        enLigne.getChildren().addAll(
                ligneLabel,
                clotureRow("\uD83C\uDF10 Commandes en ligne",
                        ligneNb, ligneMontant, LAVENDER, false)
        );

        Label sep3 = clotureHLine();

        // Totaux récapitulatifs
        VBox totaux = new VBox(8);
        totaux.setPadding(new Insets(14, 24, 14, 24));
        totaux.setStyle("-fx-background-color: " + OFF_WHITE + ";");

        HBox rowRecette = clotureBigRow("Recette Caisse (esp\u00e8ces uniquement)",
                especesMontant, SUCCESS);
        HBox rowCA = clotureBigRow("Chiffre d'Affaires Total",
                totalMontant, DEEP_LAVENDER);
        totaux.getChildren().addAll(rowRecette, rowCA);

        Label sep4 = clotureHLine();

        // Pied
        HBox footer = new HBox();
        footer.setPadding(new Insets(10, 24, 14, 24));
        footer.setAlignment(Pos.CENTER_LEFT);
        String time = java.time.LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss"));
        Label footLbl = new Label("Cl\u00f4tur\u00e9 par : Administrateur   \u00b7   " + time);
        footLbl.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        footLbl.setTextFill(Color.web(TEXT_LIGHT));
        footer.getChildren().add(footLbl);

        // Boutons
        HBox btnBar = new HBox(10);
        btnBar.setPadding(new Insets(12, 20, 14, 20));
        btnBar.setAlignment(Pos.CENTER_RIGHT);
        btnBar.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-width: 1 0 0 0;"
        );

        final VBox printableContent = new VBox(0,
                headerBox, sep1, encaissements, sep2, enLigne, sep3, totaux, sep4, footer);

        Button btnPrint = buildActionButton(
                "\uD83D\uDDB6  Imprimer", BLUSH_PINK, LAVENDER);
        btnPrint.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                PrinterJob job = PrinterJob.createPrinterJob();
                if (job == null) return;
                if (job.showPrintDialog(dialog)) {
                    if (job.printPage(printableContent)) job.endJob();
                }
            }
        });

        Button btnClose = buildOutlineButton("\u2715  Fermer", DEEP_LAVENDER);
        btnClose.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { dialog.close(); }
        });

        btnBar.getChildren().addAll(btnPrint, btnClose);

        root.getChildren().addAll(topBar, printableContent, btnBar);

        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.30)); sh.setRadius(20);
        root.setEffect(sh);

        Scene scene = new Scene(root, 520, 480);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    // ── Helpers clôture ───────────────────────────────────────────────────────
    private String periodLabel() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        if (currentDebut.equals(currentFin))
            return "P\u00e9riode : " + currentDebut.format(fmt);
        return "P\u00e9riode : " + currentDebut.format(fmt)
                + " \u2014 " + currentFin.format(fmt);
    }

    private Label clotureHLine() {
        Label l = new Label();
        l.setMaxWidth(Double.MAX_VALUE);
        l.setPrefHeight(1);
        l.setStyle("-fx-background-color: " + FIELD_BORDER + ";");
        VBox.setMargin(l, new Insets(0));
        return l;
    }

    private HBox clotureRow(String label, int nb, double montant,
                            String accentHex, boolean bold) {
        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(4, 0, 4, 0));

        Label lbl = new Label(label);
        lbl.setFont(Font.font("Georgia",
                bold ? FontWeight.BOLD : FontWeight.NORMAL, 12));
        lbl.setTextFill(Color.web(TEXT_DARK));

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);

        Label nbLbl = new Label(nb + " op.");
        nbLbl.setFont(Font.font("Georgia", 11));
        nbLbl.setTextFill(Color.web(TEXT_LIGHT));
        nbLbl.setPrefWidth(70);
        nbLbl.setAlignment(Pos.CENTER_RIGHT);

        Label amtLbl = new Label(String.format("%.2f DH", montant));
        amtLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        amtLbl.setTextFill(Color.web(accentHex));
        amtLbl.setPrefWidth(110);
        amtLbl.setAlignment(Pos.CENTER_RIGHT);

        row.getChildren().addAll(lbl, sp, nbLbl, amtLbl);
        return row;
    }

    private HBox clotureBigRow(String label, double montant, String accentHex) {
        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(6, 0, 6, 0));

        Label lbl = new Label(label);
        lbl.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        lbl.setTextFill(Color.web(TEXT_DARK));

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);

        Label amtLbl = new Label(String.format("%.2f DH", montant));
        amtLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 16));
        amtLbl.setTextFill(Color.web(accentHex));
        amtLbl.setPadding(new Insets(4, 12, 4, 12));
        amtLbl.setStyle(
                "-fx-background-color: " + accentHex + "18;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: "     + accentHex + "44;" +
                        "-fx-border-radius: 14; -fx-border-width: 1;"
        );

        row.getChildren().addAll(lbl, sp, amtLbl);
        return row;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS DE STYLE
    // ─────────────────────────────────────────────────────────────────────────
    private Label emptyLabel(String msg) {
        Label l = new Label(msg);
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        l.setTextFill(Color.web(TEXT_LIGHT));
        return l;
    }

    private void applyFieldStyle(TextField f) {
        f.setPrefHeight(40);
        f.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-text-fill: "        + TEXT_DARK + ";" +
                        "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12; -fx-border-width: 1.2;" +
                        "-fx-font-size: 12; -fx-font-family: Georgia;" +
                        "-fx-padding: 0 12 0 12;"
        );
    }

    private void addFocusStyle(final TextField f) {
        f.focusedProperty().addListener(new ChangeListener<Boolean>() {
            public void changed(ObservableValue<? extends Boolean> obs,
                                Boolean o, Boolean focused) {
                String base =
                        "-fx-background-color: " + FIELD_BG + ";" +
                                "-fx-text-fill: " + TEXT_DARK + ";" +
                                "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                                "-fx-background-radius: 12;" +
                                "-fx-border-radius: 12; -fx-border-width: 1.5;" +
                                "-fx-font-size: 12; -fx-font-family: Georgia;" +
                                "-fx-padding: 0 12 0 12;";
                f.setStyle(focused
                        ? base + "-fx-border-color: " + BLUSH_PINK + ";"
                        : base + "-fx-border-color: " + FIELD_BORDER + ";");
            }
        });
    }

    private Button buildActionButton(String text,
                                     final String c1, final String c2) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        b.setCursor(Cursor.HAND);
        final String normal =
                "-fx-background-color: linear-gradient(to right," + c1 + "," + c2 + ");" +
                        "-fx-text-fill: white; -fx-background-radius: 22;" +
                        "-fx-padding: 10 22 10 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(139,110,174,0.35),12,0.2,0,4);";
        final String hover =
                "-fx-background-color: linear-gradient(to right," + c1 + "CC," + c2 + "CC);" +
                        "-fx-text-fill: white; -fx-background-radius: 22;" +
                        "-fx-padding: 10 22 10 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(139,110,174,0.55),16,0.25,0,5);";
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
                        "-fx-background-radius: 22; -fx-border-width: 1.4;" +
                        "-fx-padding: 9 20 9 20;";
        final String hover =
                "-fx-background-color: " + color + "14; -fx-text-fill: " + color + ";" +
                        "-fx-border-color: " + color + "; -fx-border-radius: 22;" +
                        "-fx-background-radius: 22; -fx-border-width: 1.4;" +
                        "-fx-padding: 9 20 9 20;";
        b.setStyle(normal);
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(hover); }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(normal); }
        });
        return b;
    }

    private void showAlert(String title, String msg, boolean success) {
        Alert a = new Alert(success ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg);
        a.getDialogPane().setStyle(
                "-fx-background-color: " + WHITE + "; -fx-font-family: Georgia;");
        a.showAndWait();
    }
}