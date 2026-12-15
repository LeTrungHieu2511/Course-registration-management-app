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

    @Test public void cancelRegistration_DieuKienHopLe_TraVeSuccessVaGiamSiSo() {
        // Arrange
        CourseSection target = section("A", 30, 2, slot(2, 1, 2));
        List<CourseSection> registered = new ArrayList<>();
        registered.add(target);

        // Act
        RegisterResult result = validator.cancelRegistration(student, "SV001", true, target, registered);

        // Assert
        assertTrue(result.isSuccess());
        assertNull(result.getError());
        assertEquals("Hủy đăng ký thành công", result.getMessage());
        assertEquals(1, target.getEnrolled());
        assertTrue(registered.isEmpty());
    }

    @Test public void cancelRegistration_DotDangKyDong_TraVePeriodClosed() {
        // Arrange
        CourseSection target = section("A", 30, 1, slot(2, 1, 2));
        List<CourseSection> registered = new ArrayList<>();
        registered.add(target);

        // Act
        RegisterResult result = validator.cancelRegistration(student, "SV001", false, target, registered);

        // Assert
        assertError(RegisterError.PERIOD_CLOSED, result);
        assertEquals(1, target.getEnrolled());
        assertEquals(1, registered.size());
    }

    @Test public void cancelRegistration_HuyHoSinhVienKhac_TraVeForbidden() {
        // Arrange
        CourseSection target = section("A", 30, 1, slot(2, 1, 2));
        List<CourseSection> registered = new ArrayList<>();
        registered.add(target);

        // Act
        RegisterResult result = validator.cancelRegistration(student, "SV002", true, target, registered);

        // Assert
        assertError(RegisterError.FORBIDDEN, result);
        assertEquals(1, target.getEnrolled());
        assertEquals(1, registered.size());
    }

    @Test public void cancelRegistration_ChuaDangKyLopNay_TraVeFalse() {
        // Arrange
        CourseSection target = section("A", 30, 1, slot(2, 1, 2));
        List<CourseSection> registered = new ArrayList<>();
        registered.add(section("B", 30, 1, slot(3, 1, 2)));

        // Act
        RegisterResult result = validator.cancelRegistration(student, "SV001", true, target, registered);

        // Assert
        assertFalse(result.isSuccess());
        assertNull(result.getError());
        assertEquals("Sinh viên chưa đăng ký lớp học phần này", result.getMessage());
        assertEquals(1, target.getEnrolled());
        assertEquals(1, registered.size());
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
