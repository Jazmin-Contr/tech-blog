package com.tech_blog.prod.domain.services.ports;

import com.tech_blog.prod.application.dto.requests.auth.LoginRequest;
import com.tech_blog.prod.application.dto.requests.auth.RegisterRequest;
import com.tech_blog.prod.application.dto.responses.auth.LoginResponse;
import com.tech_blog.prod.application.dto.responses.users.UserResponse;

public interface IAuthServPort {
    LoginResponse login(LoginRequest loginRequest);
    UserResponse register(RegisterRequest registerRequest);
}