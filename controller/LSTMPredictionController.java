package com.example.cryptofullstack.controller;

import com.example.cryptofullstack.service.LSTMPredictionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/lstm")
@CrossOrigin(origins = {"http://localhost:8000", "http://localhost:3000"})
public class LSTMPredictionController {

    @Autowired
    private LSTMPredictionService lstmService;

    /**
     * Predviduva ceni za specifizirana kriptovaluta
     *
     * GET /api/lstm/{symbol}?days=30
     *
     * @param symbol Simbol na valuta (npr. BTCUSDT)
     * @param days   Broj na deni za analiza (optional, default: 30)
     * @return Rezultati od LSTM predvivanje
     */
    @GetMapping("/{symbol}")
    public Map<String, Object> predictPrices(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "30") int days) {

        System.out.println("\n" + "=".repeat(60));
        System.out.println("🤖 LSTM PREDICTION REQUEST");
        System.out.println("=".repeat(60));
        System.out.println("Symbol: " + symbol);
        System.out.println("Days: " + days);
        System.out.println("=".repeat(60) + "\n");

        return lstmService.predictPrices(symbol, days);
    }

    /**
     * Dobij informacija za LSTM model
     *
     * GET /api/lstm/model/status
     *
     * @return Informacija za modelot
     */
    @GetMapping("/model/status")
    public Map<String, Object> getModelStatus() {
        return lstmService.getModelStatus();
    }

    /**
     * Health check za LSTM servis
     *
     * GET /api/lstm/health
     *
     * @return Status
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "status", "ok",
                "service", "LSTM Prediction Service",
                "version", "1.0.0"
        );
    }
}