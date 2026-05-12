package com.example.identity_service.config;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
// import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
// import org.springframework.security.oauth2.jwt.JwtDecoder;
// import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;


@Configuration // annotation định nghĩa là config
@EnableWebSecurity // 
@EnableMethodSecurity // dùng annotation này để dùng phân quền method (thử trong phần lấy all user trong user service)
public class SecurityConfig {


    private final String[] PUBLIC_ENDPOINT = {"/users", "/auth/login", "/auth/introspect","/auth/logout", "/auth/refresh"};

    @Autowired
    private CustomJwtDecoder customJwtDecoder;

    // Cấu hình config để cho tất cả đều truy cập vào các endpoint được liệt kê ở dưới
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity httpSecurity) throws Exception {
        // Mở public các endpoint đã được liệt kê trong PUBLIC_ENDPOINT
        httpSecurity.authorizeHttpRequests(request -> 
            request.requestMatchers(HttpMethod.POST, PUBLIC_ENDPOINT).permitAll()
            
            // Thay vì phân quyền trong các endpoint có thể phân quyền trong từng method
                    // .requestMatchers(HttpMethod.GET, "/users")
                    // .hasRole(Role.ADMIN.name())
            // Ở đây commit nó lại để thử phân quyền cho hàm lấy all user bằng role admin

                .anyRequest().authenticated());
        
        //Hàm xác thực token để có thể truy cập vào các endpoint
        httpSecurity.oauth2ResourceServer(oauth2 ->
            oauth2.jwt(jwtConfigurer -> jwtConfigurer.decoder(customJwtDecoder) // Giải mã token đã gửi
                                        .jwtAuthenticationConverter(jwtAuthenticationConverter())) // convert từ mặc định thành cái của mình
                                        .authenticationEntryPoint(new JwtAuthenticationEntryPoint()) // Bắt lỗi khi jwt không hợp lệ
        );
        
        // Tắt crsf mặc định của spring security
        httpSecurity.csrf(AbstractHttpConfigurer::disable);
        
        return httpSecurity.build();
    }

    // Hàm này để convert từ SCOPE sang ROLE cho nó quen thuộc
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter(){
        // 1. Khởi tạo công cụ chuyên bóc tách và chuyển đổi danh sách quyền (Authorities) từ token JWT
        JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
        // Ta truyền vào chuỗi rỗng ("") để yêu cầu hệ thống: "Trong token viết quyền là gì thì lấy y nguyên như vậy, không thêm thắt gì cả".
        jwtGrantedAuthoritiesConverter.setAuthorityPrefix("");

        // 3. Khởi tạo bộ chuyển đổi xác thực tổng thể cho JWT (quản lý cả user, token và quyền)
        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        // 4. Lắp ráp công cụ bóc tách quyền (đã cấu hình ở bước 2) vào bộ chuyển đổi tổng thể
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter);
        return jwtAuthenticationConverter;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    // // Hàm giải mã token 
    // @Bean
    // JwtDecoder jwtDecoder(){
    //     // Cung cấp signature và thuật toán đã mã khoá để giải mã
    //     SecretKeySpec secretKeySpec = new SecretKeySpec(signerKey.getBytes(), "HS512");
    //     // Bước 2: Trả về "Cỗ máy giải mã" đã được nạp sẵn chìa khóa ở trên. 
    //     // Lát nữa Spring Security sẽ tự động dùng cỗ máy này để kiểm tra Token thật/giả.
    //     return NimbusJwtDecoder
    //         .withSecretKey(secretKeySpec)
    //         .macAlgorithm(MacAlgorithm.HS512)
    //         .build();
    // }
}