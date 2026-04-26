package foodbridge.service;

import foodbridge.dto.DonorRegisterRequest;
import foodbridge.dto.LoginRequest;
import foodbridge.dto.LoginResponse;
import foodbridge.dto.NgoRegisterRequest;
import foodbridge.model.Donor;
import foodbridge.model.NGO;
import foodbridge.model.enums.DonorCategory;
import foodbridge.model.enums.NgoCategory;
import foodbridge.model.enums.UserType;
import foodbridge.repository.UserRepository;
import foodbridge.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtTokenProvider jwtTokenProvider;
    private AuthenticationManager authenticationManager;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtTokenProvider = mock(JwtTokenProvider.class);
        authenticationManager = mock(AuthenticationManager.class);
        authService = new AuthService(userRepository, passwordEncoder, jwtTokenProvider, authenticationManager);
    }

    @Test
    void shouldRegisterDonorSuccessfully() {
        DonorRegisterRequest request = new DonorRegisterRequest();
        request.setUserType(UserType.DONOR);
        request.setName("Supermercado");
        request.setEmail("donor@test.com");
        request.setPassword("password123");
        request.setAddress("Rua A");
        request.setPhone("11999998888");
        request.setCnpj("12345678000195");
        request.setCategory(DonorCategory.SUPERMERCADO);

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(userRepository.existsByCnpj(request.getCnpj())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("hashedPassword");
        when(userRepository.save(any(Donor.class))).thenAnswer(inv -> {
            Donor d = inv.getArgument(0);
            d.setId(UUID.randomUUID());
            return d;
        });
        when(jwtTokenProvider.generateToken(any(UUID.class), any())).thenReturn("jwt-token");

        LoginResponse response = authService.register(request);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUserType()).isEqualTo(UserType.DONOR);

        ArgumentCaptor<Donor> captor = ArgumentCaptor.forClass(Donor.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Supermercado");
        assertThat(captor.getValue().getCategory()).isEqualTo(DonorCategory.SUPERMERCADO);
    }

    @Test
    void shouldRegisterNgoSuccessfully() {
        NgoRegisterRequest request = new NgoRegisterRequest();
        request.setUserType(UserType.NGO);
        request.setName("Abrigo");
        request.setEmail("ngo@test.com");
        request.setPassword("password123");
        request.setAddress("Rua B");
        request.setPhone("11888887777");
        request.setCnpj("98765432000110");
        request.setCategory(NgoCategory.ABRIGO);

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(userRepository.existsByCnpj(request.getCnpj())).thenReturn(false);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("hashedPassword");
        when(userRepository.save(any(NGO.class))).thenAnswer(inv -> {
            NGO n = inv.getArgument(0);
            n.setId(UUID.randomUUID());
            return n;
        });
        when(jwtTokenProvider.generateToken(any(UUID.class), any())).thenReturn("jwt-token");

        LoginResponse response = authService.register(request);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUserType()).isEqualTo(UserType.NGO);
    }

    @Test
    void shouldThrowWhenEmailAlreadyExists() {
        DonorRegisterRequest request = new DonorRegisterRequest();
        request.setEmail("dup@test.com");
        request.setCnpj("12345678000195");
        request.setCategory(DonorCategory.SUPERMERCADO);
        request.setUserType(UserType.DONOR);

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("E-mail já existente");
    }

    @Test
    void shouldThrowWhenCnpjAlreadyExists() {
        NgoRegisterRequest request = new NgoRegisterRequest();
        request.setEmail("new@test.com");
        request.setCnpj("98765432000110");
        request.setCategory(NgoCategory.ABRIGO);
        request.setUserType(UserType.NGO);

        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(userRepository.existsByCnpj(request.getCnpj())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("CNPJ já existente");
    }

    @Test
    void shouldLoginSuccessfully() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@test.com");
        request.setPassword("password123");

        Donor user = new Donor();
        user.setId(UUID.randomUUID());
        user.setName("Donor Name");
        user.setEmail(request.getEmail());
        user.setIsActive(true);

        org.springframework.security.core.Authentication auth = mock(
                org.springframework.security.core.Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(auth);
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateToken(user.getId(), user.getEmail())).thenReturn("jwt-token");

        LoginResponse response = authService.login(request);

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getEmail()).isEqualTo("user@test.com");
        assertThat(response.getUserType()).isEqualTo(UserType.DONOR);
    }

    @Test
    void shouldThrowWhenLoginWithBadCredentials() {
        LoginRequest request = new LoginRequest();
        request.setEmail("bad@test.com");
        request.setPassword("wrong");

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void shouldThrowWhenAccountIsInactive() {
        LoginRequest request = new LoginRequest();
        request.setEmail("inactive@test.com");
        request.setPassword("password123");

        NGO user = new NGO();
        user.setEmail(request.getEmail());
        user.setIsActive(false);

        org.springframework.security.core.Authentication auth = mock(
                org.springframework.security.core.Authentication.class);
        when(auth.isAuthenticated()).thenReturn(true);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(auth);
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Conta está desativada");
    }
}
