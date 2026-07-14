package com.messmate.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.messmate.entity.Customer;

public interface CustomerRepository
extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmail(String email);
    Optional<Customer> findByFullName(String fullName);

    boolean existsByEmail(String email);
}
