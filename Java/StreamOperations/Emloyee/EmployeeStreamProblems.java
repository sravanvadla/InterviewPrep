package com.epam.StreamOperations.Emloyee;

import java.util.*;
import java.util.stream.Collectors;

public class EmployeeStreamProblems
{
    public static void main(String[] args) {
        List<Employee> employees = createEmployees();
        
        System.out.println("=== Employee Records ===\n");
        employees.forEach(System.out::println);
        
        System.out.println("\n" + "=".repeat(80));
        System.out.println("=== HIGHEST SALARY EMPLOYEE UNDER EACH MANAGER ===\n");
        findHighestSalaryPerManager(employees);
    }
    
    /**
     * Find the highest salary employee under each manager using Java Streams
     * 
     * Approach:
     * 1. Group employees by manager using groupingBy()
     * 2. For each manager group, find employee with max salary using maxBy()
     * 3. Display the results
     */
    public static void findHighestSalaryPerManager(List<Employee> employees) {
        
        // Method 1: Using groupingBy() + maxBy()
        // Don't use comparator directly, it must be passed as a parameter to max, min in streams
        // minBy, maxBy in Collectors require a Comparator to be passed as an argument
        Map<String, Optional<Employee>> highestSalaryPerManager = employees.stream()
                .collect(Collectors.groupingBy(Employee::getManager, Collectors.minBy(Comparator.comparingDouble(Employee::getSalary))));

        
        // Display results
        highestSalaryPerManager.forEach((manager, employee) -> {
            if (employee.isPresent()) {
                Employee emp = employee.get();
                System.out.println("Manager: " + manager);
                System.out.println("  └─ " + emp.toString());
                System.out.println();
            }
        });

        //Min salary
        employees.stream().min(Comparator.comparingDouble(Employee::getSalary)).ifPresent(emp -> {
            System.out.println("Employee with the lowest salary:");
            System.out.println(emp.toString());
        });

        // Max Salary
        Employee maxSalariedEmployee = employees.stream().max(Comparator.comparingDouble(Employee::getSalary)).orElse(null);

        System.out.println("Max Salaried Employee " + maxSalariedEmployee.getSalary());

        employees.stream().filter(emp -> (emp.getId()%2==0)).forEach(System.out:: println);

        employees.stream().filter(emp -> (emp.getId()%2!=0)).forEach(System.out:: println);

        /****Department wise employee count****/
        // Always use collectors.anyFunction() in Collectors
        Map<String, Long> departmentWiseCount = employees.stream()
                .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()));

        System.out.println("\n=== DEPARTMENT WISE EMPLOYEE COUNT ===\n");
        departmentWiseCount.forEach((department, count) -> {
            System.out.println("Department: " + department + " | Count: " + count);
        });

        employees.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.counting()))
                .forEach((department, count) -> {
                    System.out.println("Department1: " + department + " | Count1: " + count);
                });

        System.out.println("\n=== HIGHEST PAYING DEPARTMENT ===\n");
        employees.stream().max(Comparator.comparingDouble(Employee::getSalary))
                .ifPresent(x -> System.out.println(x.getDepartment()));

        String highPayDept = employees.stream().max(Comparator.comparingDouble(Employee::getSalary))
                .map(e -> e.getDepartment()).orElse(null);

        employees.stream()
                .collect(Collectors.groupingBy(Employee::getDepartment , Collectors.averagingDouble(Employee::getSalary)))
                .forEach((department, employee) -> {
                    System.out.println(" Department: " + department + " | Average Salary: " + employee);
                });

        System.out.println("****Highest Max Salary Department****");
        employees.stream()
                .collect(Collectors.groupingBy(Employee::getDepartment, Collectors.maxBy(Comparator.comparingDouble(Employee::getSalary))))
                .forEach((department, salary) -> {
                    System.out.println(" Department " + department + " salary " + salary);
                });

        System.out.println("****Sum of salaries per Department****");

        employees.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.summingDouble(Employee::getSalary)))
                .forEach((department, totalSalary) -> {
                    System.out.println(" Department " + department + " Total Salary " + totalSalary);
                });

//        System.out.println("****Average salary per Department Descending*****");
//        employees.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.averagingDouble(Employee::getSalary)))
//                .entrySet().stream()
//                .sorted(((e1, e2) -> Double.compare(e1.getValue() - e2.getValue)).reversed())
//                .forEach(entry -> System.out.println(" Department " + entry.getKey() + " Average Salary " + entry.getValue()));

        System.out.println("****Group by Department and List Names*****");
        employees.stream().collect(Collectors.groupingBy(Employee::getDepartment, Collectors.mapping(Employee::getName, Collectors.toList())))
                .forEach((department, names) -> {
                    System.out.println(" Department " + department + " Names " + names);
                });

        System.out.println("****Distinct Departments*****");
        employees.stream().collect(Collectors.groupingBy(Employee :: getDepartment, Collectors.toList()))
                .forEach((department, empList) -> {
                    System.out.println(" Department " + department);
                });

        Map<Boolean, List<Employee>> partitoinEmployees = employees.stream().collect(Collectors.partitioningBy(emp -> emp.getSalary() > 50000));

        partitoinEmployees.forEach((bool, empList) -> {
            System.out.println("Salary > 50000: " + bool);
            empList.forEach(System.out::println);
        });

        System.out.println("****Third Highest Salary*****");
        Optional<Double> thirdHighest = employees.stream().map(Employee::getSalary).sorted().skip(2).findFirst();

        thirdHighest.ifPresent(salary -> System.out.println("Third Highest Salary: " + salary));


    }
    /**
     * Step-by-step explanation:
     * 
     * Step 1: Group employees by manager
     *   employees.stream()
     *   .collect(Collectors.groupingBy(Employee::getManager))
     *   
     *   Result:
     *   {
     *     "Rajesh Kumar" → [Emp1, Emp4, Emp7, Emp10],
     *     "Priya Sharma" → [Emp2, Emp5, Emp8],
     *     "Amit Patel" → [Emp3, Emp6, Emp9]
     *   }
     * 
     * Step 2: For each group, find employee with max salary
     *   .collect(Collectors.maxBy(Comparator.comparingDouble(Employee::getSalary)))
     *   
     *   Result:
     *   {
     *     "Rajesh Kumar" → Emp with highest salary in group,
     *     "Priya Sharma" → Emp with highest salary in group,
     *     "Amit Patel" → Emp with highest salary in group
     *   }
     */
    
    public static List<Employee> createEmployees() {
        List<Employee> employees = new ArrayList<>();
        
        String[] managers = {"Rajesh Kumar", "Priya Sharma", "Amit Patel"};
        String[] departments = {"IT", "Finance", "HR", "Sales", "Operations"};
        String[] firstNames = {"Sravan", "Arjun", "Vikram", "Anisha", "Deepak", "Neha", "Karan", "Pooja", "Rohan", "Divya"};
        
        Random random = new Random();
        
        for (int i = 1; i <= 10; i++) {
            int id = i;
            String name = firstNames[i - 1];
            String department = departments[random.nextInt(departments.length)];
            String manager = managers[(i - 1) % 3];  // Distribute 10 employees across 3 managers
            double salary = 30000 + random.nextDouble() * 70000;  // Salary between 30k-100k
            
            employees.add(new Employee(id, name, department, manager, salary));
        }
        
        return employees;
    }
}

class Employee {

    private int id;
    private String name;
    private String department;
    private String manager;
    private double salary;

    Employee(int id, String name, String department, String manager, Double salary)
    {
        this.id = id;
        this.name = name;
        this.department = department;
        this.manager = manager;
        this.salary = salary;
    }
    
    public int getId() {
        return id;
    }
    
    public String getName() {
        return name;
    }
    
    public String getDepartment() {
        return department;
    }
    
    public String getManager() {
        return manager;
    }
    
    public double getSalary() {
        return salary;
    }
    
    @Override
    public String toString() {
        return String.format("ID: %d | Name: %-12s | Dept: %-12s | Manager: %-15s | Salary: ₹%.2f",
                id, name, department, manager, salary);
    }
}