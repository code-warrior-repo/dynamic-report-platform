package com.reportportal.entity.oracle;
import jakarta.persistence.*;
@MappedSuperclass
public abstract class DocumentRow {
 @Id @Column(name="DOC_ID",length=64) String id;
 @Column(name="LOGICAL_KEY",nullable=false,length=1000) String key;
 @Lob @Column(name="PAYLOAD",nullable=false) String payload;
 @Version @Column(name="ROW_VERSION",nullable=false) Long version;
 @Column(name="UPDATED_AT",nullable=false) java.time.OffsetDateTime updatedAt;
 protected DocumentRow() {}
 public String getId(){return id;}
 public String getKey(){return key;}
 public String getPayload(){return payload;}
 public void update(String id,String key,String payload){this.id=id;this.key=key;this.payload=payload;this.updatedAt=java.time.OffsetDateTime.now(java.time.ZoneOffset.UTC);}
}
