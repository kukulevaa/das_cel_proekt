package com.example.cryptofullstack.repository;

import com.example.cryptofullstack.entity.AnalysisResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AnalysisResultRepository extends JpaRepository<AnalysisResult, Long> {
    Optional<AnalysisResult> findTopBySymbolOrderByAnalyzedAtDesc(String symbol);
    List<AnalysisResult> findBySymbolOrderByAnalyzedAtDesc(String symbol);
    List<AnalysisResult> findByStatusOrderByAnalyzedAtDesc(String status);
    List<AnalysisResult> findByAnalyzedAtBetweenOrderByAnalyzedAtDesc(LocalDateTime startDate, LocalDateTime endDate);

    @Query("SELECT DISTINCT a.symbol FROM AnalysisResult a ORDER BY a.symbol")
    List<String> findAllUniqueSymbols();

    @Query(value = "SELECT * FROM ANALYSIS_RESULTS WHERE status = 'COMPLETED' ORDER BY final_score DESC LIMIT ?1", nativeQuery = true)
    List<AnalysisResult> findTopSymbolsByScore(int limit);

    @Query("SELECT a FROM AnalysisResult a WHERE a.status = 'COMPLETED' AND a.recommendation LIKE '%BUY%' ORDER BY a.finalScore DESC")
    List<AnalysisResult> findBuyRecommendations();

    Long countByStatus(String status);
}
