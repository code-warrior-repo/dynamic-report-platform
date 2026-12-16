package com.reportportal.validation;

import com.reportportal.client.Remote;
import com.reportportal.service.parameter.ParameterTypes;
import com.reportportal.domain.PublicationModels.Store;
import java.util.*;
import static com.reportportal.domain.Models.*;

/** Validates a draft against the discovered contract and current catalog. */
public final class ReportConfigValidator {
    private final ParameterTypes types;
    public ReportConfigValidator(ParameterTypes types) { this.types = types; }
    public void validate(Report r, Config c, Store state){
        DateRules.checkConfiguration(r,c);
        if(c==null||c.groups()==null||c.fields()==null)throw new IllegalArgumentException("Groups and fields required");
        if(c.catalogGroupId()!=null&&!c.catalogGroupId().isBlank()&&!state.groups().containsKey(c.catalogGroupId()))throw new IllegalArgumentException("Unknown catalog group");
        if(c.formats()!=null&&(c.formats().isEmpty()||!r.formats().containsAll(c.formats())))throw new IllegalArgumentException("Invalid output formats");
        if(c.defaultFormat()!=null&&!(c.formats()==null?r.formats():c.formats()).contains(c.defaultFormat()))throw new IllegalArgumentException("Default format must be enabled");
        var groups=new HashSet<String>();for(Group g:c.groups())if(g==null||g.label()==null||g.label().isBlank()||g.id()==null||g.id().isBlank()||!groups.add(g.id())||g.columns()<1||g.columns()>4)throw new IllegalArgumentException("Invalid parameter group");
        var graph=new HashMap<String,Set<String>>();var fieldIds=new HashSet<String>();r.fields().forEach(f->fieldIds.add(f.id()));
        for(var e:c.fields().entrySet()){
            Field f=r.fields().stream().filter(x->x.id().equals(e.getKey())).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown field: "+e.getKey()));var o=e.getValue();if(o==null)throw new IllegalArgumentException("Null field override");
            if(o.checkboxPosition()!=null&&!Set.of("LEFT","RIGHT","ABOVE","BELOW").contains(o.checkboxPosition()))throw new IllegalArgumentException("Invalid checkbox position");
            if(f.required()&&Boolean.FALSE.equals(o.required()))throw new IllegalArgumentException("Cannot relax API-required field");
            if(Boolean.FALSE.equals(o.visible())&&(f.required()||Boolean.TRUE.equals(o.required()))&&(o.defaultValue()==null||o.defaultValue().isNull()||o.defaultValue().isTextual()&&o.defaultValue().asText().isBlank()||o.defaultValue().isArray()&&o.defaultValue().isEmpty()))throw new IllegalArgumentException("Hidden mandatory field requires a fixed value");
            if(o.groupId()!=null&&!o.groupId().isBlank()&&!groups.contains(o.groupId()))throw new IllegalArgumentException("Unknown parameter group");
            if(o.type()!=null&&!types.supports(o.type(),f,o.lookup()))throw new IllegalArgumentException("Incompatible control: "+f.id());
            if(o.type()!=null&&"READ_ONLY".equals(types.renderer(o.type()))&&o.defaultValue()==null&&f.schema().get("default")==null)throw new IllegalArgumentException("Read-only requires a default");
            if(o.defaultValue()!=null&&!o.defaultValue().isNull())SchemaValueValidator.validate(f.schema(),o.defaultValue());
            if(o.lookup()!=null){var l=o.lookup();Remote.checkPath(l.path());if(l.valueKey()==null||l.labelKey()==null)throw new IllegalArgumentException("Lookup value and label keys required");if(l.responsePointer()!=null&&!l.responsePointer().isBlank()&&!l.responsePointer().startsWith("/"))throw new IllegalArgumentException("Lookup response pointer must be a JSON pointer");if(l.sourceId()!=null&&!l.sourceId().isBlank()&&state.sources().stream().noneMatch(source->l.sourceId().equals(source.id())))throw new IllegalArgumentException("Unknown lookup source");var deps=l.dependencies()==null?Set.<String>of():new HashSet<>(l.dependencies().values());if(!fieldIds.containsAll(deps))throw new IllegalArgumentException("Unknown lookup dependency");graph.put(f.id(),deps);}
        }
        for(String f:graph.keySet())visit(f,graph,new HashSet<>(),new HashSet<>());
    }
    private static void visit(String f,Map<String,Set<String>> graph,Set<String> active,Set<String> done){if(done.contains(f))return;if(!active.add(f))throw new IllegalArgumentException("Circular lookup dependency");for(String d:graph.getOrDefault(f,Set.of()))visit(d,graph,active,done);active.remove(f);done.add(f);}
}
