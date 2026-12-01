package by.rnpcmt.forecasting.security;

import by.rnpcmt.forecasting.data.entity.UserData;
import by.rnpcmt.forecasting.data.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        UserData user = userRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + login));
        return new AuthenticatedUser(
                user.getId(),
                user.getLogin(),
                user.getPasswordHash(),
                user.getRole(),
                user.getStatus());
    }
}
