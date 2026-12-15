package com.example.courseregistrationapp.service;

import com.example.courseregistrationapp.model.CourseSection;
import com.example.courseregistrationapp.model.Permission;
import com.example.courseregistrationapp.model.RegisterError;
import com.example.courseregistrationapp.model.RegisterResult;
import com.example.courseregistrationapp.model.TimeSlot;
import com.example.courseregistrationapp.model.User;
import java.util.List;
import java.util.ArrayList;

public class RegistrationValidator {
    private final RbacService rbacService;
    public RegistrationValidator() { this(new RbacService()); }
    public RegistrationValidator(RbacService rbacService) { this.rbacService = rbacService; }

    public RegisterResult validateAndRegister(User currentUser, String targetStudentId, boolean isPeriodOpen,
            CourseSection targetSection, List<CourseSection> registeredSections) {
        return validateAndRegister(currentUser, targetStudentId, isPeriodOpen, targetSection, registeredSections, 3);
    }

    public RegisterResult validateAndRegister(User currentUser, String targetStudentId, boolean isPeriodOpen,
            CourseSection targetSection, List<CourseSection> registeredSections, int targetCredits) {
        if (currentUser == null) return error(RegisterError.NOT_LOGGED_IN, "Vui lòng đăng nhập");
        if (!rbacService.hasPermission(currentUser, Permission.COURSE_REGISTER)
                || !rbacService.canAccessStudentData(currentUser, targetStudentId))
            return error(RegisterError.FORBIDDEN, "Bạn không có quyền đăng ký cho sinh viên này");
        if (!isPeriodOpen) return error(RegisterError.PERIOD_CLOSED, "Đợt đăng ký đã đóng");
        if (targetSection == null) return error(RegisterError.NETWORK, "Không tìm thấy lớp học phần");
        if (registeredSections != null) {
            for (CourseSection registered : registeredSections) {
                if (registered != null && targetSection.getId() != null && targetSection.getId().equals(registered.getId()))
                    return error(RegisterError.ALREADY_REGISTERED, "Bạn đã đăng ký lớp học phần này");
            }
        }
        if (targetSection.getEnrolled() >= targetSection.getCapacity())
            return error(RegisterError.SECTION_FULL, "Lớp học phần đã đủ sĩ số");
        int currentCredits = (registeredSections == null ? 0 : registeredSections.size() * 3);
        if (currentCredits + targetCredits > 18)
            return error(RegisterError.MAX_CREDITS_EXCEEDED, "Vượt quá giới hạn tối đa 18 tín chỉ/học kỳ");
        if (registeredSections != null) {
            for (CourseSection registered : registeredSections) {
                if (registered == null || registered.getSlots() == null) continue;
                for (TimeSlot targetSlot : targetSection.getSlots()) {
                    for (TimeSlot existingSlot : registered.getSlots()) {
                        if (targetSlot.getDayOfWeek() == existingSlot.getDayOfWeek()
                                && targetSlot.getStartPeriod() <= existingSlot.getEndPeriod()
                                && existingSlot.getStartPeriod() <= targetSlot.getEndPeriod())
                            return error(RegisterError.SCHEDULE_CONFLICT, "Lịch học bị trùng");
                    }
                }
            }
        }
        targetSection.setEnrolled(targetSection.getEnrolled() + 1);
        return new RegisterResult(true, null, "Đăng ký thành công");
    }

    public boolean toggleRegistrationPeriod(User currentUser, boolean newState) {
        if (!rbacService.hasPermission(currentUser, Permission.PERIOD_TOGGLE))
            throw new SecurityException("403 Forbidden: Chỉ Admin mới có quyền đóng/mở đợt đăng ký");
        return newState;
    }

    public boolean canCreateCourseSection(User currentUser) {
        return rbacService.hasPermission(currentUser, Permission.COURSES_MANAGE);
    }

    public List<CourseSection> filterSections(List<CourseSection> allSections, String keyword, String filterType) {
        List<CourseSection> filtered = new ArrayList<>();
        if (allSections == null) return filtered;
        String query = keyword == null ? "" : keyword.trim().toLowerCase(java.util.Locale.ROOT);
        String type = filterType == null ? "ALL" : filterType.toUpperCase(java.util.Locale.ROOT);
        for (CourseSection section : allSections) {
            if (section == null) continue;
            boolean matchesQuery = query.isEmpty()
                    || (section.getSectionCode() != null && section.getSectionCode().toLowerCase(java.util.Locale.ROOT).contains(query))
                    || (section.getCourseName() != null && section.getCourseName().toLowerCase(java.util.Locale.ROOT).contains(query));
            boolean required = section.getId() != null && (section.getId().startsWith("INT") || section.getId().startsWith("SWE"));
            boolean matchesType = "ALL".equals(type) || ("REQUIRED".equals(type) && required)
                    || ("ELECTIVE".equals(type) && !required);
            if (matchesQuery && matchesType) filtered.add(section);
        }
        return filtered;
    }

    public RegisterResult cancelRegistration(User currentUser, String targetStudentId, boolean isPeriodOpen,
            CourseSection targetSection, List<CourseSection> registeredSections) {
        if (currentUser == null) return error(RegisterError.NOT_LOGGED_IN, "Vui lòng đăng nhập");
        if (!rbacService.hasPermission(currentUser, Permission.COURSE_REGISTER)
                || !rbacService.canAccessStudentData(currentUser, targetStudentId))
            return error(RegisterError.FORBIDDEN, "Bạn không có quyền hủy đăng ký cho sinh viên này");
        if (!isPeriodOpen) return error(RegisterError.PERIOD_CLOSED, "Đợt đăng ký đã đóng");
        if (targetSection == null || registeredSections == null)
            return new RegisterResult(false, null, "Sinh viên chưa đăng ký lớp học phần này");

        boolean removed = false;
        for (int i = 0; i < registeredSections.size(); i++) {
            CourseSection registered = registeredSections.get(i);
            if (registered == targetSection || (registered != null && targetSection.getId() != null
                    && targetSection.getId().equals(registered.getId()))) {
                registeredSections.remove(i);
                removed = true;
                break;
            }
        }
        if (!removed) return new RegisterResult(false, null, "Sinh viên chưa đăng ký lớp học phần này");
        if (targetSection.getEnrolled() > 0) targetSection.setEnrolled(targetSection.getEnrolled() - 1);
        return new RegisterResult(true, null, "Hủy đăng ký thành công");
    }

    private RegisterResult error(RegisterError error, String message) { return new RegisterResult(false, error, message); }
}
