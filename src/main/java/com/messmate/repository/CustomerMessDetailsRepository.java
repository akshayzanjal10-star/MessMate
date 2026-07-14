package com.messmate.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.messmate.entity.CustomerMessDetails;
import java.util.Optional;

@Repository
public interface CustomerMessDetailsRepository
        extends JpaRepository<CustomerMessDetails, Long> {

    List<CustomerMessDetails> findAll();
   
    List<CustomerMessDetails> findByMessName(String messName);
    Optional<CustomerMessDetails> findByFullName(String fullName);

}