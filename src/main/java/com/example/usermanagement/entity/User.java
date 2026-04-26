package com.example.usermanagement.entity;

import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "t_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", unique = true, nullable = false, length = 20)
    private String username;

    @Column(name = "email", unique = true, nullable = false, length = 100)
    private String email;

    @Column(name = "age")
    private Integer age;

    @Column(name = "remark", length = 200)
    private String remark;

    @Column(name = "create_by")
    private Long createBy;

    @Column(name = "create_by_name", length = 50)
    private String createByName;

    @Column(name = "dept_id")
    private Long deptId;

    @Column(name = "dept_name", length = 100)
    private String deptName;

    @CreationTimestamp
    @Column(name = "create_time", updatable = false)
    private LocalDateTime createTime;

    @UpdateTimestamp
    @Column(name = "update_time")
    private LocalDateTime updateTime;
}