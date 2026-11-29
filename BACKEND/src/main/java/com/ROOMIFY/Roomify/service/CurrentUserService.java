package com.ROOMIFY.Roomify.service;

import com.ROOMIFY.Roomify.model.Room;
import com.ROOMIFY.Roomify.model.User;
import com.ROOMIFY.Roomify.model.UserRole;
import com.ROOMIFY.Roomify.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Central helper for resolving the authenticated user from the JWT security context
 * and performing ownership / role checks. Controllers must never trust user IDs that
 * arrive in the path, query string or request body without checking them here.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Returns the authenticated user, or {@code null} for anonymous requests. */
    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        String email = auth.getName();
        if (email == null || email.isBlank()) {
            return null;
        }
        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> userRepository.findByEmail(email).orElse(null));
    }

    public boolean isAdmin(User user) {
        return user != null
                && (UserRole.ADMIN.equals(user.getRole()) || UserRole.SUPER_ADMIN.equals(user.getRole()));
    }

    /** True when the user is the given account holder or an administrator. */
    public boolean isSelfOrAdmin(User user, Long targetUserId) {
        if (user == null) {
            return false;
        }
        return isAdmin(user) || (targetUserId != null && targetUserId.equals(user.getId()));
    }

    /** True when the user owns the room, is its assigned dalali, or is an administrator. */
    public boolean canManageRoom(User user, Room room) {
        if (user == null || room == null) {
            return false;
        }
        if (isAdmin(user)) {
            return true;
        }
        Long uid = user.getId();
        return (room.getPostedBy() != null && room.getPostedBy().equals(uid))
                || (room.getDalaliId() != null && room.getDalaliId().equals(uid));
    }
}
