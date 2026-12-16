package com.reportportal.unit.mapper;
import com.reportportal.validation.SchemaValueValidator;
import com.reportportal.mapper.OpenApiMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OpenApiMapperTest {
 @Test void mapsSample()throws Exception{var root=new ObjectMapper().readTree(getClass().getResourceAsStream("/mock/orders.json"));var r=new OpenApiMapper().map("orders",root).getFirst();assertEquals("orders:orders",r.id());assertEquals("Orders",r.category());assertEquals(2,r.formats().size());assertEquals("MULTI_SELECT",r.fields().stream().filter(f->f.name().equals("status")).findFirst().orElseThrow().type());}
 @Test void rejectsRemoteRefs()throws Exception{var root=new ObjectMapper().readTree("{\"$ref\":\"https://example.com/schema\"}");assertThrows(IllegalArgumentException.class,()->OpenApiMapper.resolve(root,root,0));}
 @Test void validationRejectsInvalidType()throws Exception{var j=new ObjectMapper();assertThrows(IllegalArgumentException.class,()->SchemaValueValidator.validate(j.readTree("{\"type\":\"integer\"}"),j.readTree("\"not a number\"")));}
}
