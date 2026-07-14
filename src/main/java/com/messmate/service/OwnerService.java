package com.messmate.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.messmate.entity.Owner;
import com.messmate.repository.OwnerRepository;

@Service
public class OwnerService {

    @Autowired
    private OwnerRepository ownerRepository;

    public Owner saveOwner(Owner owner) {
        return ownerRepository.save(owner);
    }

    public Owner findByEmail(String email) {
        return ownerRepository.findByEmail(email).orElse(null);
    }

    public boolean existsByEmail(String email) {
        return ownerRepository.existsByEmail(email);
    }
}
