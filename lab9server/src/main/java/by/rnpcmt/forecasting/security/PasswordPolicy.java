package by.rnpcmt.forecasting.security;

import by.rnpcmt.forecasting.exception.InvalidParametersException;

public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    public static void validate(String password) {
        if (password == null || password.length() < 8) {
            throw new InvalidParametersException(
                    "Пароль должен содержать минимум 8 символов");
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else {
                hasSpecial = true;
            }
        }
        if (!hasUpper || !hasLower || !hasDigit || !hasSpecial) {
            throw new InvalidParametersException(
                    "Пароль должен содержать прописные и строчные буквы, цифры и специальные символы");
        }
    }
}
