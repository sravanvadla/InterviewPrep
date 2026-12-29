package com.epam.StreamOperations.StreamProblems;

import javax.swing.text.html.Option;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class EvenOdd
{
    private class Order
    {
        int orderId;
        List<String> products;
    }

    public static void main(String[] args)
    {
        int[] arr = {1, 2, 3, 4, 12, 5, 6, 7, 8, 9, 10};

        List<Integer> evenNumbers = Arrays.stream(arr).boxed().filter(x -> x%2 == 0).collect(Collectors.toList());

        System.out.print(evenNumbers);

        Optional<Integer> largeNumber  = Arrays.stream(arr).boxed().sorted(Collections.reverseOrder()).findFirst();

        System.out.println(largeNumber.orElseThrow());

        List<Integer> sortedArray = Arrays.stream(arr).boxed().sorted(Collections.reverseOrder()).collect(Collectors.toList());

        System.out.println(sortedArray);

        List<String> names = Arrays.asList("Alice", "Bob", "Annie", "Alex", "Charlie");

        List<String> prefixA = names.stream().filter(s -> s.startsWith("A")).toList();

        System.out.println(prefixA);

        String str = "swiss";

        Optional<Map.Entry<Character, Long>> ch = str.chars().mapToObj(c -> (char)c).collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream().filter(x -> x.getValue() == 1)
                .findFirst();
        if (ch.isPresent())
        {
            System.out.println(ch.get().getKey());
        }

        List<String> names1 = Arrays.asList("java", "stream", "api");

        List<String> upperNames = names1.stream().map(String::toUpperCase).toList();

        System.out.println(upperNames);

        List<Integer> numbers = Arrays.asList(1, 2, 3, 4, 5);

        int sumUsingStream = numbers.stream().mapToInt(Integer::intValue).sum();
        int sumUsingReduce = numbers.stream().reduce(0, (a,b) -> (a + b));

        System.out.println( " sumUsingStream " + sumUsingStream + "---" + " sumUsingReduce " + sumUsingReduce);

        List<Integer> numbers1 = Arrays.asList(1, 2, 3, 4, 2, 5, 1);

        List<Integer> duplicates = numbers1.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                        .entrySet().stream().filter(e -> e.getValue() > 1)
                        .map(Map.Entry::getKey)
                        .toList();

        System.out.println(duplicates);

        List<String> words = Arrays.asList("Java", "Stream", "API", "Code", "Fun");

        Map<Integer, List<String>> wordsByLength = words.stream().collect(Collectors.groupingBy(word -> word.length()));

        System.out.println(wordsByLength);

        List<List<Integer>> listOfLists = Arrays.asList(
                Arrays.asList(1, 2, 3),
                Arrays.asList(4, 5),
                Arrays.asList(6, 7, 8, 9)
        );

        List<Integer> flattenList = listOfLists.stream().flatMap(list -> list.stream()).toList();

        System.out.println(flattenList);

        List<String> words1 = Arrays.asList("Stream", "API", "is", "powerful");

        String concatenatedString = words1.stream().reduce("", (a, b) -> a + b);

        System.out.println(concatenatedString);

        List<String> words2 = Arrays.asList("Java", "Stream", "API", "Development");

        String longString = words2.stream().sorted(Comparator.comparingInt(String::length).reversed()).findFirst().get();

        System.out.println(longString);

        List<Integer> numbers2 = Arrays.asList(1, 2, 3, 4, 5);

        Integer totalSum = numbers2.parallelStream().mapToInt(Integer::intValue).sum();

        System.out.println(totalSum);

        String wordsWithDelimiter = words2.stream().collect(Collectors.joining(","));

        System.out.println(wordsWithDelimiter);

        List<String> words3 = Arrays.asList("Java", null, "Stream", null, "API");

        List<String> removeNulls = words3.stream().filter(s -> s != null).toList();

        System.out.println(removeNulls);

        List<Integer> numbers3 = Arrays.asList(10, 20, 30, 40, 50);

        OptionalDouble avgValue = numbers3.stream().mapToInt(Integer::intValue).average();

        System.out.println(avgValue);

        List<String> words4 = Arrays.asList("Java", "Stream", "API");

        Map<String, Integer> mapWithLengh = words4.stream().collect(Collectors.toMap(Function.identity(), s -> s.length()));

        System.out.println(mapWithLengh);

        Map<Boolean, List<Integer>> map = numbers2.stream().collect(Collectors.groupingBy(n -> n%2 == 0));

        System.out.println(map);

        List<Integer> numbers4 = Arrays.asList(10, 20, 50, 40, 30);

        Optional<Integer> nthLargestElement = numbers4.stream().sorted().skip(3).findFirst();

        System.out.println(nthLargestElement);





















    }
}
