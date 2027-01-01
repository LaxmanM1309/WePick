package com.wepick.gateway;

import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.net.*;
import java.net.http.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT, properties="wepick.jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
class GatewayApiTest {
    private static final String SECRET="AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";
    private static final HttpServer upstream=startServer();
    @LocalServerPort int port;
    static HttpServer startServer(){
        try{
            var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            server.createContext("/",exchange->{
                byte[] body=(exchange.getRequestURI().getPath()+"|"+(exchange.getRequestHeaders().containsKey("Authorization"))+"|"+
                    (exchange.getRequestHeaders().containsKey("X-WePick-Internal-Secret"))).getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200,body.length);
                try(var out=exchange.getResponseBody()){out.write(body);}
            });
            server.start();return server;
        }catch(Exception e){throw new RuntimeException(e);}
    }
    @DynamicPropertySource static void urls(DynamicPropertyRegistry r){
        for(String service:List.of("user","booking","driver","tracking"))
            r.add("wepick."+service+".url",()->"http://127.0.0.1:"+upstream.getAddress().getPort());
    }
    @AfterAll static void stop(){upstream.stop(0);}
    String jwt(long duration){
        return Jwts.builder().subject("test@example.test").issuer("wepick-user-service")
            .claim("userId",21L).claim("role","CUSTOMER").expiration(new Date(System.currentTimeMillis()+duration))
            .signWith(Keys.hmacShaKeyFor(Base64.getDecoder().decode(SECRET)),Jwts.SIG.HS256).compact();
    }
    HttpResponse<String> send(String method,String path,String token,boolean cors)throws Exception{
        var r=HttpRequest.newBuilder(URI.create("http://localhost:"+port+path)).header("X-WePick-Internal-Secret","untrusted");
        if(token!=null)r.header("Authorization","Bearer "+token);
        if(cors)r.header("Origin","http://localhost:5173").header("Access-Control-Request-Method","GET").header("Access-Control-Request-Headers","authorization");
        return HttpClient.newHttpClient().send(r.method(method,HttpRequest.BodyPublishers.noBody()).build(),HttpResponse.BodyHandlers.ofString());
    }
    @Test void publicLoginProtectedRoutesAndInternalHeader()throws Exception{
        assertThat(send("POST","/api/users/login",null,false).statusCode()).isEqualTo(200);
        assertThat(send("GET","/api/bookings/my",null,false).statusCode()).isEqualTo(401);
        assertThat(send("GET","/api/bookings/my",jwt(-10000),false).statusCode()).isEqualTo(401);
        assertThat(send("GET","/api/bookings/my",jwt(60000),false).body()).isEqualTo("/api/bookings/my|true|false");
        assertThat(send("GET","/api/drivers/me",jwt(60000),false).body()).isEqualTo("/api/drivers/me|true|false");
        assertThat(send("GET","/api/tracking/1/latest",jwt(60000),false).body()).isEqualTo("/api/tracking/1/latest|true|false");
        assertThat(send("GET","/internal/drivers/reserve",jwt(60000),false).statusCode()).isEqualTo(404);
    }
    @Test void preflight()throws Exception{
        var response=send("OPTIONS","/api/bookings/my",null,true);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Access-Control-Allow-Origin")).hasValue("http://localhost:5173");
    }
}
