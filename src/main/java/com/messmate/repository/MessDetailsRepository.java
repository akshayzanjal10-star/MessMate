package com.messmate.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.messmate.entity.MessDetails;

public interface MessDetailsRepository
        extends JpaRepository<MessDetails, Long> {

    MessDetails findByEmail(String email);

    Optional<MessDetails> findByMessName(String messName);

}