package com.lume.desktop.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.AuthDtos.*;
import com.lume.desktop.service.ImageCache;
import com.lume.desktop.service.SessionContext;
import com.lume.desktop.ui.PresentationLauncher;
import com.lume.desktop.ui.StageRouter;
import com.lume.desktop.ui.ThemeManager;
import com.lume.desktop.ui.ToastManager;
import com.lume.desktop.ui.UiHelper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.prefs.Preferences;

/**
 * Split-screen lüks Giriş, Kayıt, Şifremi Unuttum ve Sunum Modu başlatma kontrolcüsü.
 */
public class LoginController {

    private static final Preferences PREFS = Preferences.userNodeForPackage(LoginController.class);

    @FXML private ImageView heroPhoto;
    @FXML private ImageView logoSmall;
    @FXML private TextField loginUserField;
    @FXML private PasswordField loginPassField;
    @FXML private TextField loginPassVisibleField;
    @FXML private ToggleButton showPassToggle;
    @FXML private CheckBox rememberMeCheck;
    @FXML private Label loginErrorLabel;
    @FXML private Button loginBtn;
    @FXML private Button themeToggleBtn;
    @FXML private Button presentationBtn;
    @FXML private VBox demoQuickBox;

    @FXML private TextField regFirstName;
    @FXML private TextField regLastName;
    @FXML private TextField regEmail;
    @FXML private TextField regPhone;
    @FXML private TextField regUsername;
    @FXML private PasswordField regPassword;
    @FXML private PasswordField regConfirmPassword;
    @FXML private Label regErrorLabel;
    @FXML private Button registerBtn;

    private Stage stage;
    private String apiBaseUrl;
    private boolean demoMode;
    private boolean darkTheme = false;

    public void init(Stage stage, String apiBaseUrl, boolean demoMode) {
        this.stage = stage;
        this.apiBaseUrl = apiBaseUrl;
        this.demoMode = demoMode;

        heroPhoto.setImage(ImageCache.loadResource("/images/brand/restaurant_hero.png", 640, 800));
        logoSmall.setImage(ImageCache.loadResource("/images/brand/lume_logo.png", 96, 96));

        loginPassVisibleField.textProperty().bindBidirectional(loginPassField.textProperty());

        String savedUser = PREFS.get("remembered_user", "");
        if (!savedUser.isBlank()) {
            loginUserField.setText(savedUser);
            rememberMeCheck.setSelected(true);
        }

        demoQuickBox.setVisible(demoMode);
        demoQuickBox.setManaged(demoMode);
        presentationBtn.setVisible(demoMode);
        presentationBtn.setManaged(demoMode);

        loginPassField.setOnAction(e -> onLogin());
    }

    @FXML
    private void onTogglePasswordVisibility() {
        boolean show = showPassToggle.isSelected();
        loginPassVisibleField.setVisible(show);
        loginPassVisibleField.setManaged(show);
        loginPassField.setVisible(!show);
        loginPassField.setManaged(!show);
    }

    @FXML
    private void onToggleTheme() {
        darkTheme = !darkTheme;
        ThemeManager.applyTheme(stage.getScene(), darkTheme);
        themeToggleBtn.setText(darkTheme ? "☀ Açık Tema" : "🌙 Koyu Tema");
    }

    @FXML
    private void onLogin() {
        performLogin(loginUserField.getText(), loginPassField.getText());
    }

    @FXML private void quickAdmin() { performLogin("admin", "LumeAdmin2026!"); }
    @FXML private void quickWaiter() { performLogin("garson1", "LumeWaiter2026!"); }
    @FXML private void quickKitchen() { performLogin("mutfak1", "LumeKitchen2026!"); }
    @FXML private void quickCustomer() { performLogin("musteri1", "LumeCustomer2026!"); }

    private void performLogin(String user, String pass) {
        hideError(loginErrorLabel);
        if (user == null || user.isBlank() || pass == null || pass.isBlank()) {
            showError(loginErrorLabel, "Lütfen kullanıcı adı/e-posta ve şifre alanlarını doldurun.");
            return;
        }
        loginBtn.setDisable(true);
        SessionContext session = new SessionContext(apiBaseUrl);
        session.setDarkTheme(darkTheme);

        UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/auth/login",
                        new LoginRequest(user.trim(), pass),
                        new TypeReference<ApiResponse<AuthResponse>>() {}),
                authResp -> {
                    loginBtn.setDisable(false);
                    if (rememberMeCheck.isSelected()) {
                        PREFS.put("remembered_user", user.trim());
                    } else {
                        PREFS.remove("remembered_user");
                    }
                    session.login(authResp);
                    StageRouter.openPanelForRole(session, false);
                    stage.close();
                },
                err -> {
                    loginBtn.setDisable(false);
                    showError(loginErrorLabel, UiHelper.cleanError(err));
                }
        );
    }

    @FXML
    private void onRegister() {
        hideError(regErrorLabel);
        if (regFirstName.getText().isBlank() || regLastName.getText().isBlank()
                || regEmail.getText().isBlank() || regUsername.getText().isBlank()
                || regPassword.getText().isBlank()) {
            showError(regErrorLabel, "Lütfen tüm zorunlu alanları doldurun.");
            return;
        }
        if (!regPassword.getText().equals(regConfirmPassword.getText())) {
            showError(regErrorLabel, "Şifreler eşleşmiyor.");
            return;
        }
        registerBtn.setDisable(true);
        SessionContext session = new SessionContext(apiBaseUrl);
        session.setDarkTheme(darkTheme);

        RegisterRequest req = new RegisterRequest(
                regFirstName.getText().trim(), regLastName.getText().trim(),
                regEmail.getText().trim(), regPhone.getText().trim(),
                regUsername.getText().trim(), regPassword.getText(), regConfirmPassword.getText(), null
        );
        UiHelper.runAsync(
                () -> session.getApiClient().post("/api/v1/auth/register", req,
                        new TypeReference<ApiResponse<AuthResponse>>() {}),
                authResp -> {
                    registerBtn.setDisable(false);
                    session.login(authResp);
                    StageRouter.openPanelForRole(session, false);
                    stage.close();
                },
                err -> {
                    registerBtn.setDisable(false);
                    showError(regErrorLabel, UiHelper.cleanError(err));
                }
        );
    }

    @FXML
    private void onForgotPassword() {
        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.setTitle("Şifremi Unuttum – Lumé Restaurant");
        UiHelper.applyAppIcon(dialog);

        VBox box = new VBox(12);
        box.setPadding(new Insets(22));
        Label info = new Label("E-posta servisi yapılandırılmadığında süreli şifre sıfırlama kodu DEMO modunda güvenle üretilir.");
        info.setWrapText(true);
        info.getStyleClass().add("subtitle-text");

        TextField userInput = new TextField();
        userInput.setPromptText("Kullanıcı adı veya e-posta");
        Label tokenDisplay = new Label();
        tokenDisplay.setWrapText(true);
        tokenDisplay.setStyle("-fx-font-weight: bold; -fx-text-fill: #34483D;");

        TextField tokenInput = new TextField();
        tokenInput.setPromptText("Sıfırlama kodu");
        PasswordField newPw = new PasswordField();
        newPw.setPromptText("Yeni şifre (en az 6 karakter)");
        PasswordField confirmPw = new PasswordField();
        confirmPw.setPromptText("Yeni şifre tekrarı");

        Button reqBtn = new Button("Sıfırlama Kodu Üret");
        reqBtn.getStyleClass().add("btn-gold");
        Button applyBtn = new Button("Şifremi Güncelle");
        applyBtn.getStyleClass().add("btn-emerald");

        SessionContext tmp = new SessionContext(apiBaseUrl);
        reqBtn.setOnAction(e -> UiHelper.runAsync(
                () -> tmp.getApiClient().post("/api/v1/auth/password-reset/request",
                        new PasswordResetRequestDto(userInput.getText()),
                        new TypeReference<ApiResponse<PasswordResetTokenResponse>>() {}),
                res -> {
                    tokenDisplay.setText(res.message() + (res.demoToken() != null ? "\nDEMO Kodu: " + res.demoToken() : ""));
                    if (res.demoToken() != null) tokenInput.setText(res.demoToken());
                },
                err -> tokenDisplay.setText("Hata: " + UiHelper.cleanError(err))
        ));

        applyBtn.setOnAction(e -> UiHelper.runAsyncVoid(
                () -> tmp.getApiClient().post("/api/v1/auth/password-reset/confirm",
                        new PasswordResetConfirmDto(tokenInput.getText(), newPw.getText(), confirmPw.getText()),
                        new TypeReference<ApiResponse<Void>>() {}),
                () -> {
                    ToastManager.show(stage, "Şifre Güncellendi", "Yeni şifrenizle giriş yapabilirsiniz.", ToastManager.ToastType.SUCCESS);
                    dialog.close();
                },
                err -> tokenDisplay.setText("Hata: " + UiHelper.cleanError(err))
        ));

        box.getChildren().addAll(new Label("Şifre Sıfırlama"), info, userInput, reqBtn, tokenDisplay,
                new Separator(), tokenInput, newPw, confirmPw, applyBtn);
        Scene sc = new Scene(box, 440, 420);
        ThemeManager.applyTheme(sc, darkTheme);
        dialog.setScene(sc);
        dialog.show();
    }

    @FXML
    private void onLaunchPresentationMode() {
        presentationBtn.setDisable(true);
        PresentationLauncher.launchFourWindows(apiBaseUrl, darkTheme, () -> {
            presentationBtn.setDisable(false);
            stage.close();
        }, err -> {
            presentationBtn.setDisable(false);
            showError(loginErrorLabel, "Sunum modu başlatılamadı: " + UiHelper.cleanError(err));
        });
    }

    private void showError(Label lbl, String msg) {
        lbl.setText(msg);
        lbl.setVisible(true);
        lbl.setManaged(true);
    }

    private void hideError(Label lbl) {
        lbl.setVisible(false);
        lbl.setManaged(false);
    }
}
