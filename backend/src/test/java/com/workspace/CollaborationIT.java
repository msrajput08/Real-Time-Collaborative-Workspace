package com.workspace;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"app.jwt-secret=integration-test-secret-not-for-deployment-123456789","app.origin=http://localhost:5173","spring.jpa.hibernate.ddl-auto=create-drop","app.storage=target/test-storage"})
@AutoConfigureTestRestTemplate
class CollaborationIT {
 @DynamicPropertySource static void database(DynamicPropertyRegistry registry){
  registry.add("spring.datasource.url",()->System.getenv().getOrDefault("TEST_DB_URL","jdbc:h2:mem:workspace;MODE=MySQL;DB_CLOSE_DELAY=-1"));
  registry.add("spring.datasource.username",()->System.getenv().getOrDefault("TEST_DB_USER","sa"));
  registry.add("spring.datasource.password",()->System.getenv().getOrDefault("TEST_DB_PASSWORD",""));
 }
 @Autowired TestRestTemplate rest;@LocalServerPort int port;
 record Session(String token,long id){}
 @SuppressWarnings("unchecked") Map<String,Object> call(Session s,HttpMethod method,String path,Object body,int expected){
  var h=new HttpHeaders();if(s!=null)h.setBearerAuth(s.token);h.setContentType(MediaType.APPLICATION_JSON);
  var response=rest.exchange("http://localhost:"+port+"/api"+path,method,new HttpEntity<>(body,h),Map.class);
  assertEquals(expected,response.getStatusCode().value(),path+" "+response.getBody());return response.getBody();
 }
 @SuppressWarnings("unchecked") List<Map<String,Object>> list(Session s,String path){
  var h=new HttpHeaders();h.setBearerAuth(s.token);var r=rest.exchange("http://localhost:"+port+"/api"+path,HttpMethod.GET,new HttpEntity<>(h),List.class);assertEquals(200,r.getStatusCode().value(),path);return r.getBody();
 }
 long id(Map<String,Object> map){return ((Number)map.get("id")).longValue();}
 long version(Map<String,Object> map){return ((Number)map.get("version")).longValue();}
 @SuppressWarnings("unchecked") Session register(String name){
  var result=call(null,HttpMethod.POST,"/auth/register",Map.of("name",name,"email",name.toLowerCase()+UUID.randomUUID()+"@example.test","password","password123"),201);
  return new Session((String)result.get("token"),id((Map<String,Object>)result.get("user")));
 }
 StompSession connect(WebSocketStompClient client,Session s)throws Exception{
  var headers=new StompHeaders();headers.set("Authorization","Bearer "+s.token);
  var handshake=new WebSocketHttpHeaders();handshake.setOrigin("http://localhost:5173");
  return client.connectAsync("ws://localhost:"+port+"/ws",handshake,headers,new StompSessionHandlerAdapter(){}).get(10,TimeUnit.SECONDS);
 }
 BlockingQueue<Map<?,?>> subscribe(StompSession session,String dest){
  var q=new LinkedBlockingQueue<Map<?,?>>();session.subscribe(dest,new StompFrameHandler(){
   public Type getPayloadType(StompHeaders headers){return Map.class;}public void handleFrame(StompHeaders headers,Object payload){q.add((Map<?,?>)payload);}
  });return q;
 }
 void await(BlockingQueue<Map<?,?>> q,String kind)throws Exception{
  long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);while(System.nanoTime()<end){var event=q.poll(500,TimeUnit.MILLISECONDS);if(event!=null&&kind.equals(event.get("kind")))return;}fail("Missing WebSocket event: "+kind);
 }
 @Test void attachmentsRoleChangesAndSessionRevocation(){
  rest.getRestTemplate().setRequestFactory(new org.springframework.http.client.JdkClientHttpRequestFactory());
  var a=register("Owner");var b=register("Member");var outsider=register("External");
  long wid=id(call(a,HttpMethod.POST,"/workspaces",Map.of("name","Files","description",""),201));String wp="/workspaces/"+wid;
  var invitation=call(a,HttpMethod.POST,wp+"/invitations",Map.of(),201);
  call(b,HttpMethod.POST,"/workspaces/join",Map.of("code",invitation.get("code")),200);
  call(outsider,HttpMethod.POST,"/workspaces/join",Map.of("code",invitation.get("code")),400);
  call(a,HttpMethod.PUT,wp+"/members/"+b.id,Map.of("role","ADMIN"),204);
  call(b,HttpMethod.POST,wp+"/invitations",Map.of(),201);
  call(b,HttpMethod.DELETE,wp+"/members/"+a.id,null,403);
  long pid=id(call(a,HttpMethod.POST,wp+"/projects",Map.of("name","Files","description",""),201));
  var t=call(a,HttpMethod.POST,"/projects/"+pid+"/tasks",Map.of("title","Document","description","","labels","","status","TODO","priority","LOW","version",0),201);
  String tp="/tasks/"+id(t);
  var headers=new HttpHeaders();headers.setBearerAuth(a.token);headers.setContentType(MediaType.MULTIPART_FORM_DATA);
  var parts=new org.springframework.util.LinkedMultiValueMap<String,Object>();parts.add("file",new org.springframework.core.io.ByteArrayResource("Portfolio test".getBytes(java.nio.charset.StandardCharsets.UTF_8)){@Override public String getFilename(){return "notes.txt";}});
  var uploaded=rest.exchange("http://localhost:"+port+"/api"+tp+"/attachments",HttpMethod.POST,new HttpEntity<>(parts,headers),String.class);
  assertEquals(201,uploaded.getStatusCode().value(),uploaded.getBody());
  var details=call(b,HttpMethod.GET,tp,null,200);var attachments=(List<?>)details.get("attachments");assertEquals(1,attachments.size());
  long aid=((Number)((Map<?,?>)attachments.get(0)).get("id")).longValue();String path="http://localhost:"+port+"/api/attachments/"+aid;
  var bh=new HttpHeaders();bh.setBearerAuth(b.token);var downloaded=rest.exchange(path,HttpMethod.GET,new HttpEntity<>(bh),byte[].class);
  assertEquals(200,downloaded.getStatusCode().value());assertEquals("Portfolio test",new String(downloaded.getBody(),java.nio.charset.StandardCharsets.UTF_8));
  call(outsider,HttpMethod.GET,"/attachments/"+aid,null,403);
  call(b,HttpMethod.POST,"/auth/logout",null,204);call(b,HttpMethod.GET,"/profile",null,401);
 }
 @Test void lifecycleAnalyticsAndConcurrentWrites()throws Exception{
  rest.getRestTemplate().setRequestFactory(new org.springframework.http.client.JdkClientHttpRequestFactory());
  var a=register("Lifecycle");var b=register("Partner");
  var profile=call(a,HttpMethod.GET,"/profile",null,200);
  call(a,HttpMethod.PUT,"/profile",Map.of("name","Renamed"),200);
  var email=(String)profile.get("email");
  var login=call(null,HttpMethod.POST,"/auth/login",Map.of("email",email,"password","password123"),200);
  assertNotNull(login.get("token"));
  var password=call(a,HttpMethod.PUT,"/profile/password",Map.of("current","password123","next","newpassword123"),200);
  call(a,HttpMethod.GET,"/profile",null,401);
  var owner=new Session((String)password.get("token"),a.id);
  long wid=id(call(owner,HttpMethod.POST,"/workspaces",Map.of("name","Lifecycle","description",""),201));String wp="/workspaces/"+wid;
  String bEmail=(String)call(b,HttpMethod.GET,"/profile",null,200).get("email");
  var invitation=call(owner,HttpMethod.POST,wp+"/invitations",Map.of("email",bEmail),201);
  assertEquals(1,((Number)call(b,HttpMethod.GET,"/notifications/unread",null,200).get("count")).intValue());
  call(b,HttpMethod.POST,"/workspaces/join",Map.of("code",invitation.get("code")),200);
  long pid=id(call(owner,HttpMethod.POST,wp+"/projects",Map.of("name","Lifecycle project","description",""),201));String pp="/projects/"+pid;
  call(owner,HttpMethod.POST,pp+"/members",Map.of("userId",b.id),204);assertEquals(1,list(b,pp+"/members").size());
  var payload=new HashMap<String,Object>(Map.of("title","First","description","Details","labels","qa","status","TODO","priority","HIGH","version",0,"assigneeId",b.id));
  var t=call(owner,HttpMethod.POST,pp+"/tasks",payload,201);String tp="/tasks/"+id(t);
  payload.put("title","Second");var second=call(owner,HttpMethod.POST,pp+"/tasks",payload,201);
  var moved=call(owner,HttpMethod.PATCH,"/tasks/"+id(second)+"/move",Map.of("status","TODO","index",0,"version",version(second)),200);
  assertEquals(id(second),id(list(b,pp+"/tasks").get(0)));
  var detail=call(owner,HttpMethod.GET,tp,null,200);long v=version((Map<String,Object>)detail.get("task"));
  var executor=Executors.newFixedThreadPool(2);
  try{
   var gate=new CountDownLatch(1);
   var futures=new ArrayList<Future<Integer>>();
   for(var s:List.of(owner,b)){
    futures.add(executor.submit(()->{gate.await();var h=new HttpHeaders();h.setBearerAuth(s.token);h.setContentType(MediaType.APPLICATION_JSON);
     return rest.exchange("http://localhost:"+port+"/api"+tp+"/move",HttpMethod.PATCH,new HttpEntity<>(Map.of("status",s==owner?"REVIEW":"IN_PROGRESS","index",0,"version",v),h),Map.class).getStatusCode().value();}));
   }
   gate.countDown();var statuses=new ArrayList<Integer>();for(var f:futures)statuses.add(f.get(15,TimeUnit.SECONDS));Collections.sort(statuses);assertEquals(List.of(200,409),statuses);
  }finally{executor.shutdownNow();}
  call(owner,HttpMethod.POST,tp+"/checklist",Map.of("text","QA","done",false),201);
  detail=call(b,HttpMethod.GET,tp,null,200);long cid=id((Map<String,Object>)((List<?>)detail.get("checklist")).get(0));
  call(b,HttpMethod.PUT,tp+"/checklist/"+cid,Map.of("text","QA","done",true),204);
  assertEquals(true,((Map<?,?>)((List<?>)call(b,HttpMethod.GET,tp,null,200).get("checklist")).get(0)).get("done"));
  var current=(Map<String,Object>)call(owner,HttpMethod.GET,tp,null,200).get("task");
  var edit=new HashMap<String,Object>(payload);edit.put("title","First updated");edit.put("status","DONE");edit.put("version",version(current));edit.put("archived",false);
  var done=call(owner,HttpMethod.PUT,tp,edit,200);
  var stats=call(owner,HttpMethod.GET,"/dashboard?projectId="+pid,null,200);assertEquals(2,((Number)stats.get("total")).intValue());assertEquals(1,((Number)stats.get("completed")).intValue());assertEquals(50,((Number)stats.get("completion")).intValue());
  var msg=call(owner,HttpMethod.POST,wp+"/chat",Map.of("body","Unread test"),201);
  assertEquals(1,((Number)call(b,HttpMethod.GET,wp+"/chat/unread",null,200).get("count")).intValue());
  call(b,HttpMethod.PUT,wp+"/chat/read?last="+id(msg),null,204);assertEquals(0,((Number)call(b,HttpMethod.GET,wp+"/chat/unread",null,200).get("count")).intValue());
  call(b,HttpMethod.PUT,"/notifications/read-all",null,204);assertEquals(0,((Number)call(b,HttpMethod.GET,"/notifications/unread",null,200).get("count")).intValue());
  edit.put("version",version(done));edit.put("archived",true);var archived=call(owner,HttpMethod.PUT,tp,edit,200);assertEquals(true,archived.get("archived"));
  call(owner,HttpMethod.POST,tp+"/comments",Map.of("body","Not allowed"),409);
  call(owner,HttpMethod.DELETE,"/tasks/"+id(second)+"?version="+version(moved),null,204);
  assertFalse(list(owner,wp+"/activity?projectId="+pid).isEmpty());
  call(owner,HttpMethod.PUT,pp,Map.of("name","Archived","description","","archived",true),200);
  call(owner,HttpMethod.POST,pp+"/tasks",payload,409);
  call(owner,HttpMethod.PUT,wp,Map.of("name","Archived","description","","archived",true),200);
  call(b,HttpMethod.POST,wp+"/chat",Map.of("body","Not allowed"),409);
 }
 @Test void twoUsersCollaborateAndOutsiderIsDenied()throws Exception{
  rest.getRestTemplate().setRequestFactory(new org.springframework.http.client.JdkClientHttpRequestFactory());
  var a=register("Alice");var b=register("Bob");var outsider=register("Outsider");
  var w=call(a,HttpMethod.POST,"/workspaces",Map.of("name","Engineering","description","Integration"),201);long wid=id(w);String wp="/workspaces/"+wid;
  var invite=call(a,HttpMethod.POST,wp+"/invitations",Map.of(),201);call(b,HttpMethod.POST,"/workspaces/join",Map.of("code",invite.get("code")),200);
  call(outsider,HttpMethod.GET,wp,null,403);call(b,HttpMethod.POST,wp+"/invitations",Map.of(),403);
  var project=call(a,HttpMethod.POST,wp+"/projects",Map.of("name","Release","description",""),201);long pid=id(project);String pp="/projects/"+pid;
  call(outsider,HttpMethod.GET,pp,null,403);
  var client=new WebSocketStompClient(new StandardWebSocketClient());client.setMessageConverter(new JacksonJsonMessageConverter());client.start();
  StompSession sa=null,sb=null;
  try{
   sa=connect(client,a);sb=connect(client,b);
   var qa=subscribe(sa,"/topic/workspaces/"+wid);var qb=subscribe(sb,"/topic/workspaces/"+wid);var nb=subscribe(sb,"/user/queue/notifications");
   Thread.sleep(500);
   var payload=new HashMap<String,Object>();payload.put("title","Build API");payload.put("description","");payload.put("labels","backend");payload.put("priority","HIGH");payload.put("status","TODO");payload.put("assigneeId",b.id);payload.put("version",0);
   var task=call(a,HttpMethod.POST,pp+"/tasks",payload,201);long tid=id(task);String tp="/tasks/"+tid;long v=version(task);
   await(qa,"TASK");await(qb,"TASK");await(nb,"NOTIFICATION");assertEquals(1,list(b,pp+"/tasks").size());
   call(outsider,HttpMethod.GET,tp,null,403);
   call(b,HttpMethod.PATCH,tp+"/move",Map.of("status","IN_PROGRESS","index",0,"version",v),200);await(qa,"TASK");await(qb,"TASK");
   call(a,HttpMethod.PATCH,tp+"/move",Map.of("status","DONE","index",0,"version",v),409);
   call(a,HttpMethod.POST,tp+"/comments",Map.of("body","Review this"),201);await(qb,"COMMENT");await(nb,"NOTIFICATION");
   call(b,HttpMethod.POST,wp+"/chat",Map.of("body","Ready"),201);await(qa,"CHAT");assertEquals("Ready",list(a,wp+"/chat").get(0).get("body"));
   assertTrue(((Number)call(b,HttpMethod.GET,"/notifications/unread",null,200).get("count")).intValue()>0);
   var otherPayload=new HashMap<>(payload);otherPayload.put("assigneeId",outsider.id);call(a,HttpMethod.POST,pp+"/tasks",otherPayload,403);
   call(a,HttpMethod.DELETE,wp+"/members/"+b.id,null,204);call(b,HttpMethod.GET,tp,null,403);
   // Drain queued authorized events; removal blocks delivery even to an existing subscription.
   qb.clear();call(a,HttpMethod.POST,wp+"/chat",Map.of("body","Private after removal"),201);assertNull(qb.poll(2,TimeUnit.SECONDS));
  }finally{if(sa!=null&&sa.isConnected())sa.disconnect();if(sb!=null&&sb.isConnected())sb.disconnect();client.stop();}
 }
}
