package com.reportportal.service.report;
import com.reportportal.validation.ReportConfigValidator;
import com.reportportal.validation.SourceConfigValidator;
import com.reportportal.auth.LocalAuth;
import com.reportportal.mapper.OpenApiMapper;
import com.reportportal.service.parameter.ParameterTypes;
import com.reportportal.client.Remote;

import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import com.reportportal.repository.ReportStateRepository;
import com.reportportal.domain.parameter.ParameterTypeDefinition;
import java.time.Instant;
import java.util.*;
import static com.reportportal.domain.Models.*;
import static com.reportportal.domain.PublicationModels.*;

@Service
public class Registry {
    private final ObjectMapper json;
    private final ReportStateRepository repository;
    private final OpenApiMapper mapper;
    private final Remote remote;
    private final ParameterTypes types;
    private final ReportConfigValidator configValidator;
    private final Set<String> allowedOrigins;
    private volatile Store state;
    private final boolean production;

    public Registry(ObjectMapper json, ReportStateRepository repository, OpenApiMapper mapper,
                    Remote remote, ParameterTypes types,
                    @Value("${portal.allowed-origins:http://localhost:8080}") String origins,
                    @Value("${portal.production:false}") boolean production) throws Exception {
        this.json = json;
        this.repository = repository;
        this.mapper = mapper;
        this.remote = remote;
        this.types = types;
        this.configValidator = new ReportConfigValidator(types);
        this.production = production;
        this.allowedOrigins = new HashSet<>(Arrays.stream(origins.split(",")).map(String::trim).toList());
        state = repository.loadState();
        state.sources().forEach(this::validateSource);
    }
    public List<Source> sources(){return List.copyOf(state.sources());}
    public Source source(String id){return source(state,id);}
    private static Source source(Store snapshot,String id){return snapshot.sources().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown source"));}
    private void validateSource(Source source) {
        SourceConfigValidator.validate(source, allowedOrigins, production);
    }
    public synchronized void saveSource(Source s)throws Exception {
        validateSource(s);var a=new ArrayList<>(state.sources());
        var existing=a.stream().filter(x->x.id().equals(s.id())).findFirst();
        if(existing.isPresent()&&state.published().values().stream().anyMatch(r->r.report().sourceId().equals(s.id()))){Source old=existing.get();if(!Objects.equals(old.baseUrl(),s.baseUrl())||!Objects.equals(old.authType(),s.authType())||!Objects.equals(old.credentialEnv(),s.credentialEnv())||!Objects.equals(old.apiKeyHeader(),s.apiKeyHeader()))throw new IllegalArgumentException("Disable all published reports before changing source execution settings");}
        a.removeIf(x->x.id().equals(s.id()));a.add(s);commit(state.discovered(),state.drafts(),state.published(),state.history(),state.groups(),a,"SOURCE_SAVE",s.id());
    }
    public synchronized void deleteSource(String id)throws Exception{
        source(id);if(state.published().values().stream().anyMatch(r->r.report().sourceId().equals(id)))throw new IllegalArgumentException("Disable published reports first");
        var a=state.sources().stream().filter(s->!s.id().equals(id)).toList();var d=new HashMap<>(state.discovered());d.remove(id);var specs=new HashMap<>(state.specifications()==null?Map.<String,JsonNode>of():state.specifications());specs.remove(id);commit(d,state.drafts(),state.published(),state.history(),state.groups(),a,"SOURCE_DELETE",id,specs);
    }
    public void testSource(String id)throws Exception{Source s=source(id);mapper.map(id,json.readTree(remote.spec(s)));}
    public List<Change> refresh(String id)throws Exception {
        Source s=source(id);if(!s.enabled())throw new IllegalArgumentException("Source disabled");
        JsonNode spec=json.readTree(remote.spec(s));List<Report> next=mapper.map(id,spec);
        synchronized(this){if(!s.equals(source(id)))throw new IllegalArgumentException("Source changed during refresh");return importReports(id,next,spec);}
    }
    public synchronized List<Change> importSpec(String id,JsonNode spec)throws Exception{source(id);return importReports(id,mapper.map(id,spec),spec);}
    private List<Change> importReports(String id,List<Report> list,JsonNode spec)throws Exception{
        Map<String,Report> old=new HashMap<>();state.discovered().getOrDefault(id,List.of()).forEach(r->old.put(r.id(),r));var changes=new ArrayList<Change>();
        for(Report r:list){Report previous=old.remove(r.id());if(previous==null||!previous.equals(r))changes.add(new Change(r.id(),previous==null?"ADDED":"MODIFIED",r.name()));}
        old.values().forEach(r->changes.add(new Change(r.id(),"REMOVED",r.name())));var d=new HashMap<>(state.discovered());d.put(id,list);
        var specs=new HashMap<>(state.specifications()==null?Map.<String,JsonNode>of():state.specifications());specs.put(id,spec.deepCopy());commit(d,state.drafts(),state.published(),state.history(),state.groups(),state.sources(),"REFRESH",id,specs);return changes;
    }
    private void commit(Map<String,List<Report>> d,Map<String,Config> c,Map<String,EffectiveReport> p,Map<String,List<Revision>> h,Map<String,CatalogGroup> g,List<Source> s,String action,String target)throws Exception{
        commit(d,c,p,h,g,s,action,target,state.specifications()==null?Map.of():state.specifications());
    }
    private void commit(Map<String,List<Report>> d,Map<String,Config> c,Map<String,EffectiveReport> p,Map<String,List<Revision>> h,Map<String,CatalogGroup> g,List<Source> s,String action,String target,Map<String,JsonNode> specs)throws Exception{
        var audit=new ArrayList<>(state.audit());if(audit.size()>=10000)audit.subList(0,audit.size()-9999).clear();audit.add(new Audit(Instant.now().toString(),actor(),action,target));
        Store next=new Store(Map.copyOf(d),Map.copyOf(c),Map.copyOf(p),Map.copyOf(h),Map.copyOf(g),List.copyOf(s),List.copyOf(audit),state.version()+1,Map.copyOf(specs));
        repository.saveState(state, next);
        state = next;
    }
    public synchronized void businessEvent(String action,String target)throws Exception{commit(state.discovered(),state.drafts(),state.published(),state.history(),state.groups(),state.sources(),action,target);}
    private static String actor(){return LocalAuth.actor();}
    private static Config defaults(){return new Config(false,null,null,List.of(),Map.of());}
    private static Map<String,Report> discovered(Store s){var out=new HashMap<String,Report>();s.discovered().values().forEach(rs->rs.forEach(r->out.put(r.id(),r)));return out;}
    private Report definition(String id){Report r=discovered(state).get(id);if(r==null)throw new IllegalArgumentException("Report not in latest specification");return r;}
    private static boolean visible(Store s,EffectiveReport r){
        if(!s.sources().stream().anyMatch(x->x.id().equals(r.report().sourceId())&&x.enabled()))return false;
        String id=r.catalogGroupId();while(id!=null&&!id.isBlank()){CatalogGroup g=s.groups().get(id);if(g==null||!g.enabled())return false;id=g.parentId();}return true;
    }
    public List<EffectiveReport> list(boolean admin){Store s=state;var d=discovered(s);List<EffectiveReport> out=new ArrayList<>();if(admin){d.values().forEach(r->{var e=effective(r,s.drafts().getOrDefault(r.id(),defaults()),s.published().containsKey(r.id()),s.groups());out.add(new EffectiveReport(r,e.enabled(),e.name(),e.category(),e.groups(),e.fields(),e.catalogGroupId(),e.rules(),e.defaultFormat()));});s.published().forEach((id,r)->{if(!d.containsKey(id))out.add(r);});}else{s.published().values().stream().filter(r->visible(s,r)).forEach(out::add);}return out.stream().sorted(Comparator.comparing(EffectiveReport::category).thenComparing(EffectiveReport::name)).toList();}
    public EffectiveReport get(String id,boolean admin){if(!admin){Store s=state;EffectiveReport r=s.published().get(id);if(r!=null&&visible(s,r))return r;throw new IllegalArgumentException("Report unavailable");}return list(true).stream().filter(r->r.report().id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Report unavailable"));}
    public record ExecutionSnapshot(EffectiveReport report, Source source, Map<String,Source> sources, long version) {}
    public ExecutionSnapshot executionSnapshot(String id){Store snapshot=state;EffectiveReport r=snapshot.published().get(id);if(r==null||!visible(snapshot,r))throw new IllegalArgumentException("Report unavailable");var sources=new HashMap<String,Source>();snapshot.sources().forEach(s->sources.put(s.id(),s));return new ExecutionSnapshot(r,source(snapshot,r.report().sourceId()),Map.copyOf(sources),snapshot.version());}
    public synchronized ExecutionSnapshot previewSnapshot(String id,String field,Lookup lookup){Report r=definition(id);Config c=state.drafts().getOrDefault(id,defaults());var overrides=new HashMap<>(c.fields());var old=overrides.getOrDefault(field,new FieldOverride(null,null,null,null,null,null,null,null));overrides.put(field,new FieldOverride(old.label(),old.required(),old.visible(),old.order(),old.groupId(),null,old.defaultValue(),lookup,old.checkboxPosition()));var draft=new Config(false,c.name(),c.category(),c.groups(),overrides,c.formats(),c.catalogGroupId(),c.description(),c.rules(),c.defaultFormat());validate(r,draft);var sources=new HashMap<String,Source>();state.sources().forEach(x->sources.put(x.id(),x));return new ExecutionSnapshot(effective(r,draft,false,state.groups()),source(r.sourceId()),Map.copyOf(sources),-1);}
    public synchronized void saveType(ParameterTypeDefinition d)throws Exception{if(d==null||d.id()==null)throw new IllegalArgumentException("Type ID required");types.save(d,typeUsed(d.id()));}
    public synchronized void deleteType(String id)throws Exception{types.delete(id,typeUsed(id));}
    synchronized boolean typeUsed(String id){return state.discovered().values().stream().flatMap(Collection::stream).anyMatch(r->r.fields().stream().anyMatch(f->id.equals(f.type())))||state.drafts().values().stream().anyMatch(c->c.fields().values().stream().anyMatch(f->id.equals(f.type())))||state.history().values().stream().flatMap(Collection::stream).anyMatch(h->h.config()!=null&&h.config().fields().values().stream().anyMatch(f->id.equals(f.type())))||state.published().values().stream().anyMatch(r->r.fields().stream().anyMatch(f->id.equals(f.type())));}
    public Config config(String id){get(id,true);return state.drafts().getOrDefault(id,defaults());}
    public Status status(String id){Store s=state;var r=discovered(s).get(id);var p=s.published().get(id);return new Status(id,p!=null,p!=null&&(r==null||!p.equals(effective(r,s.drafts().getOrDefault(id,defaults()),true,s.groups()))),r!=null,s.version());}
    public List<Revision> history(String id){return state.history().getOrDefault(id,List.of());}
    public List<Audit> audit(){return state.audit();}
    public Collection<CatalogGroup> groups(){return state.groups().values().stream().sorted(Comparator.comparingInt(CatalogGroup::order)).toList();}
    public synchronized void saveGroup(CatalogGroup g)throws Exception{
        if(g.id()==null||!g.id().matches("[A-Za-z0-9_-]{1,80}")||g.label()==null||g.label().isBlank())throw new IllegalArgumentException("Invalid group");
        var groups=new HashMap<>(state.groups());groups.put(g.id(),g);var seen=new HashSet<String>();String id=g.id();while(id!=null&&!id.isBlank()){if(!seen.add(id)||!groups.containsKey(id))throw new IllegalArgumentException("Invalid group hierarchy");id=groups.get(id).parentId();}
        commit(state.discovered(),state.drafts(),state.published(),state.history(),groups,state.sources(),"GROUP_SAVE",g.id());
    }
    public synchronized void deleteGroup(String id)throws Exception{
        if(state.groups().values().stream().anyMatch(g->id.equals(g.parentId()))||state.drafts().values().stream().anyMatch(c->id.equals(c.catalogGroupId()))||state.published().values().stream().anyMatch(r->id.equals(r.catalogGroupId())))throw new IllegalArgumentException("Group still referenced");
        var groups=new HashMap<>(state.groups());groups.remove(id);commit(state.discovered(),state.drafts(),state.published(),state.history(),groups,state.sources(),"GROUP_DELETE",id);
    }
    public synchronized void save(String id,Config c)throws Exception{
        validate(definition(id),c);var next=new HashMap<>(state.drafts());next.put(id,c);commit(state.discovered(),next,state.published(),state.history(),state.groups(),state.sources(),"DRAFT_SAVE",id);
    }
    private void validate(Report report, Config config) {
        configValidator.validate(report, config, state);
    }
    public synchronized void publish(String id)throws Exception{Report r=definition(id);Config c=state.drafts().getOrDefault(id,defaults());validate(r,c);if(!source(r.sourceId()).enabled())throw new IllegalArgumentException("Source disabled");publishSnapshot(id,effective(r,c,true,state.groups()),c,"PUBLISH");}
    public synchronized void disable(String id)throws Exception{get(id,true);publishSnapshot(id,null,state.drafts().getOrDefault(id,defaults()),"DISABLE");}
    public synchronized void rollback(String id,long version)throws Exception{Revision rev=history(id).stream().filter(r->r.version()==version&&r.snapshot()!=null).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown published revision"));if(!source(rev.snapshot().report().sourceId()).enabled())throw new IllegalArgumentException("Source disabled");if(rev.snapshot().catalogGroupId()!=null&&!state.groups().containsKey(rev.snapshot().catalogGroupId()))throw new IllegalArgumentException("Historical group no longer exists");publishSnapshot(id,rev.snapshot(),rev.config(),"ROLLBACK");}
    private void publishSnapshot(String id,EffectiveReport snapshot,Config c,String action)throws Exception{
        var p=new HashMap<>(state.published());if(snapshot==null)p.remove(id);else p.put(id,snapshot);var h=new HashMap<>(state.history());var list=new ArrayList<>(h.getOrDefault(id,List.of()));list.add(new Revision(state.version()+1,Instant.now().toString(),actor(),action,snapshot,c));if(list.size()>100)list.subList(0,list.size()-100).clear();h.put(id,List.copyOf(list));commit(state.discovered(),state.drafts(),p,h,state.groups(),state.sources(),action,id);
    }
    private EffectiveReport effective(Report r,Config c,boolean enabled,Map<String,CatalogGroup> groups){
        var fields=new ArrayList<EffectiveField>();int i=0;
        for(Field f:r.fields()){var o=c.fields().getOrDefault(f.id(),new FieldOverride(null,null,null,null,null,null,null,null));boolean req=f.required()||Boolean.TRUE.equals(o.required());fields.add(new EffectiveField(f,o.label()==null?f.label():o.label(),o.type()!=null&&types.supports(o.type(),f,o.lookup())?types.renderer(o.type()):f.type(),req,!Boolean.FALSE.equals(o.visible()),o.order()==null?(i+1)*10:o.order(),o.groupId(),o.defaultValue()==null?f.schema().get("default"):o.defaultValue(),o.lookup(),Objects.toString(o.checkboxPosition(),"LEFT")));i++;}
        fields.sort(Comparator.comparingInt(EffectiveField::order));String category=c.category()==null?r.category():c.category();
        if(c.catalogGroupId()!=null&&groups.containsKey(c.catalogGroupId())){var parts=new ArrayList<String>();String id=c.catalogGroupId();while(id!=null&&groups.containsKey(id)){var g=groups.get(id);parts.addFirst(g.label());id=g.parentId();}category=String.join(" / ",parts);}
        Report filtered=new Report(r.id(),r.sourceId(),r.category(),r.name(),c.description()==null?r.description():c.description(),r.method(),r.path(),r.fields(),c.formats()==null?r.formats():List.copyOf(c.formats()),r.bodyRequired());
        return new EffectiveReport(filtered,enabled,c.name()==null?r.name():c.name(),category,c.groups().stream().sorted(Comparator.comparingInt(Group::order)).toList(),List.copyOf(fields),c.catalogGroupId(),c.rules()==null?List.of():List.copyOf(c.rules()),c.defaultFormat()==null?filtered.formats().getFirst():c.defaultFormat());
    }
}
