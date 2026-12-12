package com.lume.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lume.common.dto.AuthDtos.*;
import com.lume.common.dto.OrderDtos.*;
import com.lume.common.dto.OperationsDtos.*;
import com.lume.common.enums.DomainEnums.*;
import com.lume.common.enums.OrderStatus;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "demo"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class LumeBackendIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String loginAs(String user, String pw) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(user, pw))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    @Order(1)
    void shouldLoad53Products6Combos30TablesAnd11Categories() throws Exception {
        String token = loginAs("admin", "LumeAdmin2026!");

        JsonNode cats = objectMapper.readTree(mockMvc.perform(get("/api/v1/menu/categories")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        assertThat(cats.size()).isEqualTo(11);

        JsonNode products = objectMapper.readTree(mockMvc.perform(get("/api/v1/menu/products")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        assertThat(products.size()).isEqualTo(53);

        JsonNode combos = objectMapper.readTree(mockMvc.perform(get("/api/v1/menu/combos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        assertThat(combos.size()).isEqualTo(6);

        JsonNode tables = objectMapper.readTree(mockMvc.perform(get("/api/v1/tables")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        assertThat(tables.size()).isEqualTo(30);
    }

    @Test
    @Order(2)
    void shouldRegisterCustomerAndEnforceRoleBasedAccessControl() throws Exception {
        RegisterRequest reg = new RegisterRequest("Ayşe", "Deniz", "ayse.test@lume.demo",
                "+90 555 000 11 22", "aysedeniz", "GucluSifre123!", "GucluSifre123!", LocalDate.of(1997, 4, 12));
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isOk())
                .andReturn();
        String custToken = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .path("data").path("token").asText();
        assertThat(custToken).isNotBlank();

        // Müşteri yönetici analitiğine ve maaş bilgilerine erişemez (403)
        mockMvc.perform(get("/api/v1/admin/analytics").header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/employees").header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(3)
    void shouldExecuteFullOrderKitchenStockPaymentLoyaltyAndReviewFlow() throws Exception {
        String custToken = loginAs("musteri1", "LumeCustomer2026!");
        String kitchenToken = loginAs("mutfak1", "LumeKitchen2026!");
        String waiterToken = loginAs("garson1", "LumeWaiter2026!");
        String adminToken = loginAs("admin", "LumeAdmin2026!");

        // Lumé Signature Burger ürününü bul (390 TL + Ekstra cheddar 35 TL = 425 TL)
        JsonNode products = objectMapper.readTree(mockMvc.perform(get("/api/v1/menu/products?q=Signature")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        JsonNode burger = products.get(0);
        long burgerId = burger.path("id").asLong();
        long cheddarId = burger.path("extras").get(0).path("id").asLong();
        long sideId = burger.path("options").get(0).path("id").asLong();

        // Bahçe masası bul
        JsonNode tables = objectMapper.readTree(mockMvc.perform(get("/api/v1/tables")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        long tableId = tables.get(13).path("id").asLong();

        // Sipariş oluştur
        CreateOrderRequest orderReq = new CreateOrderRequest(tableId, null, 0, "Sos ayrı gelsin",
                List.of(new CreateOrderItemRequest(burgerId, null, 1, sideId, List.of(cheddarId), "Soğansız")));
        JsonNode createdOrder = objectMapper.readTree(mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        long orderId = createdOrder.path("id").asLong();
        long orderItemId = createdOrder.path("items").get(0).path("id").asLong();
        assertThat(new BigDecimal(createdOrder.path("totalAmount").asText())).isEqualByComparingTo("425.00");

        // Mutfak onayı -> Stok düşer, ardından Hazırlanıyor -> Hazır -> Garson Teslim
        mockMvc.perform(put("/api/v1/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + kitchenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest(OrderStatus.CONFIRMED, 15, "Onaylandı"))))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + kitchenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest(OrderStatus.READY, null, "Hazır"))))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + waiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateOrderStatusRequest(OrderStatus.DELIVERED, null, "Teslim"))))
                .andExpect(status().isOk());

        // Ödeme kaydet + çift ödeme engeli doğrulaması
        PaymentRequest payReq = new PaymentRequest(orderId, "UNIQUE-IDEMP-001", PaymentMethod.CARD,
                SplitMode.FULL, 1, new BigDecimal("425.00"), BigDecimal.ZERO, 0, null, "Müşteri 1", "Test fişi");
        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + waiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isOk());

        // Aynı idempotencyKey ile ikinci ödeme 409 Conflict dönmeli
        mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + waiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isConflict());

        // Teslim edilen ürüne puan ver + ikinci kez puanlama engeli
        ProductReviewCreateRequest revReq = new ProductReviewCreateRequest(orderItemId, 5, "Mükemmel burger!", List.of());
        mockMvc.perform(post("/api/v1/reviews/products")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revReq)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/reviews/products")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revReq)))
                .andExpect(status().isConflict());

        // Yönetici 28 analiz ve PDF/Excel rapor üretimi
        JsonNode analytics = objectMapper.readTree(mockMvc.perform(get("/api/v1/admin/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        assertThat(analytics.path("monthEndExecutiveAnswers").size()).isEqualTo(8);

        byte[] pdfBytes = mockMvc.perform(get("/api/v1/reports/MONTHLY_SALES/pdf")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(500);

        byte[] xlsBytes = mockMvc.perform(get("/api/v1/reports/PRODUCT_SALES/excel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(xlsBytes.length).isGreaterThan(500);
    }

    @Test
    @Order(4)
    void shouldPreventConflictingAndPastReservationsAndServeQrMenu() throws Exception {
        String custToken = loginAs("musteri1", "LumeCustomer2026!");
        String adminToken = loginAs("admin", "LumeAdmin2026!");

        JsonNode tables = objectMapper.readTree(mockMvc.perform(get("/api/v1/tables")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("data");
        long tableId = tables.get(3).path("id").asLong();
        long sectionId = tables.get(3).path("sectionId").asLong();
        String qrKey = tables.get(3).path("qrCodeKey").asText();

        LocalDate future = LocalDate.now().plusDays(10);
        ReservationCreateRequest r1 = new ReservationCreateRequest(sectionId, tableId, future,
                LocalTime.of(19, 0), 2, "Yıl Dönümü", "Gül yaprakları");
        mockMvc.perform(post("/api/v1/reservations")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(r1)))
                .andExpect(status().isOk());

        // Çakışan saat engellenmeli
        ReservationCreateRequest conflict = new ReservationCreateRequest(sectionId, tableId, future,
                LocalTime.of(20, 0), 2, "Akşam", "");
        mockMvc.perform(post("/api/v1/reservations")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(conflict)))
                .andExpect(status().isBadRequest());

        // Geçmiş tarih engellenmeli
        ReservationCreateRequest past = new ReservationCreateRequest(sectionId, tableId, LocalDate.now().minusDays(2),
                LocalTime.of(19, 0), 2, "Geçmiş", "");
        mockMvc.perform(post("/api/v1/reservations")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(past)))
                .andExpect(status().isBadRequest());

        // QR kod PNG ve yardımcı mobil QR menü doğrulaması
        mockMvc.perform(get("/api/v1/tables/" + tableId + "/qr.png")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        mockMvc.perform(get("/qr/table/" + qrKey))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("LUMÉ RESTAURANT")));
    }
}
