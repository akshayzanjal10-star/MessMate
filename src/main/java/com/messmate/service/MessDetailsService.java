package com.messmate.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.messmate.entity.MessDetails;
import com.messmate.repository.MessDetailsRepository;

@Service
public class MessDetailsService {

    @Autowired
    private MessDetailsRepository repository;

    public MessDetails save(MessDetails details) {
        return repository.save(details);
    }

    public List<MessDetails> getAllMessDetails() {
        return repository.findAll();
    }

    public MessDetails getById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public void delete(Long id) {
        repository.deleteById(id);
    }
}
