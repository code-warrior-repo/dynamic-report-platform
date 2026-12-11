package com.reportportal.oracle;
import org.springframework.stereotype.Service;import org.springframework.context.annotation.Profile;import org.springframework.transaction.annotation.Transactional;
@Service @Profile("oracle") public class OracleDocuments {
 private final StateRepository states;private final TypeRepository types;
 public OracleDocuments(StateRepository states,TypeRepository types){this.states=states;this.types=types;}
 @Transactional(readOnly=true) public String state(){return states.findById("CURRENT").map(PlatformStateEntity::payload).orElse(null);}
 @Transactional(readOnly=true) public String types(){return types.findById("CURRENT").map(ParameterTypeEntity::payload).orElse(null);}
 @Transactional public void saveState(String previous,String next){var e=states.findById("CURRENT").orElse(null);if(!java.util.Objects.equals(previous,e==null?null:e.payload()))throw new IllegalStateException("Database state changed; restart before editing");if(e==null)e=new PlatformStateEntity("CURRENT",next);else e.replace(next);states.saveAndFlush(e);}
 @Transactional public void saveTypes(String previous,String next){var e=types.findById("CURRENT").orElse(null);if(!java.util.Objects.equals(previous,e==null?null:e.payload()))throw new IllegalStateException("Database types changed; restart before editing");if(e==null)e=new ParameterTypeEntity("CURRENT",next);else e.replace(next);types.saveAndFlush(e);}
}
