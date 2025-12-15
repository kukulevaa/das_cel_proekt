package com.example.cryptofullstack.controller;

import com.example.cryptofullstack.service.SentimentAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sentiment")
@CrossOrigin(origins = {"http://localhost:8000", "http://localhost:3000"})
public class SentimentController {

    @Autowired
    private SentimentAnalysisService sentimentService;

    /**
     * Analiza sentiment od lista tekstovi
     *
     * POST /api/sentiment/analyze
     * Body: {"texts": ["text1", "text2", ...]}
     *
     * @param texts Lista od tekstovi za analiza
     * @return Sentiment rezultati
     */
    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> analyzeSentiment(@RequestBody Map<String, List<String>> request) {
        try {
            List<String> texts = request.get("texts");

            System.out.println("\n" + "=".repeat(60));
            System.out.println("📚 SENTIMENT ANALYSIS REQUEST");
            System.out.println("=".repeat(60));
            System.out.println("Texts to analyze: " + texts.size());
            System.out.println("=".repeat(60) + "\n");

            Map<String, Object> result = sentimentService.analyzeSentiment(texts);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Primer: Analiza sentiment - Demo tekstovi
     *
     * GET /api/sentiment/demo
     *
     * @return Demo rezultati
     */
    @GetMapping("/demo")
    public ResponseEntity<Map<String, Object>> demoSentimentAnalysis() {
        try {
            List<String> demoTexts = List.of(
                    "Bitcoin is the future of finance! Very bullish on crypto.",
                    "I hate cryptocurrency, it's all a scam and manipulation.",
                    "Ethereum has some interesting technology but the market is uncertain.",
                    "TO THE MOON! Dogecoin is going to make us all rich!",
                    "Crypto is collapsing. This is the worst market ever.",
                    "Bitcoin adoption is growing, institutional investors are coming in.",
                    "Blockchain technology is overrated and won't change anything."
            );

            System.out.println("\n" + "=".repeat(60));
            System.out.println("📚 DEMO SENTIMENT ANALYSIS");
            System.out.println("=".repeat(60));
            System.out.println("Demo texts: " + demoTexts.size());
            System.out.println("=".repeat(60) + "\n");

            Map<String, Object> result = sentimentService.analyzeSentiment(demoTexts);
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
     * GET /api/sentiment/health
     *
     * @return Status
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "ok");
        response.put("service", "Sentiment Analysis Service");
        response.put("version", "1.0.0");
        return ResponseEntity.ok(response);
    }
}