package com.example.session20_ex3.service;

import com.example.session20_ex3.dto.LoginRequest;
import com.example.session20_ex3.dto.LoginResponse;
import com.example.session20_ex3.dto.RefreshTokenRequest;
import com.example.session20_ex3.dto.RegisterRequest;
import com.example.session20_ex3.entity.AppUser;
import com.example.session20_ex3.entity.UserToken;
import com.example.session20_ex3.repository.AppUserRepository;
import com.example.session20_ex3.repository.UserTokenRepository;
import com.example.session20_ex3.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuthService {
    
    private final AppUserRepository appUserRepository;
    private final UserTokenRepository userTokenRepository;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    
    public AuthService(AppUserRepository appUserRepository, UserTokenRepository userTokenRepository, 
                       JwtUtil jwtUtil, AuthenticationManager authenticationManager, 
                       PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.userTokenRepository = userTokenRepository;
        this.jwtUtil = jwtUtil;
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
    }
    
    @Transactional
    public AppUser register(RegisterRequest registerRequest) {
        if (appUserRepository.existsByUsername(registerRequest.getUsername())) {
            throw new RuntimeException("Username already exists");
        }
        
        if (appUserRepository.existsByEmail(registerRequest.getEmail())) {
            throw new RuntimeException("Email already exists");
        }
        
        AppUser user = new AppUser(
            registerRequest.getUsername(),
            passwordEncoder.encode(registerRequest.getPassword()),
            registerRequest.getEmail()
        );
        
        return appUserRepository.save(user);
    }
    
    @Transactional
    public LoginResponse login(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
        );
        
        AppUser user = appUserRepository.findByUsername(loginRequest.getUsername())
            .orElseThrow(() -> new RuntimeException("User not found"));
        
        String accessToken = jwtUtil.generateAccessToken(user.getId().toString());
        String refreshToken = jwtUtil.generateRefreshToken(user.getId().toString());
        
        // Save refresh token to database
        LocalDateTime expiryDate = LocalDateTime.now().plusDays(3);
        UserToken userToken = new UserToken(refreshToken, expiryDate, user);
        userTokenRepository.save(userToken);
        
        return new LoginResponse(accessToken, refreshToken);
    }
    
    @Transactional
    public String refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        
        UserToken userToken = userTokenRepository.findByRefreshToken(refreshToken)
            .orElseThrow(() -> new RuntimeException("Invalid refresh token"));
        
        if (userToken.getIsRevoked() || userToken.getIsExpired()) {
            throw new RuntimeException("Refresh token is revoked or expired");
        }
        
        if (userToken.getExpiryDate().isBefore(LocalDateTime.now())) {
            userToken.setIsExpired(true);
            userTokenRepository.save(userToken);
            throw new RuntimeException("Refresh token has expired");
        }
        
        String username = jwtUtil.extractUsername(refreshToken);
        String newAccessToken = jwtUtil.generateAccessToken(username);
        
        return newAccessToken;
    }
    
    @Transactional
    public void logout(Long userId) {
        List<UserToken> tokens = userTokenRepository.findAllByUserId(userId);
        tokens.forEach(token -> {
            token.setIsRevoked(true);
            userTokenRepository.save(token);
        });
    }
}
