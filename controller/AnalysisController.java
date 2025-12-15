package com.example.cryptofullstack.controller;

import com.example.cryptofullstack.service.LSTMPredictionService;
import com.example.cryptofullstack.service.SentimentAnalysisService;
import com.example.cryptofullstack.service.TechnicalAnalysisService;
import com.example.cryptofullstack.service.OnChainAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
@CrossOrigin(origins = "*")
public class AnalysisController {

    @Autowired
    private TechnicalAnalysisService technicalAnalysisService;

    @Autowired
    private LSTMPredictionService lstmPredictionService;

    @Autowired
    private SentimentAnalysisService sentimentAnalysisService;

    @Autowired
    private OnChainAnalysisService onChainAnalysisService;

    /**
     * KOMPLETNA ANALIZA ZA EDEN SIMBOL
     * GET /api/analysis/comprehensive/{symbol}
     */
    @GetMapping("/comprehensive/{symbol}")
    public ResponseEntity<Map<String, Object>> comprehensiveAnalysis(@PathVariable String symbol) {
        Map<String, Object> response = new HashMap<>();

        try {
            response.put("symbol", symbol);
            response.put("timestamp", System.currentTimeMillis());

            // 1. Tehnichka analiza
            Map<String, Object> technicalResult = new HashMap<>();
            try {
                technicalResult = technicalAnalysisService.analyzeSymbol(symbol, 30, "M");
                response.put("technical_analysis", technicalResult);
            } catch (Exception e) {
                technicalResult.put("status", "error");
                technicalResult.put("message", e.getMessage());
                response.put("technical_analysis", technicalResult);
            }

            // 2. LSTM Predviduvawe
            Map<String, Object> lstmResult = new HashMap<>();
            try {
                lstmResult = lstmPredictionService.predictPrices(symbol, 7);
                response.put("lstm_prediction", lstmResult);
            } catch (Exception e) {
                lstmResult.put("status", "error");
                lstmResult.put("message", e.getMessage());
                response.put("lstm_prediction", lstmResult);
            }

            // 3. Sentiment Analiza
            Map<String, Object> sentimentResult = new HashMap<>();
            try {
                sentimentResult = sentimentAnalysisService.analyzeSentiment(
                        java.util.List.of(
                                "Bitcoin is amazing! The future is here.",
                                "I like cryptocurrency for long term.",
                                "Good technology with potential."
                        )
                );
                response.put("sentiment_analysis", sentimentResult);
            } catch (Exception e) {
                sentimentResult.put("status", "error");
                sentimentResult.put("message", e.getMessage());
                response.put("sentiment_analysis", sentimentResult);
            }

            // 4. On-Chain Analiza
            Map<String, Object> onChainResult = new HashMap<>();
            try {
                onChainResult = onChainAnalysisService.analyzeOnChainMetrics(symbol);
                response.put("on_chain_analysis", onChainResult);
            } catch (Exception e) {
                onChainResult.put("status", "error");
                onChainResult.put("message", e.getMessage());
                response.put("on_chain_analysis", onChainResult);
            }

            response.put("status", "success");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("status", "error");
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * TEHNICHKA ANALIZA
     * GET /api/analysis/technical/{symbol}
     */
    @GetMapping("/technical/{symbol}")
    public ResponseEntity<Map<String, Object>> analyzeTechnical(@PathVariable String symbol) {
        try {
            Map<String, Object> result = new HashMap<>();
            result.put("symbol", symbol);
            result.put("analysis_1d", technicalAnalysisService.analyzeSymbol(symbol, 1, "D"));
            result.put("analysis_7d", technicalAnalysisService.analyzeSymbol(symbol, 7, "W"));
            result.put("analysis_30d", technicalAnalysisService.analyzeSymbol(symbol, 30, "M"));
            result.put("status", "success");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * ZDRAVSTVO NA APLIKACIJATA
     * GET /api/analysis/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "ok");
        response.put("service", "Crypto Analysis System");
        response.put("version", "1.0.0");
        response.put("timestamp", System.currentTimeMillis());
        response.put("endpoints", java.util.List.of(
                "GET /api/analysis/comprehensive/{symbol}",
                "GET /api/analysis/technical/{symbol}",
                "GET /api/lstm/{symbol}?days=7",
                "GET /api/sentiment/demo",
                "POST /api/sentiment/analyze",
                "GET /api/on-chain/{symbol}/analyze"
        ));
        return ResponseEntity.ok(response);
    }
}