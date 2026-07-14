package com.messmate.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.messmate.entity.BillAdjustment;

@Repository
public interface BillAdjustmentRepository extends JpaRepository<BillAdjustment, Long> {

    // Ek hi customer + mess + month ka ek hi saved edit hota hai
    Optional<BillAdjustment> findByCustomerNameAndMessNameAndBillMonth(
            String customerName, String messName, String billMonth);
}
