package com.example.identity_service.service;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.StringJoiner;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import com.example.identity_service.dto.request.AuthenticationRequest;
import com.example.identity_service.dto.request.IntrospectRequest;
import com.example.identity_service.dto.request.LogoutRequest;
import com.example.identity_service.dto.request.RefreshRequest;
import com.example.identity_service.dto.response.AuthenticationResponse;
import com.example.identity_service.dto.response.IntrospectResponse;
import com.example.identity_service.entity.InvalidatedToken;
import com.example.identity_service.entity.User;
import com.example.identity_service.exception.AppException;
import com.example.identity_service.exception.ErrorCode;
import com.example.identity_service.repository.InvalidatedTokenRepository;
import com.example.identity_service.repository.UserRepository;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.Payload;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthenticationService {
    UserRepository userRepository;
    InvalidatedTokenRepository invalidatedTokenRepository;

    @NonFinal
    @Value("${jwt.signerKey}") // đọc biến từ file yaml
    protected String SIGNER_KEY;

    @NonFinal
    @Value("${jwt.valid-duration}") // đọc biến từ file yaml
    protected long VALID_DURATION;

    @NonFinal
    @Value("${jwt.refreshable-duration}") // đọc biến từ file yaml
    protected long REFRESHABLE_DURATION;

    public AuthenticationResponse authenticate(AuthenticationRequest request){
        User user = userRepository.findByUsername(request.getUsername())
            .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(10);
        boolean authenticated = passwordEncoder.matches(request.getPassword(), user.getPassword());

        if (!authenticated)
            throw new AppException(ErrorCode.UNAUTHENTICATED);

        String token = generateToken(user);

        return AuthenticationResponse.builder()
            .token(token)
            .authenticated(authenticated)
            .build();
    }

    private String generateToken(User user){
        JWSHeader header = new JWSHeader(JWSAlgorithm.HS512); // header chứa thuật toán mã hoá

        // Tạo những data phù hợp để bỏ vào payload
        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .subject(user.getUsername()) // đại diện cho user đăng nhập là ai
                .issuer("tranbatong") // token này được issuer từ domain nào
                .issueTime(new Date()) //
                .expirationTime(new Date(
                    Instant.now().plus(VALID_DURATION, ChronoUnit.SECONDS).toEpochMilli() // thời gian hết hạn 
                ))
                .jwtID(UUID.randomUUID().toString())
                .claim("scope", buildScope(user))
                .build();
        
        // Tạo payload
        Payload payload = new Payload(jwtClaimsSet.toJSONObject());
        
        JWSObject jwsObject = new JWSObject(header, payload); // một jws object cần : header and Payload

        // Ký token
        try {
            jwsObject.sign(new MACSigner(SIGNER_KEY.getBytes()));
            return jwsObject.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException(e);
        }
    }

    // Build Scope Role
    private String buildScope(User user){
        StringJoiner stringJoiner = new StringJoiner(" ");
        if (!CollectionUtils.isEmpty(user.getRoles())) {
            user.getRoles().forEach(role ->{
                stringJoiner.add("ROLE_" + role.getName());
                if(!CollectionUtils.isEmpty(role.getPermissions()))
                role.getPermissions().forEach(permission ->
                    stringJoiner.add(permission.getName())
                );
            });
        }
        return stringJoiner.toString();
    }

    // Kiểm tra token có phải của mình hay không
    public IntrospectResponse introspect (IntrospectRequest request) throws JOSEException, ParseException{
        String token = request.getToken();

        // //Lấy khoá bí mật chuẩn bị để so sánh
        // JWSVerifier verifier =  new MACVerifier(SIGNER_KEY.getBytes());

        // // Cắt token ra làm 3 phần: header, payload, signature
        // SignedJWT signedJWT = SignedJWT.parse(token);

        // // Lấy thời gian xem token này còn tồn tại hay không
        // Date expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();

        // // Lấy header và payload cùng với khoá bí mật ở dòng 1 để kiểm chứng.
        // boolean verified = signedJWT.verify(verifier);
        try {
            verifyToken(token, false);
            return IntrospectResponse.builder()
                .valid(true)    
                .build();
        } catch (AppException err) {
            return IntrospectResponse.builder()
                .valid(false)    
                .build();
        }
    }

    // Logout 
    public void logout(LogoutRequest request) throws JOSEException, ParseException{
        SignedJWT signToken = verifyToken(request.getToken(), true);

        String jit = signToken.getJWTClaimsSet().getJWTID();
        Date expiryTime = signToken.getJWTClaimsSet().getExpirationTime();

        InvalidatedToken invalidatedToken = InvalidatedToken.builder()
                .id(jit)
                .expiryTime(expiryTime)
                .build();
        invalidatedTokenRepository.save(invalidatedToken);
    }
    private SignedJWT verifyToken(String token, boolean isRefresh) throws JOSEException, ParseException{
        //Lấy khoá bí mật chuẩn bị để so sánh
        JWSVerifier verifier =  new MACVerifier(SIGNER_KEY.getBytes());

        // Cắt token ra làm 3 phần: header, payload, signature
        SignedJWT signedJWT = SignedJWT.parse(token);

        // Lấy thời gian xem token này còn tồn tại hay không
        Date expiryTime = (isRefresh) 
                ? new Date(signedJWT.getJWTClaimsSet().getIssueTime()
                    .toInstant().plus(REFRESHABLE_DURATION, ChronoUnit.SECONDS).toEpochMilli()) 
                :signedJWT.getJWTClaimsSet().getExpirationTime();

        // Lấy header và payload cùng với khoá bí mật ở dòng 1 để kiểm chứng.
        boolean verified = signedJWT.verify(verifier);

        if (!(verified && expiryTime.after(new Date())))
            throw new AppException(ErrorCode.UNAUTHENTICATED);

        if ((invalidatedTokenRepository.existsById(signedJWT.getJWTClaimsSet().getJWTID())))
            throw new AppException(ErrorCode.UNAUTHENTICATED);

        return signedJWT;
    }
    // RefreshToken cho client
    public AuthenticationResponse refreshToken(RefreshRequest request) throws JOSEException, ParseException{
        SignedJWT signJWT = verifyToken(request.getToken(), true);

        String jit = signJWT.getJWTClaimsSet().getJWTID();
        Date expiryTime = signJWT.getJWTClaimsSet().getExpirationTime();

        InvalidatedToken invalidatedToken = InvalidatedToken.builder()
                .id(jit)
                .expiryTime(expiryTime)
                .build();
        invalidatedTokenRepository.save(invalidatedToken);

        String username = signJWT.getJWTClaimsSet().getSubject();
        
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));

        String token = generateToken(user);

        return AuthenticationResponse.builder()
            .token(token)
            .authenticated(true)
            .build();
    }
}
