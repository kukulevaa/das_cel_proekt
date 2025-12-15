package com.example.cryptofullstack.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "technical_indicator")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TechnicalIndicator {

    @Id
    @GeneratedValue(strategy = GenerationType. IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String timeframe; // D, W, M

    @Column(nullable = false)
    private LocalDateTime timestamp;

    // ==================== ОСЦИЛАТОРИ ====================
    private Double rsi;              // Relative Strength Index
    private Double macd;             // MACD Line
    private Double macdSignal;       // MACD Signal Line
    private Double macdHistogram;    // MACD Histogram
    private Double stochastic;       // Stochastic %K
    private Double stochasticD;      // Stochastic %D
    private Double adx;              // Average Directional Index
    private Double cci;              // Commodity Channel Index

    // ==================== MOVING AVERAGES ====================
    private Double sma;              // Simple Moving Average (20)
    private Double ema;              // Exponential Moving Average (20)
    private Double wma;              // Weighted Moving Average (20)
    private Double bollingerUpper;   // Bollinger Band Upper
    private Double bollingerMiddle;  // Bollinger Band Middle (SMA)
    private Double bollingerLower;   // Bollinger Band Lower
    private Double volumeMA;         // Volume Moving Average

    // ==================== СИГНАЛИ И ДОКОЛНИТЕЛНИ ====================
    private Double currentPrice;
    private String signal;           // BUY, SELL, HOLD
    private Integer dataPoints;      // Број на користени податоци

    @Column(columnDefinition = "LONGTEXT")
    private String analysisDetails;  // JSON со детали
}