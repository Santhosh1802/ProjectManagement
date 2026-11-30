package com.Santhosh1802.ProjectManagement.auth.repository;

import com.Santhosh1802.ProjectManagement.auth.entity.EmailVerificationToken;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {

    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);

    Optional<EmailVerificationToken> findByUserAndOtpHash(User user, String otpHash);

    @Modifying
    @Query("UPDATE EmailVerificationToken t SET t.used = true WHERE t.user = :user AND t.used = false")
    void invalidateAllActiveTokensForUser(@Param("user") User user);

    long countByUserAndCreatedAtAfter(User user, Instant timestamp);
}
