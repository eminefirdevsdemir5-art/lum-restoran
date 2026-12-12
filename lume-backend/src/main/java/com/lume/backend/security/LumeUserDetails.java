package com.lume.backend.security;

import com.lume.backend.entity.User;
import com.lume.common.enums.RoleName;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public class LumeUserDetails implements UserDetails {

    private final Long userId;
    private final String username;
    private final String passwordHash;
    private final String fullName;
    private final RoleName primaryRole;
    private final boolean active;
    private final boolean locked;
    private final List<GrantedAuthority> authorities;

    public LumeUserDetails(User user) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.fullName = user.getFullName();
        this.active = user.isActive();
        this.locked = user.isAccountLocked() && user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now());
        this.primaryRole = user.getRoles().stream()
                .map(r -> r.getName())
                .findFirst()
                .orElse(RoleName.CUSTOMER);
        this.authorities = user.getRoles().stream()
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r.getName().name()))
                .toList();
    }

    public Long getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public RoleName getPrimaryRole() { return primaryRole; }

    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override public String getPassword() { return passwordHash; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return !locked; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return active; }
}
