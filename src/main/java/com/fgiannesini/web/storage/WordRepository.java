package com.fgiannesini.web.storage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface WordRepository extends JpaRepository<WordDao, Long> {

    @Query(value = """
            SELECT *
            FROM word w
            WHERE w.sm_repetitions < :masteryRepetitions
              AND (w.next_review is null or w.next_review <= :now)
              AND w.translation <> ALL (:excluded)
            ORDER BY w.next_review, w.checked_count DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<WordDao> getTopOrderByNextReview(@Param("limit") int limit, @Param("now") LocalDateTime now, @Param("masteryRepetitions") int masteryRepetitions, @Param("excluded") String[] excluded);

    // Bulk delete: deleteAllById would load every entity and delete them one by one
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM WordDao w WHERE w.id IN :ids")
    void deleteByIdIn(@Param("ids") Collection<Long> ids);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            UPDATE WordDao w
            SET w.checkedCount = :checkedCount, w.nextReview = :nextReview, w.smRepetitions = :smRepetitions,
                w.easeFactor = :easeFactor, w.intervalDays = :intervalDays
            WHERE w.id = :id
            """)
    void updateProgress(@Param("id") long id, @Param("checkedCount") int checkedCount,
                        @Param("nextReview") LocalDateTime nextReview, @Param("smRepetitions") int smRepetitions,
                        @Param("easeFactor") float easeFactor, @Param("intervalDays") int intervalDays);

    List<WordCardProjection> findAllProjectedBy();

    long countByNextReviewIsNull();

    // To confirm: SM-2 has started (at least one repetition) and the word is not mastered yet
    @Query("SELECT COUNT(w) FROM WordDao w WHERE w.smRepetitions > 0 AND w.smRepetitions < :masteryRepetitions")
    long countWordsToConfirm(@Param("masteryRepetitions") int masteryRepetitions);
}
