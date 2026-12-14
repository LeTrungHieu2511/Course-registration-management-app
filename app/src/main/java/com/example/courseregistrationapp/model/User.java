package com.example.courseregistrationapp.model;

public class User {
    private final String uid, studentId, fullName, email;
    private final Role role;
    public User(String uid, String studentId, String fullName, String email, Role role) {
        this.uid = uid; this.studentId = studentId; this.fullName = fullName;
        this.email = email; this.role = role;
    }
    public String getUid() { return uid; }
    public String getStudentId() { return studentId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Role getRole() { return role; }
}
