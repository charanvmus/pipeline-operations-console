package com.charan.pipelineops.security;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
/** Minimal HS256 JWT issuer/verifier (JDK crypto only). Demo-grade: one shared secret, no key rotation or revocation. */
@Service
public class JwtService {
    private final byte[] secret;
    private final long expirationMinutes;
    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-minutes}") long expirationMinutes){
        if(secret==null||secret.length()<32) throw new IllegalArgumentException("JWT secret must be at least 32 characters");
        this.secret=secret.getBytes(StandardCharsets.UTF_8); this.expirationMinutes=expirationMinutes;
    }
    public record Claims(String username,String role,long expiresAtEpochSeconds){}
    public long expirationMinutes(){return expirationMinutes;}
    public String issue(String username,String role){
        long exp=Instant.now().getEpochSecond()+expirationMinutes*60;
        String header=b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload=b64("{\"sub\":\""+escape(username)+"\",\"role\":\""+escape(role)+"\",\"exp\":"+exp+"}");
        String unsigned=header+"."+payload;
        return unsigned+"."+b64bytes(sign(unsigned));
    }
    public Optional<Claims> verify(String token){
        try{
            String[] parts=token.split("\\.");
            if(parts.length!=3) return Optional.empty();
            String unsigned=parts[0]+"."+parts[1];
            byte[] expected=sign(unsigned);
            byte[] actual=Base64.getUrlDecoder().decode(parts[2]);
            if(!java.security.MessageDigest.isEqual(expected,actual)) return Optional.empty();
            String json=new String(Base64.getUrlDecoder().decode(parts[1]),StandardCharsets.UTF_8);
            String sub=extract(json,"sub"); String role=extract(json,"role");
            long exp=Long.parseLong(extractNumber(json,"exp"));
            if(sub==null||role==null||exp<Instant.now().getEpochSecond()) return Optional.empty();
            return Optional.of(new Claims(sub,role,exp));
        }catch(Exception e){return Optional.empty();}
    }
    private byte[] sign(String data){
        try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));}
        catch(Exception e){throw new IllegalStateException(e);}
    }
    private static String b64(String s){return b64bytes(s.getBytes(StandardCharsets.UTF_8));}
    private static String b64bytes(byte[] b){return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
    private static String escape(String s){return s.replace("\\","\\\\").replace("\"","\\\"");}
    private static String extract(String json,String key){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("\""+key+"\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find()?m.group(1):null;
    }
    private static String extractNumber(String json,String key){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("\""+key+"\"\\s*:\\s*(\\d+)").matcher(json);
        return m.find()?m.group(1):"0";
    }
}
