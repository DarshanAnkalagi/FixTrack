package com.fixtrack.validation;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordValidatorTest {

    private final PasswordValidator validator = new PasswordValidator();

    @Test
    void acceptsValidStrongPasswords() {
        assertTrue(validator.isValid("FixTrack@123", null));
        assertTrue(validator.isValid("Abcdef1!", null));
    }

    @Test
    void rejectsWeakPasswords() {
        assertFalse(validator.isValid(null, null));
        assertFalse(validator.isValid("Ab1!", null));          // too short (< 8)
        assertFalse(validator.isValid("alllower1!", null));    // missing uppercase
        assertFalse(validator.isValid("ALLUPPER1!", null));    // missing lowercase
        assertFalse(validator.isValid("NoDigits!!", null));    // missing number
        assertFalse(validator.isValid("NoSpecial123", null));  // missing special char
    }
}
