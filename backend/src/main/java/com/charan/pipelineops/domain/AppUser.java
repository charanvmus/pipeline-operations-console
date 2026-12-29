package com.charan.pipelineops.domain;
import jakarta.persistence.*;
@Entity @Table(name="app_users")
public class AppUser {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=80) private String username;
    @Column(name="password_hash", nullable=false, length=120) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private Role role;
    protected AppUser(){}
    public AppUser(String username,String passwordHash,Role role){this.username=username;this.passwordHash=passwordHash;this.role=role;}
    public Long getId(){return id;} public String getUsername(){return username;}
    public String getPasswordHash(){return passwordHash;} public Role getRole(){return role;}
}
