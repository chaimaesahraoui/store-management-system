package views;

import database.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

public class BSView extends VBox {

    // ── Palette identique aux autres vues ────────────────────────────────────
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
    private static final String INFO          = "#85C1E9";

    // ── Modèles ComboBox ──────────────────────────────────────────────────────
    private static class ClientItem {
        final int    id;
        final String nom;
        ClientItem(int id, String nom) { this.id = id; this.nom = nom; }
        public String toString() { return id + " — " + nom; }
    }

    private static class ProduitItem {
        final int    id;
        final String designation;
        final double prix;
        int    qteStock;
        ProduitItem(int id, String designation, double prix, int qteStock) {
            this.id = id; this.designation = designation;
            this.prix = prix; this.qteStock = qteStock;
        }
        public String toString() { return id + " — " + designation; }
    }

    // ── Modèle ligne vente ────────────────────────────────────────────────────
    public static class LigneVente {
        private final javafx.beans.property.SimpleStringProperty produit;
        private final javafx.beans.property.SimpleIntegerProperty quantite;
        private final javafx.beans.property.SimpleStringProperty  prixUnit;
        private final javafx.beans.property.SimpleStringProperty  total;
        private final int idProduit;

        LigneVente(int idProduit, String produit,
                   int quantite, double prixUnit) {
            this.idProduit = idProduit;
            this.produit   = new javafx.beans.property.SimpleStringProperty(produit);
            this.quantite  = new javafx.beans.property.SimpleIntegerProperty(quantite);
            this.prixUnit  = new javafx.beans.property.SimpleStringProperty(
                    String.format("%.2f DH", prixUnit));
            this.total     = new javafx.beans.property.SimpleStringProperty(
                    String.format("%.2f DH", quantite * prixUnit));
        }

        public int    getIdProduit()  { return idProduit; }
        public String getProduit()    { return produit.get(); }
        public int    getQuantite()   { return quantite.get(); }
        public String getPrixUnit()   { return prixUnit.get(); }
        public String getTotal()      { return total.get(); }
    }

    // ── Composants ───────────────────────────────────────────────────────────
    private ComboBox<ClientItem>   cmbClient;
    private ComboBox<ProduitItem>  cmbProduit;
    private TextField              txtQuantite;
    private DatePicker             datePicker;
    private Label                  lblStockDispo;
    private Label                  lblTotalGeneral;
    private TableView<LigneVente>  tableLignes;
    private ObservableList<LigneVente> lignes = FXCollections.observableArrayList();
    private Label                  statusLabel;
    private Button                 btnModifierBS;      // Modifier ligne sélectionnée
    private int                    editingIndexBS = -1; // -1 = aucune ligne en édition

    // ── Type de vente + mode de paiement ─────────────────────────────────────
    private ComboBox<String>              cmbTypeVente;
    private ComboBox<String>              cmbModePaiement;
    // Cache produits pour la recherche par frappe
    private final ObservableList<ProduitItem> allProduits =
            FXCollections.observableArrayList();
    private boolean filteringProducts = false;

    // ── Type client (passage / fidèle) ────────────────────────────────────────
    private ToggleGroup typeClientGroup;
    private RadioButton rbPassage;
    private RadioButton rbFidele;
    private Label       lblPassageInfo;
    private VBox        clientPassageBox;
    private VBox        clientFideleBox;

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public BSView() {
        buildUI();
        loadClients();
        loadProduits();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  INTERFACE PRINCIPALE
    // ─────────────────────────────────────────────────────────────────────────
    private void buildUI() {
        this.setPrefSize(980, 680);
        this.setStyle("-fx-background-color: " + BG_MAIN + ";");
        this.setSpacing(0);
        this.getChildren().addAll(buildHeader(), buildBody());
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

        // Icône BS
        Circle iconBg = new Circle(20, Color.web(WARNING_COLOR, 0.18));
        Label iconLbl = new Label("\u2B06");
        iconLbl.setFont(Font.font("System", 16));
        StackPane iconPane = new StackPane(iconBg, iconLbl);
        iconPane.setMaxSize(40, 40);

        VBox titleBox = new VBox(3);
        Label title = new Label("Bons de Sortie (Ventes)");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label(
                "Enregistrez une vente — stock mis à jour automatiquement");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        HBox leftBlock = new HBox(14, iconPane, titleBox);
        leftBlock.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Compteur lignes
        Label lineCnt = new Label("0 ligne(s)");
        lineCnt.setFont(Font.font("Georgia", 11));
        lineCnt.setTextFill(Color.web(TEXT_LIGHT));
        lineCnt.setPadding(new Insets(6, 14, 6, 14));
        lineCnt.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;"
        );
        // binding dynamique
        lignes.addListener(
                (javafx.collections.ListChangeListener<LigneVente>) c ->
                        lineCnt.setText(lignes.size() + " ligne(s)")
        );

        header.getChildren().addAll(leftBlock, spacer, lineCnt);
        return header;
    }

    // ── Corps principal — formulaire gauche + tableau droite ──────────────────
    private HBox buildBody() {
        HBox body = new HBox(20);
        body.setPadding(new Insets(24, 24, 24, 24));
        VBox.setVgrow(body, Priority.ALWAYS);

        VBox leftPanel  = buildFormPanel();
        VBox rightPanel = buildTablePanel();

        leftPanel.setPrefWidth(360);
        leftPanel.setMinWidth(340);
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        body.getChildren().addAll(leftPanel, rightPanel);
        return body;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  PANNEAU FORMULAIRE (gauche)
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildFormPanel() {
        VBox panel = new VBox(0);
        panel.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(WARNING_COLOR, 0.18));
        sh.setRadius(20); sh.setOffsetY(6); sh.setSpread(0.02);
        panel.setEffect(sh);

        // Bandeau titre
        HBox panelHeader = new HBox();
        panelHeader.setPadding(new Insets(16, 22, 14, 22));
        panelHeader.setStyle(
                "-fx-background-color: linear-gradient(to right,#FFF8F0,#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Nouvelle Vente");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));
        panelHeader.getChildren().add(hTitle);

        VBox form = new VBox(0);
        form.setPadding(new Insets(20, 22, 22, 22));

        // ── Date ──────────────────────────────────────────────────────────────
        Label dateLabel = fieldLabel("Date de vente");
        datePicker = new DatePicker(LocalDate.now());
        datePicker.setPrefHeight(42);
        datePicker.setMaxWidth(Double.MAX_VALUE);
        datePicker.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-background-radius: 12;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-font-size: 13;"
        );
        VBox.setMargin(dateLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(datePicker, new Insets(0, 0, 16, 0));

        // ── Type de vente ─────────────────────────────────────────────────────
        Label typeVenteLabel = fieldLabel("Type de vente");
        cmbTypeVente = new ComboBox<>();
        cmbTypeVente.getItems().addAll("Vente en magasin", "Commande en ligne");
        cmbTypeVente.setValue("Vente en magasin");
        styleComboBox(cmbTypeVente);
        VBox.setMargin(typeVenteLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(cmbTypeVente,   new Insets(0, 0, 14, 0));

        // ── Mode de paiement ──────────────────────────────────────────────────
        Label modePaiLabel = fieldLabel("Mode de paiement");
        cmbModePaiement = new ComboBox<>();
        cmbModePaiement.getItems().addAll("Espèces", "Carte bancaire");
        cmbModePaiement.setValue("Espèces");
        styleComboBox(cmbModePaiement);
        VBox.setMargin(modePaiLabel,    new Insets(0, 0, 6, 0));
        VBox.setMargin(cmbModePaiement, new Insets(0, 0, 14, 0));

        // ── Type de client ────────────────────────────────────────────────────
        Label clientTypeLabel = fieldLabel("Type de client");
        typeClientGroup = new ToggleGroup();
        rbPassage = buildRadioBtn("Client de passage", typeClientGroup, true);
        rbFidele  = buildRadioBtn("Client fidèle",     typeClientGroup, false);
        HBox toggleRow = new HBox(16, rbPassage, rbFidele);
        toggleRow.setAlignment(Pos.CENTER_LEFT);
        VBox.setMargin(clientTypeLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(toggleRow,       new Insets(0, 0, 10, 0));

        // ── Client de passage — numéro auto ───────────────────────────────────
        lblPassageInfo = new Label("Chargement...");
        lblPassageInfo.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        lblPassageInfo.setTextFill(Color.web(DEEP_LAVENDER));
        lblPassageInfo.setPadding(new Insets(9, 14, 9, 14));
        lblPassageInfo.setMaxWidth(Double.MAX_VALUE);
        lblPassageInfo.setStyle(
                "-fx-background-color: " + LAVENDER + "22;" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: "     + LAVENDER + "55;" +
                        "-fx-border-radius: 12;" +
                        "-fx-border-width: 1;"
        );
        clientPassageBox = new VBox(lblPassageInfo);
        VBox.setMargin(clientPassageBox, new Insets(0, 0, 16, 0));

        // ── Client fidèle — ComboBox ──────────────────────────────────────────
        Label clientFideleLabel = fieldLabel("Client enregistré");
        cmbClient = new ComboBox<>();
        styleComboBox(cmbClient);
        cmbClient.setPromptText("Sélectionner un client...");
        clientFideleBox = new VBox(6, clientFideleLabel, cmbClient);
        VBox.setMargin(clientFideleBox, new Insets(0, 0, 16, 0));
        clientFideleBox.setVisible(false);
        clientFideleBox.setManaged(false);

        // Listener toggle passage ↔ fidèle
        typeClientGroup.selectedToggleProperty().addListener(
                new ChangeListener<Toggle>() {
                    public void changed(
                            ObservableValue<? extends Toggle> obs,
                            Toggle o, Toggle n) {
                        boolean isPassage = (n == rbPassage);
                        clientPassageBox.setVisible(isPassage);
                        clientPassageBox.setManaged(isPassage);
                        clientFideleBox.setVisible(!isPassage);
                        clientFideleBox.setManaged(!isPassage);
                        if (isPassage) refreshPassageLabel();
                    }
                }
        );

        // Rafraîchir le numéro si la date change
        datePicker.valueProperty().addListener(new ChangeListener<LocalDate>() {
            public void changed(ObservableValue<? extends LocalDate> obs,
                                LocalDate o, LocalDate n) {
                if (rbPassage != null && rbPassage.isSelected()) refreshPassageLabel();
            }
        });

        // Affichage initial du numéro
        refreshPassageLabel();

        // ── Produit ───────────────────────────────────────────────────────────
        Label produitLabel = fieldLabel("Produit");
        cmbProduit = new ComboBox<>();
        styleComboBox(cmbProduit);
        cmbProduit.setPromptText("Tapez pour rechercher un produit...");
        VBox.setMargin(produitLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(cmbProduit, new Insets(0, 0, 10, 0));

        // ── StringConverter : getValue() retourne toujours ProduitItem ou null ────
        // Supprime définitivement le ClassCastException String→ProduitItem
        cmbProduit.setConverter(new javafx.util.StringConverter<ProduitItem>() {
            @Override
            public String toString(ProduitItem item) {
                // Affiche uniquement la désignation dans le champ texte
                return (item == null) ? "" : item.designation;
            }
            @Override
            public ProduitItem fromString(String s) {
                // Recherche de correspondance exacte — jamais de cast String→ProduitItem
                if (s == null || s.trim().isEmpty()) return null;
                String lower = s.trim().toLowerCase();
                for (ProduitItem p : allProduits) {
                    if (p.designation.toLowerCase().equals(lower)) return p;
                }
                return null; // texte libre sans correspondance → null, pas String
            }
        });
        cmbProduit.setEditable(true);

        // Listener de filtrage — Platform.runLater() évite l'IndexOutOfBoundsException
        // dans MultipleSelectionModel/ListViewBehavior (bug JavaFX 8 connu) :
        // setItems() ne doit PAS être appelé pendant qu'une sélection est en cours.
        cmbProduit.getEditor().textProperty().addListener(
                new ChangeListener<String>() {
                    public void changed(ObservableValue<? extends String> obs,
                                        String old, final String nw) {
                        if (filteringProducts) return;
                        // Calculer la liste filtrée dans le thread courant (safe)
                        final String kw = (nw == null) ? "" : nw.trim().toLowerCase();
                        final ObservableList<ProduitItem> filtered =
                                FXCollections.observableArrayList();
                        for (ProduitItem p : allProduits) {
                            if (kw.isEmpty() ||
                                    p.designation.toLowerCase().contains(kw)) {
                                filtered.add(p);
                            }
                        }
                        // Différer setItems() au prochain pulse JavaFX :
                        // après que la sélection en cours est entièrement résolue
                        javafx.application.Platform.runLater(new Runnable() {
                            public void run() {
                                filteringProducts = true;   // bloquer la récursion
                                cmbProduit.setItems(filtered);
                                filteringProducts = false;
                                // Ouvrir le popup seulement si l'utilisateur tape
                                // (pas après une sélection déjà effectuée)
                                if (!kw.isEmpty() && !filtered.isEmpty()
                                        && cmbProduit.getValue() == null) {
                                    cmbProduit.show();
                                }
                            }
                        });
                    }
                }
        );

        // Stock disponible
        lblStockDispo = new Label("Stock disponible : —");
        lblStockDispo.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        lblStockDispo.setTextFill(Color.web(TEXT_LIGHT));
        VBox.setMargin(lblStockDispo, new Insets(0, 0, 14, 0));

        // Mise à jour du stock affiché au changement de produit
        cmbProduit.valueProperty().addListener(new ChangeListener<ProduitItem>() {
            public void changed(ObservableValue<? extends ProduitItem> obs,
                                ProduitItem o, ProduitItem p) {
                if (p == null) {
                    lblStockDispo.setText("Stock disponible : —");
                    lblStockDispo.setTextFill(Color.web(TEXT_LIGHT));
                } else {
                    String color = p.qteStock < 5 ? DANGER
                            : p.qteStock < 15 ? WARNING_COLOR : SUCCESS;
                    lblStockDispo.setText(
                            "Stock disponible : " + p.qteStock + " unité(s)");
                    lblStockDispo.setTextFill(Color.web(color));
                }
            }
        });

        // ── Quantité ──────────────────────────────────────────────────────────
        Label qteLabel = fieldLabel("Quantité");
        txtQuantite = new TextField();
        txtQuantite.setPromptText("Ex : 3");
        applyFieldStyle(txtQuantite);
        addFocusStyle(txtQuantite);
        // Entrée dans le champ quantité → ajouter la ligne au bon
        txtQuantite.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { handleAjouterLigne(); }
        });
        VBox.setMargin(qteLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(txtQuantite, new Insets(0, 0, 18, 0));

        // ── Bouton Ajouter ligne ──────────────────────────────────────────────
        Button btnAjouterLigne = buildActionButton(
                "+ Ajouter la ligne", WARNING_COLOR, LAVENDER);
        btnAjouterLigne.setMaxWidth(Double.MAX_VALUE);
        btnAjouterLigne.setPrefHeight(42);
        VBox.setMargin(btnAjouterLigne, new Insets(0, 0, 12, 0));

        // ── Séparateur ────────────────────────────────────────────────────────
        Rectangle sep = new Rectangle();
        sep.setHeight(1);
        sep.widthProperty().bind(form.widthProperty().subtract(44));
        sep.setFill(Color.web(FIELD_BORDER));
        VBox.setMargin(sep, new Insets(4, 0, 14, 0));

        // ── Total général ─────────────────────────────────────────────────────
        HBox totalRow = new HBox();
        totalRow.setAlignment(Pos.CENTER_LEFT);
        Label totalLbl = new Label("Total général :");
        totalLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        totalLbl.setTextFill(Color.web(TEXT_DARK));
        Region tSpacer = new Region();
        HBox.setHgrow(tSpacer, Priority.ALWAYS);
        lblTotalGeneral = new Label("0.00 DH");
        lblTotalGeneral.setFont(Font.font("Georgia", FontWeight.BOLD, 16));
        lblTotalGeneral.setTextFill(Color.web(DEEP_LAVENDER));
        lblTotalGeneral.setPadding(new Insets(5, 14, 5, 14));
        lblTotalGeneral.setStyle(
                "-fx-background-color: " + LAVENDER + "22;" +
                        "-fx-background-radius: 16;" +
                        "-fx-border-color: " + LAVENDER + "55;" +
                        "-fx-border-radius: 16;" +
                        "-fx-border-width: 1;"
        );
        totalRow.getChildren().addAll(totalLbl, tSpacer, lblTotalGeneral);
        VBox.setMargin(totalRow, new Insets(0, 0, 18, 0));

        // ── Bouton Valider Vente ──────────────────────────────────────────────
        Button btnValider = buildActionButton(
                "\u2714  Valider la Vente", BLUSH_PINK, LAVENDER);
        btnValider.setMaxWidth(Double.MAX_VALUE);
        btnValider.setPrefHeight(46);
        VBox.setMargin(btnValider, new Insets(0, 0, 10, 0));

        // ── Bouton Annuler ────────────────────────────────────────────────────
        Button btnAnnuler = buildOutlineButton("✕  Annuler / Réinitialiser", DANGER);
        btnAnnuler.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(btnAnnuler, new Insets(0, 0, 14, 0));

        // ── Status label ──────────────────────────────────────────────────────
        statusLabel = new Label();
        statusLabel.setFont(Font.font("Georgia", 11));
        statusLabel.setWrapText(true);
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        // ── Actions ───────────────────────────────────────────────────────────
        btnAjouterLigne.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { handleAjouterLigne(); }
        });
        btnValider.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { handleValiderVente(); }
        });
        btnAnnuler.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { resetForm(); }
        });

        // ── Bouton Modifier ligne BS (caché par défaut) ──────────────────────────
        btnModifierBS = buildActionButton("✎  Modifier la ligne", WARNING_COLOR, LAVENDER);
        btnModifierBS.setMaxWidth(Double.MAX_VALUE);
        btnModifierBS.setPrefHeight(42);
        btnModifierBS.setVisible(false);
        btnModifierBS.setManaged(false);
        VBox.setMargin(btnModifierBS, new Insets(0, 0, 6, 0));
        btnModifierBS.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                if (editingIndexBS < 0 || editingIndexBS >= lignes.size()) return;
                ProduitItem p = cmbProduit.getValue();
                if (p == null) {
                    showStatus("Veuillez sélectionner un produit.", false); return;
                }
                int qte;
                try { qte = Integer.parseInt(txtQuantite.getText().trim()); }
                catch (NumberFormatException ex) {
                    showStatus("La quantité doit être un entier valide.", false); return;
                }
                if (qte <= 0) {
                    showStatus("La quantité doit être supérieure à zéro.", false); return;
                }
                if (qte > p.qteStock) {
                    showStatus("Stock insuffisant. Disponible : "
                            + p.qteStock + " unité(s).", false); return;
                }
                // Mise à jour en place — aucune suppression/recréation
                lignes.set(editingIndexBS,
                        new LigneVente(p.id, p.designation, qte, p.prix));
                updateTotal();
                // Sortir du mode édition
                editingIndexBS = -1;
                filteringProducts = true;
                cmbProduit.setValue(null);
                cmbProduit.setItems(FXCollections.observableArrayList(allProduits));
                if (cmbProduit.getEditor() != null) cmbProduit.getEditor().clear();
                filteringProducts = false;
                txtQuantite.clear();
                tableLignes.getSelectionModel().clearSelection();
                btnModifierBS.setVisible(false);
                btnModifierBS.setManaged(false);
                showStatus("Ligne modifiée avec succès.", true);
            }
        });

        form.getChildren().addAll(
                dateLabel, datePicker,
                typeVenteLabel, cmbTypeVente,
                modePaiLabel, cmbModePaiement,
                clientTypeLabel, toggleRow,
                clientPassageBox, clientFideleBox,
                produitLabel, cmbProduit,
                lblStockDispo,
                qteLabel, txtQuantite,
                btnAjouterLigne, btnModifierBS, sep,
                totalRow,
                btnValider, btnAnnuler,
                statusLabel
        );

        // ScrollPane : le formulaire est défilable, le bouton Valider toujours visible
        ScrollPane formScroll = new ScrollPane(form);
        formScroll.setFitToWidth(true);
        formScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        formScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        formScroll.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background: transparent;" +
                        "-fx-border-color: transparent;"
        );
        VBox.setVgrow(formScroll, Priority.ALWAYS);
        panel.getChildren().addAll(panelHeader, formScroll);

        panel.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(450), panel);
        ft.setFromValue(0); ft.setToValue(1); ft.play();

        return panel;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  PANNEAU TABLEAU LIGNES (droite)
    // ─────────────────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private VBox buildTablePanel() {
        VBox panel = new VBox(0);
        panel.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.18));
        sh.setRadius(20); sh.setOffsetY(6); sh.setSpread(0.02);
        panel.setEffect(sh);

        // Bandeau
        HBox panelHeader = new HBox();
        panelHeader.setPadding(new Insets(16, 22, 14, 22));
        panelHeader.setStyle(
                "-fx-background-color: linear-gradient(to right,#FFF0F8,#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Lignes de la Vente");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));
        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);
        Label hint = new Label("Clic droit → Supprimer ligne");
        hint.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        hint.setTextFill(Color.web(TEXT_LIGHT));
        panelHeader.getChildren().addAll(hTitle, hSpacer, hint);

        // Table
        tableLignes = new TableView<>(lignes);
        tableLignes.setEditable(false);
        tableLignes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tableLignes.setPlaceholder(emptyLabel());
        tableLignes.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-table-cell-border-color: transparent;"
        );
        VBox.setVgrow(tableLignes, Priority.ALWAYS);

        TableColumn<LigneVente, String> colProduit = new TableColumn<>("Produit");
        colProduit.setCellValueFactory(new PropertyValueFactory<>("produit"));

        TableColumn<LigneVente, Integer> colQte = new TableColumn<>("Qté");
        colQte.setCellValueFactory(new PropertyValueFactory<>("quantite"));
        colQte.setMaxWidth(70);
        colQte.setStyle("-fx-alignment: CENTER;");

        TableColumn<LigneVente, String> colPrixU = new TableColumn<>("Prix unit.");
        colPrixU.setCellValueFactory(new PropertyValueFactory<>("prixUnit"));
        colPrixU.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<LigneVente, String> colTotal = new TableColumn<>("Total");
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colTotal.setStyle("-fx-alignment: CENTER-RIGHT;");
        colTotal.setCellFactory(
                new javafx.util.Callback<
                        TableColumn<LigneVente, String>,
                        TableCell<LigneVente, String>>() {
                    public TableCell<LigneVente, String> call(
                            TableColumn<LigneVente, String> c) {
                        return new TableCell<LigneVente, String>() {
                            @Override protected void updateItem(String v, boolean empty) {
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

        tableLignes.getColumns().addAll(colProduit, colQte, colPrixU, colTotal);

        // Menu contextuel — Supprimer ligne
        final ContextMenu ctxMenu = new ContextMenu();
        MenuItem mDelete = new MenuItem("🗑  Supprimer cette ligne");
        mDelete.setStyle("-fx-font-family: Georgia; -fx-font-size: 12;");
        mDelete.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                LigneVente sel = tableLignes.getSelectionModel().getSelectedItem();
                if (sel != null) {
                    lignes.remove(sel);
                    updateTotal();
                }
            }
        });
        ctxMenu.getItems().add(mDelete);
        tableLignes.setContextMenu(ctxMenu);

        // Clic sur une ligne → pré-remplit le formulaire pour modification
        tableLignes.setOnMouseClicked(new EventHandler<javafx.scene.input.MouseEvent>() {
            public void handle(javafx.scene.input.MouseEvent ev) {
                LigneVente sel = tableLignes.getSelectionModel().getSelectedItem();
                if (sel != null) {
                    editingIndexBS = lignes.indexOf(sel);
                    for (ProduitItem p : allProduits) {
                        if (p.id == sel.getIdProduit()) {
                            // Bloquer le listener de filtrage le temps du setValue
                            filteringProducts = true;
                            // Restaurer la liste complète pour que la valeur soit trouvable
                            cmbProduit.setItems(
                                    FXCollections.observableArrayList(allProduits));
                            // setValue() → StringConverter.toString(p) → affiche p.designation
                            // NE PAS appeler getEditor().clear() ensuite :
                            // cela déclencherait fromString("") → null → getValue() == null
                            cmbProduit.setValue(p);
                            filteringProducts = false;
                            break;
                        }
                    }
                    txtQuantite.setText(String.valueOf(sel.getQuantite()));
                    // Rendre le bouton Modifier visible
                    btnModifierBS.setVisible(true);
                    btnModifierBS.setManaged(true);
                }
            }
        });

        // Lignes alternées
        tableLignes.setRowFactory(
                new javafx.util.Callback<
                        TableView<LigneVente>, TableRow<LigneVente>>() {
                    public TableRow<LigneVente> call(TableView<LigneVente> t) {
                        final TableRow<LigneVente> row = new TableRow<LigneVente>() {
                            @Override protected void updateItem(LigneVente item,
                                                                boolean empty) {
                                super.updateItem(item, empty);
                                if (empty || item == null) {
                                    setStyle("-fx-background-color: transparent;");
                                } else if (isSelected()) {
                                    setStyle("-fx-background-color: #E8D5EF;" +
                                            "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                } else {
                                    setStyle("-fx-background-color: " +
                                            (getIndex() % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
                                            "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                }
                            }
                        };
                        row.setOnMouseEntered(new EventHandler<MouseEvent>() {
                            public void handle(MouseEvent e) {
                                if (!row.isEmpty())
                                    row.setStyle("-fx-background-color: #FFF8F0;" +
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
                                                (row.getIndex() % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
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
                                                        (row.getIndex() % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
                                                        "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                            }
                                        }
                                    }
                                }
                        );
                        return row;
                    }
                }
        );

        VBox tableWrap = new VBox(tableLignes);
        tableWrap.setPadding(new Insets(12, 16, 16, 16));
        VBox.setVgrow(tableWrap, Priority.ALWAYS);

        panel.getChildren().addAll(panelHeader, tableWrap);

        panel.setOpacity(0);
        FadeTransition ft = new FadeTransition(Duration.millis(500), panel);
        ft.setFromValue(0); ft.setToValue(1);
        ft.setDelay(Duration.millis(80));
        ft.play();

        return panel;
    }

    private Label emptyLabel() {
        Label l = new Label("Aucune ligne ajoutée.\nSélectionnez un produit et cliquez \"+  Ajouter la ligne\".");
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 12));
        l.setTextFill(Color.web(TEXT_LIGHT));
        l.setWrapText(true);
        return l;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CHARGEMENT DES DONNÉES
    // ─────────────────────────────────────────────────────────────────────────
    private void loadClients() {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            Statement st = conn.createStatement();
            // Exclure les anciens enregistrements de passage (nom LIKE 'P-...')
            // créés par l'ancienne logique — seuls les clients fidèles doivent apparaître
            ResultSet rs = st.executeQuery(
                    "SELECT id_client, nom FROM client " +
                            "WHERE nom NOT LIKE 'P-%' " +
                            "ORDER BY nom ASC");
            while (rs.next())
                cmbClient.getItems().add(
                        new ClientItem(rs.getInt("id_client"), rs.getString("nom")));
            rs.close(); st.close(); conn.close();
        } catch (SQLException e) {
            showStatus("Impossible de charger la liste des clients. Vérifiez la connexion.", false);
        }
    }

    private void loadProduits() {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT id_produit, designation, prix, qte FROM produit ORDER BY designation ASC");
            while (rs.next()) {
                allProduits.add(new ProduitItem(
                        rs.getInt("id_produit"),
                        rs.getString("designation"),
                        rs.getDouble("prix"),
                        rs.getInt("qte")));
            }
            // Mettre les produits dans le ComboBox
            cmbProduit.setItems(FXCollections.observableArrayList(allProduits));
            rs.close(); st.close(); conn.close();
        } catch (SQLException e) {
            showStatus("Impossible de charger la liste des produits. Vérifiez la connexion.", false);
        }
    }

    // ── Rafraîchir le stock d'un produit depuis la DB ──────────────────────
    private int getStockActuel(int idProduit) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return 0;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT qte FROM produit WHERE id_produit = ?");
            ps.setInt(1, idProduit);
            ResultSet rs = ps.executeQuery();
            int qte = rs.next() ? rs.getInt(1) : 0;
            rs.close(); ps.close(); conn.close();
            return qte;
        } catch (SQLException e) { return 0; }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  LOGIQUE MÉTIER
    // ─────────────────────────────────────────────────────────────────────────

    /** Ajouter une ligne au tableau de la vente courante */
    private void handleAjouterLigne() {
        // Validation sélections
        ProduitItem produit = cmbProduit.getValue();
        if (produit == null) {
            showStatus("Veuillez sélectionner un produit.", false); return;
        }

        // Validation quantité
        int qte;
        try {
            qte = Integer.parseInt(txtQuantite.getText().trim());
            if (qte <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            showStatus("La quantité doit être un entier positif.", false); return;
        }

        // Vérification stock en temps réel
        int stockActuel = getStockActuel(produit.id);
        produit.qteStock = stockActuel; // mise à jour locale

        // Calculer qté déjà dans les lignes pour ce produit
        int dejaEnLignes = 0;
        for (LigneVente l : lignes)
            if (l.getIdProduit() == produit.id) dejaEnLignes += l.getQuantite();

        if (qte + dejaEnLignes > stockActuel) {
            showStatus(
                    "Stock insuffisant pour ce produit."
                            + " Stock disponible : " + stockActuel + " unité(s)."
                            + " Quantité demandée : " + (qte + dejaEnLignes) + " unité(s)."
                    , false);
            return;
        }

        // Ajouter la ligne
        lignes.add(new LigneVente(produit.id, produit.designation, qte, produit.prix));
        updateTotal();
        updateStockLabel(produit, stockActuel - dejaEnLignes - qte);

        // Réinitialiser sélection produit / qté
        filteringProducts = true;
        cmbProduit.setValue(null);
        cmbProduit.setItems(FXCollections.observableArrayList(allProduits));
        if (cmbProduit.getEditor() != null) cmbProduit.getEditor().clear();
        filteringProducts = false;
        txtQuantite.clear();
        lblStockDispo.setText("Stock disponible : —");
        lblStockDispo.setTextFill(Color.web(TEXT_LIGHT));

        showStatus("Ligne ajoutée : " + produit.designation + " × " + qte, true);
    }

    /** Valider la vente complète — transaction atomique */
    private void handleValiderVente() {
        if (cmbTypeVente.getValue() == null) {
            showStatus("Veuillez sélectionner le type de vente.", false); return;
        }
        if (cmbModePaiement.getValue() == null) {
            showStatus("Veuillez sélectionner le mode de paiement.", false); return;
        }
        if (rbFidele.isSelected() && cmbClient.getValue() == null) {
            showStatus("Veuillez sélectionner un client fidèle.", false); return;
        }
        if (datePicker.getValue() == null) {
            showStatus("Veuillez saisir une date.", false); return;
        }
        if (lignes.isEmpty()) {
            showStatus("Ajoutez au moins une ligne avant de valider.", false); return;
        }

        Connection conn = DatabaseConnection.connect();
        if (conn == null) {
            showStatus("Connexion à la base de données impossible.", false); return;
        }

        try {
            // Transaction manuelle
            conn.setAutoCommit(false);

            // ── 1. Déterminer l'id_client ──────────────────────────────────────
            // Règle métier : seuls les clients FIDÈLES sont enregistrés dans la table client.
            // Les clients de PASSAGE ne sont JAMAIS insérés en base ; id_client = NULL dans bs.
            int idClientForBS = rbPassage.isSelected()
                    ? -1                          // -1 → NULL sera écrit dans bs.id_client
                    : cmbClient.getValue().id;    // client fidèle → id existant

            // ── 2. INSERT bs (type_vente + mode_paiement persistés) ─────────────
            String typeVenteBS   = (cmbTypeVente.getValue()    != null)
                    ? cmbTypeVente.getValue()    : "Vente en magasin";
            String modePaiBS     = (cmbModePaiement.getValue() != null)
                    ? cmbModePaiement.getValue() : "Espèces";

            PreparedStatement psBS = conn.prepareStatement(
                    "INSERT INTO bs (date_bs, id_client, type_vente, mode_paiement) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            psBS.setDate(1, Date.valueOf(datePicker.getValue()));
            // Client fidèle → id réel | Client de passage → NULL (non stocké dans client)
            if (idClientForBS > 0) {
                psBS.setInt(2, idClientForBS);
            } else {
                psBS.setNull(2, java.sql.Types.INTEGER);
            }
            psBS.setString(3, typeVenteBS);
            psBS.setString(4, modePaiBS);
            psBS.executeUpdate();

            // Récupérer l'id_bs généré
            int idBS = -1;
            ResultSet generatedKeys = psBS.getGeneratedKeys();
            if (generatedKeys.next()) idBS = generatedKeys.getInt(1);
            generatedKeys.close();
            psBS.close();

            if (idBS == -1) {
                conn.rollback();
                showStatus("Erreur : impossible de récupérer l'identifiant du bon.", false);
                conn.close(); return;
            }

            // ── 3. INSERT dbs + UPDATE produit pour chaque ligne ──────────────
            PreparedStatement psDBS = conn.prepareStatement(
                    "INSERT INTO dbs (id_bs, id_produit, quantite) VALUES (?, ?, ?)");
            PreparedStatement psProduit = conn.prepareStatement(
                    "UPDATE produit SET qte = qte - ? WHERE id_produit = ? AND qte >= ?");

            for (LigneVente ligne : lignes) {
                // Vérification finale du stock (dans la transaction)
                PreparedStatement psCheck = conn.prepareStatement(
                        "SELECT qte FROM produit WHERE id_produit = ? FOR UPDATE");
                psCheck.setInt(1, ligne.getIdProduit());
                ResultSet rsCheck = psCheck.executeQuery();
                int stockFinal = rsCheck.next() ? rsCheck.getInt(1) : 0;
                rsCheck.close(); psCheck.close();

                if (stockFinal < ligne.getQuantite()) {
                    conn.rollback();
                    showStatus(
                            "Stock insuffisant pour le produit \"" + ligne.getProduit() + "\"."
                                    + " Stock réel disponible : " + stockFinal + " unité(s). Vente annulée.",
                            false);
                    conn.close(); return;
                }

                // INSERT dbs
                psDBS.setInt(1, idBS);
                psDBS.setInt(2, ligne.getIdProduit());
                psDBS.setInt(3, ligne.getQuantite());
                psDBS.addBatch();

                // UPDATE produit
                psProduit.setInt(1, ligne.getQuantite());
                psProduit.setInt(2, ligne.getIdProduit());
                psProduit.setInt(3, ligne.getQuantite());
                psProduit.addBatch();
            }

            psDBS.executeBatch();
            psDBS.close();
            psProduit.executeBatch();
            psProduit.close();

            // ── 4. COMMIT ─────────────────────────────────────────────────────
            conn.commit();
            conn.close();

            // Succès
            // ── 5. Capturer avant resetForm() ─────────────────────────────
            final int idBSFinal = idBS;
            final java.time.LocalDate dateBon = datePicker.getValue();
            // Nom pour la facture : texte fixe pour les passages, nom réel pour les fidèles
            final String nomClientFac = rbPassage.isSelected()
                    ? "Client de passage"
                    : cmbClient.getValue().nom;
            final java.util.List<String[]> lignesSnap =
                    new java.util.ArrayList<String[]>();
            for (LigneVente lv : lignes) {
                lignesSnap.add(new String[]{
                        lv.getProduit(),
                        String.valueOf(lv.getQuantite()),
                        lv.getPrixUnit(),
                        lv.getTotal()
                });
            }
            final String totalStr       = lblTotalGeneral.getText();
            final String typeVenteFinal  = cmbTypeVente.getValue();
            final String modePaieFinal   = cmbModePaiement.getValue();

            showStatus("✔  Vente enregistrée avec succès ! (BS N°" + idBS + ")", true);
            resetForm();

            // ── 6. Proposer la facture ──────────────────────────────────────
            javafx.scene.control.Alert factureAlert =
                    new javafx.scene.control.Alert(
                            javafx.scene.control.Alert.AlertType.CONFIRMATION);
            factureAlert.setTitle("Générer la facture");
            factureAlert.setHeaderText(null);
            factureAlert.setContentText(
                    "Vente BS N°" + String.format("%04d", idBSFinal)
                            + " enregistrée !\nVoulez-vous générer la facture ?");
            factureAlert.getDialogPane().setStyle(
                    "-fx-background-color: #FFFFFF; -fx-font-family: Georgia;");
            final javafx.scene.control.ButtonType btnOui =
                    new javafx.scene.control.ButtonType(
                            "  Oui, générer  ",
                            javafx.scene.control.ButtonBar.ButtonData.YES);
            final javafx.scene.control.ButtonType btnNon =
                    new javafx.scene.control.ButtonType(
                            "  Non, merci  ",
                            javafx.scene.control.ButtonBar.ButtonData.NO);
            factureAlert.getButtonTypes().setAll(btnOui, btnNon);

            factureAlert.showAndWait().ifPresent(
                    new java.util.function.Consumer<javafx.scene.control.ButtonType>() {
                        public void accept(
                                javafx.scene.control.ButtonType r) {
                            if (r == btnOui) {
                                new FactureView(
                                        idBSFinal, nomClientFac, dateBon,
                                        lignesSnap, totalStr,
                                        modePaieFinal, typeVenteFinal).show();
                            }
                        }
                    }
            );

        } catch (SQLException ex) {
            try { conn.rollback(); conn.close(); } catch (SQLException ignored) {}
            showStatus("Une erreur est survenue lors de l'enregistrement de la vente. Veuillez réessayer.", false);
        }
    }

    /** Recalculer le total général affiché */
    private void updateTotal() {
        double total = 0;
        for (LigneVente l : lignes) {
            try {
                total += Double.parseDouble(
                        l.getTotal().replace(" DH", "").replace(",", "."));
            } catch (NumberFormatException ignored) {}
        }
        lblTotalGeneral.setText(String.format("%.2f DH", total));
    }

    private void updateStockLabel(ProduitItem p, int newQte) {
        String color = newQte < 5 ? DANGER : newQte < 15 ? WARNING_COLOR : SUCCESS;
        lblStockDispo.setText("Stock restant après ajout : " + newQte + " unité(s)");
        lblStockDispo.setTextFill(Color.web(color));
    }

    /** Réinitialiser le formulaire complet */
    private void resetForm() {
        // Réinitialiser type de vente et mode de paiement
        cmbTypeVente.setValue("Vente en magasin");
        cmbModePaiement.setValue("Espèces");
        // Restaurer la liste complète des produits
        filteringProducts = true;
        cmbProduit.setItems(FXCollections.observableArrayList(allProduits));
        if (cmbProduit.getEditor() != null) cmbProduit.getEditor().clear();
        filteringProducts = false;
        // Revenir au mode "Client de passage"
        rbPassage.setSelected(true);
        clientPassageBox.setVisible(true);
        clientPassageBox.setManaged(true);
        clientFideleBox.setVisible(false);
        clientFideleBox.setManaged(false);
        cmbClient.setValue(null);

        cmbProduit.setValue(null);
        txtQuantite.clear();
        datePicker.setValue(LocalDate.now());
        lblStockDispo.setText("Stock disponible : —");
        lblStockDispo.setTextFill(Color.web(TEXT_LIGHT));
        lignes.clear();
        lblTotalGeneral.setText("0.00 DH");
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);
        refreshPassageLabel();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS DE STYLE — miroir exact des autres vues
    // ─────────────────────────────────────────────────────────────────────────
    /** Récupère le nom d'un client par son id et le formate pour l'affichage */

    /** Affiche un libellé simple pour le client de passage — sans requête DB */
    private void refreshPassageLabel() {
        if (lblPassageInfo == null) return;
        LocalDate date = (datePicker != null && datePicker.getValue() != null)
                ? datePicker.getValue() : LocalDate.now();
        String dateStr = date.format(
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        // Libellé purement informatif — aucune interrogation de la table client
        lblPassageInfo.setText(
                "\uD83D\uDC64  Client de passage   —   " + dateStr);
    }

    /** Crée un RadioButton stylisé */
    private RadioButton buildRadioBtn(String text, ToggleGroup group, boolean selected) {
        RadioButton rb = new RadioButton(text);
        rb.setToggleGroup(group);
        rb.setSelected(selected);
        rb.setFont(Font.font("Georgia", 12));
        rb.setTextFill(Color.web(TEXT_DARK));
        rb.setStyle("-fx-cursor: hand;");
        return rb;
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
        l.setTextFill(Color.web(TEXT_MID));
        return l;
    }

    private void applyFieldStyle(TextInputControl f) {
        f.setPrefHeight(42);
        f.setMaxWidth(Double.MAX_VALUE);
        f.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-text-fill: "        + TEXT_DARK  + ";" +
                        "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-border-width: 1.2;" +
                        "-fx-font-size: 13;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-padding: 0 14 0 14;"
        );
    }

    private void addFocusStyle(final TextInputControl f) {
        f.focusedProperty().addListener(new ChangeListener<Boolean>() {
            public void changed(ObservableValue<? extends Boolean> obs,
                                Boolean old, Boolean focused) {
                String base =
                        "-fx-background-color: " + FIELD_BG + ";" +
                                "-fx-text-fill: " + TEXT_DARK + ";" +
                                "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                                "-fx-background-radius: 12;" +
                                "-fx-border-radius: 12;" +
                                "-fx-border-width: 1.5;" +
                                "-fx-font-size: 13;" +
                                "-fx-font-family: Georgia;" +
                                "-fx-padding: 0 14 0 14;";
                f.setStyle(focused
                        ? base + "-fx-border-color: " + WARNING_COLOR + ";"
                        : base + "-fx-border-color: " + FIELD_BORDER + ";");
            }
        });
    }

    private <T> void styleComboBox(ComboBox<T> cb) {
        cb.setPrefHeight(42);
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

    private Button buildActionButton(String text,
                                     final String c1, final String c2) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        b.setCursor(Cursor.HAND);
        final String normal =
                "-fx-background-color: linear-gradient(to right," + c1 + "," + c2 + ");" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 22 9 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(201,184,232,0.40),12,0.2,0,4);";
        final String hover =
                "-fx-background-color: linear-gradient(to right," + c1 + "CC," + c2 + "CC);" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 22 9 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(201,184,232,0.60),16,0.25,0,5);";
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
                "-fx-background-color: transparent;" +
                        "-fx-text-fill: "    + color + ";" +
                        "-fx-border-color: " + color + "60;" +
                        "-fx-border-radius: 22;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-width: 1.4;" +
                        "-fx-padding: 8 20 8 20;";
        final String hover =
                "-fx-background-color: " + color + "18;" +
                        "-fx-text-fill: "    + color + ";" +
                        "-fx-border-color: " + color + ";" +
                        "-fx-border-radius: 22;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-width: 1.4;" +
                        "-fx-padding: 8 20 8 20;";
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
            // auto-hide après 4 secondes
            javafx.animation.PauseTransition pause =
                    new javafx.animation.PauseTransition(Duration.seconds(4));
            pause.setOnFinished(new EventHandler<ActionEvent>() {
                public void handle(ActionEvent e) {
                    statusLabel.setVisible(false);
                    statusLabel.setManaged(false);
                }
            });
            pause.play();
        }
    }
}