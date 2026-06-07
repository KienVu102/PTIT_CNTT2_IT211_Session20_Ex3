package com.example.session20_ex3.repository;

import com.example.session20_ex3.entity.UserToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserTokenRepository extends JpaRepository<UserToken, Long> {
    Optional<UserToken> findByRefreshToken(String refreshToken);
    List<UserToken> findAllByUserId(Long userId);
    void deleteByRefreshToken(String refreshToken);
}
