package com.workspace;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.support.*;
import java.nio.file.*;
import java.io.IOException;
@Component
public class FileCleanup {
 private final Path root;
 private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(FileCleanup.class);
 public FileCleanup(@Value("${app.storage}") String root){this.root=Path.of(root).toAbsolutePath().normalize();}
 public void afterCommit(String key){
  if(key==null||!key.matches("[0-9a-f-]{36}"))return;
  Path target=root.resolve(key).normalize();if(!target.startsWith(root))return;
  TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
   @Override public void afterCommit(){try{Files.deleteIfExists(target);}catch(IOException e){log.warn("Could not remove orphaned attachment {}",key,e);}}
  });
 }
}
