package shop.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import shop.model.User;
import shop.repository.UserRepository;
import shop.support.TestData;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShopUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ShopUserDetailsService userDetailsService;

    @Test
    void shouldLoadExistingUser() {
        User user = TestData.customer();

        when(userRepository.findByUsername(user.getUsername()))
                .thenReturn(Optional.of(user));

        UserDetails result = userDetailsService
                .loadUserByUsername(user.getUsername());

        assertEquals(user.getUsername(), result.getUsername());
        assertEquals(user.getPasswordHash(), result.getPassword());

        assertEquals("ROLE_CUSTOMER",
                result.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void shouldRejectUnknownUser() {
        when(userRepository.findByUsername("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("unknown"));
    }
}