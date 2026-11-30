package com.fixtrack.enumeration;

/**
 * Predefined account recovery questions stored by enum name and answered privately by each user.
 */
public enum SecurityQuestion {
    FIRST_SCHOOL("What was the name of your first school?"),
    BIRTH_CITY("In which city were you born?"),
    FIRST_PHONE("What was the model of your first mobile phone?"),
    CHILDHOOD_NICKNAME("What was your childhood nickname?"),
    FAVOURITE_TEACHER("What is the name of your favourite teacher?");

    private final String prompt;

    SecurityQuestion(String prompt) {
        this.prompt = prompt;
    }

    public String getPrompt() {
        return prompt;
    }
}
