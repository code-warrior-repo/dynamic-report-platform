package com.reportportal;
import java.util.*;
import org.springframework.stereotype.Component;
import static com.reportportal.Models.*;

/** Extension point for UI control compatibility. Wire encoding is based on the API schema, never the UI control. */
@Component
public class ParameterTypes {
    public interface Handler { String name(); boolean supports(Field field, Lookup lookup); }
    private final Map<String,Handler> handlers;
    public record Definition(String id,String displayName,String renderer,boolean enabled,boolean builtIn){}
    private volatile Map<String,Definition> definitions=Map.of();
    private com.reportportal.oracle.OracleDocuments database; private String databaseTypes;
    private java.nio.file.Path file; private com.fasterxml.jackson.databind.ObjectMapper json;
    @org.springframework.beans.factory.annotation.Autowired void configure(com.fasterxml.jackson.databind.ObjectMapper json,@org.springframework.beans.factory.annotation.Value("${portal.data-dir}") String dir,org.springframework.beans.factory.ObjectProvider<com.reportportal.oracle.OracleDocuments> provider,org.springframework.core.env.Environment env)throws Exception{this.json=json;database=provider.getIfAvailable();if(env.acceptsProfiles(org.springframework.core.env.Profiles.of("oracle"))&&database==null)throw new IllegalStateException("Oracle persistence unavailable");if(database!=null){databaseTypes=database.types();if(databaseTypes!=null){var list=json.readerForListOf(Definition.class).<List<Definition>>readValue(databaseTypes);var map=new LinkedHashMap<>(definitions);for(var d:list)map.put(d.id(),d);definitions=Map.copyOf(map);}return;}file=java.nio.file.Path.of(dir,"parameter-types.json");if(java.nio.file.Files.exists(file)){var list=json.readerForListOf(Definition.class).<List<Definition>>readValue(file.toFile());var map=new LinkedHashMap<>(definitions);for(var d:list)map.put(d.id(),d);definitions=Map.copyOf(map);}}
    public Collection<Definition> definitions(){return definitions.values().stream().sorted(Comparator.comparing(Definition::id)).toList();}
    public String renderer(String id){var d=definitions.get(id);return d==null?id:d.renderer();}
    public synchronized void save(Definition d,boolean used)throws Exception{if(d==null||d.id()==null||!d.id().matches("[A-Z][A-Z0-9_]{0,63}")||d.displayName()==null||d.displayName().isBlank()||!handlers.containsKey(d.renderer()))throw new IllegalArgumentException("Invalid type definition");var old=definitions.get(d.id());boolean built=handlers.containsKey(d.id());if(built&&!d.id().equals(d.renderer())||used&&(old==null||!d.enabled()||!old.renderer().equals(d.renderer())))throw new IllegalArgumentException("Type is built-in or in use; renderer/availability cannot change");var next=new LinkedHashMap<>(definitions);next.put(d.id(),new Definition(d.id(),d.displayName(),d.renderer(),d.enabled(),built));persist(next);}
    public synchronized void delete(String id,boolean used)throws Exception{if(handlers.containsKey(id)||used)throw new IllegalArgumentException("Built-in or referenced type cannot be deleted");var next=new LinkedHashMap<>(definitions);next.remove(id);persist(next);}
    private void persist(Map<String,Definition> next)throws Exception{if(database!=null){String payload=json.writeValueAsString(next.values());database.saveTypes(databaseTypes,payload);databaseTypes=payload;}else if(file!=null){java.nio.file.Files.createDirectories(file.getParent());var tmp=java.nio.file.Files.createTempFile(file.getParent(),"types-",".tmp");try{json.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(),next.values());java.nio.file.Files.move(tmp,file,java.nio.file.StandardCopyOption.REPLACE_EXISTING,java.nio.file.StandardCopyOption.ATOMIC_MOVE);}finally{java.nio.file.Files.deleteIfExists(tmp);}}definitions=Map.copyOf(next);}

    public ParameterTypes(List<Handler> extensions) {
        Map<String,Handler> map=new LinkedHashMap<>();
        for(String name:List.of("TEXT","TEXTAREA","INTEGER","DECIMAL","DATE","DATE_TIME","CHECKBOX","SWITCH","SELECT","RADIO","SEARCH_SELECT","MULTI_SELECT","CHECKBOX_GROUP","ARRAY","JSON","READ_ONLY","COMBOBOX","SELECT_OR_TEXT","MULTI_COMBOBOX","TAGS","TEXT_LIST")) {
            map.put(name,new Handler(){public String name(){return name;} public boolean supports(Field f,Lookup l){return compatible(name,f,l);}});
        }
        for(Handler h:extensions) {if(map.putIfAbsent(h.name(),h)!=null)throw new IllegalStateException("Duplicate type: "+h.name());}
        handlers=Map.copyOf(map);var defs=new LinkedHashMap<String,Definition>();for(String n:handlers.keySet())defs.put(n,new Definition(n,n.replace('_',' '),n,true,true));definitions=Map.copyOf(defs);
    }
    public Set<String> names(){return new TreeSet<>(definitions.values().stream().filter(Definition::enabled).map(Definition::id).toList());}
    public boolean supports(String type,Field f,Lookup l){Definition d=definitions.get(type);Handler h=d==null?null:handlers.get(d.renderer());return d!=null&&d.enabled()&&h!=null&&h.supports(f,l);}
    static boolean compatible(String type,Field f,Lookup l){
        String base=f.type();
        if(type.equals(base))return true;
        if(List.of("COMBOBOX","SELECT_OR_TEXT").contains(type))return List.of("TEXT","SELECT").contains(base);
        if(List.of("MULTI_COMBOBOX","TAGS","TEXT_LIST").contains(type))return List.of("ARRAY","MULTI_SELECT").contains(base)&&"string".equals(f.schema().path("items").path("type").asText());
        if(type.equals("READ_ONLY"))return true;
        if(type.equals("TEXTAREA"))return base.equals("TEXT");
        if(type.equals("SWITCH"))return base.equals("CHECKBOX");
        if(List.of("SELECT","RADIO","SEARCH_SELECT").contains(type))return base.equals("SELECT")||l!=null&&List.of("TEXT","INTEGER","DECIMAL").contains(base);
        return List.of("MULTI_SELECT","CHECKBOX_GROUP").contains(type)&&(base.equals("MULTI_SELECT")||l!=null&&base.equals("ARRAY"));
    }
}
