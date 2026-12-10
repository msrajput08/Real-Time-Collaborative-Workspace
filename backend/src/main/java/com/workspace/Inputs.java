package com.workspace;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import static com.workspace.Model.*;
public final class Inputs {
 public record Register(@NotBlank @Size(max=100) String name,@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(min=8,max=72) String password){}
 public record Login(@NotBlank @Email String email,@NotBlank @Size(max=72) String password){}
 public record Password(@NotBlank @Size(max=72) String current,@NotBlank @Size(min=8,max=72) String next){}
 public record Name(@NotBlank @Size(max=100) String name){}
 public record WorkspaceInput(@NotBlank @Size(max=120) String name,@NotNull @Size(max=2000) String description,boolean archived){}
 public record ProjectInput(@NotBlank @Size(max=120) String name,@NotNull @Size(max=2000) String description,LocalDate startDate,LocalDate deadline,boolean archived){}
 public record TaskInput(@NotBlank @Size(max=160) String title,@NotNull @Size(max=8000) String description,@NotNull @Size(max=500) String labels,@NotNull Status status,@NotNull Priority priority,LocalDate deadline,Long assigneeId,@PositiveOrZero long version,boolean archived){}
 public record Move(@NotNull Status status,@PositiveOrZero int index,@PositiveOrZero long version){}
 public record Body(@NotBlank @Size(max=4000) String body){}
 public record Invite(@Email @Size(max=254) String email){}
 public record Code(@NotBlank @Size(max=64) String code){}
 public record Member(@Positive long userId){}
 public record RoleInput(@NotNull Role role){}
 public record Check(@NotBlank @Size(max=300) String text,boolean done){}
 public record Read(boolean read){}
}
