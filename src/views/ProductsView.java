package views;

import database.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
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
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ProductsView extends VBox {

    // ── Palette — identical to LoginView / DashboardView ────────────────────────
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

    // ── Table model ──────────────────────────────────────────────────────────
    public static class Product {
        private final SimpleIntegerProperty idProduit;
        private final SimpleStringProperty  designation;
        private final SimpleStringProperty  prix;
        private final SimpleIntegerProperty qte;
        private final SimpleIntegerProperty idCategorie;

        public Product(int idProduit, String designation, double prix, int qte, int idCategorie) {
            this.idProduit   = new SimpleIntegerProperty(idProduit);
            this.designation = new SimpleStringProperty(designation);
            this.prix        = new SimpleStringProperty(String.format(java.util.Locale.US, "%.2f", prix));
            this.qte         = new SimpleIntegerProperty(qte);
            this.idCategorie = new SimpleIntegerProperty(idCategorie);
        }

        public int getIdProduit()        { return idProduit.get(); }
        public String getDesignation()   { return designation.get(); }
        public String getPrix()          { return prix.get(); }
        public int getQte()              { return qte.get(); }
        public int getIdCategorie()      { return idCategorie.get(); }
    }

    // ── Modèle ComboBox catégorie ────────────────────────────────────────────
    private static class CategorieItem {
        final int    id;
        final String nom;
        CategorieItem(int id, String nom) { this.id = id; this.nom = nom; }
        public String toString() { return nom; }
    }

    private TableView<Product> table;
    private ObservableList<Product> productList = FXCollections.observableArrayList();
    private Label totalCountLabel;
    private TextField searchField;

    public ProductsView() {
        buildUI();
        loadProducts();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  ROOT
    // ─────────────────────────────────────────────────────────────────────────
    private void buildUI() {
        this.setPrefSize(920, 640);
        this.setStyle("-fx-background-color: " + BG_MAIN + ";");
        this.setSpacing(0);

        this.getChildren().addAll(
                buildHeader(),
                buildToolbar(),
                buildTableCard()
        );
    }

    // ── Header ────────────────────────────────────────────────────────────────
    private HBox buildHeader() {
        HBox header = new HBox();
        header.setPrefHeight(68);
        header.setMinHeight(68);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 28, 0, 28));
        header.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-border-color: " + SOFT_PINK + ";" +
                        "-fx-border-width: 0 0 1.5 0;"
        );
        DropShadow hs = new DropShadow();
        hs.setColor(Color.web(LAVENDER, 0.18));
        hs.setRadius(10); hs.setOffsetY(3);
        header.setEffect(hs);

        VBox titleBox = new VBox(3);
        Label title = new Label("Gestion des Produits");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label("Catalogue complet de vos articles en stock");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        totalCountLabel = new Label("0 produits");
        totalCountLabel.setFont(Font.font("Georgia", 11));
        totalCountLabel.setTextFill(Color.web(TEXT_LIGHT));
        totalCountLabel.setPadding(new Insets(6, 14, 6, 14));
        totalCountLabel.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;"
        );

        header.getChildren().addAll(titleBox, spacer, totalCountLabel);
        return header;
    }

    // ── Toolbar: search + Add/Edit/Delete ────────────────────────────────────
    private HBox buildToolbar() {
        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(20, 28, 16, 28));

        // search field
        searchField = new TextField();
        searchField.setPromptText("Rechercher un produit...");
        searchField.setPrefWidth(280);
        applyFieldStyle(searchField);
        addFocusStyle(searchField);
        searchField.textProperty().addListener((obs, oldV, newV) -> filterProducts(newV));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addBtn    = buildActionButton("+  Ajouter",   BLUSH_PINK, LAVENDER);
        Button editBtn   = buildOutlineButton("✎  Modifier", DEEP_LAVENDER);
        Button deleteBtn = buildOutlineButton("🗑  Supprimer", DANGER);
        Button refreshBtn = buildOutlineButton("↻  Actualiser", DEEP_LAVENDER);

        addBtn.setOnAction(e -> openProductForm(null));
        editBtn.setOnAction(e -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert("Aucune sélection", "Veuillez sélectionner un produit à modifier.", false);
                return;
            }
            openProductForm(selected);
        });
        deleteBtn.setOnAction(e -> {
            Product selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) {
                showAlert("Aucune sélection", "Veuillez sélectionner un produit à supprimer.", false);
                return;
            }
            confirmAndDelete(selected);
        });
        refreshBtn.setOnAction(e -> loadProducts());

        toolbar.getChildren().addAll(searchField, spacer, refreshBtn, editBtn, deleteBtn, addBtn);
        return toolbar;
    }

    // ── Table card ────────────────────────────────────────────────────────────
    private VBox buildTableCard() {
        VBox card = new VBox(0);
        VBox.setMargin(card, new Insets(0, 28, 28, 28));
        card.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.20));
        sh.setRadius(20); sh.setOffsetY(7); sh.setSpread(0.02);
        card.setEffect(sh);
        VBox.setVgrow(card, Priority.ALWAYS);

        // header strip
        HBox cardHeader = new HBox();
        cardHeader.setPadding(new Insets(16, 22, 14, 22));
        cardHeader.setStyle(
                "-fx-background-color: linear-gradient(to right,#FFF0F8,#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Liste des Produits");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));
        cardHeader.getChildren().add(hTitle);

        // table
        table = buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        VBox tableWrap = new VBox(table);
        tableWrap.setPadding(new Insets(12, 16, 16, 16));
        VBox.setVgrow(tableWrap, Priority.ALWAYS);

        card.getChildren().addAll(cardHeader, tableWrap);

        card.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(480), card);
        fade.setFromValue(0); fade.setToValue(1);
        fade.setDelay(Duration.millis(60));
        fade.play();

        return card;
    }

    @SuppressWarnings("unchecked")
    private TableView<Product> buildTable() {
        TableView<Product> tv = new TableView<>();
        tv.setItems(productList);
        tv.setEditable(false);
        tv.setPlaceholder(emptyStateLabel());
        tv.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background-radius: 12;" +
                        "-fx-table-cell-border-color: transparent;"
        );
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Product, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("idProduit"));
        colId.setMaxWidth(70);
        colId.setStyle("-fx-alignment: CENTER;");

        TableColumn<Product, String> colDesignation = new TableColumn<>("Désignation");
        colDesignation.setCellValueFactory(new PropertyValueFactory<>("designation"));

        TableColumn<Product, String> colPrix = new TableColumn<>("Prix (DH)");
        colPrix.setCellValueFactory(new PropertyValueFactory<>("prix"));
        colPrix.setStyle("-fx-alignment: CENTER-RIGHT;");

        TableColumn<Product, Integer> colQte = new TableColumn<>("Quantité");
        colQte.setCellValueFactory(new PropertyValueFactory<>("qte"));
        colQte.setStyle("-fx-alignment: CENTER;");
        colQte.setCellFactory(new javafx.util.Callback<TableColumn<Product, Integer>, TableCell<Product, Integer>>() {
            public TableCell<Product, Integer> call(TableColumn<Product, Integer> column) {
                return new TableCell<Product, Integer>() {
                    @Override
                    protected void updateItem(Integer qte, boolean empty) {
                        super.updateItem(qte, empty);
                        if (empty || qte == null) {
                            setText(null);
                            setGraphic(null);
                        } else {
                            Label chip = new Label(String.valueOf(qte));
                            chip.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
                            String color = qte < 5 ? DANGER : (qte < 15 ? "#F5A97F" : SUCCESS);
                            chip.setTextFill(Color.web(color));
                            chip.setPadding(new Insets(3, 12, 3, 12));
                            chip.setStyle(
                                    "-fx-background-color: " + color + "20;" +
                                            "-fx-background-radius: 20;" +
                                            "-fx-border-color: " + color + "40;" +
                                            "-fx-border-radius: 20;" +
                                            "-fx-border-width: 1;"
                            );
                            setGraphic(chip);
                            setText(null);
                            setAlignment(Pos.CENTER);
                        }
                    }
                };
            }
        });

        TableColumn<Product, Integer> colCategorie = new TableColumn<>("ID Catégorie");
        colCategorie.setCellValueFactory(new PropertyValueFactory<>("idCategorie"));
        colCategorie.setStyle("-fx-alignment: CENTER;");

        tv.getColumns().addAll(colId, colDesignation, colPrix, colQte, colCategorie);

        // header + row styling via inline CSS string (no external .css file)
        tv.setRowFactory(new javafx.util.Callback<TableView<Product>, TableRow<Product>>() {
            public TableRow<Product> call(TableView<Product> tableView) {
                final TableRow<Product> row = new TableRow<Product>() {
                    @Override
                    protected void updateItem(Product item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setStyle("-fx-background-color: transparent;");
                        } else if (isSelected()) {
                            setStyle("-fx-background-color: #E8D5EF;" +
                                    "-fx-font-family: Georgia; -fx-font-size: 12px;" + "-fx-text-fill: " + TEXT_DARK + ";");
                        } else {
                            int idx = getIndex();
                            setStyle(
                                    "-fx-background-color: " + (idx % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
                                            "-fx-font-family: Georgia;" +
                                            "-fx-font-size: 12px;" +
                                            "-fx-text-fill: " + TEXT_DARK + ";"
                            );
                        }
                    }
                };
                row.setOnMouseEntered(new EventHandler<MouseEvent>() {
                    public void handle(MouseEvent e) {
                        if (!row.isEmpty()) {
                            row.setStyle(
                                    "-fx-background-color: #FFF0F8;" +
                                            "-fx-font-family: Georgia;" +
                                            "-fx-font-size: 12px;" +
                                            "-fx-text-fill: " + TEXT_DARK + ";"
                            );
                        }
                    }
                });
                row.setOnMouseExited(new EventHandler<MouseEvent>() {
                    public void handle(MouseEvent e) {
                        if (!row.isEmpty()) {
                            if (row.isSelected()) {
                                row.setStyle("-fx-background-color: #E8D5EF;" +
                                        "-fx-font-family: Georgia; -fx-font-size: 12px;" + "-fx-text-fill: " + TEXT_DARK + ";");
                            } else {
                                int idx = row.getIndex();
                                row.setStyle(
                                        "-fx-background-color: " + (idx % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
                                                "-fx-font-family: Georgia;" +
                                                "-fx-font-size: 12px;" +
                                                "-fx-text-fill: " + TEXT_DARK + ";"
                                );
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
                                                "-fx-font-family: Georgia; -fx-font-size: 12px;" +
                                                "-fx-text-fill: " + TEXT_DARK + ";");
                                    } else {
                                        int idx = row.getIndex();
                                        row.setStyle("-fx-background-color: " +
                                                (idx % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
                                                "-fx-font-family: Georgia; -fx-font-size: 12px;" +
                                                "-fx-text-fill: " + TEXT_DARK + ";");
                                    }
                                }
                            }
                        }
                );
                return row;
            }
        });

        return tv;
    }

    private Label emptyStateLabel() {
        Label l = new Label("Aucun produit trouvé.");
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        l.setTextFill(Color.web(TEXT_LIGHT));
        return l;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  DATABASE OPERATIONS
    // ─────────────────────────────────────────────────────────────────────────
    private void loadProducts() {
        productList.clear();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) {
            showAlert("Erreur de connexion", "Impossible de se connecter à la base de données.", false);
            return;
        }
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT id_produit, designation, prix, qte, id_categorie FROM produit ORDER BY id_produit DESC");
            while (rs.next()) {
                productList.add(new Product(
                        rs.getInt("id_produit"),
                        rs.getString("designation"),
                        rs.getDouble("prix"),
                        rs.getInt("qte"),
                        rs.getInt("id_categorie")
                ));
            }
            rs.close();
            st.close();
            conn.close();
        } catch (SQLException e) {
            showAlert("Chargement impossible", "Impossible de charger les produits.\nVérifiez la connexion à la base de données.", false);
        }
        totalCountLabel.setText(productList.size() + " produits");
    }

    private void filterProducts(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            table.setItems(productList);
            return;
        }
        String lower = keyword.toLowerCase().trim();
        ObservableList<Product> filtered = FXCollections.observableArrayList();
        for (Product p : productList) {
            if (p.getDesignation().toLowerCase().contains(lower)
                    || String.valueOf(p.getIdProduit()).contains(lower)) {
                filtered.add(p);
            }
        }
        table.setItems(filtered);
    }

    private void confirmAndDelete(final Product product) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer la suppression");
        confirm.setHeaderText(null);
        confirm.setContentText("Voulez-vous vraiment supprimer \"" + product.getDesignation() + "\" ?");
        styleDialog(confirm);

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                deleteProduct(product.getIdProduit());
            }
        });
    }

    private void deleteProduct(int idProduit) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            PreparedStatement ps = conn.prepareStatement("DELETE FROM produit WHERE id_produit = ?");
            ps.setInt(1, idProduit);
            ps.executeUpdate();
            ps.close();
            conn.close();
            loadProducts();
            showAlert("Succès", "Produit supprimé avec succès.", true);
        } catch (SQLException e) {
            showAlert("Suppression impossible",
                    "Impossible de supprimer ce produit car il est déjà utilisé\n"
                            + "dans un Bon d'Entrée ou un Bon de Sortie.", false);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  ADD / EDIT FORM (modal dialog, same visual language)
    // ─────────────────────────────────────────────────────────────────────────
    private void openProductForm(final Product existing) {
        final Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(existing == null ? "Ajouter un produit" : "Modifier le produit");
        dialog.setResizable(false);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: " + WHITE + ";");

        // top accent line
        Rectangle accent = new Rectangle(380, 4);
        accent.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(BLUSH_PINK)), new Stop(1, Color.web(LAVENDER))));

        VBox inner = new VBox(0);
        inner.setPadding(new Insets(28, 32, 28, 32));

        Label formTitle = new Label(existing == null ? "Nouveau Produit" : "Modifier le Produit");
        formTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 19));
        formTitle.setTextFill(Color.web(TEXT_DARK));
        VBox.setMargin(formTitle, new Insets(0, 0, 22, 0));

        Label desigLabel = fieldLabel("Désignation");
        final TextField desigField = new TextField();
        applyFieldStyle(desigField);
        addFocusStyle(desigField);
        if (existing != null) desigField.setText(existing.getDesignation());
        VBox.setMargin(desigLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(desigField, new Insets(0, 0, 16, 0));

        Label prixLabel = fieldLabel("Prix (DH)");
        final TextField prixField = new TextField();
        applyFieldStyle(prixField);
        addFocusStyle(prixField);
        if (existing != null) prixField.setText(existing.getPrix());
        VBox.setMargin(prixLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(prixField, new Insets(0, 0, 16, 0));

        Label qteLabel = fieldLabel("Quantité");
        final TextField qteField = new TextField();
        applyFieldStyle(qteField);
        addFocusStyle(qteField);
        if (existing != null) qteField.setText(String.valueOf(existing.getQte()));
        VBox.setMargin(qteLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(qteField, new Insets(0, 0, 16, 0));

        Label catLabel = fieldLabel("Catégorie");
        final ComboBox<CategorieItem> catCombo = new ComboBox<>(loadCategoriesForCombo());
        catCombo.setPrefHeight(42);
        catCombo.setMaxWidth(Double.MAX_VALUE);
        catCombo.setPromptText("Sélectionner une catégorie...");
        catCombo.setStyle(
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-border-color: "     + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-background-radius: 12;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-font-size: 13;"
        );
        // Pré-sélection lors d'une modification (select by index — fiable en JavaFX 8)
        if (existing != null) {
            for (int i = 0; i < catCombo.getItems().size(); i++) {
                if (catCombo.getItems().get(i).id == existing.getIdCategorie()) {
                    catCombo.getSelectionModel().select(i);
                    break;
                }
            }
        }
        VBox.setMargin(catLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(catCombo, new Insets(0, 0, 8, 0));

        final Label errorLbl = new Label();
        errorLbl.setFont(Font.font("Georgia", 11));
        errorLbl.setTextFill(Color.web(DANGER));
        errorLbl.setWrapText(true);
        errorLbl.setVisible(false);
        errorLbl.setManaged(false);
        VBox.setMargin(errorLbl, new Insets(0, 0, 14, 0));

        HBox btnRow = new HBox(10);
        btnRow.setAlignment(Pos.CENTER_RIGHT);
        VBox.setMargin(btnRow, new Insets(10, 0, 0, 0));

        Button cancelBtn = buildOutlineButton("Annuler", TEXT_MID);
        cancelBtn.setOnAction(e -> dialog.close());

        Button saveBtn = buildActionButton(existing == null ? "Ajouter" : "Enregistrer", BLUSH_PINK, LAVENDER);
        saveBtn.setOnAction(e -> {
            String desig = desigField.getText().trim();
            String prixTxt = prixField.getText().trim();
            String qteTxt  = qteField.getText().trim();
            if (desig.isEmpty() || prixTxt.isEmpty() || qteTxt.isEmpty()
                    || catCombo.getValue() == null) {
                errorLbl.setText("Tous les champs sont obligatoires.");
                errorLbl.setVisible(true); errorLbl.setManaged(true);
                return;
            }

            double prix;
            int qte;
            try {
                prix = Double.parseDouble(prixTxt.replace(",", "."));
                qte  = Integer.parseInt(qteTxt);
            } catch (NumberFormatException ex) {
                errorLbl.setText("Veuillez saisir des valeurs numériques valides pour le prix et la quantité.");
                errorLbl.setVisible(true); errorLbl.setManaged(true);
                return;
            }
            if (prix <= 0) {
                errorLbl.setText("Le prix doit être supérieur à 0 DH.");
                errorLbl.setVisible(true); errorLbl.setManaged(true); return;
            }
            if (qte < 0) {
                errorLbl.setText("La quantité ne peut pas être négative.");
                errorLbl.setVisible(true); errorLbl.setManaged(true); return;
            }
            if (desig.length() > 100) {
                errorLbl.setText("La désignation ne peut pas dépasser 100 caractères.");
                errorLbl.setVisible(true); errorLbl.setManaged(true); return;
            }
            int idCat = catCombo.getValue().id;

            boolean ok = (existing == null)
                    ? insertProduct(desig, prix, qte, idCat)
                    : updateProduct(existing.getIdProduit(), desig, prix, qte, idCat);

            if (ok) {
                dialog.close();
                loadProducts();
                showAlert("Succès",
                        existing == null ? "Produit ajouté avec succès." : "Produit modifié avec succès.", true);
            } else {
                errorLbl.setText("Enregistrement impossible. Vérifiez la connexion et réessayez.");
                errorLbl.setVisible(true); errorLbl.setManaged(true);
            }
        });

        // Entrée : navigation champs + soumission
        desigField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { prixField.requestFocus(); }
        });
        prixField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { qteField.requestFocus(); }
        });
        qteField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { saveBtn.fire(); }
        });
        btnRow.getChildren().addAll(cancelBtn, saveBtn);

        inner.getChildren().addAll(
                formTitle,
                desigLabel, desigField,
                prixLabel, prixField,
                qteLabel, qteField,
                catLabel, catCombo,
                errorLbl,
                btnRow
        );

        root.getChildren().addAll(accent, inner);

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web(LAVENDER, 0.35));
        shadow.setRadius(28); shadow.setOffsetY(8);
        root.setEffect(shadow);

        javafx.scene.Scene scene = new javafx.scene.Scene(root, 420, existing == null ? 470 : 470);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private boolean insertProduct(String designation, double prix, int qte, int idCategorie) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO produit (designation, prix, qte, id_categorie) VALUES (?, ?, ?, ?)");
            ps.setString(1, designation);
            ps.setDouble(2, prix);
            ps.setInt(3, qte);
            ps.setInt(4, idCategorie);
            ps.executeUpdate();
            ps.close();
            conn.close();
            return true;
        } catch (SQLException e) {
            // Erreur SQL — le formulaire informe l'utilisateur via le label d'erreur
            return false;
        }
    }

    private boolean updateProduct(int idProduit, String designation, double prix, int qte, int idCategorie) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "UPDATE produit SET designation = ?, prix = ?, qte = ?, id_categorie = ? WHERE id_produit = ?");
            ps.setString(1, designation);
            ps.setDouble(2, prix);
            ps.setInt(3, qte);
            ps.setInt(4, idCategorie);
            ps.setInt(5, idProduit);
            ps.executeUpdate();
            ps.close();
            conn.close();
            return true;
        } catch (SQLException e) {
            // Erreur SQL — le formulaire informe l'utilisateur via le label d'erreur
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CATÉGORIES — chargement pour le ComboBox
    // ─────────────────────────────────────────────────────────────────────────

    /** Charge toutes les catégories depuis MySQL et les retourne pour le ComboBox */
    private ObservableList<CategorieItem> loadCategoriesForCombo() {
        ObservableList<CategorieItem> list = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return list;
        try {
            java.sql.Statement st = conn.createStatement();
            java.sql.ResultSet rs = st.executeQuery(
                    "SELECT id_categorie, nom FROM categorie ORDER BY nom ASC");
            while (rs.next()) {
                list.add(new CategorieItem(
                        rs.getInt("id_categorie"),
                        rs.getString("nom")
                ));
            }
            rs.close(); st.close(); conn.close();
        } catch (SQLException e) {
            // Erreur chargement catégories — connexion DB vérifiée à l'ouverture du module
        }
        return list;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  STYLE HELPERS  (mirrors LoginView styling exactly)
    // ─────────────────────────────────────────────────────────────────────────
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
                        "-fx-text-fill: " + TEXT_DARK + ";" +
                        "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-border-width: 1.2;" +
                        "-fx-font-size: 13;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-padding: 0 14 0 14;"
        );
    }

    private void addFocusStyle(final TextInputControl f) {
        f.focusedProperty().addListener(new javafx.beans.value.ChangeListener<Boolean>() {
            public void changed(javafx.beans.value.ObservableValue<? extends Boolean> obs,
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
                        ? base + "-fx-border-color: " + BLUSH_PINK + ";"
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
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 22 9 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(201,184,232,0.40),12,0.2,0,4);";
        final String hover =
                "-fx-background-color: linear-gradient(to right," + c1 + "EE," + c2 + "EE);" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 22 9 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(201,184,232,0.60),16,0.25,0,5);";
        b.setStyle(normal);
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                b.setStyle(hover);
                ScaleTransition sc = new ScaleTransition(Duration.millis(140), b);
                sc.setToX(1.04); sc.setToY(1.04); sc.play();
            }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                b.setStyle(normal);
                ScaleTransition sc = new ScaleTransition(Duration.millis(140), b);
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
                        "-fx-text-fill: " + color + ";" +
                        "-fx-border-color: " + color + "60;" +
                        "-fx-border-radius: 22;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-width: 1.4;" +
                        "-fx-padding: 8 20 8 20;";
        final String hover =
                "-fx-background-color: " + color + "15;" +
                        "-fx-text-fill: " + color + ";" +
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

    private void showAlert(String title, String message, boolean success) {
        Alert alert = new Alert(success ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        styleDialog(alert);
        alert.showAndWait();
    }

    private void styleDialog(Alert alert) {
        DialogPane pane = alert.getDialogPane();
        pane.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-font-family: Georgia;"
        );
        pane.lookupButton(ButtonType.OK);
    }
}