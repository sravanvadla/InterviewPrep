package com.epam.ThreadConcepts;

import java.util.List;
import java.util.stream.Collectors;

class Developer {
    private String name;
    private List<String> languages;

    public Developer(String name, List<String> languages) {
        this.name = name;
        this.languages = languages;
    }
    public List<String> getLanguages() { return languages; }

    public static void main(String[] args) {
        List<Developer> team = List.of(
                new Developer("Alice", List.of("Java", "Python")),
                new Developer("Bob", List.of("C++", "Java"))
        );

        // Extract all languages into a single flat list
        List<String> allLanguages = team.stream()
                .map(Developer::getLanguages)       // Results in Stream<List<String>>
                .flatMap(List::stream)              // Flattens each List<String> into Stream<String>
                .distinct()                         // Optional: removes duplicates
                .collect(Collectors.toList());

        System.out.println(allLanguages); // Output: [Java, Python, C++]


    }
}


