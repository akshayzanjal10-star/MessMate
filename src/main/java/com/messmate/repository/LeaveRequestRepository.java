package com.messmate.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.messmate.entity.LeaveRequest;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByMessName(String messName);

    List<LeaveRequest> findByMessNameAndStatus(String messName, String status);

    Optional<LeaveRequest> findByCustomerNameAndStatusNot(String customerName, String status);

    Optional<LeaveRequest> findByCustomerNameAndStatus(String customerName, String status);
}
