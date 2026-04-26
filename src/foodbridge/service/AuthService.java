package foodbridge.service;

import foodbridge.dto.*;
import foodbridge.model.Donor;
import foodbridge.model.NGO;
import foodbridge.model.User;
import foodbridge.model.enums.UserType;
import foodbridge.repository.UserRepository;
import foodbridge.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("E-mail já existente");
        }

        if (userRepository.existsByCnpj(request.getCnpj())) {
            throw new IllegalArgumentException("CNPJ já existente");
        }

        User user = mapToEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setIsVerified(false);
        user.setIsActive(true);

        User savedUser = userRepository.save(user);
        String token = jwtTokenProvider.generateToken(savedUser.getId(), savedUser.getEmail());

        return new LoginResponse(
            token,
            savedUser.getId(),
            savedUser.getName(),
            savedUser.getEmail(),
            request.getUserType()
        );
    }

    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        if (!authentication.isAuthenticated()) {
            throw new BadCredentialsException("Email ou senha inválidos");
        }

        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new BadCredentialsException("Email ou senha inválidos"));

        if (!user.getIsActive()) {
            throw new IllegalArgumentException("Conta está desativada");
        }

        UserType userType = user instanceof Donor ? UserType.DONOR : UserType.NGO;
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail());

        return new LoginResponse(token, user.getId(), user.getName(), user.getEmail(), userType);
    }

    private User mapToEntity(RegisterRequest request) {
        if (request instanceof DonorRegisterRequest donorRequest) {
            Donor donor = new Donor();
            donor.setName(request.getName());
            donor.setEmail(request.getEmail());
            donor.setAddress(request.getAddress());
            donor.setLat(request.getLat());
            donor.setLng(request.getLng());
            donor.setPhone(request.getPhone());
            donor.setCnpj(request.getCnpj());
            donor.setCategory(donorRequest.getCategory());
            return donor;
        } else if (request instanceof NgoRegisterRequest ngoRequest) {
            NGO ngo = new NGO();
            ngo.setName(request.getName());
            ngo.setEmail(request.getEmail());
            ngo.setAddress(request.getAddress());
            ngo.setLat(request.getLat());
            ngo.setLng(request.getLng());
            ngo.setPhone(request.getPhone());
            ngo.setCnpj(request.getCnpj());
            ngo.setCategory(ngoRequest.getCategory());
            return ngo;
        }
        throw new IllegalArgumentException("Tipo de usuário inválido");
    }
}
