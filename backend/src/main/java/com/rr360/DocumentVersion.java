package com.rr360;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.*;
@Entity @Table(name="document_versions")
public class DocumentVersion {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long recordId;
 @Column(nullable=false,length=180) public String filename;
 @Column(nullable=false,length=100) public String contentType;
 @JsonIgnore @Column(nullable=false,columnDefinition="bytea") public byte[] fileData;
 @Column(nullable=false,length=160) public String uploadedBy;
 @Column(nullable=false) public LocalDateTime uploadedAt=LocalDateTime.now();
}
