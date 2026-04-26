package org.chdtu.repository;

import org.chdtu.entity.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface GameSessionRepository extends JpaRepository<GameSession, Long> {
    // Знайти активну гру, де чекають другого гравця
    Optional<GameSession> findFirstByActiveTrueAndBlackPlayerIdIsNull();
}