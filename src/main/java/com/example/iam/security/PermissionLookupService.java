package com.example.iam.security;

import com.example.iam.user.UserRepository;
import java.util.Set;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissionLookupService {
    private final UserRepository userRepository;

    public PermissionLookupService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Cacheable(cacheNames = "userPermissions", key = "#userId")
    @Transactional(readOnly = true)
    public Set<String> getPermissionCodes(UUID userId) {
        return userRepository.findPermissionCodesByUserId(userId);
    }

    @CacheEvict(cacheNames = "userPermissions", allEntries = true)
    public void evictAll() {
        // cache eviction hook
    }
}
