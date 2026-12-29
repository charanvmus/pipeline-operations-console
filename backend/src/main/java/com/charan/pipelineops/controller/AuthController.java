package com.charan.pipelineops.controller;
import com.charan.pipelineops.dto.Dtos.*;
import com.charan.pipelineops.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;
    public AuthController(AuthService auth){this.auth=auth;}
    @PostMapping("/login") public LoginResponse login(@Valid @RequestBody LoginRequest req){return auth.login(req);}
}
