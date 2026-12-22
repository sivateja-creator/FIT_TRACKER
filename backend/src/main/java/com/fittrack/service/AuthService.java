package com.fittrack.service;

import com.fittrack.dto.AuthDtos.*;
import com.fittrack.entity.EntityStatus;
import com.fittrack.entity.Member;
import com.fittrack.entity.Role;
import com.fittrack.entity.UserAccount;
import com.fittrack.exception.ConflictException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.MemberRepository;
import com.fittrack.repository.UserAccountRepository;
import com.fittrack.security.JwtUtil;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userRepo;
    private final MemberRepository memberRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserAccountRepository userRepo,
            MemberRepository memberRepo,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil) {
        this.authenticationManager = authenticationManager;
        this.userRepo = userRepo;
        this.memberRepo = memberRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        UserAccount user = userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getMember() != null ? user.getMember().getId() : null,
                user.getTrainer() != null ? user.getTrainer().getId() : null
        );
    }

    @Transactional
    public AuthResponse registerMember(RegisterMemberRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepo.existsByEmailIgnoreCase(email) || memberRepo.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with email " + email + " already exists");
        }

        Member member = new Member();
        member.setFullName(request.fullName().trim());
        member.setEmail(email);
        member.setPhone(request.phone().trim());
        member.setGender(request.gender());
        member.setJoiningDate(LocalDate.now());
        member.setStatus(EntityStatus.ACTIVE);
        member = memberRepo.save(member);

        UserAccount user = new UserAccount();
        user.setFullName(member.getFullName());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.MEMBER);
        user.setMember(member);
        user.setActive(true);
        user = userRepo.save(user);

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(
                token,
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                member.getId(),
                null
        );
    }

    public UserSummary getCurrentUserSummary(String email) {
        UserAccount user = userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        return new UserSummary(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getMember() != null ? user.getMember().getId() : null,
                user.getTrainer() != null ? user.getTrainer().getId() : null
        );
    }
}
