package com.workspace;
import jakarta.persistence.*;
import java.time.*;
public final class Model {
 private Model() {}
 public enum Role { OWNER, ADMIN, MEMBER }
 public enum Status { TODO, IN_PROGRESS, REVIEW, DONE }
 public enum Priority { LOW, MEDIUM, HIGH, URGENT }
 @MappedSuperclass public static abstract class Base {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(nullable=false,updatable=false) public Instant createdAt=Instant.now();
 }
 @Entity(name="Account") @Table(name="accounts",uniqueConstraints=@UniqueConstraint(columnNames="email"))
 public static class Account extends Base {
  @Column(nullable=false,length=254) public String email;
  @Column(nullable=false,length=100) public String name;
  @Column(nullable=false) public String passwordHash;
  public String avatarKey;
  public String avatarName;
  public String avatarType;
  public Long avatarSize;
  public long tokenVersion;
 }
 @Entity(name="Workspace") @Table(name="workspaces")
 public static class Workspace extends Base {
  @Column(nullable=false,length=120) public String name;
  @Column(length=2000) public String description="";
  public boolean archived;
 }
 @Entity(name="Membership") @Table(name="memberships",uniqueConstraints=@UniqueConstraint(columnNames={"workspace_id","account_id"}),indexes=@Index(columnList="account_id"))
 public static class Membership extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="workspace_id") public Workspace workspace;
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="account_id") public Account account;
  @Enumerated(EnumType.STRING) @Column(nullable=false) public Role role;
 }
 @Entity(name="Invitation") @Table(name="invitations",uniqueConstraints=@UniqueConstraint(columnNames="code"))
 public static class Invitation extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) public Workspace workspace;
  @ManyToOne(fetch=FetchType.EAGER) public Account target;
  @Column(nullable=false,length=64) public String code;
  @Column(nullable=false) public Instant expiresAt;
  public boolean used;
 }
 @Entity(name="Project") @Table(name="projects",indexes=@Index(columnList="workspace_id"))
 public static class Project extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="workspace_id") public Workspace workspace;
  @Column(nullable=false,length=120) public String name;
  @Column(length=2000) public String description="";
  public LocalDate startDate;
  public LocalDate deadline;
  public boolean archived;
 }
 @Entity(name="ProjectMember") @Table(name="project_members",uniqueConstraints=@UniqueConstraint(columnNames={"project_id","account_id"}))
 public static class ProjectMember extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="project_id") public Project project;
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="account_id") public Account account;
 }
 @Entity(name="Task") @Table(name="tasks",indexes={@Index(columnList="project_id,status,position"),@Index(columnList="assignee_id")})
 public static class Task extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="project_id") public Project project;
  @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="assignee_id") public Account assignee;
  @Column(nullable=false,length=160) public String title;
  @Column(length=8000) public String description="";
  @Column(length=500) public String labels="";
  @Enumerated(EnumType.STRING) @Column(nullable=false) public Status status=Status.TODO;
  @Enumerated(EnumType.STRING) @Column(nullable=false) public Priority priority=Priority.MEDIUM;
  public LocalDate deadline;
  public int position;
  public boolean archived;
  @Version public long version;
 }
 @Entity(name="ChecklistItem") @Table(name="checklist_items")
 public static class ChecklistItem extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) public Task task;
  @Column(nullable=false,length=300) public String text;
  public boolean done;
 }
 @Entity(name="TaskComment") @Table(name="task_comments",indexes=@Index(columnList="task_id"))
 public static class TaskComment extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="task_id") public Task task;
  @ManyToOne(fetch=FetchType.EAGER,optional=false) public Account author;
  @Column(nullable=false,length=4000) public String body;
 }
 @Entity(name="Attachment") @Table(name="attachments")
 public static class Attachment extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) public Task task;
  @ManyToOne(fetch=FetchType.EAGER,optional=false) public Account author;
  @Column(nullable=false,length=255) public String originalName;
  @Column(nullable=false,length=64,unique=true) public String storageKey;
  @Column(nullable=false,length=100) public String contentType;
  public long size;
 }
 @Entity(name="ChatMessage") @Table(name="chat_messages",indexes=@Index(columnList="workspace_id,id"))
 public static class ChatMessage extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="workspace_id") public Workspace workspace;
  @ManyToOne(fetch=FetchType.EAGER,optional=false) public Account author;
  @Column(nullable=false,length=4000) public String body;
 }
 @Entity(name="ChatCursor") @Table(name="chat_cursors",uniqueConstraints=@UniqueConstraint(columnNames={"workspace_id","account_id"}))
 public static class ChatCursor extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="workspace_id") public Workspace workspace;
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="account_id") public Account account;
  public long lastReadId;
 }
 @Entity(name="Notice") @Table(name="notifications",indexes=@Index(columnList="account_id,is_read"))
 public static class Notice extends Base {
  @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="account_id") public Account account;
  public Long workspaceId;
  public Long taskId;
  @Column(nullable=false,length=400) public String message;
  @Column(length=180,unique=true) public String dedupKey;
  @Column(name="is_read") public boolean read;
 }
 @Entity(name="Activity") @Table(name="activities",indexes={@Index(columnList="workspace_id,id"),@Index(columnList="project_id,id")})
 public static class Activity extends Base {
  @Column(name="workspace_id",nullable=false) public Long workspaceId;
  @Column(name="project_id") public Long projectId;
  public Long taskId;
  @Column(nullable=false,length=100) public String actor;
  @Column(nullable=false,length=400) public String action;
 }
}
