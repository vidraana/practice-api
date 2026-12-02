package shop.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;

import java.io.IOException;
import java.io.InputStream;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;

@Configuration
public class RsaKeyConfig {

    @Bean
    @Profile("!test")
    public KeyPair rsaKeyPair(
            @Value("${shop.jwt.public-key}") Resource publicKey,
            @Value("${shop.jwt.private-key}") Resource privateKey)
            throws IOException {

        try (InputStream publicInput = publicKey.getInputStream();
             InputStream privateInput = privateKey.getInputStream()) {

            return new KeyPair(
                    RsaKeyConverters.x509().convert(publicInput),
                    RsaKeyConverters.pkcs8().convert(privateInput)
            );
        }
    }

    @Bean
    @Profile("test")
    public KeyPair testRsaKeyPair()
            throws NoSuchAlgorithmException {

        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);

        return generator.generateKeyPair();
    }
}