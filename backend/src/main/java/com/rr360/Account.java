package com.rr360;
import jakarta.persistence.*;
@Entity @Table(name="accounts")
public class Account {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,unique=true,length=160) public String email;
 @Column(nullable=false,length=100) public String name;
 @Column(name="password_hash",nullable=false,length=100) public String passwordHash;
 @Column(name="access_role",nullable=false,length=25) public String accessRole;
 @Column(nullable=false,length=100) public String division;
 @Column(name="assigned_role_code",nullable=false,length=30) public String assignedRoleCode="";
 protected Account(){}
 Account(String email,String name,String passwordHash,String accessRole,String division){this.email=email;this.name=name;this.passwordHash=passwordHash;this.accessRole=accessRole;this.division=division;}
}
