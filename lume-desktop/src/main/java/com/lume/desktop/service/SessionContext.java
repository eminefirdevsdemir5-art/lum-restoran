package com.lume.desktop.service;

import com.lume.common.dto.AuthDtos.AuthResponse;
import com.lume.common.dto.MenuDtos.ComboMenuDto;
import com.lume.common.dto.MenuDtos.ProductDto;
import com.lume.common.dto.MenuDtos.ProductExtraDto;
import com.lume.common.dto.MenuDtos.ProductOptionDto;
import com.lume.common.dto.TableDtos.TableDto;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Her JavaFX penceresi için izole oturum bağlamı.
 * Sunum modunda 4 farklı kullanıcı rolünün aynı anda bağımsız oturumlarla çalışmasını sağlar.
 */
public class SessionContext {

    public static class CartLine {
        private final ProductDto product;
        private final ComboMenuDto combo;
        private int quantity;
        private final ProductOptionDto selectedOption;
        private final List<ProductExtraDto> selectedExtras;
        private final String note;

        public CartLine(ProductDto product, ComboMenuDto combo, int quantity,
                        ProductOptionDto selectedOption, List<ProductExtraDto> selectedExtras, String note) {
            this.product = product;
            this.combo = combo;
            this.quantity = Math.max(1, quantity);
            this.selectedOption = selectedOption;
            this.selectedExtras = selectedExtras == null ? new ArrayList<>() : new ArrayList<>(selectedExtras);
            this.note = note;
        }

        public ProductDto getProduct() { return product; }
        public ComboMenuDto getCombo() { return combo; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = Math.max(1, quantity); }
        public ProductOptionDto getSelectedOption() { return selectedOption; }
        public List<ProductExtraDto> getSelectedExtras() { return selectedExtras; }
        public String getNote() { return note; }

        public String getDisplayName() {
            return product != null ? product.name() : (combo != null ? combo.name() + " (Özel Menü)" : "-");
        }

        public String getImagePath() {
            return product != null ? product.primaryImagePath() : (combo != null ? combo.imagePath() : null);
        }

        public BigDecimal getUnitTotal() {
            BigDecimal base = product != null ? product.price() : combo.price();
            if (selectedOption != null && selectedOption.additionalPrice() != null) {
                base = base.add(selectedOption.additionalPrice());
            }
            for (ProductExtraDto e : selectedExtras) {
                base = base.add(e.price());
            }
            return base;
        }

        public BigDecimal getLineTotal() {
            return getUnitTotal().multiply(BigDecimal.valueOf(quantity));
        }
    }

    private final ApiClient apiClient;
    private AuthResponse auth;
    private RealtimeClient realtimeClient;
    private TableDto selectedTable;
    private final ObservableList<CartLine> cart = FXCollections.observableArrayList();
    private boolean darkTheme = false;

    public SessionContext(String apiBaseUrl) {
        this.apiClient = new ApiClient(apiBaseUrl);
    }

    public void login(AuthResponse response) {
        this.auth = response;
        this.apiClient.setJwtToken(response.token());
        if (this.realtimeClient != null) {
            this.realtimeClient.disconnect();
        }
        this.realtimeClient = new RealtimeClient(apiClient.getBaseUrl(), response.token());
        this.realtimeClient.connect();
    }

    public void logout() {
        if (this.realtimeClient != null) {
            this.realtimeClient.disconnect();
            this.realtimeClient = null;
        }
        this.auth = null;
        this.apiClient.setJwtToken(null);
        this.cart.clear();
        this.selectedTable = null;
    }

    public ApiClient getApiClient() { return apiClient; }
    public AuthResponse getAuth() { return auth; }
    public RealtimeClient getRealtimeClient() { return realtimeClient; }
    public TableDto getSelectedTable() { return selectedTable; }
    public void setSelectedTable(TableDto selectedTable) { this.selectedTable = selectedTable; }
    public ObservableList<CartLine> getCart() { return cart; }
    public boolean isDarkTheme() { return darkTheme; }
    public void setDarkTheme(boolean darkTheme) { this.darkTheme = darkTheme; }

    public BigDecimal getCartSubtotal() {
        return cart.stream().map(CartLine::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
