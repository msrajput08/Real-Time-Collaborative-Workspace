package com.workspace;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import java.time.LocalDate;
import static com.workspace.Model.*;
@Component @Profile("dev-seed & !prod")
public class DemoSeed implements CommandLineRunner {
 final AuthService auth;final AccountRepository accounts;final WorkspaceService workspaces;final ProjectService projects;final String password;
 public DemoSeed(AuthService auth,AccountRepository accounts,WorkspaceService workspaces,ProjectService projects,@Value("${DEMO_PASSWORD:}") String password){this.auth=auth;this.accounts=accounts;this.workspaces=workspaces;this.projects=projects;this.password=password;}
 @Override public void run(String... args){
  if(password.length()<12)throw new IllegalStateException("Set DEMO_PASSWORD to at least 12 characters for dev-seed");
  String owner="demo.owner@example.test",member="demo.member@example.test";
  if(accounts.findByEmail(owner).isPresent()||accounts.findByEmail(member).isPresent())return;
  auth.register("Demo Owner",owner,password);auth.register("Demo Member",member,password);
  long a=accounts.findByEmail(owner).orElseThrow().id,b=accounts.findByEmail(member).orElseThrow().id;
  long wid=((Number)workspaces.create(a,"Product studio","Sample local workspace").get("id")).longValue();
  String code=(String)workspaces.invite(a,wid,member).get("code");workspaces.join(b,code);
  long pid=((Number)projects.create(a,wid,"Release planning","Prepare the first release",null,null).get("id")).longValue();
  projects.addMember(a,pid,b);
  projects.createTask(a,pid,new Inputs.TaskInput("Prepare API documentation","Review endpoints","backend",Status.TODO,Priority.HIGH,LocalDate.now().plusDays(2),b,0,false));
  projects.createTask(a,pid,new Inputs.TaskInput("Review login flow","Check validation","frontend",Status.IN_PROGRESS,Priority.MEDIUM,LocalDate.now().plusDays(5),a,0,false));
  projects.createTask(a,pid,new Inputs.TaskInput("Define requirements","Initial project scope","planning",Status.DONE,Priority.LOW,null,a,0,false));
 }
}
