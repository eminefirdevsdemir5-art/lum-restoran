package com.lume.common.dto;

import com.lume.common.enums.DomainEnums.TableShape;
import com.lume.common.enums.TableStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class TableDtos {
    private TableDtos() {}

    public record SectionDto(Long id, String code, String name, String description, int displayOrder, long totalTables, long availableTables, long occupiedTables) {}

    public record TableDto(
            Long id,
            Long sectionId,
            String sectionCode,
            String sectionName,
            String tableCode,
            int tableNumber,
            int capacity,
            TableStatus status,
            TableShape shape,
            double posX,
            double posY,
            double width,
            double height,
            Long assignedWaiterId,
            String assignedWaiterName,
            Long mergedParentTableId,
            String qrCodeKey,
            Long activeSessionId,
            Integer currentGuestCount,
            LocalDateTime openedAt,
            Long occupiedMinutes,
            int activeOrderCount,
            BigDecimal currentBillTotal,
            String activeReservationInfo,
            boolean active
    ) {}

    public record TableOpenRequest(Integer guestCount, Long customerId, Long waiterId, String notes) {}

    public record TableCreateRequest(
            Long sectionId,
            String tableCode,
            int tableNumber,
            int capacity,
            TableShape shape,
            double posX,
            double posY,
            double width,
            double height
    ) {}

    public record TableLayoutUpdateRequest(
            double posX,
            double posY,
            Double width,
            Double height,
            Integer capacity,
            TableShape shape
    ) {}

    public record TableTransferRequest(Long targetTableId) {}

    public record TableMergeRequest(List<Long> childTableIds) {}

    public record QrInfoDto(
            Long tableId,
            String tableCode,
            String sectionName,
            String qrCodeKey,
            String mobileMenuUrl,
            String activeSessionToken,
            String qrPngBase64
    ) {}
}
