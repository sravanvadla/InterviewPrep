package com.epam.StreamOperations.AdvancedStreams;

import java.util.*;
import java.util.stream.Collectors;

class EmployeeCopy {
    private int empId;
    private String name;
    private String department;
    private int age;
    private double salary;

    public void Employee(int empId, String name, String department, int age, double salary) {
        this.empId = empId;
        this.name = name;
        this.department = department;
        this.age = age;
        this.salary = salary;
    }

    public int getEmpId() { return empId; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
    public int getAge() { return age; }
    public double getSalary() { return salary; }

    @Override
    public String toString() {
        return name + " - " + department + " - " + salary;
    }

    public static void main(String[] args) {
        List<Employee> employees = Arrays.asList(
                new Employee(105, "John", "IT", 25, 80000),
                new Employee(102, "David", "HR", 32, 60000),
                new Employee(103, "Smith", "IT", 29, 90000),
                new Employee(101, "Alice", "HR", 28, 75000),
                new Employee(104, "Al", "Finance", 35, 75000),
                new Employee(106, "Sam", "Finance", 42, 95000)
        );

        System.out.println(employees);

        // Group employees based on their department.



        System.out.println("*******Count Employees per department*******");


        System.out.println("******Only employee names per department********");

        System.out.println("******Highest-paid employee in each department********");


        System.out.println("*********Sort employees by Employee Id**********");


//        System.out.println(sortedEmployees);

        System.out.println("*********Sort employees by Employee Id reversed**********");


//        System.out.println(sortedEmployeesReversed);

        System.out.println("*********Sort employees by salary first and then by name**********");


//        System.out.println(sortedList);

        int range = 10;


//        System.out.println(list);


//        System.out.println(listMaxSalary);

        System.out.println("*********stream peek**********");


        // peek()
        List<Employee> debugUsingPeek = employees.stream()
                .peek( emp -> System.out.println(emp.getName() + "--" + emp.getSalary()))
                .filter(emp -> emp.getSalary() > 75000)
                .peek(emp -> System.out.println(emp.getName() + "--" + emp.getSalary()))
                .toList();

        System.out.println(debugUsingPeek);


    }
}
