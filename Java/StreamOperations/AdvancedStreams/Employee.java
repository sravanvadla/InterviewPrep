package com.epam.StreamOperations.AdvancedStreams;

import java.util.*;
import java.util.stream.Collectors;

class Employee {
    private int empId;
    private String name;
    private String department;
    private int age;
    private double salary;

    public Employee(int empId, String name, String department, int age, double salary) {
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

        employees.stream().collect(Collectors.groupingBy(Employee::getDepartment))
                .forEach((dept, employeesList) -> {
                    System.out.println( " Department is " + dept + " employee list is" + employeesList);
                });

        System.out.println("*******Count Employees per department*******");

        employees.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()))
                .forEach((dept, count) -> System.out.println( "Department is " + dept + " Count is " + count));

        System.out.println("******Only employee names per department********");

        employees.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.mapping(Employee::getName, Collectors.toList())))
                .forEach((dept, names) -> {
                    System.out.println(" Dept is " + dept);
                    names.forEach(System.out::print);
                });

        System.out.println("******Highest-paid employee in each department********");

        employees.stream()
                .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.maxBy(Comparator.comparingDouble(Employee::getSalary))))
                .forEach((dept, employee) -> employee.ifPresent(e -> System.out.println(" Department is " + dept + " Salary is " + employee.get().getSalary())));

        System.out.println("*********Sort employees by Employee Id**********");

        List<Employee> sortedEmployees = employees.stream().sorted(Comparator.comparingInt(Employee::getEmpId)).toList();

        System.out.println(sortedEmployees);

        System.out.println("*********Sort employees by Employee Id reversed**********");

        List<Employee> sortedEmployeesReversed = employees.stream().sorted(Comparator.comparingInt(Employee::getEmpId).reversed()).toList();

        System.out.println(sortedEmployeesReversed);

        System.out.println("*********Sort employees by salary first and then by name**********");

        List<Employee> sortedList = employees.stream().sorted(Comparator.comparingDouble(Employee::getSalary).reversed().thenComparing(Employee::getName)).toList();

        System.out.println(sortedList);

        int range = 10;

        Map<Integer, List<Employee>> list = employees.stream().collect(Collectors.groupingBy(emp -> (emp.getAge()/range) * range, TreeMap::new, Collectors.toList()));

        System.out.println(list);

        list.forEach((start, employeeList) -> {
            System.out.print(start + " - " + start+range + " -> ");
            employeeList.forEach(System.out::println);
        });

        Map<Integer, Optional<Employee>> listMaxSalary = employees.stream().collect(Collectors.groupingBy(emp -> (emp.getAge()/range) * range, TreeMap::new, Collectors.maxBy(Comparator.comparingDouble(Employee::getSalary))));

        System.out.println(listMaxSalary);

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