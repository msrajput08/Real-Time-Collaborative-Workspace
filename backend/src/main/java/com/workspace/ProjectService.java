package com.workspace;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.workspace.Model.*;
import static com.workspace.Views.*;
import java.time.*;
import java.util.*;
@Service @Transactional
public class ProjectService {
 final Store db;final Access access;final WorkspaceService ws;final Events events;final FileCleanup cleanup;
 public ProjectService(Store db,Access access,WorkspaceService ws,Events events,FileCleanup cleanup){this.db=db;this.access=access;this.ws=ws;this.events=events;this.cleanup=cleanup;}
 void dates(LocalDate start,LocalDate end){if(start!=null&&end!=null&&end.isBefore(start))throw ApiError.bad("Deadline precedes start date");}
 @Transactional(readOnly=true) public List<?> projects(long uid,long wid){access.member(uid,wid);return db.list(Project.class,"select p from Project p where p.workspace.id=?1 order by p.name",wid).stream().map(Views::project).toList();}
 public Map<String,Object> create(long uid,long wid,String name,String description,LocalDate start,LocalDate end){
  var w=db.lock(Workspace.class,wid);access.member(uid,wid);access.writable(w);dates(start,end);var p=new Project();p.workspace=w;p.name=name;p.description=description;p.startDate=start;p.deadline=end;db.add(p);ws.log(uid,wid,p.id,null,"Created project");return project(p);
 }
 @Transactional(readOnly=true) public Map<String,Object> get(long uid,long pid){return project(access.project(uid,pid));}
 public Map<String,Object> update(long uid,long pid,String name,String description,LocalDate start,LocalDate end,boolean archived){
  var p=lock(uid,pid,false);access.admin(uid,p.workspace.id);access.writable(p.workspace);dates(start,end);for(var t:rows(pid)){if(t.deadline!=null&&((start!=null&&t.deadline.isBefore(start))||(end!=null&&t.deadline.isAfter(end))))throw ApiError.bad("Project dates conflict with existing task deadlines");}p.name=name;p.description=description;p.startDate=start;p.deadline=end;p.archived=archived;ws.log(uid,p.workspace.id,p.id,null,"Updated project");return project(p);
 }
 Project lock(long uid,long pid,boolean writable){
  var p=access.project(uid,pid);var w=db.lock(Workspace.class,p.workspace.id);db.refreshLocked(w);p=db.lock(Project.class,pid);db.refreshLocked(p);access.member(uid,p.workspace.id);if(writable)access.writable(p);return p;
 }
 public void addMember(long uid,long pid,long target){
  var p=lock(uid,pid,true);access.admin(uid,p.workspace.id);var m=access.member(target,p.workspace.id);
  if(db.one(ProjectMember.class,"select m from ProjectMember m where m.project.id=?1 and m.account.id=?2",pid,target).isPresent())throw ApiError.conflict("Already on project");
  var pm=new ProjectMember();pm.project=p;pm.account=m.account;db.add(pm);ws.log(uid,p.workspace.id,pid,null,"Added project member "+m.account.name);
 }
 @Transactional(readOnly=true) public List<?> members(long uid,long pid){access.project(uid,pid);return db.list(ProjectMember.class,"select m from ProjectMember m join fetch m.account where m.project.id=?1",pid).stream().map(m->user(m.account)).toList();}
 List<Task> rows(long pid){return db.list(Task.class,"select t from Task t left join fetch t.assignee where t.project.id=?1 order by t.position,t.id",pid);}
 @Transactional(readOnly=true) public List<?> tasks(long uid,long pid){access.project(uid,pid);return rows(pid).stream().map(Views::task).toList();}
 @Transactional(readOnly=true) public List<?> mine(long uid){return db.list(Task.class,"select t from Task t join fetch t.project p join fetch p.workspace where t.assignee.id=?1 and t.archived=false and p.archived=false and p.workspace.archived=false and exists (select m.id from Membership m where m.workspace=p.workspace and m.account.id=?1) order by t.deadline,t.id",uid).stream().map(Views::task).toList();}
 Account assignee(Project p,Long id){return id==null?null:access.member(id,p.workspace.id).account;}
 int next(long pid,Status status){return db.entityManager().createQuery("select coalesce(max(t.position),-1)+1 from Task t where t.project.id=:pid and t.status=:status",Integer.class).setParameter("pid",pid).setParameter("status",status).getSingleResult();}
 void taskDate(Project p,LocalDate deadline){if(deadline!=null&&p.startDate!=null&&deadline.isBefore(p.startDate))throw ApiError.bad("Task deadline precedes project start");if(deadline!=null&&p.deadline!=null&&deadline.isAfter(p.deadline))throw ApiError.bad("Task deadline exceeds project deadline");}
 public Map<String,Object> createTask(long uid,long pid,Inputs.TaskInput in){
  var p=lock(uid,pid,true);taskDate(p,in.deadline());var t=new Task();t.project=p;t.title=in.title();t.description=in.description();t.labels=in.labels();t.priority=in.priority();t.status=in.status();t.deadline=in.deadline();t.assignee=assignee(p,in.assigneeId());t.position=next(pid,t.status);db.add(t);
  if(t.assignee!=null&&t.assignee.id!=uid)ws.notify(t.assignee.id,p.workspace.id,t.id,"Assigned: "+t.title,null);
  ws.log(uid,p.workspace.id,pid,t.id,"Created task "+t.title);events.workspace(p.workspace.id,"TASK");db.flush();return task(t);
 }
 Task lockedTask(long uid,long tid,long version){
  var old=access.task(uid,tid);lock(uid,old.project.id,true);var t=db.get(Task.class,tid);db.refresh(t);
  if(t.version!=version)throw ApiError.conflict("Task changed; refresh and try again");return t;
 }
 public Map<String,Object> updateTask(long uid,long tid,Inputs.TaskInput in){
  var t=lockedTask(uid,tid,in.version());if(t.archived&&!in.archived())t.archived=false;else if(t.archived)throw ApiError.conflict("Task is archived");
  if(in.archived()&&in.status()!=Status.DONE)throw ApiError.bad("Only completed tasks can be archived");
  var p=t.project;taskDate(p,in.deadline());var old=t.assignee==null?null:t.assignee.id;var prior=t.status;
  t.title=in.title();t.description=in.description();t.labels=in.labels();t.priority=in.priority();t.deadline=in.deadline();t.assignee=assignee(p,in.assigneeId());t.archived=in.archived();
  if(t.status!=in.status()){t.status=in.status();t.position=next(p.id,t.status);}
  if(t.assignee!=null&&!Objects.equals(old,t.assignee.id))ws.notify(t.assignee.id,p.workspace.id,t.id,"Assigned: "+t.title,null);
  if(old!=null&&!Objects.equals(old,in.assigneeId())&&access.allowed(old,p.workspace.id))ws.notify(old,p.workspace.id,t.id,"Reassigned: "+t.title,null);
  if(prior!=t.status&&t.assignee!=null&&t.assignee.id!=uid)ws.notify(t.assignee.id,p.workspace.id,t.id,"Status changed: "+t.title,null);
  ws.log(uid,p.workspace.id,p.id,t.id,"Updated task "+t.title+" ("+prior+" → "+t.status+")");events.workspace(p.workspace.id,"TASK");db.flush();return task(t);
 }
 public Map<String,Object> move(long uid,long tid,Inputs.Move in){
  var t=lockedTask(uid,tid,in.version());if(t.archived)throw ApiError.conflict("Archived task");var p=t.project;var old=t.status;
  var target=new ArrayList<>(rows(p.id).stream().filter(x->!x.archived&&x.status==in.status()&&!x.id.equals(tid)).toList());
  if(in.index()>target.size())throw ApiError.conflict("Board changed; refresh and retry");
  target.add(in.index(),t);t.status=in.status();for(int i=0;i<target.size();i++)target.get(i).position=i;
  if(old!=t.status&&t.assignee!=null&&t.assignee.id!=uid)ws.notify(t.assignee.id,p.workspace.id,t.id,"Moved: "+t.title,null);
  ws.log(uid,p.workspace.id,p.id,t.id,"Moved "+t.title+" to "+t.status);events.workspace(p.workspace.id,"TASK");db.flush();return task(t);
 }
 public void deleteTask(long uid,long tid,long version){
  var t=lockedTask(uid,tid,version);var p=t.project;
  for(var c:db.list(TaskComment.class,"select c from TaskComment c where c.task.id=?1",tid))db.delete(c);
  for(var c:db.list(ChecklistItem.class,"select c from ChecklistItem c where c.task.id=?1",tid))db.delete(c);
  for(var a:db.list(Attachment.class,"select a from Attachment a where a.task.id=?1",tid)){cleanup.afterCommit(a.storageKey);db.delete(a);}
  ws.log(uid,p.workspace.id,p.id,tid,"Deleted task "+t.title);db.delete(t);events.workspace(p.workspace.id,"TASK");
 }
 @Transactional(readOnly=true) public Map<String,Object> details(long uid,long tid){
  var t=access.task(uid,tid);return map("task",task(t),"comments",db.list(TaskComment.class,"select c from TaskComment c join fetch c.author where c.task.id=?1 order by c.id",tid).stream().map(Views::comment).toList(),
  "checklist",db.list(ChecklistItem.class,"select c from ChecklistItem c where c.task.id=?1 order by c.id",tid).stream().map(c->map("id",c.id,"text",c.text,"done",c.done)).toList(),
  "attachments",db.list(Attachment.class,"select a from Attachment a where a.task.id=?1 order by a.id",tid).stream().map(a->map("id",a.id,"name",a.originalName,"size",a.size)).toList());
 }
 Task writableTask(long uid,long tid){var t=access.task(uid,tid);lock(uid,t.project.id,true);db.refresh(t);if(t.archived)throw ApiError.conflict("Task is archived");return t;}
 public void comment(long uid,long tid,String body){
  var t=writableTask(uid,tid);var c=new TaskComment();c.task=t;c.author=ws.account(uid);c.body=body;db.add(c);
  if(t.assignee!=null&&t.assignee.id!=uid)ws.notify(t.assignee.id,t.project.workspace.id,tid,"Comment on "+t.title,null);
  ws.log(uid,t.project.workspace.id,t.project.id,tid,"Commented on "+t.title);events.workspace(t.project.workspace.id,"COMMENT");
 }
 public void checklist(long uid,long tid,Long cid,String text,boolean done,boolean delete){
  var t=writableTask(uid,tid);if(cid==null){var c=new ChecklistItem();c.task=t;c.text=text;c.done=done;db.add(c);}
  else{var c=db.get(ChecklistItem.class,cid);if(!c.task.id.equals(tid))throw ApiError.forbidden();if(delete)db.delete(c);else{c.text=text;c.done=done;}}
  events.workspace(t.project.workspace.id,"TASK");
 }
 @Transactional(readOnly=true) public Map<String,Object> dashboard(long uid,Long wid,Long pid){
  List<Project> ps;if(pid!=null){var p=access.project(uid,pid);ps=List.of(p);}
  else if(wid!=null){access.member(uid,wid);ps=db.list(Project.class,"select p from Project p where p.workspace.id=?1 and p.archived=false",wid);}
  else ps=db.list(Project.class,"select p from Project p where p.archived=false and p.workspace.archived=false and exists (select m.id from Membership m where m.workspace=p.workspace and m.account.id=?1)",uid);
  List<Task> ts=ps.isEmpty()?List.of():db.entityManager().createQuery("select t from Task t left join fetch t.assignee where t.project.id in :ids and t.archived=false",Task.class).setParameter("ids",ps.stream().map(p->p.id).toList()).getResultList();
  var today=LocalDate.now(ZoneOffset.UTC);var counts=new LinkedHashMap<String,Long>();for(var s:Status.values())counts.put(s.name(),ts.stream().filter(t->t.status==s).count());long done=counts.get("DONE");
  var byMember=new TreeMap<String,Long>();for(var t:ts)byMember.merge(t.assignee==null?"Unassigned":t.assignee.name+" (#"+t.assignee.id+")",1L,Long::sum);
  List<Activity> recent;if(pid!=null)recent=db.page(Activity.class,"select a from Activity a where a.projectId=?1 order by a.id desc",0,8,pid);else if(wid!=null)recent=db.page(Activity.class,"select a from Activity a where a.workspaceId=?1 order by a.id desc",0,8,wid);else recent=db.page(Activity.class,"select a from Activity a where exists(select m.id from Membership m where m.workspace.id=a.workspaceId and m.account.id=?1) order by a.id desc",0,8,uid);
  return map("projects",ps.size(),"total",ts.size(),"completed",done,"pending",ts.size()-done,"overdue",ts.stream().filter(t->t.status!=Status.DONE&&t.deadline!=null&&t.deadline.isBefore(today)).count(),"completion",ts.isEmpty()?0:Math.round(100.0*done/ts.size()),"statuses",counts,"byMember",byMember,"recentActivity",recent.stream().map(Views::activity).toList(),
  "progress",ps.stream().map(p->{var pt=ts.stream().filter(t->t.project.id.equals(p.id)).toList();return map("name",p.name,"percent",pt.isEmpty()?0:Math.round(100.0*pt.stream().filter(t->t.status==Status.DONE).count()/pt.size()));}).toList(),
  "upcoming",ts.stream().filter(t->t.status!=Status.DONE&&t.deadline!=null&&!t.deadline.isBefore(today)).sorted(Comparator.comparing(t->t.deadline)).limit(10).map(Views::task).toList());
 }
}
