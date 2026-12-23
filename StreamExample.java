package com.epam.Concepts;



import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;


public class StreamExample {

    public static boolean isPrime(int n) {
        if (n <= 1) return false;
        return IntStream.rangeClosed(2, (int) Math.sqrt(n))
                .noneMatch(i -> n % i == 0);
    }
    //such as calculating 10 prime numbers using parallel stream
    public static void findPrimeNumbers(){

        IntStream.iterate(2, i -> i+1 )
                .parallel()
                .filter(StreamExample::isPrime)
                .limit(10)
                .boxed()
                .forEach(System.out::println);
    }

    public static void VowelsIndexPrint() {
        String input = "Raj Kumar";

        Set<Character> vowels = Set.of('a', 'e', 'i', 'o', 'u');

        IntStream.range(0, input.length())
                .filter(i -> vowels.contains(Character.toLowerCase(input.charAt(i))))
                .forEach(i ->
                        System.out.println(
                                Character.toLowerCase(input.charAt(i)) + ":" + (i + 1)
                        )
                );

    }

    public static void printEvent() {
        //Given a list of integers, find out all the even numbers that exist in the list using Stream functions?
        List<Integer> list = Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

        list.stream().filter(i -> i % 2 == 0).forEach(System.out::println);
        //When numbers are given as Array

        int[] arr = {10,15,8,49,25,98,32};

        Arrays.stream(arr).filter(i -> i%2 == 0).forEach(System.out::println);

    }
    //2. Given a list of integers, find out all the numbers starting with 1 using Stream functions?
    public static void NumberStartwith1(){
        List<Integer> myList = Arrays.asList(10,15,8,49,25,98,32);

        myList.stream().filter(i -> String.valueOf(i).startsWith("1")).forEach(System.out::println);
        int[] arr = {10,15,8,49,25,98,32};
        Arrays.stream(arr).filter(i -> String.valueOf(i).startsWith("1")).forEach(System.out::println);
    }


    // How to find duplicate elements in a given integers list in java using Stream functions?
    public static void FindDuplicate(){
        List<Integer> myList = Arrays.asList(10,15,8,49,25,98,98,32,15);
        HashSet<Integer> mySet = new HashSet<>();

        myList.stream().filter(i -> !mySet.add(i)).forEach(System.out::println);

        //Way 1 - Gives list of all distinct/unique values
        System.out.println("........");
        myList.stream().distinct().forEach(System.out::println);
    }

    //4. Given the list of integers, find the first element of the list using Stream functions?
    public static void FindFirst(){
        List<Integer> myList = Arrays.asList(10,15,8,49,25,98,98,32,15);

        myList.stream().findFirst().ifPresent(System.out::println);

    }

//    Given a list of integers, find the maximum value element present in it using Stream functions?

    public static void findMAx(){
        List<Integer> myList = Arrays.asList(10,15,8,49,25,98,32,15);

        myList.stream().max(Integer::compareTo).ifPresent(System.out::println);

        int[] arr = {10,15,8,49,25,98,98,32,15};

        Arrays.stream(arr).max().ifPresent(System.out::println);
    }


    //How do you find frequency of each character in a string using Java 8 streams?

    public static void frequencyOfChar(){
        String input = "Java articles are Awesome";

        Map<Character, Long> map =  input.chars().mapToObj(i -> (char)i).collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        map.entrySet().stream().forEach(System.out::println);

        for (Map.Entry<Character, Long> entry : map.entrySet()) {
            System.out.println(entry.getKey() + " : " + entry.getValue());
        }

        List<String> stationeryList = Arrays.asList("Pen", "Eraser", "Note Book", "Pen", "Pencil", "Stapler", "Note Book", "Pencil");

        Map<String, Long> freq = stationeryList.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        for (Map.Entry<String, Long> entry : freq.entrySet()) {
            System.out.println(entry.getKey() + " : " + entry.getValue());
        }
    }

    //How do you sort the given list of decimals in reverse order?

    public static void sortDecimal(){
        List<Double> decimalList = Arrays.asList(12.45, 23.58, 17.13, 42.89, 33.78, 71.85, 56.98, 21.12);

        decimalList.stream().sorted().forEach(System.out::println);
        //reverse
        decimalList.stream().sorted(Comparator.reverseOrder()).forEach(System.out::println);
    }

    //Given a list of integers, find maximum and minimum of those numbers?

    public static void printMAxMin(){
        List<Integer> listOfIntegers = Arrays.asList(45, 12, 56, 15, 24, 75, 31, 89);

        listOfIntegers.stream().min(Integer::compareTo).ifPresent(System.out::println);
        listOfIntegers.stream().max(Integer::compareTo).ifPresent(System.out::println);

    }

    // How do you merge two unsorted arrays into single sorted array using Java 8 streams?
    public static void printTwoSortedArray(){
        int[] a = new int[] {4, 2, 7, 1};
        int[] b = new int[] {8, 3, 9, 5};

        IntStream.concat(Arrays.stream(a), Arrays.stream(b)).sorted().forEach(System.out::println);
    }

    //How do you get three maximum numbers and three minimum numbers from the given list of integers?
    public static void print3MaxMin(){
        List<Integer> listOfIntegers = Arrays.asList(45, 12, 56, 15, 24, 75, 31, 89);

        listOfIntegers.stream().sorted(Integer::compareTo).limit(3).forEach(System.out::println);
        listOfIntegers.stream().sorted(Comparator.reverseOrder()).limit(3).forEach(System.out::println);
    }

    // Java 8 program to check if two strings are anagrams or not?

    public static void printanagram(){
        String s1 = "RaceCar";
        String s2 = "CarRace";

        List<String>  st1= Stream.of(s1.split("")).map(String::toLowerCase).sorted().collect(Collectors.toList());
        List<String> st2 = Stream.of(s2.split("")).map(String::toLowerCase).sorted().collect(Collectors.toList());

        if(st1.equals(st2)){
            System.out.println(s1 + " is anagram");
        }else {
            System.out.println(s1 + " is not anagram");
        }

    }
//Find sum of all digits of a number in Java 8?
public  static void sumtheNumber(){
    int i = 15623;

    Integer  sum = Stream.of(String.valueOf(i).split("")).collect(Collectors.summingInt(Integer::parseInt));
    System.out.println(sum);

}

    //How do you find common elements between two arrays?
    public static void Findcommon(){
        List<Integer> list1 = Arrays.asList(71, 21, 34, 89, 56, 28);

        List<Integer> list2 = Arrays.asList(12, 56, 17, 21, 94, 34);

        list2.stream().filter(list1::contains).forEach(System.out::println);
    }
    //Reverse each word of a string using Java 8 streams?
    public static void reverseWord(){
        String str = "Java Concept Of The Day";

        String st = Arrays.stream(str.split(" ")).map(m -> new StringBuffer(m).reverse().toString()).collect(Collectors.joining(" "));

        System.out.println(st);

    }

    //reverse an integer arr
    public static void reverseIntArr(){
        int[] arr = {1, 3, 5,8, 22, 11,77, 3, 5};

        IntStream.range(0, arr.length).map(i -> arr[arr.length-1-i]).forEach(System.out::print);
        IntStream.range(0, 100).filter(i -> i%2==0).limit(10).forEach(System.out::println);
//How do you find the most repeated element in an array?
        List<String> listOfStrings = Arrays.asList("Pen", "Eraser", "Note Book", "Pen", "Pencil", "Pen", "Note Book", "Pencil");

        Map<String, Long> countmap = listOfStrings.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        countmap.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(System.out::println);

    }

    public static void stackoverflowExc(){
        try {
            for (int i = 0; ; i++) {

            }
        } catch (StackOverflowError e) {
            System.out.println("Stack Overflow");
        }
    }

    public static void stringImMutable(){
        String str = "Java";
        str = str.toLowerCase();
        str = "Hello";
        System.out.println(str);
    }

  /*  public static void raceCondition() throws InterruptedException {
        SharedCounter sharedCounter = new SharedCounter();

        Runnable r = () -> {
            for(int i=0; i< 499; i ++){
                sharedCounter.counter++;
            }
        };

        Thread t = new Thread(r);
        Thread t2 = new Thread(r);
        t.start();
        t2.start();

        t.join();
        t2.join();

        System.out.println("Actual:   " + sharedCounter.counter);
    }

    public static void useReflection() throws NoSuchFieldException, IllegalAccessException {
        Name name = new Name();

        name.getName();

        Field name1 = Name.class.getDeclaredField("name");
        name1.setAccessible(true);

        name1.set(name, "New Name");

        name.getName();

    }*/


    public static void findThirdLargest(){
        int [] array={10,20,50,40,30,05};

        Arrays.stream(array)
                .boxed()
                .sorted(Comparator.reverseOrder())
                .limit(1)
                .forEach(System.out::println);

    }

    public static void getEvenAndSquerAndSum(){
        List<Integer> list =  List.of(1,2,3,4,5,6,7,8,9);

        Integer collect = list.stream()
                .filter(x -> x % 2 == 0)
                .mapToInt(x -> x * x)
                .sum();
        System.out.println(collect);
    }

    /**
     * print based on the frequency
     */
    public static void sortFrequency(){
       // List<String> items = Arrays.asList("apple", "banana", "apple", "cherry", "banana", "apple");

        Map<String, Integer> map = new HashMap<>();
        map.put("Apple", 2);
        map.put("Banana", 2);
        map.put("Gwaba", 3);
        map.put("Mashapati", 3);
        map.put("Graphs", 5);
        map.put("Cherry", 5);
        map.put("Doomed", 5);

        Map<Integer, List<String>> reverseMap = map.entrySet()
                .stream()
                .collect(Collectors.groupingBy(
                        Map.Entry::getValue,
                        Collectors.mapping(Map.Entry::getKey, Collectors.toList())));

        reverseMap.forEach((rating, itemss) ->
                System.out.println(rating + " " + itemss));

        // 3. Find the most frequent rating
        int mostFrequentRating = reverseMap.entrySet().stream()
                .max(Comparator.comparingInt(e -> e.getValue().size()))
                .map(Map.Entry::getKey)
                .orElse(0);

        System.out.println("Most frequent rating: " + mostFrequentRating);

    }

    public static void separateoddAndEven(){
        List<Integer> list = List.of(1,2,3,4,5,6,7,8,9,02,3,3,45);

        //this will print event only
        list.stream().filter(x -> x % 2 == 0).forEach(System.out::println);
        //AND
        // this will print old and event both
        Map<Boolean, List<Integer>> collect = list.stream().collect(Collectors.partitioningBy(x -> x % 2 == 0));
        System.out.println(collect);

    }

    public static void findfFrequency(){
        String str = "ILoveJava";

        Map<Character, Long> collect = str.chars()
                .mapToObj(x -> (char) x )
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        collect.forEach((k,v) -> System.out.println(k + " " + v));
    }

    public static void findFreqInArray(){
        int[] intArr = {1,2, 3,4,51,2,3,12,2,1,3,4,5,62};

        Map<Integer, Long> collect = Arrays.stream(intArr).boxed().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        collect.forEach((k,v) -> System.out.println(k + " " + v));
    }
    public static void sortInReverse(){
        List<Integer> list = List.of(1,2,3,4,5,6,7,8,9,12,45,1,4,5,6,7);

        list.stream().sorted(Comparator.reverseOrder()).forEach(System.out::println);
System.out.println("*************");
        list.stream().min(Integer::compareTo).ifPresent(System.out::println);
    }

    public static void listOFStrings(){
        List<String> list = new ArrayList<>();
        list.add("Apple");
        list.add("Banana");
        list.add("Gwaba");

        String collect = list.stream().collect(Collectors.joining("delimiter", "prefix", "suffix"));
        System.out.println(collect);
    }

    public static void mergeAndSortedArray(){
        int[] arr1 = {3,2,3444,2};
        int[] arr2 = {1,4,3,6,5};

        IntStream.concat(Arrays.stream(arr1), Arrays.stream(arr2)).sorted().forEach(System.out::println);
    }

    public static void sumOfAllDigits(){
        int sum = 12345678;
        Integer collect = Stream.of(String.valueOf(sum).split("")).collect(Collectors.summingInt(Integer::parseInt));
        System.out.println(collect);
    }
    public static void sortByLength(){
        List<String> list = List.of("Apple","banana","orange","pineApple","Dog","Cat");

        list.stream()
                .sorted(Comparator.comparing(String::length).reversed())
                .forEach(System.out::println);
    }

    public static void commonInTwoArray(){
        List<Character> char1 =List.of('a','b','c');
        List<Character> char2 =List.of('a','f','d');
        char1.stream().filter(char2::contains).forEach(System.out::println);
    }

    public static <Char> void reverseStringWords(){
        String str1 = "Apple";

        String collect =
                Arrays.stream(str1.split(""))
                .map(c -> new StringBuffer(c).reverse())
                .collect(Collectors.joining(" "));
        System.out.println(collect);

        String[] split = str1.split("");

        for(int i= split.length-1;i>=0;i--){
            System.out.println(split[i]);
        }
    }

    public static void palodrome(){
        String str1 = "BOBOB";

        for(int i= 0; i < str1.length()/2 ; i++)
            for(int j = str1.length()/2; j>=0 ; j--){
                if(str1.charAt(i) != str1.charAt(j+i)){
                    System.out.println("Is not palodrome");
                    break;
                }
            }
    }

    public static void printPair(){
        int[] input1 = new int[]{2, 3, 4, -3, 7, 9, 14, 10,11};
        int input2 =11;

        IntStream.range(0, input1.length).filter(i -> input1[i]==input2).forEach(System.out::println);
    }

    public static void printWords(){
        String s = "Java is great and Java is powerful. Streams in Java are powerful. Powerful tools are available in Java.";

        Map<String, Long> collect = Arrays.stream(s.split(" ")).collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        collect.forEach((k, v) -> System.out.println(k + " " + v));
    }

    public static void removeComma(){
        int[] arr = {2,33,44,3,1,9,98,67,74};
        StringBuffer stringBuffer = new StringBuffer();

        String collect = Arrays.stream(arr).mapToObj(String::valueOf)
                .sorted((a, b) -> (b + a).compareTo(a + b))
                .collect(Collectors.joining());

        System.out.println(collect);

    }

    public static void nonrepativeCharacters(){
        String str ="Java is the prgramming language";
        str.chars()
                .mapToObj(c -> (char)c)
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()))
                .entrySet()
                .stream()
                .filter(e -> e.getValue() == 1)
                .forEach(System.out::println);

    }


    //Find second largest number in an integer array?
    public static void secondLargestNumber(){
        List<Integer> listOfIntegers = Arrays.asList(5, 3, 9, 9, 10, 5, 3, 2);

        listOfIntegers.stream().sorted(Comparator.reverseOrder()).skip(1).findFirst().ifPresent(System.out::println);
    }

    public static int secondLargestNumber2(int[] arr, int k) {
        if (arr == null || arr.length == 0 || k <= 0) {
            return -1;
        }

        // Count frequencies of non-negative numbers
        Map<Integer, Long> freq = Arrays.stream(arr)
                .filter(x -> x >= 0)
                .boxed()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        List<Integer> validNumbers = freq.entrySet().stream()
                .filter(e -> e.getValue() < k)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        if (validNumbers.size() < 2) {
            return -1;
        }

        Integer first = null, second = null;
        for (Integer num : freq.keySet()) {
            if (freq.get(num) < k) {
                if (first == null || num > first) {
                    second = first;
                    first = num;
                } else if ((second == null || num > second) && !num.equals(first)) {
                    second = num;
                }
            }
        }
        return second != null ? second : -1;
    }

    //Given a list of strings, sort them according to increasing order of their length?
    public static void sortLength(){
        List<String> listOfStrings = Arrays.asList("Java", "Python", "C#", "HTML", "Kotlin", "C++", "COBOL", "C");

        listOfStrings.stream().sorted(Comparator.comparing(String::length).reversed()).forEach(System.out::println);
    }

    public static int findMostFrequentOccuring(int[]  arr, int threshold){
        if (arr == null || arr.length == 0 || threshold <= 0 || threshold > arr.length){
            return -1;
        }

        return Arrays.stream(arr)
                .filter(x -> x >= 0)
                .boxed()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet()
                .stream()
                .filter(e -> e.getValue()>= threshold)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(-1);
    }

    public static String findFirstNonRepeatingCharacter(String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }

        Character value = str.chars()
                .mapToObj(c -> (char) c)
                .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()))
                .entrySet()
                .stream()
                .filter(e -> e.getValue() < 2)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);

        return value==null? "No non-repeated character found": value.toString();
    }

    public static List<Integer> createOddNumberList(List<Integer> list) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        return list.stream()
                .filter(x -> x%2 !=0 )
                .collect(Collectors.toList());
    }

    public static List<Integer> createEvenNumberList(List<Integer> list) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        return list.stream()
                .filter(x -> x%2 ==0 )
                .collect(Collectors.toList());
    }

    public static Map<String, Long> findTheOccurrenceOfEachWord(List<String> str){
        if(str == null || str.isEmpty()){
            return Map.of();
        }

        return str.stream()
                .flatMap(s -> Arrays.stream(s.split(" ")))
                .map(s -> s.replaceAll("[^a-zA-Z ]", ""))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (e1, e2) -> e1,
                        LinkedHashMap::new
                ));
    }

    public static String findMostCommonWord(String str, String[] banned){
        if(str == null || str.isEmpty()){
            return null;
        }
        List<String> bannedWord = banned == null || banned.length == 0  ? List.of() : Arrays.stream(banned).map(String::toLowerCase).collect(Collectors.toList());

        return Arrays.stream(str.split(" "))
                .map(s -> s.replaceAll("[^a-zA-Z ]", ""))
                .map(String::toLowerCase)
                .filter(s -> !bannedWord.contains(s))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    public static String sortByFrequency(String str) {
        if (str == null || str.isEmpty() || str.length() > 500_000 || !str.matches("[a-zA-Z0-9]+")) {
            return null;
        }

        if (str.length() ==1) {
            return str;
        }

        return str.chars()
                .mapToObj(c -> (char) c)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<Character, Long>comparingByValue(Comparator.reverseOrder()))
                .collect(
                        StringBuilder::new,
                        (sb, e) -> {
                            for (int i = 0; i < e.getValue(); i++) sb.append(e.getKey());
                        },
                        StringBuilder::append
                )
                .toString();
    }

    public static String[] returnUncommonWord(String str1, String str2) {
        if (str1 == null || str1.isEmpty() || str2 == null || str2.isEmpty()) {
            return null;
        }
        if (str1.equals(str2)) {
            return null;
        }

        Set<String> set1 = Arrays.stream(str1.split(" ")).map(s -> s.replaceAll("[^a-zA-Z ]", "")).collect(Collectors.toSet());
        Set<String> set2 = Arrays.stream(str2.split(" ")).map(s -> s.replaceAll("[^a-zA-Z ]", "")).collect(Collectors.toSet());

        Set<String> result = new LinkedHashSet<>();
        set1.stream().filter(s -> !set2.contains(s)).forEach(result::add);
        set2.stream().filter(s -> !set1.contains(s)).forEach(result::add);

        return result.toArray(new String[0]);
    }



    public static void main(String[] args) {

        frequencyOfChar();
        String s1 = "this apple is sweet.";
        String s2 = "this apple is sour.";

        String[] uncommon = returnUncommonWord(s1, s2);
        String output = Arrays.stream(uncommon).map(String::toLowerCase).collect(Collectors.joining(",","[","]"));
System.out.println(output);

        //String str ="tree";
        //System.out.println(sortByFrequency(str));


        //String paragraph = "Bob hit a ball, the hit BALL flew far after it was hit.";
        //String[] banned = null;
        //System.out.println("result is: " + findMostCommonWord(paragraph, banned));

        //int[] arr = {1, 3, 2, 1, 4, 1, 3, 3, 3};
        /*String input ="swiss";
        System.out.println("Result is : "+ findFirstNonRepeatingCharacter(input));
        String input2 ="repeated";
        System.out.println("Result is : "+ findFirstNonRepeatingCharacter(input2));
        String input3 = "swwiiss";
        System.out.println("Result is : "+ findFirstNonRepeatingCharacter(input3));

        List<Integer> list =  List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
        System.out.println("odd number List" + createOddNumberList(list));
        System.out.println("Even number List" + createEvenNumberList(list));
        System.out.println("Even number List" + createEvenNumberList(null));*/

        //List<String> list =  List.of( "Apple and banana are fruits.", "I like to eat an apple every day.", "Orange is also a fruit, but banana is my favorite.", "APPLE pie is delicious!" );
        //findTheOccurrenceOfEachWord(list).entrySet().forEach(System.out::println);
    }

}

