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

public class ClientsView extends VBox {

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
    private static final String INFO          = "#85C1E9";

    // ── Modèle de données ─────────────────────────────────────────────────────
    public static class Client {
        private final SimpleIntegerProperty idClient;
        private final SimpleStringProperty  nom;
        private final SimpleStringProperty  tel;

        public Client(int idClient, String nom, String tel) {
            this.idClient = new SimpleIntegerProperty(idClient);
            this.nom      = new SimpleStringProperty(nom);
            this.tel      = new SimpleStringProperty(tel);
        }

        public int    getIdClient() { return idClient.get(); }
        public String getNom()      { return nom.get(); }
        public String getTel()      { return tel.get(); }
    }

    // ── Composants ───────────────────────────────────────────────────────────
    private TableView<Client>        table;
    private ObservableList<Client>   clientList = FXCollections.observableArrayList();
    private Label                    totalCountLabel;
    private TextField                searchField;

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public ClientsView() {
        buildUI();
        loadClients();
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

        // Icône avatar
        Circle avatarBg = new Circle(20, Color.web(INFO, 0.18));
        Label avatarIcon = new Label("\uD83D\uDC64");
        avatarIcon.setFont(Font.font("System", 16));
        StackPane avatar = new StackPane(avatarBg, avatarIcon);
        avatar.setMaxSize(40, 40);

        VBox titleBox = new VBox(3);
        Label title = new Label("Gestion des Clients");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label("Répertoire complet de votre clientèle");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        HBox leftBlock = new HBox(14, avatar, titleBox);
        leftBlock.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        totalCountLabel = new Label("0 clients");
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
                filterClients(newVal);
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = buildOutlineButton("↻  Actualiser",  DEEP_LAVENDER);
        Button editBtn    = buildOutlineButton("✎  Modifier",    DEEP_LAVENDER);
        Button deleteBtn  = buildOutlineButton("🗑  Supprimer",   DANGER);
        Button addBtn     = buildActionButton ("+  Ajouter",     BLUSH_PINK, LAVENDER);

        refreshBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { loadClients(); }
        });
        editBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                Client sel = table.getSelectionModel().getSelectedItem();
                if (sel == null) {
                    showAlert("Aucune sélection",
                            "Veuillez sélectionner un client à modifier.", false);
                    return;
                }
                openClientForm(sel);
            }
        });
        deleteBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                Client sel = table.getSelectionModel().getSelectedItem();
                if (sel == null) {
                    showAlert("Aucune sélection",
                            "Veuillez sélectionner un client à supprimer.", false);
                    return;
                }
                confirmAndDelete(sel);
            }
        });
        addBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { openClientForm(null); }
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
        sh.setColor(Color.web(INFO, 0.18));
        sh.setRadius(20); sh.setOffsetY(7); sh.setSpread(0.02);
        card.setEffect(sh);

        HBox cardHeader = new HBox();
        cardHeader.setPadding(new Insets(16, 22, 14, 22));
        cardHeader.setStyle(
                "-fx-background-color: linear-gradient(to right,#F0F8FF,#F5F0FF);" +
                        "-fx-background-radius: 16 16 0 0;"
        );
        Label hTitle = new Label("Liste des Clients");
        hTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        hTitle.setTextFill(Color.web(DEEP_LAVENDER));

        Region hSpacer = new Region();
        HBox.setHgrow(hSpacer, Priority.ALWAYS);

        // indicateur de sélection
        Label selectHint = new Label("Double-clic pour modifier");
        selectHint.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        selectHint.setTextFill(Color.web(TEXT_LIGHT));

        cardHeader.getChildren().addAll(hTitle, hSpacer, selectHint);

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
    private TableView<Client> buildTable() {
        final TableView<Client> tv = new TableView<>();
        tv.setItems(clientList);
        tv.setEditable(false);
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setPlaceholder(emptyLabel());
        tv.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-background-radius: 12;" +
                        "-fx-table-cell-border-color: transparent;"
        );

        // Colonne ID
        TableColumn<Client, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("idClient"));
        colId.setMaxWidth(80);
        colId.setStyle("-fx-alignment: CENTER;");

        // Colonne Nom avec avatar initiale
        TableColumn<Client, String> colNom = new TableColumn<>("Nom du client");
        colNom.setCellValueFactory(new PropertyValueFactory<>("nom"));
        colNom.setCellFactory(
                new javafx.util.Callback<
                        TableColumn<Client, String>,
                        TableCell<Client, String>>() {
                    public TableCell<Client, String> call(TableColumn<Client, String> col) {
                        return new TableCell<Client, String>() {
                            @Override
                            protected void updateItem(String nom, boolean empty) {
                                super.updateItem(nom, empty);
                                if (empty || nom == null) {
                                    setGraphic(null); setText(null);
                                } else {
                                    // Cercle avec initiale
                                    String initial = nom.trim().isEmpty()
                                            ? "?" : String.valueOf(nom.charAt(0)).toUpperCase();
                                    Circle bg = new Circle(16,
                                            Color.web(BLUSH_PINK, 0.25));
                                    bg.setStroke(Color.web(BLUSH_PINK, 0.50));
                                    bg.setStrokeWidth(1);
                                    Label init = new Label(initial);
                                    init.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
                                    init.setTextFill(Color.web(DEEP_LAVENDER));
                                    StackPane initPane = new StackPane(bg, init);
                                    initPane.setMaxSize(32, 32);

                                    Label nameLbl = new Label(nom);
                                    nameLbl.setFont(Font.font("Georgia",
                                            FontWeight.BOLD, 12));
                                    nameLbl.setTextFill(Color.web(TEXT_DARK));

                                    HBox cell = new HBox(10, initPane, nameLbl);
                                    cell.setAlignment(Pos.CENTER_LEFT);
                                    setGraphic(cell);
                                    setText(null);
                                }
                            }
                        };
                    }
                }
        );

        // Colonne Téléphone avec icône
        TableColumn<Client, String> colTel = new TableColumn<>("Téléphone");
        colTel.setCellValueFactory(new PropertyValueFactory<>("tel"));
        colTel.setCellFactory(
                new javafx.util.Callback<
                        TableColumn<Client, String>,
                        TableCell<Client, String>>() {
                    public TableCell<Client, String> call(TableColumn<Client, String> col) {
                        return new TableCell<Client, String>() {
                            @Override
                            protected void updateItem(String tel, boolean empty) {
                                super.updateItem(tel, empty);
                                if (empty || tel == null) {
                                    setGraphic(null); setText(null);
                                } else {
                                    Label telLbl = new Label("\uD83D\uDCDE  " + tel);
                                    telLbl.setFont(Font.font("Georgia", 12));
                                    telLbl.setTextFill(Color.web(TEXT_MID));
                                    setGraphic(telLbl);
                                    setText(null);
                                }
                            }
                        };
                    }
                }
        );

        tv.getColumns().addAll(colId, colNom, colTel);

        // Double-clic pour modifier
        tv.setOnMouseClicked(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Client sel = tv.getSelectionModel().getSelectedItem();
                    if (sel != null) openClientForm(sel);
                }
            }
        });

        // Lignes alternées + hover
        tv.setRowFactory(
                new javafx.util.Callback<
                        TableView<Client>, TableRow<Client>>() {
                    public TableRow<Client> call(TableView<Client> t) {
                        final TableRow<Client> row = new TableRow<Client>() {
                            @Override
                            protected void updateItem(Client item, boolean empty) {
                                super.updateItem(item, empty);
                                if (empty || item == null) {
                                    setStyle("-fx-background-color: transparent;");
                                } else if (isSelected()) {
                                    setStyle("-fx-background-color: #E8D5EF;" +
                                            "-fx-font-family: Georgia; -fx-font-size: 12px;");
                                } else {
                                    setStyle(
                                            "-fx-background-color: " +
                                                    (getIndex() % 2 == 0 ? "#FDFAFF" : WHITE) + ";" +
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
                                            "-fx-background-color: #F0F8FF;" +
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
        Label l = new Label("Aucun client trouvé.");
        l.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        l.setTextFill(Color.web(TEXT_LIGHT));
        return l;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  OPÉRATIONS BASE DE DONNÉES
    // ─────────────────────────────────────────────────────────────────────────

    private void loadClients() {
        clientList.clear();
        Connection conn = DatabaseConnection.connect();
        if (conn == null) {
            showAlert("Erreur de connexion",
                    "Impossible de se connecter à la base de données.", false);
            return;
        }
        try {
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(
                    "SELECT id_client, nom, tel FROM client ORDER BY id_client DESC");
            while (rs.next()) {
                clientList.add(new Client(
                        rs.getInt("id_client"),
                        rs.getString("nom"),
                        rs.getString("tel") != null ? rs.getString("tel") : ""
                ));
            }
            rs.close();
            st.close();
            conn.close();
        } catch (SQLException e) {
            showAlert("Chargement impossible", "Impossible de charger les clients.\nVérifiez la connexion à la base de données.", false);
        }
        totalCountLabel.setText(clientList.size() + " clients");
        table.setItems(clientList);
    }

    private void filterClients(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            table.setItems(clientList);
            return;
        }
        String lower = keyword.toLowerCase().trim();
        ObservableList<Client> filtered = FXCollections.observableArrayList();
        for (Client c : clientList) {
            if (c.getNom().toLowerCase().contains(lower)
                    || c.getTel().toLowerCase().contains(lower)
                    || String.valueOf(c.getIdClient()).contains(lower)) {
                filtered.add(c);
            }
        }
        table.setItems(filtered);
    }

    private void confirmAndDelete(final Client client) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer la suppression");
        confirm.setHeaderText(null);
        confirm.setContentText(
                "Voulez-vous vraiment supprimer le client \"" + client.getNom() + "\" ?");
        styleDialog(confirm);
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) deleteClient(client.getIdClient());
        });
    }

    private void deleteClient(int idClient) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM client WHERE id_client = ?");
            ps.setInt(1, idClient);
            ps.executeUpdate();
            ps.close();
            conn.close();
            loadClients();
            showAlert("Succès", "Client supprimé avec succès.", true);
        } catch (SQLException e) {
            showAlert("Suppression impossible",
                    "Impossible de supprimer ce client car il est lié\n"
                            + "à au moins un Bon de Sortie.", false);
        }
    }

    private boolean insertClient(String nom, String tel) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO client (nom, tel) VALUES (?, ?)");
            ps.setString(1, nom);
            ps.setString(2, tel);
            ps.executeUpdate();
            ps.close();
            conn.close();
            return true;
        } catch (SQLException e) {
            // Erreur SQL — le formulaire informe l'utilisateur via le label d'erreur
            return false;
        }
    }

    private boolean updateClient(int idClient, String nom, String tel) {
        Connection conn = DatabaseConnection.connect();
        if (conn == null) return false;
        try {
            PreparedStatement ps = conn.prepareStatement(
                    "UPDATE client SET nom = ?, tel = ? WHERE id_client = ?");
            ps.setString(1, nom);
            ps.setString(2, tel);
            ps.setInt(3, idClient);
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
    //  FORMULAIRE AJOUT / MODIFICATION
    // ─────────────────────────────────────────────────────────────────────────
    private void openClientForm(final Client existing) {
        final Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle(existing == null ? "Ajouter un client" : "Modifier le client");
        dialog.setResizable(false);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: " + WHITE + ";");

        // Ligne accent — même style que LoginView
        Rectangle accentBar = new Rectangle(420, 4);
        accentBar.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(INFO)),
                new Stop(1, Color.web(LAVENDER))));

        VBox inner = new VBox(0);
        inner.setPadding(new Insets(28, 32, 32, 32));

        // Titre
        Label formTitle = new Label(
                existing == null ? "Nouveau Client" : "Modifier le Client");
        formTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 19));
        formTitle.setTextFill(Color.web(TEXT_DARK));
        VBox.setMargin(formTitle, new Insets(0, 0, 6, 0));

        Label formSub = new Label(
                existing == null
                        ? "Enregistrez un nouveau client dans le répertoire."
                        : "Modifiez les informations du client sélectionné.");
        formSub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        formSub.setTextFill(Color.web(TEXT_LIGHT));
        VBox.setMargin(formSub, new Insets(0, 0, 24, 0));

        // Champ Nom
        Label nomLabel = fieldLabel("Nom complet");
        final TextField nomField = new TextField();
        nomField.setPromptText("Ex : Dupont Jean");
        applyFieldStyle(nomField);
        addFocusStyle(nomField);
        if (existing != null) nomField.setText(existing.getNom());
        VBox.setMargin(nomLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(nomField, new Insets(0, 0, 18, 0));

        // Champ Téléphone
        Label telLabel = fieldLabel("Numéro de téléphone");
        final TextField telField = new TextField();
        telField.setPromptText("Ex : 06 61 23 45 67");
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
                INFO, LAVENDER);

        saveBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                String nom = nomField.getText().trim();
                String tel = telField.getText().trim();

                // Validation
                if (nom.isEmpty()) {
                    showError(errorLbl, "Le nom du client est obligatoire.");
                    return;
                }
                if (nom.length() > 100) {
                    showError(errorLbl, "Le nom ne peut pas dépasser 100 caractères.");
                    return;
                }
                if (!tel.isEmpty() && tel.length() > 20) {
                    showError(errorLbl, "Le téléphone ne peut pas dépasser 20 caractères.");
                    return;
                }

                boolean ok = (existing == null)
                        ? insertClient(nom, tel)
                        : updateClient(existing.getIdClient(), nom, tel);

                if (ok) {
                    dialog.close();
                    loadClients();
                    showAlert("Succès",
                            existing == null
                                    ? "Client ajouté avec succès."
                                    : "Client modifié avec succès.",
                            true);
                } else {
                    showError(errorLbl, "Enregistrement impossible. Vérifiez la connexion et réessayez.");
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
        shadow.setColor(Color.web(INFO, 0.30));
        shadow.setRadius(28); shadow.setOffsetY(8);
        root.setEffect(shadow);

        Scene scene = new Scene(root, 420, 340);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void showError(Label lbl, String msg) {
        lbl.setText(msg);
        lbl.setVisible(true);
        lbl.setManaged(true);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  HELPERS DE STYLE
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
                        ? base + "-fx-border-color: " + INFO + ";"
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
                        "-fx-effect: dropshadow(gaussian,rgba(133,193,233,0.40),12,0.2,0,4);";
        final String hover =
                "-fx-background-color: linear-gradient(to right," + c1 + "CC," + c2 + "CC);" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 22;" +
                        "-fx-padding: 9 22 9 22;" +
                        "-fx-effect: dropshadow(gaussian,rgba(133,193,233,0.60),16,0.25,0,5);";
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