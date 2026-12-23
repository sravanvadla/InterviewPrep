package com.epam.Concepts;
/*first non repreated character in a string using stream
To find the first non-repeated character in a string using Java Streams, you can follow these steps:
1. Convert the string into a stream of characters.
2. Use a collector to count the occurrences of each character.
3. Filter the characters that have a count of 1 (non-repeated).
   4. Find the first character from the filtered stream.
   Here's a sample implementation:```java*/


import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Stream1 {
       public static void main(String[] args) {
           String input = "swiss";
           Optional<Character> firstNonRepeated = findFirstNonRepeatedCharacter(input);
           
           firstNonRepeated.ifPresentOrElse(
               ch -> System.out.println("First non-repeated character: " + ch),
               () -> System.out.println("No non-repeated character found.")
           );
       }
       
       public static Optional<Character> findFirstNonRepeatedCharacter(String str) {
           Map<Character, Long> charCountMap = str.chars()
               .mapToObj(c -> (char) c)
               .collect(Collectors.groupingBy(
                       c -> c, LinkedHashMap::new,
                       Collectors.counting()));
           
           return charCountMap.entrySet().stream()
               .filter(entry -> entry.getValue() == 1)
               .map(Map.Entry::getKey)
               .findFirst();
       }

       public static Optional<Character> findFirstNonRepeatedCharacter2(String str) {
           Optional<Map.Entry<Character, Long>> first = str.chars()
                   .mapToObj(c -> (char) c)
                   .collect(
                           Collectors.groupingBy(Function.identity(),
                                   //LinkedHashMap::new,
                                   Collectors.counting())
                   )
                   .entrySet().stream()
                   .filter(e -> e.getValue() == 1)
                   .findFirst();

           System.out.println(first.orElse(null).getKey());

           return first.map(Map.Entry::getKey);
       }
   }


