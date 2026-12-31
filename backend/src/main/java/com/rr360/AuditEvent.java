package com.rr360;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="audit_events")
public class AuditEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long recordId;
 @Column(nullable=false,length=160) public String actor;
 @Column(nullable=false,length=50) public String action;
 @Column(nullable=false,length=1000) public String detail;
 @Column(nullable=false) public LocalDateTime occurredAt=LocalDateTime.now();
 protected AuditEvent(){}
 AuditEvent(Long r,String actor,String action,String detail){recordId=r;this.actor=actor;this.action=action;this.detail=detail;}
}
