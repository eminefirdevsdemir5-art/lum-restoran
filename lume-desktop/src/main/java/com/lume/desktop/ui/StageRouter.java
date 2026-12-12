package com.lume.desktop.ui;

import com.lume.common.enums.RoleName;
import com.lume.desktop.controller.*;
import com.lume.desktop.service.SessionContext;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Rol bazlı pencere yönlendiricisi.
 */
public final class StageRouter {

    private StageRouter() {}

    public static Stage openLoginWindow(String apiBaseUrl, boolean demoMode) {
        try {
            FXMLLoader loader = new FXMLLoader(StageRouter.class.getResource("/fxml/login.fxml"));
            Parent root = loader.load();
            LoginController ctrl = loader.getController();

            Stage st = new Stage();
            st.setTitle("Lumé Restaurant – Giriş");
            UiHelper.applyAppIcon(st);
            Rectangle2D vb = Screen.getPrimary().getVisualBounds();
            double w = Math.min(1180, Math.max(900, vb.getWidth() - 40));
            double h = Math.min(740, Math.max(600, vb.getHeight() - 40));
            Scene sc = new Scene(root, w, h);
            ThemeManager.applyTheme(sc, false);
            st.setScene(sc);
            st.setMinWidth(Math.min(980, w));
            st.setMinHeight(Math.min(640, h));
            ctrl.init(st, apiBaseUrl, demoMode);
            st.centerOnScreen();
            st.show();
            return st;
        } catch (Exception ex) {
            throw new RuntimeException("Giriş ekranı açılamadı: " + ex.getMessage(), ex);
        }
    }

    public static Stage openPanelForRole(SessionContext session, boolean presentationMode) {
        try {
            FXMLLoader loader = new FXMLLoader(StageRouter.class.getResource("/fxml/panel_shell.fxml"));
            RoleName role = session.getAuth().role();
            AbstractPanelController controller = switch (role) {
                case ADMIN -> new AdminController();
                case WAITER -> new WaiterController();
                case KITCHEN -> new KitchenController();
                case CUSTOMER -> new CustomerController();
            };
            loader.setController(controller);
            Parent root = loader.load();

            Stage st = new Stage();
            st.setTitle("Lumé Restaurant – " + role.getTurkishLabel() + " Paneli (" + session.getAuth().fullName() + ")");
            UiHelper.applyAppIcon(st);
            Rectangle2D vb = Screen.getPrimary().getVisualBounds();
            double w = Math.min(1340, Math.max(900, vb.getWidth() - 40));
            double h = Math.min(820, Math.max(600, vb.getHeight() - 40));
            Scene sc = new Scene(root, w, h);
            ThemeManager.applyTheme(sc, session.isDarkTheme());
            st.setScene(sc);
            st.setMinWidth(Math.min(900, w));
            st.setMinHeight(Math.min(600, h));
            st.setOnCloseRequest(e -> session.logout());

            controller.initializePanel(st, session, presentationMode);
            if (!presentationMode) {
                st.centerOnScreen();
            }
            st.show();
            return st;
        } catch (Exception ex) {
            throw new RuntimeException("Panel açılamadı: " + ex.getMessage(), ex);
        }
    }
}
