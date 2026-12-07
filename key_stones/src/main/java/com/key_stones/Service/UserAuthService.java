
package com.key_stones.Service;

import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.key_stones.DTO.AuthResponse;
import com.key_stones.DTO.ForgotPasswordDTO;
import com.key_stones.DTO.LoginRequestDTO;
import com.key_stones.DTO.RegisterRequestDTO;
import com.key_stones.DTO.ResetPasswordDTO;

import com.key_stones.ENUM.Role;

import com.key_stones.Entity.UserAuth;
import com.key_stones.Entity.Technician;
import com.key_stones.Entity.Customer;

import com.key_stones.Repository.UserAuthRepository;
import com.key_stones.Repository.TechnicianRepository;
import com.key_stones.Repository.CustomerRepository;

import com.key_stones.Security.EmailService;
import com.key_stones.Security.JWTTokenUtil;
import com.key_stones.Security.TokenKillService;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class UserAuthService {

    @Autowired
    private UserAuthRepository userRepo;

    @Autowired
    private TechnicianRepository technicianRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private JWTTokenUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailService emailService;

    @Autowired
    private TokenKillService tokenKillService;

    // REGISTER
    @Transactional
    public AuthResponse register(RegisterRequestDTO register) {

        if (register == null ||
                register.userEmail == null ||
                register.userEmail.isBlank() ||
                register.password == null ||
                register.password.isBlank() ||
                register.role == null) {

            throw new RuntimeException(
                    "Name, email, password and role are required"
            );
        }

        Optional<UserAuth> existingUser =
                userRepo.findByUserEmail(register.userEmail);

        if (existingUser.isPresent()) {
            throw new RuntimeException("User already exists");
        }

        // Create login account
        UserAuth user = new UserAuth();

        user.setFirstName(register.firstName);
        user.setLastName(register.lastName);
        user.setUserEmail(register.userEmail);
        user.setPassword(passwordEncoder.encode(register.password));
        user.setPhone(register.phone);
        user.setRole(register.role);

        UserAuth savedUser = userRepo.save(user);

        // Create corresponding profile
        if (savedUser.getRole() == Role.TECHNICIAN) {

            if (!technicianRepository.existsByEmail(savedUser.getUserEmail())) {

                Technician technician = new Technician();

                technician.setName(
                        savedUser.getFirstName() + " " +
                        savedUser.getLastName()
                );

                technician.setEmail(savedUser.getUserEmail());
                technician.setPhone(savedUser.getPhone());
                technician.setActive(true);

                technicianRepository.save(technician);
            }

        } else if (savedUser.getRole() == Role.CUSTOMER) {

            if (!customerRepository.existsByUserEmail(
                    savedUser.getUserEmail())) {

                Customer customer = new Customer();

                customer.setUserEmail(savedUser.getUserEmail());
                customer.setPhone(savedUser.getPhone());

                customer.setContactPerson(
                        savedUser.getFirstName() + " " +
                        savedUser.getLastName()
                );

                customer.setActive(true);

                customerRepository.save(customer);
            }
        }

        String token = jwtUtil.generateToken(savedUser);

        return new AuthResponse(
                token,
                "User registered successfully"
        );
    }

    // LOGIN
    public String login(LoginRequestDTO login) {

        UserAuth user = userRepo.findByUserEmail(login.userEmail)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!passwordEncoder.matches(
                login.password,
                user.getPassword())) {

            throw new RuntimeException("Invalid credentials");
        }

        return jwtUtil.generateToken(user);
    }

    // FORGOT PASSWORD
    public void forgotPassword(ForgotPasswordDTO forgotPassword) {

        UserAuth user = userRepo.findByUserEmail(
                forgotPassword.userEmail
        ).orElseThrow(() ->
                new RuntimeException("User not found"));

        String token = UUID.randomUUID().toString();

        user.setResetToken(token);

        user.setResetTokenExpire(
                new Date(System.currentTimeMillis() + 10 * 60 * 1000)
        );

        userRepo.save(user);

        System.out.println("Reset password: " + token);
    }

    // RESET PASSWORD
    public void resetPassword(ResetPasswordDTO resetPassword) {

        UserAuth user = userRepo.findByResetToken(
                resetPassword.token
        ).orElseThrow(() ->
                new RuntimeException("Invalid password token"));

        if (user.getResetTokenExpire() == null ||
                user.getResetTokenExpire().before(new Date())) {

            throw new RuntimeException("Reset password link expired");
        }

        user.setPassword(
                passwordEncoder.encode(resetPassword.newPassword)
        );

        user.setResetToken(null);
        user.setResetTokenExpire(null);

        userRepo.save(user);
    }

    // LOGOUT
    public String logout(HttpServletRequest request) {

        String header = request.getHeader("Authorization");

        String token = jwtUtil.extractToken(header);

        if (token != null) {
            tokenKillService.blockListToken(token);
        }

        return "Logged out successfully";
    }
}
