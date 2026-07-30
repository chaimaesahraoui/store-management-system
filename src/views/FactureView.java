package views;

import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PrinterJob;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Ticket de caisse — version finale.
 * Constructeur inchangé : FactureView(int, String, LocalDate, List<String[]>, String)
 * Chaque String[] : { designation, qte, prixUnit, total }
 */
public class FactureView extends Stage {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final String BLUSH_PINK    = "#F2A7C3";
    private static final String LAVENDER      = "#C9B8E8";
    private static final String DEEP_LAVENDER = "#8B6EAE";
    private static final String WHITE         = "#FFFFFF";
    private static final String STRIPE_BG     = "#F4F0FA";   // fond titres de section
    private static final String TOTAL_BG      = "#EDE8F6";   // fond ligne total
    private static final String TEXT_DARK     = "#1A1A1A";
    private static final String TEXT_MID      = "#555555";
    private static final String TEXT_LIGHT    = "#AAAAAA";
    private static final String OUTER_BG      = "#E4E4E4";

    // ── Largeur fixe du ticket ────────────────────────────────────────────────
    private static final double W    = 340;
    private static final String INFO = "#85C1E9";

    // ── Données ───────────────────────────────────────────────────────────────
    private final int            idBS;
    private final String         nomClient;
    private final LocalDate      date;
    private final List<String[]> lignes;
    private final String         totalGeneral;
    private final String         reference;
    private final String         modePaiement;
    private final String         typeVente;

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR RÉTROCOMPATIBLE — délègue au constructeur complet
    // ─────────────────────────────────────────────────────────────────────────
    public FactureView(int idBS, String nomClient, LocalDate date,
                       List<String[]> lignes, String totalGeneral) {
        this(idBS, nomClient, date, lignes, totalGeneral,
                "Espèces", "Vente en magasin");
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  CONSTRUCTEUR COMPLET — utilisé par BSView (modePaiement + typeVente)
    // ─────────────────────────────────────────────────────────────────────────
    public FactureView(int idBS, String nomClient, LocalDate date,
                       List<String[]> lignes, String totalGeneral,
                       String modePaiement, String typeVente) {
        this.idBS         = idBS;
        this.nomClient    = nomClient;
        this.date         = date;
        this.lignes       = lignes;
        this.totalGeneral = totalGeneral;
        this.reference    = "TK-"
                + date.format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-" + String.format("%05d", idBS);
        this.modePaiement = (modePaiement != null) ? modePaiement : "Espèces";
        this.typeVente    = (typeVente    != null) ? typeVente    : "Vente en magasin";
        buildStage();
    }

    private void buildStage() {
        this.initModality(Modality.APPLICATION_MODAL);
        this.setTitle("Ticket de Caisse  —  " + reference);
        this.setResizable(false);

        VBox root = new VBox(0);
        root.setStyle("-fx-background-color: " + OUTER_BG + ";");
        root.setAlignment(Pos.TOP_CENTER);
        root.setPadding(new Insets(12, 0, 0, 0));

        final VBox ticket = buildTicket();

        ScrollPane scroll = new ScrollPane(ticket);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
                "-fx-background-color: " + OUTER_BG + ";" +
                        "-fx-background: "       + OUTER_BG + ";" +
                        "-fx-border-color: transparent;"
        );

        // ── Hauteur adaptative basée sur le contenu réel du ticket ────────────
        // 520 = sections fixes (header, info, client, total, paiement, référence, footer)
        //  32 = hauteur par ligne d'article dans le tableau
        double scrollH = 520 + (lignes.size() * 32);

        // Respecter l'espace disponible sur l'écran (barre des tâches OS incluse)
        double screenH = javafx.stage.Screen.getPrimary().getVisualBounds().getHeight();
        scrollH = Math.min(scrollH, screenH * 0.80);
        scrollH = Math.max(scrollH, 460); // hauteur minimale garantie

        scroll.setPrefHeight(scrollH);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        HBox btnBar = buildButtonBar(ticket);
        root.getChildren().addAll(scroll, btnBar);

        // Largeur : ticket (340) + marges latérales (70)
        // Hauteur : zone ticket + barre boutons (76) + padding racine (12)
        Scene scene = new Scene(root, (int) W + 70, (int) scrollH + 88);
        this.setScene(scene);

        // Centrer la fenêtre sur l'écran après que la taille est définie
        this.centerOnScreen();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  TICKET
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildTicket() {
        VBox ticket = new VBox(0);
        ticket.setMaxWidth(W);
        ticket.setPrefWidth(W);
        ticket.setMinWidth(W);
        ticket.setStyle("-fx-background-color: " + WHITE + ";");

        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web("#000000", 0.20));
        shadow.setRadius(10); shadow.setOffsetY(3);
        ticket.setEffect(shadow);

        // ── Bande supérieure ─────────────────────────────────────────────────
        ticket.getChildren().add(topStrip());

        // ── Logo / En-tête ───────────────────────────────────────────────────
        ticket.getChildren().add(buildHeader());
        ticket.getChildren().add(dashedLine());

        // ── Titre TICKET DE CAISSE ────────────────────────────────────────────
        ticket.getChildren().add(buildTitleBlock());
        ticket.getChildren().add(dashedLine());

        // ── Infos ticket ─────────────────────────────────────────────────────
        ticket.getChildren().add(buildTicketInfo());
        ticket.getChildren().add(dashedLine());

        // ── Client ───────────────────────────────────────────────────────────
        ticket.getChildren().add(buildClientSection());
        ticket.getChildren().add(dashedLine());

        // ── Articles (table) ─────────────────────────────────────────────────
        ticket.getChildren().add(buildArticlesSection());
        ticket.getChildren().add(dashedLine());

        // ── Total ─────────────────────────────────────────────────────────────
        ticket.getChildren().add(buildTotalSection());
        ticket.getChildren().add(dashedLine());

        // ── Paiement ─────────────────────────────────────────────────────────
        ticket.getChildren().add(buildPaiementSection());
        ticket.getChildren().add(dashedLine());

        // ── Référence / Caissier ─────────────────────────────────────────────
        ticket.getChildren().add(buildReferenceSection());
        ticket.getChildren().add(dashedLine());

        // ── Pied ─────────────────────────────────────────────────────────────
        ticket.getChildren().add(buildFooter());
        ticket.getChildren().add(bottomStrip());

        return ticket;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  SECTIONS
    // ─────────────────────────────────────────────────────────────────────────

    /** En-tête : logo StoreOS + slogan */
    private VBox buildHeader() {
        VBox box = new VBox(3);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(12, 12, 8, 12));

        Circle logoBg = new Circle(17, Color.web(BLUSH_PINK, 0.22));
        logoBg.setStroke(Color.web(BLUSH_PINK, 0.65));
        logoBg.setStrokeWidth(1.2);
        Label logoLetter = new Label("S");
        logoLetter.setFont(Font.font("Georgia", FontWeight.BOLD, 14));
        logoLetter.setTextFill(Color.web(DEEP_LAVENDER));
        StackPane logo = new StackPane(logoBg, logoLetter);
        logo.setMaxSize(34, 34);

        Label brandName = new Label("StoreOS");
        brandName.setFont(Font.font("Georgia", FontWeight.BOLD, 15));
        brandName.setTextFill(Color.web(DEEP_LAVENDER));

        Label brandSub = new Label(
                "Syst\u00e8me intelligent de gestion de magasin");
        brandSub.setFont(Font.font("Georgia", FontPosture.ITALIC, 8));
        brandSub.setTextFill(Color.web(TEXT_LIGHT));
        brandSub.setMaxWidth(W - 20);
        brandSub.setAlignment(Pos.CENTER);
        brandSub.setStyle("-fx-text-alignment: center;");

        box.getChildren().addAll(logo, brandName, brandSub);
        return box;
    }

    /**
     * Titre "TICKET DE CAISSE" proéminent :
     * fond lavande pâle, espacement des lettres, taille 16.
     */
    private VBox buildTitleBlock() {
        VBox box = new VBox(2);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(9, 0, 9, 0));
        box.setStyle("-fx-background-color: " + STRIPE_BG + ";");

        Label title = new Label("T I C K E T   D E   C A I S S E");
        title.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        title.setTextFill(Color.web(DEEP_LAVENDER));
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);
        box.getChildren().add(title);

        // Bannière Commande en ligne
        if ("Commande en ligne".equals(typeVente)) {
            Label cmdLbl = new Label("✈  COMMANDE EN LIGNE");
            cmdLbl.setFont(Font.font("Georgia", FontWeight.BOLD, 9));
            cmdLbl.setTextFill(Color.web(INFO));
            cmdLbl.setMaxWidth(Double.MAX_VALUE);
            cmdLbl.setAlignment(Pos.CENTER);
            cmdLbl.setStyle("-fx-letter-spacing: 1.5;");
            box.getChildren().add(cmdLbl);
        }
        return box;
    }

    /** N° ticket, date, heure */
    private VBox buildTicketInfo() {
        VBox box = new VBox(3);
        box.setPadding(new Insets(7, 16, 7, 16));

        String dateStr = date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String timeStr = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("HH:mm:ss"));

        box.getChildren().addAll(
                infoRow("N\u00b0 Ticket", reference),
                infoRow("Date",       dateStr),
                infoRow("Heure",      timeStr)
        );
        return box;
    }

    /**
     * Section client avec capitalisation correcte.
     * "DUPONT JEAN" → "Dupont Jean"
     * "Client #001" → inchangé
     */
    private VBox buildClientSection() {
        VBox box = new VBox(2);
        box.setPadding(new Insets(6, 16, 6, 16));

        Label caption = sectionCaption("CLIENT");

        Label nameLabel = new Label(toTitleCase(nomClient));
        nameLabel.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        nameLabel.setTextFill(Color.web(TEXT_DARK));

        box.getChildren().addAll(caption, nameLabel);
        return box;
    }

    /**
     * Table articles professionnelle :
     * en-tête  → Produit | Qté | Prix unit. | Total
     * chaque ligne → designation | qte | prixUnit | total (alignés)
     */
    private VBox buildArticlesSection() {
        VBox box = new VBox(0);
        box.setPadding(new Insets(6, 14, 6, 14));

        box.getChildren().add(sectionCaption("ARTICLES"));

        // ── En-tête colonnes ─────────────────────────────────────────────────
        HBox header = tableRow(
                "Produit", "Qt\u00e9", "P.U.", "Total",
                true  // isHeader
        );
        header.setStyle("-fx-background-color: " + STRIPE_BG + ";");
        VBox.setMargin(header, new Insets(4, 0, 0, 0));
        box.getChildren().add(header);

        // ── Séparateur fin sous l'en-tête ─────────────────────────────────────
        box.getChildren().add(thinLine());

        // ── Lignes produits ───────────────────────────────────────────────────
        for (int i = 0; i < lignes.size(); i++) {
            String[] l = lignes.get(i);
            HBox row = tableRow(l[0], l[1], l[2], l[3], false);
            // Alternance légère
            if (i % 2 != 0) {
                row.setStyle("-fx-background-color: #FAFAFA;");
            }
            box.getChildren().add(row);
        }

        // ── Séparateur fin après les articles ─────────────────────────────────
        box.getChildren().add(thinLine());

        return box;
    }

    /**
     * TOTAL À PAYER — proéminent :
     * double trait lavande, fond teinté, valeur 18 px.
     */
    private VBox buildTotalSection() {
        VBox box = new VBox(0);
        box.setStyle(
                "-fx-background-color: " + TOTAL_BG + ";" +
                        "-fx-border-color: " + DEEP_LAVENDER + "55;" +
                        "-fx-border-width: 1.2 0 1.2 0;"
        );
        box.setPadding(new Insets(10, 16, 10, 16));

        HBox row = new HBox(0);
        row.setAlignment(Pos.CENTER_LEFT);

        Label totalLabel = new Label("\u2605  TOTAL \u00c0 PAYER");
        totalLabel.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        totalLabel.setTextFill(Color.web(DEEP_LAVENDER));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label totalValue = new Label(totalGeneral);
        totalValue.setFont(Font.font("Georgia", FontWeight.BOLD, 17));
        totalValue.setTextFill(Color.web(DEEP_LAVENDER));

        row.getChildren().addAll(totalLabel, spacer, totalValue);
        box.getChildren().add(row);
        return box;
    }

    /** Mode de paiement */
    private VBox buildPaiementSection() {
        VBox box = new VBox(2);
        box.setPadding(new Insets(6, 16, 6, 16));
        box.getChildren().add(infoRow("Mode de paiement", modePaiement));
        return box;
    }

    /** Référence et caissier */
    private VBox buildReferenceSection() {
        VBox box = new VBox(3);
        box.setPadding(new Insets(6, 16, 6, 16));
        box.getChildren().addAll(
                infoRow("R\u00e9f\u00e9rence", reference),
                infoRow("Caissier",   "Administrateur")
        );
        return box;
    }

    /** Pied de ticket */
    private VBox buildFooter() {
        VBox box = new VBox(3);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(10, 12, 14, 12));

        Label thanks = new Label("Merci pour votre visite !");
        thanks.setFont(Font.font("Georgia", FontWeight.BOLD, 12));
        thanks.setTextFill(Color.web(DEEP_LAVENDER));

        Label comeback = new Label("\u00c0 bient\u00f4t.");
        comeback.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        comeback.setTextFill(Color.web(TEXT_MID));

        Label brand = new Label("StoreOS");
        brand.setFont(Font.font("Georgia", FontWeight.BOLD, 14));
        brand.setTextFill(Color.web(BLUSH_PINK));
        VBox.setMargin(brand, new Insets(5, 0, 1, 0));

        Label copyright = new Label("StoreOS \u00a9 2026");
        copyright.setFont(Font.font("Georgia", 8));
        copyright.setTextFill(Color.web(TEXT_LIGHT));

        box.getChildren().addAll(thanks, comeback, brand, copyright);
        return box;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  TABLE ARTICLES — ligne à 4 colonnes
    // ─────────────────────────────────────────────────────────────────────────
    /**
     * Construit une ligne de tableau à 4 colonnes.
     * Colonnes (sur 308 px = W - 2*14) :
     *   Produit : flexible  |  Qté : 28 px centre  |  P.U. : 72 px droite  |  Total : 68 px droite
     */
    private HBox tableRow(String produit, String qte,
                          String prixUnit, String total,
                          boolean isHeader) {
        HBox row = new HBox(0);
        row.setPadding(new Insets(isHeader ? 5 : 4, 0, isHeader ? 5 : 4, 0));
        row.setAlignment(Pos.CENTER_LEFT);

        FontWeight fw  = isHeader ? FontWeight.BOLD : FontWeight.NORMAL;
        double    size = isHeader ? 9 : 10;
        String    col  = isHeader ? TEXT_MID : TEXT_DARK;

        // Colonne Produit — flexible
        Label lProd = new Label(produit);
        lProd.setFont(isHeader
                ? Font.font("Georgia", FontWeight.BOLD, 9)
                : Font.font("Georgia", 10));
        lProd.setTextFill(Color.web(col));
        lProd.setWrapText(true);
        HBox.setHgrow(lProd, Priority.ALWAYS);

        // Colonne Qté — 30 px, centré
        Label lQte = new Label(qte);
        lQte.setFont(Font.font("Courier New", fw, isHeader ? 9 : 10));
        lQte.setTextFill(Color.web(isHeader ? TEXT_MID : TEXT_DARK));
        lQte.setMinWidth(30); lQte.setPrefWidth(30); lQte.setMaxWidth(30);
        lQte.setAlignment(Pos.CENTER);

        // Colonne P.U. — 74 px, droite
        Label lPU = new Label(prixUnit);
        lPU.setFont(Font.font("Courier New", fw, isHeader ? 9 : 10));
        lPU.setTextFill(Color.web(isHeader ? TEXT_MID : TEXT_DARK));
        lPU.setMinWidth(74); lPU.setPrefWidth(74); lPU.setMaxWidth(74);
        lPU.setAlignment(Pos.CENTER_RIGHT);

        // Colonne Total — 68 px, droite
        Label lTot = new Label(total);
        lTot.setFont(Font.font("Courier New",
                isHeader ? FontWeight.BOLD : FontWeight.BOLD,
                isHeader ? 9 : 10));
        lTot.setTextFill(Color.web(
                isHeader ? TEXT_MID : DEEP_LAVENDER));
        lTot.setMinWidth(68); lTot.setPrefWidth(68); lTot.setMaxWidth(68);
        lTot.setAlignment(Pos.CENTER_RIGHT);

        row.getChildren().addAll(lProd, lQte, lPU, lTot);
        return row;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  BOUTONS — inchangés
    // ─────────────────────────────────────────────────────────────────────────
    private HBox buildButtonBar(final VBox ticket) {
        HBox bar = new HBox(12);
        bar.setPadding(new Insets(12, 16, 14, 16));
        bar.setAlignment(Pos.CENTER);
        bar.setStyle(
                "-fx-background-color: " + OUTER_BG + ";" +
                        "-fx-border-color: #BBBBBB;" +
                        "-fx-border-width: 1 0 0 0;"
        );

        Button btnPrint = buildActionBtn(
                "\uD83D\uDDB6  Imprimer", BLUSH_PINK, LAVENDER);
        Button btnClose = buildOutlineBtn(
                "\u2715  Fermer", DEEP_LAVENDER);

        btnPrint.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                PrinterJob job = PrinterJob.createPrinterJob();
                if (job == null) return;
                if (job.showPrintDialog(FactureView.this)) {
                    if (job.printPage(ticket)) job.endJob();
                }
            }
        });
        btnClose.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { FactureView.this.close(); }
        });

        bar.getChildren().addAll(btnPrint, btnClose);
        return bar;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  UTILITAIRES
    // ─────────────────────────────────────────────────────────────────────────

    /** Bande supérieure rose → lavande */
    private Rectangle topStrip() {
        Rectangle r = new Rectangle(W, 5);
        r.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(BLUSH_PINK)),
                new Stop(1, Color.web(LAVENDER))));
        return r;
    }

    /** Bande inférieure lavande → rose */
    private Rectangle bottomStrip() {
        Rectangle r = new Rectangle(W, 5);
        r.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web(LAVENDER)),
                new Stop(1, Color.web(BLUSH_PINK))));
        return r;
    }

    /** Ligne tiretée style caisse */
    private Label dashedLine() {
        Label l = new Label(
                "- - - - - - - - - - - - - - - - - - - - - - - - -");
        l.setFont(Font.font("Courier New", 9));
        l.setTextFill(Color.web(TEXT_LIGHT));
        l.setPadding(new Insets(2, 14, 2, 14));
        l.setMaxWidth(Double.MAX_VALUE);
        return l;
    }

    /** Fin de ligne (sous en-tête de table) */
    private HBox thinLine() {
        HBox box = new HBox();
        box.setPrefHeight(1);
        box.setStyle("-fx-background-color: " + DEEP_LAVENDER + "30;");
        return box;
    }

    /** Label de section (petit, gris, espacé) */
    private Label sectionCaption(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Georgia", FontWeight.BOLD, 8));
        l.setTextFill(Color.web(TEXT_LIGHT));
        l.setStyle("-fx-letter-spacing: 2;");
        VBox.setMargin(l, new Insets(0, 0, 3, 0));
        return l;
    }

    /** Ligne d'information : "Libellé :   Valeur" */
    private HBox infoRow(String libelle, String valeur) {
        HBox row = new HBox(4);
        row.setAlignment(Pos.CENTER_LEFT);

        Label lbl = new Label(libelle + " :");
        lbl.setFont(Font.font("Georgia", 10));
        lbl.setTextFill(Color.web(TEXT_MID));
        lbl.setMinWidth(108); lbl.setPrefWidth(108);

        Label val = new Label(valeur);
        val.setFont(Font.font("Georgia", FontWeight.BOLD, 10));
        val.setTextFill(Color.web(TEXT_DARK));
        val.setWrapText(true);

        row.getChildren().addAll(lbl, val);
        return row;
    }

    /**
     * Capitalise chaque mot.
     * "DUPONT JEAN" → "Dupont Jean"
     * Les références de type "Client #001" sont conservées intactes.
     */
    private String toTitleCase(String input) {
        if (input == null || input.trim().isEmpty()) return input;
        // Références de passage : ne pas modifier
        if (input.startsWith("Client #") || input.startsWith("P-")) return input;
        String[] words = input.toLowerCase(java.util.Locale.FRENCH).split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                sb.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) sb.append(word.substring(1));
                sb.append(" ");
            }
        }
        return sb.toString().trim();
    }

    // ── Boutons (styles) ──────────────────────────────────────────────────────
    private Button buildActionBtn(String text,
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
            public void handle(MouseEvent e) { b.setStyle(hover); }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(normal); }
        });
        return b;
    }

    private Button buildOutlineBtn(String text, final String color) {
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
                "-fx-background-color: " + color + "14;" +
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
}