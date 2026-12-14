package com.example.courseregistrationapp;

import com.example.courseregistrationapp.model.CourseSection;
import com.example.courseregistrationapp.model.RegisterError;
import com.example.courseregistrationapp.model.RegisterResult;
import com.example.courseregistrationapp.model.Role;
import com.example.courseregistrationapp.model.TimeSlot;
import com.example.courseregistrationapp.model.User;
import com.example.courseregistrationapp.service.RegistrationValidator;
import org.junit.Before;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import static org.junit.Assert.*;

public class RegistrationValidatorTest {
    private RegistrationValidator validator;
    private User student, admin;
    @Before public void setUp() {
        validator = new RegistrationValidator();
        student = new User("u1", "SV001", "Sinh viên", "sv@example.com", Role.STUDENT);
        admin = new User("u2", "", "Admin", "admin@example.com", Role.ADMIN);
    }
    @Test public void validateAndRegister_DieuKienHopLe_TraVeSuccess() {
        CourseSection target = section("A", 30, 10, slot(2, 1, 2));
        RegisterResult result = validate(student, "SV001", true, target, Collections.emptyList());
        assertTrue(result.isSuccess()); assertNull(result.getError()); assertEquals(11, target.getEnrolled());
    }
    @Test public void validateAndRegister_ChuaDangNhap_TraVeNotLoggedIn() {
        assertError(RegisterError.NOT_LOGGED_IN, validate(null, "SV001", true, section("A", 30, 0, slot(2, 1, 2)), Collections.emptyList()));
    }
    @Test public void validateAndRegister_VaiTroAdmin_TraVeForbidden() {
        assertError(RegisterError.FORBIDDEN, validate(admin, "SV001", true, section("A", 30, 0, slot(2, 1, 2)), Collections.emptyList()));
    }
    @Test public void validateAndRegister_DangKyHoSinhVienKhac_TraVeForbidden() {
        assertError(RegisterError.FORBIDDEN, validate(student, "SV002", true, section("A", 30, 0, slot(2, 1, 2)), Collections.emptyList()));
    }
    @Test public void validateAndRegister_DotDangKyDong_TraVePeriodClosed() {
        assertError(RegisterError.PERIOD_CLOSED, validate(student, "SV001", false, section("A", 30, 0, slot(2, 1, 2)), Collections.emptyList()));
    }
    @Test public void validateAndRegister_LopDaySiSo_TraVeSectionFull() {
        assertError(RegisterError.SECTION_FULL, validate(student, "SV001", true, section("A", 30, 30, slot(2, 1, 2)), Collections.emptyList()));
    }
    @Test public void validateAndRegister_TrungTietHocCungThu_TraVeScheduleConflict() {
        List<CourseSection> existing = Collections.singletonList(section("B", 30, 1, slot(2, 2, 4)));
        assertError(RegisterError.SCHEDULE_CONFLICT, validate(student, "SV001", true, section("A", 30, 0, slot(2, 4, 5)), existing));
    }
    private RegisterResult validate(User user, String targetId, boolean open, CourseSection target, List<CourseSection> existing) {
        return validator.validateAndRegister(user, targetId, open, target, existing);
    }
    private void assertError(RegisterError expected, RegisterResult actual) {
        assertFalse(actual.isSuccess()); assertEquals(expected, actual.getError());
    }
    private static TimeSlot slot(int day, int start, int end) { return new TimeSlot(day, start, end, "A101"); }
    private static CourseSection section(String id, int capacity, int enrolled, TimeSlot slot) {
        List<TimeSlot> slots = new ArrayList<>(); slots.add(slot);
        return new CourseSection(id, id, id, capacity, enrolled, slots);
    }
}
