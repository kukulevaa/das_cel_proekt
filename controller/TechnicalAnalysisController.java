package com.example.cryptofullstack.controller;

import com.example.cryptofullstack.model.TechnicalIndicator;
import com.example.cryptofullstack.repository.CryptoRecordRepository;
import com.example.cryptofullstack.repository.TechnicalIndicatorRepository;
import com.example.cryptofullstack.service.TechnicalAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
@CrossOrigin(origins = {"http://localhost:8000","http://localhost:3000"})
public class TechnicalAnalysisController {

    @Autowired
    private TechnicalAnalysisService service;

    @Autowired
    private TechnicalIndicatorRepository indicatorRepository;

    @PostMapping("/analyze/{symbol}")
    public ResponseEntity<?> analyze(@PathVariable String symbol) {
        service.analyzeSymbolAllTimeframes(symbol);
        return ResponseEntity.ok(Map.of("status","ok","symbol",symbol));
    }

    @GetMapping("/indicators/{symbol}")
    public ResponseEntity<?> get(@PathVariable String symbol) {
        List<TechnicalIndicator> list = indicatorRepository.findBySymbol(symbol);
        return ResponseEntity.ok(Map.of("status","ok","count",list.size(),"data",list));
    }
}

