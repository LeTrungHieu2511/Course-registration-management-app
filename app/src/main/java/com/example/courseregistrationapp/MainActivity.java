package com.example.courseregistrationapp;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import com.example.courseregistrationapp.model.CourseSection;
import com.example.courseregistrationapp.model.RegisterResult;
import com.example.courseregistrationapp.model.Role;
import com.example.courseregistrationapp.model.TimeSlot;
import com.example.courseregistrationapp.model.User;
import com.example.courseregistrationapp.service.RegistrationValidator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    private final RegistrationValidator validator = new RegistrationValidator();
    private TextView resultView;
    private final User student = new User("sv-01", "SV001", "Nguyễn An", "an@example.com", Role.STUDENT);
    private final User admin = new User("ad-01", "", "Quản trị viên", "admin@example.com", Role.ADMIN);
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        resultView = findViewById(R.id.resultView);
        Button valid = findViewById(R.id.demoValid), conflict = findViewById(R.id.demoConflict), adminTest = findViewById(R.id.demoAdmin);
        valid.setOnClickListener(v -> show(run(student, section("MATH101", 30, 10, slot(2, 1, 3)), Collections.emptyList())));
        conflict.setOnClickListener(v -> {
            CourseSection already = section("PHYS101", 30, 29, slot(2, 2, 4));
            CourseSection full = section("CHEM101", 20, 20, slot(3, 1, 2));
            CourseSection target = section("MATH102", 30, 10, slot(2, 3, 5));
            RegisterResult result = validator.validateAndRegister(student, student.getStudentId(), true, target, Collections.singletonList(already));
            if (result.getError() == null) result = validator.validateAndRegister(student, student.getStudentId(), true, full, Collections.emptyList());
            show(result);
        });
        adminTest.setOnClickListener(v -> show(run(admin, section("MATH103", 30, 10, slot(4, 1, 2)), Collections.emptyList())));
    }
    private RegisterResult run(User user, CourseSection target, List<CourseSection> existing) {
        return validator.validateAndRegister(user, "SV001", true, target, existing);
    }
    private void show(RegisterResult result) {
        resultView.setText("success: " + result.isSuccess() + "\nerror: " + result.getError() + "\nmessage: " + result.getMessage());
    }
    private static TimeSlot slot(int day, int start, int end) { return new TimeSlot(day, start, end, "A101"); }
    private static CourseSection section(String id, int capacity, int enrolled, TimeSlot slot) {
        List<TimeSlot> slots = new ArrayList<>(); slots.add(slot);
        return new CourseSection(id, id, "Môn học " + id, capacity, enrolled, slots);
    }
}
