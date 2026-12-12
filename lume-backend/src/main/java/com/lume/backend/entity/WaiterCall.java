package com.lume.backend.entity;

import com.lume.common.enums.DomainEnums.WaiterCallStatus;
import com.lume.common.enums.DomainEnums.WaiterCallType;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "waiter_calls")
public class WaiterCall extends BaseEntity {

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "table_id", nullable = false)
    private RestaurantTable table;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "table_session_id")
    private TableSession tableSession;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "waiter_id")
    private Employee waiter;

    @Enumerated(EnumType.STRING)
    @Column(name = "call_type", nullable = false, length = 32)
    private WaiterCallType callType = WaiterCallType.WAITER;

    @Column(length = 255)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private WaiterCallStatus status = WaiterCallStatus.PENDING;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    public RestaurantTable getTable() { return table; }
    public void setTable(RestaurantTable table) { this.table = table; }
    public TableSession getTableSession() { return tableSession; }
    public void setTableSession(TableSession tableSession) { this.tableSession = tableSession; }
    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }
    public Employee getWaiter() { return waiter; }
    public void setWaiter(Employee waiter) { this.waiter = waiter; }
    public WaiterCallType getCallType() { return callType; }
    public void setCallType(WaiterCallType callType) { this.callType = callType; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public WaiterCallStatus getStatus() { return status; }
    public void setStatus(WaiterCallStatus status) { this.status = status; }
    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
}
