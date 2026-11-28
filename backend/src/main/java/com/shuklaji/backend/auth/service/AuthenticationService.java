package com.shuklaji.backend.auth.service;

import com.shuklaji.backend.auth.dto.request.SignUpRequest;
import com.shuklaji.backend.auth.dto.request.SigningRequest;
import com.shuklaji.backend.auth.dto.response.JwtAuthenticationResponse;
import com.shuklaji.backend.auth.entity.User;

public interface AuthenticationService {
    JwtAuthenticationResponse signup(SignUpRequest request);

    JwtAuthenticationResponse signing(SigningRequest request);

    JwtAuthenticationResponse signupOrSigninWithGitHub(String email, String username);

    User updateUser(String userEmail, SignUpRequest updatedUserData);
}
