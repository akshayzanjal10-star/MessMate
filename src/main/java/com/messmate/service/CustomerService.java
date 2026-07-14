package com.messmate.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.messmate.entity.Customer;
import com.messmate.repository.CustomerRepository;

@Service
public class CustomerService {

    @Autowired
    private CustomerRepository repository;

    public Customer save(Customer customer) {

        return repository.save(customer);
    }

    public boolean existsByEmail(String email) {

        return repository.existsByEmail(email);
    }

    public Customer findByEmail(String email) {

        return repository
                .findByEmail(email)
                .orElse(null);
    }
}
