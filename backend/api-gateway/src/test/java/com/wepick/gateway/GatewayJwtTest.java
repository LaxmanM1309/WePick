package com.wepick.gateway;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class GatewayJwtTest {
    private static final String SECRET="AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private final GatewayAuthFilter filter=new GatewayAuthFilter(SECRET,"wepick-user-service");
    String token(String issuer,String role,long delay,long id,byte[] bytes){
        return "Bearer "+Jwts.builder().subject("demo@example.test").issuer(issuer).claim("userId",id).claim("role",role)
            .expiration(new Date(System.currentTimeMillis()+delay)).signWith(Keys.hmacShaKeyFor(bytes),Jwts.SIG.HS256).compact();
    }
    @Test void validTokenAndRejections(){
        byte[] key=Base64.getDecoder().decode(SECRET);
        assertTrue(filter.valid(token("wepick-user-service","CUSTOMER",60000,1,key)));
        assertTrue(filter.valid(token("wepick-user-service","DRIVER",60000,2,key)));
        assertFalse(filter.valid(token("other-issuer","CUSTOMER",60000,1,key)));
        assertFalse(filter.valid(token("wepick-user-service","ADMIN",60000,1,key)));
        assertFalse(filter.valid(token("wepick-user-service","CUSTOMER",-10000,1,key)));
        assertFalse(filter.valid(token("wepick-user-service","CUSTOMER",60000,0,key)));
        byte[] wrong=key.clone();wrong[0]=1;
        assertFalse(filter.valid(token("wepick-user-service","CUSTOMER",60000,1,wrong)));
        assertFalse(filter.valid("Bearer malformed"));
        assertFalse(filter.valid(null));
    }
}
