package views;

import javafx.animation.*;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.*;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.control.*;
import javafx.scene.effect.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.util.Duration;

public class LoginView extends HBox {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final String BLUSH_PINK    = "#F2A7C3";
    private static final String SOFT_PINK     = "#FADADD";
    private static final String LAVENDER      = "#C9B8E8";
    private static final String DEEP_LAVENDER = "#8B6EAE";
    private static final String WHITE         = "#FFFFFF";
    private static final String OFF_WHITE     = "#FDF6F9";
    private static final String TEXT_DARK     = "#3D2B4A";
    private static final String TEXT_MID      = "#7A6080";
    private static final String TEXT_LIGHT    = "#B0A0BC";
    private static final String FIELD_BORDER  = "#E8D5EF";
    private static final String FIELD_BG      = "#FDF6F9";
    private static final String ERROR_RED     = "#E07070";

    public LoginView() {
        buildUI();
    }

    private void buildUI() {
        this.setPrefSize(1060, 680);
        this.setStyle("-fx-background-color: " + WHITE + ";");

        // ── LEFT PANEL ────────────────────────────────────────────────────────
        StackPane leftPanel = buildLeftPanel();
        leftPanel.setPrefWidth(480);
        leftPanel.setMinWidth(430);

        // ── RIGHT PANEL ───────────────────────────────────────────────────────
        VBox rightPanel = buildRightPanel();
        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        this.getChildren().addAll(leftPanel, rightPanel);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  LEFT  — illustrated fashion panel
    // ─────────────────────────────────────────────────────────────────────────
    private StackPane buildLeftPanel() {
        StackPane panel = new StackPane();
        panel.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #F2A7C3, #C9B8E8);"
        );

        // soft white overlay shape (wave-like clipping feel via opacity)
        Rectangle overlay = new Rectangle(480, 680);
        overlay.setFill(Color.web("#FFFFFF", 0.08));
        overlay.setMouseTransparent(true);

        // ── Decorative circles ────────────────────────────────────────────────
        Circle c1 = softCircle(340, 80,  120, "#FFFFFF", 0.10);
        Circle c2 = softCircle(60,  500, 90,  "#FFFFFF", 0.08);
        Circle c3 = softCircle(200, 300, 200, "#F9D0E0", 0.12);

        // ── Central illustration: dress hanger icon (pure shapes) ─────────────
        Group illustration = buildFashionIllustration();

        // ── Bottom tagline ────────────────────────────────────────────────────
        VBox tagline = new VBox(6);
        tagline.setAlignment(Pos.CENTER);
        tagline.setPadding(new Insets(0, 0, 48, 0));
        StackPane.setAlignment(tagline, Pos.BOTTOM_CENTER);

        Label tag1 = new Label("Votre style. Votre boutique.");
        tag1.setFont(Font.font("Georgia", FontWeight.BOLD, 20));
        tag1.setTextFill(Color.web("#FFFFFF", 0.95));

        Label tag2 = new Label("Gérez votre magasin avec élégance.");
        tag2.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        tag2.setTextFill(Color.web("#FFFFFF", 0.75));

        // three dots decoration
        HBox dots = new HBox(6);
        dots.setAlignment(Pos.CENTER);
        for (int i = 0; i < 3; i++) {
            Circle dot = new Circle(i == 1 ? 5 : 3, Color.web("#FFFFFF", i == 1 ? 0.9 : 0.45));
            dots.getChildren().add(dot);
        }

        tagline.getChildren().addAll(dots, tag1, tag2);

        panel.getChildren().addAll(overlay, c1, c2, c3, illustration, tagline);
        return panel;
    }

    /** Boutique storefront illustration - pure JavaFX shapes */
    private Group buildFashionIllustration() {
        Group g = new Group();

        // main facade
        Rectangle facade = new Rectangle(90, 155, 260, 270);
        facade.setArcWidth(8); facade.setArcHeight(8);
        facade.setFill(Color.web("#FFFFFF", 0.18));
        facade.setStroke(Color.web("#FFFFFF", 0.50));
        facade.setStrokeWidth(1.5);

        // awning
        javafx.scene.shape.Path awning = new javafx.scene.shape.Path();
        awning.getElements().addAll(
                new javafx.scene.shape.MoveTo(78,  168),
                new javafx.scene.shape.LineTo(362, 168),
                new javafx.scene.shape.LineTo(350, 148),
                new javafx.scene.shape.LineTo(90,  148),
                new javafx.scene.shape.ClosePath()
        );
        awning.setFill(Color.web("#F2A7C3", 0.70));
        awning.setStroke(Color.web("#FFFFFF", 0.40));
        awning.setStrokeWidth(1);

        // awning scallop trim
        Group scallops = new Group();
        for (int i = 0; i < 8; i++) {
            javafx.scene.shape.Arc arc = new javafx.scene.shape.Arc(
                    96 + i * 34, 168, 17, 11, 180, 180);
            arc.setType(javafx.scene.shape.ArcType.OPEN);
            arc.setFill(Color.web("#F9D0E0", 0.80));
            arc.setStroke(Color.web("#FFFFFF", 0.35));
            arc.setStrokeWidth(0.8);
            scallops.getChildren().add(arc);
        }

        // store sign
        Rectangle sign = new Rectangle(130, 153, 180, 28);
        sign.setArcWidth(6); sign.setArcHeight(6);
        sign.setFill(Color.web("#8B6EAE", 0.75));
        sign.setStroke(Color.web("#FFFFFF", 0.50));
        sign.setStrokeWidth(1);

        javafx.scene.text.Text signText = new javafx.scene.text.Text(148, 172, "BOUTIQUE");
        signText.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        signText.setFill(Color.web("#FFFFFF", 0.95));

        // shop window
        Rectangle window = new Rectangle(110, 195, 210, 140);
        window.setArcWidth(6); window.setArcHeight(6);
        window.setFill(Color.web("#FFFFFF", 0.25));
        window.setStroke(Color.web("#FFFFFF", 0.55));
        window.setStrokeWidth(1.5);

        Line wH = new Line(110, 265, 320, 265);
        wH.setStroke(Color.web("#FFFFFF", 0.30)); wH.setStrokeWidth(1);
        Line wV = new Line(215, 195, 215, 335);
        wV.setStroke(Color.web("#FFFFFF", 0.30)); wV.setStrokeWidth(1);

        // mannequin in left window
        Group mannequin = buildMannequin(158, 210);

        // hanging tags in right window
        Group tags = buildHangingTags(240, 205);

        // door
        Rectangle door = new Rectangle(178, 300, 84, 125);
        door.setArcWidth(40); door.setArcHeight(10);
        door.setFill(Color.web("#C9B8E8", 0.45));
        door.setStroke(Color.web("#FFFFFF", 0.55));
        door.setStrokeWidth(1.2);

        Circle knob = new Circle(253, 363, 4, Color.web("#FFFFFF", 0.80));

        javafx.scene.shape.Arc doorArc = new javafx.scene.shape.Arc(220, 305, 28, 18, 0, 180);
        doorArc.setType(javafx.scene.shape.ArcType.OPEN);
        doorArc.setFill(Color.web("#FFFFFF", 0.20));
        doorArc.setStroke(Color.web("#FFFFFF", 0.40));
        doorArc.setStrokeWidth(1);

        // ground step
        Rectangle step = new Rectangle(140, 422, 160, 10);
        step.setArcWidth(4); step.setArcHeight(4);
        step.setFill(Color.web("#FFFFFF", 0.30));
        Rectangle ground = new Rectangle(80, 430, 280, 6);
        ground.setFill(Color.web("#FFFFFF", 0.15));

        // flower pots
        Group potL = buildFlowerPot(148, 395);
        Group potR = buildFlowerPot(278, 395);

        g.getChildren().addAll(
                facade, awning, scallops, sign, signText,
                window, wH, wV, mannequin, tags,
                door, doorArc, knob,
                step, ground, potL, potR,
                sparkle(88,  175, 5), sparkle(338, 165, 4),
                sparkle(78,  380, 4), sparkle(348, 370, 5),
                sparkle(215, 135, 6)
        );
        g.setTranslateX(0);
        g.setTranslateY(40);
        return g;
    }

    private Group buildMannequin(double x, double y) {
        Group m = new Group();
        javafx.scene.shape.Path body = new javafx.scene.shape.Path();
        body.getElements().addAll(
                new javafx.scene.shape.MoveTo(x,      y),
                new javafx.scene.shape.CubicCurveTo(x-18, y+10, x-16, y+40, x-10, y+60),
                new javafx.scene.shape.CubicCurveTo(x-14, y+62, x+14, y+62, x+10, y+60),
                new javafx.scene.shape.CubicCurveTo(x+16, y+40, x+18, y+10, x,    y),
                new javafx.scene.shape.ClosePath()
        );
        body.setFill(Color.web("#FFFFFF", 0.30));
        body.setStroke(Color.web("#FFFFFF", 0.65)); body.setStrokeWidth(1.2);
        Circle head = new Circle(x, y-8, 7, Color.web("#FFFFFF", 0.35));
        head.setStroke(Color.web("#FFFFFF", 0.65)); head.setStrokeWidth(1);
        Line pole = new Line(x, y+60, x, y+80);
        pole.setStroke(Color.web("#FFFFFF", 0.50)); pole.setStrokeWidth(1.5);
        Line base = new Line(x-10, y+80, x+10, y+80);
        base.setStroke(Color.web("#FFFFFF", 0.50)); base.setStrokeWidth(1.5);
        m.getChildren().addAll(body, head, pole, base);
        return m;
    }

    private Group buildHangingTags(double x, double y) {
        Group tg = new Group();
        double[] offsets = {0, 22, 44};
        for (double ox : offsets) {
            Line string = new Line(x+ox, y, x+ox, y+18);
            string.setStroke(Color.web("#FFFFFF", 0.55)); string.setStrokeWidth(1);
            Rectangle tag = new Rectangle(x+ox-10, y+18, 20, 28);
            tag.setArcWidth(4); tag.setArcHeight(4);
            tag.setFill(Color.web("#F2A7C3", 0.55));
            tag.setStroke(Color.web("#FFFFFF", 0.50)); tag.setStrokeWidth(0.8);
            Circle hole = new Circle(x+ox, y+22, 2, Color.web("#FFFFFF", 0.70));
            tg.getChildren().addAll(string, tag, hole);
        }
        return tg;
    }

    private Group buildFlowerPot(double x, double y) {
        Group p = new Group();
        javafx.scene.shape.Path pot = new javafx.scene.shape.Path();
        pot.getElements().addAll(
                new javafx.scene.shape.MoveTo(x-10, y),
                new javafx.scene.shape.LineTo(x-7,  y+20),
                new javafx.scene.shape.LineTo(x+7,  y+20),
                new javafx.scene.shape.LineTo(x+10, y),
                new javafx.scene.shape.ClosePath()
        );
        pot.setFill(Color.web("#C9B8E8", 0.60));
        pot.setStroke(Color.web("#FFFFFF", 0.45)); pot.setStrokeWidth(1);
        Rectangle rim = new Rectangle(x-11, y-4, 22, 6);
        rim.setArcWidth(3); rim.setArcHeight(3);
        rim.setFill(Color.web("#FFFFFF", 0.35));
        for (int i = 0; i < 5; i++) {
            double angle = Math.toRadians(i * 72);
            Circle petal = new Circle(
                    x + 6*Math.cos(angle), y - 12 + 6*Math.sin(angle),
                    4, Color.web("#F9D0E0", 0.80));
            p.getChildren().add(petal);
        }
        Circle center = new Circle(x, y-12, 3, Color.web("#FFFFFF", 0.90));
        p.getChildren().addAll(pot, rim, center);
        return p;
    }

    private Group sparkle(double x, double y, double size) {
        Group s = new Group();
        double h = size, v = size;
        Line l1 = new Line(x - h, y, x + h, y);
        Line l2 = new Line(x, y - v, x, y + v);
        Line l3 = new Line(x - h * 0.6, y - v * 0.6, x + h * 0.6, y + v * 0.6);
        Line l4 = new Line(x + h * 0.6, y - v * 0.6, x - h * 0.6, y + v * 0.6);
        for (Line l : new Line[]{l1, l2, l3, l4}) {
            l.setStroke(Color.web("#FFFFFF", 0.70));
            l.setStrokeWidth(1.2);
        }
        s.getChildren().addAll(l1, l2, l3, l4);
        return s;
    }

    private Circle softCircle(double cx, double cy, double r, String hex, double opacity) {
        Circle c = new Circle(cx, cy, r, Color.web(hex, opacity));
        c.setEffect(new GaussianBlur(30));
        return c;
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  RIGHT  — login form
    // ─────────────────────────────────────────────────────────────────────────
    private VBox buildRightPanel() {
        VBox panel = new VBox(0);
        panel.setAlignment(Pos.CENTER);
        panel.setStyle("-fx-background-color: " + OFF_WHITE + ";");
        panel.setPadding(new Insets(50, 60, 50, 60));

        // ── Logo mark ─────────────────────────────────────────────────────────
        StackPane logo = buildLogoMark();
        VBox.setMargin(logo, new Insets(0, 0, 10, 0));

        // ── App title ─────────────────────────────────────────────────────────
        Label appTitle = new Label("StoreOS — Système de Gestion");
        appTitle.setFont(Font.font("Georgia", FontWeight.BOLD, 13));
        appTitle.setTextFill(Color.web(DEEP_LAVENDER));
        appTitle.setStyle("-fx-letter-spacing: 2;");
        VBox.setMargin(appTitle, new Insets(0, 0, 28, 0));

        // ── Welcome text ──────────────────────────────────────────────────────
        Label welcome = new Label("Bienvenue");
        welcome.setFont(Font.font("Georgia", FontWeight.BOLD, 30));
        welcome.setTextFill(Color.web(TEXT_DARK));

        Label sub = new Label("Connectez-vous à votre espace boutique");
        sub.setFont(Font.font("Georgia", FontPosture.ITALIC, 13));
        sub.setTextFill(Color.web(TEXT_MID));
        VBox.setMargin(sub, new Insets(4, 0, 32, 0));

        // ── Form card ─────────────────────────────────────────────────────────
        VBox formCard = new VBox(0);
        formCard.setStyle(
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-background-radius: 20;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-width: 1;"
        );
        formCard.setPadding(new Insets(32, 32, 32, 32));
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.web("#C9B8E8", 0.55));
        shadow.setRadius(36);
        shadow.setOffsetY(12);
        shadow.setSpread(0.04);
        formCard.setEffect(shadow);
        formCard.setMaxWidth(420);

        // username
        Label userLabel = fieldLabel("Identifiant");
        final TextField userField = buildTextField("Votre identifiant", false);
        VBox.setMargin(userLabel, new Insets(0, 0, 6, 0));
        VBox.setMargin(userField, new Insets(0, 0, 18, 0));

        // password
        Label passLabel = fieldLabel("Mot de passe");
        final PasswordField passField = buildPasswordField("Votre mot de passe");
        VBox.setMargin(passLabel, new Insets(0, 0, 6, 0));

        // espace entre passField et errorMsg (remplace l'espace que forgotRow occupait)
        VBox.setMargin(passField, new Insets(0, 0, 22, 0));

        // error
        final Label errorMsg = new Label("  Identifiant ou mot de passe incorrect.");
        errorMsg.setFont(Font.font("Georgia", FontPosture.ITALIC, 11));
        errorMsg.setTextFill(Color.web(ERROR_RED));
        errorMsg.setVisible(false);
        errorMsg.setManaged(false);
        VBox.setMargin(errorMsg, new Insets(0, 0, 12, 0));

        // login button
        final Button loginBtn = buildLoginButton();

        formCard.getChildren().addAll(
                userLabel, userField,
                passLabel, passField,
                errorMsg,
                loginBtn
        );

        // ── Remember me + divider ─────────────────────────────────────────────
        HBox rememberRow = new HBox(8);
        rememberRow.setAlignment(Pos.CENTER);
        VBox.setMargin(rememberRow, new Insets(18, 0, 0, 0));
        CheckBox remember = new CheckBox("Se souvenir de moi");
        remember.setFont(Font.font("Georgia", 11));
        remember.setTextFill(Color.web(TEXT_MID));
        remember.setStyle(
                "-fx-text-fill: " + TEXT_MID + ";" +
                        "-fx-mark-color: " + DEEP_LAVENDER + ";"
        );
        rememberRow.getChildren().add(remember);

        // ── Footer ────────────────────────────────────────────────────────────
        Label footerLabel = new Label("Gestion de Magasin © 2026");
        footerLabel.setFont(Font.font("Georgia", FontPosture.ITALIC, 10));
        footerLabel.setTextFill(Color.web(TEXT_LIGHT));
        VBox.setMargin(footerLabel, new Insets(28, 0, 0, 0));

        // ── Entrance animation ────────────────────────────────────────────────
        formCard.setOpacity(0);
        formCard.setTranslateY(20);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(600), formCard);
        fadeIn.setFromValue(0); fadeIn.setToValue(1);
        TranslateTransition slideUp = new TranslateTransition(Duration.millis(600), formCard);
        slideUp.setFromY(20); slideUp.setToY(0);
        slideUp.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(fadeIn, slideUp).play();

        // ── Button action ─────────────────────────────────────────────────────
        loginBtn.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                String user = userField.getText().trim();
                String pass = passField.getText().trim();

                // Validation champs vides
                if (user.isEmpty() && pass.isEmpty()) {
                    errorMsg.setText("  Veuillez saisir votre identifiant et votre mot de passe.");
                    errorMsg.setVisible(true);
                    errorMsg.setManaged(true);
                    return;
                }
                if (user.isEmpty()) {
                    errorMsg.setText("  Veuillez saisir votre identifiant.");
                    errorMsg.setVisible(true);
                    errorMsg.setManaged(true);
                    return;
                }
                if (pass.isEmpty()) {
                    errorMsg.setText("  Veuillez saisir votre mot de passe.");
                    errorMsg.setVisible(true);
                    errorMsg.setManaged(true);
                    return;
                }

                if (user.equals("admin") && pass.equals("admin123")) {
                    flashLoginSuccess(loginBtn);
                    errorMsg.setVisible(false);
                    errorMsg.setManaged(false);
                } else {
                    errorMsg.setText("  Identifiant ou mot de passe incorrect.");
                    errorMsg.setVisible(true);
                    errorMsg.setManaged(true);
                    shakeNode(formCard);
                }
            }
        });

        addFocusStyle(userField);
        addFocusStyle(passField);

        // ── Focus automatique sur "Identifiant" à l'ouverture ─────────────────
        userField.sceneProperty().addListener(
                new ChangeListener<javafx.scene.Scene>() {
                    public void changed(
                            ObservableValue<? extends javafx.scene.Scene> obs,
                            javafx.scene.Scene o, javafx.scene.Scene n) {
                        if (n != null) {
                            javafx.application.Platform.runLater(new Runnable() {
                                public void run() { userField.requestFocus(); }
                            });
                        }
                    }
                }
        );

        // ── Entrée dans "Identifiant" → focus sur "Mot de passe" ──────────────
        userField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { passField.requestFocus(); }
        });

        // ── Entrée dans "Mot de passe" → déclenche la connexion ───────────────
        passField.setOnAction(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { loginBtn.fire(); }
        });

        panel.getChildren().addAll(
                logo, appTitle,
                welcome, sub,
                formCard,
                rememberRow,
                footerLabel
        );
        return panel;
    }

    private StackPane buildLogoMark() {
        // outer ring
        Circle ring = new Circle(28);
        ring.setFill(Color.web(SOFT_PINK, 0.6));
        ring.setStroke(Color.web(BLUSH_PINK, 0.8));
        ring.setStrokeWidth(1.5);

        // inner monogram "S"
        Label mono = new Label("S");
        mono.setFont(Font.font("Georgia", FontWeight.BOLD, 22));
        mono.setTextFill(Color.web(DEEP_LAVENDER));

        StackPane mark = new StackPane(ring, mono);
        mark.setMaxSize(56, 56);

        DropShadow glow = new DropShadow();
        glow.setColor(Color.web(BLUSH_PINK, 0.5));
        glow.setRadius(12);
        mark.setEffect(glow);
        return mark;
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Georgia", FontWeight.BOLD, 11));
        l.setTextFill(Color.web(TEXT_MID));
        return l;
    }

    private TextField buildTextField(String prompt, boolean isPassword) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        applyFieldStyle(f);
        return f;
    }

    private PasswordField buildPasswordField(String prompt) {
        PasswordField f = new PasswordField();
        f.setPromptText(prompt);
        applyFieldStyle(f);
        return f;
    }

    private void applyFieldStyle(final TextInputControl f) {
        f.setPrefHeight(50);
        f.setMaxWidth(Double.MAX_VALUE);
        final String idle =
                "-fx-background-color: " + FIELD_BG + ";" +
                        "-fx-text-fill: " + TEXT_DARK + ";" +
                        "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + FIELD_BORDER + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-border-width: 1.2;" +
                        "-fx-font-size: 14;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-padding: 0 14 0 14;";
        final String hovered =
                "-fx-background-color: " + WHITE + ";" +
                        "-fx-text-fill: " + TEXT_DARK + ";" +
                        "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                        "-fx-background-radius: 12;" +
                        "-fx-border-color: " + BLUSH_PINK + ";" +
                        "-fx-border-radius: 12;" +
                        "-fx-border-width: 1.4;" +
                        "-fx-font-size: 14;" +
                        "-fx-font-family: Georgia;" +
                        "-fx-padding: 0 14 0 14;" +
                        "-fx-effect: dropshadow(gaussian, rgba(242,167,195,0.25), 8, 0.1, 0, 3);";
        f.setStyle(idle);
        f.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                if (!f.isFocused()) f.setStyle(hovered);
            }
        });
        f.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) {
                if (!f.isFocused()) f.setStyle(idle);
            }
        });
    }

    private void addFocusStyle(final TextInputControl f) {
        f.focusedProperty().addListener(new ChangeListener<Boolean>() {
            public void changed(ObservableValue<? extends Boolean> obs, Boolean old, Boolean focused) {
                String base =
                        "-fx-background-color: " + FIELD_BG + ";" +
                                "-fx-text-fill: " + TEXT_DARK + ";" +
                                "-fx-prompt-text-fill: " + TEXT_LIGHT + ";" +
                                "-fx-background-radius: 12;" +
                                "-fx-border-radius: 12;" +
                                "-fx-border-width: 1.5;" +
                                "-fx-font-size: 14;" +
                                "-fx-padding: 0 14 0 14;";
                f.setStyle(focused
                        ? base + "-fx-border-color: " + BLUSH_PINK + ";"
                        : base + "-fx-border-color: " + FIELD_BORDER + ";");
            }
        });
    }

    private Button buildLoginButton() {
        final Button b = new Button("Se connecter");
        b.setPrefWidth(Double.MAX_VALUE);
        b.setPrefHeight(52);
        b.setFont(Font.font("Georgia", FontWeight.BOLD, 15));
        b.setCursor(Cursor.HAND);

        final String normal =
                "-fx-background-color: linear-gradient(to right, " + BLUSH_PINK + ", " + LAVENDER + ");" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 23;" +
                        "-fx-border-radius: 23;" +
                        "-fx-effect: dropshadow(gaussian, rgba(194,139,190,0.40), 14, 0.2, 0, 5);";
        final String hover =
                "-fx-background-color: linear-gradient(to right, #F09AB8, #B8A4D8);" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 23;" +
                        "-fx-border-radius: 23;" +
                        "-fx-effect: dropshadow(gaussian, rgba(194,139,190,0.60), 18, 0.25, 0, 6);";

        b.setStyle(normal);
        b.setOnMouseEntered(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(hover); }
        });
        b.setOnMouseExited(new EventHandler<MouseEvent>() {
            public void handle(MouseEvent e) { b.setStyle(normal); }
        });
        return b;
    }

    private void shakeNode(final javafx.scene.Node node) {
        TranslateTransition shake = new TranslateTransition(Duration.millis(55), node);
        shake.setFromX(0); shake.setByX(10);
        shake.setCycleCount(6); shake.setAutoReverse(true);
        shake.setOnFinished(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) { node.setTranslateX(0); }
        });
        shake.play();
    }

    private void flashLoginSuccess(final Button btn) {
        btn.setText("Connexion réussie...");
        btn.setStyle(
                "-fx-background-color: linear-gradient(to right, #A8D8A8, #78C8A0);" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 23;" +
                        "-fx-border-radius: 23;"
        );
        btn.setDisable(true);

        // Après le flash, ouvrir DashboardView dans le même Stage
        PauseTransition pause = new PauseTransition(Duration.seconds(1.2));
        pause.setOnFinished(new EventHandler<ActionEvent>() {
            public void handle(ActionEvent e) {
                javafx.stage.Stage stage =
                        (javafx.stage.Stage) btn.getScene().getWindow();
                DashboardView dashboard = new DashboardView();
                javafx.scene.Scene dashScene =
                        new javafx.scene.Scene(dashboard, 1150, 700);
                stage.setScene(dashScene);
                stage.setResizable(true);
                stage.setTitle("StoreOS — Tableau de Bord");
            }
        });
        pause.play();
    }
}