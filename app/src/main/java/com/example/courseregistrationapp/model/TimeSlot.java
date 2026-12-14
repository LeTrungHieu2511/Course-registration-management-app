package com.example.courseregistrationapp.model;

public class TimeSlot {
    private final int dayOfWeek, startPeriod, endPeriod;
    private final String room;
    public TimeSlot(int dayOfWeek, int startPeriod, int endPeriod, String room) {
        this.dayOfWeek = dayOfWeek; this.startPeriod = startPeriod;
        this.endPeriod = endPeriod; this.room = room;
    }
    public int getDayOfWeek() { return dayOfWeek; }
    public int getStartPeriod() { return startPeriod; }
    public int getEndPeriod() { return endPeriod; }
    public String getRoom() { return room; }
}
