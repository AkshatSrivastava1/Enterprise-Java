package com.example.uit067.studentmanagement.repository;

import com.example.uit067.studentmanagement.Course;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Integer> {
}