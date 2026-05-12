package com.example.identity_service.config;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.identity_service.entity.Role;
import com.example.identity_service.entity.User;
import com.example.identity_service.repository.RoleRepository;
import com.example.identity_service.repository.UserRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Configuration
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j // để sử dụng log
public class ApplicationInitConfig {
    
    PasswordEncoder passwordEncoder;

    // Khi chạy chương trình: Nếu chưa có tk admin thì sẽ khởi tạo 1 tài khoản admin
    @Bean
    ApplicationRunner applicationRunner (UserRepository userRepository, RoleRepository roleRepository){
        return args -> {
            Role adminRole;
            Optional<Role> roleOptional = roleRepository.findById("ADMIN");
            if(roleOptional.isEmpty()){
                adminRole = Role.builder()
                    .name("ADMIN")
                    .description("You are admin")    
                    .build();
                roleRepository.save(adminRole);
                log.info("Role admin has been created");
            } else{
                adminRole = roleOptional.get();
            }
            if(userRepository.findByUsername("admin").isEmpty()){
                Set<Role> roles = new HashSet<>();
                roles.add(adminRole);
                User user = new User().builder()
                    .username("admin")
                    .password(passwordEncoder.encode("123456789"))
                    .roles(roles)    
                    .build();

                userRepository.save(user);
                log.warn("admin has been created with default");
            }
        };
    }

}
