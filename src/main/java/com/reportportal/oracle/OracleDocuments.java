package com.reportportal.oracle;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import jakarta.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.function.Function;

/** Transactional, row-granular storage adapter. Registry remains the single-instance cache owner. */
@Service @Profile("oracle")
public class OracleDocuments {
 @PersistenceContext private EntityManager em;
 @org.springframework.beans.factory.annotation.Value("${portal.oracle.migrate-v32:false}") private boolean migrateV32;
 private final ObjectMapper json;
 public OracleDocuments(ObjectMapper json){this.json=json;}
 private static String key(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 private JsonNode parse(String value){try{return json.readTree(value);}catch(Exception e){throw new IllegalStateException("Invalid persisted JSON",e);}}
 private <T extends DocumentRow> List<T> rows(Class<T> type){return em.createQuery("select r from "+type.getSimpleName()+" r",type).getResultList();}
 private <T extends DocumentRow> ObjectNode object(Class<T> type){var out=json.createObjectNode();for(var r:rows(type))out.set(r.key,parse(r.payload));return out;}
 private AppConfigEntity metadata(String name,boolean lock){var row=em.find(AppConfigEntity.class,key(name),lock?LockModeType.PESSIMISTIC_WRITE:LockModeType.PESSIMISTIC_READ);if(row==null)throw new IllegalStateException("Missing Oracle metadata; execute V3.3 DDL");return row;}
 private long revision(AppConfigEntity row){return parse(row.payload).path("revision").asLong(-1);}
 private void advance(AppConfigEntity row,long value){row.update(row.id,row.key,json.createObjectNode().put("revision",value).toString());}
 private <T extends DocumentRow> void sync(Class<T> type,Map<String,JsonNode> before,Map<String,JsonNode> after){
   for(String k:before.keySet())if(!after.containsKey(k)){var old=em.find(type,key(k));if(old!=null)em.remove(old);}
   after.forEach((k,v)->{if(v.equals(before.get(k)))return;var row=em.find(type,key(k));if(row==null){try{row=type.getDeclaredConstructor().newInstance();}catch(Exception e){throw new IllegalStateException(e);}row.update(key(k),k,v.toString());em.persist(row);}else row.update(row.id,k,v.toString());});
 }
 private static Map<String,JsonNode> map(JsonNode node){var result=new LinkedHashMap<String,JsonNode>();node.fields().forEachRemaining(e->result.put(e.getKey(),e.getValue()));return result;}
 private static Map<String,JsonNode> indexed(JsonNode node,Function<JsonNode,String> id){var result=new LinkedHashMap<String,JsonNode>();node.forEach(n->result.put(id.apply(n),n));return result;}
 private static Map<String,JsonNode> reports(JsonNode root){var out=new LinkedHashMap<String,JsonNode>();root.path("discovered").forEach(a->a.forEach(r->out.put(r.path("id").asText(),r)));return out;}
 private Map<String,JsonNode> versions(JsonNode root){var out=new LinkedHashMap<String,JsonNode>();root.path("history").fields().forEachRemaining(e->e.getValue().forEach(v->{var n=json.createObjectNode();n.put("reportId",e.getKey());n.set("revision",v);out.put(e.getKey()+":"+v.path("version").asLong(),n);}));return out;}
 /** Draft lookup projection for SQL inspection. Published lookup definitions stay frozen in snapshots. */
 private Map<String,JsonNode> lookups(JsonNode root){var result=new LinkedHashMap<String,JsonNode>();root.path("drafts").fields().forEachRemaining(report->report.getValue().path("fields").fields().forEachRemaining(field->{var lookup=field.getValue().get("lookup");if(lookup!=null&&!lookup.isNull()){var row=json.createObjectNode().put("reportId",report.getKey()).put("fieldId",field.getKey());row.set("lookup",lookup);result.put(report.getKey()+"|"+field.getKey(),row);}}));return result;}
 private Map<String,JsonNode> audits(JsonNode root){var out=new LinkedHashMap<String,JsonNode>();var a=root.path("audit");long start=root.path("version").asLong()-a.size()+1;for(var v:a)out.put(String.format(Locale.ROOT,"%020d",start++),v);return out;}
 @Transactional public String state(){
   long rev=revision(metadata("state",false));if(rev<0)return null;
   var root=json.createObjectNode();root.put("version",rev);
   var discovered=root.putObject("discovered");for(var r:rows(ReportEntity.class)){var n=parse(r.payload);discovered.withArray(n.path("sourceId").asText()).add(n);}
   var sources=root.putArray("sources");rows(ApiSourceEntity.class).stream().sorted(Comparator.comparing(r->r.key)).forEach(r->{sources.add(parse(r.payload));if(!discovered.has(r.key))discovered.putArray(r.key);});
   root.set("specifications",object(ApiSpecificationEntity.class));root.set("groups",object(ReportGroupEntity.class));root.set("drafts",object(ReportDraftEntity.class));root.set("published",object(ReportPublishedEntity.class));
   var history=root.putObject("history");rows(ReportVersionEntity.class).stream().map(r->parse(r.payload)).sorted(Comparator.comparingLong(n->n.path("revision").path("version").asLong())).forEach(n->history.withArray(n.path("reportId").asText()).add(n.path("revision")));
   var audit=root.putArray("audit");rows(AuditLogEntity.class).stream().sorted(Comparator.comparing(r->r.key)).forEach(r->audit.add(parse(r.payload)));return root.toString();
 }
 @Transactional public void saveState(String previous,String next){
   var meta=metadata("state",true);var before=previous==null?json.createObjectNode():parse(previous);var after=parse(next);
   if(revision(meta)!=(previous==null?-1:before.path("version").asLong()))throw new IllegalStateException("Database state changed; restart before editing");
   sync(ApiSourceEntity.class,indexed(before.path("sources"),n->n.path("id").asText()),indexed(after.path("sources"),n->n.path("id").asText()));
   sync(ApiSpecificationEntity.class,map(before.path("specifications")),map(after.path("specifications")));
   sync(ReportGroupEntity.class,map(before.path("groups")),map(after.path("groups")));
   sync(ReportEntity.class,reports(before),reports(after));
   sync(ReportDraftEntity.class,map(before.path("drafts")),map(after.path("drafts")));
   sync(ReportPublishedEntity.class,map(before.path("published")),map(after.path("published")));
   sync(ReportVersionEntity.class,versions(before),versions(after));
   sync(AuditLogEntity.class,audits(before),audits(after));
   sync(LookupConfigEntity.class,lookups(before),lookups(after));
   advance(meta,after.path("version").asLong());em.flush();
 }
 @Transactional public String types(){if(migrateV32)migrateLegacy();if(revision(metadata("types",false))<0)return null;var a=json.createArrayNode();rows(ParameterTypeEntity.class).stream().sorted(Comparator.comparing(r->r.key)).forEach(r->a.add(parse(r.payload)));return a.toString();}
 @Transactional public void saveTypes(String previous,String next){var meta=metadata("types",true);var old=previous==null?Map.<String,JsonNode>of():indexed(parse(previous),n->n.path("id").asText());var current=map(object(ParameterTypeEntity.class));if(!old.equals(current)||(previous==null)!=(revision(meta)<0))throw new IllegalStateException("Database types changed; restart before editing");sync(ParameterTypeEntity.class,old,indexed(parse(next),n->n.path("id").asText()));advance(meta,revision(meta)+1);em.flush();}
 /** Opt-in database-to-database migration, invoked before the registry loads. Legacy tables are untouched. */
 private void migrateLegacy(){
   var stateMeta=metadata("state",true);var typeMeta=metadata("types",true);
   if(revision(stateMeta)>=0||revision(typeMeta)>=0)throw new IllegalStateException("V3.3 already initialized; remove migrate-v32 flag (migration never overwrites)");
   String oldState=legacy("RP_PLATFORM_STATE");String oldTypes=legacy("RP_PARAMETER_TYPES");
   if(oldState==null)throw new IllegalStateException("No V3.2 state to migrate");
   saveState(null,oldState);if(oldTypes!=null)saveTypes(null,oldTypes);
 }
 private String legacy(String table){var result=em.createNativeQuery("SELECT PAYLOAD FROM "+table+" WHERE DOC_ID = 'CURRENT'").getResultList();if(result.isEmpty())return null;Object value=result.getFirst();if(value instanceof String text)return text;if(value instanceof java.sql.Clob clob){try(var reader=clob.getCharacterStream()){var writer=new java.io.StringWriter();reader.transferTo(writer);return writer.toString();}catch(Exception e){throw new IllegalStateException("Cannot read legacy CLOB",e);}}throw new IllegalStateException("Unexpected legacy payload type");}
 @Transactional public void operationalEvent(boolean execution,JsonNode payload){String id=payload.path("id").asText();DocumentRow row=execution?new ExecutionLogEntity():new SyncLogEntity();row.update(key(id),id,payload.toString());em.persist(row);}
}
