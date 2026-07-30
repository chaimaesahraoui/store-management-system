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

public class FournisseursView extends VBox {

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
    // Couleur d'accent propre aux fournisseurs (vert doux)
    private static final String ACCENT        = "#7EC8A4";
    private static final String ACCENT_LIGHT  = "#F0FFF6";

    // ── Modèle de données ─────────────────────────────────────────────────────
    public static class Fournisseur {
        private final SimpleIntegerProperty idFournisseur;
        private final SimpleStringProperty  nom;
        private final SimpleStringProperty  tel;

        public Fournisseur(int idFournisseur, String nom, String tel) {
            this.idFournisseur = new SimpleIntegerProperty(idFournisseur);
            this.nom           = new SimpleStringProperty(nom);
            this.tel           = new SimpleStringProperty(tel != null ? tel : "");
        }

        public int    getIdFournisseur() { return idFournisseur.get(); }
        public String getNom()           { return nom.get(); }
        public String getTel()           { return tel.get(); }
    }

    // ── Composants ────────────────────────────────────────────────────────────
    private TableView<Fournisseur>        table;
    private ObservableList<Fournisseur>   fournisseurList = FXCollections.observableArrayList();
    private Label                         totalCountLabel;
    private TextField                     searchField;

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public FournisseursView() {
        buildUI();
        loadFournisseurs();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  INTERFACE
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

        // Icône fournisseur
        Circle iconBg = new Circle(20, Color.web(ACCENT, 0.18));
        Label iconLbl = new Label("\uD83D\uDE9A");
        iconLbl.setFont(Font.font("System", 16));
        StackPane iconPane = new StackPane(iconBg, iconLbl);
        iconPane.setMaxSize(40, 40);

        VBox titleBox = new VBox(3);
        Label title = new Label("Gestion des Fournisseurs");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label("Répertoire complet de vos partenaires fournisseurs");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        HBox leftBlock = new HBox(14, iconPane, titleBox);
        leftBlock.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        totalCountLabel = new Label("0 fournisseurs");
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

        header.getChildren().addAll(leftBlock, spacer, totalCountLabel);
        return header;
    }

    // ── Barre d'outils ────────────────────────────────────────────────────────
    private HBox buildToolbar() {
        HBox toolbar = new HBox(12);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(20, 28, 16, 28));

        searchField = new TextField();
        searchField.setPromptText("Rechercher par nom ou téléphone...");
        searchField.setPrefWidth(300);
        applyFieldStyle(searchField);
        addFocusStyle(searchField);
        searchField.textProperty().addListener(new ChangeListener<String>() {
            public void changed(ObservableValue<? extends String> obs,
                                String o, String newVal) {
                filterFournisseurs(newVal);
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = buildOutlineButton("↻  Actualiser",  DEEP_LAVENDER);
        Button editBtn    = buildOutlineButton("✎  Modifier",    DEEP_LAVENDER);
        Button deleteBtn  = buildOutlineButton("🗑  Supprimer",   DANGER);
        Button addBtn     = buildActionButton ("+  Ajouter",     BLUSH_PINK, LAVENDER);

        refreshBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { loadFournisseurs(); }
        });
        editBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                Fournisseur sel = table.getSelectionModel().getSelectedItem();
                if (sel == null) {
                    showAlert("Aucune sélection",
                            "Veuillez sélectionner un fournisseur à modifier.", false);
                    return;
                }
                openFournisseurForm(sel);
            }
        });
        deleteBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                Fournisseur sel = table.getSelectionModel().getSelectedItem();
                if (sel == null) {
                    showAlert("Aucune sélection",
                            "Veuillez sélectionner un fournisseur à supprimer.", false);
                    return;
                }
                confirmAndDelete(sel);
            }
        });
        addBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { openFournisseurForm(null); }
        });

        toolbar.getChildren().addAll(
                searchField, spacer, refreshBtn, editBtn, deleteBtn, addBtn);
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
        sh.setColor(Color.web(ACCENT, 0.18));
        sh.setRadius(20); sh.setOffsetY(7); sh.setSpread(0.02);
        card.setEffect(sh);

        // Bandeau supérieur
        HBox cardHeader = new HBox();
        cardHeader.setPadding(new Insets(16, 22, 14, 22));
        cardHeader.setStyle(
                "-fx-background-color: linear-gradient(to right," +
                        ACCENT_LIGHT + ",#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Liste des Fournisseurs");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);

        Label hint = new Label("Double-clic pour modifier");
        hint.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        hint.setTextFill(Color.web(TEXT_LIGHT));

        cardHeader.getChildren().addAll(hTitle, hSpacer, hint);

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

    // ── TableView ─────────────────────────────────────────────────────────────
    @SuppressWarnings("unchecked")
    private TableView<Fournisseur> buildTable() {
        final TableView<Fournisseur> tv = new TableView<>();
        tv.setItems(fournisseurList);
        tv.setEditable(false);
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setPlaceholder(emptyLabel());
        tv.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background-radius: 12;" +
                        "-fx-table-cell-border-color: transparent;"
        );

        // ── Colonne ID ────────────────────────────────────────────────────────
        TableColumn<Fournisseur, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("idFournisseur"));
        colId.setMaxWidth(80);
        colId.setStyle("-fx-alignment: CENTER;");

        // ── Colonne Nom avec initiale et badge ────────────────────────────────
        TableColumn<Fournisseur, String> colNom = new TableColumn<>("Nom du fournisseur");
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colNom.setCellFactory(
                new javafx.util.Callback<
                        TableColumn<Fournisseur, String>,
                        TableCell<Fournisseur, String>>() {
                    public TableCell<Fournisseur, String> call(
                            TableColumn<Fournisseur, String> col) {
                        return new TableCell<Fournisseur, String>() {
                            @Override
                            protected void updateItem(String nom, boolean empty) {
                                super.updateItem(nom, empty);
                                if (empty || nom == null) {
                                    setGraphic(null); setText(null); return;
                                }
                                // Cercle avec initiale
                                String initial = nom.trim().isEmpty()
                                        ? "?" : String.valueOf(nom.charAt(0)).toUpperCase();
                                Circle bg = new Circle(16, Color.web(ACCENT, 0.22));
                                bg.setStroke(Color.web(ACCENT, 0.55));
                                bg.setStrokeWidth(1);
                                Label init = new Label(initial);
                                init.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
                                init.setTextFill(Color.web(DEEP_LAVENDER));
                                StackPane initPane = new StackPane(bg, init);
                                initPane.setMaxSize(32, 32);

                                Label nameLbl = new Label(nom);
                                nameLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
                                nameLbl.setTextFill(Color.web(TEXT_DARK));

                                HBox cell = new HBox(10, initPane, nameLbl);
                                cell.setAlignment(Pos.CENTER_LEFT);
                                setGraphic(cell);
                                setText(null);
                            }
                        };
                    }
                }
        );

        // ── Colonne Téléphone ─────────────────────────────────────────────────
        TableColumn<Fournisseur, String> colTel = new TableColumn<>("Téléphone");
        colTel.setCellValueFactory(new PropertyValueFactory<>("tel"));
        colTel.setCellFactory(
                new javafx.util.Callback<
                        TableColumn<Fournisseur, String>,
                        TableCell<Fournisseur, String>>() {
                    public TableCell<Fournisseur, String> call(
                            TableColumn<Fournisseur, String> col) {
                        return new TableCell<Fournisseur, String>() {
                            @Override
                            protected void updateItem(String tel, boolean empty) {
                                super.updateItem(tel, empty);
                                if (empty || tel == null || tel.isEmpty()) {
                                    Label na = new Label("— non renseigné");
                                    na.setFont(Font.font("Georgia",
                                            FontPosture.ITALIC, 11));
                                    na.setTextFill(Color.web(TEXT_LIGHT));
                                    setGraphic(na); setText(null); return;
                                }
                                Label telLbl = new Label("\uD83D\uDCDE  " + tel);
                                telLbl.setFont(Font.font("Georgia", 12));
                                telLbl.setTextFill(Color.web(TEXT_MID));
                                setGraphic(telLbl); setText(null);
                            }
                        };
                    }
                }
        );

        // ── Colonne Statut ────────────────────────────────────────────────────
        TableColumn<Fournisseur, String> colStatut = new TableColumn<>("Statut");
        colStatut.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colStatut.setMaxWidth(120);
        colStatut.setCellFactory(
                new javafx.util.Callback<
                        TableColumn<Fournisseur, String>,
                        TableCell<Fournisseur, String>>() {
                    public TableCell<Fournisseur, String> call(
                            TableColumn<Fournisseur, String> col) {
                        return new TableCell<Fournisseur, String>() {
                            @Override
                            protected void updateItem(String v, boolean empty) {
                                super.updateItem(v, empty);
                                if (empty || v == null) {
                                    setGraphic(null); return;
                                }
                                Label badge = new Label("● Actif");
                                badge.setFont(Font.font("Georgia",
                                        FontWeight.BOLD, 10));
                                badge.setTextFill(Color.web(ACCENT));
                                badge.setPadding(new Insets(3, 10, 3, 10));
                                badge.setStyle(
                                        "-fx-background-color: " + ACCENT + "20;" +
                                                "-fx-background-radius: 20;" +
                                                "-fx-border-color: "      + ACCENT + "40;" +
                                                "-fx-border-radius: 20;" +
                                                "-fx-border-width: 1;"
                                );
                                setGraphic(badge); setText(null);
                                setAlignment(Pos.CENTER);
                            }
                        };
                    }
                }
        );

        tv.getColumns().addAll(colId, colNom, colTel, colStatut);

        // Double-clic → modifier
        tv.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Fournisseur sel = tv.getSelectionModel().getSelectedItem();
                    if (sel != null) openFournisseurForm(sel);
                }
            }
        });

        // Lignes alternées + hover vert doux
        tv.setRowFactory(
                new javafx.util.Callback<
                        TableView<Fournisseur>, TableRow<Fournisseur>>() {
                    public TableRow<Fournisseur> call(TableView<Fournisseur> t) {
                        final TableRow<Fournisseur> row =
                                new TableRow<Fournisseur>() {
                                    @Override
                                    protected void updateItem(Fournisseur item, boolean empty) {
                                        super.updateItem(item, empty);
                                        if (empty || item == null) {
                                            setStyle("-fx-background-color: transparent;");
                                        } else if (isSelected()) {
                                            setStyle("-fx-background-color: #E8D5EF;" +
                                                    "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                        } else {
                                            setStyle(
                                                    "-fx-background-color: " +
                                                            (getIndex() % 2 == 0 ? "#FAFFFE" : WHITE) + ";" +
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
                                            "-fx-background-color: " + ACCENT_LIGHT + ";" +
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
                                                (row.getIndex() % 2 == 0 ? "#FAFFFE" : WHITE) + ";" +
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
                                                        (row.getIndex() % 2 == 0 ? "#FAFFFE" : WHITE) + ";" +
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
        Label l = new Label("Aucun fournisseur trouvé.");
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        l.setTextFill(Color.web(TEXT_LIGHT));
        return l;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  OPÉRATIONS BASE DE DONNÉES
    // ─────────────────────────────────────────────────────────────────────────

    private void loadFournisseurs() {
        fournisseurList.clear();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) {
            showAlert("Erreur de connexion",
                    "Impossible de se connecter à la base de données.", false);
            return;
        }
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT id_fournisseur, nom, tel " +
                            "FROM fournisseur ORDER BY id_fournisseur DESC");
            while (rs.next()) {
                fournisseurList.add(new Fournisseur(
                        rs.getInt("id_fournisseur"),
                        rs.getString("nom"),
                        rs.getString("tel")
                ));
            }
            rs.close(); st.close(); conn.close();
        } catch (SQLException e) {
            showAlert("Chargement impossible", "Impossible de charger les fournisseurs.\nVérifiez la connexion à la base de données.", false);
        }
        totalCountLabel.setText(fournisseurList.size() + " fournisseurs");
        table.setItems(fournisseurList);
    }

    private void filterFournisseurs(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            table.setItems(fournisseurList); return;
        }
        String lower = keyword.toLowerCase().trim();
        ObservableList<Fournisseur> filtered =
                FXCollections.observableArrayList();
        for (Fournisseur f : fournisseurList) {
            if (f.getNom().toLowerCase().contains(lower)
                    || f.getTel().toLowerCase().contains(lower)
                    || String.valueOf(f.getIdFournisseur()).contains(lower)) {
                filtered.add(f);
            }
        }
        table.setItems(filtered);
    }

    private void confirmAndDelete(final Fournisseur f) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer la suppression");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer le fournisseur \"" +
                        f.getNom() + "\" ?\n" +
                        "Les bons d'entrée liés peuvent être affectés.");
        styleDialog(confirm);
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK)
                deleteFournisseur(f.getIdFournisseur());
        });
    }

    private void deleteFournisseur(int id) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM fournisseur WHERE id_fournisseur = ?");
            ps.setInt(1, id);
            ps.executeUpdate();
            ps.close(); conn.close();
            loadFournisseurs();
            showAlert("Succès", "Fournisseur supprimé avec succès.", true);
        } catch (SQLException e) {
            showAlert("Suppression impossible",
                    "Impossible de supprimer ce fournisseur car il est lié\n"
                            + "à au moins un Bon d'Entrée.", false);
        }
    }

    private boolean insertFournisseur(String nom, String tel) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO fournisseur (nom, tel) VALUES (?, ?)");
            ps.setString(1, nom);
            ps.setString(2, tel);
            ps.executeUpdate();
            ps.close(); conn.close();
            return true;
        } catch (SQLException e) {
            // Erreur SQL — le formulaire informe l'utilisateur via le label d'erreur
            return false;
        }
    }

    private boolean updateFournisseur(int id, String nom, String tel) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "UPDATE fournisseur SET nom = ?, tel = ? " +
                            "WHERE id_fournisseur = ?");
            ps.setString(1, nom);
            ps.setString(2, tel);
            ps.setInt(3, id);
            ps.executeUpdate();
            ps.close(); conn.close();
            return true;
        } catch (SQLException e) {
            // Erreur SQL — le formulaire informe l'utilisateur via le label d'erreur
            return false;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  FORMULAIRE AJOUT / MODIFICATION
    // ─────────────────────────────────────────────────────────────────────────
    private void openFournisseurForm(final Fournisseur existing) {
        final Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(existing == null
                ? "Ajouter un fournisseur" : "Modifier le fournisseur");
        dialog.setResizable(false);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: " + WHITE + ";");

        // Ligne accent — dégradé vert → lavande (unique à ce module)
        Rectangle accentBar = new Rectangle(420, 4);
        accentBar.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(ACCENT)),
                new Stop(1, Color.web(LAVENDER))));

        VBox inner = new VBox(0);
        inner.setPadding(new Insets(28, 32, 32, 32));

        // Titre
        Label formTitle = new Label(existing == null
                ? "Nouveau Fournisseur" : "Modifier le Fournisseur");
        formTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 19));
        formTitle.setTextFill(Color.web(TEXT_DARK));
        VBox.setMargin(formTitle, new Insets(0, 0, 6, 0));

        Label formSub = new Label(existing == null
                ? "Enregistrez un nouveau partenaire fournisseur."
                : "Modifiez les informations du fournisseur sélectionné.");
        formSub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        formSub.setTextFill(Color.web(TEXT_LIGHT));
        VBox.setMargin(formSub, new Insets(0, 0, 24, 0));

        // Champ Nom
        Label nomLabel = fieldLabel("Nom du fournisseur");
        final TextField nomField = new TextField();
        nomField.setPromptText("Ex : Société Générale Import");
        applyFieldStyle(nomField);
        addFocusStyle(nomField);
        if (existing != null) nomField.setText(existing.getNom());
        VBox.setMargin(nomLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(nomField, new Insets(0, 0, 18, 0));

        // Champ Téléphone
        Label telLabel = fieldLabel("Numéro de téléphone");
        final TextField telField = new TextField();
        telField.setPromptText("Ex : 05 22 34 56 78");
        applyFieldStyle(telField);
        addFocusStyle(telField);
        if (existing != null) telField.setText(existing.getTel());
        VBox.setMargin(telLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(telField, new Insets(0, 0, 8, 0));

        // Message d'erreur
        final Label errorLbl = new Label();
        errorLbl.setFont(Font.font("Georgia", 11));
        errorLbl.setTextFill(Color.web(DANGER));
        errorLbl.setVisible(false);
        errorLbl.setManaged(false);
        VBox.setMargin(errorLbl, new Insets(0, 0, 12, 0));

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
                ACCENT, LAVENDER);

        saveBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                String nom = nomField.getText().trim();
                String tel = telField.getText().trim();

                // Validation
                if (nom.isEmpty()) {
                    showFormError(errorLbl,
                            "Le nom du fournisseur est obligatoire."); return;
                }
                if (nom.length() > 100) {
                    showFormError(errorLbl,
                            "Le nom ne peut pas dépasser 100 caractères."); return;
                }
                if (!tel.isEmpty() && tel.length() > 20) {
                    showFormError(errorLbl,
                            "Le téléphone ne peut pas dépasser 20 caractères."); return;
                }

                boolean ok = (existing == null)
                        ? insertFournisseur(nom, tel)
                        : updateFournisseur(existing.getIdFournisseur(), nom, tel);

                if (ok) {
                    dialog.close();
                    loadFournisseurs();
                    showAlert("Succès",
                            existing == null
                                    ? "Fournisseur ajouté avec succès."
                                    : "Fournisseur modifié avec succès.",
                            true);
                } else {
                    showFormError(errorLbl, "Enregistrement impossible. Vérifiez la connexion et réessayez.");
                }
            }
        });

        // Entrée : nomField → telField → saveBtn
        nomField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { telField.requestFocus(); }
        });
        telField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { saveBtn.fire(); }
        });
        btnRow.getChildren().addAll(cancelBtn, saveBtn);
        inner.getChildren().addAll(
                formTitle, formSub,
                nomLabel, nomField,
                telLabel, telField,
                errorLbl, btnRow
        );
        root.getChildren().addAll(accentBar, inner);

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web(ACCENT, 0.28));
        shadow.setRadius(28); shadow.setOffsetY(8);
        root.setEffect(shadow);

        Scene scene = new Scene(root, 420, 340);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void showFormError(Label lbl, String msg) {
        lbl.setText(msg);
        lbl.setVisible(true);
        lbl.setManaged(true);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS DE STYLE — miroir exact des autres vues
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
                        ? base + "-fx-border-color: " + ACCENT + ";"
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
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 22 9 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(126,200,164,0.40),12,0.2,0,4);";
        final String hover =
                "-fx-background-color: linear-gradient(to right," + c1 + "CC," + c2 + "CC);" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 22 9 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(126,200,164,0.60),16,0.25,0,5);";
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