package com.reportportal.oracle;
import jakarta.persistence.*;
@Entity @Table(name="RP_PARAMETER_TYPES") public class ParameterTypeEntity {
 @Id @Column(name="DOC_ID",length=40) private String id;
 @Lob @Column(name="PAYLOAD",nullable=false) private String payload;
 @Version @Column(name="ROW_VERSION",nullable=false) private Long version;
 protected ParameterTypeEntity(){} public ParameterTypeEntity(String id,String payload){this.id=id;this.payload=payload;} public String payload(){return payload;} public void replace(String payload){this.payload=payload;}
}
