package com.rr360;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="role_records")
public class RoleRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true,length=30) public String code;
 @Column(nullable=false,length=150) public String title;
 @Column(nullable=false,length=100) public String division;
 @Column(name="business_group",nullable=false,length=40) public String businessGroup;
 @Column(nullable=false,length=100) public String vertical;
 @Column(nullable=false,length=100) public String owner;
 @Column(nullable=false,length=30) public String lifecycle="NOT_CREATED";
 public LocalDate validationDate;
 public LocalDate dueDate;
 @Column(nullable=false,length=2500) public String summary="";
 @Column(nullable=false,length=500) public String documentRef="";
 @Column(nullable=false,length=500) public String exceptionNote="";
 @Column(nullable=false) public LocalDateTime updatedAt=LocalDateTime.now();
 @Version public long revision;
 public String compliance(LocalDate today){
   if ("NOT_CREATED".equals(lifecycle)) return "NOT_CREATED";
   if (!"APPROVED".equals(lifecycle)) return "PENDING";
   if (validationDate==null || validationDate.isAfter(today)) return "UNKNOWN";
   return validationDate.plusYears(5).isBefore(today)?"OVERDUE":"CURRENT";
 }
 @Transient public String getStatus(){return compliance(LocalDate.now());}
 @Transient public LocalDate getRefreshDeadline(){return validationDate==null?null:validationDate.plusYears(5);}
 @PreUpdate @PrePersist void touch(){updatedAt=LocalDateTime.now();}
}
