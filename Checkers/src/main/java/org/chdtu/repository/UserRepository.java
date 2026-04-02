package org.chdtu.repository;

import org.chdtu.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Пошук користувача за іменем (для логіну)
    Optional<User> findByUsername(String username);

    // Топ-10 гравців для твого пункту "Рейтинг"
    java.util.List<User> findTop10ByOrderByRatingDesc();
}