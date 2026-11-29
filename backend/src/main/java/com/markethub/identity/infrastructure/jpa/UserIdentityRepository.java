
package com.markethub.identity.infrastructure.jpa;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserIdentityRepository
        extends JpaRepository<UserIdentityEntity, Long> {

    Optional<UserIdentityEntity> findByProviderAndProviderUserId(
            String provider,
            String providerUserId);

    Optional<UserIdentityEntity> findByUser_IdAndProvider(Long userId, String provider);

    boolean existsByProviderAndProviderUserId(
            String provider,
            String providerUserId);
}
