package by.rnpcmt.forecasting.security;

import by.rnpcmt.forecasting.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthenticatedUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new UnauthorizedException("Пользователь не аутентифицирован");
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static String currentLogin() {
        return currentUser().getUsername();
    }
}
