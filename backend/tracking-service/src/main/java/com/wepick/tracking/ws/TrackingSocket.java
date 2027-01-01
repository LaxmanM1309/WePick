package com.wepick.tracking.ws;

import com.wepick.tracking.dto.LocationResponse;
import com.wepick.tracking.service.TrackingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TrackingSocket extends TextWebSocketHandler {
    private final TrackingService tracking;
    private final Map<String,Connection> clients=new ConcurrentHashMap<>();
    private static class Connection {
        final WebSocketSession socket;
        final Instant opened=Instant.now();
        long bookingId, lastId;
        String bearer;
        Connection(WebSocketSession socket){this.socket=socket;}
    }
    public TrackingSocket(TrackingService tracking){this.tracking=tracking;}
    @Override public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        session.setTextMessageSizeLimit(8192);
        if(clients.size()>=100){session.close(CloseStatus.POLICY_VIOLATION);return;}
        clients.put(session.getId(),new Connection(session));
    }
    /** First text frame: bookingId followed by a space and JWT. No token in URL/logs. */
    @Override protected void handleTextMessage(WebSocketSession session,TextMessage message) {
        var c=clients.get(session.getId()); if(c==null)return;
        synchronized(c){
            if(c.bearer!=null){close(c,CloseStatus.POLICY_VIOLATION);return;}
            try {
                String[] parts=message.getPayload().split(" ",2);
                if(parts.length!=2 || parts[1].isBlank()) throw new IllegalArgumentException();
                long id=Long.parseLong(parts[0]); if(id<=0)throw new IllegalArgumentException();
                String bearer="Bearer "+parts[1];
                var latest=tracking.latest(id,bearer); // remote ownership + JWT validation
                c.bookingId=id; c.bearer=bearer;
                session.sendMessage(new TextMessage("{\"type\":\"subscribed\"}"));
                if(latest.isPresent()) send(c,latest.get());
            } catch(Exception e){close(c,CloseStatus.POLICY_VIOLATION);}
        }
    }
    @Scheduled(fixedDelayString="${wepick.socket.interval-ms:2000}")
    public void broadcast(){
        for(var c:clients.values()) synchronized(c){
            if(!c.socket.isOpen()){clients.remove(c.socket.getId());continue;}
            if(c.bearer==null){
                if(c.opened.plusSeconds(10).isBefore(Instant.now()))close(c,CloseStatus.POLICY_VIOLATION);
                continue;
            }
            try {
                var latest=tracking.latest(c.bookingId,c.bearer);
                if(latest.isPresent() && latest.get().id()>c.lastId)send(c,latest.get());
            } catch(ResponseStatusException e){close(c,e.getStatusCode().value()==503?CloseStatus.SERVER_ERROR:CloseStatus.POLICY_VIOLATION);}
              catch(Exception e){close(c,CloseStatus.SERVER_ERROR);}
        }
    }
    private void send(Connection c,LocationResponse p)throws IOException{
        // All interpolated values are server-generated numbers, booleans and an ISO instant.
        c.socket.sendMessage(new TextMessage("{\"type\":\"location\",\"id\":"+p.id()+",\"bookingId\":"+p.bookingId()+
            ",\"latitude\":"+p.latitude()+",\"longitude\":"+p.longitude()+",\"recordedAt\":\""+p.recordedAt()+"\",\"simulated\":"+p.simulated()+"}"));
        c.lastId=p.id();
    }
    private void close(Connection c,CloseStatus status){clients.remove(c.socket.getId());try{c.socket.close(status);}catch(IOException ignored){}}
    @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status){clients.remove(session.getId());}
    @Override public void handleTransportError(WebSocketSession session,Throwable error){
        var c=clients.get(session.getId());if(c!=null)close(c,CloseStatus.SERVER_ERROR);
    }
}
