package com.messmate.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.messmate.entity.Attendance;

@Repository
public interface AttendanceRepository
        extends JpaRepository<Attendance, Long> {

    // Customer ke naam se sabhi records
    List<Attendance> findByCustomerName(String customerName);

    // Customer + Month ke records
    List<Attendance> findByCustomerNameAndMonthName(
            String customerName,
            String monthName);

    // Same day record find karne ke liye
    Optional<Attendance>
    findByCustomerNameAndDayNumberAndMonthName(
            String customerName,
            Integer dayNumber,
            String monthName);

    // Duplicate check (abhi rakh sakte ho)
    boolean existsByCustomerNameAndDayNumberAndMonthName(
            String customerName,
            Integer dayNumber,
            String monthName);

    // Monthly total lunch count
    @Query(
        "SELECT COALESCE(SUM(a.lunchCount),0) " +
        "FROM Attendance a " +
        "WHERE a.customerName=:name " +
        "AND a.monthName=:month"
    )
    Integer sumLunchCountByCustomerAndMonth(
            @Param("name") String name,
            @Param("month") String month);

    // Monthly total dinner count
    @Query(
        "SELECT COALESCE(SUM(a.dinnerCount),0) " +
        "FROM Attendance a " +
        "WHERE a.customerName=:name " +
        "AND a.monthName=:month"
    )
    Integer sumDinnerCountByCustomerAndMonth(
            @Param("name") String name,
            @Param("month") String month);

    // Monthly total amount
    @Query(
        "SELECT COALESCE(SUM(a.amount),0) " +
        "FROM Attendance a " +
        "WHERE a.customerName=:name " +
        "AND a.monthName=:month"
    )
    Double sumAmountByCustomerAndMonth(
            @Param("name") String name,
            @Param("month") String month);
    
    @Query(
    		"SELECT COUNT(a) " +
    		"FROM Attendance a " +
    		"WHERE a.messName=:messName"
    		)
    		Long countAttendanceByMess(
    		        @Param("messName") String messName);
}