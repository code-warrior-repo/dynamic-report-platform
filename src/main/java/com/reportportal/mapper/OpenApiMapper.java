package com.reportportal.mapper;
import com.reportportal.client.Remote;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.stereotype.Component;
import java.util.*;
import static com.reportportal.domain.Models.*;
@Component
public class OpenApiMapper {
 public List<Report> map(String source,JsonNode root){
  if(!root.path("openapi").asText().startsWith("3.")||!root.path("paths").isObject())throw new IllegalArgumentException("Expected OpenAPI 3 JSON");
  var reports=new ArrayList<Report>();var ids=new HashSet<String>();
  root.path("paths").fields().forEachRemaining(p->{Remote.checkPath(p.getKey());JsonNode item=resolve(root,p.getValue(),0);for(String method:List.of("get","post")){
   JsonNode op=item.path(method);if(!op.isObject()||op.path("x-report").isBoolean()&&!op.path("x-report").asBoolean())continue;
   var formats=new LinkedHashSet<String>();op.path("responses").fields().forEachRemaining(r->{if(r.getKey().matches("2[0-9][0-9]|2XX"))resolve(root,r.getValue(),0).path("content").fieldNames().forEachRemaining(formats::add);});if(formats.isEmpty())continue;
   String id=source+":"+op.path("operationId").asText(method+":"+p.getKey());if(!ids.add(id))throw new IllegalArgumentException("Duplicate operation: "+id);
   Map<String,Field> fields=new LinkedHashMap<>();for(JsonNode params:List.of(item.path("parameters"),op.path("parameters")))for(JsonNode raw:params){JsonNode param=resolve(root,raw,0);String loc=param.path("in").asText(),name=param.path("name").asText();if(!List.of("query","path","header").contains(loc))throw new IllegalArgumentException("Unsupported parameter location: "+loc);JsonNode schema=resolve(root,param.path("schema"),0);String style=param.path("style").asText(loc.equals("query")?"form":"simple");Field f=field(loc,name,schema,loc.equals("path")||param.path("required").asBoolean(),style,param.path("explode").asBoolean(style.equals("form")));fields.put(f.id(),f);}
   JsonNode body=resolve(root,op.path("requestBody"),0);if(body.isObject()){
    if(!method.equals("post"))throw new IllegalArgumentException("GET request bodies unsupported: "+id);
    JsonNode schema=resolve(root,body.path("content").path("application/json").path("schema"),0);if(!schema.path("properties").isObject())throw new IllegalArgumentException("Only object JSON request bodies supported: "+id);
    Set<String> req=new HashSet<>();schema.path("required").forEach(n->req.add(n.asText()));schema.path("properties").fields().forEachRemaining(e->{Field f=field("body",e.getKey(),resolve(root,e.getValue(),0),req.contains(e.getKey()),"json",false);fields.put(f.id(),f);});}
   reports.add(new Report(id,source,op.path("tags").path(0).asText("Other"),op.path("summary").asText(id),op.path("description").asText(""),method.toUpperCase(Locale.ROOT),p.getKey(),List.copyOf(fields.values()),List.copyOf(formats),body.path("required").asBoolean()));
  }});return List.copyOf(reports);
 }
 public static JsonNode resolve(JsonNode root,JsonNode n,int depth){if(depth>30)throw new IllegalArgumentException("Reference nesting too deep");if(n.has("$ref")){String ref=n.path("$ref").asText();if(!ref.startsWith("#/"))throw new IllegalArgumentException("Remote refs are not supported");JsonNode target=root.at(ref.substring(1));if(target.isMissingNode())throw new IllegalArgumentException("Missing ref: "+ref);return resolve(root,target,depth+1);}if(n.isObject()){ObjectNode copy=JsonNodeFactory.instance.objectNode();n.fields().forEachRemaining(e->copy.set(e.getKey(),resolve(root,e.getValue(),depth+1)));return copy;}if(n.isArray()){ArrayNode a=JsonNodeFactory.instance.arrayNode();n.forEach(x->a.add(resolve(root,x,depth+1)));return a;}return n;}
 public static Field field(String loc,String name,JsonNode schema,boolean required,String style,boolean explode){if(!schema.isObject()||!List.of("string","integer","number","boolean","array","object").contains(schema.path("type").asText()))throw new IllegalArgumentException("Explicit supported schema type required: "+name);if(schema.has("oneOf")||schema.has("anyOf")||schema.has("allOf"))throw new IllegalArgumentException("Composite schemas unsupported: "+name);return new Field(loc+":"+name,name,loc,schema.path("title").asText(name),type(schema),required,schema,style,explode);}
 public static String type(JsonNode s){return switch(s.path("type").asText("string")){case "array"->s.path("items").has("enum")?"MULTI_SELECT":"ARRAY";case "boolean"->"CHECKBOX";case "integer"->s.has("enum")?"SELECT":"INTEGER";case "number"->s.has("enum")?"SELECT":"DECIMAL";case "object"->"JSON";default->s.has("enum")?"SELECT":switch(s.path("format").asText()){case "date"->"DATE";case "date-time"->"DATE_TIME";default->"TEXT";};};}
}
