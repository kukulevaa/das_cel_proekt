package com.example.cryptofullstack.service;

import com.example.cryptofullstack.model.CryptoRecord;
import com.example.cryptofullstack.model.TechnicalIndicator;
import com.example.cryptofullstack.repository.CryptoRecordRepository;
import com.example.cryptofullstack.repository.TechnicalIndicatorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TechnicalAnalysisService {

    @Autowired
    private CryptoRecordRepository cryptoRecordRepository;

    @Autowired
    private TechnicalIndicatorRepository technicalIndicatorRepository;

    // ИСПРАВКА: Враќи Map со резултати за сите timeframes
    public Map<String, Object> analyzeSymbolAllTimeframes(String symbol) {
        Map<String, Object> results = new HashMap<>();

        // Analyze 1 day, 7 days, 30 days
        Map<String, Object> daily = analyzeSymbol(symbol, 1, "D");
        Map<String, Object> weekly = analyzeSymbol(symbol, 7, "W");
        Map<String, Object> monthly = analyzeSymbol(symbol, 30, "M");

        results.put("symbol", symbol);
        results.put("timestamp", LocalDateTime.now());
        results.put("1d", daily);
        results.put("7d", weekly);
        results.put("30d", monthly);
        results.put("status", "success");

        return results;
    }

    // ИСПРАВКА: Враќи Map наместо void
    public Map<String, Object> analyzeSymbol(String symbol, int days, String timeframe) {
        Map<String, Object> result = new HashMap<>();

        List<CryptoRecord> allRecords = cryptoRecordRepository.findBySymbol(symbol);
        if (allRecords == null || allRecords.isEmpty()) {
            result.put("status", "no_data");
            return result;
        }

        LocalDate cutoff = LocalDate.now().minusDays(days);
        List<CryptoRecord> records = new ArrayList<>();
        for (CryptoRecord r : allRecords) {
            Optional<LocalDate> d = parseDateString(r.getDate());
            if (d.isPresent()) {
                if (!d.get().isBefore(cutoff)) records.add(r);
            }
        }
        if (records.isEmpty()) records = allRecords;

        records.sort(Comparator.comparing(r -> parseDateString(r.getDate()).orElse(LocalDate.MIN)));

        List<Double> closePrices = records.stream().map(CryptoRecord::getClosePrice).filter(Objects::nonNull).collect(Collectors.toList());
        List<Double> highPrices = records.stream().map(CryptoRecord::getHighPrice).filter(Objects::nonNull).collect(Collectors.toList());
        List<Double> lowPrices = records.stream().map(CryptoRecord::getLowPrice).filter(Objects::nonNull).collect(Collectors.toList());
        List<Double> volumes = records.stream().map(CryptoRecord::getVolume).filter(Objects::nonNull).collect(Collectors.toList());

        if (closePrices.isEmpty()) {
            result.put("status", "no_price_data");
            return result;
        }

        // Oscillators
        double rsi = calculateRSI(closePrices);
        double[] macd = calculateMACDCorrect(closePrices);
        double[] stochastic = calculateStochasticCorrect(closePrices, highPrices, lowPrices);
        double adx = calculateADXCorrect(highPrices, lowPrices, closePrices);
        double cci = calculateCCI(closePrices, highPrices, lowPrices);

        // Moving averages
        double sma = calculateSMA(closePrices, 20);
        double ema = calculateEMAWithPeriod(closePrices, 20);
        double wma = calculateWMA(closePrices, 20);
        double[] bollinger = calculateBollingerBandsCorrect(closePrices, 20);
        double vma = calculateVolumeMA(volumes, 20);

        SignalResult signal = generateSignalWithConfidence(rsi, macd[0], macd[1], stochastic[0], stochastic[1], adx, sma, ema, closePrices.get(closePrices.size()-1), wma);

        TechnicalIndicator ti = new TechnicalIndicator();
        ti.setSymbol(symbol);
        ti.setTimeframe(timeframe);
        ti.setTimestamp(LocalDateTime.now());

        ti.setRsi(rsi);
        ti.setMacd(macd[0]);
        ti.setMacdSignal(macd[1]);
        ti.setMacdHistogram(macd[2]);
        ti.setStochastic(stochastic[0]);
        ti.setStochasticD(stochastic[1]);
        ti.setAdx(adx);
        ti.setCci(cci);

        ti.setSma(sma);
        ti.setEma(ema);
        ti.setWma(wma);
        ti.setBollingerUpper(bollinger[0]);
        ti.setBollingerMiddle(bollinger[1]);
        ti.setBollingerLower(bollinger[2]);
        ti.setVolumeMA(vma);

        ti.setCurrentPrice(closePrices.get(closePrices.size()-1));
        ti.setSignal(signal.signal);
        ti.setDataPoints(closePrices.size());
        ti.setAnalysisDetails(String.format("confidence=%.2f; rsi=%.2f; adx=%.2f", signal.confidence, rsi, adx));

        technicalIndicatorRepository.save(ti);

        // Враќи Map со резултати
        result.put("status", "success");
        result.put("timeframe", timeframe);
        result.put("data_points", closePrices.size());
        result.put("current_price", closePrices.get(closePrices.size()-1));
        result.put("rsi", rsi);
        result.put("macd", macd[0]);
        result.put("macd_signal", macd[1]);
        result.put("macd_histogram", macd[2]);
        result.put("stochastic", stochastic[0]);
        result.put("stochastic_d", stochastic[1]);
        result.put("adx", adx);
        result.put("cci", cci);
        result.put("sma", sma);
        result.put("ema", ema);
        result.put("wma", wma);
        result.put("bollinger_upper", bollinger[0]);
        result.put("bollinger_middle", bollinger[1]);
        result.put("bollinger_lower", bollinger[2]);
        result.put("volume_ma", vma);
        result.put("signal", signal.signal);
        result.put("confidence", signal.confidence);

        return result;
    }

    private Optional<LocalDate> parseDateString(String s) {
        if (s == null) return Optional.empty();
        List<DateTimeFormatter> fmts = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ISO_DATE_TIME,
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"),
                DateTimeFormatter.ofPattern("yyyy/MM/dd")
        );
        for (DateTimeFormatter f : fmts) {
            try {
                if (f == DateTimeFormatter.ISO_DATE_TIME) {
                    return Optional.of(LocalDate.parse(s.substring(0,10)));
                } else {
                    return Optional.of(LocalDate.parse(s, f));
                }
            } catch (DateTimeParseException ignored) { }
        }
        return Optional.empty();
    }

    // RSI
    private double calculateRSI(List<Double> prices) {
        int period = 14;
        if (prices.size() <= period) return 50.0;
        double gain = 0, loss = 0;
        for (int i = prices.size() - period; i < prices.size(); i++) {
            double diff = prices.get(i) - prices.get(i-1);
            if (diff > 0) gain += diff; else loss += -diff;
        }
        double avgGain = gain/period;
        double avgLoss = loss/period;
        if (avgLoss == 0) return 100.0;
        double rs = avgGain/avgLoss;
        return 100 - (100/(1+rs));
    }

    // MACD (correct signal line using history)
    private double[] calculateMACDCorrect(List<Double> prices) {
        int fast = 12, slow = 26, signal = 9;
        if (prices.size() < slow) return new double[]{0,0,0};
        double macdLine = calculateEMAWithPeriod(prices, fast) - calculateEMAWithPeriod(prices, slow);
        List<Double> hist = new ArrayList<>();
        for (int i = slow-1; i < prices.size(); i++) {
            double eFast = calculateEMAWithPeriodUpTo(prices, fast, i);
            double eSlow = calculateEMAWithPeriodUpTo(prices, slow, i);
            hist.add(eFast - eSlow);
        }
        double sig = calculateEMAForSignal(hist, signal);
        return new double[]{macdLine, sig, macdLine - sig};
    }

    private double[] calculateStochasticCorrect(List<Double> closes, List<Double> highs, List<Double> lows) {
        int period = 14, smoothD = 3;
        if (closes.size() < period) return new double[]{50.0,50.0};
        int start = Math.max(0, closes.size()-period);
        double highest = highs.subList(start, highs.size()).stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double lowest = lows.subList(start, lows.size()).stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double lastClose = closes.get(closes.size()-1);
        double k = (highest - lowest == 0) ? 50.0 : ((lastClose - lowest)/(highest-lowest))*100.0;
        List<Double> kseries = new ArrayList<>();
        for (int i = Math.max(0, closes.size()-period-(smoothD-1)); i < closes.size(); i++) {
            int s = Math.max(0, i-period+1);
            double hh = highs.subList(s, i+1).stream().mapToDouble(Double::doubleValue).max().orElse(0);
            double ll = lows.subList(s, i+1).stream().mapToDouble(Double::doubleValue).min().orElse(0);
            double c = closes.get(i);
            double kv = (hh - ll == 0) ? 50.0 : ((c-ll)/(hh-ll))*100.0;
            kseries.add(kv);
        }
        double d = calculateSMA(kseries, smoothD);
        return new double[]{k,d};
    }

    private double calculateADXCorrect(List<Double> highs, List<Double> lows, List<Double> closes) {
        int period = 14;
        if (highs.size() < period+1 || closes.size() < period+1) return 20.0;
        List<Double> tr = new ArrayList<>(), pDM = new ArrayList<>(), mDM = new ArrayList<>();
        for (int i=1;i<closes.size();i++){
            double high = highs.get(i), low = lows.get(i), prevClose = closes.get(i-1);
            double trueRange = Math.max(high-low, Math.max(Math.abs(high-prevClose), Math.abs(low-prevClose)));
            tr.add(trueRange);
            double up = highs.get(i)-highs.get(i-1);
            double down = lows.get(i-1)-lows.get(i);
            pDM.add((up>down && up>0)?up:0);
            mDM.add((down>up && down>0)?down:0);
        }
        if (tr.size() < period) return 20.0;
        double atr = tr.subList(tr.size()-period, tr.size()).stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double pSum = pDM.subList(Math.max(0,pDM.size()-period), pDM.size()).stream().mapToDouble(Double::doubleValue).sum();
        double mSum = mDM.subList(Math.max(0,mDM.size()-period), mDM.size()).stream().mapToDouble(Double::doubleValue).sum();
        double pDI = atr>0 ? (pSum/period/atr)*100 : 0;
        double mDI = atr>0 ? (mSum/period/atr)*100 : 0;
        if (pDI + mDI == 0) return 0.0;
        double dx = Math.abs(pDI - mDI) / (pDI + mDI) * 100;
        return dx;
    }

    private double calculateCCI(List<Double> closes, List<Double> highs, List<Double> lows) {
        int period = 20;
        if (closes.size() < period) return 0.0;
        List<Double> tp = new ArrayList<>();
        for (int i=0;i<closes.size();i++) tp.add((closes.get(i)+highs.get(i)+lows.get(i))/3.0);
        double smaTP = calculateSMA(tp, period);
        double std = calculateStdDev(tp.subList(Math.max(0,tp.size()-period), tp.size()));
        if (std == 0) return 0.0;
        return (tp.get(tp.size()-1)-smaTP)/(0.015*std);
    }

    private double calculateSMA(List<Double> prices, int period) {
        if (prices==null || prices.isEmpty()) return 0.0;
        int start = Math.max(0, prices.size()-period);
        return prices.subList(start, prices.size()).stream().mapToDouble(Double::doubleValue).filter(d->!Double.isNaN(d)&&!Double.isInfinite(d)).average().orElse(0.0);
    }

    private double calculateEMAWithPeriod(List<Double> prices, int period) {
        if (prices==null || prices.size()<period) return 0.0;
        double mult = 2.0/(period+1);
        double ema = prices.subList(0, period).stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        for (int i=period;i<prices.size();i++) ema = ((prices.get(i)-ema)*mult)+ema;
        return ema;
    }

    private double calculateEMAWithPeriodUpTo(List<Double> prices, int period, int upToIndex) {
        if (upToIndex < 0) return 0.0;
        int seedStart = Math.max(0, upToIndex - period + 1);
        double seed = prices.subList(seedStart, Math.min(seedStart+period, upToIndex+1)).stream().mapToDouble(Double::doubleValue).average().orElse(prices.get(Math.min(upToIndex, prices.size()-1)));
        double mult = 2.0/(period+1);
        double ema = seed;
        for (int i = seedStart+period; i <= upToIndex; i++) if (i<prices.size()) ema = ((prices.get(i)-ema)*mult)+ema;
        return ema;
    }

    private double calculateEMAForSignal(List<Double> values, int period) {
        if (values==null || values.isEmpty()) return 0.0;
        if (values.size() < period) return values.get(values.size()-1);
        double mult = 2.0/(period+1);
        double ema = values.subList(0, period).stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        for (int i=period;i<values.size();i++) ema = ((values.get(i)-ema)*mult)+ema;
        return ema;
    }

    private double calculateWMA(List<Double> prices, int period) {
        if (prices==null || prices.size()<period) return 0.0;
        int start = Math.max(0, prices.size()-period);
        List<Double> sub = prices.subList(start, prices.size());
        double weighted = 0, wsum = 0;
        for (int i=0;i<sub.size();i++){ weighted += sub.get(i)*(i+1); wsum += (i+1); }
        return wsum==0?0:weighted/wsum;
    }

    private double[] calculateBollingerBandsCorrect(List<Double> prices, int period) {
        if (prices==null || prices.isEmpty()) return new double[]{0.0,0.0,0.0};
        int start = Math.max(0, prices.size()-period);
        List<Double> window = prices.subList(start, prices.size()).stream().filter(d->d!=null && !Double.isNaN(d) && !Double.isInfinite(d)).collect(Collectors.toList());
        if (window.isEmpty()) return new double[]{0.0,0.0,0.0};
        double mid = window.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double std = calculateStdDev(window);
        return new double[]{mid + 2*std, mid, mid - 2*std};
    }

    private double calculateVolumeMA(List<Double> volumes, int period) { return calculateSMA(volumes==null?Collections.emptyList():volumes, period); }

    private double calculateStdDev(List<Double> values) {
        if (values==null || values.isEmpty()) return 0.0;
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double var = values.stream().mapToDouble(v->Math.pow(v-mean,2)).average().orElse(0.0);
        return Math.sqrt(var);
    }

    private static class SignalResult { final String signal; final double confidence; SignalResult(String s,double c){ this.signal=s; this.confidence=c; } }

    private SignalResult generateSignalWithConfidence(double rsi, double macd, double macdSignal, double stochK, double stochD, double adx, double sma, double ema, double price, double wma) {
        double buy=0, sell=0;
        double wR=15, wM=20, wS=15, wA=10, wMA=25;
        double total = wR+wM+wS+wA+wMA;

        if (rsi<30) buy+=wR; else if (rsi>70) sell+=wR;
        double hist = macd - macdSignal;
        if (hist>0) buy+=wM; else if (hist<0) sell+=wM;
        if (stochK<20) buy+=wS; else if (stochK>80) sell+=wS;
        if (adx>25) { if (price> sma && price>ema) buy+=wA; else if (price<sma && price<ema) sell+=wA; }
        int maCount = 0; if (price> sma) maCount++; if (price>ema) maCount++; if (price> wma) maCount++;
        if (maCount>=2) buy+=wMA; else if (maCount==0) sell+=wMA;

        double max = Math.max(buy,sell);
        double confidence = Math.min(100.0, max/total *100.0);
        String sig = buy>sell ? "BUY" : (sell>buy ? "SELL" : "HOLD");
        return new SignalResult(sig, confidence);
    }
}