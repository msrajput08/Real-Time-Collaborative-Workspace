package com.workspace;
import java.util.*;
import static com.workspace.Model.*;
public final class Views {
 private Views(){}
 public static Map<String,Object> map(Object... values){var m=new LinkedHashMap<String,Object>();for(int i=0;i<values.length;i+=2)m.put((String)values[i],values[i+1]);return m;}
 public static Map<String,Object> user(Account a){return a==null?null:map("id",a.id,"name",a.name,"email",a.email,"avatar",a.avatarKey!=null);}
 public static Map<String,Object> workspace(Workspace w,Role role){return map("id",w.id,"name",w.name,"description",w.description,"archived",w.archived,"role",role);}
 public static Map<String,Object> project(Project p){return map("id",p.id,"workspaceId",p.workspace.id,"name",p.name,"description",p.description,"startDate",p.startDate,"deadline",p.deadline,"archived",p.archived);}
 public static Map<String,Object> task(Task t){return map("id",t.id,"projectId",t.project.id,"title",t.title,"description",t.description,"labels",t.labels,"status",t.status,"priority",t.priority,"deadline",t.deadline,"position",t.position,"version",t.version,"assignee",user(t.assignee),"archived",t.archived,"createdAt",t.createdAt);}
 public static Map<String,Object> comment(TaskComment c){return map("id",c.id,"author",user(c.author),"body",c.body,"createdAt",c.createdAt);}
 public static Map<String,Object> message(ChatMessage c){return map("id",c.id,"author",user(c.author),"body",c.body,"createdAt",c.createdAt);}
 public static Map<String,Object> notice(Notice n){return map("id",n.id,"workspaceId",n.workspaceId,"taskId",n.taskId,"message",n.message,"read",n.read,"createdAt",n.createdAt);}
 public static Map<String,Object> activity(Activity a){return map("id",a.id,"projectId",a.projectId,"taskId",a.taskId,"actor",a.actor,"action",a.action,"createdAt",a.createdAt);}
}
