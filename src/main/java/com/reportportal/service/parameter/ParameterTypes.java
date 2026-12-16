package com.reportportal.service.parameter;
import java.util.*;
import com.reportportal.domain.parameter.ParameterTypeDefinition;
import com.reportportal.repository.ParameterDefinitionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import static com.reportportal.domain.Models.*;

/** Extension point for UI control compatibility. Wire encoding is based on the API schema, never the UI control. */
@Component
public class ParameterTypes {
    public interface Handler { String name(); boolean supports(Field field, Lookup lookup); }
    private final Map<String,Handler> handlers;
    private volatile Map<String, ParameterTypeDefinition> definitions = Map.of();
    private final ParameterDefinitionRepository repository;
    public Collection<ParameterTypeDefinition> definitions(){return definitions.values().stream().sorted(Comparator.comparing(ParameterTypeDefinition::id)).toList();}
    public String renderer(String id){var d=definitions.get(id);return d==null?id:d.renderer();}
    public synchronized void save(ParameterTypeDefinition d,boolean used)throws Exception{if(d==null||d.id()==null||!d.id().matches("[A-Z][A-Z0-9_]{0,63}")||d.displayName()==null||d.displayName().isBlank()||!handlers.containsKey(d.renderer()))throw new IllegalArgumentException("Invalid type definition");var old=definitions.get(d.id());boolean built=handlers.containsKey(d.id());if(built&&!d.id().equals(d.renderer())||used&&(old==null||!d.enabled()||!old.renderer().equals(d.renderer())))throw new IllegalArgumentException("Type is built-in or in use; renderer/availability cannot change");var next=new LinkedHashMap<>(definitions);next.put(d.id(),new ParameterTypeDefinition(d.id(),d.displayName(),d.renderer(),d.enabled(),built));persist(next);}
    public synchronized void delete(String id,boolean used)throws Exception{if(handlers.containsKey(id)||used)throw new IllegalArgumentException("Built-in or referenced type cannot be deleted");var next=new LinkedHashMap<>(definitions);next.remove(id);persist(next);}
    private void persist(Map<String, ParameterTypeDefinition> next) throws Exception {
        var ordered = next.values().stream().sorted(Comparator.comparing(ParameterTypeDefinition::id)).toList();
        if (repository != null) repository.saveDefinitions(ordered);
        definitions = Map.copyOf(next);
    }

    /** In-memory construction for isolated validator unit tests. */
    public ParameterTypes(List<Handler> extensions) throws Exception {
        this(extensions, null);
    }

    @Autowired
    public ParameterTypes(List<Handler> extensions, ParameterDefinitionRepository repository) throws Exception {
        this.repository = repository;
        Map<String,Handler> map=new LinkedHashMap<>();
        for(String name:List.of("TEXT","TEXTAREA","INTEGER","DECIMAL","DATE","DATE_TIME","CHECKBOX","SWITCH","SELECT","RADIO","SEARCH_SELECT","MULTI_SELECT","CHECKBOX_GROUP","ARRAY","JSON","READ_ONLY","COMBOBOX","SELECT_OR_TEXT","MULTI_COMBOBOX","TAGS","TEXT_LIST")) {
            map.put(name,new Handler(){public String name(){return name;} public boolean supports(Field f,Lookup l){return compatible(name,f,l);}});
        }
        for(Handler h:extensions) {if(map.putIfAbsent(h.name(),h)!=null)throw new IllegalStateException("Duplicate type: "+h.name());}
        handlers=Map.copyOf(map);var defs=new LinkedHashMap<String,ParameterTypeDefinition>();for(String n:handlers.keySet())defs.put(n,new ParameterTypeDefinition(n,n.replace('_',' '),n,true,true));
        if (repository != null) {
            for (var definition : repository.loadDefinitions()) defs.put(definition.id(), definition);
        }
        definitions=Map.copyOf(defs);
    }
    public Set<String> names(){return new TreeSet<>(definitions.values().stream().filter(ParameterTypeDefinition::enabled).map(ParameterTypeDefinition::id).toList());}
    public boolean supports(String type,Field f,Lookup l){ParameterTypeDefinition d=definitions.get(type);Handler h=d==null?null:handlers.get(d.renderer());return d!=null&&d.enabled()&&h!=null&&h.supports(f,l);}
    public static boolean compatible(String type,Field f,Lookup l){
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
