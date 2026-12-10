package com.workspace;
import org.springframework.stereotype.Component;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.support.*;
import static com.workspace.Model.*;
import java.util.Map;
import java.util.UUID;
@Component
public class Events {
 final SimpMessagingTemplate broker;
 private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(Events.class);
 public Events(SimpMessagingTemplate broker){this.broker=broker;}
 private void after(Runnable r){
  if(TransactionSynchronizationManager.isActualTransactionActive())TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){try{r.run();}catch(RuntimeException e){log.warn("Realtime delivery failed after commit; clients can resync",e);}}});
  else r.run();
 }
 public void workspace(long wid,String kind){var payload=Map.of("eventId",UUID.randomUUID().toString(),"kind",kind);after(()->broker.convertAndSend("/topic/workspaces/"+wid,payload));}
 public void personal(long uid){var payload=Map.of("eventId",UUID.randomUUID().toString(),"kind","NOTIFICATION");after(()->broker.convertAndSendToUser(Long.toString(uid),"/queue/notifications",payload));}
}
