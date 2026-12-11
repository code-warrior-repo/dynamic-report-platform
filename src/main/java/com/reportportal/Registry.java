package com.reportportal;

import com.fasterxml.jackson.databind.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import static com.reportportal.Models.*;
import static com.reportportal.PublicationModels.*;

@Service
public class Registry {
    private final ObjectMapper json;
    private final Path dir;
    private final OpenApiMapper mapper;
    private final Remote remote;
    private final ParameterTypes types;
    private final Set<String> allowedOrigins;
    private volatile Store state;
    private com.reportportal.oracle.OracleDocuments database; private String databaseState;
    private void configureDatabase(org.springframework.beans.factory.ObjectProvider<com.reportportal.oracle.OracleDocuments> provider)throws Exception{database=provider.getIfAvailable();if(database!=null){databaseState=database.state();if(databaseState!=null)state=json.readValue(databaseState,Store.class);else{var empty=new Store(Map.of(),Map.of(),Map.of(),Map.of(),Map.of(),List.of(),List.of(),0);databaseState=json.writeValueAsString(empty);database.saveState(null,databaseState);state=empty;}state.sources().forEach(this::validateSource);}}
    @Value("${portal.production:false}") private boolean production;
    @jakarta.annotation.PostConstruct void productionCheck(){if(production)state.sources().forEach(this::validateSource);}

    Registry(ObjectMapper json,@Value("${portal.data-dir}") String dir,OpenApiMapper mapper,Remote remote,ParameterTypes types,@Value("${portal.allowed-origins:http://localhost:8080}") String origins)throws Exception {
        this.json=json;this.dir=Path.of(dir);this.mapper=mapper;this.remote=remote;this.types=types;
        this.allowedOrigins=new HashSet<>(Arrays.stream(origins.split(",")).map(String::trim).toList());
        Files.createDirectories(this.dir);
        Path file=this.dir.resolve("platform-state.json");
        if(Files.exists(file))state=json.readValue(file.toFile(),Store.class);
        else {
            List<Source> sources=Files.exists(this.dir.resolve("sources.json"))?json.readerForListOf(Source.class).readValue(this.dir.resolve("sources.json").toFile()):List.of();
            state=new Store(Map.of(),Map.of(),Map.of(),Map.of(),Map.of(),sources,List.of(),0);
        }
        state.sources().forEach(this::validateSource);
    }
    @Autowired Registry(ObjectMapper j,@Value("${portal.data-dir}") String d,OpenApiMapper m,Remote r,ParameterTypes t,@Value("${portal.allowed-origins:http://localhost:8080}") String origins,org.springframework.beans.factory.ObjectProvider<com.reportportal.oracle.OracleDocuments> provider,org.springframework.core.env.Environment env)throws Exception{
        this.json=j;this.dir=env.acceptsProfiles(org.springframework.core.env.Profiles.of("oracle"))?null:Path.of(d);this.mapper=m;this.remote=r;this.types=t;this.allowedOrigins=new HashSet<>(Arrays.stream(origins.split(",")).map(String::trim).toList());
        database=provider.getIfAvailable();if(dir==null&&database==null)throw new IllegalStateException("Oracle persistence unavailable");if(database!=null){configureDatabase(provider);}else{Files.createDirectories(dir);Path file=dir.resolve("platform-state.json");if(Files.exists(file))state=json.readValue(file.toFile(),Store.class);else state=new Store(Map.of(),Map.of(),Map.of(),Map.of(),Map.of(),Files.exists(dir.resolve("sources.json"))?json.readerForListOf(Source.class).<List<Source>>readValue(dir.resolve("sources.json").toFile()):List.of(),List.of(),0);state.sources().forEach(this::validateSource);}
    }
    Registry(ObjectMapper j,String d,OpenApiMapper m,Remote r)throws Exception{this(j,d,m,r,new ParameterTypes(List.of()),"http://localhost,http://localhost:8080");}
    public List<Source> sources(){return List.copyOf(state.sources());}
    public Source source(String id){return source(state,id);}
    private static Source source(Store snapshot,String id){return snapshot.sources().stream().filter(s->s.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown source"));}
    private static String origin(String url){var u=Remote.uri(url);return u.getScheme()+"://"+u.getRawAuthority();}
    private void validateSource(Source s){
        if(s.id()==null||!s.id().matches("[A-Za-z0-9_-]{1,80}")||s.name()==null||s.name().isBlank())throw new IllegalArgumentException("Invalid source ID or name");
        if(s.specUrl()==null||s.baseUrl()==null||s.authType()==null)throw new IllegalArgumentException("Source URLs and authentication type required");
        if(!allowedOrigins.contains(origin(s.specUrl()))||!allowedOrigins.contains(origin(s.baseUrl())))throw new IllegalArgumentException("Source origin not in portal.allowed-origins");
        Remote.base(s);
        if(production&&(!s.specUrl().startsWith("https://")||!s.baseUrl().startsWith("https://")))throw new IllegalArgumentException("Production sources require HTTPS");
        if(!List.of("NONE","BASIC","BEARER","API_KEY").contains(s.authType()))throw new IllegalArgumentException("Invalid authentication type");
        if(!s.authType().equals("NONE")&&(!origin(s.specUrl()).equals(origin(s.baseUrl()))||s.credentialEnv()==null||!s.credentialEnv().matches("[A-Z][A-Z0-9_]*")))throw new IllegalArgumentException("Authenticated source requires same origin and credential environment name");
        if(production&&!s.authType().equals("NONE")&&!s.credentialEnv().startsWith("REPORT_SOURCE_"))throw new IllegalArgumentException("Production credential names must start with REPORT_SOURCE_");
        if(s.authType().equals("API_KEY")&&(s.apiKeyHeader()==null||!s.apiKeyHeader().matches("[A-Za-z0-9-]+")))throw new IllegalArgumentException("Invalid API key header");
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
        if(database!=null){String payload=json.writeValueAsString(next);database.saveState(databaseState,payload);databaseState=payload;state=next;return;}
        Path tmp=Files.createTempFile(dir,"platform-",".tmp");try{json.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(),next);try(var ch=java.nio.channels.FileChannel.open(tmp,StandardOpenOption.WRITE)){ch.force(true);}Files.move(tmp,dir.resolve("platform-state.json"),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);state=next;}finally{Files.deleteIfExists(tmp);}
    }
    public synchronized void businessEvent(String action,String target)throws Exception{commit(state.discovered(),state.drafts(),state.published(),state.history(),state.groups(),state.sources(),action,target);}
    private static String actor(){var a=SecurityContextHolder.getContext().getAuthentication();return a==null?"system":a.getName();}
    private static Config defaults(){return new Config(false,null,null,List.of(),Map.of());}
    private static Map<String,Report> discovered(Store s){var out=new HashMap<String,Report>();s.discovered().values().forEach(rs->rs.forEach(r->out.put(r.id(),r)));return out;}
    private Report definition(String id){Report r=discovered(state).get(id);if(r==null)throw new IllegalArgumentException("Report not in latest specification");return r;}
    private static boolean visible(Store s,EffectiveReport r){
        if(!s.sources().stream().anyMatch(x->x.id().equals(r.report().sourceId())&&x.enabled()))return false;
        String id=r.catalogGroupId();while(id!=null&&!id.isBlank()){CatalogGroup g=s.groups().get(id);if(g==null||!g.enabled())return false;id=g.parentId();}return true;
    }
    public List<EffectiveReport> list(boolean admin){Store s=state;var d=discovered(s);List<EffectiveReport> out=new ArrayList<>();if(admin){d.values().forEach(r->{var e=effective(r,s.drafts().getOrDefault(r.id(),defaults()),s.published().containsKey(r.id()),s.groups());out.add(new EffectiveReport(r,e.enabled(),e.name(),e.category(),e.groups(),e.fields(),e.catalogGroupId(),e.rules(),e.defaultFormat()));});s.published().forEach((id,r)->{if(!d.containsKey(id))out.add(r);});}else{s.published().values().stream().filter(r->visible(s,r)).forEach(out::add);}return out.stream().sorted(Comparator.comparing(EffectiveReport::category).thenComparing(EffectiveReport::name)).toList();}
    public EffectiveReport get(String id,boolean admin){if(!admin){Store s=state;EffectiveReport r=s.published().get(id);if(r!=null&&visible(s,r))return r;throw new IllegalArgumentException("Report unavailable");}return list(true).stream().filter(r->r.report().id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Report unavailable"));}
    record ExecutionSnapshot(EffectiveReport report, Source source, Map<String,Source> sources, long version) {}
    ExecutionSnapshot executionSnapshot(String id){Store snapshot=state;EffectiveReport r=snapshot.published().get(id);if(r==null||!visible(snapshot,r))throw new IllegalArgumentException("Report unavailable");var sources=new HashMap<String,Source>();snapshot.sources().forEach(s->sources.put(s.id(),s));return new ExecutionSnapshot(r,source(snapshot,r.report().sourceId()),Map.copyOf(sources),snapshot.version());}
    synchronized ExecutionSnapshot previewSnapshot(String id,String field,Lookup lookup){Report r=definition(id);Config c=state.drafts().getOrDefault(id,defaults());var overrides=new HashMap<>(c.fields());var old=overrides.getOrDefault(field,new FieldOverride(null,null,null,null,null,null,null,null));overrides.put(field,new FieldOverride(old.label(),old.required(),old.visible(),old.order(),old.groupId(),null,old.defaultValue(),lookup,old.checkboxPosition()));var draft=new Config(false,c.name(),c.category(),c.groups(),overrides,c.formats(),c.catalogGroupId(),c.description(),c.rules(),c.defaultFormat());validate(r,draft);var sources=new HashMap<String,Source>();state.sources().forEach(x->sources.put(x.id(),x));return new ExecutionSnapshot(effective(r,draft,false,state.groups()),source(r.sourceId()),Map.copyOf(sources),-1);}
    synchronized void saveType(ParameterTypes.Definition d)throws Exception{if(d==null||d.id()==null)throw new IllegalArgumentException("Type ID required");types.save(d,typeUsed(d.id()));}
    synchronized void deleteType(String id)throws Exception{types.delete(id,typeUsed(id));}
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
    private void validate(Report r,Config c){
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
            if(o.defaultValue()!=null&&!o.defaultValue().isNull())ExecutionService.validate(f.schema(),o.defaultValue());
            if(o.lookup()!=null){var l=o.lookup();Remote.checkPath(l.path());if(l.valueKey()==null||l.labelKey()==null)throw new IllegalArgumentException("Lookup value and label keys required");if(l.responsePointer()!=null&&!l.responsePointer().isBlank()&&!l.responsePointer().startsWith("/"))throw new IllegalArgumentException("Lookup response pointer must be a JSON pointer");if(l.sourceId()!=null&&!l.sourceId().isBlank())source(l.sourceId());var deps=l.dependencies()==null?Set.<String>of():new HashSet<>(l.dependencies().values());if(!fieldIds.containsAll(deps))throw new IllegalArgumentException("Unknown lookup dependency");graph.put(f.id(),deps);}
        }
        for(String f:graph.keySet())visit(f,graph,new HashSet<>(),new HashSet<>());
    }
    private static void visit(String f,Map<String,Set<String>> graph,Set<String> active,Set<String> done){if(done.contains(f))return;if(!active.add(f))throw new IllegalArgumentException("Circular lookup dependency");for(String d:graph.getOrDefault(f,Set.of()))visit(d,graph,active,done);active.remove(f);done.add(f);}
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
