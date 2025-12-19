package com.tech_blog.prod.domain.services.adapters;

import com.tech_blog.prod.application.dto.requests.auth.LoginRequest;
import com.tech_blog.prod.application.dto.requests.auth.RegisterRequest;
import com.tech_blog.prod.application.dto.responses.auth.LoginResponse;
import com.tech_blog.prod.application.dto.responses.users.UserResponse;
import com.tech_blog.prod.domain.services.ports.IAuthServPort;
import com.tech_blog.prod.infrastructure.database.entities.UserEntity;
import com.tech_blog.prod.infrastructure.database.repositories.IUserRepository;
import com.tech_blog.prod.infrastructure.security.jwt.port.IJwtServPort;
import com.tech_blog.prod.infrastructure.security.user.AuthUserDetails;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthServAdapter implements IAuthServPort {
    // Inyeccion de dependencias
    private final AuthenticationManager iAuthenticationManager;
    private final IJwtServPort iJwtServPort;
    private final IUserRepository iUserRepository;
    private final BCryptPasswordEncoder encoder;

    // Constructor
    public AuthServAdapter(AuthenticationManager iAuthenticationManager, IJwtServPort iJwtServPort,
                           IUserRepository iUserRepository, BCryptPasswordEncoder encoder) {
        this.iAuthenticationManager = iAuthenticationManager;
        this.iJwtServPort = iJwtServPort;
        this.iUserRepository = iUserRepository;
        this.encoder = encoder;
    }


    @Override
    public LoginResponse login(LoginRequest loginRequest) {

        Authentication auth = iAuthenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.username(), loginRequest.password())
        );

        AuthUserDetails principal = (AuthUserDetails) auth.getPrincipal();

        String token = iJwtServPort.generateToken(
                principal.getUserId(),
                principal.getUsername(),
                principal.getAuthorities()
        );

        return new LoginResponse("Bearer", token);
    }

    @Override
    public UserResponse register(RegisterRequest registerRequest) {
        String username = registerRequest.username().trim();
        String email = registerRequest.email().trim();

        if (iUserRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists: " + username);
        }
        if (iUserRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already exists: " + email);
        }

        UserEntity userEntity = new UserEntity();
        userEntity.setUsername(username);
        userEntity.setEmail(email);
        userEntity.setPasswordHash(encoder.encode(registerRequest.password()));
        userEntity.setIsUser(true);
        userEntity.setIsAdmin(false);
        userEntity.setIsSuperadmin(false);
        userEntity.setCreatedAt(LocalDateTime.now());
        userEntity.setUpdatedAt(null);

        userEntity = iUserRepository.save(userEntity);

        return new UserResponse(
                userEntity.getId(),
                userEntity.getUsername(),
                userEntity.getEmail(),
                userEntity.getIsUser(),
                userEntity.getIsAdmin(),
                userEntity.getIsSuperadmin(),
                userEntity.getCreatedAt(),
                userEntity.getUpdatedAt()
        );
    }
}