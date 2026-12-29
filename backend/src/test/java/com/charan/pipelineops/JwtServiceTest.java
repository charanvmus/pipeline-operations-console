package com.charan.pipelineops;
import com.charan.pipelineops.security.JwtService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class JwtServiceTest {
    private final JwtService jwt=new JwtService("test-secret-at-least-32-characters-long",60);
    @Test void issuedTokenVerifiesWithClaims(){
        String token=jwt.issue("operator","OPERATOR");
        var claims=jwt.verify(token);
        assertTrue(claims.isPresent());
        assertEquals("operator",claims.get().username());
        assertEquals("OPERATOR",claims.get().role());
    }
    @Test void tamperedTokenIsRejected(){
        String token=jwt.issue("admin","ADMIN");
        String tampered=token.substring(0,token.length()-2)+"xx";
        assertTrue(jwt.verify(tampered).isEmpty());
    }
    @Test void garbageTokenIsRejected(){assertTrue(jwt.verify("not-a-jwt").isEmpty());}
    @Test void shortSecretIsRejected(){
        assertThrows(IllegalArgumentException.class,()->new JwtService("short",60));}
}
