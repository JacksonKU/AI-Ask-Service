package com.aiask.aiaskservice.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user")
@Data  // 自动生成 getter/setter、toString、equals、hashCode 方法
@NoArgsConstructor  // 自动生成无参构造方法
@AllArgsConstructor // 自动生成全参构造方法
@Builder // 支持链式构建 User.builder().username("...").build()
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    private String password;

    private String email;

    @Column(name = "preferred_model")
    private String preferredModel;

}
