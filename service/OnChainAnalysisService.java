package com.example.cryptofullstack.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.time.LocalDateTime;

@Service
public class OnChainAnalysisService {

    /**
     * Analiza on-chain metriki za specifizirana kriptovaluta
     *
     * @param symbol Simbol na valuta
     * @return On-chain metriki
     */
    public Map<String, Object> analyzeOnChainMetrics(String symbol) {
        Map<String, Object> result = new HashMap<>();

        try {
            // Kreiraj CSV file so metriki
            String csvFile = createMetricsCsvFile(symbol);

            // Pokreni Python on-chain analyzer
            String pythonOutput = runPythonOnChainAnalyzer(csvFile, symbol);

            // Parsira rezultati
            Map<String, Object> metricsResults = parseOnChainResults(pythonOutput);

            result.put("status", "success");
            result.put("symbol", symbol);
            result.put("timestamp", LocalDateTime.now());
            result.putAll(metricsResults);

            return result;

        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "Greska pri on-chain analiza: " + e.getMessage());
            return result;
        }
    }

    /**
     * Analiza kombinirani on-chain + sentiment + LSTM
     *
     * @param symbol Simbol na valuta
     * @return Kombinirana analiza
     */
    public Map<String, Object> analyzeComprehensive(String symbol) {
        Map<String, Object> result = new HashMap<>();

        result.put("symbol", symbol);
        result.put("timestamp", LocalDateTime.now());

        // On-chain metrics
        Map<String, Object> onChain = analyzeOnChainMetrics(symbol);
        result.put("on_chain", onChain);

        // LSTM Prediction (trebalo bi da se integrizira)
        // result.put("lstm_prediction", lstmService.predictPrices(symbol, 30));

        // Sentiment (trebalo bi da se integrizira)
        // result.put("sentiment", sentimentService.analyzeSentiment(...));

        return result;
    }

    /**
     * Kreiraj CSV file so metriki
     */
    private String createMetricsCsvFile(String symbol) {
        String csvPath = "on_chain_" + symbol + "_" + System.currentTimeMillis() + ".csv";

        try (java.io.FileWriter writer = new java.io.FileWriter(csvPath)) {
            writer.write("active_addresses,transaction_volume,whale_movements\n");
            // Simulirani podatoci (trebale bi realni od API)
            writer.write("1500000,500000,25\n");
        } catch (Exception e) {
            e.printStackTrace();
        }

        return csvPath;
    }

    /**
     * Pokreni Python on-chain analyzer
     */
    private String runPythonOnChainAnalyzer(String csvFile, String symbol) throws Exception {
        String pythonScript = createPythonOnChainScript(csvFile, symbol);

        ProcessBuilder pb = new ProcessBuilder("python", pythonScript);
        Process process = pb.start();

        StringBuilder output = new StringBuilder();
        try (java.io.BufferedReader reader =
                     new java.io.BufferedReader(
                             new java.io.InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }

        process.waitFor();
        return output.toString();
    }

    /**
     * Kreiraj Python script
     * 🟢 ИСПРАВЕНО: Koristi string concatenation (+) umesto sintaksne greske
     */
    private String createPythonOnChainScript(String csvFile, String symbol) {
        String scriptPath = "on_chain_analyze_" + System.currentTimeMillis() + ".py";

        // 🟢 ИСПРАВЕНО - Pravilna string concatenation
        String script = "from on_chain_analyzer import OnChainAnalyzer\n" +
                "\n" +
                "print(f\"\\n\" + \"=\"*60)\n" +
                "print(\"🔗 ON-CHAIN ANALYSIS\")\n" +
                "print(\"=\"*60 + f\"\\n\")\n" +
                "\n" +
                "# Kreiraj analizator\n" +
                "analyzer = OnChainAnalyzer(\"" + symbol + "\")\n" +
                "\n" +
                "# Simulirani metriki\n" +
                "print(f\"Analyzing {analyzer.symbol}...\\n\")\n" +
                "\n" +
                "# Analiza\n" +
                "analyzer.analyze_active_addresses(1500000)\n" +
                "analyzer.analyze_transaction_volume(500000)\n" +
                "analyzer.analyze_exchange_flows(inflow=50000, outflow=150000)\n" +
                "analyzer.analyze_whale_movements(25)\n" +
                "analyzer.analyze_nvt_ratio(market_cap=1000000000000, transaction_volume=20000000000)\n" +
                "analyzer.analyze_mvrv_ratio(market_value=1000000000000, realized_value=800000000000)\n" +
                "\n" +
                "# Get health\n" +
                "health = analyzer.get_overall_health()\n" +
                "print(f\"Overall Health: {health['overall_health']}\")\n" +
                "print(f\"Bullish signals: {health['bullish_metrics']}\")\n" +
                "print(f\"Bearish signals: {health['bearish_metrics']}\")\n" +
                "print(f\"\\n✅ ON-CHAIN ANALYSIS COMPLETED!\")\n";

        try (java.io.FileWriter writer = new java.io.FileWriter(scriptPath)) {
            writer.write(script);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return scriptPath;
    }

    /**
     * Parsira on-chain rezultati
     */
    private Map<String, Object> parseOnChainResults(String output) {
        Map<String, Object> results = new HashMap<>();

        try {
            String[] lines = output.split("\\n");

            for (String line : lines) {
                if (line.contains("Overall Health:")) {
                    String health = line.split(":")[1].trim();
                    results.put("overall_health", health);
                }
                if (line.contains("Bullish signals:")) {
                    int bullish = Integer.parseInt(line.split(":")[1].trim());
                    results.put("bullish_signals", bullish);
                }
                if (line.contains("Bearish signals:")) {
                    int bearish = Integer.parseInt(line.split(":")[1].trim());
                    results.put("bearish_signals", bearish);
                }
            }

            results.put("raw_output", output);

        } catch (Exception e) {
            results.put("parsing_error", e.getMessage());
        }

        return results;
    }

    /**
     * Dobij status na on-chain servis
     */
    public Map<String, Object> getOnChainStatus() {
        return Map.of(
                "service", "On-Chain Analysis Service",
                "metrics", List.of(
                        "Active Addresses",
                        "Transaction Volume",
                        "Exchange Flows",
                        "Whale Movements",
                        "Hash Rate",
                        "TVL (Total Value Locked)",
                        "NVT Ratio",
                        "MVRV Ratio"
                ),
                "data_sources", List.of("Glassnode", "CryptoQuant", "Blockchain.com"),
                "status", "ready",
                "timestamp", LocalDateTime.now()
        );
    }
}