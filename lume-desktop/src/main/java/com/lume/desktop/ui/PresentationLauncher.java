package com.lume.desktop.ui;

import com.fasterxml.jackson.core.type.TypeReference;
import com.lume.common.dto.ApiResponse;
import com.lume.common.dto.AuthDtos.AuthResponse;
import com.lume.common.dto.AuthDtos.LoginRequest;
import com.lume.common.enums.RoleName;
import com.lume.desktop.service.SessionContext;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Derse Özel Sunum Modu:
 * Tek Windows bilgisayarda 4 ayrı rolü (Yönetici, Garson, Mutfak, Müşteri)
 * bağımsız JWT oturumlarıyla ve canlı WebSocket senkronizasyonuyla 4 ayrı pencerede açar.
 */
public final class PresentationLauncher {

    private static final Map<RoleName, Stage> ACTIVE_WINDOWS = new EnumMap<>(RoleName.class);

    private PresentationLauncher() {}

    public static void focusWindow(RoleName role) {
        Stage st = ACTIVE_WINDOWS.get(role);
        if (st != null && st.isShowing()) {
            st.setIconified(false);
            st.toFront();
            st.requestFocus();
        }
    }

    public static void launchFourWindows(String apiBaseUrl, boolean darkTheme, Runnable onDone, Consumer<Throwable> onError) {
        record RoleCred(RoleName role, String user, String pass) {}
        RoleCred[] creds = {
                new RoleCred(RoleName.CUSTOMER, "musteri1", "LumeCustomer2026!"),
                new RoleCred(RoleName.KITCHEN, "mutfak1", "LumeKitchen2026!"),
                new RoleCred(RoleName.WAITER, "garson1", "LumeWaiter2026!"),
                new RoleCred(RoleName.ADMIN, "admin", "LumeAdmin2026!")
        };

        UiHelper.runAsync(() -> {
            Map<RoleName, SessionContext> sessions = new EnumMap<>(RoleName.class);
            for (RoleCred rc : creds) {
                SessionContext sc = new SessionContext(apiBaseUrl);
                sc.setDarkTheme(darkTheme);
                AuthResponse auth = sc.getApiClient().post("/api/v1/auth/login",
                        new LoginRequest(rc.user(), rc.pass()),
                        new TypeReference<ApiResponse<AuthResponse>>() {});
                sc.login(auth);
                sessions.put(rc.role(), sc);
            }
            return sessions;
        }, sessions -> {
            Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
            double halfW = Math.max(660, bounds.getWidth() / 2.0);
            double halfH = Math.max(380, bounds.getHeight() / 2.0);

            double[][] positions = {
                    {bounds.getMinX(), bounds.getMinY()},                 // Müşteri (Sol Üst)
                    {bounds.getMinX() + halfW, bounds.getMinY()},         // Mutfak (Sağ Üst)
                    {bounds.getMinX(), bounds.getMinY() + halfH},         // Garson (Sol Alt)
                    {bounds.getMinX() + halfW, bounds.getMinY() + halfH}  // Yönetici (Sağ Alt)
            };

            RoleName[] order = {RoleName.CUSTOMER, RoleName.KITCHEN, RoleName.WAITER, RoleName.ADMIN};
            ACTIVE_WINDOWS.clear();
            for (int i = 0; i < order.length; i++) {
                RoleName r = order[i];
                Stage st = StageRouter.openPanelForRole(sessions.get(r), true);
                st.setMinWidth(640);
                st.setMinHeight(360);
                st.setX(positions[i][0]);
                st.setY(positions[i][1]);
                st.setWidth(halfW);
                st.setHeight(halfH);
                ACTIVE_WINDOWS.put(r, st);
            }
            if (onDone != null) onDone.run();
        }, onError);
    }
}
