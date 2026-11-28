package com.shuklaji.backend.support;

import com.shuklaji.backend.auth.entity.Role;
import com.shuklaji.backend.auth.entity.User;

public class TestUtils {

    public static User createUserDto(String firstName, String lastName, String email, String password, Role role) {
        return User.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .password(password)
                .role(role)
                .build();
    }
}