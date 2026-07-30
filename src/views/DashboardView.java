package views;

import database.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.animation.FadeTransition;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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
import javafx.util.Duration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class DashboardView extends HBox {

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
    private static final String SUCCESS       = "#7EC8A4";
    private static final String DANGER        = "#F07B8A";
    private static final String INFO          = "#85C1E9";
    private static final String WARNING       = "#F5A97F";

    // ── Stats DB ──────────────────────────────────────────────────────────────
    private int statProduits     = 0;
    private int statCategories   = 0;
    private int statClients      = 0;
    private int statFournisseurs = 0;
    private int statStockTotal   = 0;
    private int statLowStock     = 0;
    // Nouvelles stats (tâches 1 et 2)
    private int statProduitsVendusAujourdHui  = 0;
    private int statClientsServisAujourdHui   = 0;
    // Listes (tâches 3 et 4)
    private final List<String[]> statLowStockList = new ArrayList<>(); // {designation, qte}
    private final List<String[]> statTop5List     = new ArrayList<>(); // {designation, totalVendu}

    // ── Navigation ────────────────────────────────────────────────────────────
    private Button     activeNavBtn = null;
    private StackPane  contentArea;

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR
    // ─────────────────────────────────────────────────────────────────────────
    public DashboardView() {
        loadStats();
        buildUI();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CHARGEMENT STATS — appelé à chaque retour au tableau de bord
    // ─────────────────────────────────────────────────────────────────────────
    private void loadStats() {
        statLowStockList.clear();
        statTop5List.clear();

        Connection conn = DatabaseConnection.connect();
        if (conn == null) return;
        try {
            Statement st = conn.createStatement();

            // Stats de base
            statProduits     = fetchInt(st, "SELECT COUNT(*) FROM produit");
            statCategories   = fetchInt(st, "SELECT COUNT(*) FROM categorie");
            statClients      = fetchInt(st, "SELECT COUNT(*) FROM client");
            statFournisseurs = fetchInt(st, "SELECT COUNT(*) FROM fournisseur");
            statStockTotal   = fetchInt(st, "SELECT COALESCE(SUM(qte),0) FROM produit");
            statLowStock     = fetchInt(st, "SELECT COUNT(*) FROM produit WHERE qte < 5");

            // Tâche 1 — Produits vendus aujourd'hui (quantité totale)
            statProduitsVendusAujourdHui = fetchInt(st,
                    "SELECT COALESCE(SUM(d.quantite), 0) " +
                            "FROM dbs d JOIN bs b ON d.id_bs = b.id_bs " +
                            "WHERE b.date_bs = CURDATE()");

            // Tâche 2 — Clients distincts servis aujourd'hui
            statClientsServisAujourdHui = fetchInt(st,
                    "SELECT COUNT(DISTINCT b.id_client) " +
                            "FROM bs b " +
                            "WHERE b.date_bs = CURDATE() AND b.id_client IS NOT NULL");

            // Tâche 3 — Liste des produits en stock faible (tri par qte ASC)
            ResultSet rsLow = st.executeQuery(
                    "SELECT designation, qte FROM produit " +
                            "WHERE qte < 5 ORDER BY qte ASC LIMIT 10");
            while (rsLow.next()) {
                statLowStockList.add(new String[]{
                        rsLow.getString("designation"),
                        String.valueOf(rsLow.getInt("qte"))
                });
            }
            rsLow.close();

            // Tâche 4 — Top 5 produits les plus vendus
            ResultSet rsTop = st.executeQuery(
                    "SELECT p.designation, COALESCE(SUM(d.quantite), 0) AS total_vendu " +
                            "FROM produit p " +
                            "JOIN dbs d ON p.id_produit = d.id_produit " +
                            "GROUP BY p.id_produit, p.designation " +
                            "ORDER BY total_vendu DESC LIMIT 5");
            while (rsTop.next()) {
                statTop5List.add(new String[]{
                        rsTop.getString("designation"),
                        String.valueOf(rsTop.getInt("total_vendu"))
                });
            }
            rsTop.close();

            st.close();
            conn.close();
        } catch (SQLException e) {
            System.err.println("Dashboard stats error: " + e.getMessage());
        }
    }

    private int fetchInt(Statement st, String sql) {
        try {
            ResultSet rs = st.executeQuery(sql);
            int val = rs.next() ? rs.getInt(1) : 0;
            rs.close();
            return val;
        } catch (SQLException e) {
            return 0;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  INTERFACE
    // ─────────────────────────────────────────────────────────────────────────
    private void buildUI() {
        this.setPrefSize(1150, 700);
        this.setStyle("-fx-background-color: " + BG_MAIN + ";");
        this.getChildren().addAll(buildSidebar(), buildContentWrapper());
    }

    /** Zone principale swappable via setContent() */
    private StackPane buildContentWrapper() {
        contentArea = new StackPane();
        HBox.setHgrow(contentArea, Priority.ALWAYS);
        contentArea.getChildren().add(buildMainArea());
        return contentArea;
    }

    /** Swap le contenu principal */
    private void setContent(Node node) {
        contentArea.getChildren().setAll(node);
    }

    /** Active le bouton nav (style) */
    private void activateNav(final Button btn) {
        if (activeNavBtn != null && activeNavBtn != btn) {
            activeNavBtn.setStyle(navIdleStyle());
            activeNavBtn.setTextFill(Color.web(WHITE, 0.65));
        }
        activeNavBtn = btn;
        btn.setStyle(navActiveStyle());
        btn.setTextFill(Color.WHITE);
        btn.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SIDEBAR
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildSidebar() {
        VBox sidebar = new VBox(0);
        sidebar.setPrefWidth(230);
        sidebar.setMinWidth(230);
        sidebar.setMaxWidth(230);
        sidebar.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #3D2B4A, #6B4480);");

        // ── Marque ───────────────────────────────────────────────────────────
        VBox brand = new VBox(8);
        brand.setAlignment(Pos.CENTER);
        brand.setPadding(new Insets(30, 16, 26, 16));
        brand.setStyle("-fx-background-color: rgba(0,0,0,0.18);");

        Circle logoRing = new Circle(28);
        logoRing.setFill(Color.web(WHITE, 0.10));
        logoRing.setStroke(Color.web(BLUSH_PINK, 0.75));
        logoRing.setStrokeWidth(1.8);
        Label logoLetter = new Label("S");
        logoLetter.setFont(Font.font("Georgia", FontWeight.BOLD, 26));
        logoLetter.setTextFill(Color.web(BLUSH_PINK));
        StackPane logoMark = new StackPane(logoRing, logoLetter);
        logoMark.setMaxSize(56, 56);
        DropShadow logoGlow = new DropShadow();
        logoGlow.setColor(Color.web(BLUSH_PINK, 0.45)); logoGlow.setRadius(14);
        logoMark.setEffect(logoGlow);

        Label brandName = new Label("StoreOS");
        brandName.setFont(Font.font("Georgia", FontWeight.BOLD, 17));
        brandName.setTextFill(Color.WHITE);

        Label brandSub = new Label("Gestion de Magasin");
        brandSub.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        brandSub.setTextFill(Color.web(LAVENDER, 0.75));

        brand.getChildren().addAll(logoMark, brandName, brandSub);

        Rectangle div1 = new Rectangle(230, 1);
        div1.setFill(Color.web(WHITE, 0.08));

        Label navSection = new Label("MENU");
        navSection.setFont(Font.font("Georgia", FontWeight.BOLD, 9));
        navSection.setTextFill(Color.web(LAVENDER, 0.45));
        navSection.setPadding(new Insets(16, 20, 6, 20));

        // ── Boutons de navigation ─────────────────────────────────────────────
        VBox navBox = new VBox(3);
        navBox.setPadding(new Insets(0, 12, 0, 12));

        final Button btnDashboard    = navButton("\uD83D\uDCCA  Tableau de Bord",  true);
        final Button btnProduits     = navButton("\uD83D\uDCE6  Produits",          false);
        final Button btnCategories   = navButton("\uD83C\uDFF7  Catégories",        false);
        final Button btnClients      = navButton("\uD83D\uDC64  Clients",           false);
        Button btnFournisseurs = navButton("\uD83D\uDE9A  Fournisseurs",      false);
        final Button btnBE     = navButton("\u2B07  Entrées (BE)",            false);
        final Button btnBS     = navButton("\u2B06  Sorties (BS)",            false);
        final Button btnCaisse     = navButton("\uD83D\uDCB0  Caisse",              false);
        final Button btnHistorique = navButton("\uD83D\uDCDC  Historique",           false);

        activeNavBtn = btnDashboard;

        // ── Produits ──────────────────────────────────────────────────────────
        btnProduits.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnProduits);
                setContent(new ProductsView());
            }
        });

        // ── Catégories ────────────────────────────────────────────────────────
        btnCategories.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnCategories);
                setContent(new CategoryView());
            }
        });

        // ── Clients ────────────────────────────────────────────────────────
        btnClients.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnClients);
                setContent(new ClientsView());
            }
        });

        // ── Fournisseurs ──────────────────────────────────────────────────────
        btnFournisseurs.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnFournisseurs);
                setContent(new FournisseursView());
            }
        });

        // ── Sorties BS ────────────────────────────────────────────────────
        btnBS.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnBS);
                setContent(new BSView());
            }
        });

        // ── Entrées BE ────────────────────────────────────────────────────
        btnBE.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnBE);
                setContent(new BEView());
            }
        });

        // ── Caisse ─────────────────────────────────────────────────────
        btnCaisse.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnCaisse);
                setContent(new CaisseView());
            }
        });

        // ── Historique des ventes ─────────────────────────────────────────────
        btnHistorique.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnHistorique);
                setContent(new HistoriqueView());
            }
        });

        // ── Dashboard (retour) — recharge toujours les stats ─────────────────
        btnDashboard.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                activateNav(btnDashboard);
                setContent(buildMainArea());
            }
        });

        navBox.getChildren().addAll(
                btnDashboard, btnProduits, btnCategories,
                btnClients, btnFournisseurs, btnBE, btnBS,
                btnCaisse, btnHistorique
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Rectangle div2 = new Rectangle(230, 1);
        div2.setFill(Color.web(WHITE, 0.08));

        VBox bottomNav = new VBox(3);
        bottomNav.setPadding(new Insets(10, 12, 24, 12));

        final Button btnLogout = navButton("\u23FB  Déconnexion", false);
        btnLogout.setTextFill(Color.web(BLUSH_PINK, 0.85));
        btnLogout.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                btnLogout.setStyle(navHoverStyle());
                btnLogout.setTextFill(Color.web(BLUSH_PINK));
            }
        });
        btnLogout.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                btnLogout.setStyle(navIdleStyle());
                btnLogout.setTextFill(Color.web(BLUSH_PINK, 0.85));
            }
        });

        // ── Action déconnexion ────────────────────────────────────────────────
        btnLogout.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                javafx.scene.control.Alert confirm =
                        new javafx.scene.control.Alert(
                                javafx.scene.control.Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Déconnexion");
                confirm.setHeaderText(null);
                confirm.setContentText(
                        "\u00cates-vous s\u00fbr de vouloir vous d\u00e9connecter ?");
                confirm.getDialogPane().setStyle(
                        "-fx-background-color: #FFFFFF; -fx-font-family: Georgia;");

                final javafx.scene.control.ButtonType btnOui =
                        new javafx.scene.control.ButtonType(
                                "  Oui  ",
                                javafx.scene.control.ButtonBar.ButtonData.YES);
                final javafx.scene.control.ButtonType btnNon =
                        new javafx.scene.control.ButtonType(
                                "  Non  ",
                                javafx.scene.control.ButtonBar.ButtonData.NO);
                confirm.getButtonTypes().setAll(btnOui, btnNon);

                confirm.showAndWait().ifPresent(
                        new java.util.function.Consumer<
                                javafx.scene.control.ButtonType>() {
                            public void accept(
                                    javafx.scene.control.ButtonType response) {
                                if (response == btnOui) {
                                    javafx.stage.Stage stage =
                                            (javafx.stage.Stage)
                                                    DashboardView.this.getScene().getWindow();
                                    views.LoginView loginView = new views.LoginView();
                                    javafx.scene.Scene loginScene =
                                            new javafx.scene.Scene(loginView, 960, 620);
                                    stage.setScene(loginScene);
                                    stage.setTitle("Store Management System \u2014 Connexion");
                                    stage.setResizable(false);
                                }
                            }
                        }
                );
            }
        });

        bottomNav.getChildren().add(btnLogout);

        sidebar.getChildren().addAll(
                brand, div1, navSection, navBox,
                spacer, div2, bottomNav
        );

        return sidebar;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  ZONE PRINCIPALE
    // ─────────────────────────────────────────────────────────────────────────
    /**
     * buildMainArea() appelle loadStats() à chaque invocation.
     * C'est pourquoi CHAQUE retour au Dashboard et CHAQUE clic Actualiser
     * rechargent les données depuis MySQL.
     */
    private VBox buildMainArea() {
        // ← Rechargement systématique des statistiques
        loadStats();

        VBox area = new VBox(0);
        area.setStyle("-fx-background-color: " + BG_MAIN + ";");
        HBox.setHgrow(area, Priority.ALWAYS);
        VBox content = buildContent();
        VBox.setVgrow(content, Priority.ALWAYS);
        area.getChildren().addAll(buildHeader(), content);
        return area;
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
        Label title = new Label("Tableau de Bord");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        title.setTextFill(Color.web(TEXT_DARK));
        Label sub = new Label("Vue d'ensemble \u2014 StoreOS");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        sub.setTextFill(Color.web(TEXT_LIGHT));
        titleBox.getChildren().addAll(title, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        java.time.LocalDate today = java.time.LocalDate.now();
        Label dateLbl = new Label(
                today.getDayOfMonth() + " / " + today.getMonthValue() + " / " + today.getYear());
        dateLbl.setFont(Font.font("Georgia", 11));
        dateLbl.setTextFill(Color.web(TEXT_LIGHT));
        dateLbl.setPadding(new Insets(6, 14, 6, 14));
        dateLbl.setStyle(
                "-fx-background-color: " + OFF_WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: "      + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;"
        );

        // Actualiser → recharge stats + reconstruit les cards
        final Button refreshBtn = buildPrimaryButton("\u21bb  Actualiser");
        refreshBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                setContent(buildMainArea());
            }
        });

        Region gap = new Region(); gap.setMinWidth(12);
        header.getChildren().addAll(titleBox, spacer, dateLbl, gap, refreshBtn);
        return header;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CONTENU DU TABLEAU DE BORD
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildContent() {
        VBox body = new VBox(8);
        body.setPadding(new Insets(12, 18, 12, 18));
        body.setStyle("-fx-background-color: " + BG_MAIN + ";");

        // ── Section 1 : Statistiques Générales (6 KPI) ───────────────────────
        body.getChildren().add(sectionTitle("Statistiques Générales"));

        GridPane kpiGrid = new GridPane();
        kpiGrid.setHgap(14); kpiGrid.setVgap(14);
        // MAX_VALUE requis : GridPane ne remplit pas le VBox sans contrainte explicite
        kpiGrid.setMaxWidth(Double.MAX_VALUE);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(33.33);
            cc.setHgrow(Priority.ALWAYS);
            cc.setFillWidth(true);
            kpiGrid.getColumnConstraints().add(cc);
        }
        kpiGrid.add(statCard("Produits",     statProduits,     "Total articles",          "\uD83D\uDCE6", BLUSH_PINK,    "#FFF0F6"), 0, 0);
        kpiGrid.add(statCard("Catégories",   statCategories,   "Familles de produits",    "\uD83C\uDFF7", LAVENDER,      "#F5F0FF"), 1, 0);
        kpiGrid.add(statCard("Clients",      statClients,      "Clients enregistrés",     "\uD83D\uDC64", INFO,          "#F0F8FF"), 2, 0);
        kpiGrid.add(statCard("Fournisseurs", statFournisseurs, "Partenaires actifs",      "\uD83D\uDE9A", SUCCESS,       "#F0FFF6"), 0, 1);
        kpiGrid.add(statCard("Stock Total",  statStockTotal,   "Unités disponibles",      "\uD83D\uDCCA", DEEP_LAVENDER, "#F8F0FF"), 1, 1);
        kpiGrid.add(statCard("Stock Critique", statLowStock,   "Produits avec qté < 5",  "\u26A0",       DANGER,        "#FFF0F2"), 2, 1);
        body.getChildren().add(kpiGrid);

        // ── Section 2 : Activité du Jour ─────────────────────────────────────
        body.getChildren().add(sectionTitle("Activité du Jour"));

        GridPane actGrid = new GridPane();
        actGrid.setHgap(14); actGrid.setVgap(0);
        actGrid.setMaxWidth(Double.MAX_VALUE);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            cc.setHgrow(Priority.ALWAYS);
            cc.setFillWidth(true);
            actGrid.getColumnConstraints().add(cc);
        }
        actGrid.add(statCard(
                "Produits Vendus Aujourd'hui",
                statProduitsVendusAujourdHui,
                "Quantité totale vendue ce jour",
                "\uD83D\uDED2", WARNING, "#FFF6EE"), 0, 0);
        actGrid.add(statCard(
                "Clients Servis Aujourd'hui",
                statClientsServisAujourdHui,
                "Clients distincts ayant acheté",
                "\uD83D\uDC65", BLUSH_PINK, "#FFF0F8"), 1, 0);
        body.getChildren().add(actGrid);

        // ── Section 3 : Alertes Stock + Top 5 ───────────────────────────────
        body.getChildren().add(sectionTitle("Alertes & Meilleures Ventes"));

        HBox bottomRow = new HBox(10);
        VBox alertCard = buildAlertCard();
        VBox top5Card  = buildTop5Card();
        HBox.setHgrow(alertCard, Priority.ALWAYS);
        HBox.setHgrow(top5Card,  Priority.ALWAYS);
        bottomRow.getChildren().addAll(alertCard, top5Card);
        // La ligne du bas : hauteur plafonnée — libère de l'espace pour les KPI
        VBox.setVgrow(bottomRow, Priority.ALWAYS);
        bottomRow.setMaxHeight(220);
        body.getChildren().add(bottomRow);

        // Animation entrée
        body.setOpacity(0);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(500), body);
        fadeIn.setFromValue(0); fadeIn.setToValue(1);
        fadeIn.setDelay(Duration.millis(80));
        fadeIn.play();

        // Layout fluide sans ScrollPane
        VBox.setVgrow(body, Priority.ALWAYS);
        return body;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CARTE KPI avec animation count-up
    // ─────────────────────────────────────────────────────────────────────────
    private VBox statCard(String title, final int value,
                          String subtitle, String icon,
                          String accentColor, String bgTint) {
        final VBox card = new VBox(7);
        card.setPadding(new Insets(16, 16, 14, 16));
        card.setCursor(Cursor.HAND);
        card.setMaxWidth(Double.MAX_VALUE);

        final String baseStyle =
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: " + bgTint + ";" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;";
        card.setStyle(baseStyle);

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web(accentColor, 0.20));
        shadow.setRadius(16); shadow.setOffsetY(5); shadow.setSpread(0.02);
        card.setEffect(shadow);

        // Icône
        Circle iconBg = new Circle(18);
        iconBg.setFill(Color.web(accentColor, 0.14));
        Label iconLbl = new Label(icon);
        iconLbl.setFont(Font.font("System", 13));
        StackPane iconPane = new StackPane(iconBg, iconLbl);
        iconPane.setMaxSize(36, 36); iconPane.setMinSize(36, 36);

        Region topSpacer = new Region(); HBox.setHgrow(topSpacer, Priority.ALWAYS);
        HBox topRow = new HBox(0, iconPane, topSpacer);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label titleLbl = new Label(title.toUpperCase());
        titleLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 10));
        titleLbl.setTextFill(Color.web(TEXT_LIGHT));
        titleLbl.setWrapText(true);

        final Label valueLbl = new Label("0");
        valueLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 30));
        valueLbl.setTextFill(Color.web(TEXT_DARK));

        Label subLbl = new Label(subtitle);
        subLbl.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        subLbl.setTextFill(Color.web(TEXT_MID));
        subLbl.setWrapText(true);

        Rectangle accentBar = new Rectangle(0, 2);
        accentBar.setArcWidth(3); accentBar.setArcHeight(3);
        accentBar.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(accentColor, 0.70)),
                new Stop(1, Color.web(accentColor, 0.05))));
        accentBar.widthProperty().bind(card.widthProperty().subtract(48));

        card.getChildren().addAll(topRow, titleLbl, valueLbl, subLbl, accentBar);

        // Hover
        card.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                card.setStyle(baseStyle +
                        "-fx-effect: dropshadow(gaussian,rgba(139,110,174,0.28),26,0.04,0,9);");
                ScaleTransition sc = new ScaleTransition(Duration.millis(160), card);
                sc.setToX(1.03); sc.setToY(1.03); sc.play();
            }
        });
        card.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                card.setStyle(baseStyle);
                ScaleTransition sc = new ScaleTransition(Duration.millis(160), card);
                sc.setToX(1.0); sc.setToY(1.0); sc.play();
            }
        });

        // Count-up
        final int STEPS = 28;
        Timeline tl = new Timeline();
        for (int i = 1; i <= STEPS; i++) {
            final int step = i;
            tl.getKeyFrames().add(new KeyFrame(
                    Duration.millis(40 + i * 28),
                    new EventHandler<ActionEvent>() {
                        public void handle(ActionEvent ev) {
                            valueLbl.setText(String.valueOf(
                                    (int) Math.round(value * ((double) step / STEPS))));
                        }
                    }
            ));
        }
        tl.play();

        return card;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CARTE ALERTE STOCK — liste des produits concernés (Tâche 3)
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildAlertCard() {
        VBox card = new VBox(7);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: #FFE0E6;" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(DANGER, 0.15)); sh.setRadius(18); sh.setOffsetY(6);
        card.setEffect(sh);

        Label cardTitle = new Label("Alertes Stock Faible");
        cardTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        cardTitle.setTextFill(Color.web(TEXT_DARK));

        Rectangle divLine = new Rectangle();
        divLine.setHeight(1);
        divLine.widthProperty().bind(card.widthProperty().subtract(44));
        divLine.setFill(Color.web("#FFE0E6"));

        card.getChildren().addAll(cardTitle, divLine);

        if (statLowStock == 0) {
            HBox okRow = new HBox(10);
            okRow.setAlignment(Pos.CENTER_LEFT);
            okRow.setPadding(new Insets(6, 10, 6, 10));
            okRow.setStyle(
                    "-fx-background-color: #F0FFF6;" +
                            "-fx-background-radius: 12;" +
                            "-fx-border-color: #B8EDD0;" +
                            "-fx-border-radius: 12;" +
                            "-fx-border-width: 1;"
            );
            Circle greenDot = new Circle(6, Color.web(SUCCESS));
            Label okMsg = new Label("Tous les produits ont un stock suffisant.");
            okMsg.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
            okMsg.setTextFill(Color.web(SUCCESS));
            okRow.getChildren().addAll(greenDot, okMsg);
            card.getChildren().add(okRow);
        } else {
            // Compteur
            Label countLbl = new Label(statLowStock + " produit(s) en stock critique !");
            countLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
            countLbl.setTextFill(Color.web(DANGER));
            card.getChildren().add(countLbl);

            // Liste des produits (Tâche 3 — designation + qte)
            for (String[] item : statLowStockList) {
                HBox itemRow = new HBox(0);
                itemRow.setAlignment(Pos.CENTER_LEFT);
                itemRow.setPadding(new Insets(6, 14, 6, 14));
                itemRow.setStyle(
                        "-fx-background-color: #FFF4F6;" +
                                "-fx-background-radius: 10;" +
                                "-fx-border-color: #FFDDE2;" +
                                "-fx-border-radius: 10;" +
                                "-fx-border-width: 1;"
                );

                // Puce colorée
                Circle dot = new Circle(5, Color.web(DANGER, 0.75));
                Region sp2 = new Region(); HBox.setHgrow(sp2, Priority.ALWAYS);

                Label nomLbl = new Label("  " + item[0]);
                nomLbl.setFont(Font.font("Georgia", 11));
                nomLbl.setTextFill(Color.web(TEXT_DARK));
                nomLbl.setWrapText(true);

                // Badge quantité
                int qte = 0;
                try { qte = Integer.parseInt(item[1]); } catch (Exception ignored) {}
                String badgeColor = (qte == 0) ? DANGER : WARNING;
                Label qteLbl = new Label(item[1] + " unité" + (qte > 1 ? "s" : ""));
                qteLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 10));
                qteLbl.setTextFill(Color.web(badgeColor));
                qteLbl.setPadding(new Insets(2, 10, 2, 10));
                qteLbl.setStyle(
                        "-fx-background-color: " + badgeColor + "22;" +
                                "-fx-background-radius: 16;" +
                                "-fx-border-color: "     + badgeColor + "55;" +
                                "-fx-border-radius: 16;" +
                                "-fx-border-width: 1;"
                );

                itemRow.getChildren().addAll(dot, nomLbl, sp2, qteLbl);
                VBox.setMargin(itemRow, new Insets(0, 0, 4, 0));
                card.getChildren().add(itemRow);
            }

            // Pulse dot
            final Circle redDot = new Circle(7, Color.web(DANGER));
            DropShadow dotGlow = new DropShadow();
            dotGlow.setColor(Color.web(DANGER, 0.55)); dotGlow.setRadius(9);
            redDot.setEffect(dotGlow);
            FadeTransition pulse = new FadeTransition(Duration.millis(850), redDot);
            pulse.setFromValue(1.0); pulse.setToValue(0.25);
            pulse.setCycleCount(Timeline.INDEFINITE); pulse.setAutoReverse(true);
            pulse.play();
        }

        return card;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CARTE TOP 5 PRODUITS LES PLUS VENDUS (Tâche 4)
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildTop5Card() {
        VBox card = new VBox(6);
        card.setPadding(new Insets(10, 14, 10, 14));
        card.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 18;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 18;" +
                        "-fx-border-width: 1.5;"
        );
        DropShadow sh = new DropShadow();
        sh.setColor(Color.web(LAVENDER, 0.18)); sh.setRadius(18); sh.setOffsetY(6);
        card.setEffect(sh);

        Label cardTitle = new Label("Top 5 Produits les Plus Vendus");
        cardTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        cardTitle.setTextFill(Color.web(TEXT_DARK));

        Rectangle divLine = new Rectangle();
        divLine.setHeight(1);
        divLine.widthProperty().bind(card.widthProperty().subtract(44));
        divLine.setFill(Color.web(FIELD_BORDER));

        card.getChildren().addAll(cardTitle, divLine);

        if (statTop5List.isEmpty()) {
            Label noData = new Label("Aucune vente enregistrée.");
            noData.setFont(Font.font("Georgia", FontPosture.ITALIC, 12));
            noData.setTextFill(Color.web(TEXT_LIGHT));
            card.getChildren().add(noData);
        } else {
            String[] medals = {"\uD83E\uDD47", "\uD83E\uDD48", "\uD83E\uDD49", "  4", "  5"};
            String[] accentColors = {WARNING, TEXT_MID, "#CD7F32", TEXT_LIGHT, TEXT_LIGHT};

            for (int i = 0; i < statTop5List.size(); i++) {
                String[] item = statTop5List.get(i);
                String medal = (i < medals.length) ? medals[i] : "  " + (i + 1);
                String accent = (i < accentColors.length) ? accentColors[i] : TEXT_LIGHT;

                HBox itemRow = new HBox(0);
                itemRow.setAlignment(Pos.CENTER_LEFT);
                itemRow.setPadding(new Insets(4, 10, 4, 10));
                final String rowBg = (i % 2 == 0) ? "#FDFAFF" : WHITE;
                itemRow.setStyle(
                        "-fx-background-color: " + rowBg + ";" +
                                "-fx-background-radius: 10;"
                );

                // Médaille / rang
                Label medalLbl = new Label(medal + "  ");
                medalLbl.setFont(Font.font("System", 11));

                // Nom du produit
                Label nomLbl = new Label(item[0]);
                nomLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
                nomLbl.setTextFill(Color.web(TEXT_DARK));
                nomLbl.setWrapText(true);

                Region sp2 = new Region(); HBox.setHgrow(sp2, Priority.ALWAYS);

                // Badge quantité vendue
                Label qLbl = new Label(item[1] + " vendu(s)");
                qLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 10));
                qLbl.setTextFill(Color.web(accent));
                qLbl.setPadding(new Insets(3, 10, 3, 10));
                qLbl.setStyle(
                        "-fx-background-color: " + accent + "22;" +
                                "-fx-background-radius: 16;" +
                                "-fx-border-color: "     + accent + "55;" +
                                "-fx-border-radius: 16;" +
                                "-fx-border-width: 1;"
                );

                itemRow.getChildren().addAll(medalLbl, nomLbl, sp2, qLbl);
                card.getChildren().add(itemRow);
            }
        }

        return card;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  UTILITAIRES
    // ─────────────────────────────────────────────────────────────────────────
    private HBox sectionTitle(String text) {
        Rectangle bar = new Rectangle(4, 20);
        bar.setArcWidth(4); bar.setArcHeight(4);
        bar.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(BLUSH_PINK)),
                new Stop(1, Color.web(LAVENDER))));
        Label lbl = new Label(text);
        lbl.setFont(Font.font("Georgia", FontWeight.BOLD, 15));
        lbl.setTextFill(Color.web(TEXT_DARK));
        HBox box = new HBox(10, bar, lbl);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(0, 0, 4, 0));
        return box;
    }

    private Button buildPrimaryButton(String text) {
        final Button b = new Button(text);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        b.setCursor(Cursor.HAND);
        final String normal =
                "-fx-background-color: linear-gradient(to right," + BLUSH_PINK + "," + LAVENDER + ");" +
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
            public void handle(MouseEvent e) { b.setStyle(hover); }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(normal); }
        });
        return b;
    }

    // ── Styles boutons sidebar ────────────────────────────────────────────────
    private String navActiveStyle() {
        return "-fx-background-color: linear-gradient(to right,rgba(242,167,195,0.28),rgba(201,184,232,0.12));" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: rgba(242,167,195,0.55) transparent transparent transparent;" +
                "-fx-border-width: 0 0 0 3;" +
                "-fx-border-radius: 10;" +
                "-fx-padding: 0 0 0 14;";
    }

    private String navIdleStyle() {
        return "-fx-background-color: transparent;" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: transparent;" +
                "-fx-border-width: 0 0 0 3;" +
                "-fx-border-radius: 10;" +
                "-fx-padding: 0 0 0 14;";
    }

    private String navHoverStyle() {
        return "-fx-background-color: rgba(255,255,255,0.07);" +
                "-fx-background-radius: 10;" +
                "-fx-border-color: rgba(242,167,195,0.28) transparent transparent transparent;" +
                "-fx-border-width: 0 0 0 3;" +
                "-fx-border-radius: 10;" +
                "-fx-padding: 0 0 0 14;";
    }

    private Button navButton(String text, boolean active) {
        final Button b = new Button(text);
        b.setPrefWidth(206); b.setPrefHeight(42);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setFont(Font.font("Georgia",
                active ? FontWeight.BOLD : FontWeight.NORMAL, 13));
        b.setTextFill(active ? Color.WHITE : Color.web(WHITE, 0.65));
        b.setCursor(Cursor.HAND);
        b.setStyle(active ? navActiveStyle() : navIdleStyle());

        if (!active) {
            b.setOnMouseEntered(new EventHandler<MouseEvent>() {
                public void handle(MouseEvent e) {
                    b.setStyle(navHoverStyle());
                    b.setTextFill(Color.WHITE);
                }
            });
            b.setOnMouseExited(new EventHandler<MouseEvent>() {
                public void handle(MouseEvent e) {
                    b.setStyle(navIdleStyle());
                    b.setTextFill(Color.web(WHITE, 0.65));
                }
            });
        }
        return b;
    }
}