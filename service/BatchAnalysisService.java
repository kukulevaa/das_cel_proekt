package com.example.cryptofullstack.service;

import com.example.cryptofullstack.entity.AnalysisResult;
import com.example.cryptofullstack.model.CryptoRecord;
import com.example.cryptofullstack.repository.AnalysisResultRepository;
import com.example.cryptofullstack.repository.CryptoRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class BatchAnalysisService {

    private final CryptoRecordRepository cryptoRecordRepository;
    private final AnalysisResultRepository analysisResultRepository;

    private volatile int totalSymbols = 0;
    private volatile int completedSymbols = 0;
    private volatile int errorSymbols = 0;

    @Async
    public void analyzeAllSymbols() {
        long startTime = System.currentTimeMillis();
        log.info("\n╔═════════════════════════════════════════════════════╗");
        log.info("║  🔄 BATCH АНАЛИЗА ЗА СИТЕ СИМБОЛИ                 ║");
        log.info("╚═════════════════════════════════════════════════════╝\n");

        try {
            List<String> symbols = getAllUniqueSymbols();

            if (symbols.isEmpty()) {
                log.warn("⚠️  Нема симболи за анализа!");
                return;
            }

            totalSymbols = symbols.size();
            log.info("📊 Пронајдени {} симболи", totalSymbols);

            analyzeSymbolsInParallel(symbols);

            long duration = System.currentTimeMillis() - startTime;
            printFinalReport(duration);

        } catch (Exception e) {
            log.error("❌ Критична грешка: {}", e.getMessage(), e);
        }
    }

    private void analyzeSymbolsInParallel(List<String> symbols) {
        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(symbols.size());

        for (String symbol : symbols) {
            executor.submit(() -> {
                try {
                    analyzeSymbol(symbol);
                } catch (Exception e) {
                    log.error("❌ Грешка за {}: {}", symbol, e.getMessage());
                    synchronized (this) {
                        errorSymbols++;
                    }
                } finally {
                    latch.countDown();
                    synchronized (this) {
                        if ((completedSymbols + errorSymbols) % 20 == 0) {
                            printProgress();
                        }
                    }
                }
            });
        }

        try {
            latch.await(2, TimeUnit.HOURS);
        } catch (InterruptedException e) {
            log.error("❌ Interrupted: {}", e.getMessage());
            Thread.currentThread().interrupt();
        } finally {
            executor.shutdown();
        }
    }

    @Transactional
    void analyzeSymbol(String symbol) {
        AnalysisResult result = new AnalysisResult();
        result.setSymbol(symbol);
        result.setAnalyzedAt(LocalDateTime.now());
        result.setStatus("PROCESSING");

        try {
            List<CryptoRecord> records = cryptoRecordRepository.findBySymbol(symbol);

            if (records == null || records.isEmpty()) {
                log.warn("⚠️  Нема податоци за симбол: {}", symbol);
                result.setStatus("NO_DATA");
                analysisResultRepository.save(result);
                return;
            }

            analyzeTechnicalFromData(result, records);
            calculateFinalScore(result);

            result.setStatus("COMPLETED");
            log.info("✅ [{}] Завршена | Оценка: {:.2f}/10", symbol, result.getFinalScore());

            synchronized (this) {
                completedSymbols++;
            }

        } catch (Exception e) {
            log.error("❌ [{}] Грешка: {}", symbol, e.getMessage());
            result.setStatus("ERROR");
            result.setErrorMessage(e.getMessage());
            synchronized (this) {
                errorSymbols++;
            }
        }

        analysisResultRepository.save(result);
    }

    private void analyzeTechnicalFromData(AnalysisResult result, List<CryptoRecord> records) {
        try {
            if (records.size() < 2) {
                log.warn("⚠️  Недоволно податоци за {}", result.getSymbol());
                return;
            }

            List<CryptoRecord> sortedRecords = records.stream()
                    .sorted(Comparator.comparing(CryptoRecord::getOpenTime))
                    .collect(Collectors.toList());

            analyzeRSI(result, sortedRecords, 1, "1day");
            analyzeRSI(result, sortedRecords, 7, "7day");
            analyzeRSI(result, sortedRecords, 30, "30day");
            analyzeTrend(result, sortedRecords);

        } catch (Exception e) {
            log.warn("⚠️  Техничка анализа неуспешна: {}", e.getMessage());
        }
    }

    private void analyzeRSI(AnalysisResult result, List<CryptoRecord> records, int periods, String periodName) {
        try {
            int endIdx = records.size();
            int startIdx = Math.max(0, endIdx - periods);

            if (startIdx >= endIdx) return;

            List<CryptoRecord> periodRecords = records.subList(startIdx, endIdx);

            if (periodRecords.size() < 2) return;

            double avgGain = 0;
            double avgLoss = 0;

            for (int i = 1; i < periodRecords.size(); i++) {
                double change = periodRecords.get(i).getClose() - periodRecords.get(i - 1).getClose();
                if (change > 0) {
                    avgGain += change;
                } else {
                    avgLoss += Math.abs(change);
                }
            }

            avgGain /= periodRecords.size();
            avgLoss /= periodRecords.size();

            double rs = avgLoss == 0 ? 100 : avgGain / avgLoss;
            double rsi = 100 - (100 / (1 + rs));

            if ("1day".equals(periodName)) {
                result.setRsi1Day(rsi);
                result.setSignal1Day(generateSignal(rsi));
            } else if ("7day".equals(periodName)) {
                result.setRsi7Day(rsi);
                result.setSignal7Day(generateSignal(rsi));
            } else if ("30day".equals(periodName)) {
                result.setRsi30Day(rsi);
                result.setSignal30Day(generateSignal(rsi));
            }

        } catch (Exception e) {
            log.warn("⚠️  RSI неуспешна: {}", e.getMessage());
        }
    }

    private void analyzeTrend(AnalysisResult result, List<CryptoRecord> records) {
        try {
            if (records.size() < 8) return;

            CryptoRecord latest = records.get(records.size() - 1);
            CryptoRecord prev = records.get(records.size() - 8);

            double priceChange = ((latest.getClose() - prev.getClose()) / prev.getClose()) * 100;

            if (priceChange > 5) {
                result.setFinalScore(7.5);
            } else if (priceChange > 0) {
                result.setFinalScore(6.0);
            } else if (priceChange > -5) {
                result.setFinalScore(4.0);
            } else {
                result.setFinalScore(2.5);
            }

        } catch (Exception e) {
            log.warn("⚠️  Тренд неуспешна: {}", e.getMessage());
        }
    }

    private void calculateFinalScore(AnalysisResult result) {
        double score = 5.0;

        if (result.getRsi7Day() != null) {
            score = calculateTechnicalScore(result);
        }

        result.setFinalScore(Math.min(10.0, Math.max(0.0, score)));
        generateRecommendation(result);
        result.setConfidenceLevel(0.85);
    }

    private double calculateTechnicalScore(AnalysisResult result) {
        if (result.getRsi7Day() == null) return 5.0;

        double rsi = result.getRsi7Day();

        if (rsi < 30) {
            return 8.0;
        } else if (rsi > 70) {
            return 2.0;
        } else if (rsi < 50) {
            return 6.0;
        } else {
            return 7.0;
        }
    }

    private String generateSignal(double rsi) {
        if (rsi < 30) return "🟢 BUY";
        if (rsi > 70) return "🔴 SELL";
        if (rsi < 50) return "🟡 WEAK";
        return "🟡 NEUTRAL";
    }

    private void generateRecommendation(AnalysisResult result) {
        double score = result.getFinalScore();

        if (score >= 8.0) {
            result.setRecommendation("🟢 STRONG BUY");
        } else if (score >= 6.5) {
            result.setRecommendation("🟢 BUY");
        } else if (score >= 5.0) {
            result.setRecommendation("🟡 HOLD");
        } else if (score >= 3.5) {
            result.setRecommendation("🔴 SELL");
        } else {
            result.setRecommendation("🔴 STRONG SELL");
        }
    }

    private List<String> getAllUniqueSymbols() {
        try {
            return cryptoRecordRepository.getAllUniqueSymbols();
        } catch (Exception e) {
            log.warn("Грешка при земање символи: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    private void printProgress() {
        int total = totalSymbols > 0 ? totalSymbols : 1;
        int pct = (completedSymbols + errorSymbols) * 100 / total;
        log.info("📈 {}/{} ({}%) ✅:{} ❌:{}", completedSymbols + errorSymbols, totalSymbols, pct, completedSymbols, errorSymbols);
    }

    private void printFinalReport(long duration) {
        log.info("\n╔═══════════════════════════════════════════════════╗");
        log.info("║  ✅ BATCH АНАЛИЗА ЗАВРШЕНА                    ║");
        log.info("╚═══════════════════════════════════════════════════╝");
        log.info("📊 Вкупно: {}", totalSymbols);
        log.info("✅ Успешни: {}", completedSymbols);
        log.info("❌ Грешки: {}", errorSymbols);
        log.info("⏱️  Време: {} сек", duration / 1000);
        log.info("📈 Успешност: {:.1f}%\n", (completedSymbols * 100.0) / totalSymbols);
    }

    public List<AnalysisResult> getAllResults() {
        return analysisResultRepository.findByStatusOrderByAnalyzedAtDesc("COMPLETED");
    }

    public List<AnalysisResult> getTopResults(int limit) {
        return analysisResultRepository.findTopSymbolsByScore(limit);
    }

    public List<AnalysisResult> getBuyRecommendations() {
        return analysisResultRepository.findBuyRecommendations();
    }

    public AnalysisResult getSymbolAnalysis(String symbol) {
        return analysisResultRepository.findTopBySymbolOrderByAnalyzedAtDesc(symbol).orElse(null);
    }
}