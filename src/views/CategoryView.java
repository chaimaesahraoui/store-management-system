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
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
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

public class CategoryView extends VBox {

    // ── Palette identique à LoginView / DashboardView / ProductsView ──────────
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

    // ── Modèle de données ─────────────────────────────────────────────────────
    public static class Category {
        private final SimpleIntegerProperty idCategorie;
        private final SimpleStringProperty  nom;

        public Category(int idCategorie, String nom) {
            this.idCategorie = new SimpleIntegerProperty(idCategorie);
            this.nom         = new SimpleStringProperty(nom);
        }

        public int    getIdCategorie() { return idCategorie.get(); }
        public String getNom()         { return nom.get(); }
    }

    // ── Composants principaux ─────────────────────────────────────────────────
    private TableView<Category>          table;
    private ObservableList<Category>     categoryList = FXCollections.observableArrayList();
    private Label                        totalCountLabel;
    private TextField                    searchField;

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public CategoryView() {
        buildUI();
        loadCategories();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTION DE L'INTERFACE
    // ─────────────────────────────────────────────────────────────────────────
    private void buildUI() {
        this.setPrefSize(920, 640);
        this.setStyle("-fx-background-color: " + BG_MAIN + ";");
        this.setSpacing(0);
        this.getChildren().addAll(buildHeader(), buildToolbar(), buildTableCard());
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

        VBox titleBox = new VBox(3);
        Label title = new Label("Gestion des Catégories");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label("Classification de vos familles de produits");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        totalCountLabel = new Label("0 catégories");
        totalCountLabel.setFont(Font.font("Georgia", 11));
        totalCountLabel.setTextFill(Color.web(TEXT_LIGHT));
        totalCountLabel.setPadding(new Insets(6, 14, 6, 14));
        totalCountLabel.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: "      + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;"
        );

        header.getChildren().addAll(titleBox, spacer, totalCountLabel);
        return header;
    }

    // ── Barre d'outils ────────────────────────────────────────────────────────
    private HBox buildToolbar() {
        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(20, 28, 16, 28));

        searchField = new TextField();
        searchField.setPromptText("Rechercher une catégorie...");
        searchField.setPrefWidth(280);
        applyFieldStyle(searchField);
        addFocusStyle(searchField);
        searchField.textProperty().addListener(new ChangeListener<String>() {
            public void changed(ObservableValue<? extends String> obs, String o, String newVal) {
                filterCategories(newVal);
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = buildOutlineButton("↻  Actualiser",  DEEP_LAVENDER);
        Button editBtn    = buildOutlineButton("✎  Modifier",    DEEP_LAVENDER);
        Button deleteBtn  = buildOutlineButton("🗑  Supprimer",   DANGER);
        Button addBtn     = buildActionButton ("+  Ajouter",     BLUSH_PINK, LAVENDER);

        refreshBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { loadCategories(); }
        });

        editBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                Category selected = table.getSelectionModel().getSelectedItem();
                if (selected == null) {
                    showAlert("Aucune sélection",
                            "Veuillez sélectionner une catégorie à modifier.", false);
                    return;
                }
                openCategoryForm(selected);
            }
        });

        deleteBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                Category selected = table.getSelectionModel().getSelectedItem();
                if (selected == null) {
                    showAlert("Aucune sélection",
                            "Veuillez sélectionner une catégorie à supprimer.", false);
                    return;
                }
                confirmAndDelete(selected);
            }
        });

        addBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { openCategoryForm(null); }
        });

        toolbar.getChildren().addAll(searchField, spacer, refreshBtn, editBtn, deleteBtn, addBtn);
        return toolbar;
    }

    // ── Carte tableau ─────────────────────────────────────────────────────────
    private VBox buildTableCard() {
        VBox card = new VBox(0);
        VBox.setMargin(card, new Insets(0, 28, 28, 28));
        VBox.setVgrow(card, Priority.ALWAYS);
        card.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: "      + FIELD_BORDER + ";" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.20));
        sh.setRadius(20); sh.setOffsetY(7); sh.setSpread(0.02);
        card.setEffect(sh);

        // Bandeau supérieur
        HBox cardHeader = new HBox();
        cardHeader.setPadding(new Insets(16, 22, 14, 22));
        cardHeader.setStyle(
                "-fx-background-color: linear-gradient(to right,#FFF0F8,#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Liste des Catégories");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));
        cardHeader.getChildren().add(hTitle);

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

    // ── Construction du TableView ─────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private TableView<Category> buildTable() {
        final TableView<Category> tv = new TableView<>();
        tv.setItems(categoryList);
        tv.setEditable(false);
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setPlaceholder(emptyLabel());
        tv.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background-radius: 12;" +
                        "-fx-table-cell-border-color: transparent;"
        );

        // Colonne ID
        TableColumn<Category, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("idCategorie"));
        colId.setMaxWidth(100);
        colId.setStyle("-fx-alignment: CENTER;");

        // Colonne Nom avec badge coloré
        TableColumn<Category, String> colNom = new TableColumn<>("Nom de la catégorie");
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colNom.setCellFactory(
                new javafx.util.Callback<TableColumn<Category, String>, TableCell<Category, String>>() {
                    public TableCell<Category, String> call(TableColumn<Category, String> col) {
                        return new TableCell<Category, String>() {
                            @Override
                            protected void updateItem(String nom, boolean empty) {
                                super.updateItem(nom, empty);
                                if (empty || nom == null) {
                                    setText(null); setGraphic(null);
                                } else {
                                    Label badge = new Label("🏷  " + nom);
                                    badge.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
                                    badge.setTextFill(Color.web(DEEP_LAVENDER));
                                    badge.setPadding(new Insets(4, 14, 4, 14));
                                    badge.setStyle(
                                            "-fx-background-color: " + LAVENDER + "22;" +
                                                    "-fx-background-radius: 20;" +
                                                    "-fx-border-color: "      + LAVENDER + "55;" +
                                                    "-fx-border-radius: 20;" +
                                                    "-fx-border-width: 1;"
                                    );
                                    setGraphic(badge);
                                    setText(null);
                                }
                            }
                        };
                    }
                }
        );

        tv.getColumns().addAll(colId, colNom);

        // Style des lignes — alternance + hover
        tv.setRowFactory(
                new javafx.util.Callback<TableView<Category>, TableRow<Category>>() {
                    public TableRow<Category> call(TableView<Category> t) {
                        final TableRow<Category> row = new TableRow<Category>() {
                            @Override
                            protected void updateItem(Category item, boolean empty) {
                                super.updateItem(item, empty);
                                if (empty || item == null) {
                                    setStyle("-fx-background-color: transparent;");
                                } else if (isSelected()) {
                                    setStyle("-fx-background-color: #E8D5EF;" +
                                            "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                } else {
                                    int idx = getIndex();
                                    setStyle(
                                            "-fx-background-color: " +
                                                    (idx % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
                                                    "-fx-font-family: Georgia;" +
                                                    "-fx-font-size: 12px;"
                                    );
                                }
                            }
                        };
                        row.setOnMouseEntered(new EventHandler<MouseEvent>() {
                            public void handle(MouseEvent e) {
                                if (!row.isEmpty())
                                    row.setStyle(
                                            "-fx-background-color: #FFF0F8;" +
                                                    "-fx-font-family: Georgia;" +
                                                    "-fx-font-size: 12px;"
                                    );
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

        return tv;
    }

    private Label emptyLabel() {
        Label l = new Label("Aucune catégorie trouvée.");
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        l.setTextFill(Color.web(TEXT_LIGHT));
        return l;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  OPÉRATIONS BASE DE DONNÉES
    // ─────────────────────────────────────────────────────────────────────────

    /** Charger toutes les catégories */
    private void loadCategories() {
        categoryList.clear();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) {
            showAlert("Erreur de connexion",
                    "Impossible de se connecter à la base de données.", false);
            return;
        }
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT id_categorie, nom FROM categorie ORDER BY id_categorie DESC");
            while (rs.next()) {
                categoryList.add(new Category(
                        rs.getInt("id_categorie"),
                        rs.getString("nom")
                ));
            }
            rs.close();
            st.close();
            conn.close();
        } catch (SQLException e) {
            showAlert("Chargement impossible", "Impossible de charger les catégories.\nVérifiez la connexion à la base de données.", false);
        }
        totalCountLabel.setText(categoryList.size() + " catégories");
        table.setItems(categoryList);
    }

    /** Filtrage en temps réel */
    private void filterCategories(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            table.setItems(categoryList);
            return;
        }
        String lower = keyword.toLowerCase().trim();
        ObservableList<Category> filtered = FXCollections.observableArrayList();
        for (Category c : categoryList) {
            if (c.getNom().toLowerCase().contains(lower)
                    || String.valueOf(c.getIdCategorie()).contains(lower)) {
                filtered.add(c);
            }
        }
        table.setItems(filtered);
    }

    /** Confirmation + suppression */
    private void confirmAndDelete(final Category category) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer la suppression");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer la catégorie \"" + category.getNom() + "\" ?\n" +
                        "Attention : les produits liés peuvent être affectés.");
        styleDialog(confirm);
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) deleteCategory(category.getIdCategorie());
        });
    }

    /** DELETE via PreparedStatement */
    private void deleteCategory(int idCategorie) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM categorie WHERE id_categorie = ?");
            ps.setInt(1, idCategorie);
            ps.executeUpdate();
            ps.close();
            conn.close();
            loadCategories();
            showAlert("Succès", "Catégorie supprimée avec succès.", true);
        } catch (SQLException e) {
            showAlert("Suppression impossible",
                    "Impossible de supprimer cette catégorie car elle est utilisée\n"
                            + "par au moins un produit.", false);
        }
    }

    /** INSERT via PreparedStatement */
    private boolean insertCategory(String nom) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO categorie (nom) VALUES (?)");
            ps.setString(1, nom);
            ps.executeUpdate();
            ps.close();
            conn.close();
            return true;
        } catch (SQLException e) {
            // Erreur SQL — le formulaire informe l'utilisateur via le label d'erreur
            return false;
        }
    }

    /** UPDATE via PreparedStatement */
    private boolean updateCategory(int idCategorie, String nom) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "UPDATE categorie SET nom = ? WHERE id_categorie = ?");
            ps.setString(1, nom);
            ps.setInt(2, idCategorie);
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
    //  FORMULAIRE AJOUT / MODIFICATION (dialog modal)
    // ─────────────────────────────────────────────────────────────────────────
    private void openCategoryForm(final Category existing) {
        final Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(existing == null ? "Ajouter une catégorie" : "Modifier la catégorie");
        dialog.setResizable(false);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: " + WHITE + ";");

        // Ligne accent supérieure — même style que LoginView
        Rectangle accentBar = new Rectangle(380, 4);
        accentBar.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(BLUSH_PINK)),
                new Stop(1, Color.web(LAVENDER))));

        VBox inner = new VBox(0);
        inner.setPadding(new Insets(28, 32, 32, 32));

        // Titre du formulaire
        Label formTitle = new Label(
                existing == null ? "Nouvelle Catégorie" : "Modifier la Catégorie");
        formTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 19));
        formTitle.setTextFill(Color.web(TEXT_DARK));
        VBox.setMargin(formTitle, new Insets(0, 0, 8, 0));

        Label formSub = new Label(
                existing == null
                        ? "Ajoutez une nouvelle famille de produits."
                        : "Modifiez le nom de la catégorie sélectionnée.");
        formSub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        formSub.setTextFill(Color.web(TEXT_LIGHT));
        VBox.setMargin(formSub, new Insets(0, 0, 24, 0));

        // Champ Nom
        Label nomLabel = fieldLabel("Nom de la catégorie");
        final TextField nomField = new TextField();
        nomField.setPromptText("Ex : Électronique, Vêtements...");
        applyFieldStyle(nomField);
        addFocusStyle(nomField);
        if (existing != null) nomField.setText(existing.getNom());
        VBox.setMargin(nomLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(nomField, new Insets(0, 0, 8, 0));

        // Message d'erreur
        final Label errorLbl = new Label();
        errorLbl.setFont(Font.font("Georgia", 11));
        errorLbl.setTextFill(Color.web(DANGER));
        errorLbl.setVisible(false);
        errorLbl.setManaged(false);
        VBox.setMargin(errorLbl, new Insets(0, 0, 14, 0));

        // Boutons
        HBox btnRow = new HBox(10);
        btnRow.setAlignment(Pos.CENTER_RIGHT);
        VBox.setMargin(btnRow, new Insets(14, 0, 0, 0));

        Button cancelBtn = buildOutlineButton("Annuler", TEXT_MID);
        cancelBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { dialog.close(); }
        });

        Button saveBtn = buildActionButton(
                existing == null ? "Ajouter" : "Enregistrer",
                BLUSH_PINK, LAVENDER);

        saveBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                String nom = nomField.getText().trim();

                if (nom.isEmpty()) {
                    errorLbl.setText("Le nom de la catégorie est obligatoire.");
                    errorLbl.setVisible(true);
                    errorLbl.setManaged(true);
                    return;
                }
                if (nom.length() > 100) {
                    errorLbl.setText("Le nom ne peut pas dépasser 100 caractères.");
                    errorLbl.setVisible(true);
                    errorLbl.setManaged(true);
                    return;
                }

                boolean ok = (existing == null)
                        ? insertCategory(nom)
                        : updateCategory(existing.getIdCategorie(), nom);

                if (ok) {
                    dialog.close();
                    loadCategories();
                    showAlert("Succès",
                            existing == null
                                    ? "Catégorie ajoutée avec succès."
                                    : "Catégorie modifiée avec succès.",
                            true);
                } else {
                    errorLbl.setText("Enregistrement impossible. Vérifiez la connexion et réessayez.");
                    errorLbl.setVisible(true);
                    errorLbl.setManaged(true);
                }
            }
        });

        // Entrée dans le champ nom → soumettre le formulaire
        nomField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { saveBtn.fire(); }
        });
        btnRow.getChildren().addAll(cancelBtn, saveBtn);
        inner.getChildren().addAll(formTitle, formSub, nomLabel, nomField, errorLbl, btnRow);
        root.getChildren().addAll(accentBar, inner);

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web(LAVENDER, 0.35));
        shadow.setRadius(28); shadow.setOffsetY(8);
        root.setEffect(shadow);

        Scene scene = new Scene(root, 420, 280);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS DE STYLE — miroir exact de LoginView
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
                                "-fx-text-fill: "        + TEXT_DARK  + ";" +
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
                "-fx-background-color: linear-gradient(to right,#F09AB8,#B8A4D8);" +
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
                        "-fx-text-fill: "    + color + ";" +
                        "-fx-border-color: " + color + "60;" +
                        "-fx-border-radius: 22;" +
                        "-fx-background-radius: 22;" +
                        "-fx-border-width: 1.4;" +
                        "-fx-padding: 8 20 8 20;";
        final String hover =
                "-fx-background-color: " + color + "15;" +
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

    private void showAlert(String title, String message, boolean success) {
        Alert alert = new Alert(
                success ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        styleDialog(alert);
        alert.showAndWait();
    }

    private void styleDialog(Alert alert) {
        alert.getDialogPane().setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-font-family: Georgia;"
        );
    }
}