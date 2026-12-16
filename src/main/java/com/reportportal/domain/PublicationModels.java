package com.reportportal.domain;

import java.util.*;
import static com.reportportal.domain.Models.*;

/** Persisted publication records; drafts and published copies never share mutable maps. */
public final class PublicationModels {
    private PublicationModels() {}
    public record CatalogGroup(String id, String label, String parentId, int order, boolean enabled) {}
    public record Revision(long version, String timestamp, String actor, String action, EffectiveReport snapshot, Config config) {}
    public record Audit(String timestamp, String actor, String action, String target) {}
    public record Store(Map<String,List<Report>> discovered, Map<String,Config> drafts,
                        Map<String,EffectiveReport> published, Map<String,List<Revision>> history,
                        Map<String,CatalogGroup> groups, List<Source> sources, List<Audit> audit,
                        long version, Map<String,com.fasterxml.jackson.databind.JsonNode> specifications) {
        public Store(Map<String,List<Report>> discovered,Map<String,Config> drafts,Map<String,EffectiveReport> published,Map<String,List<Revision>> history,Map<String,CatalogGroup> groups,List<Source> sources,List<Audit> audit,long version){this(discovered,drafts,published,history,groups,sources,audit,version,Map.of());}
    }
    public record Change(String id, String kind, String name) {}
    public record Status(String id, boolean published, boolean changed, boolean available, long version) {}
}
