package com.wepick.tracking.config;
import com.wepick.tracking.ws.TrackingSocket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.*;
import java.util.Arrays;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final TrackingSocket socket;
    private final String[] origins;
    public WebSocketConfig(TrackingSocket socket,@Value("${wepick.cors.origins}")String origins){
        this.socket=socket;this.origins=Arrays.stream(origins.split(",")).map(String::strip).toArray(String[]::new);
    }
    @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry){
        registry.addHandler(socket,"/ws/tracking").setAllowedOrigins(origins);
    }
}
