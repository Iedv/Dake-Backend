package com.example.demo.repository;

import com.example.demo.entity.Student;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, String> {

    /**
     * 锁定学生行，串行化同一学生的实验写入，避免并发创建重复 attempt。
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Student s where s.username = :username")
    Optional<Student> findByIdForUpdate(@Param("username") String username);

    /**
     * 原子增加登录心跳次数，避免并发心跳丢失。
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Student s set s.loginDuration = s.loginDuration + 1 where s.username = :username")
    int incrementLoginDuration(@Param("username") String username);
}
