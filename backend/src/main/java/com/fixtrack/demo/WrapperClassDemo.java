package com.fixtrack.demo;

/**
 * Supporting viva demo showing Java wrapper classes:
 * Integer, Long, Double, Float, Boolean, Character, parsing, autoboxing/unboxing,
 * valueOf, compare, and the Integer cache (-128..127) == pitfall.
 */
public class WrapperClassDemo {

    public static void main(String[] args) {
        // Parsing from Strings
        Integer months = Integer.valueOf("24");
        Long productId = Long.parseLong("101");
        Double repairPercent = Double.valueOf("12.5");
        Float sampleRatio = Float.parseFloat("0.5");
        Boolean reminderOn = Boolean.valueOf("true");
        Character grade = Character.valueOf('A');

        // Autoboxing and unboxing
        int primitiveMonths = months; // unboxing
        Integer boxedMonths = primitiveMonths; // autoboxing

        System.out.println("Parsed values -> months=" + boxedMonths + ", id=" + productId
                + ", repair%=" + repairPercent + ", ratio=" + sampleRatio
                + ", reminder=" + reminderOn + ", grade=" + grade
                + ", isLetter=" + Character.isLetter(grade));

        // compare() and compareTo()
        System.out.println("Integer.compare(12, 24) = " + Integer.compare(12, 24));
        System.out.println("Double.compare(50.0, 25.0) = " + Double.compare(50.0, 25.0));

        // Integer cache pitfall: values -128..127 are cached, larger objects are distinct references
        Integer cachedA = 127;
        Integer cachedB = 127;
        Integer uncachedA = 128;
        Integer uncachedB = 128;
        System.out.println("127 == 127 (cached reference): " + (cachedA == cachedB));
        System.out.println("128 == 128 (different references): " + (uncachedA == uncachedB));
        System.out.println("128.equals(128) (always safe): " + uncachedA.equals(uncachedB));
    }
}
