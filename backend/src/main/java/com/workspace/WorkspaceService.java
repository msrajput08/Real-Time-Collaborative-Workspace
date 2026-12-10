package com.workspace;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import static com.workspace.Model.*;
import static com.workspace.Views.*;
import java.time.*;
import java.util.*;
@Service @Transactional
public class WorkspaceService {
 final Store db;final Access access;final Events events;final AccountRepository accounts;
 public WorkspaceService(Store db,Access access,Events events,AccountRepository accounts){this.db=db;this.access=access;this.events=events;this.accounts=accounts;}
 Account account(long id){return db.get(Account.class,id);}
 void log(long uid,long wid,Long pid,Long tid,String action){
  var a=new Activity();a.workspaceId=wid;a.projectId=pid;a.taskId=tid;a.actor=account(uid).name;a.action=action;db.add(a);events.workspace(wid,"ACTIVITY");
 }
 void notify(long uid,Long wid,Long tid,String message,String key){
  if(key!=null && db.one(Notice.class,"select n from Notice n where n.dedupKey=?1",key).isPresent())return;
  var n=new Notice();n.account=account(uid);n.workspaceId=wid;n.taskId=tid;n.message=message;n.dedupKey=key;db.add(n);events.personal(uid);
 }
 @Transactional(readOnly=true) public List<?> workspaces(long uid){return db.list(Membership.class,"select m from Membership m join fetch m.workspace where m.account.id=?1 order by m.workspace.name",uid).stream().map(m->workspace(m.workspace,m.role)).toList();}
 public Map<String,Object> create(long uid,String name,String description){
  var w=new Workspace();w.name=name;w.description=description;db.add(w);
  var m=new Membership();m.account=account(uid);m.workspace=w;m.role=Role.OWNER;db.add(m);log(uid,w.id,null,null,"Created workspace");return workspace(w,m.role);
 }
 public Map<String,Object> update(long uid,long wid,String name,String description,boolean archived){
  var w=db.lock(Workspace.class,wid);var m=access.admin(uid,wid);w.name=name;w.description=description;w.archived=archived;log(uid,wid,null,null,"Updated workspace");return workspace(w,m.role);
 }
 @Transactional(readOnly=true) public Map<String,Object> get(long uid,long wid){var m=access.member(uid,wid);return workspace(m.workspace,m.role);}
 @Transactional(readOnly=true) public List<?> members(long uid,long wid){access.member(uid,wid);return db.list(Membership.class,"select m from Membership m join fetch m.account where m.workspace.id=?1 order by m.account.name",wid).stream().map(m->map("user",user(m.account),"role",m.role)).toList();}
 public Map<String,Object> invite(long uid,long wid,String email){
  var w=db.lock(Workspace.class,wid);access.admin(uid,wid);access.writable(w);var i=new Invitation();i.workspace=w;i.code=UUID.randomUUID().toString();i.expiresAt=Instant.now().plus(Duration.ofDays(7));
  if(email!=null&&!email.isBlank()){
   i.target=accounts.findByEmail(AuthService.email(email)).orElseThrow(()->ApiError.bad("Registered user not found"));
   if(access.allowed(i.target.id,wid))throw ApiError.conflict("Already a member");
  }
  db.add(i);if(i.target!=null)notify(i.target.id,wid,null,"Invitation to "+w.name+"; code: "+i.code,null);
  log(uid,wid,null,null,"Created invitation");return map("code",i.code,"expiresAt",i.expiresAt);
 }
 public Map<String,Object> join(long uid,String code){
  var i=db.one(Invitation.class,"select i from Invitation i where i.code=?1",code).orElseThrow(ApiError::notFound);
  var w=db.lock(Workspace.class,i.workspace.id);db.refreshLocked(w);i=db.lock(Invitation.class,i.id);db.refreshLocked(i);
  access.writable(w);if(i.used||i.expiresAt.isBefore(Instant.now()))throw ApiError.bad("Invitation expired or used");
  if(i.target!=null&&!i.target.id.equals(uid))throw ApiError.forbidden();
  if(access.allowed(uid,w.id))throw ApiError.conflict("Already a member");
  var m=new Membership();m.account=account(uid);m.workspace=w;m.role=Role.MEMBER;db.add(m);i.used=true;log(uid,w.id,null,null,"Joined workspace");return workspace(w,m.role);
 }
 public void role(long uid,long wid,long target,Role role){
  var w=db.lock(Workspace.class,wid);var actor=access.admin(uid,wid);access.writable(w);var m=access.member(target,wid);
  if(actor.role!=Role.OWNER||m.role==Role.OWNER||role==Role.OWNER)throw ApiError.forbidden();m.role=role;log(uid,wid,null,null,"Changed role for "+m.account.name);
 }
 public void remove(long uid,long wid,long target){
  var w=db.lock(Workspace.class,wid);var actor=access.member(uid,wid);var m=access.member(target,wid);
  if(m.role==Role.OWNER||(uid!=target&&(actor.role==Role.MEMBER||(actor.role==Role.ADMIN&&m.role==Role.ADMIN))))throw ApiError.forbidden();
  // Remove assignments and project memberships so no former member remains assigned.
  for(var p:db.list(Project.class,"select p from Project p where p.workspace.id=?1 order by p.id",wid)){
   db.lock(Project.class,p.id);
   for(var t:db.list(Task.class,"select t from Task t where t.project.id=?1 and t.assignee.id=?2",p.id,target))t.assignee=null;
   for(var pm:db.list(ProjectMember.class,"select m from ProjectMember m where m.project.id=?1 and m.account.id=?2",p.id,target))db.delete(pm);
  }
  db.entityManager().createQuery("delete from Notice n where n.account.id=:uid and n.workspaceId=:wid").setParameter("uid",target).setParameter("wid",wid).executeUpdate();
  for(var cursor:db.list(ChatCursor.class,"select c from ChatCursor c where c.workspace.id=?1 and c.account.id=?2",wid,target))db.delete(cursor);
  db.delete(m);log(uid,wid,null,null,"Removed member "+m.account.name);events.personal(target);
 }
 @Transactional(readOnly=true) public List<?> activity(long uid,long wid,Long pid,Long tid,int page){
  access.member(uid,wid);if(pid!=null&&access.project(uid,pid).workspace.id!=wid)throw ApiError.forbidden();
  String q="select a from Activity a where a.workspaceId=?1";var params=new ArrayList<Object>();params.add(wid);
  if(pid!=null){params.add(pid);q+=" and a.projectId=?"+params.size();}
  if(tid!=null){params.add(tid);q+=" and a.taskId=?"+params.size();}
  return db.page(Activity.class,q+" order by a.id desc",offset(page),50,params.toArray()).stream().map(Views::activity).toList();
 }
 static int offset(int page){if(page<0||page>100000)throw ApiError.bad("Invalid page");return page*50;}
 @Transactional(readOnly=true) public List<?> chat(long uid,long wid,Long before){
  access.member(uid,wid);var result=before==null?db.page(ChatMessage.class,"select m from ChatMessage m join fetch m.author where m.workspace.id=?1 order by m.id desc",0,50,wid):db.page(ChatMessage.class,"select m from ChatMessage m join fetch m.author where m.workspace.id=?1 and m.id<?2 order by m.id desc",0,50,wid,before);
  return result.stream().map(Views::message).toList();
 }
 public Map<String,Object> send(long uid,long wid,String body){
  var w=db.lock(Workspace.class,wid);access.member(uid,wid);access.writable(w);var m=new ChatMessage();m.workspace=w;m.author=account(uid);m.body=body;db.add(m);events.workspace(wid,"CHAT");return message(m);
 }
 public void readChat(long uid,long wid,long last){
  var w=db.lock(Workspace.class,wid);access.member(uid,wid);if(last!=0){var msg=db.get(ChatMessage.class,last);if(!msg.workspace.id.equals(wid))throw ApiError.forbidden();}
  var cursor=db.one(ChatCursor.class,"select c from ChatCursor c where c.workspace.id=?1 and c.account.id=?2",wid,uid).orElseGet(()->{var c=new ChatCursor();c.workspace=w;c.account=account(uid);return db.add(c);});cursor.lastReadId=Math.max(cursor.lastReadId,last);
 }
 @Transactional(readOnly=true) public long unreadChat(long uid,long wid){
  access.member(uid,wid);long last=db.one(ChatCursor.class,"select c from ChatCursor c where c.workspace.id=?1 and c.account.id=?2",wid,uid).map(c->c.lastReadId).orElse(0L);
  return db.entityManager().createQuery("select count(m) from ChatMessage m where m.workspace.id=:wid and m.id>:last and m.author.id<>:uid",Long.class).setParameter("wid",wid).setParameter("last",last).setParameter("uid",uid).getSingleResult();
 }
 @Transactional(readOnly=true) public List<?> notices(long uid,int page){return db.page(Notice.class,"select n from Notice n where n.account.id=?1 order by n.id desc",offset(page),50,uid).stream().map(Views::notice).toList();}
 @Transactional(readOnly=true) public long unread(long uid){return db.entityManager().createQuery("select count(n) from Notice n where n.account.id=:uid and n.read=false",Long.class).setParameter("uid",uid).getSingleResult();}
 public void read(long uid,Long id,boolean read){
  if(id==null){db.entityManager().createQuery("update Notice n set n.read=:read where n.account.id=:uid").setParameter("read",read).setParameter("uid",uid).executeUpdate();}
  else{var n=db.get(Notice.class,id);if(!n.account.id.equals(uid))throw ApiError.forbidden();n.read=read;}events.personal(uid);
 }
 @Scheduled(fixedDelay=600000) public void deadlines(){
  var today=LocalDate.now(ZoneOffset.UTC);
  for(var t:db.list(Task.class,"select t from Task t join fetch t.assignee join fetch t.project p join fetch p.workspace where t.archived=false and p.archived=false and p.workspace.archived=false and t.status<>?1 and t.deadline between ?2 and ?3",Status.DONE,today,today.plusDays(2))){
   if(access.allowed(t.assignee.id,t.project.workspace.id))notify(t.assignee.id,t.project.workspace.id,t.id,"Upcoming deadline: "+t.title,"due:"+t.id+":"+t.assignee.id+":"+t.deadline);
  }
 }
}
