package com.workspace;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.*;
import org.springframework.messaging.simp.config.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.context.event.EventListener;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
@Configuration @EnableWebSocketMessageBroker
public class SocketConfig implements WebSocketMessageBrokerConfigurer {
 final JwtDecoder decoder;final Access access;final String origin;
 final Map<String,String> sessions=new ConcurrentHashMap<>();
 final Map<String,Map<String,Long>> subscriptions=new ConcurrentHashMap<>();
 public SocketConfig(JwtDecoder decoder,Access access,@Value("${app.origin}") String origin){this.decoder=decoder;this.access=access;this.origin=origin;}
 @Override public void registerStompEndpoints(StompEndpointRegistry registry){registry.addEndpoint("/ws").setAllowedOrigins(origin);}
 @Override public void configureMessageBroker(MessageBrokerRegistry registry){registry.enableSimpleBroker("/topic","/queue");registry.setApplicationDestinationPrefixes("/app");registry.setUserDestinationPrefix("/user");}
 @Override public void configureClientInboundChannel(ChannelRegistration registration){
  registration.interceptors(new ChannelInterceptor(){
   @Override public Message<?> preSend(Message<?> message,MessageChannel channel){
    var a=MessageHeaderAccessor.getAccessor(message,StompHeaderAccessor.class);if(a==null||a.getCommand()==null)return message;
    String session=a.getSessionId();
    if(a.getCommand()==StompCommand.CONNECT||a.getCommand()==StompCommand.STOMP){
     String h=a.getFirstNativeHeader("Authorization");if(h==null||!h.startsWith("Bearer "))throw new MessagingException("Authentication required");
     String token=h.substring(7);var jwt=decoder.decode(token);a.setUser(new JwtAuthenticationToken(jwt,List.of(),jwt.getSubject()));sessions.put(session,token);return message;
    }
    if(a.getCommand()==StompCommand.DISCONNECT)return message;
    String token=sessions.get(session);if(token==null)throw new MessagingException("Authentication required");
    long uid=Long.parseLong(decoder.decode(token).getSubject());
    if(a.getCommand()==StompCommand.SUBSCRIBE){
     String dest=a.getDestination();long wid=0;
     if(dest!=null&&dest.matches("/topic/workspaces/[0-9]+")){wid=Long.parseLong(dest.substring(dest.lastIndexOf('/')+1));if(!access.allowed(uid,wid))throw new MessagingException("Access denied");}
     else if(!"/user/queue/notifications".equals(dest))throw new MessagingException("Subscription denied");
     if(a.getSubscriptionId()==null)throw new MessagingException("Subscription id required");
     subscriptions.computeIfAbsent(session,k->new ConcurrentHashMap<>()).put(a.getSubscriptionId(),wid);
    }else if(a.getCommand()==StompCommand.UNSUBSCRIBE){
     var map=subscriptions.get(session);if(map!=null&&a.getSubscriptionId()!=null)map.remove(a.getSubscriptionId());
    }else if(a.getCommand()==StompCommand.SEND)throw new MessagingException("Use authenticated REST endpoints for writes");
    return message;
   }
  });
 }
 @Override public void configureClientOutboundChannel(ChannelRegistration registration){
  registration.interceptors(new ChannelInterceptor(){
   @Override public Message<?> preSend(Message<?> message,MessageChannel channel){
    var a=SimpMessageHeaderAccessor.wrap(message);if(a.getMessageType()!=SimpMessageType.MESSAGE)return message;
    try{
     String session=a.getSessionId(),sub=a.getSubscriptionId();if(session==null||sub==null)return null;
     var map=subscriptions.get(session);if(map==null||!map.containsKey(sub))return null;
     String token=sessions.get(session);if(token==null)return null;long uid=Long.parseLong(decoder.decode(token).getSubject());
     long wid=map.get(sub);return wid==0||access.allowed(uid,wid)?message:null;
    }catch(RuntimeException ex){return null;}
   }
  });
 }
 @EventListener public void disconnect(SessionDisconnectEvent event){sessions.remove(event.getSessionId());subscriptions.remove(event.getSessionId());}
}
