package com.example.cryptofullstack.repository;


import com.example.cryptofullstack.model.CryptoRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CryptoRecordRepository extends JpaRepository<CryptoRecord, Long> {

    // ✅ НОВA МЕТОДA ЗА BATCH АНАЛИЗА
    List<CryptoRecord> findBySymbol(String symbol);

    // Постоечки методи (ако ги имаш)
    @Query("SELECT DISTINCT c.symbol FROM CryptoRecord c ORDER BY c.symbol")
    List<String> getAllUniqueSymbols();

    // Опционално - други корисни методи
    List<CryptoRecord> findBySymbolOrderByOpenTimeDesc(String symbol);

    Optional<CryptoRecord> findTopBySymbolOrderByOpenTimeDesc(String symbol);

    List<CryptoRecord> findBySymbolAndOpenTimeBetween(String symbol, LocalDateTime start, LocalDateTime end);

    Long countBySymbol(String symbol);
}