package com.example.enrollment.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EnrollRecord {
    private String studentId;
    private String courseId;
    private String courseName;
    private String courseType;
}
