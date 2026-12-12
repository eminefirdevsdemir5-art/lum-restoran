package com.lume.desktop.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.OperationsDtos.NotificationDto;
import com.lume.common.dto.OperationsDtos.RealtimeEventDto;
import com.lume.common.enums.RoleName;
import com.lume.common.utility.TurkishFormatters;
import com.lume.desktop.service.ImageCache;
import com.lume.desktop.service.SessionContext;
import com.lume.desktop.service.SoundManager;
import com.lume.desktop.ui.*;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OOP Abstraction & Inheritance: 4 rol panelinin (Admin, Garson, Mutfak, Müşteri) ortak yaşam döngüsü,
 * açılır kapanır yan menü, tema değişimi, WebSocket bildirim dinleyicisi ve güvenli çıkış/hesap değiştirme mantığı.
 */
public abstract class AbstractPanelController {

    @FXML protected HBox topBar;
    @FXML protected Button toggleSidebarBtn;
    @FXML protected ImageView topLogo;
    @FXML protected Label roleSubtitleLabel;
    @FXML protected HBox presentationSwitchBar;
    @FXML protected Button themeBtn;
    @FXML protected Button notifBtn;
    @FXML protected Label userBadgeLabel;
    @FXML protected Button switchAccountBtn;
    @FXML protected Button logoutBtn;
    @FXML protected ScrollPane sidebarScroll;
    @FXML protected VBox sidebarBox;
    @FXML protected StackPane contentHost;

    protected Stage stage;
    protected SessionContext session;
    protected boolean presentationMode;
    private boolean sidebarExpanded = true;
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Map<String, Runnable> navActions = new LinkedHashMap<>();
    private String activeNavKey;

    public final void initializePanel(Stage stage, SessionContext session, boolean presentationMode) {
        this.stage = stage;
        this.session = session;
        this.presentationMode = presentationMode;

        topLogo.setImage(ImageCache.loadResource("/images/brand/lume_logo.png", 44, 44));
        roleSubtitleLabel.setText(session.getAuth().role().getTurkishLabel() + " Paneli  •  A Taste of Elegance");
        userBadgeLabel.setText(session.getAuth().fullName() + " (" + session.getAuth().role().getTurkishLabel() + ")");
        themeBtn.setText(session.isDarkTheme() ? "☀" : "🌙");

        toggleSidebarBtn.setOnAction(e -> toggleSidebar());
        themeBtn.setOnAction(e -> {
            session.setDarkTheme(!session.isDarkTheme());
            ThemeManager.applyTheme(stage.getScene(), session.isDarkTheme());
            themeBtn.setText(session.isDarkTheme() ? "☀" : "🌙");
        });
        notifBtn.setOnAction(e -> openNotificationCenter());
        switchAccountBtn.setOnAction(e -> {
            String url = session.getApiClient().getBaseUrl();
            boolean demo = session.getAuth().demoMode();
            session.logout();
            StageRouter.openLoginWindow(url, demo);
            stage.close();
        });
        logoutBtn.setOnAction(e -> {
            String url = session.getApiClient().getBaseUrl();
            boolean demo = session.getAuth().demoMode();
            session.logout();
            if (!presentationMode) {
                StageRouter.openLoginWindow(url, demo);
            }
            stage.close();
        });

        if (presentationMode) {
            buildPresentationSwitcher();
        }

        setupNavigation();
        if (session.getRealtimeClient() != null) {
            session.getRealtimeClient().addListener(this::handleRealtimeEvent);
        }
        onPanelReady();
    }

    private void buildPresentationSwitcher() {
        presentationSwitchBar.getChildren().clear();
        for (RoleName rn : new RoleName[]{RoleName.CUSTOMER, RoleName.KITCHEN, RoleName.WAITER, RoleName.ADMIN}) {
            Button b = new Button(rn.getTurkishLabel());
            b.getStyleClass().add(rn == session.getAuth().role() ? "btn-gold" : "btn-outline");
            if (rn != session.getAuth().role()) {
                b.setStyle("-fx-text-fill: #F5F0E6; -fx-border-color: #C5A46D; -fx-padding: 5 9 5 9; -fx-font-size: 11px;");
            } else {
                b.setStyle("-fx-padding: 5 9 5 9; -fx-font-size: 11px;");
            }
            b.setOnAction(e -> PresentationLauncher.focusWindow(rn));
            presentationSwitchBar.getChildren().add(b);
        }
    }

    private void toggleSidebar() {
        sidebarExpanded = !sidebarExpanded;
        sidebarScroll.setVisible(sidebarExpanded);
        sidebarScroll.setManaged(sidebarExpanded);
    }

    protected void addNavItem(String key, String label, Runnable action) {
        Button btn = new Button(label);
        btn.getStyleClass().add("nav-btn");
        btn.setOnAction(e -> selectNav(key));
        navButtons.put(key, btn);
        navActions.put(key, action);
        sidebarBox.getChildren().add(btn);
    }

    protected void selectNav(String key) {
        this.activeNavKey = key;
        for (var entry : navButtons.entrySet()) {
            entry.getValue().getStyleClass().removeAll("nav-btn", "nav-btn-active");
            entry.getValue().getStyleClass().add(entry.getKey().equals(key) ? "nav-btn-active" : "nav-btn");
        }
        Runnable act = navActions.get(key);
        if (act != null) act.run();
    }

    protected String getActiveNavKey() { return activeNavKey; }

    protected void setContent(Node node) {
        contentHost.getChildren().setAll(node);
        UiHelper.fadeIn(node);
    }

    protected void showLoading() {
        setContent(UiHelper.createSkeletonCards(3));
    }

    protected void toastSuccess(String title, String msg) {
        ToastManager.show(stage, title, msg, ToastManager.ToastType.SUCCESS);
    }

    protected void toastInfo(String title, String msg) {
        ToastManager.show(stage, title, msg, ToastManager.ToastType.INFO);
    }

    protected void toastError(String title, Throwable err) {
        ToastManager.show(stage, title, UiHelper.cleanError(err), ToastManager.ToastType.ERROR);
    }

    protected void toastErrorMsg(String title, String msg) {
        ToastManager.show(stage, title, msg, ToastManager.ToastType.ERROR);
    }

    protected void handleRealtimeEvent(RealtimeEventDto ev) {
        if ("ORDER_CREATED".equals(ev.eventType()) && session.getAuth().role() == RoleName.KITCHEN) {
            SoundManager.playNewOrder();
        } else if (("ORDER_READY".equals(ev.eventType()) || "WAITER_CALL".equals(ev.eventType()))
                && session.getAuth().role() == RoleName.WAITER) {
            SoundManager.playOrderReady();
        } else if ("STOCK_ALERT".equals(ev.eventType()) && session.getAuth().role() == RoleName.ADMIN) {
            SoundManager.playNotification();
        }
        toastInfo(ev.title() != null ? ev.title() : "Canlı Güncelleme", ev.message());
        onRealtimeUpdate(ev);
    }

    protected void openNotificationCenter() {
        Stage dlg = new Stage();
        dlg.initOwner(stage);
        dlg.initModality(Modality.NONE);
        dlg.setTitle("Bildirim Merkezi – Lumé Restaurant");
        UiHelper.applyAppIcon(dlg);

        VBox root = new VBox(12);
        root.setPadding(new Insets(18));
        HBox head = new HBox(10);
        head.setAlignment(Pos.CENTER_LEFT);
        Label t = new Label("🔔 Bildirim Merkezi");
        t.getStyleClass().add("section-title");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Button markAll = new Button("Tümünü Okundu İşaretle");
        markAll.getStyleClass().add("btn-outline");
        head.getChildren().addAll(t, sp, markAll);

        VBox listBox = new VBox(8);
        ScrollPane scroll = new ScrollPane(listBox);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        final Runnable[] loadRef = new Runnable[1];
        loadRef[0] = () -> UiHelper.runAsync(
                () -> session.getApiClient().get("/api/v1/notifications",
                        new TypeReference<ApiResponse<List<NotificationDto>>>() {}),
                notifs -> {
                    listBox.getChildren().clear();
                    if (notifs.isEmpty()) {
                        listBox.getChildren().add(new Label("Henüz bildiriminiz bulunmuyor."));
                    }
                    for (NotificationDto n : notifs) {
                        VBox card = new VBox(4);
                        card.getStyleClass().add("lume-card");
                        card.setPadding(new Insets(12));
                        if (!n.read()) {
                            card.setStyle("-fx-border-color: #C5A46D; -fx-border-width: 1.6;");
                        }
                        HBox row = new HBox(8);
                        Label title = new Label((n.read() ? "✓ " : "● ") + n.title());
                        title.setStyle("-fx-font-weight: bold;");
                        Region r = new Region();
                        HBox.setHgrow(r, Priority.ALWAYS);
                        Label dt = new Label(TurkishFormatters.formatDateTime(n.createdAt()));
                        dt.getStyleClass().add("subtitle-text");
                        row.getChildren().addAll(title, r, dt);
                        Label msg = new Label(n.message());
                        msg.setWrapText(true);
                        card.getChildren().addAll(row, msg);
                        if (!n.read()) {
                            Button rd = new Button("Okundu");
                            rd.getStyleClass().add("btn-outline");
                            rd.setOnAction(e -> UiHelper.runAsyncVoid(
                                    () -> session.getApiClient().put("/api/v1/notifications/" + n.id() + "/read", null,
                                            new TypeReference<ApiResponse<Void>>() {}),
                                    () -> loadRef[0].run(),
                                    err -> toastError("Hata", err)
                            ));
                            card.getChildren().add(rd);
                        }
                        listBox.getChildren().add(card);
                    }
                },
                err -> toastError("Bildirimler Yüklenemedi", err)
        );

        markAll.setOnAction(e -> UiHelper.runAsyncVoid(
                () -> session.getApiClient().put("/api/v1/notifications/read-all", null,
                        new TypeReference<ApiResponse<Void>>() {}),
                () -> loadRef[0].run(),
                err -> toastError("Hata", err)
        ));

        loadRef[0].run();
        root.getChildren().addAll(head, scroll);
        Scene sc = new Scene(root, 560, 540);
        ThemeManager.applyTheme(sc, session.isDarkTheme());
        dlg.setScene(sc);
        dlg.show();
    }

    protected abstract void setupNavigation();
    protected abstract void onPanelReady();
    protected abstract void onRealtimeUpdate(RealtimeEventDto event);
}
