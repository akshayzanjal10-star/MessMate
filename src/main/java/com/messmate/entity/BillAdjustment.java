package com.messmate.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Stores an owner's manual edit of a bill (lunch/dinner/attendance/amount)
// for one customer, for one bill month. When present, this overrides the
// auto-calculated totals from Attendance for that customer + month, so the
// edited values stick everywhere (view, PDF, WhatsApp) until edited again.
@Entity
@Table(name = "bill_adjustments")
public class BillAdjustment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerName;

    private String messName;

    // Format: YearMonth.toString() e.g. "2026-07" — same format used by Payment.billMonth
    private String billMonth;

    private Integer lunchCount;

    private Integer dinnerCount;

    private Integer totalAttendance;

    private Double amount;

    private LocalDateTime updatedAt;

    public BillAdjustment() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getMessName() {
        return messName;
    }

    public void setMessName(String messName) {
        this.messName = messName;
    }

    public String getBillMonth() {
        return billMonth;
    }

    public void setBillMonth(String billMonth) {
        this.billMonth = billMonth;
    }

    public Integer getLunchCount() {
        return lunchCount;
    }

    public void setLunchCount(Integer lunchCount) {
        this.lunchCount = lunchCount;
    }

    public Integer getDinnerCount() {
        return dinnerCount;
    }

    public void setDinnerCount(Integer dinnerCount) {
        this.dinnerCount = dinnerCount;
    }

    public Integer getTotalAttendance() {
        return totalAttendance;
    }

    public void setTotalAttendance(Integer totalAttendance) {
        this.totalAttendance = totalAttendance;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
