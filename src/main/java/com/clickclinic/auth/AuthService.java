package com.clickclinic.auth;

import com.clickclinic.auth.AuthDtos.AuthResponse;
import com.clickclinic.auth.AuthDtos.LoginRequest;
import com.clickclinic.auth.AuthDtos.RegisterRequest;
import com.clickclinic.security.JwtService;
import com.clickclinic.user.Role;
import com.clickclinic.user.User;
import com.clickclinic.user.UserRepository;
import java.util.Objects;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!Objects.equals(request.password(), request.confirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("Email is already registered");
        }

        User user = new User();
        user.setName(request.name());
        user.setEmail(request.email().toLowerCase());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setPhone(request.phone());
        user.setSpecialty(request.role() == Role.DOCTOR ? request.specialty() : null);
        user.setDepartment(request.role() == Role.NURSE ? request.department() : null);
        user.setShift(request.role() == Role.NURSE ? request.shift() : null);

        if (request.role() == Role.NURSE && request.supervisingDoctorId() != null) {
            User doctor = userRepository.findById(request.supervisingDoctorId())
                    .filter(candidate -> candidate.getRole() == Role.DOCTOR)
                    .orElseThrow(() -> new IllegalArgumentException("Supervising doctor not found"));
            user.setSupervisingDoctor(doctor);
        }

        User saved = userRepository.save(user);
        return response(saved);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));
        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        return response(user);
    }

    private AuthResponse response(User user) {
        return new AuthResponse(jwtService.generateToken(user), user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
