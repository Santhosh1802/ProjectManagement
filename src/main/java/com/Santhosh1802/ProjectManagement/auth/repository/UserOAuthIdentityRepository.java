package com.Santhosh1802.ProjectManagement.auth.repository;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.entity.UserOAuthIdentity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserOAuthIdentityRepository extends JpaRepository<UserOAuthIdentity, UUID> {

    Optional<UserOAuthIdentity> findByProviderAndProviderUserId(String provider, String providerUserId);

    List<UserOAuthIdentity> findByUser(User user);

    boolean existsByProviderAndProviderUserId(String provider, String providerUserId);
}
