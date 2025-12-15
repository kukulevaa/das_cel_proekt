package com.example.cryptofullstack.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.time.LocalDateTime;

@Service
public class SentimentAnalysisService {

    /**
     * Analiza sentiment od tekstovi (Twitter, Reddit, Vesti)
     *
     * @param texts Lista od tekstovi za analiza
     * @return Rezultati od sentiment analiza
     */
    public Map<String, Object> analyzeSentiment(List<String> texts) {
        Map<String, Object> result = new HashMap<>();

        try {
            // Kreiraj CSV file so tekstovi
            String csvFile = createTemporaryCsvFile(texts);

            // Pokreni Python sentiment analyzer
            String pythonOutput = runPythonSentimentAnalyzer(csvFile);

            // Parsira rezultati
            Map<String, Object> sentimentResults = parseSentimentResults(pythonOutput);

            result.put("status", "success");
            result.put("texts_analyzed", texts.size());
            result.put("timestamp", LocalDateTime.now());
            result.putAll(sentimentResults);

            return result;

        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "Greska pri sentiment analiza: " + e.getMessage());
            return result;
        }
    }

    /**
     * Analiza sentiment za specifizirana kriptovaluta
     *
     * @param symbol Simbol na valuta
     * @param newsTexts Tekstovi od vesti
     * @param socialMediaTexts Tekstovi od socijalnih medija
     * @return Kombinirana sentiment analiza
     */
    public Map<String, Object> analyzeCryptoSentiment(
            String symbol,
            List<String> newsTexts,
            List<String> socialMediaTexts) {

        Map<String, Object> result = new HashMap<>();

        // Analiza od vesti
        Map<String, Object> newsSentiment = analyzeSentiment(newsTexts);

        // Analiza od socijalnih medija
        Map<String, Object> socialSentiment = analyzeSentiment(socialMediaTexts);

        // Kombinacija
        result.put("symbol", symbol);
        result.put("news", newsSentiment);
        result.put("social_media", socialSentiment);
        result.put("timestamp", LocalDateTime.now());

        // Overall sentiment
        String overallSentiment = determineOverallSentiment(newsSentiment, socialSentiment);
        result.put("overall_sentiment", overallSentiment);

        return result;
    }

    /**
     * Kreiraj privremena CSV datoteka
     */
    private String createTemporaryCsvFile(List<String> texts) {
        // In practice, ova bi se chuvale vo files ili database
        return "sentiment_temp_" + System.currentTimeMillis() + ".csv";
    }

    /**
     * Pokreni Python sentiment analyzer
     */
    private String runPythonSentimentAnalyzer(String csvFile) throws Exception {
        // Kreiraj Python skriptat
        String pythonScript = createPythonSentimentScript(csvFile);

        // Pokreni Python
        ProcessBuilder pb = new ProcessBuilder("python", pythonScript);
        Process process = pb.start();

        // Procitaj output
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
     * Kreiraj Python sentiment script
     * 🟢 ISПРАВЕНО: Koristi pravi string concatenation
     */
    private String createPythonSentimentScript(String csvFile) {
        String scriptPath = "sentiment_analyze_" + System.currentTimeMillis() + ".py";

        // 🟢 ISПРАВЕНО - Site linije se vo string so concatenation
        String script = "from sentiment_analyzer import SentimentAnalyzer\n" +
                "import pandas as pd\n" +
                "\n" +
                "# Ucitaj tekstovi\n" +
                "df = pd.read_csv('" + csvFile + "')\n" +
                "texts = df['text'].tolist()\n" +
                "\n" +
                "print(f\"💤 Ucitani tekstovi: {len(texts)}\")\n" +
                "\n" +
                "# Kreiraj analizator\n" +
                "analyzer = SentimentAnalyzer()\n" +
                "\n" +
                "# Analiza\n" +
                "results = analyzer.analyze_batch(texts)\n" +
                "summary = analyzer.get_sentiment_summary()\n" +
                "\n" +
                "print(f\"\\n📈 SENTIMENT SUMMARY:\")\n" +
                "print(f\"Positive: {summary['positive_percentage']}%\")\n" +
                "print(f\"Negative: {summary['negative_percentage']}%\")\n" +
                "print(f\"Neutral: {summary['neutral_percentage']}%\")\n" +
                "print(f\"Overall: {summary['overall_sentiment']}\")\n" +
                "print(f\"Average Score: {summary['average_score']}\")\n" +
                "\n" +
                "print(f\"\\n✅ SENTIMENT ANALIZA KOMPLETIRANA!\")\n";

        try (java.io.FileWriter writer = new java.io.FileWriter(scriptPath)) {
            writer.write(script);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return scriptPath;
    }

    /**
     * Parsira sentiment rezultati
     */
    private Map<String, Object> parseSentimentResults(String output) {
        Map<String, Object> results = new HashMap<>();

        try {
            String[] lines = output.split("\\n");

            for (String line : lines) {
                if (line.contains("Positive:")) {
                    double positive = Double.parseDouble(
                            line.split(":")[1].replace("%", "").trim());
                    results.put("positive_percentage", positive);
                }
                if (line.contains("Negative:")) {
                    double negative = Double.parseDouble(
                            line.split(":")[1].replace("%", "").trim());
                    results.put("negative_percentage", negative);
                }
                if (line.contains("Neutral:")) {
                    double neutral = Double.parseDouble(
                            line.split(":")[1].replace("%", "").trim());
                    results.put("neutral_percentage", neutral);
                }
                if (line.contains("Overall:")) {
                    String sentiment = line.split(":")[1].trim();
                    results.put("overall_sentiment", sentiment);
                }
                if (line.contains("Average Score:")) {
                    double score = Double.parseDouble(line.split(":")[1].trim());
                    results.put("average_score", score);
                }
            }

            results.put("raw_output", output);

        } catch (Exception e) {
            results.put("parsing_error", e.getMessage());
        }

        return results;
    }

    /**
     * Odredi overall sentiment
     */
    private String determineOverallSentiment(
            Map<String, Object> newsSentiment,
            Map<String, Object> socialSentiment) {

        String newsSent = (String) newsSentiment.getOrDefault("overall_sentiment", "NEUTRAL");
        String socialSent = (String) socialSentiment.getOrDefault("overall_sentiment", "NEUTRAL");

        int positive = 0, negative = 0;

        if ("POSITIVE".equals(newsSent)) positive++;
        else if ("NEGATIVE".equals(newsSent)) negative++;

        if ("POSITIVE".equals(socialSent)) positive++;
        else if ("NEGATIVE".equals(socialSent)) negative++;

        if (positive > negative) return "POSITIVE";
        if (negative > positive) return "NEGATIVE";
        return "NEUTRAL";
    }

    /**
     * Dobij sentiment status
     */
    public Map<String, Object> getSentimentStatus() {
        return Map.of(
                "service", "Sentiment Analysis Service",
                "methods", List.of("VADER", "TextBlob"),
                "languages_supported", List.of("English", "Macedonian"),
                "data_sources", List.of("Twitter", "Reddit", "Telegram", "News"),
                "status", "ready",
                "timestamp", LocalDateTime.now()
        );
    }
}