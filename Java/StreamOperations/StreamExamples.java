package com.epam.StreamOperations;

import com.epam.StreamOperations.Employee;

import java.util.*;
import java.util.stream.Collectors;

public class StreamExamples
{
    public static void main(String[] args)
    {
        List<Employee> empList = gtEmployeeList();

        // Q1. Group the Employees by city
        Map<String, List<Employee>> empByCity = empList.stream().collect(Collectors.groupingBy(Employee::city));
        System.out.println("Employees grouped by city :: \n" + empByCity);

        // Q2. Group the Employees by age
        Map<Integer, List<Employee>> empByAge = empList.stream().collect(Collectors.
                groupingBy(Employee::age));
        System.out.println("Employees grouped by age :: \n" + empByAge);

        // Q3. Find the count of male and female employees present in the organization
        System.out.println("\n--- Q3: Count of male and female employees ---");
        Map<String, Long> noOfMaleAndFemaleEmployees = empList.stream()
                .collect(Collectors.groupingBy(Employee::gender, Collectors.counting()));
        System.out.println(noOfMaleAndFemaleEmployees);

        // Q4. Find the count of male and female present in each department
        System.out.println("\n--- Q4: Male and female count in each department ---");
        Map<String, Map<String, Long>> genderMapInDept = empList.stream()
                .collect(Collectors.groupingBy(Employee::deptName,
                        Collectors.groupingBy(Employee::gender, Collectors.counting())));
        System.out.println(genderMapInDept);

        // Q5. Print the names of all distinct departments in the organization
        System.out.println("\n--- Q5: Distinct departments in the organization ---");
        empList.stream()
                .map(Employee::deptName)
                .distinct()
                .forEach(System.out::println);

        // Q6. Print employee details whose age is greater than 28 in the organization
        System.out.println("\n--- Q6: Employee details whose age is greater than 28 ---");
        empList.stream()
                .filter(e -> e.age() > 28)
                .forEach(System.out::println);

        // Q7. Find maximum age / oldest employee in the organization
        System.out.println("\n--- Q7: Maximum age / oldest employee details ---");
        Optional<Employee> oldestEmp = empList.stream()
                .max(Comparator.comparingInt(Employee::age));
        oldestEmp.ifPresent(System.out::println);

        // Q8. Print Average age of Male and Female Employees in the organization
        System.out.println("\n--- Q8: Average age of Male and Female Employees ---");
        Map<String, Double> avgAge = empList.stream()
                .collect(Collectors.groupingBy(Employee::gender, Collectors.averagingInt(Employee::age)));
        System.out.println(avgAge);

        // Q9. Print Average age of Male and Female Employees in each department
        System.out.println("\n--- Q9: Average age of Male and Female in each department ---");
        Map<String, Map<String, Double>> avgAgeInDept = empList.stream()
                .collect(Collectors.groupingBy(Employee::deptName,
                        Collectors.groupingBy(Employee::gender, Collectors.averagingInt(Employee::age))));
        System.out.println(avgAgeInDept);

        // Q10. Print the number of employees in each department
        System.out.println("\n--- Q10: Employee count by department ---");
        Map<String, Long> employeeCountInDepartmentMap = empList.stream()
                .collect(Collectors.groupingBy(Employee::deptName, Collectors.counting()));
        System.out.println(employeeCountInDepartmentMap);

        // Q11. Find longest-serving employees in the organization (Oldest by DOJ)
        System.out.println("\n--- Q11: Longest serving employee details ---");
        Optional<Employee> longestServingEmp = empList.stream()
                .min(Comparator.comparingInt(Employee::yearOfJoining));
        longestServingEmp.ifPresent(System.out::println);

        // Q12. Find employees whose age is greater than 30 and less than 30 (Partitioning by age 30)
        System.out.println("\n--- Q16: Partitioning employees by age > 30 ---");
        Map<Boolean, List<Employee>> partitionByAge = empList.stream()
                .collect(Collectors.partitioningBy(e -> e.age() > 30));
        System.out.println(partitionByAge);

        // Q13. Find the department name which has the highest number of employees
        System.out.println("\n--- Q17: Department with the highest number of employees ---");
        Map.Entry<String, Long> maxNoOfEmployeesInDept = empList.stream()
                .collect(Collectors.groupingBy(Employee::deptName, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .get();
        System.out.println("Max no of employees present in Dept :: " + maxNoOfEmployeesInDept.getKey());

        // Q13. Find if there are any employees from HR Department
        System.out.println("\n--- Q18: Find if any employees from HR department ---");
        Optional<Employee> hrEmp = empList.stream()
                .filter(e -> e.deptName().equals("HR"))
                .findAny();
        hrEmp.ifPresent(employee -> System.out.println("Found employee: " + employee));

        // Q14. Find the department names where the number of employees is over 3
        System.out.println("\n--- Q19: Department names with > 3 employees ---");
        empList.stream()
                .collect(Collectors.groupingBy(Employee::deptName, Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> entry.getValue() > 3)
                .forEach(System.out::println);

        // Q15. Find all employees who live in 'Bangalore' city, sort them by name, and print their names
        System.out.println("\n--- Q20: Employees in Bangalore sorted by name ---");
        empList.stream()
                .filter(e -> e.city().equals("Bangalore"))
                .sorted(Comparator.comparing(Employee::name))
                .forEach(e -> System.out.println("Staying in Bangalore :: " + e.name()));


        // Q16. Print average and total salary of the organization
        System.out.println("\n--- Q22: Average and Total salary of the organization ---");
        DoubleSummaryStatistics empSalary = empList.stream()
                .collect(Collectors.summarizingDouble(Employee::salary));
        System.out.println("Average Salary: " + empSalary.getAverage());
        System.out.println("Total Salary: " + empSalary.getSum());

        // Q17. Find the department which has the highest number of employees
        System.out.println("\n--- Q23: Department with highest number of employees ---");
        String highestEmpDept = empList.stream()
                .collect(Collectors.groupingBy(Employee::deptName, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("No department");
        System.out.println(highestEmpDept);

        // Q18. Sorting a Stream by age and name fields
        System.out.println("\n--- Q24: Sorting by age and name fields ---");
        empList.stream()
                .sorted(Comparator.comparingInt(Employee::age)
                        .thenComparing(Employee::name))
                .forEach(System.out::println);

        // Q29. Find Highest salary in the organization
        System.out.println("\n--- Q28: Highest salary in the organization ---");
        empList.stream()
                .max(Comparator.comparingDouble(Employee::salary))
                .ifPresent(System.out::println);

        // Q20. Find Second Highest salary in the organization
        System.out.println("\n--- Q29: Second Highest Salary in the organization ---");
        Optional<Employee> emp2 = empList.stream()
                .sorted(Comparator.comparingDouble(Employee::salary).reversed())
                .skip(1)
                .findFirst();
        emp2.ifPresent(e -> System.out.println("Second Highest Salary: " + e.salary()));

        // Q21. Find the Nth Highest salary
        int n = 3; // Find the 3rd highest salary
        System.out.println("\n--- Q30: Finding " + n + "th Highest salary ---");
        Optional<Employee> nthEmp = empList.stream()
                .sorted(Comparator.comparingDouble(Employee::salary).reversed())
                .skip(n - 1)
                .findFirst();
        nthEmp.ifPresent(e -> System.out.println(n + "th Highest Salary : " + e.salary()));

        // Q22. Print the top 3 highest salary earned employees in the organization
        System.out.println("\n--- Q31: Top 3 highest salary earned employees ---");
        empList.stream()
                .sorted(Comparator.comparingDouble(Employee::salary).reversed())
                .limit(3)
                .forEach(e -> System.out.println("Top earner: " + e.name() + " – " + e.salary()));

        // Q23. Find the highest-paid salary in the organization based on gender
        System.out.println("\n--- Q33: Highest paid salary based on gender ---");
        Map<String, Optional<Employee>> highestPaidMFEmployee = empList.stream()
                .collect(Collectors.groupingBy(Employee::gender,
                        Collectors.maxBy(Comparator.comparing(Employee::salary))));
        highestPaidMFEmployee.forEach((gender, empOpt) -> empOpt.ifPresent(e ->
                System.out.println(gender + " -> " + e.name() + " : " + e.salary())
        ));

        // Q24. Find the lowest-paid employee in the organization
        System.out.println("\n--- Q34: Lowest paid employee details ---");
        empList.stream()
                .min(Comparator.comparingDouble(Employee::salary))
                .ifPresent(e -> System.out.println(e.name() + " -> " + e.salary()));

        // Q25. Sort the employee salaries in the organization in ascending order
        System.out.println("\n--- Q36: Employee salaries sorted in ascending order ---");
        empList.stream()
                .sorted(Comparator.comparingLong(Employee::salary))
                .forEach(System.out::println);

        // Q26. Sort the employee salaries in the organization in descending order
        System.out.println("\n--- Q37: Employee salaries sorted in descending order ---");
        empList.stream()
                .sorted(Comparator.comparingLong(Employee::salary).reversed())
                .forEach(System.out::println);
    }

    public static List<Employee> gtEmployeeList()
    {
        List<Employee> empList = new ArrayList<>();
        empList.add(new Employee(1, "Yanshika", 28, 123, "F", "HR", "Bangalore", 2020));
        empList.add(new Employee(2, "Suresh", 29, 120, "F", "HR", "Hyderabad", 2015));
        empList.add(new Employee(3, "Ramesh", 30, 115, "M", "HR", "Chennai", 2014));
        empList.add(new Employee(4, "Malini", 32, 125, "F", "HR", "Chennai", 2013));

        empList.add(new Employee(5, "Padma", 22, 150, "F", "IT", "Gurugram", 2013));
        empList.add(new Employee(6, "Milad", 27, 140, "M", "IT", "Gurugram", 2017));
        empList.add(new Employee(7, "Urmila", 26, 130, "F", "IT", "Pune", 2016));
        empList.add(new Employee(8, "Arun", 22, 145, "M", "IT", "Trivandam", 2015));
        empList.add(new Employee(9, "Ram", 29, 160, "M", "IT", "Bangalore", 2010));

        return empList;
    }
}