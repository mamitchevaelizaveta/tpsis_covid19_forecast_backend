package by.rnpcmt.forecasting.security;

import by.rnpcmt.forecasting.exception.InvalidParametersException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyTest {

    @Test
    void acceptsValidPassword() {
        assertDoesNotThrow(() -> PasswordPolicy.validate("Password1!"));
        assertDoesNotThrow(() -> PasswordPolicy.validate("Very$trong42"));
    }

    @Test
    void rejectsNullPassword() {
        assertThrows(InvalidParametersException.class, () -> PasswordPolicy.validate(null));
    }

    @Test
    void rejectsShortPassword() {
        assertThrows(InvalidParametersException.class, () -> PasswordPolicy.validate("A1!a"));
    }

    @Test
    void rejectsPasswordWithoutUppercase() {
        assertThrows(InvalidParametersException.class, () -> PasswordPolicy.validate("password1!"));
    }

    @Test
    void rejectsPasswordWithoutLowercase() {
        assertThrows(InvalidParametersException.class, () -> PasswordPolicy.validate("PASSWORD1!"));
    }

    @Test
    void rejectsPasswordWithoutDigit() {
        assertThrows(InvalidParametersException.class, () -> PasswordPolicy.validate("Password!"));
    }

    @Test
    void rejectsPasswordWithoutSpecialCharacter() {
        assertThrows(InvalidParametersException.class, () -> PasswordPolicy.validate("Password1"));
    }
}
