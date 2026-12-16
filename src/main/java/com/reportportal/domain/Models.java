package com.reportportal.domain;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
public final class Models {
 private Models(){}
 public record Source(String id,String name,String specUrl,String baseUrl,String authType,String credentialEnv,String apiKeyHeader,boolean enabled){}
 public record Field(String id,String name,String location,String label,String type,boolean required,JsonNode schema,String style,boolean explode){}
 public record Report(String id,String sourceId,String category,String name,String description,String method,String path,List<Field> fields,List<String> formats,boolean bodyRequired){}
 public record Group(String id,String label,int order,int columns){}
 public record Lookup(String path,String valueKey,String labelKey,String sourceId,String responsePointer,Map<String,String> dependencies,Integer cacheSeconds){
 public Lookup(String path,String valueKey,String labelKey){this(path,valueKey,labelKey,null,null,Map.of(),0);}
 }
 public record FieldOverride(String label,Boolean required,Boolean visible,Integer order,String groupId,String type,JsonNode defaultValue,Lookup lookup,String checkboxPosition){
 public FieldOverride(String label,Boolean required,Boolean visible,Integer order,String groupId,String type,JsonNode defaultValue,Lookup lookup){this(label,required,visible,order,groupId,type,defaultValue,lookup,null);}
 }
 public record DateRule(String startParameter,String endParameter,Integer maxRangeDays,boolean requiredTogether,boolean allowSameDay,boolean allowFutureDates,boolean quickRanges,Integer defaultDays){}
 public record Config(boolean enabled,String name,String category,List<Group> groups,Map<String,FieldOverride> fields,List<String> formats,String catalogGroupId,String description,List<DateRule> rules,String defaultFormat){
 public Config(boolean enabled,String name,String category,List<Group> groups,Map<String,FieldOverride> fields,List<String> formats,String catalogGroupId,String description,List<DateRule> rules){this(enabled,name,category,groups,fields,formats,catalogGroupId,description,rules,null);}
 public Config(boolean enabled,String name,String category,List<Group> groups,Map<String,FieldOverride> fields,List<String> formats,String catalogGroupId,String description){this(enabled,name,category,groups,fields,formats,catalogGroupId,description,List.of());}
 public Config(boolean enabled,String name,String category,List<Group> groups,Map<String,FieldOverride> fields,List<String> formats,String catalogGroupId){this(enabled,name,category,groups,fields,formats,catalogGroupId,null);}
 public Config(boolean enabled,String name,String category,List<Group> groups,Map<String,FieldOverride> fields){this(enabled,name,category,groups,fields,null,null,null);}
 }
 public record EffectiveField(Field field,String label,String type,boolean required,boolean visible,int order,String groupId,JsonNode defaultValue,Lookup lookup,String checkboxPosition){
 public EffectiveField(Field field,String label,String type,boolean required,boolean visible,int order,String groupId,JsonNode defaultValue,Lookup lookup){this(field,label,type,required,visible,order,groupId,defaultValue,lookup,null);}
 }
 public record EffectiveReport(Report report,boolean enabled,String name,String category,List<Group> groups,List<EffectiveField> fields,String catalogGroupId,List<DateRule> rules,String defaultFormat){
 public EffectiveReport(Report report,boolean enabled,String name,String category,List<Group> groups,List<EffectiveField> fields,String catalogGroupId,List<DateRule> rules){this(report,enabled,name,category,groups,fields,catalogGroupId,rules,null);}
 public EffectiveReport(Report report,boolean enabled,String name,String category,List<Group> groups,List<EffectiveField> fields,String catalogGroupId){this(report,enabled,name,category,groups,fields,catalogGroupId,List.of());}
 }
 public record Execution(Map<String,JsonNode> parameters,String outputFormat){}
 public record State(Map<String,List<Report>> snapshots,Map<String,Config> configs){}
 public record Option(JsonNode value,String label){}
}
