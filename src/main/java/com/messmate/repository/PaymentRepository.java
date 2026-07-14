package com.messmate.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.messmate.entity.Payment;

public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    // Customer ke saare payments
    List<Payment> findByCustomerName(String customerName);

    // Month-wise ek hi payment check karo (duplicate avoid)
    Optional<Payment> findByCustomerNameAndBillMonth(
            String customerName, String billMonth);

    // Mess ke saare payments (owner ke liye)
    List<Payment> findByMessName(String messName);
    
    // Money actually collected — only PAID bills count, never bills that
    // have merely been sent (Pending) or are still in draft.
    @Query(
    		"SELECT COALESCE(SUM(p.amount),0) " +
    		"FROM Payment p " +
    		"WHERE p.messName=:messName AND p.paymentStatus='PAID'"
    		)
    		Double getTotalCollection(
    		        @Param("messName") String messName);

    		// True pending count for the current month only — bills that have
    		// been sent to the customer (billSent=true) but not yet paid.
    		// Draft bills (not sent yet) never count here.
    		@Query(
    		"SELECT COUNT(p) " +
    		"FROM Payment p " +
    		"WHERE p.messName=:messName AND p.billMonth=:billMonth AND p.paymentStatus <> 'PAID'"
    		)
    		Long getPendingPaymentsCount(
    		        @Param("messName") String messName,
    		        @Param("billMonth") String billMonth);
}