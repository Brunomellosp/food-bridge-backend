package foodbridge.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import foodbridge.dto.*;
import foodbridge.exception.GlobalExceptionHandler;
import foodbridge.model.enums.Category;
import foodbridge.model.enums.UserType;
import foodbridge.service.AuthService;
import foodbridge.service.PasswordResetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthControllerTest {

        private MockMvc mockMvc;
        private AuthService authService;
        private ObjectMapper objectMapper;

        @BeforeEach
        void setUp() {
                authService = mock(AuthService.class);
                PasswordResetService passwordResetService = mock(PasswordResetService.class);
                AuthController controller = new AuthController(authService, passwordResetService);
                mockMvc = MockMvcBuilders.standaloneSetup(controller)
                                .setControllerAdvice(new GlobalExceptionHandler())
                                .build();
                objectMapper = new ObjectMapper();
        }

        @Test
        void shouldRegisterDonorSuccessfully() throws Exception {
                DonorRegisterRequest request = new DonorRegisterRequest();
                request.setUserType(UserType.DONOR);
                request.setName("Supermercado");
                request.setEmail("donor@test.com");
                request.setPassword("password123");
                request.setAddress("Rua A");
                request.setPhone("11999998888");
                request.setCnpj("12345678000195");
                request.setCategory(Category.SUPERMERCADO);

                LoginResponse response = new LoginResponse(
                                "jwt-token", UUID.randomUUID(), "Supermercado", "donor@test.com", UserType.DONOR);

                when(authService.register(any(RegisterRequest.class))).thenReturn(response);

                mockMvc.perform(post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.token").value("jwt-token"))
                                .andExpect(jsonPath("$.userType").value("DONOR"));
        }

        @Test
        void shouldRegisterNgoSuccessfully() throws Exception {
                NgoRegisterRequest request = new NgoRegisterRequest();
                request.setUserType(UserType.NGO);
                request.setName("Abrigo");
                request.setEmail("ngo@test.com");
                request.setPassword("password123");
                request.setAddress("Rua B");
                request.setPhone("11888887777");
                request.setCnpj("98765432000110");
                request.setCategory(Category.ABRIGO);

                LoginResponse response = new LoginResponse(
                                "jwt-token", UUID.randomUUID(), "Abrigo", "ngo@test.com", UserType.NGO);

                when(authService.register(any(RegisterRequest.class))).thenReturn(response);

                mockMvc.perform(post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.token").value("jwt-token"))
                                .andExpect(jsonPath("$.userType").value("NGO"));
        }

        @Test
        void shouldReturnBadRequestWhenEmailAlreadyExists() throws Exception {
                DonorRegisterRequest request = new DonorRegisterRequest();
                request.setUserType(UserType.DONOR);
                request.setName("Test");
                request.setEmail("dup@test.com");
                request.setPassword("password123");
                request.setAddress("Rua");
                request.setPhone("11999998888");
                request.setCnpj("12345678000195");
                request.setCategory(Category.SUPERMERCADO);

                when(authService.register(any(RegisterRequest.class)))
                                .thenThrow(new IllegalArgumentException("E-mail já existente"));

                mockMvc.perform(post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("E-mail já existente"));
        }

        @Test
        void shouldLoginSuccessfully() throws Exception {
                LoginRequest request = new LoginRequest();
                request.setEmail("user@test.com");
                request.setPassword("password123");

                LoginResponse response = new LoginResponse(
                                "jwt-token", UUID.randomUUID(), "User", "user@test.com", UserType.DONOR);

                when(authService.login(any(LoginRequest.class))).thenReturn(response);

                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.token").value("jwt-token"))
                                .andExpect(jsonPath("$.email").value("user@test.com"));
        }

        @Test
        void shouldReturnUnauthorizedOnBadCredentials() throws Exception {
                LoginRequest request = new LoginRequest();
                request.setEmail("bad@test.com");
                request.setPassword("wrong");

                when(authService.login(any(LoginRequest.class)))
                                .thenThrow(new RuntimeException("Email ou senha inválidos"));

                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.error").value("Email ou senha inválidos"));
        }

        @Test
        void shouldReturnBadRequestOnInvalidLoginPayload() throws Exception {
                LoginRequest request = new LoginRequest();
                request.setEmail("not-an-email");
                request.setPassword("");

                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").exists());
        }

        @Test
        void shouldReturnBadRequestOnInvalidRegisterPayload() throws Exception {
                DonorRegisterRequest request = new DonorRegisterRequest();
                request.setUserType(UserType.DONOR);
                request.setEmail("not-an-email");
                request.setPassword("short");
                request.setName("");

                mockMvc.perform(post("/api/v1/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").exists());
        }
}
