package com.workspace;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import static com.workspace.Model.*;
@Service @Transactional
public class StorageService {
 final Path root;final Store db;final Access access;final ProjectService projects;final Events events;
 public StorageService(@Value("${app.storage}") String root,Store db,Access access,ProjectService projects,Events events){this.root=Path.of(root).toAbsolutePath().normalize();this.db=db;this.access=access;this.projects=projects;this.events=events;}
 record Saved(String key,String name,String type,long size){}
 Saved save(MultipartFile file,boolean avatar){
  if(file.isEmpty()||file.getSize()>(avatar?2:10)*1024*1024L)throw ApiError.bad("Invalid file size");
  String name=Optional.ofNullable(file.getOriginalFilename()).orElse("file").replaceAll("[^a-zA-Z0-9._ -]","_");if(name.length()>200)name=name.substring(name.length()-200);
  String ext=name.contains(".")?name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT):"";
  String type=switch(ext){case "png"->"image/png";case "jpg","jpeg"->"image/jpeg";case "pdf"->"application/pdf";case "txt"->"text/plain";default->throw ApiError.bad("Unsupported file type");};
  if(avatar&&!type.startsWith("image/"))throw ApiError.bad("Profile images must be PNG or JPEG");
  String key=UUID.randomUUID().toString();
  try{
   byte[] b=file.getBytes();
   boolean valid=switch(ext){case "png"->b.length>=8&&(b[0]&255)==137&&b[1]==80&&b[2]==78&&b[3]==71&&b[4]==13&&b[5]==10&&b[6]==26&&b[7]==10;
    case "jpg","jpeg"->b.length>=3&&(b[0]&255)==255&&(b[1]&255)==216&&(b[2]&255)==255;
    case "pdf"->b.length>=5&&new String(b,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-");
    default-> {try{java.nio.charset.StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(b));boolean clean=true;for(byte x:b)if(x==0){clean=false;break;}yield clean;}catch(java.nio.charset.CharacterCodingException e){yield false;}}
   };
   if(!valid)throw ApiError.bad("File signature does not match extension");
   Files.createDirectories(root);Files.write(path(key),b,StandardOpenOption.CREATE_NEW);
   TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCompletion(int status){if(status!=STATUS_COMMITTED)removeFile(key);}});
   return new Saved(key,name,type,b.length);
  }catch(IOException e){throw new ApiError(HttpStatus.INTERNAL_SERVER_ERROR,"Unable to store file");}
 }
 Path path(String key){if(!key.matches("[0-9a-f-]{36}"))throw ApiError.notFound();Path p=root.resolve(key).normalize();if(!p.startsWith(root))throw ApiError.forbidden();return p;}
 void removeFile(String key){try{Files.deleteIfExists(path(key));}catch(IOException ignored){}}
 public void upload(long uid,long tid,MultipartFile file){
  var t=projects.writableTask(uid,tid);var s=save(file,false);var a=new Attachment();a.task=t;a.author=db.get(Account.class,uid);a.storageKey=s.key();a.originalName=s.name();a.contentType=s.type();a.size=s.size();db.add(a);events.workspace(t.project.workspace.id,"TASK");
 }
 public void avatar(long uid,MultipartFile file){var a=db.lock(Account.class,uid);var s=save(file,true);String old=a.avatarKey;a.avatarKey=s.key();a.avatarName=s.name();a.avatarType=s.type();a.avatarSize=s.size();if(old!=null)TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){removeFile(old);}});}
 @Transactional(readOnly=true) public ResponseEntity<Resource> download(long uid,long aid){
  var a=db.get(Attachment.class,aid);access.task(uid,a.task.id);return response(a.storageKey,a.originalName,a.contentType);
 }
 @Transactional(readOnly=true) public ResponseEntity<Resource> avatar(long uid,long target){
  if(uid!=target){boolean shared=!db.list(Membership.class,"select m from Membership m where m.account.id=?1 and exists(select x.id from Membership x where x.workspace=m.workspace and x.account.id=?2)",uid,target).isEmpty();if(!shared)throw ApiError.forbidden();}
  var a=db.get(Account.class,target);if(a.avatarKey==null)throw ApiError.notFound();return response(a.avatarKey,a.avatarName,a.avatarType);
 }
 ResponseEntity<Resource> response(String key,String name,String type){
  var p=path(key);if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw ApiError.notFound();
  return ResponseEntity.ok().header("X-Content-Type-Options","nosniff").header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(name).build().toString()).contentType(MediaType.parseMediaType(type)).body(new FileSystemResource(p));
 }
}
