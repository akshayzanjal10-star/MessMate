package com.messmate.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.messmate.entity.OwnerScanner;

public interface OwnerScannerRepository
extends JpaRepository<OwnerScanner,Long>{

    Optional<OwnerScanner> findByMessName(
            String messName);

}