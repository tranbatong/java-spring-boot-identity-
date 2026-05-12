package com.example.identity_service.dto.request;

import java.time.LocalDate;
import java.util.Set;

import com.example.identity_service.validator.DobConstraint;

import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserCreationRequest {

    @Size( min = 3, message = "USERNAME_INVALID")
    String username;

    @Size( min = 8, message = "PASSWORD_INVALID")
    String password;
    
    String firstName;
    String lastName;
    
    @DobConstraint(min = 18, message = "DOB_INVALID")
    LocalDate dob;
    Set<String> roles;
}
