package views;

import database.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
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
import javafx.scene.Group;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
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
import javafx.util.Callback;
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

public class BEView extends VBox {

    // ── Palette identique aux autres vues ─────────────────────────────────────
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
    private static final String WARNING_COLOR = "#F5A97F";
    // Accent propre aux entrées : bleu ciel doux
    private static final String ACCENT        = "#5DADE2";
    private static final String ACCENT_LIGHT  = "#EBF5FB";

    // ─────────────────────────────────────────────────────────────────────────
    //  MODÈLES INTERNES
    // ─────────────────────────────────────────────────────────────────────────

    /** Item affiché dans le ComboBox Fournisseur */
    private static class FournisseurItem {
        final int    id;
        final String nom;
        FournisseurItem(int id, String nom) { this.id = id; this.nom = nom; }
        public String toString() { return id + "  —  " + nom; }
    }

    /** Item affiché dans le ComboBox Produit */
    private static class ProduitItem {
        final int    id;
        final String designation;
        final double prix;
        int          qteStock;
        ProduitItem(int id, String designation, double prix, int qteStock) {
            this.id = id; this.designation = designation;
            this.prix = prix; this.qteStock = qteStock;
        }
        public String toString() { return id + "  —  " + designation; }
    }

    /** Ligne dans le tableau du panier courant */
    public static class LigneEntree {
        private final SimpleIntegerProperty idProduit;
        private final SimpleStringProperty  produit;
        private final SimpleIntegerProperty quantite;
        private final SimpleStringProperty  prixUnit;
        private final SimpleStringProperty  sousTotal;
        private final double                prixUnitRaw;

        LigneEntree(int idProduit, String produit, int quantite, double prix) {
            this.idProduit  = new SimpleIntegerProperty(idProduit);
            this.produit    = new SimpleStringProperty(produit);
            this.quantite   = new SimpleIntegerProperty(quantite);
            this.prixUnitRaw = prix;
            this.prixUnit   = new SimpleStringProperty(
                    String.format("%.2f DH", prix));
            this.sousTotal  = new SimpleStringProperty(
                    String.format("%.2f DH", quantite * prix));
        }

        public int    getIdProduit()  { return idProduit.get(); }
        public String getProduit()    { return produit.get(); }
        public int    getQuantite()   { return quantite.get(); }
        public String getPrixUnit()   { return prixUnit.get(); }
        public String getSousTotal()  { return sousTotal.get(); }
        public double getPrixUnitRaw(){ return prixUnitRaw; }
    }

    /** Ligne dans le tableau historique des BE */
    public static class HistoriqueBE {
        private final SimpleIntegerProperty idBe;
        private final SimpleStringProperty  dateBe;
        private final SimpleStringProperty  fournisseur;
        private final SimpleIntegerProperty nbLignes;

        HistoriqueBE(int idBe, String dateBe,
                     String fournisseur, int nbLignes) {
            this.idBe        = new SimpleIntegerProperty(idBe);
            this.dateBe      = new SimpleStringProperty(dateBe);
            this.fournisseur = new SimpleStringProperty(fournisseur);
            this.nbLignes    = new SimpleIntegerProperty(nbLignes);
        }

        public int    getIdBe()        { return idBe.get(); }
        public String getDateBe()      { return dateBe.get(); }
        public String getFournisseur() { return fournisseur.get(); }
        public int    getNbLignes()    { return nbLignes.get(); }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  COMPOSANTS
    // ─────────────────────────────────────────────────────────────────────────
    private ComboBox<FournisseurItem>    cmbFournisseur;
    private ComboBox<ProduitItem>        cmbProduit;
    private TextField                    txtQuantite;
    private DatePicker                   datePicker;
    private Label                        lblStockActuel;
    private Label                        lblTotal;
    private Label                        statusLabel;
    private TextField                    searchField;

    private TableView<LigneEntree>       tablePanier;
    private TableView<HistoriqueBE>      tableHistorique;

    private final ObservableList<LigneEntree>  lignes     =
            FXCollections.observableArrayList();
    private final ObservableList<HistoriqueBE> historique =
            FXCollections.observableArrayList();

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public BEView() {
        buildUI();
        loadFournisseurs();
        loadProduits();
        loadHistorique();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  INTERFACE PRINCIPALE
    // ─────────────────────────────────────────────────────────────────────────
    private void buildUI() {
        this.setPrefSize(1060, 720);
        this.setStyle("-fx-background-color: " + BG_MAIN + ";");
        this.setSpacing(0);

        ScrollPane scroll = new ScrollPane(buildBody());
        scroll.setFitToWidth(true);
        scroll.setStyle(
                "-fx-background-color: " + BG_MAIN + ";" +
                        "-fx-background: "       + BG_MAIN + ";" +
                        "-fx-border-color: transparent;"
        );
        VBox.setVgrow(scroll, Priority.ALWAYS);

        this.getChildren().addAll(buildHeader(), scroll);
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

        // Icône
        Circle iconBg = new Circle(20, Color.web(ACCENT, 0.18));
        Label   iconL = new Label("\u2B07");
        iconL.setFont(Font.font("System", 16));
        StackPane iconPane = new StackPane(iconBg, iconL);
        iconPane.setMaxSize(40, 40);

        VBox titleBox = new VBox(3);
        Label title = new Label("Bons d'Entrée (Approvisionnement)");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label(
                "Enregistrez une entrée de stock — quantités mises à jour automatiquement");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        HBox leftBlock = new HBox(14, iconPane, titleBox);
        leftBlock.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Compteur lignes dynamique
        final Label lineCnt = new Label("0 ligne(s)");
        lineCnt.setFont(Font.font("Georgia", 11));
        lineCnt.setTextFill(Color.web(TEXT_LIGHT));
        lineCnt.setPadding(new Insets(6, 14, 6, 14));
        lineCnt.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: "      + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;"
        );
        lignes.addListener(
                new javafx.collections.ListChangeListener<LigneEntree>() {
                    public void onChanged(
                            javafx.collections.ListChangeListener.Change<
                                    ? extends LigneEntree> c) {
                        lineCnt.setText(lignes.size() + " ligne(s)");
                    }
                }
        );

        header.getChildren().addAll(leftBlock, spacer, lineCnt);
        return header;
    }

    // ── Corps ─────────────────────────────────────────────────────────────────
    private VBox buildBody() {
        VBox body = new VBox(20);
        body.setPadding(new Insets(22, 24, 28, 24));
        body.setStyle("-fx-background-color: " + BG_MAIN + ";");

        // Section 1 — saisie
        body.getChildren().add(sectionTitle("Saisie du Bon d'Entrée", ACCENT));

        HBox topRow = new HBox(18);
        VBox formPanel   = buildFormPanel();
        VBox panierPanel = buildPanierPanel();
        formPanel.setPrefWidth(350);
        formPanel.setMinWidth(330);
        HBox.setHgrow(panierPanel, Priority.ALWAYS);
        topRow.getChildren().addAll(formPanel, panierPanel);
        body.getChildren().add(topRow);

        // Section 2 — historique
        body.getChildren().add(sectionTitle("Historique des Bons d'Entrée", LAVENDER));
        body.getChildren().add(buildHistoriquePanel());

        return body;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  PANNEAU FORMULAIRE (gauche)
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildFormPanel() {
        VBox panel = new VBox(0);
        panel.setStyle(cardStyle());
        panel.setEffect(cardShadow(ACCENT));

        panel.getChildren().add(cardHeader("Nouvelle Entrée", ACCENT_LIGHT));

        VBox form = new VBox(0);
        form.setPadding(new Insets(18, 20, 22, 20));

        // ── Date ──────────────────────────────────────────────────────────────
        Label lDate = fieldLabel("Date d'entrée");
        datePicker = new DatePicker(LocalDate.now());
        styleDatePicker(datePicker);
        VBox.setMargin(lDate,       new Insets(0, 0, 6, 0));
        VBox.setMargin(datePicker,  new Insets(0, 0, 14, 0));

        // ── Fournisseur ───────────────────────────────────────────────────────
        Label lFourn = fieldLabel("Fournisseur");
        cmbFournisseur = new ComboBox<>();
        styleCombo(cmbFournisseur);
        cmbFournisseur.setPromptText("Sélectionner un fournisseur...");
        VBox.setMargin(lFourn,         new Insets(0, 0, 6,  0));
        VBox.setMargin(cmbFournisseur, new Insets(0, 0, 14, 0));

        // ── Produit ───────────────────────────────────────────────────────────
        Label lProd = fieldLabel("Produit");
        cmbProduit = new ComboBox<>();
        styleCombo(cmbProduit);
        cmbProduit.setPromptText("Sélectionner un produit...");
        VBox.setMargin(lProd,     new Insets(0, 0, 6,  0));
        VBox.setMargin(cmbProduit,new Insets(0, 0, 6,  0));

        // Stock actuel
        lblStockActuel = new Label("Stock actuel : —");
        lblStockActuel.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        lblStockActuel.setTextFill(Color.web(TEXT_LIGHT));
        VBox.setMargin(lblStockActuel, new Insets(0, 0, 14, 0));

        cmbProduit.valueProperty().addListener(new ChangeListener<ProduitItem>() {
            public void changed(ObservableValue<? extends ProduitItem> obs,
                                ProduitItem o, ProduitItem p) {
                if (p == null) {
                    lblStockActuel.setText("Stock actuel : —");
                    lblStockActuel.setTextFill(Color.web(TEXT_LIGHT));
                } else {
                    String col = p.qteStock < 5  ? DANGER
                            : p.qteStock < 15 ? WARNING_COLOR : SUCCESS;
                    lblStockActuel.setText(
                            "Stock actuel : " + p.qteStock + " unité(s)");
                    lblStockActuel.setTextFill(Color.web(col));
                }
            }
        });

        // ── Quantité ──────────────────────────────────────────────────────────
        Label lQte = fieldLabel("Quantité à entrer");
        txtQuantite = new TextField();
        txtQuantite.setPromptText("Ex : 10");
        applyFieldStyle(txtQuantite);
        addFocusStyle(txtQuantite);
        // Entrée dans le champ quantité → ajouter la ligne au bon
        txtQuantite.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { handleAjouterLigne(); }
        });
        VBox.setMargin(lQte,       new Insets(0, 0, 6,  0));
        VBox.setMargin(txtQuantite,new Insets(0, 0, 16, 0));

        // ── Bouton ajouter ligne ──────────────────────────────────────────────
        Button btnAjouter = actionButton("+ Ajouter la ligne", ACCENT, LAVENDER);
        btnAjouter.setMaxWidth(Double.MAX_VALUE);
        btnAjouter.setPrefHeight(42);
        VBox.setMargin(btnAjouter, new Insets(0, 0, 10, 0));

        // ── Séparateur ────────────────────────────────────────────────────────
        final Rectangle sep = new Rectangle(0, 1);
        sep.setFill(Color.web(FIELD_BORDER));
        sep.widthProperty().bind(form.widthProperty().subtract(40));
        VBox.setMargin(sep, new Insets(4, 0, 14, 0));

        // ── Total ─────────────────────────────────────────────────────────────
        HBox totalRow = new HBox();
        totalRow.setAlignment(Pos.CENTER_LEFT);
        Label lTot = new Label("Total estimé :");
        lTot.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        lTot.setTextFill(Color.web(TEXT_DARK));
        Region ts = new Region(); HBox.setHgrow(ts, Priority.ALWAYS);
        lblTotal = new Label("0.00 DH");
        lblTotal.setFont(Font.font("Georgia", FontWeight.BOLD, 15));
        lblTotal.setTextFill(Color.web(ACCENT));
        lblTotal.setPadding(new Insets(4, 12, 4, 12));
        lblTotal.setStyle(
                "-fx-background-color: " + ACCENT + "18;" +
                        "-fx-background-radius: 14;" +
                        "-fx-border-color: "     + ACCENT + "44;" +
                        "-fx-border-radius: 14;" +
                        "-fx-border-width: 1;"
        );
        totalRow.getChildren().addAll(lTot, ts, lblTotal);
        VBox.setMargin(totalRow, new Insets(0, 0, 16, 0));

        // ── Valider ───────────────────────────────────────────────────────────
        Button btnValider = actionButton(
                "\u2714  Valider l'Entrée", BLUSH_PINK, LAVENDER);
        btnValider.setMaxWidth(Double.MAX_VALUE);
        btnValider.setPrefHeight(44);
        VBox.setMargin(btnValider, new Insets(0, 0, 8, 0));

        // ── Réinitialiser ─────────────────────────────────────────────────────
        Button btnReset = outlineButton("\u2715  Réinitialiser", DANGER);
        btnReset.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(btnReset, new Insets(0, 0, 14, 0));

        // ── Status ────────────────────────────────────────────────────────────
        statusLabel = new Label();
        statusLabel.setFont(Font.font("Georgia", 11));
        statusLabel.setWrapText(true);
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        // Actions
        btnAjouter.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { handleAjouterLigne(); }
        });
        btnValider.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { handleValiderEntree(); }
        });
        btnReset.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { resetForm(); }
        });

        form.getChildren().addAll(
                lDate, datePicker,
                lFourn, cmbFournisseur,
                lProd, cmbProduit, lblStockActuel,
                lQte, txtQuantite,
                btnAjouter, sep, totalRow,
                btnValider, btnReset, statusLabel
        );

        panel.getChildren().add(form);
        fadeIn(panel, 0);
        return panel;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  PANNEAU PANIER (droite)
    // ─────────────────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private VBox buildPanierPanel() {
        VBox panel = new VBox(0);
        panel.setStyle(cardStyle());
        panel.setEffect(cardShadow(LAVENDER));
        panel.getChildren().add(cardHeader("Lignes du Bon d'Entrée", OFF_WHITE));

        tablePanier = new TableView<>(lignes);
        tablePanier.setEditable(false);
        tablePanier.setPrefHeight(340);
        tablePanier.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tablePanier.setPlaceholder(emptyLbl(
                "Aucune ligne.\nSélectionnez un produit et cliquez \"+ Ajouter la ligne\"."));
        tablePanier.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-table-cell-border-color: transparent;"
        );
        VBox.setVgrow(tablePanier, Priority.ALWAYS);

        // Colonnes
        TableColumn<LigneEntree, String> colProd =
                new TableColumn<>("Produit");
        colProd.setCellValueFactory(new PropertyValueFactory<>("produit"));

        TableColumn<LigneEntree, Integer> colQte =
                new TableColumn<>("Qté");
        colQte.setCellValueFactory(new PropertyValueFactory<>("quantite"));
        colQte.setMaxWidth(70);
        colQte.setStyle("-fx-alignment: CENTER;");

        TableColumn<LigneEntree, String> colPU =
                new TableColumn<>("Prix unit.");
        colPU.setCellValueFactory(new PropertyValueFactory<>("prixUnit"));
        colPU.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<LigneEntree, String> colST =
                new TableColumn<>("Sous-total");
        colST.setCellValueFactory(new PropertyValueFactory<>("sousTotal"));
        colST.setStyle("-fx-alignment: CENTER-RIGHT;");
        colST.setCellFactory(
                new Callback<TableColumn<LigneEntree, String>,
                        TableCell<LigneEntree, String>>() {
                    public TableCell<LigneEntree, String> call(
                            TableColumn<LigneEntree, String> c) {
                        return new TableCell<LigneEntree, String>() {
                            @Override
                            protected void updateItem(String v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) { setText(null); return; }
                                Label l = new Label(v);
                                l.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
                                l.setTextFill(Color.web(ACCENT));
                                setGraphic(l); setText(null);
                                setAlignment(Pos.CENTER_RIGHT);
                            }
                        };
                    }
                }
        );

        tablePanier.getColumns().addAll(colProd, colQte, colPU, colST);

        // Menu contextuel
        ContextMenu ctx = new ContextMenu();
        MenuItem mDel = new MenuItem("\uD83D\uDDD1  Supprimer cette ligne");
        mDel.setStyle("-fx-font-family: Georgia; -fx-font-size: 12;");
        mDel.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                LigneEntree sel = tablePanier.getSelectionModel().getSelectedItem();
                if (sel != null) { lignes.remove(sel); recalcTotal(); }
            }
        });
        ctx.getItems().add(mDel);
        tablePanier.setContextMenu(ctx);

        styleRows(tablePanier, ACCENT_LIGHT);

        VBox wrap = new VBox(tablePanier);
        wrap.setPadding(new Insets(10, 14, 14, 14));
        VBox.setVgrow(wrap, Priority.ALWAYS);
        panel.getChildren().add(wrap);

        fadeIn(panel, 80);
        return panel;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  PANNEAU HISTORIQUE
    // ─────────────────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private VBox buildHistoriquePanel() {
        VBox panel = new VBox(0);
        panel.setStyle(cardStyle());
        panel.setEffect(cardShadow(LAVENDER));

        // Bandeau avec recherche + refresh
        HBox ph = new HBox(12);
        ph.setPadding(new Insets(14, 18, 12, 18));
        ph.setAlignment(Pos.CENTER_LEFT);
        ph.setStyle(
                "-fx-background-color: linear-gradient(to right," +
                        ACCENT_LIGHT + ",#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Liste des Bons d'Entrée");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));
        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);

        searchField = new TextField();
        searchField.setPromptText("Rechercher par fournisseur ou date...");
        searchField.setPrefWidth(250);
        searchField.setPrefHeight(36);
        applyFieldStyle(searchField);
        addFocusStyle(searchField);
        searchField.textProperty().addListener(new ChangeListener<String>() {
            public void changed(ObservableValue<? extends String> o,
                                String old, String nw) { filterHistorique(nw); }
        });

        Button btnRefresh = outlineButton("\u21BB  Actualiser", DEEP_LAVENDER);
        btnRefresh.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { loadHistorique(); }
        });

        ph.getChildren().addAll(hTitle, hSpacer, searchField, btnRefresh);

        // Table historique
        tableHistorique = new TableView<>(historique);
        tableHistorique.setEditable(false);
        tableHistorique.setPrefHeight(220);
        tableHistorique.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);
        tableHistorique.setPlaceholder(
                emptyLbl("Aucun bon d'entrée enregistré."));
        tableHistorique.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-table-cell-border-color: transparent;"
        );

        // Colonne N° BE
        TableColumn<HistoriqueBE, Integer> colId =
                new TableColumn<>("N° BE");
        colId.setCellValueFactory(new PropertyValueFactory<>("idBe"));
        colId.setMaxWidth(100);
        colId.setStyle("-fx-alignment: CENTER;");
        colId.setCellFactory(
                new Callback<TableColumn<HistoriqueBE, Integer>,
                        TableCell<HistoriqueBE, Integer>>() {
                    public TableCell<HistoriqueBE, Integer> call(
                            TableColumn<HistoriqueBE, Integer> c) {
                        return new TableCell<HistoriqueBE, Integer>() {
                            @Override
                            protected void updateItem(Integer v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) { setGraphic(null); return; }
                                Label chip = new Label("BE-" + v);
                                chip.setFont(Font.font("Georgia",
                                        FontWeight.BOLD, 11));
                                chip.setTextFill(Color.web(ACCENT));
                                chip.setPadding(new Insets(3, 10, 3, 10));
                                chip.setStyle(
                                        "-fx-background-color: " + ACCENT + "18;" +
                                                "-fx-background-radius: 20;" +
                                                "-fx-border-color: "     + ACCENT + "44;" +
                                                "-fx-border-radius: 20;" +
                                                "-fx-border-width: 1;"
                                );
                                setGraphic(chip); setText(null);
                                setAlignment(Pos.CENTER);
                            }
                        };
                    }
                }
        );

        // Colonne Date
        TableColumn<HistoriqueBE, String> colDate =
                new TableColumn<>("Date");
        colDate.setCellValueFactory(new PropertyValueFactory<>("dateBe"));
        colDate.setMaxWidth(140);
        colDate.setStyle("-fx-alignment: CENTER;");

        // Colonne Fournisseur avec initiale
        TableColumn<HistoriqueBE, String> colFourn =
                new TableColumn<>("Fournisseur");
        colFourn.setCellValueFactory(
                new PropertyValueFactory<>("fournisseur"));
        colFourn.setCellFactory(
                new Callback<TableColumn<HistoriqueBE, String>,
                        TableCell<HistoriqueBE, String>>() {
                    public TableCell<HistoriqueBE, String> call(
                            TableColumn<HistoriqueBE, String> c) {
                        return new TableCell<HistoriqueBE, String>() {
                            @Override
                            protected void updateItem(String v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) { setText(null); return; }
                                String init = v.trim().isEmpty() ? "?"
                                        : String.valueOf(v.charAt(0)).toUpperCase();
                                Circle bg = new Circle(14, Color.web(ACCENT, 0.20));
                                bg.setStroke(Color.web(ACCENT, 0.50));
                                bg.setStrokeWidth(1);
                                Label initLbl = new Label(init);
                                initLbl.setFont(Font.font("Georgia",
                                        FontWeight.BOLD, 10));
                                initLbl.setTextFill(Color.web(DEEP_LAVENDER));
                                StackPane sp = new StackPane(bg, initLbl);
                                sp.setMaxSize(28, 28);
                                Label nameLbl = new Label(v);
                                nameLbl.setFont(Font.font("Georgia",
                                        FontWeight.BOLD, 12));
                                nameLbl.setTextFill(Color.web(TEXT_DARK));
                                HBox cell = new HBox(8, sp, nameLbl);
                                cell.setAlignment(Pos.CENTER_LEFT);
                                setGraphic(cell); setText(null);
                            }
                        };
                    }
                }
        );

        // Colonne Nb lignes
        TableColumn<HistoriqueBE, Integer> colNb =
                new TableColumn<>("Lignes");
        colNb.setCellValueFactory(new PropertyValueFactory<>("nbLignes"));
        colNb.setMaxWidth(100);
        colNb.setStyle("-fx-alignment: CENTER;");
        colNb.setCellFactory(
                new Callback<TableColumn<HistoriqueBE, Integer>,
                        TableCell<HistoriqueBE, Integer>>() {
                    public TableCell<HistoriqueBE, Integer> call(
                            TableColumn<HistoriqueBE, Integer> c) {
                        return new TableCell<HistoriqueBE, Integer>() {
                            @Override
                            protected void updateItem(Integer v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) { setGraphic(null); return; }
                                Label chip = new Label(v + " ligne" + (v > 1 ? "s" : ""));
                                chip.setFont(Font.font("Georgia", 11));
                                chip.setTextFill(Color.web(SUCCESS));
                                chip.setPadding(new Insets(3, 10, 3, 10));
                                chip.setStyle(
                                        "-fx-background-color: " + SUCCESS + "20;" +
                                                "-fx-background-radius: 20;" +
                                                "-fx-border-color: "     + SUCCESS + "44;" +
                                                "-fx-border-radius: 20;" +
                                                "-fx-border-width: 1;"
                                );
                                setGraphic(chip); setText(null);
                                setAlignment(Pos.CENTER);
                            }
                        };
                    }
                }
        );

        tableHistorique.getColumns().addAll(colId, colDate, colFourn, colNb);
        styleRows(tableHistorique, ACCENT_LIGHT);

        VBox wrap = new VBox(tableHistorique);
        wrap.setPadding(new Insets(10, 14, 14, 14));
        VBox.setVgrow(tableHistorique, Priority.ALWAYS);

        panel.getChildren().addAll(ph, wrap);
        return panel;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CHARGEMENT DONNÉES
    // ─────────────────────────────────────────────────────────────────────────
    private void loadFournisseurs() {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT id_fournisseur, nom FROM fournisseur ORDER BY nom ASC");
            while (rs.next())
                cmbFournisseur.getItems().add(
                        new FournisseurItem(rs.getInt(1), rs.getString(2)));
            rs.close(); st.close(); conn.close();
        } catch (SQLException e) {
            showStatus("Impossible de charger la liste des fournisseurs. Vérifiez la connexion.", false);
        }
    }

    private void loadProduits() {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT id_produit, designation, prix, qte " +
                            "FROM produit ORDER BY designation ASC");
            while (rs.next())
                cmbProduit.getItems().add(new ProduitItem(
                        rs.getInt(1), rs.getString(2),
                        rs.getDouble(3), rs.getInt(4)));
            rs.close(); st.close(); conn.close();
        } catch (SQLException e) {
            showStatus("Impossible de charger la liste des produits. Vérifiez la connexion.", false);
        }
    }

    private void loadHistorique() {
        historique.clear();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT b.id_be, b.date_be, " +
                            "       COALESCE(f.nom, '—') AS nom_fourn, " +
                            "       COUNT(d.id_dbe) AS nb " +
                            "FROM be b " +
                            "LEFT JOIN fournisseur f " +
                            "       ON b.id_fournisseur = f.id_fournisseur " +
                            "LEFT JOIN dbe d ON b.id_be = d.id_be " +
                            "GROUP BY b.id_be, b.date_be, f.nom " +
                            "ORDER BY b.id_be DESC"
            );
            while (rs.next()) {
                historique.add(new HistoriqueBE(
                        rs.getInt("id_be"),
                        rs.getString("date_be") != null
                                ? rs.getString("date_be") : "—",
                        rs.getString("nom_fourn"),
                        rs.getInt("nb")
                ));
            }
            rs.close(); st.close(); conn.close();
        } catch (SQLException e) {
            showStatus("Impossible de charger l'historique des bons d'entrée. Vérifiez la connexion.", false);
        }
        tableHistorique.setItems(historique);
    }

    private void filterHistorique(String kw) {
        if (kw == null || kw.trim().isEmpty()) {
            tableHistorique.setItems(historique); return;
        }
        String lower = kw.toLowerCase().trim();
        ObservableList<HistoriqueBE> filtered =
                FXCollections.observableArrayList();
        for (HistoriqueBE h : historique) {
            if (h.getFournisseur().toLowerCase().contains(lower)
                    || h.getDateBe().contains(lower)
                    || String.valueOf(h.getIdBe()).contains(lower))
                filtered.add(h);
        }
        tableHistorique.setItems(filtered);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  LOGIQUE MÉTIER
    // ─────────────────────────────────────────────────────────────────────────
    private void handleAjouterLigne() {
        ProduitItem p = cmbProduit.getValue();
        if (p == null) {
            showStatus("Veuillez sélectionner un produit.", false); return;
        }
        int qte;
        try {
            qte = Integer.parseInt(txtQuantite.getText().trim());
            if (qte <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showStatus("La quantité doit être un entier positif.", false); return;
        }

        lignes.add(new LigneEntree(p.id, p.designation, qte, p.prix));
        recalcTotal();

        lblStockActuel.setText(
                "Stock après entrée : " + (p.qteStock + qte) + " unité(s)");
        lblStockActuel.setTextFill(Color.web(SUCCESS));

        cmbProduit.setValue(null);
        txtQuantite.clear();
        showStatus("Ligne ajoutée : " + p.designation + " \u00D7 " + qte, true);
    }

    private void handleValiderEntree() {
        if (cmbFournisseur.getValue() == null) {
            showStatus("Veuillez sélectionner un fournisseur.", false); return;
        }
        if (datePicker.getValue() == null) {
            showStatus("Veuillez saisir une date.", false); return;
        }
        if (lignes.isEmpty()) {
            showStatus("Ajoutez au moins une ligne avant de valider.", false); return;
        }

        Connection conn = DatabaseConnection.connect();
        if (conn == null) {
            showStatus("Impossible de se connecter à la base de données. Vérifiez la connexion MySQL.", false); return;
        }

        try {
            conn.setAutoCommit(false);

            // ── 1. INSERT be ──────────────────────────────────────────────────
            PreparedStatement psBE = conn.prepareStatement(
                    "INSERT INTO be (date_be, id_fournisseur) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            psBE.setDate(1, Date.valueOf(datePicker.getValue()));
            psBE.setInt(2,  cmbFournisseur.getValue().id);
            psBE.executeUpdate();

            int idBE = -1;
            ResultSet keys = psBE.getGeneratedKeys();
            if (keys.next()) idBE = keys.getInt(1);
            keys.close(); psBE.close();

            if (idBE == -1) {
                conn.rollback(); conn.close();
                showStatus("Erreur interne lors de la création du bon d'entrée. Veuillez réessayer.", false); return;
            }

            // ── 2. INSERT dbe  +  UPDATE produit (qte + quantite) ─────────────
            PreparedStatement psDBE = conn.prepareStatement(
                    "INSERT INTO dbe (id_be, id_produit, quantite) VALUES (?, ?, ?)"
            );
            PreparedStatement psProd = conn.prepareStatement(
                    "UPDATE produit SET qte = qte + ? WHERE id_produit = ?"
            );

            for (LigneEntree ligne : lignes) {
                psDBE.setInt(1, idBE);
                psDBE.setInt(2, ligne.getIdProduit());
                psDBE.setInt(3, ligne.getQuantite());
                psDBE.addBatch();

                psProd.setInt(1, ligne.getQuantite());
                psProd.setInt(2, ligne.getIdProduit());
                psProd.addBatch();
            }

            psDBE.executeBatch();  psDBE.close();
            psProd.executeBatch(); psProd.close();

            // ── 3. COMMIT ─────────────────────────────────────────────────────
            conn.commit(); conn.close();

            showStatus(
                    "\u2714  Entrée enregistrée avec succès ! (BE N\u00B0" + idBE + ")",
                    true);
            resetForm();
            loadHistorique();

        } catch (SQLException ex) {
            try { conn.rollback(); conn.close(); } catch (SQLException ign) {}
            showStatus("Une erreur est survenue lors de l'enregistrement du bon d'entrée. Veuillez réessayer.", false);
        }
    }

    private void recalcTotal() {
        double total = 0;
        for (LigneEntree l : lignes)
            total += l.getQuantite() * l.getPrixUnitRaw();
        lblTotal.setText(String.format("%.2f DH", total));
    }

    private void resetForm() {
        cmbFournisseur.setValue(null);
        cmbProduit.setValue(null);
        txtQuantite.clear();
        datePicker.setValue(LocalDate.now());
        lblStockActuel.setText("Stock actuel : —");
        lblStockActuel.setTextFill(Color.web(TEXT_LIGHT));
        lignes.clear();
        lblTotal.setText("0.00 DH");
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS DE STYLE
    // ─────────────────────────────────────────────────────────────────────────
    private String cardStyle() {
        return "-fx-background-color: " + WHITE + ";" +
                "-fx-background-radius: 18;" +
                "-fx-border-color: "      + FIELD_BORDER + ";" +
                "-fx-border-radius: 18;" +
                "-fx-border-width: 1.5;";
    }

    private DropShadow cardShadow(String accentHex) {
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(accentHex, 0.18));
        sh.setRadius(20); sh.setOffsetY(6); sh.setSpread(0.02);
        return sh;
    }

    private HBox cardHeader(String title, String bgColor) {
        HBox h = new HBox();
        h.setPadding(new Insets(15, 20, 13, 20));
        h.setStyle(
                "-fx-background-color: linear-gradient(to right," +
                        bgColor + ",#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label l = new Label(title);
        l.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        l.setTextFill(Color.web(DEEP_LAVENDER));
        h.getChildren().add(l);
        return h;
    }

    private HBox sectionTitle(String text, String accentHex) {
        Rectangle bar = new Rectangle(4, 18);
        bar.setArcWidth(4); bar.setArcHeight(4);
        bar.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(accentHex)),
                new Stop(1, Color.web(LAVENDER))));
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Georgia", FontWeight.BOLD, 14));
        lbl.setTextFill(Color.web(TEXT_DARK));
        HBox box = new HBox(10, bar, lbl);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private <T> void styleRows(final TableView<T> tv,
                               final String hoverColor) {
        tv.setRowFactory(new Callback<TableView<T>, TableRow<T>>() {
            public TableRow<T> call(TableView<T> t) {
                final TableRow<T> row = new TableRow<T>() {
                    @Override
                    protected void updateItem(T item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setStyle("-fx-background-color: transparent;");
                        } else if (isSelected()) {
                            setStyle("-fx-background-color: #E8D5EF;" +
                                    "-fx-font-family: Georgia; -fx-font-size: 12px;");
                        } else {
                            setStyle("-fx-background-color: " +
                                    (getIndex() % 2 == 0 ? "#FAFEFF" : WHITE) + ";" +
                                    "-fx-font-family: Georgia; -fx-font-size: 12px;");
                        }
                    }
                };
                row.setOnMouseEntered(new EventHandler<MouseEvent>() {
                    public void handle(MouseEvent e) {
                        if (!row.isEmpty())
                            row.setStyle(
                                    "-fx-background-color: " + hoverColor + ";" +
                                            "-fx-font-family: Georgia;" +
                                            "-fx-font-size: 12px;");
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
                                        (row.getIndex() % 2 == 0 ? "#FAFEFF" : WHITE) + ";" +
                                        "-fx-font-family: Georgia; -fx-font-size: 12px;");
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
                                                (row.getIndex() % 2 == 0 ? "#FAFEFF" : WHITE) + ";" +
                                                "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                    }
                                }
                            }
                        }
                );
                return row;
            }
        });
    }

    private void fadeIn(javafx.scene.Node node, int delayMs) {
        node.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(460), node);
        ft.setFromValue(0); ft.setToValue(1);
        ft.setDelay(Duration.millis(delayMs));
        ft.play();
    }

    private Label emptyLbl(String msg) {
        Label l = new Label(msg);
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 12));
        l.setTextFill(Color.web(TEXT_LIGHT));
        l.setWrapText(true);
        return l;
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
        l.setTextFill(Color.web(TEXT_MID));
        return l;
    }

    private void applyFieldStyle(TextInputControl f) {
        f.setPrefHeight(40);
        f.setMaxWidth(Double.MAX_VALUE);
        f.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-text-fill: "        + TEXT_DARK + ";" +
                        "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-border-width: 1.2;" +
                        "-fx-font-size: 13;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-padding: 0 12 0 12;"
        );
    }

    private void addFocusStyle(final TextInputControl f) {
        f.focusedProperty().addListener(new ChangeListener<Boolean>() {
            public void changed(ObservableValue<? extends Boolean> obs,
                                Boolean old, Boolean focused) {
                String base =
                        "-fx-background-color: " + FIELD_BG + ";" +
                                "-fx-text-fill: "        + TEXT_DARK + ";" +
                                "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                                "-fx-background-radius: 12;" +
                                "-fx-border-radius: 12;" +
                                "-fx-border-width: 1.5;" +
                                "-fx-font-size: 13;" +
                                "-fx-font-family: Georgia;" +
                                "-fx-padding: 0 12 0 12;";
                f.setStyle(focused
                        ? base + "-fx-border-color: " + ACCENT + ";"
                        : base + "-fx-border-color: " + FIELD_BORDER + ";");
            }
        });
    }

    private void styleDatePicker(DatePicker dp) {
        dp.setPrefHeight(40);
        dp.setMaxWidth(Double.MAX_VALUE);
        dp.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-background-radius: 12;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-font-size: 13;"
        );
    }

    private <T> void styleCombo(ComboBox<T> cb) {
        cb.setPrefHeight(40);
        cb.setMaxWidth(Double.MAX_VALUE);
        cb.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-background-radius: 12;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-font-size: 13;"
        );
    }

    private Button actionButton(String text,
                                final String c1, final String c2) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        b.setCursor(Cursor.HAND);
        final String normal =
                "-fx-background-color: linear-gradient(to right," + c1 + "," + c2 + ");" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 20 9 20;" +
                        "-fx-effect: dropshadow(gaussian,rgba(93,173,226,0.35),12,0.2,0,4);";
        final String hover =
                "-fx-background-color: linear-gradient(to right," + c1 + "CC," + c2 + "CC);" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 20 9 20;" +
                        "-fx-effect: dropshadow(gaussian,rgba(93,173,226,0.55),16,0.25,0,5);";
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

    private Button outlineButton(String text, final String color) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        b.setCursor(Cursor.HAND);
        final String normal =
                "-fx-background-color: transparent;" +
                        "-fx-text-fill: "    + color + ";" +
                        "-fx-border-color: " + color + "60;" +
                        "-fx-border-radius: 22;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-width: 1.4;" +
                        "-fx-padding: 8 18 8 18;";
        final String hover =
                "-fx-background-color: " + color + "14;" +
                        "-fx-text-fill: "    + color + ";" +
                        "-fx-border-color: " + color + ";" +
                        "-fx-border-radius: 22;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-width: 1.4;" +
                        "-fx-padding: 8 18 8 18;";
        b.setStyle(normal);
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(hover); }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(normal); }
        });
        return b;
    }

    private void showStatus(String msg, boolean success) {
        statusLabel.setText(msg);
        statusLabel.setTextFill(Color.web(success ? SUCCESS : DANGER));
        statusLabel.setStyle(
                "-fx-background-color: " + (success ? SUCCESS : DANGER) + "18;" +
                        "-fx-background-radius: 10;" +
                        "-fx-padding: 8 12 8 12;"
        );
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
        if (success) {
            PauseTransition pt = new PauseTransition(Duration.seconds(4));
            pt.setOnFinished(new EventHandler<ActionEvent>() {
                public void handle(ActionEvent e) {
                    statusLabel.setVisible(false);
                    statusLabel.setManaged(false);
                }
            });
            pt.play();
        }
    }
}