package com.example.cryptofullstack.controller;


import com.example.cryptofullstack.entity.AnalysisResult;
import com.example.cryptofullstack.service.BatchAnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analysis")
@Slf4j
@RequiredArgsConstructor
public class BatchAnalysisController {

    private final BatchAnalysisService batchAnalysisService;

    @PostMapping("/batch/start")
    public ResponseEntity<Map<String, Object>> startBatchAnalysis() {
        log.info("🚀 Batch анализа почната");
        Map<String, Object> response = new HashMap<>();
        response.put("status", "STARTED");
        response.put("message", "Batch анализа за сите симболи почната!");
        response.put("timestamp", System.currentTimeMillis());
        batchAnalysisService.analyzeAllSymbols();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/batch/results")
    public ResponseEntity<Map<String, Object>> getAllResults() {
        List<AnalysisResult> results = batchAnalysisService.getAllResults();
        Map<String, Object> response = new HashMap<>();
        response.put("total_results", results.size());
        response.put("data", results);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/batch/top")
    public ResponseEntity<Map<String, Object>> getTopResults(@RequestParam(defaultValue = "20") int limit) {
        List<AnalysisResult> topResults = batchAnalysisService.getTopResults(limit);
        Map<String, Object> response = new HashMap<>();
        response.put("limit", limit);
        response.put("count", topResults.size());
        response.put("data", topResults);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/batch/buy-signals")
    public ResponseEntity<Map<String, Object>> getBuyRecommendations() {
        List<AnalysisResult> buySignals = batchAnalysisService.getBuyRecommendations();
        Map<String, Object> response = new HashMap<>();
        response.put("signal_type", "BUY");
        response.put("count", buySignals.size());
        response.put("data", buySignals);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/symbol/{symbol}")
    public ResponseEntity<Map<String, Object>> getSymbolAnalysis(@PathVariable String symbol) {
        AnalysisResult result = batchAnalysisService.getSymbolAnalysis(symbol.toUpperCase());
        Map<String, Object> response = new HashMap<>();
        if (result != null) {
            response.put("status", "FOUND");
            response.put("data", result);
        } else {
            response.put("status", "NOT_FOUND");
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/batch/stats")
    public ResponseEntity<Map<String, Object>> getBatchStats() {
        List<AnalysisResult> allResults = batchAnalysisService.getAllResults();
        Map<String, Object> response = new HashMap<>();
        response.put("total_analyzed", allResults.size());
        response.put("average_score", allResults.stream().mapToDouble(AnalysisResult::getFinalScore).average().orElse(0.0));
        response.put("highest_score", allResults.stream().mapToDouble(AnalysisResult::getFinalScore).max().orElse(0.0));
        response.put("lowest_score", allResults.stream().mapToDouble(AnalysisResult::getFinalScore).min().orElse(0.0));
        long buyCount = allResults.stream().filter(r -> r.getRecommendation() != null && r.getRecommendation().contains("BUY")).count();
        long sellCount = allResults.stream().filter(r -> r.getRecommendation() != null && r.getRecommendation().contains("SELL")).count();
        long holdCount = allResults.size() - buyCount - sellCount;
        response.put("recommendations", Map.of("buy", buyCount, "hold", holdCount, "sell", sellCount));
        return ResponseEntity.ok(response);
    }
}
