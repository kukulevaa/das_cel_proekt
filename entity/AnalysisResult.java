package com.example.cryptofullstack.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "ANALYSIS_RESULTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String symbol;

    @Column(name = "analyzed_at")
    private LocalDateTime analyzedAt;

    @Column(name = "rsi_1day")
    private Double rsi1Day;
    @Column(name = "rsi_7day")
    private Double rsi7Day;
    @Column(name = "rsi_30day")
    private Double rsi30Day;

    @Column(name = "macd_1day")
    private Double macd1Day;
    @Column(name = "macd_7day")
    private Double macd7Day;

    @Column(name = "signal_1day", length = 50)
    private String signal1Day;
    @Column(name = "signal_7day", length = 50)
    private String signal7Day;
    @Column(name = "signal_30day", length = 50)
    private String signal30Day;

    @Column(name = "lstm_prediction")
    private Double lstmPrediction;
    @Column(name = "lstm_confidence")
    private Double lstmConfidence;
    @Column(name = "lstm_period_days")
    private Integer lstmPeriodDays;

    @Column(name = "sentiment_score")
    private Double sentimentScore;
    @Column(name = "sentiment_count")
    private Integer sentimentCount;

    @Column(name = "active_addresses")
    private Double activeAddresses;
    @Column(name = "transaction_volume")
    private Double transactionVolume;
    @Column(name = "whale_transactions")
    private Integer whaleTransactions;

    @Column(name = "final_score")
    private Double finalScore;
    @Column(name = "recommendation", length = 255)
    private String recommendation;
    @Column(name = "confidence_level")
    private Double confidenceLevel;

    @Column(name = "status", length = 50)
    private String status;
    @Column(name = "error_message", length = 500)
    private String errorMessage;
}
