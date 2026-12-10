package com.workspace;
import jakarta.persistence.*;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaRepository;
import com.workspace.Model.Account;
@Repository
public class Store {
 @PersistenceContext private EntityManager em;
 public EntityManager entityManager(){return em;}
 public void refresh(Object entity){em.refresh(entity);}
 public void refreshLocked(Object entity){em.refresh(entity,LockModeType.PESSIMISTIC_WRITE);}
 public <T> T get(Class<T> type, long id) { T result=em.find(type,id); if(result==null) throw ApiError.notFound(); return result; }
 public <T> T lock(Class<T> type,long id) { T result=em.find(type,id,LockModeType.PESSIMISTIC_WRITE); if(result==null) throw ApiError.notFound(); return result; }
 public <T> List<T> list(Class<T> type,String jpql,Object... params) { return page(type,jpql,0,Integer.MAX_VALUE,params); }
 public <T> List<T> page(Class<T> type,String jpql,int offset,int limit,Object... params) {
  var q=em.createQuery(jpql,type); for(int i=0;i<params.length;i++) q.setParameter(i+1,params[i]); return q.setFirstResult(offset).setMaxResults(limit).getResultList();
 }
 public <T> Optional<T> one(Class<T> type,String jpql,Object... params){return page(type,jpql,0,1,params).stream().findFirst();}
 public <T> T add(T entity){em.persist(entity);return entity;}
 public void delete(Object entity){em.remove(entity);}
 public void flush(){em.flush();}
}
