package com.rr360;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="compliance_snapshots")
public class ComplianceSnapshot {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public LocalDateTime capturedAt=LocalDateTime.now();
 public int totalRoles,currentRoles,pendingRoles,overdueRoles,missingRoles,unknownRoles;
 public int getPercentage(){return totalRoles==0?0:(int)Math.round(100.0*currentRoles/totalRoles);}
}
