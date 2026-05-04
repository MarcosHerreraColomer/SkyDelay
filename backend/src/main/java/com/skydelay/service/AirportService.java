package com.skydelay.service;

import com.skydelay.dto.AirportDto;
import com.skydelay.repository.AirportRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AirportService {

    private final AirportRepository repository;

    public AirportService(AirportRepository repository) {
        this.repository = repository;
    }

    public List<AirportDto> search(String query) {
        if (query == null || query.isBlank()) {
            return repository.findAll().stream().map(AirportDto::from).toList();
        }
        String q = query.trim();
        return repository
                .findTop10ByIataContainingIgnoreCaseOrIcaoContainingIgnoreCaseOrCityContainingIgnoreCaseOrNameContainingIgnoreCaseOrderByIataAsc(q, q, q, q)
                .stream().map(AirportDto::from).toList();
    }
}
