package com.example.courseregistrationapp.model;

import java.util.ArrayList;
import java.util.List;

public class CourseSection {
    private final String id, sectionCode, courseName;
    private final int capacity;
    private int enrolled;
    private final List<TimeSlot> slots;
    public CourseSection(String id, String sectionCode, String courseName, int capacity, int enrolled, List<TimeSlot> slots) {
        this.id = id; this.sectionCode = sectionCode; this.courseName = courseName;
        this.capacity = capacity; this.enrolled = enrolled;
        this.slots = slots == null ? new ArrayList<>() : new ArrayList<>(slots);
    }
    public String getId() { return id; }
    public String getSectionCode() { return sectionCode; }
    public String getCourseName() { return courseName; }
    public int getCapacity() { return capacity; }
    public int getEnrolled() { return enrolled; }
    public void setEnrolled(int enrolled) { this.enrolled = enrolled; }
    public List<TimeSlot> getSlots() { return slots; }
}
