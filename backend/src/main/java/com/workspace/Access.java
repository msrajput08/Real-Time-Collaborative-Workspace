package com.workspace;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.workspace.Model.*;
@Service
public class Access {
 final Store db;
 public Access(Store db){this.db=db;}
 public Membership member(long uid,long wid){
  return db.one(Membership.class,"select m from Membership m join fetch m.workspace join fetch m.account where m.workspace.id=?1 and m.account.id=?2",wid,uid).orElseThrow(ApiError::forbidden);
 }
 @Transactional(readOnly=true) public boolean allowed(long uid,long wid){
  return db.one(Membership.class,"select m from Membership m where m.workspace.id=?1 and m.account.id=?2",wid,uid).isPresent();
 }
 public Membership admin(long uid,long wid){var m=member(uid,wid);if(db.em!=null)db.em.refresh(m);if(m.role==Role.MEMBER)throw ApiError.forbidden();return m;}
 public void writable(Workspace w){if(w.archived)throw ApiError.conflict("Workspace is archived");}
 public void writable(Project p){writable(p.workspace);if(p.archived)throw ApiError.conflict("Project is archived");}
 public Project project(long uid,long pid){var p=db.get(Project.class,pid);member(uid,p.workspace.id);return p;}
 public Task task(long uid,long tid){var t=db.get(Task.class,tid);member(uid,t.project.workspace.id);return t;}
}
