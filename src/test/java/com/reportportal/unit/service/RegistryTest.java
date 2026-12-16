package com.reportportal.unit.service;
import com.reportportal.mapper.OpenApiMapper;
import com.reportportal.service.report.Registry;
import com.reportportal.client.Remote;
import com.reportportal.repository.file.FilePortalRepository;
import com.reportportal.service.parameter.ParameterTypes;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.reportportal.domain.Models.*;
import static com.reportportal.domain.PublicationModels.*;
class RegistryTest {
 @TempDir Path dir;
 ObjectMapper json=new ObjectMapper(); Remote remote; Source source; Registry registry; final String id="orders:orders";
 @BeforeEach void setup()throws Exception{source=new Source("orders","Orders","http://localhost/spec","http://localhost","NONE",null,null,true);json.writeValue(dir.resolve("sources.json").toFile(),List.of(source));remote=mock(Remote.class);when(remote.spec(source)).thenReturn(getClass().getResourceAsStream("/mock/orders.json").readAllBytes());registry=newRegistry();registry.refresh("orders");}
 private Registry newRegistry() throws Exception {
  var repository = new FilePortalRepository(json, dir.toString());
  return new Registry(json, repository, new OpenApiMapper(), remote, new ParameterTypes(List.of(),repository), "http://localhost,http://localhost:8080", false);
 }
 Config draft(String name){return new Config(false,name,null,List.of(),Map.of());}
 @Test void publicationIsExplicitAndSurvivesRestart()throws Exception{assertTrue(registry.list(false).isEmpty());registry.save(id,draft("Custom"));assertTrue(registry.list(false).isEmpty());registry.publish(id);assertEquals("Custom",registry.get(id,false).name());registry.save(id,draft("New draft"));assertEquals("Custom",registry.get(id,false).name());var restored=newRegistry();assertEquals("Custom",restored.get(id,false).name());assertEquals("New draft",restored.config(id).name());}
 @Test void refreshAndRollbackPreserveSnapshots()throws Exception{registry.save(id,draft("First"));registry.publish(id);long version=registry.history(id).getFirst().version();registry.save(id,draft("Second"));registry.publish(id);registry.refresh("orders");assertEquals("Second",registry.get(id,false).name());registry.rollback(id,version);assertEquals("First",registry.get(id,false).name());registry.disable(id);assertTrue(registry.list(false).isEmpty());assertThrows(IllegalArgumentException.class,()->registry.get(id,false));}
 @Test void failedRefreshDoesNotReplacePublished()throws Exception{registry.publish(id);when(remote.spec(source)).thenReturn("{}".getBytes());assertThrows(IllegalArgumentException.class,()->registry.refresh("orders"));assertFalse(registry.list(false).isEmpty());}
 @Test void groupHierarchyAndVisibility()throws Exception{registry.saveGroup(new CatalogGroup("root","Root",null,10,true));registry.saveGroup(new CatalogGroup("child","Child","root",10,true));registry.save(id,new Config(false,null,null,List.of(),Map.of(),null,"child"));registry.publish(id);assertEquals("Root / Child",registry.get(id,false).category());registry.saveGroup(new CatalogGroup("root","Root",null,10,false));assertTrue(registry.list(false).isEmpty());assertThrows(IllegalArgumentException.class,()->registry.saveGroup(new CatalogGroup("root","Root","child",10,true)));assertThrows(IllegalArgumentException.class,()->registry.deleteGroup("child"));}
 @Test void lookupCyclesRejected()throws Exception{var one=new Lookup("/mock/regions","id","name",null,null,Map.of("city","query:city"),60);var two=new Lookup("/mock/cities","id","name",null,"/data",Map.of("region","query:region"),60);var fields=Map.of("query:region",new FieldOverride(null,null,null,null,null,"SELECT",null,one),"query:city",new FieldOverride(null,null,null,null,null,"SELECT",null,two));assertThrows(IllegalArgumentException.class,()->registry.save(id,new Config(false,null,null,List.of(),fields)));}
 @Test void publishedFormatsRespectAllowlist()throws Exception{registry.save(id,new Config(false,null,null,List.of(),Map.of(),List.of("text/csv"),null));registry.publish(id);assertEquals(List.of("text/csv"),registry.get(id,false).report().formats());}
 @Test void executionSnapshotSurvivesConcurrentDisable()throws Exception{registry.publish(id);var snapshot=registry.executionSnapshot(id);registry.disable(id);assertEquals(id,snapshot.report().report().id());assertThrows(IllegalArgumentException.class,()->registry.executionSnapshot(id));}
}
