package com.example.cryptofullstack.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "CRYPTO_RECORD")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CryptoRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String symbol;

    @Column(name = "open_time")
    private LocalDateTime openTime;

    @Column(name = "open_price")
    private Double open;

    @Column(name = "high_price")
    private Double high;

    @Column(name = "low_price")
    private Double low;

    @Column(name = "close_price")
    private Double close;

    @Column(name = "volume")
    private Double volume;

    @Column(name = "quote_asset_volume")
    private Double quoteAssetVolume;

    @Column(name = "number_of_trades")
    private Integer numberOfTrades;

    @Column(name = "taker_buy_base_asset_volume")
    private Double takerBuyBaseAssetVolume;

    @Column(name = "taker_buy_quote_asset_volume")
    private Double takerBuyQuoteAssetVolume;

    @Column(name = "ignore_field")
    private String ignoreField;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "price_change")
    private Double priceChange;

    @Column(name = "price_change_percent")
    private Double priceChangePercent;

    // За компатибилност со старите кодови
    @Transient
    private String date;

    @Transient
    private String time;

    // ═══════════════════════════════════════════════════════
    // ✅ SETTER МЕТОДИ СО СТАРИ ИМИЊА (за компатибилност)
    // ═══════════════════════════════════════════════════════

    public void setOpenPrice(Double openPrice) {
        this.open = openPrice;
    }

    public void setHighPrice(Double highPrice) {
        this.high = highPrice;
    }

    public void setLowPrice(Double lowPrice) {
        this.low = lowPrice;
    }

    public void setClosePrice(Double closePrice) {
        this.close = closePrice;
    }

    // ═══════════════════════════════════════════════════════
    // ✅ GETTER МЕТОДИ СО СТАРИ ИМИЊА (за компатибилност)
    // ═══════════════════════════════════════════════════════

    public Double getOpenPrice() {
        return this.open;
    }

    public Double getHighPrice() {
        return this.high;
    }

    public Double getLowPrice() {
        return this.low;
    }

    public Double getClosePrice() {
        return this.close;
    }
}