package com.messmate.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.messmate.entity.Owner;

public interface OwnerRepository extends JpaRepository<Owner, Long> {

    Optional<Owner> findByEmail(String email);

    boolean existsByEmail(String email);

}