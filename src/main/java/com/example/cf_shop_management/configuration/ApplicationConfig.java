package com.example.cf_shop_management.configuration;

import com.example.cf_shop_management.entity.Account;
import com.example.cf_shop_management.entity.Role;
import com.example.cf_shop_management.repository.AccountRepository;
import com.example.cf_shop_management.repository.RoleRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Slf4j
@Configuration
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ApplicationConfig {

    PasswordEncoder passwordEncoder;

    @Bean
    ApplicationRunner applicationRunner(AccountRepository accountRepository, RoleRepository roleRepository) {
        return args -> {
            String adminEmail = "admin@cfshop.com";

            if (accountRepository.findByEmail(adminEmail).isEmpty()) {
                // Tìm role ADMIN trong DB (sửa lại findById(1L) nếu RoleRepository chưa có findByName)
                Role adminRole = roleRepository.findByName("ADMIN")
                        .orElseThrow(() -> new RuntimeException("Không tìm thấy role ADMIN trong database"));

                Account admin = Account.builder()
                        .email(adminEmail)
                        .passwordHash(passwordEncoder.encode("Admin@123"))
                        .phone("0900000000")
                        .status("ACTIVE")
                        .role(adminRole)
                        .build();

                accountRepository.save(admin);
                log.info("Đã khởi tạo tài khoản Admin mặc định: {} / Admin@123", adminEmail);
            }
        };
    }
}