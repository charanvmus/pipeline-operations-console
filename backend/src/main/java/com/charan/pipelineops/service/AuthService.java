package com.charan.pipelineops.service;
import com.charan.pipelineops.dto.Dtos.*;
import com.charan.pipelineops.repository.AppUserRepository;
import com.charan.pipelineops.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
@Service
public class AuthService {
    private final AppUserRepository users; private final PasswordEncoder encoder;
    private final JwtService jwt; private final AuditService audit;
    public AuthService(AppUserRepository users,PasswordEncoder encoder,JwtService jwt,AuditService audit){
        this.users=users;this.encoder=encoder;this.jwt=jwt;this.audit=audit;}
    public LoginResponse login(LoginRequest req){
        var user=users.findByUsername(req.username())
            .filter(u->encoder.matches(req.password(),u.getPasswordHash()))
            .orElseThrow(()->{
                audit.record(req.username(),"LOGIN_FAILED","AppUser",null,"Failed login attempt");
                return new ApiExceptions.Unauthorized("Invalid username or password");});
        audit.record(user.getUsername(),"LOGIN_SUCCEEDED","AppUser",user.getId(),"Login succeeded");
        return new LoginResponse(jwt.issue(user.getUsername(),user.getRole().name()),
            user.getUsername(),user.getRole().name(),jwt.expirationMinutes());
    }
}
