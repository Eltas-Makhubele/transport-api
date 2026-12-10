package com.makhubele.transportapi.auth;

import com.makhubele.transportapi.user.Role;

public record UserResponse(Long id, String fullName, String email, Role role) {}