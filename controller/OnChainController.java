package com.example.cryptofullstack.controller;

import com.example.cryptofullstack.service.OnChainAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/on-chain")
@CrossOrigin(origins = {"http://localhost:8000", "http://localhost:3000"})
public class OnChainController {

    @Autowired
    private OnChainAnalysisService onChainService;

    /**
     * Analiza on-chain metriki za specifizirana kriptovaluta
     *
     * GET /api/on-chain/{symbol}/analyze
     *
     * @param symbol Simbol na valuta (BTCUSDT, ETHUSDT, itd)
     * @return On-chain metriki
     */
    @GetMapping("/{symbol}/analyze")
    public ResponseEntity<Map<String, Object>> analyzeOnChain(@PathVariable String symbol) {
        try {
            Map<String, Object> result = onChainService.analyzeOnChainMetrics(symbol);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Kompletnana analiza: Technical + LSTM + Sentiment + On-Chain
     *
     * GET /api/on-chain/{symbol}/comprehensive
     *
     * @param symbol Simbol na valuta
     * @return Kompletna kombinirana analiza
     */
    @GetMapping("/{symbol}/comprehensive")
    public ResponseEntity<Map<String, Object>> comprehensiveAnalysis(@PathVariable String symbol) {
        try {
            Map<String, Object> result = onChainService.analyzeComprehensive(symbol);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Health check
     *
     * GET /api/on-chain/health
     *
     * @return Status
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "ok");
        response.put("service", "On-Chain Analysis Service");
        response.put("version", "1.0.0");
        return ResponseEntity.ok(response);
    }
}