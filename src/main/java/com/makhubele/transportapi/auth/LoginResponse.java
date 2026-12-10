package com.makhubele.transportapi.auth;

public record LoginResponse(String token, UserResponse user) {}