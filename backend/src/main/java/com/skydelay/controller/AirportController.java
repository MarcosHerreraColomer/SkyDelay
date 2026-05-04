package com.skydelay.controller;

import com.skydelay.dto.AirportDto;
import com.skydelay.service.AirportService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final AirportService service;

    public AirportController(AirportService service) {
        this.service = service;
    }

    @GetMapping
    public List<AirportDto> search(@RequestParam(value = "query", required = false) String query) {
        return service.search(query);
    }
}
