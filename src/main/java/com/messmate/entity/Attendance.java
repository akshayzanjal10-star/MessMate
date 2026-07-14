package com.messmate.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "attendance")
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerName;

    private String messName;

    private String monthName;

    private String attendanceDate;   // format: dd-MM-yyyy (auto from controller)

    private Integer dayNumber;       // 1 to 31

    private String lunchTiffin;

    private String dinnerTiffin;

    private String lunchAttendance;  // Present / Absent

    private String dinnerAttendance; // Present / Absent

    private Integer lunchCount;      // 0 or 1

    private Integer dinnerCount;     // 0 or 1

    private Integer totalAttendance; // 0,1,2

    private Double amount;           // calculated from mess price

    public Attendance() {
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

    public String getMonthName() {
        return monthName;
    }

    public void setMonthName(String monthName) {
        this.monthName = monthName;
    }

    public String getAttendanceDate() {
        return attendanceDate;
    }

    public void setAttendanceDate(String attendanceDate) {
        this.attendanceDate = attendanceDate;
    }

    public Integer getDayNumber() {
        return dayNumber;
    }

    public void setDayNumber(Integer dayNumber) {
        this.dayNumber = dayNumber;
    }

    public String getLunchTiffin() {
        return lunchTiffin;
    }

    public void setLunchTiffin(String lunchTiffin) {
        this.lunchTiffin = lunchTiffin;
    }

    public String getDinnerTiffin() {
        return dinnerTiffin;
    }

    public void setDinnerTiffin(String dinnerTiffin) {
        this.dinnerTiffin = dinnerTiffin;
    }

    public String getLunchAttendance() {
        return lunchAttendance;
    }

    public void setLunchAttendance(String lunchAttendance) {
        this.lunchAttendance = lunchAttendance;
    }

    public String getDinnerAttendance() {
        return dinnerAttendance;
    }

    public void setDinnerAttendance(String dinnerAttendance) {
        this.dinnerAttendance = dinnerAttendance;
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
}