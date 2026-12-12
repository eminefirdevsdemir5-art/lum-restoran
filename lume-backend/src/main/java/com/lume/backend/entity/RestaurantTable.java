package com.lume.backend.entity;

import com.lume.common.enums.DomainEnums.TableShape;
import com.lume.common.enums.TableStatus;
import jakarta.persistence.*;

@Entity
@Table(name = "restaurant_tables")
public class RestaurantTable extends BaseEntity {

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "section_id", nullable = false)
    private RestaurantSection section;

    @Column(name = "table_code", nullable = false, unique = true, length = 24)
    private String tableCode;

    @Column(name = "table_number", nullable = false)
    private int tableNumber;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TableStatus status = TableStatus.AVAILABLE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private TableShape shape = TableShape.ROUND;

    @Column(name = "pos_x", nullable = false)
    private double posX = 100.0;

    @Column(name = "pos_y", nullable = false)
    private double posY = 100.0;

    @Column(nullable = false)
    private double width = 92.0;

    @Column(nullable = false)
    private double height = 92.0;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assigned_waiter_id")
    private Employee assignedWaiter;

    @Column(name = "merged_parent_table_id")
    private Long mergedParentTableId;

    @Column(name = "qr_code_key", nullable = false, unique = true, length = 128)
    private String qrCodeKey;

    @Column(nullable = false)
    private boolean active = true;

    public RestaurantSection getSection() { return section; }
    public void setSection(RestaurantSection section) { this.section = section; }
    public String getTableCode() { return tableCode; }
    public void setTableCode(String tableCode) { this.tableCode = tableCode; }
    public int getTableNumber() { return tableNumber; }
    public void setTableNumber(int tableNumber) { this.tableNumber = tableNumber; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public TableStatus getStatus() { return status; }
    public void setStatus(TableStatus status) { this.status = status; }
    public TableShape getShape() { return shape; }
    public void setShape(TableShape shape) { this.shape = shape; }
    public double getPosX() { return posX; }
    public void setPosX(double posX) { this.posX = posX; }
    public double getPosY() { return posY; }
    public void setPosY(double posY) { this.posY = posY; }
    public double getWidth() { return width; }
    public void setWidth(double width) { this.width = width; }
    public double getHeight() { return height; }
    public void setHeight(double height) { this.height = height; }
    public Employee getAssignedWaiter() { return assignedWaiter; }
    public void setAssignedWaiter(Employee assignedWaiter) { this.assignedWaiter = assignedWaiter; }
    public Long getMergedParentTableId() { return mergedParentTableId; }
    public void setMergedParentTableId(Long mergedParentTableId) { this.mergedParentTableId = mergedParentTableId; }
    public String getQrCodeKey() { return qrCodeKey; }
    public void setQrCodeKey(String qrCodeKey) { this.qrCodeKey = qrCodeKey; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
