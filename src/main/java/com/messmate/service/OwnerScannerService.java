package com.messmate.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.messmate.entity.OwnerScanner;
import com.messmate.repository.OwnerScannerRepository;

@Service
public class OwnerScannerService {

    @Autowired
    private OwnerScannerRepository repository;

    public OwnerScanner save(OwnerScanner scanner) {
        return repository.save(scanner);
    }

    public List<OwnerScanner> getAll() {
        return repository.findAll();
    }

    public OwnerScanner getById(Long id) {
        return repository.findById(id).orElse(null);
    }
}