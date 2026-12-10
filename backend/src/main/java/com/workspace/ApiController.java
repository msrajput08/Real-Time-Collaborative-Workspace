package com.workspace;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import static com.workspace.Inputs.*;
import java.util.Map;
@RestController @RequestMapping("/api")
public class ApiController {
 final AuthService auth;final WorkspaceService ws;final ProjectService projects;final StorageService storage;final Store db;
 public ApiController(AuthService auth,WorkspaceService ws,ProjectService projects,StorageService storage,Store db){this.auth=auth;this.ws=ws;this.projects=projects;this.storage=storage;this.db=db;}
 long uid(Jwt jwt){return Long.parseLong(jwt.getSubject());}
 @io.swagger.v3.oas.annotations.Operation(security={}) @PostMapping("/auth/register") @ResponseStatus(HttpStatus.CREATED) Object register(@Valid @RequestBody Register in){return auth.register(in.name(),in.email(),in.password());}
 @io.swagger.v3.oas.annotations.Operation(security={}) @PostMapping("/auth/login") Object login(@Valid @RequestBody Login in){return auth.login(in.email(),in.password());}
 @PostMapping("/auth/logout") @ResponseStatus(HttpStatus.NO_CONTENT) void logout(@AuthenticationPrincipal Jwt jwt){auth.logout(uid(jwt));}
 @GetMapping("/profile") @Transactional(readOnly=true) Object profile(@AuthenticationPrincipal Jwt jwt){return Views.user(db.get(Model.Account.class,uid(jwt)));}
 @PutMapping("/profile") @Transactional Object profile(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Name in){var a=db.get(Model.Account.class,uid(jwt));a.name=in.name();return Views.user(a);}
 @PutMapping("/profile/password") Object password(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Password in){return auth.password(uid(jwt),in.current(),in.next());}
 @PostMapping("/profile/avatar") @ResponseStatus(HttpStatus.NO_CONTENT) void avatar(@AuthenticationPrincipal Jwt jwt,@RequestParam MultipartFile file){storage.avatar(uid(jwt),file);}
 @GetMapping("/users/{id}/avatar") Object avatar(@AuthenticationPrincipal Jwt jwt,@PathVariable long id){return storage.avatar(uid(jwt),id);}
 @GetMapping("/workspaces") Object workspaces(@AuthenticationPrincipal Jwt jwt){return ws.workspaces(uid(jwt));}
 @PostMapping("/workspaces") @ResponseStatus(HttpStatus.CREATED) Object workspace(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody WorkspaceInput in){return ws.create(uid(jwt),in.name(),in.description());}
 @GetMapping("/workspaces/{wid}") Object workspace(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid){return ws.get(uid(jwt),wid);}
 @PutMapping("/workspaces/{wid}") Object workspace(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@Valid @RequestBody WorkspaceInput in){return ws.update(uid(jwt),wid,in.name(),in.description(),in.archived());}
 @GetMapping("/workspaces/{wid}/members") Object members(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid){return ws.members(uid(jwt),wid);}
 @PostMapping("/workspaces/{wid}/invitations") @ResponseStatus(HttpStatus.CREATED) Object invite(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@Valid @RequestBody Invite in){return ws.invite(uid(jwt),wid,in.email());}
 @PostMapping("/workspaces/join") Object join(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Code in){return ws.join(uid(jwt),in.code());}
 @PutMapping("/workspaces/{wid}/members/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void role(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@PathVariable long id,@Valid @RequestBody RoleInput in){ws.role(uid(jwt),wid,id,in.role());}
 @DeleteMapping("/workspaces/{wid}/members/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void remove(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@PathVariable long id){ws.remove(uid(jwt),wid,id);}
 @GetMapping("/workspaces/{wid}/projects") Object projects(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid){return projects.projects(uid(jwt),wid);}
 @PostMapping("/workspaces/{wid}/projects") @ResponseStatus(HttpStatus.CREATED) Object project(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@Valid @RequestBody ProjectInput in){return projects.create(uid(jwt),wid,in.name(),in.description(),in.startDate(),in.deadline());}
 @GetMapping("/projects/{pid}") Object project(@AuthenticationPrincipal Jwt jwt,@PathVariable long pid){return projects.get(uid(jwt),pid);}
 @PutMapping("/projects/{pid}") Object updateProject(@AuthenticationPrincipal Jwt jwt,@PathVariable long pid,@Valid @RequestBody ProjectInput in){return projects.update(uid(jwt),pid,in.name(),in.description(),in.startDate(),in.deadline(),in.archived());}
 @GetMapping("/projects/{pid}/members") Object projectMembers(@AuthenticationPrincipal Jwt jwt,@PathVariable long pid){return projects.members(uid(jwt),pid);}
 @PostMapping("/projects/{pid}/members") @ResponseStatus(HttpStatus.NO_CONTENT) void projectMember(@AuthenticationPrincipal Jwt jwt,@PathVariable long pid,@Valid @RequestBody Member in){projects.addMember(uid(jwt),pid,in.userId());}
 @GetMapping("/projects/{pid}/tasks") Object tasks(@AuthenticationPrincipal Jwt jwt,@PathVariable long pid){return projects.tasks(uid(jwt),pid);}
 @PostMapping("/projects/{pid}/tasks") @ResponseStatus(HttpStatus.CREATED) Object task(@AuthenticationPrincipal Jwt jwt,@PathVariable long pid,@Valid @RequestBody TaskInput in){return projects.createTask(uid(jwt),pid,in);}
 @GetMapping("/tasks/{tid}") Object task(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid){return projects.details(uid(jwt),tid);}
 @PutMapping("/tasks/{tid}") Object updateTask(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@Valid @RequestBody TaskInput in){return projects.updateTask(uid(jwt),tid,in);}
 @PatchMapping("/tasks/{tid}/move") Object move(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@Valid @RequestBody Move in){return projects.move(uid(jwt),tid,in);}
 @DeleteMapping("/tasks/{tid}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@RequestParam long version){projects.deleteTask(uid(jwt),tid,version);}
 @PostMapping("/tasks/{tid}/comments") @ResponseStatus(HttpStatus.CREATED) void comment(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@Valid @RequestBody Body in){projects.comment(uid(jwt),tid,in.body());}
 @PostMapping("/tasks/{tid}/checklist") @ResponseStatus(HttpStatus.CREATED) void checklist(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@Valid @RequestBody Check in){projects.checklist(uid(jwt),tid,null,in.text(),in.done(),false);}
 @PutMapping("/tasks/{tid}/checklist/{cid}") @ResponseStatus(HttpStatus.NO_CONTENT) void checklist(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@PathVariable long cid,@Valid @RequestBody Check in){projects.checklist(uid(jwt),tid,cid,in.text(),in.done(),false);}
 @DeleteMapping("/tasks/{tid}/checklist/{cid}") @ResponseStatus(HttpStatus.NO_CONTENT) void checklist(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@PathVariable long cid){projects.checklist(uid(jwt),tid,cid,"",false,true);}
 @PostMapping("/tasks/{tid}/attachments") @ResponseStatus(HttpStatus.CREATED) void attachment(@AuthenticationPrincipal Jwt jwt,@PathVariable long tid,@RequestParam MultipartFile file){storage.upload(uid(jwt),tid,file);}
 @GetMapping("/attachments/{aid}") Object attachment(@AuthenticationPrincipal Jwt jwt,@PathVariable long aid){return storage.download(uid(jwt),aid);}
 @GetMapping("/my-tasks") Object mine(@AuthenticationPrincipal Jwt jwt){return projects.mine(uid(jwt));}
 @GetMapping("/dashboard") Object dashboard(@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) Long workspaceId,@RequestParam(required=false) Long projectId){return projects.dashboard(uid(jwt),workspaceId,projectId);}
 @GetMapping("/workspaces/{wid}/activity") Object activity(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@RequestParam(required=false) Long projectId,@RequestParam(required=false) Long taskId,@RequestParam(defaultValue="0") int page){return ws.activity(uid(jwt),wid,projectId,taskId,page);}
 @GetMapping("/workspaces/{wid}/chat") Object chat(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@RequestParam(required=false) Long before){return ws.chat(uid(jwt),wid,before);}
 @PostMapping("/workspaces/{wid}/chat") @ResponseStatus(HttpStatus.CREATED) Object chat(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@Valid @RequestBody Body in){return ws.send(uid(jwt),wid,in.body());}
 @PutMapping("/workspaces/{wid}/chat/read") @ResponseStatus(HttpStatus.NO_CONTENT) void chatRead(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid,@RequestParam long last){ws.readChat(uid(jwt),wid,last);}
 @GetMapping("/workspaces/{wid}/chat/unread") Object chatUnread(@AuthenticationPrincipal Jwt jwt,@PathVariable long wid){return Map.of("count",ws.unreadChat(uid(jwt),wid));}
 @GetMapping("/notifications") Object notifications(@AuthenticationPrincipal Jwt jwt,@RequestParam(defaultValue="0") int page){return ws.notices(uid(jwt),page);}
 @GetMapping("/notifications/unread") Object unread(@AuthenticationPrincipal Jwt jwt){return Map.of("count",ws.unread(uid(jwt)));}
 @PutMapping("/notifications/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void read(@AuthenticationPrincipal Jwt jwt,@PathVariable long id,@RequestBody Read in){ws.read(uid(jwt),id,in.read());}
 @PutMapping("/notifications/read-all") @ResponseStatus(HttpStatus.NO_CONTENT) void readAll(@AuthenticationPrincipal Jwt jwt){ws.read(uid(jwt),null,true);}
}
