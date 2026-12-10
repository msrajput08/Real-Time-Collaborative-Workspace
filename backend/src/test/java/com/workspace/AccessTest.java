package com.workspace;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.workspace.Model.*;
class AccessTest {
 final Store store=mock(Store.class);final Access access=new Access(store);
 final String query="select m from Membership m join fetch m.workspace join fetch m.account where m.workspace.id=?1 and m.account.id=?2";
 @Test void unrelatedUserForbidden(){when(store.one(Membership.class,query,2L,1L)).thenReturn(Optional.empty());assertEquals(403,assertThrows(ApiError.class,()->access.member(1L,2L)).status.value());}
 @Test void memberCannotAdminister(){var m=new Membership();m.role=Role.MEMBER;when(store.one(Membership.class,query,2L,1L)).thenReturn(Optional.of(m));assertEquals(403,assertThrows(ApiError.class,()->access.admin(1L,2L)).status.value());}
 @Test void ownerCanAdminister(){var m=new Membership();m.role=Role.OWNER;when(store.one(Membership.class,query,2L,1L)).thenReturn(Optional.of(m));assertSame(m,access.admin(1L,2L));}
 @Test void archivedProjectIsReadOnly(){var p=new Project();p.workspace=new Workspace();p.archived=true;assertEquals(409,assertThrows(ApiError.class,()->access.writable(p)).status.value());}
}
