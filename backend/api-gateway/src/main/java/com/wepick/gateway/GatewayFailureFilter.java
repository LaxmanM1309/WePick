package com.wepick.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.concurrent.TimeoutException;

@Component
class GatewayFailureFilter implements GlobalFilter, Ordered {
    @Override public int getOrder(){return -10;}
    @Override public Mono<Void> filter(ServerWebExchange exchange,GatewayFilterChain chain){
        return chain.filter(exchange).onErrorResume(error->{
            if(exchange.getResponse().isCommitted())return Mono.error(error);
            for(Throwable problem=error;problem!=null;problem=problem.getCause()){
                if(problem instanceof TimeoutException ||
                   (problem instanceof ResponseStatusException ex && ex.getStatusCode().value()==504))
                    return GatewayAuthFilter.error(exchange,HttpStatus.GATEWAY_TIMEOUT,"Upstream request timed out; refresh before retrying");
                if(problem instanceof ConnectException || problem instanceof UnknownHostException)
                    return GatewayAuthFilter.error(exchange,HttpStatus.SERVICE_UNAVAILABLE,"Upstream service unavailable");
            }
            return Mono.error(error);
        });
    }
}
