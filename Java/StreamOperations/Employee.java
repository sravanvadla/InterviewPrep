package com.epam.StreamOperations;

public record Employee(
        int id,
        String name,
        int age,
        long salary,
        String gender,
        String deptName,
        String city,
        int yearOfJoining
) {
    // Compact constructor for validation
    public Employee {
        if (id <= 0) throw new IllegalArgumentException("ID must be positive");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name cannot be blank");
        if (age < 18) throw new IllegalArgumentException("Age must be at least 18");
        if (salary < 0) throw new IllegalArgumentException("Salary cannot be negative");
        if (gender == null || gender.isBlank()) throw new IllegalArgumentException("Gender cannot be blank");
        if (deptName == null || deptName.isBlank()) throw new IllegalArgumentException("Department name cannot be blank");
        if (city == null || city.isBlank()) throw new IllegalArgumentException("City cannot be blank");
        if (yearOfJoining < 1900) throw new IllegalArgumentException("Year of joining is invalid");
    }

    // Example custom method
    public String summary() {
        return name + " (" + deptName + ") - " + city + ", Joined: " + yearOfJoining;
    }
}