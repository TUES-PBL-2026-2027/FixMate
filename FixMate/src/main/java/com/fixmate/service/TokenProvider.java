package com.fixmate.service;

import com.fixmate.domain.User;

public interface TokenProvider {

    IssuedToken generateToken(User user);

    Long extractUserId(String token);
}
