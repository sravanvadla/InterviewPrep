package com.epam.ThreadConcepts;


import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class StreamProblems
{



    public static void main(String[] args) {
        List<Employee> employees = Arrays.asList(
                new Employee("Rahul", "IT",5000),
                new Employee("Amit", "IT",3000),
                new Employee("Priya", "HR",1000),
                new Employee("Neha", "IT",1000),
                new Employee("Rohit", "Finance",2000),
                new Employee("Sneha", "HR",3000),
                new Employee("Vikas", "IT",1000),
                new Employee("Anjali", "Finance",1000),
                new Employee("Karan", "IT",1000),
                new Employee("Pooja", "HR",1000));


        employees.stream().collect(Collectors.groupingBy(Employee::getDept, Collectors.maxBy(Comparator.comparingInt(Employee::getSalary))))
        .forEach((name, employee) -> {
            System.out.println("Employee Name : " + name + "  salary is " + employee.get().salary);
        });
    }

}
