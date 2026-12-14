package com.example.courseregistrationapp.service;

import com.example.courseregistrationapp.model.Permission;
import com.example.courseregistrationapp.model.Role;
import com.example.courseregistrationapp.model.User;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class RbacService {
    private final Map<Role, Set<String>> permissions = new EnumMap<>(Role.class);
    public RbacService() {
        Set<String> admin = new HashSet<>();
        admin.add(Permission.COURSES_MANAGE); admin.add(Permission.PERIOD_TOGGLE);
        Set<String> student = new HashSet<>();
        student.add(Permission.COURSE_REGISTER); student.add(Permission.SCHEDULE_VIEW);
        permissions.put(Role.ADMIN, Collections.unmodifiableSet(admin));
        permissions.put(Role.STUDENT, Collections.unmodifiableSet(student));
    }
    public boolean hasPermission(User user, String permission) {
        return user != null && user.getRole() != null && permissions.containsKey(user.getRole())
                && permissions.get(user.getRole()).contains(permission);
    }
    public boolean canAccessStudentData(User currentUser, String targetStudentId) {
        if (currentUser == null || currentUser.getRole() == null) return false;
        if (currentUser.getRole() == Role.ADMIN) return true;
        return currentUser.getRole() == Role.STUDENT && currentUser.getStudentId() != null
                && currentUser.getStudentId().equals(targetStudentId);
    }
}
